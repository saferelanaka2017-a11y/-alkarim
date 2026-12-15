package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.data.model.QuranCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

data class QuranPageVerse(
    val surahNameAr: String,
    val ayahNumberInSurah: Int,
    val textAr: String,
    val surahNumber: Int = 0,
    val surahVersesCount: Int = 0
)

data class MushafOfflineSummary(
    val cachedImagePages: Int = 0,
    val totalPages: Int = QuranCatalog.TOTAL_MUSHAF_PAGES,
    val storageBytes: Long = 0L
) {
    val isFullIllustratedOffline: Boolean get() = cachedImagePages >= totalPages
}

enum class MushafOfflineScope(val titleAr: String) {
    FULL_ILLUSTRATED("المصحف المصور كاملاً (٦٠٤ صفحة)"),
    CURRENT_JUZ("الجزء الحالي كاملاً"),
    CURRENT_SURAH("السورة الحالية كاملة")
}

data class MushafOfflineDownloadState(
    val isRunning: Boolean = false,
    val scope: MushafOfflineScope = MushafOfflineScope.FULL_ILLUSTRATED,
    val completedPages: Int = 0,
    val totalPages: Int = 0,
    val failedPages: Int = 0,
    val currentPage: Int = 0,
    val currentPhaseLabelAr: String = "",
    val summaryMessageAr: String? = null
)

sealed class MushafPageLoadResult {
    data class ImageReady(
        val page: Int,
        val bitmap: Bitmap,
        val cachedFile: File
    ) : MushafPageLoadResult()

    data class OfflinePlaceholder(
        val page: Int,
        val errorMessageAr: String
    ) : MushafPageLoadResult()
}

