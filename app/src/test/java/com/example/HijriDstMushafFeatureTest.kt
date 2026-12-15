package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PreferencesRepository
import com.example.data.local.QuranPrefs
import com.example.data.model.ManualPrayerOffsets
import com.example.data.remote.QiraatRepository
import com.example.data.remote.SimpleQuranAssetProvider
import com.example.domain.DstAutoHelper
import com.example.domain.HijriCalendarCatalog
import com.example.ui.components.QuranTextFormatter
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HijriDstMushafFeatureTest {

    @Test
    fun `egypt dst law detects last friday of april through last thursday of october`() {
        // 2026: Last Friday of April is April 24; Last Thursday of October is October 29
        assertFalse(DstAutoHelper.isEgyptDstActive(2026, 1, 15))
        assertFalse(DstAutoHelper.isEgyptDstActive(2026, 4, 23))
        assertTrue(DstAutoHelper.isEgyptDstActive(2026, 4, 24))
        assertTrue(DstAutoHelper.isEgyptDstActive(2026, 7, 10))
        assertTrue(DstAutoHelper.isEgyptDstActive(2026, 10, 29))
        assertFalse(DstAutoHelper.isEgyptDstActive(2026, 10, 30))
        assertFalse(DstAutoHelper.isEgyptDstActive(2026, 12, 1))
    }

    @Test
    fun `resolveDstStatus switches smoothly between automatic summer winter and manual override`() {
        val summerMillis = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo")).apply {
            clear()
            set(2026, Calendar.JULY, 15, 12, 0, 0)
        }.timeInMillis

        val autoSummer = DstAutoHelper.resolveDstStatus(
            timeZoneId = "Africa/Cairo",
            referenceTimeMillis = summerMillis,
            manualOffsets = ManualPrayerOffsets(autoDstEnabled = true)
        )
        assertTrue(autoSummer.autoEnabled)
        assertTrue(autoSummer.isSummerTimeActive)
        assertEquals(3.0, autoSummer.activeUtcOffsetHours, 0.01)
        assertTrue(autoSummer.statusLabelAr.contains("الصيفي"))

        val winterMillis = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo")).apply {
            clear()
            set(2026, Calendar.DECEMBER, 15, 12, 0, 0)
        }.timeInMillis

        val autoWinter = DstAutoHelper.resolveDstStatus(
            timeZoneId = "Africa/Cairo",
            referenceTimeMillis = winterMillis,
            manualOffsets = ManualPrayerOffsets(autoDstEnabled = true)
        )
        assertTrue(autoWinter.autoEnabled)
        assertFalse(autoWinter.isSummerTimeActive)
        assertEquals(2.0, autoWinter.activeUtcOffsetHours, 0.01)
        assertTrue(autoWinter.statusLabelAr.contains("الشتوي"))

        val manualOverride = DstAutoHelper.resolveDstStatus(
            timeZoneId = "Africa/Cairo",
            referenceTimeMillis = winterMillis,
            manualOffsets = ManualPrayerOffsets(autoDstEnabled = false, dstOffsetMinutes = 60)
        )
        assertFalse(manualOverride.autoEnabled)
        assertTrue(manualOverride.isSummerTimeActive)
        assertEquals(3.0, manualOverride.activeUtcOffsetHours, 0.01)
        assertTrue(manualOverride.statusLabelAr.contains("يدوي"))
    }

    @Test
    fun `hijri calendar catalog includes holidays, white days, and chronological upcoming list`() {
        val holidays = HijriCalendarCatalog.upcomingOccasions(
            timeZoneId = "Africa/Cairo",
            holidaysOnly = true
        )
        assertTrue(holidays.isNotEmpty())
        assertTrue(holidays.all { it.occasion.isOfficialHoliday })
        assertTrue(holidays.zipWithNext().all { (a, b) -> a.daysRemaining <= b.daysRemaining })

        val holidayIds = holidays.map { it.occasion.id }.toSet()
        assertTrue(holidayIds.contains("eid_al_fitr"))
        assertTrue(holidayIds.contains("eid_al_adha"))
        assertTrue(holidayIds.contains("hijri_new_year"))
        assertTrue(holidayIds.contains("mawlid"))
        assertTrue(holidayIds.contains("arafah"))

        val ramadanCells = HijriCalendarCatalog.buildHijriMonthCells(
            hYear = 1447,
            hMonth = 9,
            todayYmd = Triple(1447, 9, 1)
        )
        assertTrue(ramadanCells.size in 29..30)
        assertTrue(ramadanCells.first().isToday)
        assertTrue(ramadanCells.first().occasions.any { it.id == "ramadan_start" })
        assertTrue(ramadanCells.filter { it.isWhiteDay }.map { it.hijriDay } == listOf(13, 14, 15))
    }

    @Test
    fun `simple quran asset provider parses all 6236 verses offline for al-mushaf al-muallim`() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val fastClient = OkHttpClient.Builder()
            .connectTimeout(250, TimeUnit.MILLISECONDS)
            .readTimeout(250, TimeUnit.MILLISECONDS)
            .build()
        val simpleProvider = SimpleQuranAssetProvider(context)
        assertTrue(simpleProvider.isBundledTextAvailable())
        assertEquals(6236, simpleProvider.getTotalVersesCount())

        val page1Verses = simpleProvider.getVersesForPage(1)
        assertEquals(7, page1Verses.size)
        assertEquals(1, page1Verses.first().surahNumber)
        assertEquals(7, page1Verses.first().surahVersesCount)
        assertTrue(page1Verses.first().textAr.contains("بِسْمِ"))

        // Verify all 604 Mushaf pages are non-empty offline
        val pageMap = simpleProvider.getPageVerseMap()
        assertEquals(604, pageMap.size)
        assertTrue((1..604).all { !pageMap[it].isNullOrEmpty() })

        // Verify Page 604 ends with Surah An-Nas (114) and Al-Baqara Ayah 1 strips inline Bismillah
        val page604 = simpleProvider.getVersesForPage(604)
        assertTrue(page604.any { it.surahNumber == 114 && it.ayahNumberInSurah == 6 })
        val baqarahVerses = simpleProvider.getVersesForSurah(2)
        assertEquals(286, baqarahVerses.size)
        val (showBis2, clean2) = QuranTextFormatter.stripLeadingBismillah(
            rawText = baqarahVerses.first().textAr,
            surahNumber = 2,
            ayahNumber = 1
        )
        assertTrue(showBis2)
        assertEquals("الم", clean2)

        // Verify QiraatRepository loads Hafs offline for Al-Mushaf Al-Muallim
        val qiraatRepo = QiraatRepository(context, fastClient)
        val fatihaAyahs = qiraatRepo.loadSurahAyahs(1, "hafs")
        assertEquals(7, fatihaAyahs.size)
    }

    @Test
    fun `quran prefs default to black night mode and persist auto scroll speed`() = runBlocking {
        val defaults = QuranPrefs()
        assertTrue(defaults.nightMode)
        assertEquals(2, defaults.mushafAutoScrollSpeed)

        val context: Context = ApplicationProvider.getApplicationContext()
        val repo = PreferencesRepository(context)
        repo.updateQuranPrefs { it.copy(mushafAutoScrollSpeed = 4) }
        val loaded = repo.getSnapshot().quran
        assertEquals(4, loaded.mushafAutoScrollSpeed)

        // Clamping beyond bounds (1..5)
        repo.updateQuranPrefs { it.copy(mushafAutoScrollSpeed = 9) }
        assertEquals(5, repo.getSnapshot().quran.mushafAutoScrollSpeed)
    }

    @Test
    fun `quran text formatter highlights divine tokens, converts digits, and strips bismillah properly`() {
        assertEquals("٤٨", QuranTextFormatter.toArabicIndicDigits(48))
        assertEquals("٧٥", QuranTextFormatter.toArabicIndicDigits(75))

        assertTrue(QuranTextFormatter.isDivineToken("ٱللَّهِ"))
        assertTrue(QuranTextFormatter.isDivineToken("رَبِّكَ"))
        assertTrue(QuranTextFormatter.isDivineToken("وَلِلَّهِ"))
        assertFalse(QuranTextFormatter.isDivineToken("بِسْمِ"))
        assertFalse(QuranTextFormatter.isDivineToken("ٱلْقِيَامَةِ"))

        // Surah 75 (Al-Qiyamah) Ayah 1: inline Bismillah stripped so centered Bismillah displays under banner
        val (showBis75, clean75) = QuranTextFormatter.stripLeadingBismillah(
            rawText = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ لَا أُقْسِمُ بِيَوْمِ ٱلْقِيَامَةِ",
            surahNumber = 75,
            ayahNumber = 1
        )
        assertTrue(showBis75)
        assertEquals("لَا أُقْسِمُ بِيَوْمِ ٱلْقِيَامَةِ", clean75)

        // Surah 1 preserves Ayah 1 as verse 1; Surah 9 has no Bismillah
        val (showBis1, clean1) = QuranTextFormatter.stripLeadingBismillah(
            rawText = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
            surahNumber = 1,
            ayahNumber = 1
        )
        assertFalse(showBis1)
        assertTrue(clean1.contains("بِسْمِ"))

        val (showBis9, _) = QuranTextFormatter.stripLeadingBismillah(
            rawText = "بَرَاءَةٌ مِّنَ ٱللَّهِ",
            surahNumber = 9,
            ayahNumber = 1
        )
        assertFalse(showBis9)
    }
}
