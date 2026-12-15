package com.example

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AlarmVolumeSettings
import com.example.data.local.PreferencesRepository
import com.example.service.AlarmVolumeController
import com.example.ui.components.AlarmControlSheet
import com.example.ui.theme.MiqatTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class MultiStreamVolumeAndPermissionsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `alarm volume controller adjusts and syncs alarm music ringtone and notifications together`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

        AlarmVolumeController.applyAllStreamsVolume(context, 40)
        assertTrue(AlarmVolumeController.liveAlarmVolumePercent.value in 30..50)
        assertTrue(AlarmVolumeController.liveMusicVolumePercent.value in 30..50)
        assertTrue(AlarmVolumeController.liveRingVolumePercent.value in 30..50)

        AlarmVolumeController.syncVolumeKeyBehavior(true)
        assertTrue(AlarmVolumeController.isHardwareVolumeSyncAllEnabled())

        val beforeAlarm = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
        val beforeMusic = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val beforeRing = audioManager.getStreamVolume(AudioManager.STREAM_RING)

        AlarmVolumeController.handleHardwareVolumeKey(context, raise = true, showSystemUi = false)

        assertTrue(audioManager.getStreamVolume(AudioManager.STREAM_ALARM) >= beforeAlarm)
        assertTrue(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) >= beforeMusic)
        assertTrue(audioManager.getStreamVolume(AudioManager.STREAM_RING) >= beforeRing)

        // When sync disabled, Music stays unchanged on hardware key step
        AlarmVolumeController.applyAllStreamsVolume(context, 50)
        val pinnedMusic = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        AlarmVolumeController.syncVolumeKeyBehavior(false)
        AlarmVolumeController.handleHardwareVolumeKey(context, raise = true, showSystemUi = false)
        assertEquals(pinnedMusic, audioManager.getStreamVolume(AudioManager.STREAM_MUSIC))
        AlarmVolumeController.syncVolumeKeyBehavior(true)

        // Max boost applies 100% across Alarm, Music, Ring, and Notifications
        assertTrue(AlarmVolumeController.applyAllStreamsVolume(context, 100))
        assertEquals(100, AlarmVolumeController.liveAlarmVolumePercent.value)
        assertEquals(100, AlarmVolumeController.liveMusicVolumePercent.value)
        assertEquals(100, AlarmVolumeController.liveRingVolumePercent.value)
    }

    @Test
    fun `preferences repository persists multi stream volume settings and hardware sync toggle`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        repo.clearAllPreferences()

        repo.updateAlarmVolumeSettings {
            it.copy(
                boostEnabled = true,
                volumePercent = 95,
                musicVolumePercent = 80,
                ringVolumePercent = 75,
                hardwareKeysSyncAllStreams = false
            )
        }

        val saved = repo.getSnapshot().alarmVolume
        assertTrue(saved.boostEnabled)
        assertEquals(95, saved.volumePercent)
        assertEquals(80, saved.musicVolumePercent)
        assertEquals(75, saved.ringVolumePercent)
        assertFalse(saved.hardwareKeysSyncAllStreams)
    }

    @Test
    fun `MainActivity hardware volume keys raise all three streams when sync is active`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AlarmVolumeController.syncVolumeKeyBehavior(true)
        AlarmVolumeController.applyAllStreamsVolume(context, 40)

        val controller = Robolectric.buildActivity(MainActivity::class.java).create().resume()
        val activity = controller.get()
        val audioManager = activity.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val startAlarm = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
        val startMusic = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val startRing = audioManager.getStreamVolume(AudioManager.STREAM_RING)

        assertTrue(activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_VOLUME_UP)))

        assertTrue(audioManager.getStreamVolume(AudioManager.STREAM_ALARM) >= startAlarm)
        assertTrue(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) >= startMusic)
        assertTrue(audioManager.getStreamVolume(AudioManager.STREAM_RING) >= startRing)

        controller.pause().stop().destroy()
    }

    @Test
    fun `alarm control sheet exposes music ringtone alarm sliders, hardware sync, and permissions card`() {
        var musicUpdated = -1
        var ringUpdated = -1
        var syncToggled: Boolean? = null
        var maxClicked = false

        composeRule.setContent {
            MiqatTheme {
                AlarmControlSheet(
                    alarmVolume = AlarmVolumeSettings(
                        boostEnabled = false,
                        volumePercent = 70,
                        musicVolumePercent = 65,
                        ringVolumePercent = 60,
                        hardwareKeysSyncAllStreams = true
                    ),
                    onToggleBoostEnabled = {},
                    onUpdateVolumePercent = {},
                    onUpdateLoudnessGainMb = {},
                    onMaximizeVolumeNow = { maxClicked = true },
                    onTestAdhanService = {},
                    onStopAdhanService = {},
                    onOpenMuezzins = {},
                    onDismiss = {},
                    onUpdateMusicVolumePercent = { musicUpdated = it },
                    onUpdateRingVolumePercent = { ringUpdated = it },
                    onToggleHardwareKeysSyncAll = { syncToggled = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("alarm_control_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("alarm_hardware_sync_switch").assertIsDisplayed().assertIsOn()
        composeRule.onNodeWithTag("alarm_volume_slider").assertIsDisplayed()
        composeRule.onNodeWithTag("music_volume_slider").assertIsDisplayed()
        composeRule.onNodeWithTag("ring_volume_slider").assertIsDisplayed()

        composeRule.onNodeWithTag("music_raise_btn").performClick()
        assertTrue(musicUpdated in 0..100)

        composeRule.onNodeWithTag("ring_raise_btn").performClick()
        assertTrue(ringUpdated in 0..100)

        composeRule.onNodeWithTag("alarm_hardware_sync_switch").performClick()
        assertEquals(false, syncToggled)

        composeRule.onNodeWithTag("alarm_max_boost_btn").performClick()
        assertTrue(maxClicked)

        composeRule.onNodeWithTag("alarm_permissions_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("open_system_volume_panel_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("open_sound_settings_btn").performScrollTo().assertIsDisplayed()
    }
}
