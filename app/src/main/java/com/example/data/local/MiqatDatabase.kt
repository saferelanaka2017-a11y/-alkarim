package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        DhikrEntity::class,
        PrayerLogEntity::class,
        DownloadedMuezzinEntity::class,
        TasbihStatsEntity::class,
        DownloadedSurahEntity::class,
        DailyTasbihLogEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class MiqatDatabase : RoomDatabase() {
    abstract fun dhikrDao(): DhikrDao
    abstract fun prayerLogDao(): PrayerLogDao
    abstract fun muezzinDao(): MuezzinDao
    abstract fun tasbihDao(): TasbihDao
    abstract fun quranDownloadDao(): QuranDownloadDao
    abstract fun dailyTasbihDao(): DailyTasbihDao

    suspend fun ensureSeeded() {
        seedMutex.withLock {
            withTransaction {
                val dao = dhikrDao()
                val existing = dao.getAllOnce()
                if (existing.isEmpty()) {
                    dao.insertAll(DefaultAdhkarSeed.items)
                    return@withTransaction
                }

                val existingBuiltIns = existing.filter { !it.isCustom }
                val matchedIds = HashSet<Int>()
                val toUpdate = ArrayList<DhikrEntity>()
                val toInsert = ArrayList<DhikrEntity>()

                for (seed in DefaultAdhkarSeed.items) {
                    val match = existingBuiltIns.firstOrNull { candidate ->
                        candidate.id !in matchedIds &&
                            DefaultAdhkarSeed.matchesBuiltIn(candidate, seed)
                    }
                    if (match != null) {
                        matchedIds.add(match.id)
                        if (match.arabicText != seed.arabicText ||
                            match.virtueOrSource != seed.virtueOrSource ||
                            match.targetCount != seed.targetCount ||
                            match.sortOrder != seed.sortOrder
                        ) {
                            toUpdate.add(
                                match.copy(
                                    arabicText = seed.arabicText,
                                    virtueOrSource = seed.virtueOrSource,
                                    targetCount = seed.targetCount,
                                    sortOrder = seed.sortOrder
                                )
                            )
                        }
                    } else {
                        toInsert.add(seed)
                    }
                }

                if (toUpdate.isNotEmpty()) {
                    dao.updateAll(toUpdate)
                }
                if (toInsert.isNotEmpty()) {
                    dao.insertAll(toInsert)
                }
            }
        }
    }

    companion object {
        private val seedMutex = Mutex()

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE adhkar ADD COLUMN isCustom INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quran_downloads` (
                        `reciterId` TEXT NOT NULL,
                        `surahNumber` INTEGER NOT NULL,
                        `localFilePath` TEXT NOT NULL,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `downloadedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`reciterId`, `surahNumber`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_tasbih_logs` (
                        `dateKey` TEXT NOT NULL,
                        `totalCount` INTEGER NOT NULL,
                        `lastPhrase` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`dateKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: MiqatDatabase? = null

        fun getInstance(context: Context): MiqatDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MiqatDatabase::class.java,
                    "miqat_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
