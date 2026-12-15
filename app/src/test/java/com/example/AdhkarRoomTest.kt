package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AdhkarRepository
import com.example.data.local.DefaultAdhkarSeed
import com.example.data.local.DhikrCategory
import com.example.data.local.DhikrEntity
import com.example.data.local.MiqatDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdhkarRoomTest {

    private lateinit var database: MiqatDatabase
    private lateinit var repository: AdhkarRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, MiqatDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AdhkarRepository(
            database.dhikrDao(),
            database.tasbihDao(),
            database.dailyTasbihDao()
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `seed adhkar and perform full custom dhikr CRUD in local Room database`() = runBlocking {
        database.ensureSeeded()

        val allInitial = repository.observeAdhkar(null).first()
        assertEquals(DefaultAdhkarSeed.items.size, allInitial.size)
        assertTrue(allInitial.all { !it.isCustom })
        assertTrue(allInitial.none { it.arabicText.contains("...") })

        val expectedMorningCount = DefaultAdhkarSeed.items.count { it.categoryId == DhikrCategory.MORNING.id }
        val expectedEveningCount = DefaultAdhkarSeed.items.count { it.categoryId == DhikrCategory.EVENING.id }
        assertTrue(expectedMorningCount >= 20)
        assertTrue(expectedEveningCount >= 20)
        assertTrue(DefaultAdhkarSeed.items.count { it.categoryId == DhikrCategory.POST_PRAYER.id } >= 12)
        assertTrue(DefaultAdhkarSeed.items.count { it.categoryId == DhikrCategory.SLEEP.id } >= 12)
        assertTrue(DefaultAdhkarSeed.items.count { it.categoryId == DhikrCategory.WAKEUP.id } >= 5)
        assertTrue(DefaultAdhkarSeed.items.count { it.categoryId == DhikrCategory.MOSQUE_HOME.id } >= 7)
        assertTrue(DefaultAdhkarSeed.items.count { it.categoryId == DhikrCategory.DUAS.id } >= 10)

        val customText = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ"
        val insertedId = repository.addCustomDhikr(
            category = DhikrCategory.MORNING,
            arabicText = customText,
            virtueOrSource = "كلمتان خفيفتان على اللسان",
            targetCount = 3
        )
        assertTrue(insertedId > 0L)

        val morningItems = repository.observeAdhkar(DhikrCategory.MORNING).first()
        val addedItem = morningItems.firstOrNull { it.arabicText == customText }
        assertTrue(addedItem != null)
        assertTrue(addedItem!!.isCustom)
        assertEquals(0, addedItem.currentCount)
        assertEquals(3, addedItem.targetCount)

        repository.incrementDhikr(addedItem)
        val afterIncrement = repository.observeAdhkar(DhikrCategory.MORNING).first()
            .first { it.id == addedItem.id }
        assertEquals(1, afterIncrement.currentCount)

        repository.resetCategory(DhikrCategory.MORNING)
        val afterReset = repository.observeAdhkar(DhikrCategory.MORNING).first()
            .first { it.id == addedItem.id }
        assertEquals(0, afterReset.currentCount)

        val initialCounts = repository.observeCategoryCounts().first()
        assertEquals(expectedMorningCount + 1, initialCounts[DhikrCategory.MORNING.id])
        assertEquals(expectedEveningCount, initialCounts[DhikrCategory.EVENING.id])

        repository.deleteCustomDhikr(addedItem.id)
        val afterDelete = repository.observeAdhkar(DhikrCategory.MORNING).first()
        assertFalse(afterDelete.any { it.id == addedItem.id })
        val countsAfterDelete = repository.observeCategoryCounts().first()
        assertEquals(expectedMorningCount, countsAfterDelete[DhikrCategory.MORNING.id])
    }

    @Test
    fun `ensureSeeded upgrades legacy partial Adhkar database without losing user counts or custom entries and stays idempotent`() = runBlocking {
        // Simulate an older app installation with legacy shortened built-in rows + user progress + custom dhikr
        database.dhikrDao().insertAll(
            listOf(
                DhikrEntity(
                    categoryId = DhikrCategory.MORNING.id,
                    arabicText = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ.",
                    virtueOrSource = "رواه مسلم",
                    targetCount = 1,
                    currentCount = 1,
                    sortOrder = 1,
                    isCustom = false
                ),
                DhikrEntity(
                    categoryId = DhikrCategory.POST_PRAYER.id,
                    arabicText = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ...",
                    virtueOrSource = "آية الكرسي",
                    targetCount = 1,
                    currentCount = 1,
                    sortOrder = 2,
                    isCustom = false
                ),
                DhikrEntity(
                    categoryId = DhikrCategory.DUAS.id,
                    arabicText = "اللهم اغفر لي ولوالدي",
                    virtueOrSource = "دعاء مخصص",
                    targetCount = 3,
                    currentCount = 2,
                    sortOrder = 0,
                    isCustom = true
                )
            )
        )

        // Running ensureSeeded twice must backfill missing built-ins, upgrade legacy truncated texts, keep user counts, and avoid duplicates
        database.ensureSeeded()
        database.ensureSeeded()

        val allAfterUpgrade = repository.observeAdhkar(null).first()
        assertEquals(DefaultAdhkarSeed.items.size + 1, allAfterUpgrade.size)

        val morningOpener = allAfterUpgrade.first {
            !it.isCustom &&
                it.categoryId == DhikrCategory.MORNING.id &&
                it.arabicText.contains("أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ")
        }
        assertEquals(1, morningOpener.currentCount)
        assertTrue(morningOpener.arabicText.contains("عَذَابٍ فِي النَّارِ"))

        val postPrayerKursi = allAfterUpgrade.first {
            !it.isCustom &&
                it.categoryId == DhikrCategory.POST_PRAYER.id &&
                it.arabicText.contains("الْحَيُّ الْقَيُّومُ")
        }
        assertEquals(1, postPrayerKursi.currentCount)
        assertFalse(postPrayerKursi.arabicText.contains("..."))
        assertTrue(postPrayerKursi.arabicText.contains("وَهُوَ الْعَلِيُّ الْعَظِيمُ"))

        val customRow = allAfterUpgrade.single { it.isCustom }
        assertEquals("اللهم اغفر لي ولوالدي", customRow.arabicText)
        assertEquals(2, customRow.currentCount)
    }

    @Test
    fun `daily tasbih counter saves counts per day without losing daily total on session reset`() = runBlocking {
        val todayKey = "2026-11-28"
        val yesterdayKey = "2026-11-27"

        // Yesterday had saved counts
        repeat(2) { repository.recordTasbihTap(yesterdayKey) }
        assertEquals(2, repository.observeDailyTasbih(yesterdayKey).first().totalCount)

        // New day starts a fresh session counter while keeping lifetime total
        repository.upsertTasbih(repository.tasbihStats.first().copy(currentCount = 0))

        // Today taps increment both session and today's saved daily count
        repeat(3) { repository.recordTasbihTap(todayKey) }
        val statsAfterThree = repository.tasbihStats.first()
        assertEquals(3, statsAfterThree.currentCount)
        assertEquals(5L, statsAfterThree.totalLifetimeCount)
        assertEquals(3, repository.observeDailyTasbih(todayKey).first().totalCount)

        // Resetting session count preserves today's saved daily total, then subsequent taps add cleanly
        repository.upsertTasbih(statsAfterThree.copy(currentCount = 0))
        repository.recordTasbihTap(todayKey)
        assertEquals(1, repository.tasbihStats.first().currentCount)
        assertEquals(4, repository.observeDailyTasbih(todayKey).first().totalCount)

        // Explicit save checkpoint persists without double-counting
        val savedToday = repository.saveDailyTasbihCheckpoint(todayKey)
        assertEquals(4, savedToday.totalCount)
        assertEquals(4, repository.observeDailyTasbih(todayKey).first().totalCount)

        val recentLogs = repository.observeRecentDailyTasbihLogs(limit = 7).first()
        assertEquals(listOf(todayKey, yesterdayKey), recentLogs.map { it.dateKey })
    }
}
