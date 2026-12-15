package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class DhikrCategory(val id: String, val arabicTitle: String) {
    MORNING("morning", "أذكار الصباح"),
    EVENING("evening", "أذكار المساء"),
    POST_PRAYER("post_prayer", "أذكار بعد الصلاة"),
    SLEEP("sleep", "أذكار النوم"),
    WAKEUP("wakeup", "أذكار الاستيقاظ"),
    MOSQUE_HOME("mosque_home", "أذكار المنزل والمسجد"),
    DUAS("duas", "أدعية مختارة")
}

@Entity(tableName = "adhkar")
data class DhikrEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val categoryId: String,
    val arabicText: String,
    val virtueOrSource: String,
    val targetCount: Int,
    val currentCount: Int = 0,
    val sortOrder: Int = 0,
    val isCustom: Boolean = false
)

@Entity(tableName = "prayer_logs", primaryKeys = ["dateKey", "prayerId"])
data class PrayerLogEntity(
    val dateKey: String,
    val prayerId: String,
    val completed: Boolean,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloaded_muezzins")
data class DownloadedMuezzinEntity(
    @PrimaryKey val muezzinId: String,
    val localFilePath: String,
    val fileSizeBytes: Long,
    val downloadedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasbih_stats")
data class TasbihStatsEntity(
    @PrimaryKey val id: Int = 1,
    val activePhrase: String = "سبحان الله",
    val currentCount: Int = 0,
    val targetCount: Int = 33,
    val totalLifetimeCount: Long = 0L
)

@Entity(tableName = "quran_downloads", primaryKeys = ["reciterId", "surahNumber"])
data class DownloadedSurahEntity(
    val reciterId: String,
    val surahNumber: Int,
    val localFilePath: String,
    val fileSizeBytes: Long,
    val downloadedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_tasbih_logs")
data class DailyTasbihLogEntity(
    @PrimaryKey val dateKey: String,
    val totalCount: Int = 0,
    val lastPhrase: String = "سبحان الله",
    val updatedAtMillis: Long = System.currentTimeMillis()
)
