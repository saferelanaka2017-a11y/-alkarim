package com.example

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.PrayerAlarmScheduler
import com.example.ui.components.AdhanVisualCatalog
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class AdhanOverlayTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun `adhan visual catalog includes modern mosque photos and Arabic Adhan text including fajr phrase`() {
        assertTrue(AdhanVisualCatalog.modernMosquePhotos.size >= 10)
        assertTrue(com.example.data.model.BackgroundPreset.entries.size >= 14)
        assertTrue(com.example.data.model.BackgroundPreset.MOSQUE_ROTATING.isSlideshow)

        val dhuhrPhrases = AdhanVisualCatalog.phrasesForPrayer(isFajr = false)
        assertTrue(dhuhrPhrases.first().contains("اللَّهُ أَكْبَرُ"))
        assertTrue(dhuhrPhrases.any { it.contains("أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ") })
        assertTrue(dhuhrPhrases.any { it.contains("حَيَّ عَلَى الصَّلَاةِ") })
        assertFalse(dhuhrPhrases.any { it.contains("النَّوْمِ") })

        val fajrPhrases = AdhanVisualCatalog.phrasesForPrayer(isFajr = true)
        assertTrue(fajrPhrases.any { it.contains("الصَّلَاةُ خَيْرٌ مِنَ النَّوْمِ") })
    }

    @Test
    fun `synced vocal cues return phrases only during muezzin voice windows and null in silence`() {
        val defaultId = com.example.data.model.MuezzinCatalog.DEFAULT_ADHAN_ID
        val fajrId = com.example.data.model.MuezzinCatalog.DEFAULT_FAJR_ADHAN_ID

        // Silent intro (500ms) and inter-phrase pause (16_500ms) must return null (no text)
        org.junit.Assert.assertNull(
            AdhanVisualCatalog.resolveSyncedCue(defaultId, isFajr = false, isShortMode = false, positionMs = 500L, durationMs = 173_053L)
        )
        org.junit.Assert.assertNull(
            AdhanVisualCatalog.resolveSyncedCue(defaultId, isFajr = false, isShortMode = false, positionMs = 16_500L, durationMs = 173_053L)
        )
        org.junit.Assert.assertNull(
            AdhanVisualCatalog.resolveSyncedCue(defaultId, isFajr = false, isShortMode = false, positionMs = 172_000L, durationMs = 173_053L)
        )

        // Active voice positions advance through Adhan phrases in sync with audio
        val takbirCue = AdhanVisualCatalog.resolveSyncedCue(defaultId, isFajr = false, isShortMode = false, positionMs = 5_000L, durationMs = 173_053L)
        assertTrue(takbirCue?.text?.contains("اللَّهُ أَكْبَرُ") == true)

        val hayyaSalahCue = AdhanVisualCatalog.resolveSyncedCue(defaultId, isFajr = false, isShortMode = false, positionMs = 100_000L, durationMs = 173_053L)
        assertTrue(hayyaSalahCue?.text?.contains("حَيَّ عَلَى الصَّلَاةِ") == true)

        val tawhidCue = AdhanVisualCatalog.resolveSyncedCue(defaultId, isFajr = false, isShortMode = false, positionMs = 165_000L, durationMs = 173_053L)
        assertTrue(tawhidCue?.text?.contains("لَا إِلَهَ إِلَّا اللَّهُ") == true)

        // Fajr Tathwib cue syncs at 185s
        val fajrTathwibCue = AdhanVisualCatalog.resolveSyncedCue(fajrId, isFajr = true, isShortMode = false, positionMs = 185_000L, durationMs = 249_100L)
        assertTrue(fajrTathwibCue?.text?.contains("الصَّلَاةُ خَيْرٌ مِنَ النَّوْمِ") == true)

        // Built-in gentle chime shows first Takbir only; quick alert chime & short mode show Hayya 'ala al-Falah
        val gentleTakbirCue = AdhanVisualCatalog.resolveSyncedCue(
            "builtin_hijaz_chime",
            isFajr = false,
            isShortMode = false,
            positionMs = 3_000L,
            durationMs = 13_662L
        )
        assertTrue(gentleTakbirCue?.text?.contains("اللَّهُ أَكْبَرُ") == true)

        val quickFalahCue = AdhanVisualCatalog.resolveSyncedCue(
            "builtin_takbir_chime",
            isFajr = false,
            isShortMode = false,
            positionMs = 3_000L,
            durationMs = 9_927L
        )
        assertTrue(quickFalahCue?.text?.contains("حَيَّ عَلَى الْفَلَاحِ") == true)

        val shortModeCue = AdhanVisualCatalog.resolveSyncedCue(
            defaultId,
            isFajr = false,
            isShortMode = true,
            positionMs = 3_000L,
            durationMs = 9_927L
        )
        assertTrue(shortModeCue?.text?.contains("حَيَّ عَلَى الْفَلَاحِ") == true)
    }

    @Test
    fun `adhan alert activity closes immediately when launched outside Adhan time`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = Robolectric.buildActivity(
            AdhanAlertActivity::class.java,
            Intent(context, AdhanAlertActivity::class.java)
        ).create()
        assertTrue(controller.get().isFinishing)
    }

    @Test
    fun `adhan alert activity displays mosque photo, Arabic Allahu Akbar calligraphy, and closes on X button`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.service.AlarmVolumeController.applyAlarmStreamVolume(context, 80)
        val intent = Intent(context, AdhanAlertActivity::class.java).apply {
            putExtra(AdhanAlertActivity.EXTRA_ADHAN_TRIGGERED, true)
            putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, "الفجر")
            putExtra(AdhanAlertActivity.EXTRA_MUEZZIN_NAME, "الشيخ ياسر الدوسري")
        }

        ActivityScenario.launch<AdhanAlertActivity>(intent).use { scenario ->
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("adhan_time_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("adhan_mosque_image").assertIsDisplayed()
            composeRule.onNodeWithTag("adhan_current_phrase_card").assertIsDisplayed()
            composeRule.onNodeWithText("الجامع الأبيض المعاصر").assertIsDisplayed()
            composeRule.onNodeWithTag("adhan_close_x_button").assertIsDisplayed()
            composeRule.onNodeWithTag("adhan_bottom_close_btn").assertDoesNotExist()

            // Alarm volume controls bar & raise/lower buttons are visible and adjust STREAM_ALARM
            composeRule.onNodeWithTag("adhan_volume_bar").assertIsDisplayed()
            composeRule.onNodeWithTag("adhan_volume_down_btn").assertIsDisplayed()
            composeRule.onNodeWithTag("adhan_volume_up_btn").assertIsDisplayed()
            composeRule.onNodeWithTag("adhan_volume_slider").assertIsDisplayed()

            composeRule.onNodeWithTag("adhan_volume_down_btn").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("adhan_volume_up_btn").performClick()
            composeRule.waitForIdle()

            scenario.onActivity { activity ->
                assertTrue(activity.volumeControlStream == android.media.AudioManager.STREAM_ALARM)
                val upDown = android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_VOLUME_UP)
                assertTrue(activity.dispatchKeyEvent(upDown))
            }

            // Switch to next modern mosque image
            composeRule.onNodeWithTag("adhan_switch_photo_btn").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("عمارة المساجد الحديثة المضيئة").assertIsDisplayed()

            // Tap X button to stop Adhan playback and close screen cleanly
            composeRule.onNodeWithTag("adhan_close_x_button").performClick()
            composeRule.waitForIdle()

            scenario.onActivity { activity ->
                assertTrue(activity.isFinishing)
                assertFalse(com.example.service.AdhanPlaybackService.activeAdhanState.value.isActive)
                val stoppedService = Shadows.shadowOf(activity).nextStoppedService
                assertTrue(
                    stoppedService?.component?.className == com.example.service.AdhanPlaybackService::class.java.name
                )
            }
        }
    }

    @Test
    fun `stopAdhan safely resets state when service is inactive without throwing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.service.AdhanPlaybackService.stopAdhan(context)
        assertFalse(com.example.service.AdhanPlaybackService.activeAdhanState.value.isActive)
    }

    @Test
    fun `adhan notification channel supports lockscreen public visibility, high importance, and bypassDnd`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.alarm.NotificationChannels.createAll(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val channel = nm.getNotificationChannel(com.example.alarm.NotificationChannels.ADHAN_ALERTS_CHANNEL_ID)
        org.junit.Assert.assertNotNull(channel)
        org.junit.Assert.assertEquals(android.app.NotificationManager.IMPORTANCE_HIGH, channel!!.importance)
        org.junit.Assert.assertEquals(android.app.Notification.VISIBILITY_PUBLIC, channel.lockscreenVisibility)
        assertTrue(channel.canBypassDnd())
    }

    @Test
    fun `adhan alert activity sets lock screen and screen turn on flags and wake helper executes cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.service.AdhanWakeLockHelper.wakeScreenForAdhan(context, timeoutMs = 5_000L)
        val cpuLock = com.example.service.AdhanWakeLockHelper.acquirePlaybackCpuLock(context, maxDurationMs = 5_000L)
        com.example.service.AdhanWakeLockHelper.releaseWakeLock(cpuLock)

        val intent = Intent(context, AdhanAlertActivity::class.java).apply {
            putExtra(AdhanAlertActivity.EXTRA_ADHAN_TRIGGERED, true)
            putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, "العصر")
            putExtra(AdhanAlertActivity.EXTRA_MUEZZIN_NAME, "إسلام صبحي")
        }

        ActivityScenario.launch<AdhanAlertActivity>(intent).use { scenario ->
            composeRule.waitForIdle()
            scenario.onActivity { activity ->
                val flags = activity.window.attributes.flags
                assertTrue((flags and android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0)
                assertTrue((flags and android.view.WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON) != 0)
                assertTrue((flags and android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED) != 0)
                assertTrue((flags and android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON) != 0)
            }
        }
    }

    @Test
    fun `adhan alarm receiver wakes device and starts foreground playback service for full adhan`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val receiver = com.example.alarm.AdhanAlarmReceiver()
        val intent = Intent(context, com.example.alarm.AdhanAlarmReceiver::class.java).apply {
            putExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY, "2026-11-21")
            putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_ID, "dhuhr")
            putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, "الظهر")
            putExtra(PrayerAlarmScheduler.EXTRA_ALERT_MODE, com.example.data.model.PrayerAlertMode.FULL_ADHAN.id)
            putExtra(PrayerAlarmScheduler.EXTRA_IS_PRE_REMINDER, false)
        }
        receiver.onReceive(context, intent)

        val startedService = Shadows.shadowOf(context as android.app.Application).nextStartedService
        org.junit.Assert.assertNotNull(startedService)
        org.junit.Assert.assertEquals(
            com.example.service.AdhanPlaybackService::class.java.name,
            startedService?.component?.className
        )
        org.junit.Assert.assertEquals(
            com.example.service.AdhanPlaybackService.ACTION_START_ADHAN,
            startedService?.action
        )
    }
}
