package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PreferencesRepository
import com.example.data.model.DailyQuizPack
import com.example.data.model.IslamicQuizBank
import com.example.data.remote.DailyIslamicQuizRepository
import com.example.data.remote.DailyWisdomPack
import com.example.data.remote.DailyWisdomRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DailyQuizAndWisdomFeatureTest {

    private val context = ApplicationProvider.getApplicationContext<MiqatApplication>()

    @Test
    fun `daily quiz generates distinct question sets across different calendar days and rounds`() {
        val repo = DailyIslamicQuizRepository(context)
        val dayOne = repo.generateOfflineDailyQuestions(dateKey = "2026-12-12", batchIndex = 0)
        val dayTwo = repo.generateOfflineDailyQuestions(dateKey = "2026-12-13", batchIndex = 0)
        val dayOneRoundTwo = repo.generateOfflineDailyQuestions(dateKey = "2026-12-12", batchIndex = 1)

        assertEquals(DailyIslamicQuizRepository.QUESTIONS_PER_DAILY_PACK, dayOne.size)
        assertEquals(DailyIslamicQuizRepository.QUESTIONS_PER_DAILY_PACK, dayTwo.size)
        assertNotEquals(dayOne.map { it.promptAr }, dayTwo.map { it.promptAr })
        assertNotEquals(dayOne.map { it.promptAr }, dayOneRoundTwo.map { it.promptAr })
        assertTrue(dayOne.all { it.optionsAr.size == 4 && it.correctIndex in 0..3 })
    }

    @Test
    fun `daily quiz parses online AlQuran Nawawi Hijri feeds and roundtrips cache JSON`() {
        val ayahJson = """
            {
              "code": 200,
              "data": {
                "text": "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ",
                "numberInSurah": 255,
                "juz": 3,
                "page": 42,
                "surah": {
                  "number": 2,
                  "name": "سُورَةُ البَقَرَةِ"
                }
              }
            }
        """.trimIndent()
        val ayahQ = DailyIslamicQuizRepository.parseAlQuranAyahQuestion(ayahJson, Random(42L))
        assertNotNull(ayahQ)
        assertTrue(ayahQ!!.isOnlineSynced)
        assertEquals("سورة البقرة", ayahQ.optionsAr[ayahQ.correctIndex])

        val nawawiJson = """
            {
              "hadiths": [
                {
                  "hadithnumber": 1,
                  "text": "عن أمير المؤمنين أبي حفص عمر بن الخطاب رضي الله عنه قال: سمعت رسول الله ﷺ يقول: «إنما الأعمال بالنيات وإنما لكل امرئ ما نوى»."
                },
                {
                  "hadithnumber": 13,
                  "text": "عن أبي حمزة أنس بن مالك رضي الله عنه عن النبي ﷺ قال: «لا يؤمن أحدكم حتى يحب لأخيه ما يحب لنفسه»."
                }
              ]
            }
        """.trimIndent()
        val hadithQuestions = DailyIslamicQuizRepository.parseNawawiHadithQuestions(
            rawJson = nawawiJson,
            seed = 77L,
            maxQuestions = 2
        )
        assertEquals(2, hadithQuestions.size)
        assertTrue(hadithQuestions.all { it.isOnlineSynced && it.optionsAr.size == 4 })

        val hijriJson = """
            {
              "data": {
                "hijri": {
                  "day": "02",
                  "year": "1448",
                  "month": { "number": 7, "ar": "رجب" }
                }
              }
            }
        """.trimIndent()
        assertEquals("02 رجب 1448 هـ", DailyIslamicQuizRepository.parseAlAdhanHijriLabel(hijriJson))
        val hijriQ = DailyIslamicQuizRepository.buildAlAdhanHijriQuestion(hijriJson, "2026-12-12")
        assertNotNull(hijriQ)
        assertEquals("شعبان", hijriQ!!.optionsAr[hijriQ.correctIndex])

        val pack = DailyQuizPack(
            dateKey = "2026-12-12",
            batchIndex = 0,
            syncedFromInternet = true,
            lastSyncMillis = 1796299500000L,
            hijriDateLabelAr = "02 رجب 1448 هـ",
            sourceSummaryAr = "تحديث مباشر",
            questions = listOf(ayahQ) + hadithQuestions + IslamicQuizBank.curatedQuestions.take(5)
        )
        val json = DailyIslamicQuizRepository.cacheToJson(pack)
        val restored = DailyIslamicQuizRepository.jsonToCache(json)
        assertNotNull(restored)
        assertEquals(pack.dateKey, restored!!.dateKey)
        assertTrue(restored.syncedFromInternet)
        assertEquals(pack.questions.size, restored.questions.size)
        assertTrue(restored.questions.first().isOnlineSynced)
    }

    @Test
    fun `daily wisdom rotates by date, parses online sources, and roundtrips cache JSON`() {
        val repo = DailyWisdomRepository(context)
        val w1 = repo.generateOfflineDailyWisdom(dateKey = "2026-12-12", offsetIndex = 0)
        val w2 = repo.generateOfflineDailyWisdom(dateKey = "2026-12-15", offsetIndex = 0)
        val wNext = repo.generateOfflineDailyWisdom(dateKey = "2026-12-12", offsetIndex = 1)

        assertNotEquals(w1.item.id, w2.item.id)
        assertNotEquals(w1.item.id, wNext.item.id)

        val quranRaw = """
            {
              "code": 200,
              "data": {
                "text": "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
                "numberInSurah": 28,
                "juz": 13,
                "surah": { "number": 13, "name": "سُورَةُ الرَّعْدِ" }
              }
            }
        """.trimIndent()
        val parsedQuran = DailyWisdomRepository.parseAlQuranWisdom(quranRaw, "2026-12-12", 0)
        assertNotNull(parsedQuran)
        assertTrue(parsedQuran!!.isOnlineSynced)
        assertTrue(parsedQuran.sourceAr.contains("الرعد"))

        val wisdomPack = DailyWisdomPack(
            dateKey = "2026-12-12",
            offsetIndex = 0,
            syncedFromInternet = true,
            lastSyncMillis = 1796299500000L,
            hijriDateLabelAr = "02 رجب 1448 هـ",
            item = parsedQuran
        )
        val json = DailyWisdomRepository.cacheToJson(wisdomPack)
        val restored = DailyWisdomRepository.jsonToCache(json)
        assertNotNull(restored)
        assertTrue(restored!!.syncedFromInternet)
        assertEquals(parsedQuran.wisdomTextAr, restored.item.wisdomTextAr)
    }

    @Test
    fun `preferences repository enables daily quiz and daily wisdom by default and persists updates`() = runBlocking {
        val prefs = PreferencesRepository(context)
        prefs.clearAllPreferences()

        val initial = prefs.getSnapshot()
        assertTrue(initial.dailyQuizAutoRenewEnabled)
        assertTrue(initial.dailyWisdomEnabled)
        assertTrue(initial.dailyWisdomAutoRenewEnabled)

        prefs.updateDailyQuizAutoRenew(false)
        prefs.updateDailyWisdomEnabled(false)
        prefs.updateDailyWisdomAutoRenew(false)
        prefs.recordDailyQuizScore("2026-12-12", 7)

        val updated = prefs.getSnapshot()
        assertFalse(updated.dailyQuizAutoRenewEnabled)
        assertFalse(updated.dailyWisdomEnabled)
        assertFalse(updated.dailyWisdomAutoRenewEnabled)
        assertEquals("2026-12-12", updated.dailyQuizLastDate)
        assertEquals(7, updated.dailyQuizBestScore)
    }
}
