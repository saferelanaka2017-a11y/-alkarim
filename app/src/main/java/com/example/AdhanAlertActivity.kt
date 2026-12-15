package com.example

import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alarm.PrayerAlarmScheduler
import com.example.service.AdhanPlaybackService
import com.example.service.AdhanWakeLockHelper
import com.example.service.AlarmVolumeController
import com.example.ui.components.AdhanOverlayContent
import com.example.ui.theme.MiqatTheme

/**
 * Full-screen interface displayed exclusively when the Adhan triggers,
 * showcasing contemporary mosque photography, written Arabic Adhan calligraphy,
 * live Alarm-stream volume up/down controls (including hardware volume buttons),
 * and an X close button to stop & dismiss the Adhan.
 */
class AdhanAlertActivity : ComponentActivity() {

    private var isClosing = false
    private val launchPrayerNameState = mutableStateOf("الصلاة")
    private val launchMuezzinNameState = mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureShowOverLockScreen()
        enableEdgeToEdge()
        volumeControlStream = AudioManager.STREAM_ALARM
        AlarmVolumeController.readAllStreamsPercent(this)

        val launchedForAdhan = intent?.getBooleanExtra(EXTRA_ADHAN_TRIGGERED, false) == true
        val currentlyPlaying = AdhanPlaybackService.activeAdhanState.value.isActive
        if (!launchedForAdhan && !currentlyPlaying) {
            finish()
            return
        }

        AdhanWakeLockHelper.wakeScreenForAdhan(this)
        launchPrayerNameState.value = intent?.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: "الصلاة"
        launchMuezzinNameState.value = intent?.getStringExtra(EXTRA_MUEZZIN_NAME) ?: ""

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    stopAdhanAndClose()
                }
            }
        )

        setContent {
            val activeState by AdhanPlaybackService.activeAdhanState.collectAsStateWithLifecycle()
            val alarmVolumePercent by AlarmVolumeController.liveAlarmVolumePercent.collectAsStateWithLifecycle()
            var sawActiveService by remember { mutableStateOf(activeState.isActive) }

            LaunchedEffect(activeState.isActive) {
                if (activeState.isActive) {
                    sawActiveService = true
                    AlarmVolumeController.readAlarmStreamPercent(this@AdhanAlertActivity)
                } else if (sawActiveService) {
                    // Service ended or stopped externally -> automatically close Adhan-only screen
                    if (!isFinishing && !isDestroyed) {
                        isClosing = true
                        finish()
                    }
                }
            }

            val prayerName = if (activeState.isActive) activeState.prayerName else launchPrayerNameState.value
            val muezzinName = if (activeState.isActive) activeState.muezzinName else launchMuezzinNameState.value
            val isFajr = prayerName.contains("الفجر")
            val effectiveMuezzinId = if (activeState.isActive && activeState.muezzinId.isNotBlank()) {
                activeState.muezzinId
            } else if (isFajr) {
                com.example.data.model.MuezzinCatalog.DEFAULT_FAJR_ADHAN_ID
            } else {
                com.example.data.model.MuezzinCatalog.DEFAULT_ADHAN_ID
            }

            // When launched via service, strictly mirror MediaPlayer's isAudioPlaying & positionMs;
            // only use standalone preview timing if activity opened outside an active service instance.
            var standalonePosMs by remember { androidx.compose.runtime.mutableLongStateOf(2_500L) }
            LaunchedEffect(activeState.isActive) {
                if (!activeState.isActive) {
                    while (true) {
                        kotlinx.coroutines.delay(500L)
                        standalonePosMs += 500L
                    }
                }
            }

            MiqatTheme {
                AdhanOverlayContent(
                    prayerName = prayerName,
                    muezzinName = muezzinName,
                    isFajr = isFajr,
                    onCloseAdhan = { stopAdhanAndClose() },
                    isAudioPlaying = if (activeState.isActive) activeState.isAudioPlaying else true,
                    audioPositionMs = if (activeState.isActive) activeState.positionMs else standalonePosMs,
                    audioDurationMs = if (activeState.isActive && activeState.durationMs > 0L) activeState.durationMs else 249_100L,
                    muezzinId = effectiveMuezzinId,
                    isShortMode = activeState.isActive && activeState.isShortMode,
                    alarmVolumePercent = alarmVolumePercent,
                    onRaiseAlarmVolume = {
                        AlarmVolumeController.handleHardwareVolumeKey(
                            context = this@AdhanAlertActivity,
                            raise = true,
                            showSystemUi = true
                        )
                    },
                    onLowerAlarmVolume = {
                        AlarmVolumeController.handleHardwareVolumeKey(
                            context = this@AdhanAlertActivity,
                            raise = false,
                            showSystemUi = true
                        )
                    },
                    onSetAlarmVolumePercent = { percent ->
                        AlarmVolumeController.applyAlarmStreamVolume(
                            context = this@AdhanAlertActivity,
                            volumePercent = percent,
                            showSystemUi = false
                        )
                    }
                )
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP || event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                AlarmVolumeController.handleHardwareVolumeKey(
                    context = this,
                    raise = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP,
                    showSystemUi = true
                )
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onStart() {
        super.onStart()
        isCurrentlyVisible = true
        volumeControlStream = AudioManager.STREAM_ALARM
        AlarmVolumeController.readAllStreamsPercent(this)
    }

    override fun onStop() {
        isCurrentlyVisible = false
        super.onStop()
    }

    override fun onDestroy() {
        isCurrentlyVisible = false
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureShowOverLockScreen()
        AdhanWakeLockHelper.wakeScreenForAdhan(this)
        volumeControlStream = AudioManager.STREAM_ALARM
        AlarmVolumeController.readAllStreamsPercent(this)
        intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME)?.let {
            launchPrayerNameState.value = it
        }
        intent.getStringExtra(EXTRA_MUEZZIN_NAME)?.let {
            launchMuezzinNameState.value = it
        }
    }

    private fun stopAdhanAndClose() {
        if (isClosing) return
        isClosing = true
        isCurrentlyVisible = false
        AdhanPlaybackService.stopAdhan(this)
        if (!isFinishing && !isDestroyed) {
            finish()
        }
    }

    @Suppress("DEPRECATION")
    private fun configureShowOverLockScreen() {
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
    }

    companion object {
        const val EXTRA_ADHAN_TRIGGERED = "extra_adhan_triggered"
        const val EXTRA_MUEZZIN_NAME = "extra_muezzin_name"

        @Volatile
        var isCurrentlyVisible: Boolean = false
            internal set
    }
}
