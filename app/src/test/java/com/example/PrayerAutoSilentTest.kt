package com.example

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.PrayerAlarmScheduler
import com.example.alarm.PrayerSilentController
import com.example.alarm.PrayerSilentReceiver
import com.example.data.local.AutoSilentMode
import com.example.data.local.PrayerAutoSilentSettings
import com.example.data.local.PreferencesRepository
import com.example.data.local.UserPreferencesSnapshot
import com.example.data.model.PrayerTimingSource
import com.example.data.model.PrayerType
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MiqatTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrayerAutoSilentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `preferences repository defaults auto silent to disabled and persists updates`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = PreferencesRepository(context)
        repo.clearAllPreferences()

        val initial = repo.getSnapshot()
        assertFalse(initial.autoSilent.enabled)
        assertEquals(AutoSilentMode.SILENT, initial.autoSilent.silentMode)
        assertEquals(20, initial.autoSilent.durationMinutes)
        assertEquals(0, initial.autoSilent.delayAfterAdhanMinutes)
        assertEquals(
            setOf(PrayerType.FAJR, PrayerType.DHUHR, PrayerType.ASR, PrayerType.MAGHRIB, PrayerType.ISHA),
            initial.autoSilent.selectedPrayers
        )

        repo.updateAutoSilentSettings {
            it.copy(
                enabled = true,
                selectedPrayers = setOf(PrayerType.FAJR, PrayerType.MAGHRIB, PrayerType.SUNRISE),
                delayAfterAdhanMinutes = 5,
                durationMinutes = 30,
                silentMode = AutoSilentMode.VIBRATE
            )
        }

        val updated = repo.getSnapshot()
        assertTrue(updated.autoSilent.enabled)
        assertEquals(setOf(PrayerType.FAJR, PrayerType.MAGHRIB), updated.autoSilent.selectedPrayers)
        assertEquals(5, updated.autoSilent.delayAfterAdhanMinutes)
        assertEquals(30, updated.autoSilent.durationMinutes)
        assertEquals(AutoSilentMode.VIBRATE, updated.autoSilent.silentMode)
    }

    @Test
    fun `silent controller switches to vibrate and silent and restores previous ringer mode`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Clear any leftover state
        PrayerSilentController.restorePreviousRingerMode(context)

        // Start in normal ringer mode, enter VIBRATE
        am.ringerMode = AudioManager.RINGER_MODE_NORMAL
        val enteredVibrate = PrayerSilentController.enterPrayerSilentMode(
            context = context,
            mode = AutoSilentMode.VIBRATE,
            restoreAtMillis = System.currentTimeMillis() + 600_000L
        )
        assertTrue(enteredVibrate)
        assertEquals(AudioManager.RINGER_MODE_VIBRATE, am.ringerMode)
        assertTrue(PrayerSilentController.isManagingSilent(context))

        // Should not restore before deadline
        assertFalse(PrayerSilentController.restoreIfExpired(context, System.currentTimeMillis() + 1_000L))
        assertTrue(PrayerSilentController.isManagingSilent(context))

        // Restore at deadline
        assertTrue(PrayerSilentController.restoreIfExpired(context, System.currentTimeMillis() + 700_000L))
        assertEquals(AudioManager.RINGER_MODE_NORMAL, am.ringerMode)
        assertFalse(PrayerSilentController.isManagingSilent(context))

        // Restoring again does nothing
        assertFalse(PrayerSilentController.restorePreviousRingerMode(context))

        // Grant DND policy access and test SILENT mode preservation of previous VIBRATE ringer
        Shadows.shadowOf(nm).setNotificationPolicyAccessGranted(true)
        am.ringerMode = AudioManager.RINGER_MODE_VIBRATE
        val enteredSilent = PrayerSilentController.enterPrayerSilentMode(
            context = context,
            mode = AutoSilentMode.SILENT,
            restoreAtMillis = System.currentTimeMillis() + 300_000L
        )
        assertTrue(enteredSilent)
        assertEquals(AudioManager.RINGER_MODE_SILENT, am.ringerMode)
        assertTrue(PrayerSilentController.restorePreviousRingerMode(context))
        assertEquals(AudioManager.RINGER_MODE_VIBRATE, am.ringerMode)
    }

    @Test
    fun `prayer alarm scheduler schedules and cancels silent alarms via controller`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = Shadows.shadowOf(alarmManager)

        val baseSnapshot = PreferencesRepository(context).getSnapshot()
        val enabledSnapshot = baseSnapshot.copy(
            autoSilent = PrayerAutoSilentSettings(
                enabled = true,
                selectedPrayers = setOf(PrayerType.FAJR, PrayerType.ASR),
                delayAfterAdhanMinutes = 5,
                durationMinutes = 20,
                silentMode = AutoSilentMode.VIBRATE
            )
        )

        PrayerAlarmScheduler.scheduleUpcomingAlarms(context, enabledSnapshot, scheduleWorkManager = false)

        val scheduledActions = shadowAlarm.scheduledAlarms.mapNotNull { alarm ->
            val pending = alarm.operation ?: return@mapNotNull null
            Shadows.shadowOf(pending).savedIntent?.action
        }
        assertTrue(scheduledActions.contains(PrayerSilentReceiver.ACTION_ENTER_SILENT))
        assertTrue(scheduledActions.contains(PrayerSilentReceiver.ACTION_EXIT_SILENT))

        val disabledSnapshot = enabledSnapshot.copy(
            autoSilent = enabledSnapshot.autoSilent.copy(enabled = false)
        )
        PrayerAlarmScheduler.scheduleUpcomingAlarms(context, disabledSnapshot, scheduleWorkManager = false)

        val remainingActions = shadowAlarm.scheduledAlarms.mapNotNull { alarm ->
            val pending = alarm.operation ?: return@mapNotNull null
            Shadows.shadowOf(pending).savedIntent?.action
        }
        assertFalse(remainingActions.contains(PrayerSilentReceiver.ACTION_ENTER_SILENT))
        assertFalse(remainingActions.contains(PrayerSilentReceiver.ACTION_EXIT_SILENT))
    }

    @Test
    fun `prayer silent receiver handles enter and exit broadcasts`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        PrayerSilentController.restorePreviousRingerMode(context)
        am.ringerMode = AudioManager.RINGER_MODE_NORMAL

        val receiver = PrayerSilentReceiver()
        receiver.onReceive(
            context,
            Intent(context, PrayerSilentReceiver::class.java).apply {
                action = PrayerSilentReceiver.ACTION_ENTER_SILENT
                putExtra(PrayerSilentReceiver.EXTRA_PRAYER_NAME, "الظهر")
                putExtra(PrayerSilentReceiver.EXTRA_SILENT_MODE, AutoSilentMode.VIBRATE.id)
                putExtra(PrayerSilentReceiver.EXTRA_RESTORE_AT_MILLIS, System.currentTimeMillis() + 120_000L)
            }
        )
        assertEquals(AudioManager.RINGER_MODE_VIBRATE, am.ringerMode)
        assertTrue(PrayerSilentController.isManagingSilent(context))

        receiver.onReceive(
            context,
            Intent(context, PrayerSilentReceiver::class.java).apply {
                action = PrayerSilentReceiver.ACTION_EXIT_SILENT
                putExtra(PrayerSilentReceiver.EXTRA_PRAYER_NAME, "الظهر")
            }
        )
        assertEquals(AudioManager.RINGER_MODE_NORMAL, am.ringerMode)
        assertFalse(PrayerSilentController.isManagingSilent(context))
    }

    @Test
    fun `settings screen renders optional auto silent card and toggles options`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var enabledState = false
        val baseSnapshot = runBlocking { PreferencesRepository(context).getSnapshot() }
        val snapshot = baseSnapshot.copy(
            autoSilent = PrayerAutoSilentSettings(
                enabled = true,
                selectedPrayers = setOf(PrayerType.FAJR, PrayerType.DHUHR),
                delayAfterAdhanMinutes = 0,
                durationMinutes = 20,
                silentMode = AutoSilentMode.VIBRATE
            )
        )

        composeRule.setContent {
            MiqatTheme {
                SettingsScreen(
                    prefs = snapshot,
                    isDetectingGps = false,
                    isSyncingOnline = false,
                    onlineSyncStatus = null,
                    queuedWorkCount = 0,
                    isCheckingAppUpdate = false,
                    appUpdateStatusMessage = null,
                    onOpenCityPicker = {},
                    onRequestGps = {},
                    onUpdateTimingSource = { _: PrayerTimingSource -> },
                    onSyncOnlineNow = {},
                    onUpdatePrayerOffset = { _, _ -> },
                    onUpdateDstOffset = {},
                    onResetManualOffsets = {},
                    onTestWorkManagerNotification = {},
                    onToggleAutoUpdateCheck = {},
                    onSaveAndCheckAppUpdate = {},
                    onUpdateThemeMode = {},
                    onUpdateColorStyle = {},
                    onUpdateBackgroundPreset = {},
                    onUpdateBackgroundDimOpacity = {},
                    onUpdateUse24Hour = {},
                    onUpdateCalcMethod = {},
                    onUpdateJuristicMethod = {},
                    onUpdateHighLatRule = {},
                    onClearAllLocalData = {},
                    onUpdateAutoSilentEnabled = { enabledState = it }
                )
            }
        }

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("auto_silent_card"))
        composeRule.onNodeWithTag("auto_silent_card").assertIsDisplayed()
        composeRule.onNodeWithTag("silent_mode_vibrate").assertIsDisplayed()
        composeRule.onNodeWithTag("silent_prayer_chip_fajr").assertIsDisplayed()
        composeRule.onNodeWithTag("auto_silent_switch").performClick()
        assertFalse(enabledState)
        composeRule.onNodeWithTag("silent_duration_20").performScrollTo().assertIsDisplayed()
    }
}