class QuranMushafRepository(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
) {

    private val pagesDir: File
        get() = File(context.filesDir, "mushaf_pages").apply { if (!exists()) mkdirs() }

    private val legacyTextDir: File
        get() = File(context.filesDir, "mushaf_text")

    fun cachedPageFile(page: Int): File {
        val safePage = page.coerceIn(1, QuranCatalog.TOTAL_MUSHAF_PAGES)
        val padded = safePage.toString().padStart(3, '0')
        return File(pagesDir, "page_$padded.png")
    }

    fun isPageCached(page: Int): Boolean {
        val file = cachedPageFile(page)
        return file.exists() && file.length() > 1024L
    }

    fun getOfflineSummary(): MushafOfflineSummary {
        var imgCount = 0
        var totalBytes = 0L

        pagesDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.startsWith("page_") && file.name.endsWith(".png") && file.length() > 1024L) {
                imgCount++
                totalBytes += file.length()
            }
        }

        return MushafOfflineSummary(
            cachedImagePages = imgCount.coerceAtMost(QuranCatalog.TOTAL_MUSHAF_PAGES),
            totalPages = QuranCatalog.TOTAL_MUSHAF_PAGES,
            storageBytes = totalBytes
        )
    }

    suspend fun loadMushafPage(page: Int, forceRefresh: Boolean = false): MushafPageLoadResult =
        withContext(Dispatchers.IO) {
            val safePage = page.coerceIn(1, QuranCatalog.TOTAL_MUSHAF_PAGES)
            val targetFile = cachedPageFile(safePage)

            if (!forceRefresh && targetFile.exists() && targetFile.length() > 1024L) {
                val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
                val decoded = runCatching { BitmapFactory.decodeFile(targetFile.absolutePath, opts) }.getOrNull()
                if (decoded != null) {
                    return@withContext MushafPageLoadResult.ImageReady(safePage, decoded, targetFile)
                }
            }

            // Try primary & fallback high-resolution illustrated Mushaf page PNG URLs
            for (url in imageUrlsForPage(safePage)) {
                val downloaded = downloadImageToFile(url, targetFile, returnBitmap = true)
                if (downloaded != null) {
                    return@withContext MushafPageLoadResult.ImageReady(safePage, downloaded, targetFile)
                }
            }

            MushafPageLoadResult.OfflinePlaceholder(
                page = safePage,
                errorMessageAr = "تعذّر تحميل صورة الصفحة — تأكد من الاتصال بالإنترنت ثم أعد المحاولة"
            )
        }

    suspend fun cacheIllustratedPageOnly(page: Int, forceRefresh: Boolean = false): Boolean =
        withContext(Dispatchers.IO) {
            val safePage = page.coerceIn(1, QuranCatalog.TOTAL_MUSHAF_PAGES)
            val targetFile = cachedPageFile(safePage)
            if (!forceRefresh && targetFile.exists() && targetFile.length() > 1024L) {
                return@withContext true
            }
            for (url in imageUrlsForPage(safePage)) {
                val ok = downloadImageToFile(url, targetFile, returnBitmap = false) != null || isPageCached(safePage)
                if (ok) return@withContext true
            }
            false
        }

    suspend fun cachePageRangeWithProgress(
        fromPage: Int,
        toPage: Int,
        concurrency: Int = 4,
        isCancelled: () -> Boolean = { false },
        onPhaseChange: (String) -> Unit = {},
        onProgress: (completed: Int, total: Int, currentPage: Int, failed: Int) -> Unit = { _, _, _, _ -> }
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val start = fromPage.coerceIn(1, QuranCatalog.TOTAL_MUSHAF_PAGES)
        val end = toPage.coerceIn(start, QuranCatalog.TOTAL_MUSHAF_PAGES)
        val total = end - start + 1

        if (isCancelled()) return@withContext 0 to 0

        onPhaseChange("جاري تحميل صفحات المصحف المصور ($total صفحة)...")

        val completedCounter = AtomicInteger(0)
        val succeededCounter = AtomicInteger(0)
        val failedCounter = AtomicInteger(0)
        val semaphore = Semaphore(concurrency.coerceIn(1, 6))

        coroutineScope {
            val jobs = (start..end).map { p ->
                async {
                    if (isCancelled()) return@async
                    semaphore.withPermit {
                        if (isCancelled()) return@withPermit
                        val imgOk = cacheIllustratedPageOnly(p, forceRefresh = false)
                        if (imgOk) {
                            succeededCounter.incrementAndGet()
                        } else {
                            failedCounter.incrementAndGet()
                        }
                        val done = completedCounter.incrementAndGet()
                        onProgress(done, total, p, failedCounter.get())
                    }
                }
            }
            jobs.awaitAll()
        }

        succeededCounter.get() to failedCounter.get()
    }

    suspend fun cachePageRange(fromPage: Int, toPage: Int): Int {
        val (succeeded, _) = cachePageRangeWithProgress(
            fromPage = fromPage,
            toPage = toPage
        )
        return succeeded
    }

    suspend fun clearAllPageCaches() = withContext(Dispatchers.IO) {
        pagesDir.listFiles()?.forEach { runCatching { it.delete() } }
        if (legacyTextDir.exists()) {
            runCatching { legacyTextDir.deleteRecursively() }
        }
    }

    private fun imageUrlsForPage(safePage: Int): List<String> {
        val padded = safePage.toString().padStart(3, '0')
        return listOf(
            "https://android.quran.com/data/width_1024/page$padded.png",
            "https://cdn.islamic.network/quran/images/high-resolution/page$safePage.png"
        )
    }

    private fun downloadImageToFile(
        url: String,
        targetFile: File,
        returnBitmap: Boolean
    ): Bitmap? {
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Alkarim-Mushaf-Reader")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body ?: return null
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
                inJustDecodeBounds = !returnBitmap
            }
            val bitmap = BitmapFactory.decodeFile(tempFile.absolutePath, opts)
            val validDimensions = if (returnBitmap) {
                bitmap != null && bitmap.width > 0 && bitmap.height > 0
            } else {
                opts.outWidth > 0 && opts.outHeight > 0
            }
            if (!validDimensions) {
                bitmap?.recycle()
                tempFile.delete()
                return null
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            bitmap
        } catch (_: Exception) {
            tempFile.delete()
            null
        }
    }
}
