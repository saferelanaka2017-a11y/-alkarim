package com.example.service

import android.app.ActivityOptions
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.example.AdhanAlertActivity
import com.example.R
import com.example.alarm.NotificationChannels
import com.example.alarm.PrayerAlarmScheduler
import com.example.data.local.AlarmVolumeSettings
import com.example.data.local.MiqatDatabase
import com.example.data.local.PostAdhanDuaSettings
import com.example.data.local.PreferencesRepository
import com.example.data.model.MuezzinCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

data class ActiveAdhanState(
    val isActive: Boolean = false,
    val prayerName: String = "الصلاة",
    val muezzinName: String = "",
    val muezzinId: String = "",
    val isShortMode: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isAudioPlaying: Boolean = false
)

class AdhanPlaybackService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val playbackGeneration = AtomicInteger(0)
    private var mediaPlayer: MediaPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var playbackTickerJob: Job? = null
    private var playbackCpuWakeLock: PowerManager.WakeLock? = null
    @Volatile
    private var isStopping = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationChannels.createAll(this)

        if (intent?.action == ACTION_STOP_ADHAN) {
            stopPlaybackAndService()
            return START_NOT_STICKY
        }

        isStopping = false
        AdhanWakeLockHelper.wakeScreenForAdhan(this)
        if (playbackCpuWakeLock?.isHeld != true) {
            playbackCpuWakeLock = AdhanWakeLockHelper.acquirePlaybackCpuLock(this)
        }
        val generation = playbackGeneration.incrementAndGet()
        val prayerName = intent?.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: "الصلاة"
        val defaultMuezzinForPrayer = if (prayerName.contains("الفجر")) {
            MuezzinCatalog.DEFAULT_FAJR_ADHAN_ID
        } else {
            MuezzinCatalog.DEFAULT_ADHAN_ID
        }
        val muezzinId = intent?.getStringExtra(PrayerAlarmScheduler.EXTRA_MUEZZIN_ID) ?: defaultMuezzinForPrayer
        val shortMode = intent?.getBooleanExtra(EXTRA_SHORT_MODE, false) ?: false
        val initialVoice = MuezzinCatalog.findById(muezzinId)

        _activeAdhanState.value = ActiveAdhanState(
            isActive = true,
            prayerName = prayerName,
            muezzinName = initialVoice.nameAr,
            muezzinId = muezzinId,
            isShortMode = shortMode,
            positionMs = 0L,
            durationMs = 0L,
            isAudioPlaying = false
        )

        val stopIntent = PendingIntent.getService(
            this,
            99,
            Intent(this, AdhanPlaybackService::class.java).apply { action = ACTION_STOP_ADHAN },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alertActivityIntent = Intent(this, AdhanAlertActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION
            )
            putExtra(AdhanAlertActivity.EXTRA_ADHAN_TRIGGERED, true)
            putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, prayerName)
            putExtra(AdhanAlertActivity.EXTRA_MUEZZIN_NAME, initialVoice.nameAr)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            102,
            alertActivityIntent,
            PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Cancel any previous Adhan notification so NotificationManager dispatches fullScreenIntent cleanly
        runCatching { NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID) }

        val notification = NotificationCompat.Builder(this, NotificationChannels.ADHAN_ALERTS_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("حان الآن موعد صلاة $prayerName")
            .setContentText("اللَّهُ أَكْبَرُ — اضغط لعرض شاشة الأذان أو إيقافه")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setSilent(true)
            .setOngoing(true)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(android.R.drawable.ic_media_pause, getString(R.string.stop_adhan), stopIntent)
            .build()

        val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgType)
        }

        // Present dedicated Adhan-only visual screen immediately on lock screen or active display
        launchAdhanActivityNow(alertActivityIntent)

        serviceScope.launch {
            val fallbackVoiceId = if (prayerName.contains("الفجر")) {
                MuezzinCatalog.DEFAULT_FAJR_ADHAN_ID
            } else {
                MuezzinCatalog.DEFAULT_ADHAN_ID
            }
            val prepResult = withContext(Dispatchers.IO) {
                val file = MiqatDatabase.getInstance(applicationContext)
                    .muezzinDao()
                    .getById(muezzinId)
                    ?.localFilePath
                    ?.let(::File)
                    ?.takeIf { it.exists() && it.length() > 0L }

                val snapshot = PreferencesRepository(applicationContext).getSnapshot()
                val volume = snapshot.alarmVolume
                val resolvedVoice = MuezzinCatalog.findVoiceOrCustom(muezzinId, snapshot.customAudioNames)
                val fallbackDefaultRaw = if (prayerName.contains("الفجر")) {
                    R.raw.adhan_default_fajr
                } else {
                    R.raw.adhan_default_full
                }
                val rawRes = if (shortMode) {
                    R.raw.adhan_takbir_chime
                } else {
                    resolvedVoice.builtInRawResId ?: fallbackDefaultRaw
                }
                AudioPrepInputs(
                    localFile = if (shortMode) null else file,
                    fallbackRawResId = rawRes,
                    alarmVolume = volume,
                    muezzinName = resolvedVoice.nameAr,
                    effectiveVoiceId = if (shortMode) "builtin_takbir_chime"
                    else if (file != null || resolvedVoice.builtInRawResId != null) resolvedVoice.id
                    else fallbackVoiceId,
                    postAdhanDua = if (shortMode) PostAdhanDuaSettings() else snapshot.postAdhanDua
                )
            }

            if (isStopping || generation != playbackGeneration.get()) return@launch

            _activeAdhanState.value = _activeAdhanState.value.copy(
                isActive = true,
                prayerName = prayerName,
                muezzinName = prepResult.muezzinName,
                muezzinId = prepResult.effectiveVoiceId,
                isShortMode = shortMode
            )

            playAudioResilient(
                generation = generation,
                localFile = prepResult.localFile,
                fallbackRawResId = prepResult.fallbackRawResId,
                fallbackVoiceId = fallbackVoiceId,
                alarmVolume = prepResult.alarmVolume,
                postAdhanDua = prepResult.postAdhanDua
            )
        }

        return START_NOT_STICKY
    }

    private data class AudioPrepInputs(
        val localFile: File?,
        val fallbackRawResId: Int,
        val alarmVolume: AlarmVolumeSettings,
        val muezzinName: String,
        val effectiveVoiceId: String,
        val postAdhanDua: PostAdhanDuaSettings
    )

    private suspend fun playAudioResilient(
        generation: Int,
        localFile: File?,
        fallbackRawResId: Int,
        fallbackVoiceId: String,
        alarmVolume: AlarmVolumeSettings,
        postAdhanDua: PostAdhanDuaSettings
    ) {
        releasePlayer()
        if (isStopping || generation != playbackGeneration.get()) return

        AlarmVolumeController.syncBoostSettings(alarmVolume.boostEnabled, alarmVolume.loudnessGainMb)
        if (alarmVolume.boostEnabled) {
            AlarmVolumeController.applyAlarmStreamVolume(this, alarmVolume.volumePercent)
        } else {
            AlarmVolumeController.readAlarmStreamPercent(this)
        }
        requestAlarmAudioFocus()

        val primaryPrepared = if (localFile != null) {
            preparePlayerOffMain(localFile = localFile, rawResId = null)
        } else {
            null
        }

        val usingFallbackRaw = primaryPrepared == null
        val player = primaryPrepared ?: preparePlayerOffMain(localFile = null, rawResId = fallbackRawResId)
        if (player == null) {
            if (generation == playbackGeneration.get()) {
                stopPlaybackAndService()
            }
            return
        }

        if (isStopping || generation != playbackGeneration.get()) {
            runCatching { player.release() }
            return
        }

        if (usingFallbackRaw && localFile != null) {
            _activeAdhanState.value = _activeAdhanState.value.copy(muezzinId = fallbackVoiceId)
        }

        player.setOnCompletionListener {
            if (generation == playbackGeneration.get() && !isStopping) {
                val playDuaAfter = postAdhanDua.enabled
                val customDuaPath = postAdhanDua.customAudioPath
                val duaPreset = postAdhanDua.preset
                stopPlaybackAndService()
                if (playDuaAfter) {
                    PostAdhanDuaHelper.triggerPostAdhanDua(
                        context = applicationContext,
                        customAudioPath = customDuaPath,
                        preset = duaPreset
                    )
                }
            }
        }
        player.setOnErrorListener { _, _, _ ->
            if (generation == playbackGeneration.get()) {
                if (localFile != null && primaryPrepared != null) {
                    serviceScope.launch {
                        playAudioResilient(
                            generation = generation,
                            localFile = null,
                            fallbackRawResId = fallbackRawResId,
                            fallbackVoiceId = fallbackVoiceId,
                            alarmVolume = alarmVolume,
                            postAdhanDua = postAdhanDua
                        )
                    }
                } else {
                    stopPlaybackAndService()
                }
            }
            true
        }

        mediaPlayer = player
        runCatching {
            if (alarmVolume.boostEnabled && alarmVolume.loudnessGainMb > 0) {
                player.setVolume(1.0f, 1.0f)
                loudnessEnhancer = AlarmVolumeController.attachAlarmLoudnessEnhancer(
                    audioSessionId = player.audioSessionId,
                    gainMb = alarmVolume.loudnessGainMb
                )
            }
            player.start()
            val dur = runCatching { player.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
            _activeAdhanState.value = _activeAdhanState.value.copy(
                positionMs = 0L,
                durationMs = dur,
                isAudioPlaying = true
            )
            startPlaybackProgressTicker(generation, player)
        }.onFailure {
            if (generation == playbackGeneration.get()) {
                stopPlaybackAndService()
            }
        }
    }

    private fun startPlaybackProgressTicker(generation: Int, player: MediaPlayer) {
        playbackTickerJob?.cancel()
        playbackTickerJob = serviceScope.launch {
            while (!isStopping && generation == playbackGeneration.get() && mediaPlayer === player) {
                val playing = runCatching { player.isPlaying }.getOrDefault(false)
                val pos = runCatching { player.currentPosition.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
                val dur = runCatching { player.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
                _activeAdhanState.value = _activeAdhanState.value.copy(
                    positionMs = pos,
                    durationMs = dur,
                    isAudioPlaying = playing
                )
                if (!playing && dur > 0L && pos >= dur - 250L) break
                delay(150L)
            }
        }
    }

    private suspend fun preparePlayerOffMain(localFile: File?, rawResId: Int?): MediaPlayer? =
        withContext(Dispatchers.IO) {
            var candidate: MediaPlayer? = null
            try {
                candidate = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    if (localFile != null) {
                        setDataSource(localFile.absolutePath)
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

    private fun requestAlarmAudioFocus() {
        runCatching {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val focusReq = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .build()
                audioFocusRequest = focusReq
                am.requestAudioFocus(focusReq)
            }
        }
    }

    private fun abandonAlarmAudioFocus() {
        runCatching {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            }
        }
    }

    private fun launchAdhanActivityNow(alertActivityIntent: Intent) {
        val launched = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentCreatorBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                startActivity(alertActivityIntent, options.toBundle())
            } else {
                startActivity(alertActivityIntent)
            }
            true
        }.getOrDefault(false)
        if (!launched) {
            runCatching { startActivity(alertActivityIntent) }
        }
    }

    private fun stopPlaybackAndService() {
        isStopping = true
        playbackGeneration.incrementAndGet()
        _activeAdhanState.value = ActiveAdhanState(isActive = false)
        releasePlayer()
        AdhanWakeLockHelper.releaseWakeLock(playbackCpuWakeLock)
        playbackCpuWakeLock = null
        runCatching { NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID) }
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        runCatching { stopSelf() }
    }

    private fun releasePlayer() {
        playbackTickerJob?.cancel()
        playbackTickerJob = null
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching { mp.setOnCompletionListener(null) }
            runCatching { mp.setOnErrorListener(null) }
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        val enhancer = loudnessEnhancer
        loudnessEnhancer = null
        if (enhancer != null) {
            runCatching { enhancer.enabled = false }
            runCatching { enhancer.release() }
        }
        abandonAlarmAudioFocus()
    }

    override fun onDestroy() {
        isStopping = true
        playbackGeneration.incrementAndGet()
        _activeAdhanState.value = ActiveAdhanState(isActive = false)
        releasePlayer()
        AdhanWakeLockHelper.releaseWakeLock(playbackCpuWakeLock)
        playbackCpuWakeLock = null
        runCatching { NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID) }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_ADHAN = "com.example.action.START_ADHAN"
        const val ACTION_STOP_ADHAN = "com.example.action.STOP_ADHAN"
        const val EXTRA_SHORT_MODE = "extra_short_mode"
        const val NOTIFICATION_ID = 3001

        private val _activeAdhanState = MutableStateFlow(ActiveAdhanState())
        val activeAdhanState: StateFlow<ActiveAdhanState> = _activeAdhanState.asStateFlow()

        /**
         * Safely stops active Adhan playback, resets overlay state, and clears notifications
         * without calling startService() from background states.
         */
        fun stopAdhan(context: Context) {
            _activeAdhanState.value = ActiveAdhanState(isActive = false)
            runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID) }
            runCatching { context.stopService(Intent(context, AdhanPlaybackService::class.java)) }
        }

        fun canUseFullScreenIntent(context: Context): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                return nm?.canUseFullScreenIntent() ?: true
            }
            return true
        }
    }
}
