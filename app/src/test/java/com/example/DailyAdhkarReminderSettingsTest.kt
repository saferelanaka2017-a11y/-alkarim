package com.example

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.alarm.DhikrReminderReceiver
import com.example.alarm.DhikrReminderScheduler
import com.example.data.local.DhikrTimerSettings
import com.example.data.local.PreferencesRepository
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MiqatTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h892dp-xxhdpi")
class DailyAdhkarReminderSettingsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var repo: PreferencesRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        val wmConfig = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.ERROR)
            .setExecutor(SynchronousExecutor())
            .build()
        runCatching { WorkManagerTestInitHelper.initializeTestWorkManager(context, wmConfig) }
        Shadows.shadowOf(context as MiqatApplication)
            .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        runBlocking {
            (context.applicationContext as? MiqatApplication)?.startupJob?.join()
            repo = PreferencesRepository(context)
            repo.clearAllPreferences()
        }
    }

    @Test
    fun `scheduler computes daily rollover and schedules or cancels morning and evening alarms`() = runBlocking {
        // Check rollover math: if now is 06:00, 06:30 stays same day; 05:30 rolls to next day
        val sixAm = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.NOVEMBER)
            set(Calendar.DAY_OF_MONTH, 30)
            set(Calendar.HOUR_OF_DAY, 6)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val sameDayTrigger = DhikrReminderScheduler.computeNextDailyTrigger(6, 30, sixAm)
        val sameCal = Calendar.getInstance().apply { timeInMillis = sameDayTrigger }
        assertEquals(30, sameCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(6, sameCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, sameCal.get(Calendar.MINUTE))

        val nextDayTrigger = DhikrReminderScheduler.computeNextDailyTrigger(5, 30, sixAm)
        val nextCal = Calendar.getInstance().apply { timeInMillis = nextDayTrigger }
        assertEquals(1, nextCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(5, nextCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, nextCal.get(Calendar.MINUTE))

        // Persist settings and verify AlarmManager registration
        repo.updateDhikrTimerSettings {
            it.copy(
                morningReminderEnabled = true,
                morningHour = 5,
                morningMinute = 45,
                eveningReminderEnabled = true,
                eveningHour = 17,
                eveningMinute = 15
            )
        }
        val settings = repo.getSnapshot().dhikrTimer
        DhikrReminderScheduler.scheduleAll(context, settings)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = Shadows.shadowOf(alarmManager)
        val kinds = shadowAlarm.scheduledAlarms.mapNotNull { alarm ->
            alarm.operation?.let { Shadows.shadowOf(it).savedIntent }
                ?.getStringExtra(DhikrReminderScheduler.EXTRA_REMINDER_KIND)
        }
        assertTrue(kinds.contains(DhikrReminderScheduler.KIND_MORNING))
        assertTrue(kinds.contains(DhikrReminderScheduler.KIND_EVENING))

        // Disabling both removes both alarms
        DhikrReminderScheduler.scheduleAll(
            context,
            DhikrTimerSettings(morningReminderEnabled = false, eveningReminderEnabled = false)
        )
        val remainingKinds = shadowAlarm.scheduledAlarms.mapNotNull { alarm ->
            alarm.operation?.let { Shadows.shadowOf(it).savedIntent }
                ?.getStringExtra(DhikrReminderScheduler.EXTRA_REMINDER_KIND)
        }
        assertFalse(remainingKinds.contains(DhikrReminderScheduler.KIND_MORNING))
        assertFalse(remainingKinds.contains(DhikrReminderScheduler.KIND_EVENING))
    }

    @Test
    fun `receiver posts morning and evening notifications with deep-link intent extras`() {
        val notifManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNotif = Shadows.shadowOf(notifManager)
        shadowNotif.allNotifications.clear()

        DhikrReminderReceiver.showDhikrNotification(
            context = context,
            kind = DhikrReminderScheduler.KIND_MORNING,
            phrase = "حان وقت أذكار الصباح — حافظ على وردك اليومي",
            soundEnabled = true
        )
        DhikrReminderReceiver.showDhikrNotification(
            context = context,
            kind = DhikrReminderScheduler.KIND_EVENING,
            phrase = "حان وقت أذكار المساء — طمأنينة لقلبك وحفظاً ليومك",
            soundEnabled = true
        )

        val morningNotif = shadowNotif.getNotification(4202)
        val eveningNotif = shadowNotif.getNotification(4203)
        assertNotNull(morningNotif)
        assertNotNull(eveningNotif)
        assertEquals("أذكار الصباح • alkarim", morningNotif!!.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("أذكار المساء • alkarim", eveningNotif!!.extras.getString(Notification.EXTRA_TITLE))

        val morningIntent = Shadows.shadowOf(morningNotif.contentIntent).savedIntent
        val eveningIntent = Shadows.shadowOf(eveningNotif.contentIntent).savedIntent
        assertEquals(DhikrReminderScheduler.KIND_MORNING, morningIntent.getStringExtra(DhikrReminderScheduler.EXTRA_REMINDER_KIND))
        assertEquals(DhikrReminderScheduler.KIND_EVENING, eveningIntent.getStringExtra(DhikrReminderScheduler.EXTRA_REMINDER_KIND))
    }

    @Test
    fun `settings screen configures morning and evening daily reminders, time picker, presets, and tests`() {
        val baseSnapshot = runBlocking { repo.getSnapshot() }
        var snapshot by mutableStateOf(baseSnapshot)
        var testedMorning: Boolean? = null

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
                    onUpdateTimingSource = {},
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
                    onUpdateMorningAdhkarReminder = { enabled, h, m ->
                        snapshot = snapshot.copy(
                            dhikrTimer = snapshot.dhikrTimer.copy(
                                morningReminderEnabled = enabled,
                                morningHour = h,
                                morningMinute = m
                            )
                        )
                    },
                    onUpdateEveningAdhkarReminder = { enabled, h, m ->
                        snapshot = snapshot.copy(
                            dhikrTimer = snapshot.copy(
                                dhikrTimer = snapshot.dhikrTimer.copy(
                                    eveningReminderEnabled = enabled,
                                    eveningHour = h,
                                    eveningMinute = m
                                )
                            ).dhikrTimer
                        )
                    },
                    onTestDailyAdhkarReminder = { isMorning -> testedMorning = isMorning }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_adhkar_reminders_card"))
        composeRule.onNodeWithTag("settings_adhkar_reminders_card").assertIsDisplayed()

        // Toggle morning and evening switches
        composeRule.onNodeWithTag("settings_morning_adhkar_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(snapshot.dhikrTimer.morningReminderEnabled)
        composeRule.onNodeWithTag("settings_morning_adhkar_status").assertTextContains("مُفعّل يومياً", substring = true)

        composeRule.onNodeWithTag("settings_evening_adhkar_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(snapshot.dhikrTimer.eveningReminderEnabled)
        composeRule.onNodeWithTag("settings_evening_adhkar_status").assertTextContains("مُفعّل يومياً", substring = true)

        // Tap quick presets for morning (05:30) and evening (16:30)
        composeRule.onNodeWithTag("settings_morning_preset_5_30").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(5, snapshot.dhikrTimer.morningHour)
        assertEquals(30, snapshot.dhikrTimer.morningMinute)

        composeRule.onNodeWithTag("settings_evening_preset_16_30").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(16, snapshot.dhikrTimer.eveningHour)
        assertEquals(30, snapshot.dhikrTimer.eveningMinute)

        // Open M3 TimePicker dialog for morning and confirm
        composeRule.onNodeWithTag("settings_morning_adhkar_time_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_adhkar_time_confirm_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Trigger both test notification buttons
        composeRule.onNodeWithTag("settings_test_morning_adhkar_btn").performScrollTo().performClick()
        assertEquals(true, testedMorning)
        composeRule.onNodeWithTag("settings_test_evening_adhkar_btn").performScrollTo().performClick()
        assertEquals(false, testedMorning)
    }
}
