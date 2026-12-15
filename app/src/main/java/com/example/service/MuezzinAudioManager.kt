package com.example.service

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.DownloadedMuezzinEntity
import com.example.data.local.MuezzinDao
import com.example.data.model.MuezzinVoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class MuezzinPlaybackState(
    val playingMuezzinId: String? = null,
    val isPlaying: Boolean = false
)

class MuezzinAudioManager(
    private val context: Context,
    private val muezzinDao: MuezzinDao
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private var mediaPlayer: MediaPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private val _playbackState = MutableStateFlow(MuezzinPlaybackState())
    val playbackState: StateFlow<MuezzinPlaybackState> = _playbackState.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private val _downloadErrors = MutableStateFlow<Map<String, String>>(emptyMap())
    val downloadErrors: StateFlow<Map<String, String>> = _downloadErrors.asStateFlow()

    private val audioDir: File
        get() = File(context.filesDir, "muezzins").apply { if (!exists()) mkdirs() }

    suspend fun downloadMuezzin(voice: MuezzinVoice): Boolean = withContext(Dispatchers.IO) {
        val url = voice.remoteUrl ?: return@withContext false
        if (_downloadProgress.value.containsKey(voice.id)) return@withContext false

        _downloadErrors.update { it - voice.id }
        _downloadProgress.update { it + (voice.id to 0.02f) }

        val targetFile = File(audioDir, "${voice.id}.mp3")
        val tempFile = File(audioDir, "${voice.id}.tmp")

        try {
            val request = Request.Builder().url(url).build()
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
                                _downloadProgress.update { it + (voice.id to progress) }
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

            muezzinDao.upsert(
                DownloadedMuezzinEntity(
                    muezzinId = voice.id,
                    localFilePath = targetFile.absolutePath,
                    fileSizeBytes = targetFile.length()
                )
            )
            _downloadProgress.update { it - voice.id }
            true
        } catch (e: Exception) {
            tempFile.delete()
            _downloadProgress.update { it - voice.id }
            _downloadErrors.update {
                it + (voice.id to "تعذّر التحميل — تأكد من الاتصال بالإنترنت ثم أعد المحاولة")
            }
            false
        }
    }

    suspend fun deleteOfflineMuezzin(muezzinId: String) = withContext(Dispatchers.IO) {
        if (_playbackState.value.playingMuezzinId == muezzinId) {
            stopPreview()
        }
        val entity = muezzinDao.getById(muezzinId)
        entity?.localFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
        runCatching { File(audioDir, "$muezzinId.mp3").delete() }
        muezzinDao.deleteById(muezzinId)
    }

    suspend fun importLocalAudioFile(uri: Uri): Pair<String, String>? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            var displayName = "ملف أذان محلي"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val raw = cursor.getString(idx).orEmpty()
                        val cleaned = raw.substringBeforeLast('.').trim()
                        if (cleaned.isNotEmpty()) displayName = cleaned
                    }
                }
            }

            val id = "custom_${System.currentTimeMillis()}"
            val targetFile = File(audioDir, "$id.mp3")
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            if (!targetFile.exists() || targetFile.length() == 0L) {
                targetFile.delete()
                return@withContext null
            }

            muezzinDao.upsert(
                DownloadedMuezzinEntity(
                    muezzinId = id,
                    localFilePath = targetFile.absolutePath,
                    fileSizeBytes = targetFile.length()
                )
            )
            id to displayName
        } catch (_: Exception) {
            null
        }
    }

    suspend fun clearAllDownloads() = withContext(Dispatchers.IO) {
        stopPreview()
        audioDir.listFiles()?.forEach { runCatching { it.delete() } }
        muezzinDao.deleteAll()
    }

    suspend fun togglePreview(voice: MuezzinVoice) {
        val current = _playbackState.value
        if (current.playingMuezzinId == voice.id && current.isPlaying) {
            stopPreview()
            return
        }
        stopPreview()

        val localFile = withContext(Dispatchers.IO) {
            muezzinDao.getById(voice.id)?.localFilePath?.let(::File)?.takeIf { it.exists() && it.length() > 0L }
        }

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AlarmVolumeController.alarmAudioAttributes(AudioAttributes.CONTENT_TYPE_MUSIC)
                )
                when {
                    voice.builtInRawResId != null -> {
                        val afd = context.resources.openRawResourceFd(voice.builtInRawResId)
                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        afd.close()
                        prepare()
                        loudnessEnhancer = AlarmVolumeController.attachActiveAlarmBoost(audioSessionId)
                        start()
                    }
                    localFile != null -> {
                        setDataSource(localFile.absolutePath)
                        prepare()
                        loudnessEnhancer = AlarmVolumeController.attachActiveAlarmBoost(audioSessionId)
                        start()
                    }
                    voice.remoteUrl != null -> {
                        setDataSource(voice.remoteUrl)
                        setOnPreparedListener { mp ->
                            loudnessEnhancer = AlarmVolumeController.attachActiveAlarmBoost(mp.audioSessionId)
                            mp.start()
                            _playbackState.value = MuezzinPlaybackState(voice.id, isPlaying = true)
                        }
                        prepareAsync()
                    }
                }
                setOnCompletionListener {
                    _playbackState.value = MuezzinPlaybackState()
                    releasePlayer()
                }
                setOnErrorListener { _, _, _ ->
                    _playbackState.value = MuezzinPlaybackState()
                    releasePlayer()
                    true
                }
            }
            mediaPlayer = player
            if (voice.builtInRawResId != null || localFile != null) {
                _playbackState.value = MuezzinPlaybackState(voice.id, isPlaying = true)
            } else {
                _playbackState.value = MuezzinPlaybackState(voice.id, isPlaying = true)
            }
        } catch (_: Exception) {
            _playbackState.value = MuezzinPlaybackState()
            releasePlayer()
        }
    }

    fun stopPreview() {
        _playbackState.value = MuezzinPlaybackState()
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
