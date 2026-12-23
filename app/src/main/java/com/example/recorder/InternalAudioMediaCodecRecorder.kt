package com.example.recorder

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.os.Build
import android.view.Surface
import androidx.annotation.RequiresApi
import java.io.FileDescriptor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

/**
 * Unified MediaCodec + MediaMuxer screen & audio recorder supporting:
 * - Video-only, Microphone-only, Internal Audio (API 29+), and Internal + Mic mixing
 * - Static-screen frame repetition via KEY_REPEAT_PREVIOUS_FRAME_AFTER
 * - Pre-muxer sample buffering so MediaMuxer.start() is NEVER called until every added
 *   track has at least one real encoded sample (eliminating `E/MPEG4Writer: Stop() called
 *   but track is not started or stopped`).
 */
class InternalAudioMediaCodecRecorder(
    private val mediaProjection: MediaProjection?,
    private val width: Int,
    private val height: Int,
    private val fps: Int,
    private val videoBitrateBps: Int,
    private val useHevc: Boolean,
    private val captureInternalAudio: Boolean,
    private val captureMicAudio: Boolean,
    private val audioChannels: Int,
    private val audioBitrateBps: Int,
    private val outputFd: FileDescriptor?,
    private val outputPath: String?
) {
    private data class PendingSample(
        val buffer: ByteBuffer,
        val info: MediaCodec.BufferInfo
    )

    private var videoEncoder: MediaCodec? = null
    private var audioEncoder: MediaCodec? = null
    private var muxer: MediaMuxer? = null
    private var inputSurface: Surface? = null
    private var internalAudioRecord: AudioRecord? = null
    private var micAudioRecord: AudioRecord? = null

    private var videoTrackIndex = -1
    private var audioTrackIndex = -1
    @Volatile private var muxerStarted = false

    private val isCapturing = AtomicBoolean(false)
    private val isDraining = AtomicBoolean(false)
    private val isPaused = AtomicBoolean(false)
    private val muxerLock = Object()

    private val pendingVideoSamples = ArrayDeque<PendingSample>()
    private val pendingAudioSamples = ArrayDeque<PendingSample>()

    private val videoSampleCount = AtomicInteger(0)
    private val audioSampleCount = AtomicInteger(0)

    private var videoDrainThread: Thread? = null
    private var audioFeedThread: Thread? = null
    private var audioDrainThread: Thread? = null

    private val wantsAudioTrack =
        (captureInternalAudio && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && mediaProjection != null) ||
            captureMicAudio
    @Volatile private var activeAudioTrack = false
    private var selectedAudioChannels = audioChannels

    private val pauseLock = Any()
    private var pauseStartNs = 0L
    @Volatile private var totalPausedNs = 0L
    private var lastLevelEmitMs = 0L
    private val videoPtsNormalizer = TrackPtsNormalizer()
    private val audioPtsNormalizer = TrackPtsNormalizer()
    @Volatile private var sessionWallStartNs = 0L

    var configuredWidth: Int = width
        private set
    var configuredHeight: Int = height
        private set
    var configuredFps: Int = fps
        private set
    var didFallbackVideoConfig: Boolean = false
        private set

    private data class VideoCandidate(
        val mime: String,
        val w: Int,
        val h: Int,
        val fps: Int,
        val bitrate: Int,
        val isFallback: Boolean
    )

    @SuppressLint("MissingPermission")
    fun prepareAndStart(): Surface {
        val (vCodec, surface) = createAndStartVideoEncoder()
        videoEncoder = vCodec
        inputSurface = surface

        var selectedSampleRate = 48000
        selectedAudioChannels = audioChannels
        activeAudioTrack = false
        if (wantsAudioTrack) {
            val audioPair = createAndStartAudioEncoder()
            if (audioPair != null) {
                audioEncoder = audioPair.first
                selectedSampleRate = audioPair.second
                selectedAudioChannels = audioPair.third
                val selectedChannels = selectedAudioChannels
                activeAudioTrack = true

                val channelMask = if (selectedChannels == 2) {
                    AudioFormat.CHANNEL_IN_STEREO
                } else {
                    AudioFormat.CHANNEL_IN_MONO
                }
                val minBuf = AudioRecord.getMinBufferSize(
                    selectedSampleRate,
                    channelMask,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(selectedSampleRate)
                    .setChannelMask(channelMask)
                    .build()

                if (captureInternalAudio && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && mediaProjection != null) {
                    internalAudioRecord = createInternalAudioRecord(mediaProjection, format, minBuf)
                }

                if (captureMicAudio) {
                    micAudioRecord = runCatching {
                        AudioRecord(
                            MediaRecorder.AudioSource.MIC,
                            selectedSampleRate,
                            channelMask,
                            AudioFormat.ENCODING_PCM_16BIT,
                            minBuf * 2
                        ).takeIf { it.state == AudioRecord.STATE_INITIALIZED }
                            ?.apply { startRecording() }
                    }.getOrNull()
                }
            }
        }

        muxer = when {
            outputFd != null -> MediaMuxer(outputFd, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            outputPath != null -> MediaMuxer(outputPath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            else -> error("No output destination specified")
        }

        videoPtsNormalizer.reset()
        audioPtsNormalizer.reset()
        sessionWallStartNs = System.nanoTime()
        isCapturing.set(true)
        isDraining.set(true)
        startThreads(selectedSampleRate)
        return surface
    }

    private fun createAndStartAudioEncoder(): Triple<MediaCodec, Int, Int>? {
        val sampleRates = listOf(48000, 44100)
        val channelOptions = if (audioChannels == 2) listOf(2, 1) else listOf(1)
        val bitrates = listOf(audioBitrateBps, 192_000, 128_000, 96_000).distinct()

        for (sr in sampleRates) {
            for (ch in channelOptions) {
                for (br in bitrates) {
                    var codec: MediaCodec? = null
                    try {
                        val audioFormat = MediaFormat.createAudioFormat(
                            MediaFormat.MIMETYPE_AUDIO_AAC,
                            sr,
                            ch
                        ).apply {
                            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                            setInteger(MediaFormat.KEY_BIT_RATE, br)
                            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
                        }
                        codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
                        codec.configure(audioFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                        codec.start()
                        return Triple(codec, sr, ch)
                    } catch (_: Throwable) {
                        runCatching { codec?.release() }
                    }
                }
            }
        }
        return null
    }

    private fun align16(value: Int): Int = ((value / 16) * 16).coerceAtLeast(320)

    private fun scaledDimensions(maxShortEdge: Int): Pair<Int, Int> {
        val isLandscape = width > height
        val shortSrc = minOf(width, height).coerceAtLeast(320)
        val longSrc = maxOf(width, height).coerceAtLeast(320)
        val ratio = longSrc.toFloat() / shortSrc.toFloat()
        val newShort = align16(minOf(shortSrc, maxShortEdge))
        val newLong = align16((newShort * ratio).toInt())
        return if (isLandscape) newLong to newShort else newShort to newLong
    }

    private fun createAndStartVideoEncoder(): Pair<MediaCodec, Surface> {
        val preferredMime = if (useHevc) MediaFormat.MIMETYPE_VIDEO_HEVC else MediaFormat.MIMETYPE_VIDEO_AVC
        val mimes = if (useHevc) listOf(preferredMime, MediaFormat.MIMETYPE_VIDEO_AVC) else listOf(MediaFormat.MIMETYPE_VIDEO_AVC)
        val fpsSteps = listOf(fps, 60, 30).filter { it <= fps }.distinct()
        val candidates = mutableListOf<VideoCandidate>()

        for (mime in mimes) {
            for (targetFps in fpsSteps) {
                val safeBitrate = if (targetFps < fps) {
                    (videoBitrateBps.toLong() * targetFps / fps.coerceAtLeast(1))
                        .coerceIn(4_000_000L, 20_000_000L).toInt()
                } else {
                    videoBitrateBps
                }
                candidates += VideoCandidate(
                    mime = mime,
                    w = align16(width),
                    h = align16(height),
                    fps = targetFps,
                    bitrate = safeBitrate,
                    isFallback = (mime != preferredMime || targetFps != fps)
                )
            }
        }

        // Guaranteed mid/low-tier hardware fallbacks (fixes Error 0xfffffc0e / -1010 on 60Hz chips)
        val (w720, h720) = scaledDimensions(720)
        candidates += VideoCandidate(MediaFormat.MIMETYPE_VIDEO_AVC, w720, h720, 60.coerceAtMost(fps), 8_000_000, isFallback = true)
        candidates += VideoCandidate(MediaFormat.MIMETYPE_VIDEO_AVC, w720, h720, 30, 6_000_000, isFallback = true)

        val (w480, h480) = scaledDimensions(480)
        candidates += VideoCandidate(MediaFormat.MIMETYPE_VIDEO_AVC, w480, h480, 30, 4_000_000, isFallback = true)

        val distinctCandidates = candidates.distinctBy { "${it.mime}|${it.w}x${it.h}@${it.fps}|${it.bitrate}" }
        var lastError: Throwable? = null

        for (c in distinctCandidates) {
            var codec: MediaCodec? = null
            var surface: Surface? = null
            try {
                val pair = configureVideoCodec(c.mime, c.w, c.h, c.fps, c.bitrate)
                codec = pair.first
                surface = pair.second
                configuredWidth = c.w
                configuredHeight = c.h
                configuredFps = c.fps
                didFallbackVideoConfig = c.isFallback
                return pair
            } catch (t: Throwable) {
                lastError = t
                runCatching { surface?.release() }
                runCatching { codec?.release() }
            }
        }

        throw lastError ?: IllegalStateException("No compatible video encoder found")
    }

    private fun configureVideoCodec(
        mime: String,
        targetW: Int,
        targetH: Int,
        targetFps: Int,
        targetBitrate: Int
    ): Pair<MediaCodec, Surface> {
        val videoFormat = MediaFormat.createVideoFormat(mime, targetW, targetH).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, targetBitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, targetFps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            setLong(MediaFormat.KEY_REPEAT_PREVIOUS_FRAME_AFTER, 100_000L)
            // Intentionally omit KEY_OPERATING_RATE: many Android 60Hz/MediaTek/Kirin encoders reject it with Error 0xfffffc0e (-1010).
        }
        val codec = MediaCodec.createEncoderByType(mime)
        codec.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val surface = codec.createInputSurface()
        codec.start()
        return codec to surface
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    @SuppressLint("MissingPermission")
    private fun createInternalAudioRecord(
        projection: MediaProjection,
        format: AudioFormat,
        minBuf: Int
    ): AudioRecord? {
        return runCatching {
            val config = AudioPlaybackCaptureConfiguration.Builder(projection)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                .build()

            AudioRecord.Builder()
                .setAudioFormat(format)
                .setBufferSizeInBytes(minBuf * 2)
                .setAudioPlaybackCaptureConfig(config)
                .build()
                .takeIf { it.state == AudioRecord.STATE_INITIALIZED }
                ?.apply { startRecording() }
        }.getOrNull()
    }

    fun pause() {
        synchronized(pauseLock) {
            if (!isPaused.getAndSet(true)) {
                pauseStartNs = System.nanoTime()
            }
        }
    }

    fun resume() {
        synchronized(pauseLock) {
            if (isPaused.getAndSet(false)) {
                if (pauseStartNs > 0L) {
                    totalPausedNs += (System.nanoTime() - pauseStartNs).coerceAtLeast(0L)
                    pauseStartNs = 0L
                }
            }
        }
    }

    private fun startThreads(sampleRate: Int) {
        videoDrainThread = thread(name = "ScreenVideoDrain") {
            drainVideoEncoder()
        }
        if (activeAudioTrack) {
            audioFeedThread = thread(name = "ScreenAudioFeed") {
                feedAudioEncoder(sampleRate, selectedAudioChannels)
            }
            audioDrainThread = thread(name = "ScreenAudioDrain") {
                drainAudioEncoder()
            }
        }
    }

    private fun drainVideoEncoder() {
        val codec = videoEncoder ?: return
        val bufferInfo = MediaCodec.BufferInfo()

        while (isDraining.get()) {
            val outIndex = runCatching { codec.dequeueOutputBuffer(bufferInfo, 10_000L) }.getOrDefault(-1)
            when {
                outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    synchronized(muxerLock) {
                        if (videoTrackIndex == -1) {
                            videoTrackIndex = runCatching { muxer?.addTrack(codec.outputFormat) ?: -1 }.getOrDefault(-1)
                            tryStartMuxerLocked()
                        }
                    }
                }
                outIndex >= 0 -> {
                    val encodedData = codec.getOutputBuffer(outIndex)
                    if (encodedData != null && bufferInfo.size > 0 &&
                        (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                    ) {
                        if (!isPaused.get()) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            val rawPtsUs = if (bufferInfo.presentationTimeUs >= 0L) {
                                bufferInfo.presentationTimeUs
                            } else {
                                ((System.nanoTime() - sessionWallStartNs) / 1000L).coerceAtLeast(0L)
                            }
                            // Critical fix: subtract first frame's raw uptime PTS so MP4 starts cleanly at 00:00:00
                            val normalizedPtsUs = videoPtsNormalizer.normalize(
                                rawPtsUs = rawPtsUs,
                                totalPausedUs = totalPausedNs / 1000L
                            )
                            bufferInfo.presentationTimeUs = normalizedPtsUs

                            synchronized(muxerLock) {
                                if (muxerStarted && videoTrackIndex >= 0) {
                                    val wrote = runCatching {
                                        muxer?.writeSampleData(videoTrackIndex, encodedData, bufferInfo)
                                    }.isSuccess
                                    if (wrote) videoSampleCount.incrementAndGet()
                                } else if (!muxerStarted) {
                                    queuePendingSampleLocked(pendingVideoSamples, encodedData, bufferInfo, keepFirstKeyframe = true)
                                    tryStartMuxerLocked()
                                }
                            }
                        }
                    }
                    runCatching { codec.releaseOutputBuffer(outIndex, false) }
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }
    }

    private fun feedAudioEncoder(sampleRate: Int, channelCount: Int) {
        val codec = audioEncoder ?: return
        val safeChannels = channelCount.coerceAtLeast(1)
        val framesPerChunk = 1024
        val shortsPerRead = framesPerChunk * safeChannels
        val internalBuf = ShortArray(shortsPerRead)
        val micBuf = ShortArray(shortsPerRead)
        val mixedBytes = ByteArray(shortsPerRead * 2)
        val chunkDurationMs = ((framesPerChunk * 1000L) / sampleRate.coerceAtLeast(8000)).coerceAtLeast(10L)
        var totalFramesSent = 0L

        while (isCapturing.get()) {
            val hasInternal = internalAudioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING
            val hasMic = micAudioRecord?.recordingState == AudioRecord.RECORDSTATE_RECORDING

            val internalRead = if (hasInternal) {
                runCatching { internalAudioRecord?.read(internalBuf, 0, shortsPerRead) ?: 0 }.getOrDefault(0)
            } else 0

            val micRead = if (hasMic) {
                runCatching { micAudioRecord?.read(micBuf, 0, shortsPerRead) ?: 0 }.getOrDefault(0)
            } else 0

            if (isPaused.get()) {
                runCatching { Thread.sleep(15) }
                continue
            }

            val actualShorts = maxOf(internalRead, micRead)
            val validShorts = if (actualShorts > 0) {
                actualShorts.coerceAtMost(shortsPerRead)
            } else {
                // No live samples returned right now; pace silence strictly to real chunk duration
                runCatching { Thread.sleep(chunkDurationMs) }
                shortsPerRead
            }
            val validBytes = validShorts * 2

            val bb = ByteBuffer.wrap(mixedBytes, 0, validBytes).order(ByteOrder.LITTLE_ENDIAN)
            var sumSq = 0.0
            for (i in 0 until validShorts) {
                val s1 = if (i < internalRead) internalBuf[i].toInt() else 0
                val s2 = if (i < micRead) micBuf[i].toInt() else 0
                val mixed = (s1 + s2).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                bb.putShort(mixed)
                val norm = mixed / 32768.0
                sumSq += norm * norm
            }
            val nowMs = System.currentTimeMillis()
            if (nowMs - lastLevelEmitMs >= 55L) {
                lastLevelEmitMs = nowMs
                val rms = kotlin.math.sqrt(sumSq / validShorts.coerceAtLeast(1)).toFloat()
                val boosted = (rms * 3.8f).coerceIn(0f, 1f)
                ScreenRecordStateHolder.updateAudioLevel(boosted)
            }

            val inIndex = runCatching { codec.dequeueInputBuffer(10_000L) }.getOrDefault(-1)
            if (inIndex >= 0) {
                val inputBuffer = codec.getInputBuffer(inIndex)
                inputBuffer?.clear()
                inputBuffer?.put(mixedBytes, 0, validBytes)
                val ptsUs = (totalFramesSent * 1_000_000L) / sampleRate.coerceAtLeast(8000)
                val framesInThisChunk = (validShorts / safeChannels).coerceAtLeast(1)
                totalFramesSent += framesInThisChunk
                runCatching {
                    codec.queueInputBuffer(inIndex, 0, validBytes, ptsUs, 0)
                }
            }
        }
        ScreenRecordStateHolder.updateAudioLevel(0f)

        val eosIndex = runCatching { codec.dequeueInputBuffer(25_000L) }.getOrDefault(-1)
        if (eosIndex >= 0) {
            runCatching {
                codec.queueInputBuffer(
                    eosIndex,
                    0,
                    0,
                    (totalFramesSent * 1_000_000L) / sampleRate.coerceAtLeast(8000),
                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                )
            }
        }
    }

    private fun drainAudioEncoder() {
        val codec = audioEncoder ?: return
        val bufferInfo = MediaCodec.BufferInfo()

        while (isDraining.get()) {
            val outIndex = runCatching { codec.dequeueOutputBuffer(bufferInfo, 10_000L) }.getOrDefault(-1)
            when {
                outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    synchronized(muxerLock) {
                        if (audioTrackIndex == -1) {
                            audioTrackIndex = runCatching { muxer?.addTrack(codec.outputFormat) ?: -1 }.getOrDefault(-1)
                            tryStartMuxerLocked()
                        }
                    }
                }
                outIndex >= 0 -> {
                    val encodedData = codec.getOutputBuffer(outIndex)
                    if (encodedData != null && bufferInfo.size > 0 &&
                        (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                    ) {
                        if (!isPaused.get()) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            val normalizedPtsUs = audioPtsNormalizer.normalize(
                                rawPtsUs = bufferInfo.presentationTimeUs.coerceAtLeast(0L),
                                totalPausedUs = 0L // feedAudioEncoder pauses frame counter directly
                            )
                            bufferInfo.presentationTimeUs = normalizedPtsUs

                            synchronized(muxerLock) {
                                if (muxerStarted && audioTrackIndex >= 0) {
                                    val wrote = runCatching {
                                        muxer?.writeSampleData(audioTrackIndex, encodedData, bufferInfo)
                                    }.isSuccess
                                    if (wrote) audioSampleCount.incrementAndGet()
                                } else if (!muxerStarted) {
                                    queuePendingSampleLocked(pendingAudioSamples, encodedData, bufferInfo, keepFirstKeyframe = false)
                                    tryStartMuxerLocked()
                                }
                            }
                        }
                    }
                    runCatching { codec.releaseOutputBuffer(outIndex, false) }
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }
    }

    private fun queuePendingSampleLocked(
        queue: ArrayDeque<PendingSample>,
        encodedData: ByteBuffer,
        info: MediaCodec.BufferInfo,
        keepFirstKeyframe: Boolean
    ) {
        if (queue.size >= 240) {
            if (keepFirstKeyframe && queue.size >= 2) {
                val first = queue.removeFirst()
                queue.removeFirst()
                queue.addFirst(first)
            } else if (!keepFirstKeyframe) {
                queue.removeFirst()
            } else {
                return
            }
        }
        val copy = ByteBuffer.allocate(info.size)
        val dup = encodedData.duplicate()
        dup.position(info.offset)
        dup.limit(info.offset + info.size)
        copy.put(dup)
        copy.flip()

        val infoCopy = MediaCodec.BufferInfo().apply {
            set(0, info.size, info.presentationTimeUs, info.flags)
        }
        queue.addLast(PendingSample(copy, infoCopy))
    }

    private fun tryStartMuxerLocked() {
        if (muxerStarted) return
        val videoReady = videoTrackIndex >= 0 && pendingVideoSamples.isNotEmpty()
        val audioReady = !activeAudioTrack || (audioTrackIndex >= 0 && pendingAudioSamples.isNotEmpty())
        if (!videoReady || !audioReady) return

        val started = runCatching {
            muxer?.start()
            true
        }.getOrDefault(false)
        if (!started) return
        muxerStarted = true

        while (pendingVideoSamples.isNotEmpty()) {
            val sample = pendingVideoSamples.removeFirst()
            val wrote = runCatching {
                muxer?.writeSampleData(videoTrackIndex, sample.buffer, sample.info)
            }.isSuccess
            if (wrote) videoSampleCount.incrementAndGet()
        }

        if (activeAudioTrack && audioTrackIndex >= 0) {
            while (pendingAudioSamples.isNotEmpty()) {
                val sample = pendingAudioSamples.removeFirst()
                val wrote = runCatching {
                    muxer?.writeSampleData(audioTrackIndex, sample.buffer, sample.info)
                }.isSuccess
                if (wrote) audioSampleCount.incrementAndGet()
            }
        }
    }

    /**
     * Stops encoders and safely finalizes MediaMuxer ONLY when muxerStarted is true (which itself
     * guarantees every added track already received >= 1 sample from tryStartMuxerLocked()).
     */
    fun stopAndRelease(): Boolean {
        val wasActive = isCapturing.get() || isDraining.get()
        if (!wasActive) return false

        // Unpause before stopping so pending frames/EOS flush cleanly
        resume()

        // Allow up to 250ms for initial video+audio samples if stopped almost instantaneously
        val waitDeadline = System.currentTimeMillis() + 250L
        while (!muxerStarted && System.currentTimeMillis() < waitDeadline) {
            runCatching { Thread.sleep(20) }
        }

        isCapturing.set(false)
        runCatching { audioFeedThread?.join(700) }
        runCatching { videoEncoder?.signalEndOfInputStream() }

        runCatching { videoDrainThread?.join(1500) }
        runCatching { audioDrainThread?.join(1000) }
        isDraining.set(false)

        runCatching { internalAudioRecord?.stop() }
        runCatching { internalAudioRecord?.release() }
        internalAudioRecord = null
        runCatching { micAudioRecord?.stop() }
        runCatching { micAudioRecord?.release() }
        micAudioRecord = null

        runCatching { videoEncoder?.stop() }
        runCatching { videoEncoder?.release() }
        videoEncoder = null
        runCatching { audioEncoder?.stop() }
        runCatching { audioEncoder?.release() }
        audioEncoder = null
        runCatching { inputSurface?.release() }
        inputSurface = null

        var finalizedValidFile = false
        synchronized(muxerLock) {
            pendingVideoSamples.clear()
            pendingAudioSamples.clear()
            val hasRequiredVideoSamples = videoTrackIndex >= 0 && videoSampleCount.get() > 0
            val hasRequiredAudioSamples = !activeAudioTrack || (audioTrackIndex >= 0 && audioSampleCount.get() > 0)
            if (muxerStarted && hasRequiredVideoSamples && hasRequiredAudioSamples) {
                finalizedValidFile = runCatching {
                    muxer?.stop()
                    true
                }.getOrDefault(false)
            }
            runCatching { muxer?.release() }
            muxer = null
            muxerStarted = false
        }
        return finalizedValidFile
    }
}
