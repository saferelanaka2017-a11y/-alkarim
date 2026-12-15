package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DhikrDao {
    @Query("SELECT * FROM adhkar ORDER BY isCustom DESC, sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<DhikrEntity>>

    @Query("SELECT * FROM adhkar WHERE categoryId = :categoryId ORDER BY isCustom DESC, sortOrder ASC, id ASC")
    fun observeByCategory(categoryId: String): Flow<List<DhikrEntity>>

    @Query("SELECT COUNT(*) FROM adhkar")
    suspend fun countAll(): Int

    @Query("SELECT * FROM adhkar")
    suspend fun getAllOnce(): List<DhikrEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DhikrEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DhikrEntity>)

    @Update
    suspend fun updateAll(items: List<DhikrEntity>)

    @Query("UPDATE adhkar SET currentCount = :newCount WHERE id = :id")
    suspend fun updateCount(id: Int, newCount: Int)

    @Query("UPDATE adhkar SET currentCount = 0 WHERE categoryId = :categoryId")
    suspend fun resetCategory(categoryId: String)

    @Query("UPDATE adhkar SET currentCount = 0")
    suspend fun resetAllCounts()

    @Query("DELETE FROM adhkar WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface PrayerLogDao {
    @Query("SELECT * FROM prayer_logs WHERE dateKey = :dateKey")
    fun observeForDate(dateKey: String): Flow<List<PrayerLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: PrayerLogEntity)

    @Query("DELETE FROM prayer_logs")
    suspend fun deleteAll()
}

@Dao
interface MuezzinDao {
    @Query("SELECT * FROM downloaded_muezzins")
    fun observeDownloaded(): Flow<List<DownloadedMuezzinEntity>>

    @Query("SELECT * FROM downloaded_muezzins WHERE muezzinId = :muezzinId LIMIT 1")
    suspend fun getById(muezzinId: String): DownloadedMuezzinEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadedMuezzinEntity)

    @Query("DELETE FROM downloaded_muezzins WHERE muezzinId = :muezzinId")
    suspend fun deleteById(muezzinId: String)

    @Query("DELETE FROM downloaded_muezzins")
    suspend fun deleteAll()
}

@Dao
interface TasbihDao {
    @Query("SELECT * FROM tasbih_stats WHERE id = 1")
    fun observeStats(): Flow<TasbihStatsEntity?>

    @Query("SELECT * FROM tasbih_stats WHERE id = 1 LIMIT 1")
    suspend fun getStatsOnce(): TasbihStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stats: TasbihStatsEntity)

    @Query("DELETE FROM tasbih_stats")
    suspend fun deleteAll()
}

@Dao
interface DailyTasbihDao {
    @Query("SELECT * FROM daily_tasbih_logs WHERE dateKey = :dateKey LIMIT 1")
    fun observeByDate(dateKey: String): Flow<DailyTasbihLogEntity?>

    @Query("SELECT * FROM daily_tasbih_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getByDate(dateKey: String): DailyTasbihLogEntity?

    @Query("SELECT * FROM daily_tasbih_logs ORDER BY dateKey DESC LIMIT :limit")
    fun observeRecentLogs(limit: Int = 7): Flow<List<DailyTasbihLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: DailyTasbihLogEntity)

    @Query("DELETE FROM daily_tasbih_logs")
    suspend fun deleteAll()
}

@Dao
interface QuranDownloadDao {
    @Query("SELECT * FROM quran_downloads")
    fun observeAll(): Flow<List<DownloadedSurahEntity>>

    @Query("SELECT * FROM quran_downloads WHERE reciterId = :reciterId AND surahNumber = :surahNumber LIMIT 1")
    suspend fun getOne(reciterId: String, surahNumber: Int): DownloadedSurahEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadedSurahEntity)

    @Query("DELETE FROM quran_downloads WHERE reciterId = :reciterId AND surahNumber = :surahNumber")
    suspend fun deleteOne(reciterId: String, surahNumber: Int)

    @Query("DELETE FROM quran_downloads WHERE reciterId = :reciterId")
    suspend fun deleteForReciter(reciterId: String)

    @Query("DELETE FROM quran_downloads")
    suspend fun deleteAll()
}
