package com.example

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import com.example.alarm.AdhanAlarmReceiver
import com.example.alarm.FajrWakeupNotificationHelper
import com.example.alarm.PrayerAlarmScheduler
import com.example.data.local.PreferencesRepository
import com.example.data.model.PrayerAlertConfig
import com.example.data.model.PrayerAlertMode
import com.example.data.model.PrayerType
import com.example.domain.PrayerTimesCalculator
import com.example.ui.components.PrayerAlertSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MiqatTheme
import com.example.worker.PrayerNotificationTracker
import com.example.worker.PrayerNotificationWorker
import com.example.worker.PrayerWorkScheduler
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
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h892dp-xxhdpi")
class FajrWakeupReminderTest {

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

    private fun cairoMillis(year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 10): Long {
        return Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo")).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `preferences default disables optional fajr wakeup reminder and persists toggle`() = runBlocking {
        assertFalse(repo.getSnapshot().fajrWakeupReminderEnabled)

        repo.updateFajrWakeupReminderEnabled(true)
        assertTrue(repo.getSnapshot().fajrWakeupReminderEnabled)

        repo.updateFajrWakeupReminderEnabled(false)
        assertFalse(repo.getSnapshot().fajrWakeupReminderEnabled)
    }

    @Test
    fun `scheduler schedules 30m pre-fajr wakeup alarm year-round alongside regular pre-reminder and cancels when disabled`() = runBlocking {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = Shadows.shadowOf(alarmManager)
        val nonRamadanMillis = cairoMillis(2026, 11, 23, hour = 0, minute = 10)

        val base = repo.getSnapshot()
        // Default disabled -> no Fajr wakeup alarms
        PrayerAlarmScheduler.scheduleUpcomingAlarms(
            context = context,
            prefs = base,
            scheduleWorkManager = false,
            referenceTimeMillis = nonRamadanMillis
        )
        val initialWakeupAlarms = shadowAlarm.scheduledAlarms.filter { alarm ->
            val intent = alarm.operation?.let { Shadows.shadowOf(it).savedIntent }
            intent?.action == PrayerAlarmScheduler.ACTION_FAJR_WAKEUP_REMINDER
        }
        assertTrue("Expected zero Fajr wakeup alarms when disabled", initialWakeupAlarms.isEmpty())

        // Enabled -> schedules 30m before Fajr AND keeps regular 10m pre-Fajr reminder intact
        val enabledSnapshot = base.copy(fajrWakeupReminderEnabled = true)
        val todaySchedule = PrayerTimesCalculator.calculateWithPreferences(
            prefs = enabledSnapshot,
            referenceTimeMillis = nonRamadanMillis,
            dayOffset = 0
        )
        val fajrMillis = todaySchedule.entries.first { it.type == PrayerType.FAJR }.triggerTimeMillis

        PrayerAlarmScheduler.scheduleUpcomingAlarms(
            context = context,
            prefs = enabledSnapshot,
            scheduleWorkManager = true,
            referenceTimeMillis = nonRamadanMillis
        )

        val scheduledWakeup = shadowAlarm.scheduledAlarms.filter { alarm ->
            val intent = alarm.operation?.let { Shadows.shadowOf(it).savedIntent }
            intent?.action == PrayerAlarmScheduler.ACTION_FAJR_WAKEUP_REMINDER
        }
        assertEquals(2, scheduledWakeup.size)

        val todayWakeupAlarm = scheduledWakeup.firstOrNull { alarm ->
            val intent = Shadows.shadowOf(alarm.operation!!).savedIntent
            intent?.getStringExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY) == todaySchedule.dateKey
        }
        assertNotNull(todayWakeupAlarm)
        assertEquals(fajrMillis - 30 * 60_000L, todayWakeupAlarm!!.triggerAtTime)

