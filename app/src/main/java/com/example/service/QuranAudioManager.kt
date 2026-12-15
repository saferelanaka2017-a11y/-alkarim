package com.example.service

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import com.example.data.local.DownloadedSurahEntity
import com.example.data.local.QuranDownloadDao
import com.example.data.model.QuranCatalog
import com.example.data.model.QuranReciter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class QuranPlaybackState(
    val reciterId: String? = null,
    val reciterNameAr: String = "",
    val surahNumber: Int = 1,
    val surahNameAr: String = "",
    val isPlaying: Boolean = false,
    val isPreparing: Boolean = false,
    val isOfflineFile: Boolean = false,
    val errorMessage: String? = null
)

data class BatchRecitersDownloadState(
    val isRunning: Boolean = false,
    val surahNumber: Int = 1,
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val currentReciterNameAr: String = "",
    val failedCount: Int = 0,
    val summaryMessageAr: String? = null
)

class QuranAudioManager(
    private val context: Context,
    private val quranDownloadDao: QuranDownloadDao,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()
) {
    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mediaPlayer: MediaPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var batchJob: Job? = null

    private val _playbackState = MutableStateFlow(QuranPlaybackState())
    val playbackState: StateFlow<QuranPlaybackState> = _playbackState.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private val _downloadErrors = MutableStateFlow<Map<String, String>>(emptyMap())
    val downloadErrors: StateFlow<Map<String, String>> = _downloadErrors.asStateFlow()

    private val _batchState = MutableStateFlow(BatchRecitersDownloadState())
    val batchState: StateFlow<BatchRecitersDownloadState> = _batchState.asStateFlow()

    private val audioRootDir: File
        get() = File(context.filesDir, "quran_audio").apply { if (!exists()) mkdirs() }

    fun downloadKey(reciterId: String, surahNumber: Int): String = "${reciterId}_$surahNumber"

    private fun localFileFor(reciterId: String, surahNumber: Int): File {
        val dir = File(audioRootDir, reciterId).apply { if (!exists()) mkdirs() }
        val padded = surahNumber.coerceIn(1, 114).toString().padStart(3, '0')
        return File(dir, "$padded.mp3")
    }

    suspend fun togglePlaySurah(reciter: QuranReciter, surahNumber: Int) {
        val current = _playbackState.value
        if (current.reciterId == reciter.id && current.surahNumber == surahNumber &&
            (current.isPlaying || current.isPreparing)
        ) {
            stopPlayback()
            return
        }
        stopPlayback()

        val surah = QuranCatalog.findSurah(surahNumber)
        val localFile = withContext(Dispatchers.IO) {
            quranDownloadDao.getOne(reciter.id, surahNumber)?.localFilePath?.let(::File)
                ?.takeIf { it.exists() && it.length() > 0L }
                ?: localFileFor(reciter.id, surahNumber).takeIf { it.exists() && it.length() > 0L }
        }

        withContext(Dispatchers.Main) {
            try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AlarmVolumeController.alarmAudioAttributes(AudioAttributes.CONTENT_TYPE_SPEECH)
                    )
                    if (localFile != null) {
                        setDataSource(localFile.absolutePath)
                        prepare()
                        loudnessEnhancer = AlarmVolumeController.attachActiveAlarmBoost(audioSessionId)
                        start()
                        _playbackState.value = QuranPlaybackState(
                            reciterId = reciter.id,
                            reciterNameAr = reciter.nameAr,
                            surahNumber = surah.number,
                            surahNameAr = surah.nameAr,
                            isPlaying = true,
                            isPreparing = false,
                            isOfflineFile = true
                        )
                    } else {
                        _playbackState.value = QuranPlaybackState(
                            reciterId = reciter.id,
                            reciterNameAr = reciter.nameAr,
                            surahNumber = surah.number,
                            surahNameAr = surah.nameAr,
                            isPlaying = false,
                            isPreparing = true,
                            isOfflineFile = false
                        )
                        setDataSource(reciter.buildSurahUrl(surah.number))
                        setOnPreparedListener { mp ->
                            loudnessEnhancer = AlarmVolumeController.attachActiveAlarmBoost(mp.audioSessionId)
                            mp.start()
                            _playbackState.update {
                                it.copy(isPlaying = true, isPreparing = false, errorMessage = null)
                            }
                        }
                        prepareAsync()
                    }
                    setOnCompletionListener {
                        stopPlayback()
                    }
                    setOnErrorListener { _, _, _ ->
                        _playbackState.value = QuranPlaybackState(
                            errorMessage = "تعذّر تشغيل التلاوة — تأكد من الاتصال بالإنترنت أو حمّل السورة أولاً"
                        )
                        releasePlayer()
                        true
                    }
                }
                mediaPlayer = player
            } catch (_: Exception) {
                releasePlayer()
                _playbackState.value = QuranPlaybackState(
                    errorMessage = "تعذّر تشغيل التلاوة الآن"
                )
            }
        }
    }

    suspend fun downloadSurah(reciter: QuranReciter, surahNumber: Int): Boolean =
        withContext(Dispatchers.IO) {
            val safeSurah = surahNumber.coerceIn(1, 114)
            val key = downloadKey(reciter.id, safeSurah)
            if (_downloadProgress.value.containsKey(key)) return@withContext false

            val targetFile = localFileFor(reciter.id, safeSurah)
            if (targetFile.exists() && targetFile.length() > 1024L) {
                quranDownloadDao.upsert(
                    DownloadedSurahEntity(
                        reciterId = reciter.id,
                        surahNumber = safeSurah,
                        localFilePath = targetFile.absolutePath,
                        fileSizeBytes = targetFile.length()
                    )
                )
                return@withContext true
            }

            _downloadErrors.update { it - key }
            _downloadProgress.update { it + (key to 0.02f) }
            val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")

            try {
                val request = Request.Builder()
                    .url(reciter.buildSurahUrl(safeSurah))
                    .header("User-Agent", "Alkarim-Quran-Downloader")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty response")
                    val totalBytes = body.contentLength()
                    var downloadedBytes = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(8192)
                            var read: Int
                            while (input.read(buffer).also { read = it } != -1) {
                                output.write(buffer, 0, read)
                                downloadedBytes += read
                                if (totalBytes > 0) {
                                    val progress = (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0.02f, 0.99f)
                                    _downloadProgress.update { it + (key to progress) }
                                }
                            }
                        }
                    }
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }

                quranDownloadDao.upsert(
                    DownloadedSurahEntity(
                        reciterId = reciter.id,
                        surahNumber = safeSurah,
                        localFilePath = targetFile.absolutePath,
                        fileSizeBytes = targetFile.length()
                    )
                )
                _downloadProgress.update { it - key }
                true
            } catch (_: Exception) {
                tempFile.delete()
                _downloadProgress.update { it - key }
                _downloadErrors.update {
                    it + (key to "تعذّر تحميل سورة ${QuranCatalog.findSurah(safeSurah).nameAr}")
                }
                false
            }
        }

    fun startDownloadForAllNewReciters(surahNumber: Int) {
        if (batchJob?.isActive == true) return
        val targets = QuranCatalog.newReciters
        val safeSurah = surahNumber.coerceIn(1, 114)
        val surahName = QuranCatalog.findSurah(safeSurah).nameAr

        batchJob = managerScope.launch {
            var done = 0
            var failed = 0
            _batchState.value = BatchRecitersDownloadState(
                isRunning = true,
                surahNumber = safeSurah,
                completedCount = 0,
                totalCount = targets.size,
                currentReciterNameAr = targets.firstOrNull()?.nameAr.orEmpty(),
                failedCount = 0,
                summaryMessageAr = "جاري تحميل سورة $surahName لجميع المقرئين الجدد..."
            )

            try {
                for (reciter in targets) {
                    _batchState.update {
                        it.copy(
                            currentReciterNameAr = reciter.nameAr,
                            completedCount = done,
                            failedCount = failed
                        )
                    }
                    val ok = downloadSurah(reciter, safeSurah)
                    if (ok) done++ else failed++
                }
                _batchState.value = BatchRecitersDownloadState(
                    isRunning = false,
                    surahNumber = safeSurah,
                    completedCount = done,
                    totalCount = targets.size,
                    currentReciterNameAr = "",
                    failedCount = failed,
                    summaryMessageAr = if (failed == 0) {
                        "اكتمل تحميل صوت سورة $surahName لجميع المقرئين الجدد ($done/${targets.size})"
                    } else {
                        "اكتمل $done من ${targets.size} مقرئ (تعذّر $failed بسبب الشبكة)"
                    }
                )
            } catch (_: CancellationException) {
                _batchState.value = BatchRecitersDownloadState(
                    isRunning = false,
                    surahNumber = safeSurah,
                    completedCount = done,
                    totalCount = targets.size,
                    summaryMessageAr = "تم إيقاف التحميل الجماعي ($done/${targets.size})"
                )
            }
        }
    }

    fun cancelBatchDownload() {
        batchJob?.cancel()
        batchJob = null
    }

    suspend fun deleteDownloadedSurah(reciterId: String, surahNumber: Int) = withContext(Dispatchers.IO) {
        val current = _playbackState.value
        if (current.reciterId == reciterId && current.surahNumber == surahNumber && current.isOfflineFile) {
            withContext(Dispatchers.Main) { stopPlayback() }
        }
        val entity = quranDownloadDao.getOne(reciterId, surahNumber)
        entity?.localFilePath?.let { path -> runCatching { File(path).delete() } }
        runCatching { localFileFor(reciterId, surahNumber).delete() }
        quranDownloadDao.deleteOne(reciterId, surahNumber)
    }

    suspend fun clearAllDownloads() = withContext(Dispatchers.IO) {
        cancelBatchDownload()
        withContext(Dispatchers.Main) { stopPlayback() }
        audioRootDir.deleteRecursively()
        quranDownloadDao.deleteAll()
    }

    fun stopPlayback() {
        _playbackState.value = QuranPlaybackState()
        releasePlayer()
    }

    private fun releasePlayer() {
        AlarmVolumeController.releaseLoudnessEnhancer(loudnessEnhancer)
        loudnessEnhancer = null
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
    }
}
