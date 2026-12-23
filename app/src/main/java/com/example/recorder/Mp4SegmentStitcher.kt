package com.example.recorder

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.io.FileDescriptor
import java.nio.ByteBuffer

object Mp4SegmentStitcher {

    fun stitchSegments(
        segments: List<File>,
        outputFd: FileDescriptor?,
        outputPath: String?
    ): Boolean {
        val validFiles = segments.filter { it.exists() && it.length() > 1024L }
        if (validFiles.isEmpty()) return false

        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var wroteVideo = false
        var wroteAudio = false
        var videoTrackOut = -1
        var audioTrackOut = -1

        return try {
            var videoFormatTemplate: MediaFormat? = null
            var audioFormatTemplate: MediaFormat? = null
            var hasAnyVideoSample = false
            var hasAnyAudioSample = false

            val probeBuffer = ByteBuffer.allocate(256 * 1024)
            for (file in validFiles) {
                val probeExtractor = MediaExtractor()
                try {
                    probeExtractor.setDataSource(file.absolutePath)
                    var vTrack = -1
                    var aTrack = -1
                    for (i in 0 until probeExtractor.trackCount) {
                        val format = probeExtractor.getTrackFormat(i)
                        val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                        if (mime.startsWith("video/") && vTrack == -1) {
                            vTrack = i
                            if (videoFormatTemplate == null) videoFormatTemplate = format
                        } else if (mime.startsWith("audio/") && aTrack == -1) {
                            aTrack = i
                            if (audioFormatTemplate == null) audioFormatTemplate = format
                        }
                    }
                    if (!hasAnyVideoSample && vTrack >= 0) {
                        probeExtractor.selectTrack(vTrack)
                        if (probeExtractor.readSampleData(probeBuffer, 0) > 0) {
                            hasAnyVideoSample = true
                        }
                        probeExtractor.unselectTrack(vTrack)
                    }
                    if (!hasAnyAudioSample && aTrack >= 0) {
                        probeExtractor.selectTrack(aTrack)
                        if (probeExtractor.readSampleData(probeBuffer, 0) > 0) {
                            hasAnyAudioSample = true
                        }
                        probeExtractor.unselectTrack(aTrack)
                    }
                } catch (_: Exception) {
                    // Ignore unreadable segment in probe pass
                } finally {
                    runCatching { probeExtractor.release() }
                }
                if (hasAnyVideoSample && (audioFormatTemplate == null || hasAnyAudioSample)) break
            }

            if (!hasAnyVideoSample && !hasAnyAudioSample) return false

            muxer = when {
                outputFd != null -> MediaMuxer(outputFd, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                outputPath != null -> MediaMuxer(outputPath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                else -> return false
            }

            if (hasAnyVideoSample && videoFormatTemplate != null) {
                videoTrackOut = muxer.addTrack(videoFormatTemplate)
            }
            if (hasAnyAudioSample && audioFormatTemplate != null) {
                audioTrackOut = muxer.addTrack(audioFormatTemplate)
            }

            if (videoTrackOut == -1 && audioTrackOut == -1) return false
            muxer.start()
            muxerStarted = true

            val buffer = ByteBuffer.allocate(512 * 1024)
            val bufferInfo = MediaCodec.BufferInfo()
            var videoTimeOffsetUs = 0L
            var audioTimeOffsetUs = 0L

            for (file in validFiles) {
                val extractor = MediaExtractor()
                try {
                    extractor.setDataSource(file.absolutePath)
                    var vIn = -1
                    var aIn = -1
                    for (i in 0 until extractor.trackCount) {
                        val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
                        if (mime.startsWith("video/") && vIn == -1) vIn = i
                        else if (mime.startsWith("audio/") && aIn == -1) aIn = i
                    }

                    var maxVideoPtsInSeg = 0L
                    var maxAudioPtsInSeg = 0L

                    if (vIn >= 0 && videoTrackOut >= 0) {
                        val videoNormalizer = TrackPtsNormalizer()
                        extractor.selectTrack(vIn)
                        while (true) {
                            val sampleSize = extractor.readSampleData(buffer, 0)
                            if (sampleSize < 0) break
                            if (sampleSize == 0) {
                                extractor.advance()
                                continue
                            }
                            val localPts = videoNormalizer.normalize(extractor.sampleTime.coerceAtLeast(0L), 0L)
                            if (localPts > maxVideoPtsInSeg) maxVideoPtsInSeg = localPts
                            bufferInfo.offset = 0
                            bufferInfo.size = sampleSize
                            bufferInfo.presentationTimeUs = videoTimeOffsetUs + localPts
                            bufferInfo.flags = extractor.sampleFlags
                            muxer.writeSampleData(videoTrackOut, buffer, bufferInfo)
                            wroteVideo = true
                            extractor.advance()
                        }
                        extractor.unselectTrack(vIn)
                    }

                    if (aIn >= 0 && audioTrackOut >= 0) {
                        val audioNormalizer = TrackPtsNormalizer()
                        extractor.selectTrack(aIn)
                        while (true) {
                            val sampleSize = extractor.readSampleData(buffer, 0)
                            if (sampleSize < 0) break
                            if (sampleSize == 0) {
                                extractor.advance()
                                continue
                            }
                            val localPts = audioNormalizer.normalize(extractor.sampleTime.coerceAtLeast(0L), 0L)
                            if (localPts > maxAudioPtsInSeg) maxAudioPtsInSeg = localPts
                            bufferInfo.offset = 0
                            bufferInfo.size = sampleSize
                            bufferInfo.presentationTimeUs = audioTimeOffsetUs + localPts
                            bufferInfo.flags = extractor.sampleFlags
                            muxer.writeSampleData(audioTrackOut, buffer, bufferInfo)
                            wroteAudio = true
                            extractor.advance()
                        }
                        extractor.unselectTrack(aIn)
                    }

                    val segAdvance = maxOf(maxVideoPtsInSeg, maxAudioPtsInSeg) + 33_333L
                    videoTimeOffsetUs += segAdvance
                    audioTimeOffsetUs += segAdvance
                } catch (_: Exception) {
                    // Skip corrupted partial segment cleanly
                } finally {
                    runCatching { extractor.release() }
                }
            }

            val allAddedTracksHaveSamples =
                (videoTrackOut == -1 || wroteVideo) && (audioTrackOut == -1 || wroteAudio)
            if (muxerStarted && allAddedTracksHaveSamples) {
                muxer.stop()
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        } finally {
            runCatching { muxer?.release() }
        }
    }
}
