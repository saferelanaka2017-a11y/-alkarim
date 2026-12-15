package com.example

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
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
import com.example.alarm.PrayerAlarmScheduler
import com.example.alarm.RamadanAlertReceiver
import com.example.data.local.PostAdhanDuaPreset
import com.example.data.local.PreferencesRepository
import com.example.data.local.RamadanAlertsSettings
import com.example.data.model.PrayerType
import com.example.domain.PrayerTimesCalculator
import com.example.service.DhikrVoiceProfile
import com.example.service.DhikrVoiceService
import com.example.service.PostAdhanDuaHelper
import com.example.service.RamadanAlertKind
import com.example.service.RamadanVoiceHelper
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MiqatTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class RamadanAlertsTest {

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
    fun `ramadan detector identifies Ramadan dates accurately and rejects other months`() {
        // 1447 AH Ramadan begins mid-February 2026
        assertTrue(PrayerTimesCalculator.isRamadan(2026, 2, 20))
        assertTrue(PrayerTimesCalculator.isRamadan(2026, 3, 5))

        // Non-Ramadan dates (Sha'ban, Shawwal, Jumada)
        assertFalse(PrayerTimesCalculator.isRamadan(2026, 1, 15))
        assertFalse(PrayerTimesCalculator.isRamadan(2026, 4, 5))
        assertFalse(PrayerTimesCalculator.isRamadan(2026, 11, 23))
    }

    @Test
    fun `preferences repository defaults Ramadan alerts enabled and persists settings`() = runBlocking {
        val initial = repo.getSnapshot().ramadanAlerts
        assertTrue(initial.enabled)
        assertTrue(initial.preSuhoor60MinEnabled)
        assertTrue(initial.preSuhoor30MinEnabled)
        assertTrue(initial.suhoorEnabled)
        assertEquals(60, initial.suhoorMinutesBeforeFajr)
        assertTrue(initial.iftarEnabled)

        repo.updateRamadanAlertsSettings {
            it.copy(
                enabled = true,
                preSuhoor60MinEnabled = false,
                preSuhoor30MinEnabled = false,
                suhoorEnabled = true,
                suhoorMinutesBeforeFajr = 45,
                iftarEnabled = false
            )
        }

        val updated = repo.getSnapshot().ramadanAlerts
        assertTrue(updated.enabled)
        assertFalse(updated.preSuhoor60MinEnabled)
        assertFalse(updated.preSuhoor30MinEnabled)
        assertTrue(updated.suhoorEnabled)
        assertEquals(45, updated.suhoorMinutesBeforeFajr)
        assertFalse(updated.iftarEnabled)

        // Post-Adhan Dua defaults to optional (disabled) and persists enabled state + custom audio
        val initialDua = repo.getSnapshot().postAdhanDua
        assertFalse(initialDua.enabled)
        repo.updatePostAdhanDuaSettings {
            it.copy(enabled = true, customAudioPath = "/tmp/dua.mp3", customAudioName = "دعاء بصوت القارئ")
        }
        val updatedDua = repo.getSnapshot().postAdhanDua
        assertTrue(updatedDua.enabled)
        assertEquals("/tmp/dua.mp3", updatedDua.customAudioPath)
        assertEquals("دعاء بصوت القارئ", updatedDua.customAudioName)
    }

    @Test
    fun `prayer alarm scheduler never schedules Suhoor or Iftar alarms outside Ramadan`() = runBlocking {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = Shadows.shadowOf(alarmManager)

        val nonRamadanMillis = cairoMillis(2026, 11, 23, hour = 0, minute = 10)
        val snapshot = repo.getSnapshot().copy(
            ramadanAlerts = RamadanAlertsSettings(
                enabled = true,
                preSuhoor30MinEnabled = true,
                suhoorEnabled = true,
                suhoorMinutesBeforeFajr = 60,
                iftarEnabled = true
            )
        )

        PrayerAlarmScheduler.scheduleUpcomingAlarms(
            context = context,
            prefs = snapshot,
            scheduleWorkManager = false,
            referenceTimeMillis = nonRamadanMillis
        )

        val ramadanAlarms = shadowAlarm.scheduledAlarms.filter { alarm ->
            val pending = alarm.operation ?: return@filter false
            Shadows.shadowOf(pending).savedIntent?.action == RamadanAlertReceiver.ACTION_RAMADAN_ALERT
        }
        assertTrue("Expected zero Ramadan alarms outside Ramadan", ramadanAlarms.isEmpty())
    }

    @Test
    fun `prayer alarm scheduler schedules 30m pre-Suhoor, Suhoor, and Iftar with exact timing in Ramadan`() = runBlocking {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = Shadows.shadowOf(alarmManager)

        val ramadanMidnightMillis = cairoMillis(2026, 2, 20, hour = 0, minute = 5)
        val snapshot = repo.getSnapshot().copy(
            ramadanAlerts = RamadanAlertsSettings(
                enabled = true,
                preSuhoor60MinEnabled = true,
                preSuhoor30MinEnabled = true,
                suhoorEnabled = true,
                suhoorMinutesBeforeFajr = 60,
                iftarEnabled = true
            )
        )
        val todaySchedule = PrayerTimesCalculator.calculateWithPreferences(
            prefs = snapshot,
            referenceTimeMillis = ramadanMidnightMillis,
            dayOffset = 0
        )
        val fajrMillis = todaySchedule.entries.first { it.type == PrayerType.FAJR }.triggerTimeMillis
        val maghribMillis = todaySchedule.entries.first { it.type == PrayerType.MAGHRIB }.triggerTimeMillis

        PrayerAlarmScheduler.scheduleUpcomingAlarms(
            context = context,
            prefs = snapshot,
            scheduleWorkManager = false,
            referenceTimeMillis = ramadanMidnightMillis
        )

        val ramadanAlarms = shadowAlarm.scheduledAlarms.mapNotNull { alarm ->
            val intent = alarm.operation?.let { Shadows.shadowOf(it).savedIntent } ?: return@mapNotNull null
            if (intent.action != RamadanAlertReceiver.ACTION_RAMADAN_ALERT) return@mapNotNull null
            Triple(
                intent.getStringExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY),
                intent.getStringExtra(PrayerAlarmScheduler.EXTRA_RAMADAN_KIND),
                alarm.triggerAtTime
            )
        }

        val todayPreSuhoor60 = ramadanAlarms.firstOrNull {
            it.first == todaySchedule.dateKey && it.second == RamadanAlertKind.PRE_SUHOOR_60.id
        }
        val todayPreSuhoor30 = ramadanAlarms.firstOrNull {
            it.first == todaySchedule.dateKey && it.second == RamadanAlertKind.PRE_SUHOOR_30.id
        }
        val todaySuhoor = ramadanAlarms.firstOrNull {
            it.first == todaySchedule.dateKey && it.second == RamadanAlertKind.SUHOOR.id
        }
        val todayIftar = ramadanAlarms.firstOrNull {
            it.first == todaySchedule.dateKey && it.second == RamadanAlertKind.IFTAR.id
        }

        assertNotNull(todayPreSuhoor60)
        assertNotNull(todayPreSuhoor30)
        assertNotNull(todaySuhoor)
        assertNotNull(todayIftar)

        assertEquals(fajrMillis - 60 * 60_000L, todaySuhoor!!.third)
        assertEquals(todaySuhoor.third - 60 * 60_000L, todayPreSuhoor60!!.third)
        assertEquals(todaySuhoor.third - 30 * 60_000L, todayPreSuhoor30!!.third)
        assertEquals(maghribMillis, todayIftar!!.third)

        // Disabling clears scheduled Ramadan alarms
        PrayerAlarmScheduler.scheduleUpcomingAlarms(
            context = context,
            prefs = snapshot.copy(ramadanAlerts = snapshot.ramadanAlerts.copy(enabled = false)),
            scheduleWorkManager = false,
            referenceTimeMillis = ramadanMidnightMillis
        )
        val remainingRamadanAlarms = shadowAlarm.scheduledAlarms.filter { alarm ->
            val pending = alarm.operation ?: return@filter false
            Shadows.shadowOf(pending).savedIntent?.action == RamadanAlertReceiver.ACTION_RAMADAN_ALERT
        }
        assertTrue(remainingRamadanAlarms.isEmpty())
    }

    @Test
    fun `ramadan alert receiver skips non-Ramadan trigger and speaks Egyptian voice during Ramadan`() {
        val shadowApp = Shadows.shadowOf(context as MiqatApplication)
        val receiver = RamadanAlertReceiver()

        // Clear any leftover started services
        shadowApp.clearStartedServices()

        // 1. Outside Ramadan -> must NOT launch voice service
        val nonRamadanIntent = Intent(context, RamadanAlertReceiver::class.java).apply {
            action = RamadanAlertReceiver.ACTION_RAMADAN_ALERT
            putExtra(PrayerAlarmScheduler.EXTRA_RAMADAN_KIND, RamadanAlertKind.SUHOOR.id)
            putExtra(PrayerAlarmScheduler.EXTRA_TIME_ZONE_ID, "Africa/Cairo")
            putExtra(RamadanAlertReceiver.EXTRA_REFERENCE_TIME_MILLIS, cairoMillis(2026, 11, 23, 4, 0))
        }
        receiver.onReceive(context, nonRamadanIntent)
        assertNull(shadowApp.nextStartedService)

        // 2. Inside Ramadan for 30-min Pre-Suhoor (uploaded Salawat audio), Suhoor (uploaded Mesaharaty audio), and Iftar
        val preSuhoorFd = context.resources.openRawResourceFd(R.raw.ramadan_pre_suhoor_salawat)
        assertTrue("Expected bundled pre-suhoor audio > 1MB", preSuhoorFd.length > 1_000_000L)
        preSuhoorFd.close()

        val suhoorFd = context.resources.openRawResourceFd(R.raw.ramadan_suhoor_alarm)
        assertTrue("Expected bundled Suhoor alarm audio > 100KB", suhoorFd.length > 100_000L)
        suhoorFd.close()

        val ramadanMillis = cairoMillis(2026, 2, 20, 3, 30)
        for (kind in RamadanAlertKind.entries) {
            shadowApp.clearStartedServices()
            val ramadanIntent = Intent(context, RamadanAlertReceiver::class.java).apply {
                action = RamadanAlertReceiver.ACTION_RAMADAN_ALERT
                putExtra(PrayerAlarmScheduler.EXTRA_RAMADAN_KIND, kind.id)
                putExtra(PrayerAlarmScheduler.EXTRA_TIME_ZONE_ID, "Africa/Cairo")
                putExtra(RamadanAlertReceiver.EXTRA_REFERENCE_TIME_MILLIS, ramadanMillis)
            }
            receiver.onReceive(context, ramadanIntent)

            val started = shadowApp.nextStartedService
            assertNotNull("Expected voice service for $kind during Ramadan", started)
            assertEquals(DhikrVoiceService::class.java.name, started!!.component?.className)
            assertEquals(DhikrVoiceProfile.EGYPTIAN_MALE.id, started.getStringExtra(DhikrVoiceService.EXTRA_VOICE_PROFILE))
            assertEquals(RamadanVoiceHelper.buildEgyptianPhrase(kind), started.getStringExtra(DhikrVoiceService.EXTRA_VOICE_PHRASE))
            when (kind) {
                RamadanAlertKind.PRE_SUHOOR_60 -> {
                    assertEquals(R.raw.ramadan_suhoor_alarm, started.getIntExtra(DhikrVoiceService.EXTRA_RAW_RES_ID, 0))
                    assertEquals(35_000L, started.getLongExtra(DhikrVoiceService.EXTRA_MAX_DURATION_MS, 0L))
                    assertTrue(started.getStringExtra(DhikrVoiceService.EXTRA_NOTIFICATION_TITLE)?.contains("قبل السحور بساعة") == true)
                }
                RamadanAlertKind.PRE_SUHOOR_30 -> {
                    assertEquals(R.raw.ramadan_pre_suhoor_salawat, started.getIntExtra(DhikrVoiceService.EXTRA_RAW_RES_ID, 0))
                    assertEquals(210_000L, started.getLongExtra(DhikrVoiceService.EXTRA_MAX_DURATION_MS, 0L))
                }
                RamadanAlertKind.SUHOOR -> {
                    assertEquals(R.raw.ramadan_suhoor_alarm, started.getIntExtra(DhikrVoiceService.EXTRA_RAW_RES_ID, 0))
                    assertEquals(35_000L, started.getLongExtra(DhikrVoiceService.EXTRA_MAX_DURATION_MS, 0L))
                    assertTrue(started.getStringExtra(DhikrVoiceService.EXTRA_NOTIFICATION_TITLE)?.contains("اصحى يا نايم") == true)
                }
                RamadanAlertKind.IFTAR -> {
                    assertEquals(0, started.getIntExtra(DhikrVoiceService.EXTRA_RAW_RES_ID, 0))
                    assertTrue(started.getStringExtra(DhikrVoiceService.EXTRA_NOTIFICATION_TITLE)?.contains("مصري") == true)
                }
            }
        }

        // 3. Post-Adhan Dua triggers DhikrVoiceService with canonical Dua phrase
        shadowApp.clearStartedServices()
        assertTrue(PostAdhanDuaHelper.triggerPostAdhanDua(context))
        val duaService = shadowApp.nextStartedService
        assertNotNull(duaService)
        assertEquals(PostAdhanDuaHelper.POST_ADHAN_DUA_SPEECH_PHRASE, duaService!!.getStringExtra(DhikrVoiceService.EXTRA_VOICE_PHRASE))
        assertEquals("دعاء ما بعد الأذان", duaService.getStringExtra(DhikrVoiceService.EXTRA_NOTIFICATION_TITLE))
    }

    @Test
    fun `settings screen renders Ramadan alerts card and dispatches toggles and preview`() {
        val snapshot = runBlocking { repo.getSnapshot() }
        var toggledEnabled: Boolean? = null
        var toggledPreSuhoor60: Boolean? = null
        var toggledPreSuhoor: Boolean? = null
        var previewedKind: RamadanAlertKind? = null
        var toggledPostAdhanDua: Boolean? = null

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
                    onUpdateRamadanAlertsEnabled = { toggledEnabled = it },
                    onUpdateRamadanPreSuhoor60Enabled = { toggledPreSuhoor60 = it },
                    onUpdateRamadanPreSuhoorEnabled = { toggledPreSuhoor = it },
                    onPreviewRamadanVoice = { previewedKind = it },
                    onUpdatePostAdhanDuaEnabled = { toggledPostAdhanDua = it }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("ramadan_alerts_card"))
        composeRule.onNodeWithTag("ramadan_alerts_card").assertIsDisplayed()
        composeRule.onNodeWithTag("ramadan_pre_suhoor_60_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("ramadan_pre_suhoor_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("test_ramadan_iftar_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("ramadan_alerts_switch").performScrollTo().performClick()

        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("post_adhan_dua_card"))
        composeRule.onNodeWithTag("post_adhan_dua_switch").performScrollTo().performClick()

        assertEquals(false, toggledPreSuhoor60)
        assertEquals(false, toggledPreSuhoor)
        assertEquals(RamadanAlertKind.IFTAR, previewedKind)
        assertEquals(false, toggledEnabled)
        assertEquals(true, toggledPostAdhanDua)
    }

    @Test
    fun `Shaarawy Post-Adhan Dua triggers DhikrVoiceService with Shaarawy phrase and extended duration`() {
        val shadowApp = Shadows.shadowOf(ApplicationProvider.getApplicationContext<android.app.Application>())
        shadowApp.clearStartedServices()

        assertEquals(PostAdhanDuaPreset.SHAARAWY, runBlocking { repo.getSnapshot().postAdhanDua.preset })
        assertTrue(
            PostAdhanDuaHelper.displayTextFor(PostAdhanDuaPreset.SHAARAWY).contains("أَحْمَدُكَ رَبِّي عَلَى نِعْمَةِ الْإِيمَانِ")
        )

        assertTrue(
            PostAdhanDuaHelper.triggerPostAdhanDua(
                context = context,
                preset = PostAdhanDuaPreset.SHAARAWY
            )
        )
        val started = shadowApp.nextStartedService
        assertNotNull(started)
        assertEquals(
            PostAdhanDuaHelper.SHAARAWY_ADHAN_DUA_SPEECH_PHRASE,
            started!!.getStringExtra(DhikrVoiceService.EXTRA_VOICE_PHRASE)
        )
        assertEquals(
            180_000L,
            started.getLongExtra(DhikrVoiceService.EXTRA_MAX_DURATION_MS, 0L)
        )
        assertEquals(
            "دعاء الشيخ الشعراوي بعد الأذان",
            started.getStringExtra(DhikrVoiceService.EXTRA_NOTIFICATION_TITLE)
        )

        val snapshot = runBlocking { repo.getSnapshot() }
        var selectedPreset: PostAdhanDuaPreset? = null
        var downloadTriggered = false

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
                    onSelectPostAdhanDuaPreset = { selectedPreset = it },
                    onDownloadShaarawyDuaAudio = { downloadTriggered = true }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("post_adhan_dua_card"))
        composeRule.onNodeWithTag("download_shaarawy_dua_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("post_adhan_preset_canonical").performScrollTo().performClick()

        assertTrue(downloadTriggered)
        assertEquals(PostAdhanDuaPreset.CANONICAL, selectedPreset)
    }
}
