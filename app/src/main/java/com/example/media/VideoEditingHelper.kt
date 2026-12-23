package com.example.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import com.example.model.RecordedVideo
import com.example.model.RecorderSettings
import com.example.recorder.TrackPtsNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure Android SDK video trimmer (MediaExtractor + MediaMuxer) and crisp frame snapshot saver
 * (MediaMetadataRetriever) — zero broad storage permissions, zero external dependencies.
 */
object VideoEditingHelper {

    suspend fun trimVideo(
        context: Context,
        video: RecordedVideo,
        startMs: Long,
        endMs: Long,
        settings: RecorderSettings
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(endMs > startMs + 400L) { "Trim duration too short" }
            val srcUri = Uri.parse(video.uriString)
            val startUs = startMs * 1000L
            val endUs = endMs * 1000L

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outName = "Trim_$timestamp.mp4"

            val (outUri, outPfd, outFile) = prepareVideoOutput(context, outName, settings)
            val extractor = MediaExtractor()
            var muxer: MediaMuxer? = null
            var success = false

            try {
                val srcPfd = context.contentResolver.openFileDescriptor(srcUri, "r")
                    ?: error("Cannot open source video")
                srcPfd.use { fd ->
                    extractor.setDataSource(fd.fileDescriptor)
                }

                muxer = if (outPfd != null) {
                    MediaMuxer(outPfd.fileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                } else {
                    MediaMuxer(outFile!!.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                }

                val trackCount = extractor.trackCount
                val indexMap = HashMap<Int, Int>(trackCount)
                var bufferSize = 1024 * 1024

                for (i in 0 until trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                    if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                        extractor.selectTrack(i)
                        val dstTrack = muxer.addTrack(format)
                        indexMap[i] = dstTrack
                        if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                            bufferSize = maxOf(bufferSize, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                        }
                    }
                }
                require(indexMap.isNotEmpty()) { "No playable tracks found" }

                muxer.start()
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                val normalizers = HashMap<Int, TrackPtsNormalizer>(indexMap.size)

                val buffer = ByteBuffer.allocate(bufferSize)
                val bufferInfo = MediaCodec.BufferInfo()
                var wroteSamples = 0

                while (true) {
                    bufferInfo.offset = 0
                    bufferInfo.size = extractor.readSampleData(buffer, 0)
                    if (bufferInfo.size < 0) break

                    val sampleTime = extractor.sampleTime
                    if (sampleTime > endUs) break

                    val dstTrack = indexMap[extractor.sampleTrackIndex]
                    if (dstTrack != null && bufferInfo.size > 0) {
                        val normalizer = normalizers.getOrPut(dstTrack) { TrackPtsNormalizer() }
                        bufferInfo.presentationTimeUs = normalizer.normalize(sampleTime.coerceAtLeast(0L), 0L)
                        bufferInfo.flags = extractor.sampleFlags
                        muxer.writeSampleData(dstTrack, buffer, bufferInfo)
                        wroteSamples++
                    }
                    extractor.advance()
                }
                require(wroteSamples > 0) { "Empty trim output" }
                muxer.stop()
                success = true
            } finally {
                runCatching { extractor.release() }
                runCatching { muxer?.release() }
                runCatching { outPfd?.close() }
                if (success) {
                    finalizeVideoOutput(context, outUri, outFile)
                } else {
                    outUri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
                    outFile?.let { runCatching { it.delete() } }
                }
            }
            outName
        }
    }

    suspend fun captureFrameSnapshot(
        context: Context,
        video: RecordedVideo,
        positionMs: Long
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            val bitmap: Bitmap = try {
                retriever.setDataSource(context, Uri.parse(video.uriString))
                retriever.getFrameAtTime(
                    (positionMs * 1000L).coerceAtLeast(0L),
                    MediaMetadataRetriever.OPTION_CLOSEST
                ) ?: error("Unable to extract video frame")
            } finally {
                runCatching { retriever.release() }
            }

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "GlintRec_$timestamp.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/GlintRec")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(
                    MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                    values
                ) ?: error("Cannot create image entry")
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: error("Cannot write image stream")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "GlintRec").apply { mkdirs() }
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("image/png"), null)
            }
            bitmap.recycle()
            fileName
        }
    }

    private fun prepareVideoOutput(
        context: Context,
        fileName: String,
        settings: RecorderSettings
    ): Triple<Uri?, ParcelFileDescriptor?, File?> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && settings.writeStraightToGallery) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, settings.resolvedRelativePath() + "/Clips")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                values
            )
            if (uri != null) {
                val pfd = context.contentResolver.openFileDescriptor(uri, "rw")
                if (pfd != null) return Triple(uri, pfd, null)
            }
        }
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "Screen/Clips").apply { mkdirs() }
        return Triple(null, null, File(dir, fileName))
    }

    private fun finalizeVideoOutput(context: Context, uri: Uri?, file: File?) {
        if (uri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val retriever = MediaMetadataRetriever()
            val meta = try {
                retriever.setDataSource(context, uri)
                Triple(
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0,
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                )
            } catch (_: Exception) {
                Triple(0L, 0, 0)
            } finally {
                runCatching { retriever.release() }
            }
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
                if (meta.first > 0L) put(MediaStore.Video.Media.DURATION, meta.first)
                if (meta.second > 0 && meta.third > 0) {
                    put(MediaStore.Video.Media.WIDTH, meta.second)
                    put(MediaStore.Video.Media.HEIGHT, meta.third)
                }
            }
            runCatching { context.contentResolver.update(uri, values, null, null) }
        }
        if (file != null && file.exists() && file.length() > 0L) {
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("video/mp4"), null)
        }
    }
}