        val regularPreFajr = shadowAlarm.scheduledAlarms.firstOrNull { alarm ->
            val intent = alarm.operation?.let { Shadows.shadowOf(it).savedIntent } ?: return@firstOrNull false
            intent.action != PrayerAlarmScheduler.ACTION_FAJR_WAKEUP_REMINDER &&
                intent.getStringExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY) == todaySchedule.dateKey &&
                intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_ID) == PrayerType.FAJR.id &&
                intent.getBooleanExtra(PrayerAlarmScheduler.EXTRA_IS_PRE_REMINDER, false)
        }
        assertNotNull("Regular pre-Fajr reminder must not be overwritten", regularPreFajr)

        // WorkManager backup is also queued
        val workInfos = WorkManager.getInstance(context)
            .getWorkInfosByTag(PrayerWorkScheduler.TAG_PRAYER_NOTIFICATION)
            .get()
        assertTrue(
            workInfos.any {
                it.state == WorkInfo.State.ENQUEUED &&
                    it.tags.contains(PrayerWorkScheduler.TAG_PRAYER_NOTIFICATION)
            }
        )

        // Turning off clears scheduled wake-up alarms
        PrayerAlarmScheduler.scheduleUpcomingAlarms(
            context = context,
            prefs = enabledSnapshot.copy(fajrWakeupReminderEnabled = false),
            scheduleWorkManager = false,
            referenceTimeMillis = nonRamadanMillis
        )
        val remainingWakeup = shadowAlarm.scheduledAlarms.filter { alarm ->
            val intent = alarm.operation?.let { Shadows.shadowOf(it).savedIntent }
            intent?.action == PrayerAlarmScheduler.ACTION_FAJR_WAKEUP_REMINDER
        }
        assertTrue(remainingWakeup.isEmpty())
    }

    @Test
    fun `receiver and worker post special Fajr wakeup notification and deduplicate without blocking regular Fajr`() = runBlocking {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)

        val receiver = AdhanAlarmReceiver()
        val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
            action = PrayerAlarmScheduler.ACTION_FAJR_WAKEUP_REMINDER
            putExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY, "2026-11-28")
            putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_ID, PrayerType.FAJR.id)
            putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, PrayerType.FAJR.arabicName)
            putExtra(PrayerAlarmScheduler.EXTRA_IS_FAJR_WAKEUP, true)
            putExtra(PrayerAlarmScheduler.EXTRA_FORMATTED_TIME, "05:01 ص")
            putExtra(PrayerAlarmScheduler.EXTRA_CITY_NAME, "القاهرة")
        }

        receiver.onReceive(context, intent)

        val notif = shadowNm.getNotification(FajrWakeupNotificationHelper.NOTIFICATION_ID)
        assertNotNull(notif)
        val title = notif.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = notif.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        assertTrue("Expected Fajr wakeup title, got: $title", title.contains("الفجر") && title.contains("30"))
        assertTrue("Expected wakeup encouragement text, got: $text", text.contains("الاستيقاظ") && text.contains("05:01 ص"))
        assertEquals(Notification.CATEGORY_ALARM, notif.category)

        // Worker backup for same dateKey deduplicates safely
        val countBeforeDup = shadowNm.allNotifications.size
        val worker = TestListenableWorkerBuilder<PrayerNotificationWorker>(context)
            .setInputData(
                workDataOf(
                    PrayerNotificationWorker.KEY_DATE_KEY to "2026-11-28",
                    PrayerNotificationWorker.KEY_PRAYER_ID to PrayerType.FAJR.id,
                    PrayerNotificationWorker.KEY_PRAYER_NAME to PrayerType.FAJR.arabicName,
                    PrayerNotificationWorker.KEY_FORMATTED_TIME to "05:01 ص",
                    PrayerNotificationWorker.KEY_CITY_NAME to "القاهرة",
                    PrayerNotificationWorker.KEY_IS_FAJR_WAKEUP to true,
                    PrayerNotificationWorker.KEY_TRIGGER_MILLIS to System.currentTimeMillis(),
                    PrayerNotificationWorker.KEY_IS_TEST to false
                )
            )
            .build()
        val result = worker.doWork()
        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(countBeforeDup, shadowNm.allNotifications.size)

        // Regular pre-Fajr key remains separate and unaffected
        assertFalse(
            PrayerNotificationTracker.wasDeliveredRecently(
                context,
                PrayerNotificationTracker.deliveryKey("2026-11-28", PrayerType.FAJR.id, isPreReminder = true)
            )
        )
    }

    @Test
    fun `settings screen and Fajr alert sheet expose optional 30m pre-Fajr wakeup toggle`() {
        val snapshot = runBlocking { repo.getSnapshot() }
        var settingsToggled: Boolean? = null
        var testTriggered = false
        var sheetToggled: Boolean? = null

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
                    onUpdateFajrWakeupReminderEnabled = { settingsToggled = it },
                    onTestFajrWakeupReminder = { testTriggered = true }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("fajr_wakeup_30_card"))
        composeRule.onNodeWithTag("fajr_wakeup_30_card").assertIsDisplayed()
        composeRule.onNodeWithTag("fajr_wakeup_30_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("test_fajr_wakeup_notif_btn").performScrollTo().performClick()

        assertEquals(true, settingsToggled)
        assertTrue(testTriggered)
    }

    @Test
    fun `prayer alert sheet displays 30m wakeup switch only for Fajr`() {
        composeRule.setContent {
            MiqatTheme {
                PrayerAlertSheet(
                    config = PrayerAlertConfig(PrayerType.FAJR, PrayerAlertMode.FULL_ADHAN, 10),
                    selectedDefaultMuezzinId = "builtin_makkah",
                    downloadedIds = emptySet(),
                    customAudioNames = emptyMap(),
                    fajrWakeupReminderEnabled = false,
                    onToggleFajrWakeupReminder = { /* verified separately */ },
                    onSave = { _, _, _ -> },
                    onDismiss = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sheet_fajr_wakeup_30_switch").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `prayer alert sheet hides Fajr 30m wakeup switch for Dhuhr`() {
        composeRule.setContent {
            MiqatTheme {
                PrayerAlertSheet(
                    config = PrayerAlertConfig(PrayerType.DHUHR, PrayerAlertMode.FULL_ADHAN, 10),
                    selectedDefaultMuezzinId = "builtin_makkah",
                    downloadedIds = emptySet(),
                    customAudioNames = emptyMap(),
                    fajrWakeupReminderEnabled = false,
                    onToggleFajrWakeupReminder = {},
                    onSave = { _, _, _ -> },
                    onDismiss = {}
                )
            }
        }

        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("sheet_fajr_wakeup_30_switch").fetchSemanticsNodes().size)
    }
}
