package com.example.data

import android.content.ClipData
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.core.content.FileProvider
import com.example.model.RecordedVideo
import com.example.model.RecorderSettings
import com.example.model.StorageStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class RecordingsRepository(private val context: Context) {

    private val thumbnailCache = object : LruCache<String, Bitmap>(32) {}

    fun computeStorageStats(estimatedBitrateBps: Int): StorageStats {
        return runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val available = stat.availableBlocksLong * stat.blockSizeLong
            val total = stat.blockCountLong * stat.blockSizeLong
            val bytesPerSecond = (estimatedBitrateBps.coerceAtLeast(4_000_000) / 8L)
            val remainingMinutes = ((available / bytesPerSecond) / 60L).toInt().coerceAtLeast(0)
            StorageStats(available, total, remainingMinutes)
        }.getOrElse {
            StorageStats(0L, 1L, 0)
        }
    }

    suspend fun loadRecordings(
        includeOlder: Boolean,
        settings: RecorderSettings = RecorderSettings()
    ): List<RecordedVideo> = withContext(Dispatchers.IO) {
        val list = mutableListOf<RecordedVideo>()
        val resolver = context.contentResolver

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = mutableListOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projection.add(MediaStore.Video.Media.RELATIVE_PATH)
        }

        val activeRel = settings.resolvedRelativePath()
        val selection: String
        val selectionArgs: Array<String>
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (includeOlder) {
                selection = "${MediaStore.Video.Media.RELATIVE_PATH} LIKE ? OR ${MediaStore.Video.Media.RELATIVE_PATH} LIKE ? OR ${MediaStore.Video.Media.RELATIVE_PATH} LIKE ? OR ${MediaStore.Video.Media.DISPLAY_NAME} LIKE ? OR ${MediaStore.Video.Media.DISPLAY_NAME} LIKE ?"
                selectionArgs = arrayOf("%Movies/Screen%", "%DCIM/Screen%", "%$activeRel%", "Screen_%", "Clip_%")
            } else {
                selection = "${MediaStore.Video.Media.RELATIVE_PATH} LIKE ? OR ${MediaStore.Video.Media.RELATIVE_PATH} LIKE ?"
                selectionArgs = arrayOf("%$activeRel%", "%Movies/Screen%")
            }
        } else {
            selection = "${MediaStore.Video.Media.DISPLAY_NAME} LIKE ? OR ${MediaStore.Video.Media.DISPLAY_NAME} LIKE ?"
            selectionArgs = arrayOf("Screen_%", "Clip_%")
        }

        runCatching {
            resolver.query(
                collection,
                projection.toTypedArray(),
                selection,
                selectionArgs,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(collection, id)
                    val size = cursor.getLong(sizeCol)
                    if (size <= 0L) continue
                    val name = cursor.getString(nameCol) ?: "Screen_Video.mp4"
                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol).orEmpty() else ""
                    val isClip = name.startsWith("Clip_", ignoreCase = true) ||
                        relPath.contains("Clips", ignoreCase = true)
                    val rawDuration = cursor.getLong(durCol)
                    val rawWidth = cursor.getInt(widthCol)
                    val rawHeight = cursor.getInt(heightCol)
                    val needsMetaFallback = rawDuration <= 0L ||
                        rawWidth <= 0 ||
                        rawHeight <= 0 ||
                        rawDuration > 12L * 3600L * 1000L
                    val resolvedMeta = if (needsMetaFallback) {
                        extractUriMetadata(uri)
                    } else {
                        Triple(rawDuration, rawWidth, rawHeight)
                    }
                    list.add(
                        RecordedVideo(
                            id = id,
                            uriString = uri.toString(),
                            displayName = name,
                            durationMs = if (resolvedMeta.first > 0L) resolvedMeta.first else rawDuration.coerceAtLeast(0L),
                            sizeBytes = size,
                            dateAddedSeconds = cursor.getLong(dateCol),
                            width = if (resolvedMeta.second > 0) resolvedMeta.second else rawWidth,
                            height = if (resolvedMeta.third > 0) resolvedMeta.third else rawHeight,
                            isClip = isClip
                        )
                    )
                }
            }
        }

        // Also scan any user-selected SAF tree directory if configured
        val safUriRaw = settings.safTreeUri
        if (!safUriRaw.isNullOrBlank()) {
            loadFromSafTree(Uri.parse(safUriRaw), list)
        }

        // Also scan app-private fallback movies directory
        val appMoviesDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "Screen")
        if (appMoviesDir.exists()) {
            appMoviesDir.walkTopDown()
                .filter { it.isFile && it.extension.equals("mp4", ignoreCase = true) && it.length() > 0L }
                .sortedByDescending { it.lastModified() }
                .forEach { file ->
                    if (list.none { it.displayName == file.name }) {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
                        val meta = extractUriMetadata(uri)
                        val isClip = file.name.startsWith("Clip_", ignoreCase = true) ||
                            file.parentFile?.name.equals("Clips", ignoreCase = true)
                        list.add(
                            RecordedVideo(
                                id = file.absolutePath.hashCode().toLong(),
                                uriString = uri.toString(),
                                displayName = file.name,
                                durationMs = meta.first,
                                sizeBytes = file.length(),
                                dateAddedSeconds = file.lastModified() / 1000L,
                                width = meta.second,
                                height = meta.third,
                                isClip = isClip
                            )
                        )
                    }
                }
        }

        list.sortedByDescending { it.dateAddedSeconds }
    }

    private fun loadFromSafTree(treeUri: Uri, targetList: MutableList<RecordedVideo>) {
        runCatching {
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
            val proj = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            )
            context.contentResolver.query(childrenUri, proj, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
                val modIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    val docId = cursor.getString(idIdx) ?: continue
                    val name = cursor.getString(nameIdx) ?: continue
                    val mime = cursor.getString(mimeIdx).orEmpty()
                    val size = cursor.getLong(sizeIdx)
                    val lastMod = cursor.getLong(modIdx)
                    val isVideo = mime.startsWith("video/") || name.endsWith(".mp4", ignoreCase = true)
                    if (!isVideo || size <= 0L) continue
                    if (targetList.any { it.displayName == name && it.sizeBytes == size }) continue

                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    val meta = extractUriMetadata(docUri)
                    targetList.add(
                        RecordedVideo(
                            id = docUri.toString().hashCode().toLong(),
                            uriString = docUri.toString(),
                            displayName = name,
                            durationMs = meta.first,
                            sizeBytes = size,
                            dateAddedSeconds = lastMod / 1000L,
                            width = meta.second,
                            height = meta.third,
                            isClip = name.startsWith("Clip_", ignoreCase = true)
                        )
                    )
                }
            }
        }
    }

    private fun extractUriMetadata(uri: Uri): Triple<Long, Int, Int> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            Triple(dur, w, h)
        } catch (_: Exception) {
            Triple(0L, 0, 0)
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun loadThumbnail(uriString: String): Bitmap? = withContext(Dispatchers.IO) {
        thumbnailCache.get(uriString)?.let { return@withContext it }
        val uri = Uri.parse(uriString)
        val isMediaStoreUri = uri.scheme == ContentResolver.SCHEME_CONTENT &&
            !uriString.contains(".provider") &&
            !DocumentsContract.isDocumentUri(context, uri)
        val bitmap = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && isMediaStoreUri) {
                context.contentResolver.loadThumbnail(uri, Size(480, 320), null)
            } else {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.getFrameAtTime(0L)
                } finally {
                    runCatching { retriever.release() }
                }
            }
        }.getOrNull()
        if (bitmap != null) {
            thumbnailCache.put(uriString, bitmap)
        }
        bitmap
    }

    suspend fun deleteVideo(video: RecordedVideo): Boolean = withContext(Dispatchers.IO) {
        thumbnailCache.remove(video.uriString)
        val uri = Uri.parse(video.uriString)
        if (video.uriString.contains(".provider")) {
            val baseDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "Screen")
            val candidate = if (video.isClip) File(File(baseDir, "Clips"), video.displayName) else File(baseDir, video.displayName)
            return@withContext candidate.delete() || File(baseDir, video.displayName).delete()
        }
        if (DocumentsContract.isDocumentUri(context, uri)) {
            return@withContext runCatching {
                DocumentsContract.deleteDocument(context.contentResolver, uri)
            }.getOrDefault(false)
        }
        runCatching {
            context.contentResolver.delete(uri, null, null) > 0
        }.getOrDefault(false)
    }

    suspend fun renameVideo(video: RecordedVideo, newNameRaw: String): Boolean = withContext(Dispatchers.IO) {
        val cleanName = newNameRaw.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
        if (cleanName.isBlank()) return@withContext false
        val finalName = if (cleanName.endsWith(".mp4", ignoreCase = true)) cleanName else "$cleanName.mp4"

        if (video.uriString.contains(".provider")) {
            val baseDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "Screen")
            val parent = if (video.isClip) File(baseDir, "Clips") else baseDir
            val oldFile = File(parent, video.displayName)
            val newFile = File(parent, finalName)
            return@withContext oldFile.exists() && oldFile.renameTo(newFile)
        }

        val uri = Uri.parse(video.uriString)
        if (DocumentsContract.isDocumentUri(context, uri)) {
            return@withContext runCatching {
                DocumentsContract.renameDocument(context.contentResolver, uri, finalName) != null
            }.getOrDefault(false)
        }

        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, finalName)
        }
        runCatching {
            context.contentResolver.update(uri, values, null, null) > 0
        }.getOrDefault(false)
    }

    fun createShareIntent(video: RecordedVideo): Intent {
        val uri = Uri.parse(video.uriString)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(video.displayName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(shareIntent, video.displayName).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun createOpenInGalleryIntent(video: RecordedVideo): Intent {
        val uri = Uri.parse(video.uriString)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "video/mp4")
            clipData = ClipData.newRawUri(video.displayName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return Intent.createChooser(viewIntent, video.displayName).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
