package com.example

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.PrayerAlarmScheduler
import com.example.data.local.PreferencesRepository
import com.example.data.model.CalculationMethod
import com.example.data.model.MuezzinCatalog
import com.example.data.model.PrayerAlertMode
import com.example.data.model.PrayerType
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PerPrayerMuezzinTest {

    private lateinit var context: Context
    private lateinit var repo: PreferencesRepository

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        (context.applicationContext as? MiqatApplication)?.startupJob?.join()
        repo = PreferencesRepository(context)
        repo.clearAllPreferences()
    }

    @Test
    fun `catalog provides broad collection of unique muezzin voices`() {
        val voices = MuezzinCatalog.voices
        assertTrue("Expected at least 18 voices", voices.size >= 18)
        assertEquals(voices.size, voices.map { it.id }.toSet().size)

        val customResolved = MuezzinCatalog.findVoiceOrCustom(
            id = "custom_1001",
            customAudioNames = mapOf("custom_1001" to "أذان الفجر المخصص")
        )
        assertEquals("أذان الفجر المخصص", customResolved.nameAr)
        assertEquals("ملف صوتي محلي", customResolved.mosqueAr)
    }

    @Test
    fun `preferences persist independent muezzin and enable toggle per prayer`() = runTest {
        repo.addCustomAudioName("custom_fajr_file", "أذان الفجر المحلي")
        repo.updatePrayerAlert(
            type = PrayerType.FAJR,
            mode = PrayerAlertMode.FULL_ADHAN,
            preReminderMinutes = 10,
            muezzinId = "custom_fajr_file",
            updateMuezzin = true
        )
        repo.updatePrayerMuezzin(PrayerType.MAGHRIB, "builtin_takbir_chime")

        // Disable Asr without affecting Fajr or Maghrib
        repo.updatePrayerAlert(
            type = PrayerType.ASR,
            mode = PrayerAlertMode.OFF,
            preReminderMinutes = 0
        )

        val snapshot = repo.getSnapshot()
        assertEquals("custom_fajr_file", snapshot.effectiveMuezzinId(PrayerType.FAJR))
        assertEquals("builtin_takbir_chime", snapshot.effectiveMuezzinId(PrayerType.MAGHRIB))
        assertEquals(snapshot.selectedMuezzinId, snapshot.effectiveMuezzinId(PrayerType.DHUHR))
        assertNull(snapshot.alertConfigs[PrayerType.DHUHR]?.muezzinId)

        assertEquals(PrayerAlertMode.OFF, snapshot.alertConfigs[PrayerType.ASR]?.mode)
        assertEquals(PrayerAlertMode.FULL_ADHAN, snapshot.alertConfigs[PrayerType.FAJR]?.mode)
        assertEquals(10, snapshot.alertConfigs[PrayerType.FAJR]?.preReminderMinutes)
    }

    @Test
    @Suppress("DEPRECATION")
    fun `alarm scheduler attaches per-prayer muezzin extra to scheduled alarms`() = runTest {
        repo.updateSelectedMuezzin("builtin_hijaz_chime")
        PrayerType.entries.forEach { type ->
            repo.updatePrayerAlert(type, PrayerAlertMode.FULL_ADHAN, 0, "builtin_takbir_chime", updateMuezzin = true)
        }

        val snapshot = repo.getSnapshot()
        PrayerAlarmScheduler.scheduleUpcomingAlarms(context, snapshot, scheduleWorkManager = false)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val scheduled = shadowOf(alarmManager).scheduledAlarms
        assertTrue(scheduled.isNotEmpty())
        val firstIntent: Intent = shadowOf(scheduled.first().operation).savedIntent
        assertEquals(
            "builtin_takbir_chime",
            firstIntent.getStringExtra(PrayerAlarmScheduler.EXTRA_MUEZZIN_ID)
        )
    }

    @Test
    fun `regional calculation method resolves automatically from GPS country and coordinates`() {
        assertEquals(
            CalculationMethod.UMM_AL_QURA,
            CalculationMethod.recommendedForRegion(countryCode = "SA", countryNameAr = "السعودية")
        )
        assertEquals(
            CalculationMethod.EGYPT,
            CalculationMethod.recommendedForRegion(countryCode = "EG", countryNameAr = "مصر")
        )
        assertEquals(
            CalculationMethod.DUBAI,
            CalculationMethod.recommendedForRegion(countryCode = "AE", countryNameAr = "الإمارات")
        )
        assertEquals(
            CalculationMethod.ISNA,
            CalculationMethod.recommendedForRegion(countryCode = "US", countryNameAr = "United States", longitude = -74.0)
        )
        assertEquals(
            CalculationMethod.KARACHI,
            CalculationMethod.recommendedForRegion(countryCode = "PK", countryNameAr = "Pakistan")
        )
        assertEquals(
            CalculationMethod.MWL,
            CalculationMethod.recommendedForRegion(countryCode = "GB", countryNameAr = "United Kingdom", latitude = 51.5, longitude = -0.12)
        )
    }

    @Test
    fun `fresh preferences default to Cairo Egypt Egyptian Survey and uploaded default Adhan voices`() = runTest {
        val snapshot = repo.getSnapshot()

        assertEquals("القاهرة", snapshot.location.nameAr)
        assertEquals("مصر", snapshot.location.countryAr)
        assertEquals("Africa/Cairo", snapshot.location.timeZoneId)
        assertEquals(CalculationMethod.EGYPT, snapshot.calculationMethod)
        assertEquals(MuezzinCatalog.DEFAULT_ADHAN_ID, snapshot.selectedMuezzinId)

        assertEquals(MuezzinCatalog.DEFAULT_FAJR_ADHAN_ID, snapshot.effectiveMuezzinId(PrayerType.FAJR))
        assertEquals(MuezzinCatalog.DEFAULT_ADHAN_ID, snapshot.effectiveMuezzinId(PrayerType.DHUHR))
        assertEquals(MuezzinCatalog.DEFAULT_ADHAN_ID, snapshot.effectiveMuezzinId(PrayerType.ASR))
        assertEquals(MuezzinCatalog.DEFAULT_ADHAN_ID, snapshot.effectiveMuezzinId(PrayerType.MAGHRIB))
        assertEquals(MuezzinCatalog.DEFAULT_ADHAN_ID, snapshot.effectiveMuezzinId(PrayerType.ISHA))

        val fullVoice = MuezzinCatalog.findById(MuezzinCatalog.DEFAULT_ADHAN_ID)
        val fajrVoice = MuezzinCatalog.findById(MuezzinCatalog.DEFAULT_FAJR_ADHAN_ID)
        assertEquals(R.raw.adhan_default_full, fullVoice.builtInRawResId)
        assertEquals(R.raw.adhan_default_fajr, fajrVoice.builtInRawResId)

        val fullBytes = context.resources.openRawResource(R.raw.adhan_default_full).use { it.readBytes().size }
        val fajrBytes = context.resources.openRawResource(R.raw.adhan_default_fajr).use { it.readBytes().size }
        assertTrue("Expected adhan_default_full.mp3 > 100KB, was $fullBytes", fullBytes > 100_000)
        assertTrue("Expected adhan_default_fajr.mp3 > 100KB, was $fajrBytes", fajrBytes > 100_000)
    }

    @Test
    fun `built-in gentle chime is first Takbir only and quick alert chime is Hayya ala al-Falah`() {
        val gentleChime = MuezzinCatalog.findById("builtin_hijaz_chime")
        assertEquals(R.raw.adhan_chime_gentle, gentleChime.builtInRawResId)
        assertTrue(gentleChime.nameAr.contains("التكبيرة الأولى"))
        assertTrue(gentleChime.styleAr.contains("الله أكبر"))

        val quickChime = MuezzinCatalog.findById("builtin_takbir_chime")
        assertEquals(R.raw.adhan_takbir_chime, quickChime.builtInRawResId)
        assertTrue(quickChime.nameAr.contains("حيّ على الفلاح"))
        assertTrue(quickChime.styleAr.contains("حيّ على الفلاح"))

        val gentleBytes = context.resources.openRawResource(R.raw.adhan_chime_gentle).use { it.readBytes().size }
        val quickBytes = context.resources.openRawResource(R.raw.adhan_takbir_chime).use { it.readBytes().size }
        assertTrue("Expected adhan_chime_gentle.mp3 > 100KB, was $gentleBytes", gentleBytes > 100_000)
        assertTrue("Expected adhan_takbir_chime.mp3 > 100KB, was $quickBytes", quickBytes > 100_000)
    }
}
