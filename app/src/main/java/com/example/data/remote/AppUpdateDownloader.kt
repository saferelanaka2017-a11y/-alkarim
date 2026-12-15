package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed class AppUpdateDownloadState {
    data object Idle : AppUpdateDownloadState()
    data class Downloading(
        val versionName: String,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateDownloadState()

    data class ReadyToInstall(
        val versionName: String,
        val apkFilePath: String
    ) : AppUpdateDownloadState()

    data class NeedsInstallPermission(
        val versionName: String,
        val apkFilePath: String
    ) : AppUpdateDownloadState()

    data class Error(val messageAr: String) : AppUpdateDownloadState()
}

class AppUpdateDownloader(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
) {

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        versionName: String,
        onProgress: (progress: Float, downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _, _ -> }
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!AppUpdateChecker.isSafeHttpUrl(downloadUrl)) {
            return@withContext Result.failure(IllegalArgumentException("رابط التنزيل غير صالح"))
        }

        val updatesDir = updatesDirectory(context)
        val targetFile = apkFileForVersion(context, versionName)

        // Reuse already downloaded valid APK for the exact version
        if (isValidApkFile(targetFile)) {
            val size = targetFile.length()
            onProgress(1f, size, size)
            return@withContext Result.success(targetFile)
        }

        // Remove older cached APKs to save storage
        updatesDir.listFiles()?.forEach { file ->
            if (file.name != targetFile.name) {
                runCatching { file.delete() }
            }
        }

        val partFile = File(updatesDir, "${targetFile.name}.part")
        runCatching { partFile.delete() }

        try {
            val request = Request.Builder()
                .url(downloadUrl)
                .header("User-Agent", "alkarim-Android-Updater")
                .build()

            client.newCall(request).execute().use { response ->
                val finalUrl = response.request.url.toString()
                if (AppUpdateChecker.isAuthGateResponse(finalUrl, "")) {
                    return@withContext Result.failure(
                        IllegalStateException("رابط تنزيل التحديث محمي بتسجيل الدخول — استخدم «فتح في المتصفح» للتنزيل.")
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("فشل تنزيل التحديث (HTTP ${response.code})")
                    )
                }
                val body = response.body
                    ?: return@withContext Result.failure(IllegalStateException("استجابة تنزيل فارغة"))

                val totalBytes = body.contentLength().coerceAtLeast(0L)
                var downloaded = 0L
                val buffer = ByteArray(8192)

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val fraction = if (totalBytes > 0L) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                -1f
                            }
                            onProgress(fraction, downloaded, totalBytes)
                        }
                        output.flush()
                    }
                }

                if (!isValidApkFile(partFile)) {
                    runCatching { partFile.delete() }
                    return@withContext Result.failure(
                        IllegalStateException("الملف المحمّل ليس حزمة APK صالحة")
                    )
                }

                if (targetFile.exists()) {
                    runCatching { targetFile.delete() }
                }
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    runCatching { partFile.delete() }
                }

                val finalSize = targetFile.length()
                onProgress(1f, finalSize, finalSize)
                Result.success(targetFile)
            }
        } catch (e: Exception) {
            runCatching { partFile.delete() }
            Result.failure(e)
        }
    }

    companion object {
        private const val UPDATES_SUBDIR = "updates"
        private const val MIN_VALID_APK_BYTES = 1024L

        fun updatesDirectory(context: Context): File =
            File(context.cacheDir, UPDATES_SUBDIR).apply { mkdirs() }

        fun sanitizedVersionToken(versionName: String): String {
            val clean = versionName.trim().replace(Regex("[^A-Za-z0-9._-]"), "_")
            return clean.ifBlank { "latest" }
        }

        fun apkFileForVersion(context: Context, versionName: String): File =
            File(updatesDirectory(context), "alkarim-${sanitizedVersionToken(versionName)}.apk")

        fun findCachedApk(context: Context, versionName: String): File? {
            val file = apkFileForVersion(context, versionName)
            return file.takeIf { isValidApkFile(it) }
        }

        fun isValidApkFile(file: File): Boolean {
            if (!file.exists() || !file.isFile || file.length() < MIN_VALID_APK_BYTES) return false
            return runCatching {
                file.inputStream().use { input ->
                    val b0 = input.read()
                    val b1 = input.read()
                    // All Android APKs are ZIP containers starting with 'PK' (0x50, 0x4B)
                    b0 == 0x50 && b1 == 0x4B
                }
            }.getOrDefault(false)
        }

        fun canInstallPackages(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
            } else {
                true
            }
        }

        fun buildInstallPermissionIntent(context: Context): Intent {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
        }

        fun launchApkInstaller(context: Context, apkFile: File): Boolean {
            if (!isValidApkFile(apkFile)) return false
            return runCatching {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    apkFile
                )
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(installIntent)
                true
            }.getOrDefault(false)
        }

        fun clearCachedApks(context: Context) {
            runCatching {
                updatesDirectory(context).listFiles()?.forEach { it.delete() }
            }
        }
    }
}
