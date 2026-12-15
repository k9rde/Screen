package com.example.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.model.AppUpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

class AppUpdateChecker(private val context: Context) {

    companion object {
        private const val REPO_OWNER = "k9rde"
        private const val REPO_NAME = "Screen"
        private const val PAGES_VERSION_URL = "https://$REPO_OWNER.github.io/$REPO_NAME/version.json"
        private const val GITHUB_RELEASES_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
        private const val APK_FILE_NAME = "Screen-update.apk"

        fun isRemoteVersionNewer(
            remoteVersionName: String,
            remoteVersionCode: Int,
            localVersionName: String,
            localVersionCode: Int
        ): Boolean {
            val remoteParts = parseSemanticParts(remoteVersionName)
            val localParts = parseSemanticParts(localVersionName)
            for (i in 0 until 3) {
                if (remoteParts[i] > localParts[i]) return true
                if (remoteParts[i] < localParts[i]) return false
            }
            return remoteVersionCode > localVersionCode
        }

        private fun parseSemanticParts(version: String): List<Int> {
            val clean = version.trim().removePrefix("v").substringBefore("-")
            val segments = clean.split(".")
            return List(3) { idx ->
                segments.getOrNull(idx)?.filter { it.isDigit() }?.toIntOrNull() ?: 0
            }
        }
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    sealed interface CheckResult {
        data class UpdateAvailable(val info: AppUpdateInfo) : CheckResult
        data class UpToDate(val currentVersion: String) : CheckResult
        data class Failure(val message: String) : CheckResult
    }

    suspend fun checkForUpdate(): CheckResult = withContext(Dispatchers.IO) {
        val timestamp = System.currentTimeMillis()
        val primaryUrl = "$PAGES_VERSION_URL?t=$timestamp"

        val remoteInfo = fetchFromVersionJson(primaryUrl)
            ?: fetchFromGitHubReleases("$GITHUB_RELEASES_API?t=$timestamp")
            ?: return@withContext CheckResult.Failure("تعذر الاتصال بخادم التحديثات. تحقق من اتصالك بالإنترنت وحاول مجدداً.")

        val isNewer = isRemoteVersionNewer(
            remoteVersionName = remoteInfo.versionName,
            remoteVersionCode = remoteInfo.versionCode,
            localVersionName = BuildConfig.VERSION_NAME,
            localVersionCode = BuildConfig.VERSION_CODE
        )

        if (isNewer) {
            CheckResult.UpdateAvailable(remoteInfo)
        } else {
            CheckResult.UpToDate(BuildConfig.VERSION_NAME)
        }
    }

    private fun fetchFromVersionJson(url: String): AppUpdateInfo? {
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .header("Pragma", "no-cache")
                .header("Expires", "0")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string() ?: return@use null
                val json = JSONObject(body)
                val changelogArray = json.optJSONArray("changelog") ?: JSONArray()
                val notes = buildList {
                    for (i in 0 until changelogArray.length()) {
                        val line = changelogArray.optString(i).trim()
                        if (line.isNotEmpty()) add(line)
                    }
                }
                AppUpdateInfo(
                    versionCode = json.optInt("versionCode", 0),
                    versionName = json.optString("versionName", "1.0.0").removePrefix("v"),
                    releaseDate = json.optString("releaseDate", "—"),
                    apkSizeMb = json.optString("apkSizeMb", "—"),
                    apkUrl = json.optString("apkUrl", "https://$REPO_OWNER.github.io/$REPO_NAME/Screen.apk"),
                    releasePageUrl = json.optString("releasePageUrl", "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest"),
                    changelog = notes.ifEmpty { listOf("تحسينات في الأداء والاستقرار العام للتطبيق.") }
                )
            }
        }.getOrNull()
    }

    private fun fetchFromGitHubReleases(url: String): AppUpdateInfo? {
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.github+json")
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .header("Pragma", "no-cache")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string() ?: return@use null
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "").removePrefix("v").ifBlank { "1.0.0" }
                val publishedAt = json.optString("published_at", "").take(10).ifBlank { "—" }
                val assets = json.optJSONArray("assets") ?: JSONArray()

                var apkDownloadUrl = ""
                var apkSizeStr = "—"
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkDownloadUrl = asset.optString("browser_download_url", "")
                        val bytes = asset.optLong("size", 0L)
                        if (bytes > 0L) {
                            apkSizeStr = String.format(Locale.US, "%.1f", bytes / (1024.0 * 1024.0))
                        }
                        break
                    }
                }
                if (apkDownloadUrl.isBlank()) return@use null

                val rawNotes = json.optString("body", "")
                    .lines()
                    .map { it.trim().removePrefix("- ").removePrefix("* ").trim() }
                    .filter { it.isNotEmpty() && !it.startsWith("Full Changelog", ignoreCase = true) }
                    .take(6)

                AppUpdateInfo(
                    versionCode = BuildConfig.VERSION_CODE + 1,
                    versionName = tag,
                    releaseDate = publishedAt,
                    apkSizeMb = apkSizeStr,
                    apkUrl = apkDownloadUrl,
                    releasePageUrl = json.optString("html_url", "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest"),
                    changelog = rawNotes.ifEmpty { listOf("إصدار جديد متاح عبر GitHub Releases.") }
                )
            }
        }.getOrNull()
    }

    suspend fun downloadApk(
        info: AppUpdateInfo,
        onProgress: (progress: Float, downloadedMb: String, totalMb: String) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val timestamp = System.currentTimeMillis()
            val separator = if (info.apkUrl.contains("?")) "&" else "?"
            val requestUrl = "${info.apkUrl}${separator}t=$timestamp"

            val request = Request.Builder()
                .url(requestUrl)
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .header("Pragma", "no-cache")
                .build()

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val targetFile = File(updatesDir, APK_FILE_NAME)
            if (targetFile.exists()) targetFile.delete()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("فشل التنزيل (رمز الاستجابة ${response.code})")
                }
                val contentType = response.header("Content-Type").orEmpty()
                if (contentType.contains("text/html", ignoreCase = true)) {
                    error("الرابط أعاد صفحة HTML بدلاً من ملف APK صالح.")
                }

                val body = response.body ?: error("استجابة خادم التنزيل فارغة.")
                val totalBytes = body.contentLength()
                val totalMbStr = if (totalBytes > 0) {
                    String.format(Locale.US, "%.1f", totalBytes / (1024.0 * 1024.0))
                } else {
                    info.apkSizeMb
                }

                body.byteStream().use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var bytesCopied = 0L
                        var lastEmitTime = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            bytesCopied += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitTime >= 60L || bytesCopied == totalBytes) {
                                lastEmitTime = now
                                val progress = if (totalBytes > 0) {
                                    (bytesCopied.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                } else 0.5f
                                val dlMb = String.format(Locale.US, "%.1f", bytesCopied / (1024.0 * 1024.0))
                                onProgress(progress, dlMb, totalMbStr)
                            }
                        }
                        output.flush()
                    }
                }
            }

            verifyDownloadedApk(targetFile)
            targetFile
        }
    }

    private fun verifyDownloadedApk(file: File) {
        if (!file.exists() || file.length() < 1024L) {
            error("ملف التحديث غير مكتمل أو تالف.")
        }
        // Check ZIP/APK magic header ('P', 'K')
        val magic = ByteArray(2)
        FileInputStream(file).use { fis ->
            val read = fis.read(magic)
            if (read < 2 || magic[0] != 0x50.toByte() || magic[1] != 0x4B.toByte()) {
                file.delete()
                error("الملف الذي تم تنزيله ليس حزمة APK صالحة (ترويسة PK مفقودة).")
            }
        }

        // Verify matching packageName and strictly newer versionCode
        val pm = context.packageManager
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(file.absolutePath, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(file.absolutePath, 0)
        } ?: run {
            file.delete()
            error("تعذر قراءة بيانات حزمة التحديث.")
        }

        if (pkgInfo.packageName != context.packageName) {
            file.delete()
            error("معرف الحزمة غير مطابق (${pkgInfo.packageName})، تم إلغاء التثبيت حمايةً لجهازك.")
        }

        val archiveVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.versionCode.toLong()
        }
        if (archiveVersionCode <= BuildConfig.VERSION_CODE.toLong()) {
            file.delete()
            error("إصدار الحزمة المنزلة ($archiveVersionCode) ليس أحدث من الإصدار المثبت حالياً.")
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun buildInstallPermissionIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                android.net.Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildInstallApkIntent(apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", apkFile)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

}
