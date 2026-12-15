package com.example.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class AdhkarRepository(
    private val dhikrDao: DhikrDao,
    private val tasbihDao: TasbihDao,
    private val dailyTasbihDao: DailyTasbihDao? = null
) {
    private val tasbihMutex = Mutex()

    fun observeAdhkar(category: DhikrCategory?): Flow<List<DhikrEntity>> {
        return if (category == null) {
            dhikrDao.observeAll()
        } else {
            dhikrDao.observeByCategory(category.id)
        }
    }

    fun observeCategoryCounts(): Flow<Map<String, Int>> {
        return dhikrDao.observeAll().map { items ->
            items.groupingBy { it.categoryId }.eachCount()
        }
    }

    val tasbihStats: Flow<TasbihStatsEntity> = tasbihDao.observeStats().map { it ?: TasbihStatsEntity() }

    fun observeDailyTasbih(dateKey: String): Flow<DailyTasbihLogEntity> {
        val dao = dailyTasbihDao ?: return flowOf(DailyTasbihLogEntity(dateKey = dateKey))
        return dao.observeByDate(dateKey).map { it ?: DailyTasbihLogEntity(dateKey = dateKey) }
    }

    fun observeRecentDailyTasbihLogs(limit: Int = 7): Flow<List<DailyTasbihLogEntity>> {
        val dao = dailyTasbihDao ?: return flowOf(emptyList())
        return dao.observeRecentLogs(limit)
    }

    suspend fun addCustomDhikr(
        category: DhikrCategory,
        arabicText: String,
        virtueOrSource: String,
        targetCount: Int
    ): Long {
        val cleanText = arabicText.trim()
        if (cleanText.isEmpty()) return -1L
        val cleanSource = virtueOrSource.trim().ifEmpty { "ذكر مضاف محلياً" }
        val entity = DhikrEntity(
            categoryId = category.id,
            arabicText = cleanText,
            virtueOrSource = cleanSource,
            targetCount = targetCount.coerceIn(1, 1000),
            currentCount = 0,
            sortOrder = 0,
            isCustom = true
        )
        return dhikrDao.insert(entity)
    }

    suspend fun incrementDhikr(dhikr: DhikrEntity) {
        if (dhikr.currentCount >= dhikr.targetCount) return
        dhikrDao.updateCount(dhikr.id, dhikr.currentCount + 1)
    }

    suspend fun resetCategory(category: DhikrCategory?) {
        if (category == null) {
            dhikrDao.resetAllCounts()
        } else {
            dhikrDao.resetCategory(category.id)
        }
    }

    suspend fun resetAllAdhkarCounts() {
        dhikrDao.resetAllCounts()
    }

    suspend fun deleteCustomDhikr(id: Int) {
        dhikrDao.deleteById(id)
    }

    suspend fun upsertTasbih(stats: TasbihStatsEntity) {
        tasbihMutex.withLock {
            tasbihDao.upsert(stats)
        }
    }

    suspend fun recordTasbihTap(
        dateKey: String,
        autoAdvance: Boolean = true,
        orderedPhrases: List<String> = DEFAULT_TASBIH_PHRASES
    ): Pair<TasbihStatsEntity, DailyTasbihLogEntity?> =
        tasbihMutex.withLock {
            val current = tasbihDao.getStatsOnce() ?: TasbihStatsEntity()
            val target = current.targetCount
            val reachedTarget = target > 0 && current.currentCount + 1 >= target
            val nextCount: Int
            val nextPhrase: String
            if (reachedTarget && autoAdvance) {
                nextCount = 0
                nextPhrase = nextTasbihPhrase(current.activePhrase, orderedPhrases)
            } else if (target > 0 && current.currentCount >= target) {
                nextCount = 1
                nextPhrase = current.activePhrase
            } else {
                nextCount = current.currentCount + 1
                nextPhrase = current.activePhrase
            }

            val updatedStats = current.copy(
                activePhrase = nextPhrase,
                currentCount = nextCount,
                totalLifetimeCount = current.totalLifetimeCount + 1L
            )
            tasbihDao.upsert(updatedStats)

            val updatedDaily = dailyTasbihDao?.let { dao ->
                val existing = dao.getByDate(dateKey)
                val daily = DailyTasbihLogEntity(
                    dateKey = dateKey,
                    totalCount = (existing?.totalCount ?: 0) + 1,
                    lastPhrase = updatedStats.activePhrase,
                    updatedAtMillis = System.currentTimeMillis()
                )
                dao.upsert(daily)
                daily
            }
            updatedStats to updatedDaily
        }

    suspend fun saveDailyTasbihCheckpoint(dateKey: String): DailyTasbihLogEntity =
        tasbihMutex.withLock {
            val current = tasbihDao.getStatsOnce() ?: TasbihStatsEntity()
            val dao = dailyTasbihDao
            val existing = dao?.getByDate(dateKey)
            val savedTotal = maxOf(existing?.totalCount ?: 0, current.currentCount)
            val daily = DailyTasbihLogEntity(
                dateKey = dateKey,
                totalCount = savedTotal,
                lastPhrase = current.activePhrase,
                updatedAtMillis = System.currentTimeMillis()
            )
            dao?.upsert(daily)
            daily
        }

    companion object {
        val DEFAULT_TASBIH_PHRASES = listOf(
            "اللهم صلِّ على سيدنا محمد",
            "سبحان الله",
            "الحمد لله",
            "الله أكبر",
            "لا إله إلا الله",
            "أستغفر الله"
        )

        fun nextTasbihPhrase(
            currentPhrase: String,
            orderedPhrases: List<String> = DEFAULT_TASBIH_PHRASES
        ): String {
            if (orderedPhrases.isEmpty()) return currentPhrase
            val idx = orderedPhrases.indexOfFirst { it == currentPhrase }
            return if (idx < 0) orderedPhrases.first() else orderedPhrases[(idx + 1) % orderedPhrases.size]
        }

        fun dateKeyFor(
            timeZoneId: String = TimeZone.getDefault().id,
            nowMillis: Long = System.currentTimeMillis()
        ): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone(timeZoneId)
            return sdf.format(Date(nowMillis))
        }
    }
}
