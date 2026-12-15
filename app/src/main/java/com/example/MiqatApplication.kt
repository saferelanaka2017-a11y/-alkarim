package com.example

import android.app.Application
import androidx.work.Configuration
import com.example.alarm.DhikrReminderScheduler
import com.example.alarm.NotificationChannels
import com.example.alarm.PrayerAlarmScheduler
import com.example.data.local.AdhkarRepository
import com.example.data.local.MiqatDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.local.TasbihStatsEntity
import com.example.data.remote.DailyIslamicQuizRepository
import com.example.data.remote.DailyWisdomRepository
import com.example.data.remote.QiraatRepository
import com.example.data.remote.QuranMushafRepository
import com.example.sensor.LocationHelper
import com.example.sensor.QiblaCompassManager
import com.example.service.DhikrVoiceManager
import com.example.service.MuezzinAudioManager
import com.example.service.QuranAudioManager
import com.example.service.QuranMuallimPlayer
import com.example.worker.AppUpdateScheduler
import com.example.worker.DailyQuizSyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MiqatApplication : Application(), Configuration.Provider {

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    internal var startupJob: kotlinx.coroutines.Job? = null
        private set

    val database: MiqatDatabase by lazy { MiqatDatabase.getInstance(this) }
    val adhkarRepository: AdhkarRepository by lazy {
        AdhkarRepository(database.dhikrDao(), database.tasbihDao(), database.dailyTasbihDao())
    }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(this) }
    val muezzinAudioManager: MuezzinAudioManager by lazy {
        MuezzinAudioManager(this, database.muezzinDao())
    }
    val quranMushafRepository: QuranMushafRepository by lazy { QuranMushafRepository(this) }
    val quranAudioManager: QuranAudioManager by lazy {
        QuranAudioManager(this, database.quranDownloadDao())
    }
    val qiraatRepository: QiraatRepository by lazy { QiraatRepository(this) }
    val quranMuallimPlayer: QuranMuallimPlayer by lazy { QuranMuallimPlayer(this) }
    val dhikrVoiceManager: DhikrVoiceManager by lazy { DhikrVoiceManager(this) }
    val locationHelper: LocationHelper by lazy { LocationHelper(this) }
    val qiblaCompassManager: QiblaCompassManager by lazy { QiblaCompassManager(this) }
    val dailyQuizRepository: DailyIslamicQuizRepository by lazy { DailyIslamicQuizRepository(this) }
    val dailyWisdomRepository: DailyWisdomRepository by lazy { DailyWisdomRepository(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createAll(this)

        startupJob = appScope.launch {
            database.ensureSeeded()
            if (database.tasbihDao().observeStats().first() == null) {
                database.tasbihDao().upsert(TasbihStatsEntity())
            }
            val snapshot = preferencesRepository.getSnapshot()
            PrayerAlarmScheduler.scheduleUpcomingAlarms(this@MiqatApplication, snapshot)
            val nextDhikr = DhikrReminderScheduler.scheduleAll(this@MiqatApplication, snapshot.dhikrTimer)
            preferencesRepository.updateNextDhikrTriggerMillis(nextDhikr)
            AppUpdateScheduler.schedulePeriodicCheck(this@MiqatApplication, snapshot.appUpdate)
            DailyQuizSyncScheduler.scheduleDailySync(
                this@MiqatApplication,
                snapshot.dailyQuizAutoRenewEnabled || snapshot.dailyWisdomAutoRenewEnabled
            )
        }
    }
}
