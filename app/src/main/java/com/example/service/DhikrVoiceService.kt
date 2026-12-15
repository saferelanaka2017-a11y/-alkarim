package com.example.service

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.alarm.DhikrReminderReceiver
import com.example.alarm.DhikrReminderScheduler
import com.example.alarm.NotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

class DhikrVoiceService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val playbackGeneration = AtomicInteger(0)
    private var timeoutJob: Job? = null
    private var ttsTimeoutJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    @Volatile
    private var isStopping = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationChannels.createAll(this)

        if (intent?.action == ACTION_STOP_DHIKR_VOICE) {
            stopPlaybackAndService()
            return START_NOT_STICKY
        }

        isStopping = false
        val generation = playbackGeneration.incrementAndGet()
        val phrase = intent?.getStringExtra(EXTRA_VOICE_PHRASE)
            ?.takeIf { it.isNotBlank() }
            ?: DhikrVoiceManager.DEFAULT_SALAWAT_PHRASE
        val customVoicePath = intent?.getStringExtra(EXTRA_CUSTOM_VOICE_PATH).orEmpty()
        val explicitRawResId = intent?.getIntExtra(EXTRA_RAW_RES_ID, 0) ?: 0
        val maxDurationMs = (intent?.getLongExtra(EXTRA_MAX_DURATION_MS, 25_000L) ?: 25_000L)
            .coerceIn(10_000L, 300_000L)
        val voiceProfile = DhikrVoiceProfile.fromId(intent?.getStringExtra(EXTRA_VOICE_PROFILE))
        val notifTitle = intent?.getStringExtra(EXTRA_NOTIFICATION_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: "تذكير بالذكر بالصوت • alkarim"

        val stopIntent = PendingIntent.getService(
            this,
            199,
            Intent(this, DhikrVoiceService::class.java).apply { action = ACTION_STOP_DHIKR_VOICE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, NotificationChannels.ADHAN_PLAYBACK_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(notifTitle)
            .setContentText(phrase)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_media_pause, getString(R.string.stop_dhikr_voice), stopIntent)
            .build()

        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        val startedFg = runCatching {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgType)
            true
        }.getOrDefault(false)

        if (!startedFg) {
            DhikrReminderReceiver.showDhikrNotification(
                context = applicationContext,
                kind = DhikrReminderScheduler.KIND_PERIODIC,
                phrase = phrase,
                soundEnabled = true,
                useSalawatChannel = phrase.contains("اللهم صل") || voiceProfile == DhikrVoiceProfile.BUILTIN_SALAWAT
            )
            stopSelf()
            return START_NOT_STICKY
        }

        timeoutJob?.cancel()
        timeoutJob = serviceScope.launch {
            delay(maxDurationMs)
            if (generation == playbackGeneration.get()) {
                stopPlaybackAndService()
            }
        }

        val customFile = customVoicePath
            .takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { it.exists() && it.length() > 0L }

        if (explicitRawResId != 0) {
            playAudioAsync(generation = generation, file = null, fallbackRawResId = explicitRawResId)
        } else if (customFile != null) {
            playAudioAsync(generation = generation, file = customFile, fallbackRawResId = R.raw.salawat_default_voice)
        } else if (voiceProfile == DhikrVoiceProfile.BUILTIN_SALAWAT && phrase.contains("اللهم صل")) {
            playAudioAsync(generation = generation, file = null, fallbackRawResId = R.raw.salawat_default_voice)
        } else {
            val effectiveTtsProfile = if (voiceProfile == DhikrVoiceProfile.BUILTIN_SALAWAT) {
                DhikrVoiceProfile.EGYPTIAN_MALE
            } else {
                voiceProfile
            }
            speakWithTtsOrFallback(generation, phrase, effectiveTtsProfile)
        }

        return START_NOT_STICKY
    }

    private fun fallbackResFor(phrase: String): Int = R.raw.salawat_default_voice

    private fun speakWithTtsOrFallback(
        generation: Int,
        phrase: String,
        profile: DhikrVoiceProfile
    ) {
        shutdownTtsAsync()
        val fallbackRes = fallbackResFor(phrase)
        var callbackHandled = false

        // Give TTS engine ample time on cold boot to bind Egyptian Arabic voice before fallback
        ttsTimeoutJob?.cancel()
        ttsTimeoutJob = serviceScope.launch {
            delay(7_000L)
            if (!callbackHandled && !isStopping && generation == playbackGeneration.get()) {
                callbackHandled = true
                shutdownTtsAsync()
                playAudioAsync(generation = generation, file = null, fallbackRawResId = fallbackRes)
            }
        }

        try {
            tts = TextToSpeech(applicationContext) { status ->
                serviceScope.launch {
                    if (callbackHandled || isStopping || generation != playbackGeneration.get()) return@launch
                    callbackHandled = true
                    ttsTimeoutJob?.cancel()

                    if (status != TextToSpeech.SUCCESS) {
                        playAudioAsync(generation = generation, file = null, fallbackRawResId = fallbackRes)
                        return@launch
                    }
                    val engine = tts ?: run {
                        playAudioAsync(generation = generation, file = null, fallbackRawResId = fallbackRes)
                        return@launch
                    }
                    runCatching {
                        engine.setAudioAttributes(
                            AlarmVolumeController.alarmAudioAttributes(AudioAttributes.CONTENT_TYPE_SPEECH)
                        )
                    }
                    val selection = withContext(Dispatchers.IO) {
                        ArabicTtsVoiceSelector.selectAndApply(engine, profile)
                    }
                    if (isStopping || generation != playbackGeneration.get()) return@launch

                    if (!selection.arabicSupported) {
                        playAudioAsync(generation = generation, file = null, fallbackRawResId = fallbackRes)
                        return@launch
                    }

                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) {
                            serviceScope.launch {
                                if (generation == playbackGeneration.get()) stopPlaybackAndService()
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            serviceScope.launch {
                                if (generation == playbackGeneration.get()) {
                                    playAudioAsync(generation = generation, file = null, fallbackRawResId = fallbackRes)
                                }
                            }
                        }
                    })

                    val id = "bg_dhikr_${UUID.randomUUID()}"
                    val params = Bundle().apply {
                        putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id)
                        putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_ALARM)
                    }
                    val res = runCatching {
                        engine.speak(phrase, TextToSpeech.QUEUE_FLUSH, params, id)
                    }.getOrDefault(TextToSpeech.ERROR)
                    if (res == TextToSpeech.ERROR) {
                        playAudioAsync(generation = generation, file = null, fallbackRawResId = fallbackRes)
                    }
                }
            }
        } catch (_: Exception) {
            callbackHandled = true
            ttsTimeoutJob?.cancel()
            playAudioAsync(generation = generation, file = null, fallbackRawResId = fallbackRes)
        }
    }

    private fun playAudioAsync(
        generation: Int,
        file: File?,
        fallbackRawResId: Int
    ) {
        serviceScope.launch {
            releasePlayer()
            if (isStopping || generation != playbackGeneration.get()) return@launch

            requestSpeechAudioFocus()
            val primary = if (file != null) preparePlayerOffMain(file, null) else null
            val player = primary ?: preparePlayerOffMain(null, fallbackRawResId)
            if (player == null) {
                if (generation == playbackGeneration.get()) stopPlaybackAndService()
                return@launch
            }

            if (isStopping || generation != playbackGeneration.get()) {
                runCatching { player.release() }
                return@launch
            }

            player.setOnCompletionListener {
                if (generation == playbackGeneration.get()) stopPlaybackAndService()
            }
            player.setOnErrorListener { _, _, _ ->
                if (generation == playbackGeneration.get()) {
                    if (file != null && primary != null) {
                        playAudioAsync(generation = generation, file = null, fallbackRawResId = fallbackRawResId)
                    } else {
                        stopPlaybackAndService()
                    }
                }
                true
            }

            mediaPlayer = player
            runCatching { player.start() }.onFailure {
                if (generation == playbackGeneration.get()) stopPlaybackAndService()
            }
        }
    }

    private suspend fun preparePlayerOffMain(file: File?, rawResId: Int?): MediaPlayer? =
        withContext(Dispatchers.IO) {
            var candidate: MediaPlayer? = null
            try {
                candidate = MediaPlayer().apply {
                    setAudioAttributes(
                        AlarmVolumeController.alarmAudioAttributes(AudioAttributes.CONTENT_TYPE_SPEECH)
                    )
                    if (file != null) {
                        setDataSource(file.absolutePath)
                    } else if (rawResId != null) {
                        val afd = resources.openRawResourceFd(rawResId)
                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        afd.close()
                    }
                    prepare()
                }
                candidate
            } catch (_: Exception) {
                runCatching { candidate?.release() }
                null
            }
        }

    private fun requestSpeechAudioFocus() {
        runCatching {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AlarmVolumeController.alarmAudioAttributes(AudioAttributes.CONTENT_TYPE_SPEECH)
                    )
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req)
            }
        }
    }

    private fun abandonSpeechAudioFocus() {
        runCatching {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            }
        }
    }

    private fun stopPlaybackAndService() {
        isStopping = true
        playbackGeneration.incrementAndGet()
        timeoutJob?.cancel()
        ttsTimeoutJob?.cancel()
        releasePlayer()
        shutdownTtsAsync()
        runCatching { NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID) }
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        runCatching { stopSelf() }
    }

    private fun releasePlayer() {
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching { mp.setOnCompletionListener(null) }
            runCatching { mp.setOnErrorListener(null) }
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        abandonSpeechAudioFocus()
    }

    private fun shutdownTtsAsync() {
        val engine = tts
        tts = null
        if (engine != null) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { engine.stop() }
                runCatching { engine.shutdown() }
            }
        }
    }

    override fun onDestroy() {
        isStopping = true
        playbackGeneration.incrementAndGet()
        timeoutJob?.cancel()
        ttsTimeoutJob?.cancel()
        releasePlayer()
        shutdownTtsAsync()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_SPEAK_DHIKR = "com.example.action.SPEAK_DHIKR"
        const val ACTION_STOP_DHIKR_VOICE = "com.example.action.STOP_DHIKR_VOICE"
        const val EXTRA_VOICE_PHRASE = "extra_voice_phrase"
        const val EXTRA_CUSTOM_VOICE_PATH = "extra_custom_voice_path"
        const val EXTRA_VOICE_PROFILE = "extra_voice_profile"
        const val EXTRA_NOTIFICATION_TITLE = "extra_notification_title"
        const val EXTRA_RAW_RES_ID = "extra_raw_res_id"
        const val EXTRA_MAX_DURATION_MS = "extra_max_duration_ms"
        private const val NOTIFICATION_ID = 3002
    }
}
