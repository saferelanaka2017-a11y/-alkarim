package com.example

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.speech.tts.Voice
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.DhikrReminderReceiver
import com.example.alarm.DhikrReminderScheduler
import com.example.data.local.DhikrTimerSettings
import com.example.data.local.PreferencesRepository
import com.example.service.ArabicTtsVoiceSelector
import com.example.service.DhikrVoiceManager
import com.example.service.DhikrVoiceProfile
import com.example.service.DhikrVoiceService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DhikrVoiceFeatureTest {

    private lateinit var context: Context
    private lateinit var repo: PreferencesRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        runBlocking {
            (context.applicationContext as? MiqatApplication)?.startupJob?.join()
        }
        context.getSharedPreferences("alkarim_dhikr_delivery_tracker", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        repo = PreferencesRepository(context)
        runBlocking {
            repo.clearAllPreferences()
        }
    }

    @Test
    fun `default voice audio raw resource exists and defaults to BUILTIN_SALAWAT`() = runBlocking {
        val rawFd = context.resources.openRawResourceFd(R.raw.salawat_default_voice)
        assertTrue(rawFd.length > 50_000L)
        rawFd.close()

        val initial = repo.getSnapshot().dhikrTimer
        assertEquals("اللهم صلِّ على سيدنا محمد", initial.phrase)
        assertTrue(initial.voiceAnnouncementEnabled)
        assertEquals(DhikrVoiceProfile.BUILTIN_SALAWAT, initial.voiceProfile)
        assertEquals("", initial.customVoiceFilePath)

        repo.updateDhikrTimerSettings {
            it.copy(
                periodicEnabled = true,
                voiceAnnouncementEnabled = false,
                voiceProfile = DhikrVoiceProfile.EGYPTIAN_MALE,
                customVoiceFilePath = "/tmp/salawat_custom.mp3",
                customVoiceName = "صلاة على النبي بصوت مصري"
            )
        }

        val updated = repo.getSnapshot().dhikrTimer
        assertTrue(updated.periodicEnabled)
        assertFalse(updated.voiceAnnouncementEnabled)
        assertEquals(DhikrVoiceProfile.EGYPTIAN_MALE, updated.voiceProfile)
        assertEquals("/tmp/salawat_custom.mp3", updated.customVoiceFilePath)
        assertEquals("صلاة على النبي بصوت مصري", updated.customVoiceName)
    }

    @Test
    fun `arabic tts voice selector prioritizes Egyptian male voice over Saudi and female voices`() {
        val saFemale = Voice(
            "ar-xa-x-arz-local",
            Locale.forLanguageTag("ar-SA"),
            Voice.QUALITY_HIGH,
            Voice.LATENCY_NORMAL,
            false,
            emptySet()
        )
        val egFemale = Voice(
            "ar-eg-x-female-hoda-local",
            Locale.forLanguageTag("ar-EG"),
            Voice.QUALITY_HIGH,
            Voice.LATENCY_NORMAL,
            false,
            setOf("female")
        )
        val egMale = Voice(
            "ar-eg-x-ard-local",
            Locale.forLanguageTag("ar-EG"),
            Voice.QUALITY_HIGH,
            Voice.LATENCY_NORMAL,
            false,
            setOf("male")
        )

        val picked = ArabicTtsVoiceSelector.selectBestVoice(
            voices = listOf(saFemale, egFemale, egMale),
            profile = DhikrVoiceProfile.EGYPTIAN_MALE
        )
        assertNotNull(picked)
        assertEquals("ar-eg-x-ard-local", picked?.name)
    }

    @Test
    fun `dhikr reminder scheduler schedules periodic Salawat alarm with BUILTIN_SALAWAT profile extra`() {
        val settings = DhikrTimerSettings(
            periodicEnabled = true,
            phrase = "اللهم صلِّ على سيدنا محمد",
            intervalMinutes = 30,
            soundEnabled = true,
            voiceAnnouncementEnabled = true,
            voiceProfile = DhikrVoiceProfile.BUILTIN_SALAWAT,
            quietNightEnabled = false
        )

        val nextMillis = DhikrReminderScheduler.scheduleAll(context, settings)
        assertTrue(nextMillis > System.currentTimeMillis())

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = Shadows.shadowOf(alarmManager)
        val scheduled = shadowAlarmManager.scheduledAlarms
        assertTrue(scheduled.isNotEmpty())

        val dhikrIntent = scheduled
            .mapNotNull { it.operation }
            .map { Shadows.shadowOf(it).savedIntent }
            .firstOrNull { it.component?.className == DhikrReminderReceiver::class.java.name }
        assertNotNull(dhikrIntent)
        assertEquals("اللهم صلِّ على سيدنا محمد", dhikrIntent!!.getStringExtra(DhikrReminderScheduler.EXTRA_DHIKR_PHRASE))
        assertTrue(dhikrIntent.getBooleanExtra(DhikrReminderScheduler.EXTRA_VOICE_ENABLED, false))
        assertEquals(
            DhikrVoiceProfile.BUILTIN_SALAWAT.id,
            dhikrIntent.getStringExtra(DhikrReminderScheduler.EXTRA_VOICE_PROFILE)
        )
    }

    @Test
    fun `dhikr reminder receiver launches DhikrVoiceService with BUILTIN_SALAWAT profile`() {
        val receiver = DhikrReminderReceiver()
        val intent = Intent(context, DhikrReminderReceiver::class.java).apply {
            putExtra(DhikrReminderScheduler.EXTRA_REMINDER_KIND, DhikrReminderScheduler.KIND_PERIODIC)
            putExtra(DhikrReminderScheduler.EXTRA_DHIKR_PHRASE, "اللهم صلِّ على سيدنا محمد")
            putExtra(DhikrReminderScheduler.EXTRA_SOUND_ENABLED, true)
            putExtra(DhikrReminderScheduler.EXTRA_VOICE_ENABLED, true)
            putExtra(DhikrReminderScheduler.EXTRA_VOICE_PROFILE, DhikrVoiceProfile.BUILTIN_SALAWAT.id)
            putExtra(DhikrReminderScheduler.EXTRA_CUSTOM_VOICE_PATH, "")
        }

        receiver.onReceive(context, intent)

        val shadowApp = Shadows.shadowOf(context as android.app.Application)
        val startedService = shadowApp.nextStartedService
        assertNotNull(startedService)
        assertEquals(DhikrVoiceService::class.java.name, startedService.component?.className)
        assertEquals(
            "اللهم صلِّ على سيدنا محمد",
            startedService.getStringExtra(DhikrVoiceService.EXTRA_VOICE_PHRASE)
        )
        assertEquals(
            DhikrVoiceProfile.BUILTIN_SALAWAT.id,
            startedService.getStringExtra(DhikrVoiceService.EXTRA_VOICE_PROFILE)
        )
    }

    @Test
    fun `dhikr voice manager plays default Salawat voice safely`() {
        val manager = DhikrVoiceManager(context)
        manager.speak(
            phrase = "اللهم صلِّ على سيدنا محمد",
            tag = "salawat_hero",
            profile = DhikrVoiceProfile.BUILTIN_SALAWAT
        )
        manager.stop()
        assertFalse(manager.voiceState.value.isSpeaking)
        manager.release()
    }

    @Test
    fun `dhikr notification channels configure Salawat default audio resource and high importance`() {
        com.example.alarm.NotificationChannels.createAll(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val salawatChannel = nm.getNotificationChannel(com.example.alarm.NotificationChannels.DHIKR_SALAWAT_CHANNEL_ID)
        assertNotNull(salawatChannel)
        assertEquals(android.app.NotificationManager.IMPORTANCE_HIGH, salawatChannel.importance)
        assertTrue(salawatChannel.sound.toString().contains(R.raw.salawat_default_voice.toString()))
    }

    @Test
    fun `arabic tts selector accepts Egyptian voices only and rejects non-Egyptian Arabic voices`() {
        val saMale = Voice(
            "ar-sa-x-male-local",
            Locale.forLanguageTag("ar-SA"),
            Voice.QUALITY_HIGH,
            Voice.LATENCY_NORMAL,
            false,
            setOf("male")
        )
        val uaeVoice = Voice(
            "ar-ae-x-local",
            Locale.forLanguageTag("ar-AE"),
            Voice.QUALITY_HIGH,
            Voice.LATENCY_NORMAL,
            false,
            emptySet()
        )
        val egVoice = Voice(
            "ar-eg-x-ard-local",
            Locale.forLanguageTag("ar-EG"),
            Voice.QUALITY_HIGH,
            Voice.LATENCY_NORMAL,
            false,
            setOf("male")
        )

        // When only Saudi / Emirati Arabic voices exist, Egyptian-only selector returns null
        assertEquals(
            null,
            ArabicTtsVoiceSelector.selectBestVoice(listOf(saMale, uaeVoice), DhikrVoiceProfile.CLASSIC_CALM)
        )
        assertEquals(
            null,
            ArabicTtsVoiceSelector.selectBestVoice(listOf(saMale, uaeVoice), DhikrVoiceProfile.DEEP_KHASHIE)
        )
        // When an Egyptian voice exists, it is selected for every Arabic TTS profile
        assertEquals(
            "ar-eg-x-ard-local",
            ArabicTtsVoiceSelector.selectBestVoice(listOf(saMale, egVoice), DhikrVoiceProfile.CLASSIC_CALM)?.name
        )
        assertTrue(DhikrVoiceProfile.CLASSIC_CALM.arabicTitle.contains("مصر"))
        assertTrue(DhikrVoiceProfile.DEEP_KHASHIE.arabicTitle.contains("مصر"))
        assertTrue(DhikrVoiceProfile.EGYPTIAN_MALE.arabicTitle.contains("مصر"))
    }

    @Test
    fun `pre-prayer Egyptian voice phrase, named raw audio mapping, repository defaults, and alarm receiver voice trigger work together`() = runBlocking {
        val phrase10 = com.example.service.PrePrayerVoiceHelper.buildEgyptianReminderPhrase("العصر", 10)
        assertTrue(phrase10.contains("اقتربت صلاة العصر"))
        assertTrue(phrase10.contains("فاضل عشر دقايق"))
        assertTrue(phrase10.contains("العصر"))

        // Verify all 6 bundled raw resources exist and map cleanly by prayer name/ID
        listOf(
            R.raw.pre_prayer_fajr,
            R.raw.pre_prayer_dhuhr,
            R.raw.pre_prayer_asr,
            R.raw.pre_prayer_maghrib,
            R.raw.pre_prayer_isha,
            R.raw.pre_prayer_jumuah
        ).forEach { resId ->
            val fd = context.resources.openRawResourceFd(resId)
            assertTrue("Expected bundled pre-prayer clip > 50KB", fd.length > 50_000L)
            fd.close()
        }

        val thursdayDhuhr = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Cairo")).apply {
            set(2026, java.util.Calendar.NOVEMBER, 26, 12, 0, 0) // Thursday
        }.timeInMillis
        val fridayDhuhr = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Cairo")).apply {
            set(2026, java.util.Calendar.NOVEMBER, 27, 12, 0, 0) // Friday
        }.timeInMillis

        assertEquals(
            R.raw.pre_prayer_fajr,
            com.example.service.PrePrayerVoiceHelper.rawResForPrayer("fajr", "الفجر", thursdayDhuhr, "Africa/Cairo")
        )
        assertEquals(
            R.raw.pre_prayer_dhuhr,
            com.example.service.PrePrayerVoiceHelper.rawResForPrayer("dhuhr", "الظهر", thursdayDhuhr, "Africa/Cairo")
        )
        assertEquals(
            R.raw.pre_prayer_jumuah,
            com.example.service.PrePrayerVoiceHelper.rawResForPrayer("dhuhr", "الظهر", fridayDhuhr, "Africa/Cairo")
        )
        assertEquals(
            "الجمعة",
            com.example.service.PrePrayerVoiceHelper.effectivePrayerDisplayName("dhuhr", "الظهر", fridayDhuhr, "Africa/Cairo")
        )
        assertEquals(
            R.raw.pre_prayer_asr,
            com.example.service.PrePrayerVoiceHelper.rawResForPrayer("asr", "العصر", thursdayDhuhr, "Africa/Cairo")
        )
        assertEquals(
            R.raw.pre_prayer_maghrib,
            com.example.service.PrePrayerVoiceHelper.rawResForPrayer("maghrib", "المغرب", thursdayDhuhr, "Africa/Cairo")
        )
        assertEquals(
            R.raw.pre_prayer_isha,
            com.example.service.PrePrayerVoiceHelper.rawResForPrayer("isha", "العشاء", thursdayDhuhr, "Africa/Cairo")
        )

        val initial = repo.getSnapshot()
        assertTrue(initial.preReminderVoiceEnabled)
        com.example.data.model.PrayerType.entries.filter { it.isObligatory }.forEach { type ->
            assertEquals(10, initial.alertConfigs[type]?.preReminderMinutes)
        }

        repo.applyGlobalPreReminderMinutes(15)
        repo.updatePrayerPreReminderMinutes(com.example.data.model.PrayerType.FAJR, 25)
        repo.updatePreReminderVoiceEnabled(false)
        val updated = repo.getSnapshot()
        assertFalse(updated.preReminderVoiceEnabled)
        assertEquals(25, updated.alertConfigs[com.example.data.model.PrayerType.FAJR]?.preReminderMinutes)
        assertEquals(15, updated.alertConfigs[com.example.data.model.PrayerType.ASR]?.preReminderMinutes)

        // AdhanAlarmReceiver triggers DhikrVoiceService with bundled prayer-specific MP3 extra
        val shadowApp = Shadows.shadowOf(context as android.app.Application)
        shadowApp.clearStartedServices()

        val receiver = com.example.alarm.AdhanAlarmReceiver()
        receiver.onReceive(
            context,
            Intent(context, com.example.alarm.AdhanAlarmReceiver::class.java).apply {
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_DATE_KEY, "2026-11-23")
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_PRAYER_ID, "asr")
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_PRAYER_NAME, "العصر")
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_ALERT_MODE, com.example.data.model.PrayerAlertMode.FULL_ADHAN.id)
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_IS_PRE_REMINDER, true)
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_PRE_MINUTES, 10)
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_PRE_VOICE_ENABLED, true)
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_PRAYER_TRIGGER_MILLIS, thursdayDhuhr)
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_TIME_ZONE_ID, "Africa/Cairo")
            }
        )

        val preService = shadowApp.nextStartedService
        assertNotNull(preService)
        assertEquals(DhikrVoiceService::class.java.name, preService.component?.className)
        assertEquals(
            DhikrVoiceProfile.EGYPTIAN_MALE.id,
            preService.getStringExtra(DhikrVoiceService.EXTRA_VOICE_PROFILE)
        )
        assertEquals(
            phrase10,
            preService.getStringExtra(DhikrVoiceService.EXTRA_VOICE_PHRASE)
        )
        assertEquals(
            R.raw.pre_prayer_asr,
            preService.getIntExtra(DhikrVoiceService.EXTRA_RAW_RES_ID, 0)
        )
        assertEquals(
            com.example.service.PrePrayerVoiceHelper.PRE_PRAYER_MAX_DURATION_MS,
            preService.getLongExtra(DhikrVoiceService.EXTRA_MAX_DURATION_MS, 0L)
        )
    }

    @Test
    fun `new optional pre-prayer sound pack v2 maps all 6 prayers, persists selection, and plays via alarm receiver`() = runBlocking {
        listOf(
            R.raw.pre_prayer_v2_fajr,
            R.raw.pre_prayer_v2_dhuhr,
            R.raw.pre_prayer_v2_asr,
            R.raw.pre_prayer_v2_maghrib,
            R.raw.pre_prayer_v2_isha,
            R.raw.pre_prayer_v2_jumuah
        ).forEach { resId ->
            val fd = context.resources.openRawResourceFd(resId)
            assertTrue("Expected bundled pre_prayer_v2 clip > 35KB", fd.length > 35_000L)
            fd.close()
        }

        val thursdayDhuhr = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Cairo")).apply {
            set(2026, java.util.Calendar.NOVEMBER, 26, 12, 0, 0)
        }.timeInMillis
        val fridayDhuhr = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Cairo")).apply {
            set(2026, java.util.Calendar.NOVEMBER, 27, 12, 0, 0)
        }.timeInMillis

        val v2 = com.example.service.PrePrayerSoundPack.CLEAR_VOICE_V2
        assertEquals(R.raw.pre_prayer_v2_fajr, com.example.service.PrePrayerVoiceHelper.rawResForPrayer("fajr", "الفجر", thursdayDhuhr, "Africa/Cairo", v2))
        assertEquals(R.raw.pre_prayer_v2_dhuhr, com.example.service.PrePrayerVoiceHelper.rawResForPrayer("dhuhr", "الظهر", thursdayDhuhr, "Africa/Cairo", v2))
        assertEquals(R.raw.pre_prayer_v2_jumuah, com.example.service.PrePrayerVoiceHelper.rawResForPrayer("dhuhr", "الظهر", fridayDhuhr, "Africa/Cairo", v2))
        assertEquals(R.raw.pre_prayer_v2_asr, com.example.service.PrePrayerVoiceHelper.rawResForPrayer("asr", "العصر", thursdayDhuhr, "Africa/Cairo", v2))
        assertEquals(R.raw.pre_prayer_v2_maghrib, com.example.service.PrePrayerVoiceHelper.rawResForPrayer("maghrib", "المغرب", thursdayDhuhr, "Africa/Cairo", v2))
        assertEquals(R.raw.pre_prayer_v2_isha, com.example.service.PrePrayerVoiceHelper.rawResForPrayer("isha", "العشاء", thursdayDhuhr, "Africa/Cairo", v2))
        assertEquals(0, com.example.service.PrePrayerVoiceHelper.rawResForPrayer("fajr", "الفجر", thursdayDhuhr, "Africa/Cairo", com.example.service.PrePrayerSoundPack.TTS_ONLY))

        assertEquals(com.example.service.PrePrayerSoundPack.CLEAR_VOICE_V2, repo.getSnapshot().preReminderSoundPack)
        repo.updatePreReminderSoundPack(com.example.service.PrePrayerSoundPack.CLASSIC_VOICE)
        assertEquals(com.example.service.PrePrayerSoundPack.CLASSIC_VOICE, repo.getSnapshot().preReminderSoundPack)
        repo.updatePreReminderSoundPack(com.example.service.PrePrayerSoundPack.CLEAR_VOICE_V2)
        assertEquals(com.example.service.PrePrayerSoundPack.CLEAR_VOICE_V2, repo.getSnapshot().preReminderSoundPack)

        val shadowApp = Shadows.shadowOf(context as android.app.Application)
        shadowApp.clearStartedServices()
        com.example.alarm.AdhanAlarmReceiver().onReceive(
            context,
            Intent(context, com.example.alarm.AdhanAlarmReceiver::class.java).apply {
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_DATE_KEY, "2026-11-27")
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_PRAYER_ID, "dhuhr")
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_PRAYER_NAME, "الظهر")
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_ALERT_MODE, com.example.data.model.PrayerAlertMode.FULL_ADHAN.id)
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_IS_PRE_REMINDER, true)
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_PRE_MINUTES, 10)
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_PRE_VOICE_ENABLED, true)
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_PRE_SOUND_PACK, v2.id)
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_PRAYER_TRIGGER_MILLIS, fridayDhuhr)
                putExtra(com.example.alarm.PrayerAlarmScheduler.EXTRA_TIME_ZONE_ID, "Africa/Cairo")
            }
        )
        val started = shadowApp.nextStartedService
        assertNotNull(started)
        assertEquals(R.raw.pre_prayer_v2_jumuah, started.getIntExtra(DhikrVoiceService.EXTRA_RAW_RES_ID, 0))
    }
}


