package com.example.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AdhkarRepository
import com.example.data.local.PreferencesRepository
import com.example.data.remote.DailyIslamicQuizRepository
import com.example.data.remote.DailyWisdomRepository
import java.util.concurrent.TimeUnit

object DailyQuizSyncScheduler {
    const val UNIQUE_DAILY_QUIZ_WORK = "miqat_daily_quiz_sync"

    fun scheduleDailySync(context: Context, enabled: Boolean) {
        val manager = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull()
            ?: return

        if (!enabled) {
            manager.cancelUniqueWork(UNIQUE_DAILY_QUIZ_WORK)
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<DailyQuizSyncWorker>(
            12L, TimeUnit.HOURS,
            30L, TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .addTag("miqat_daily_quiz")
            .build()

        manager.enqueueUniquePeriodicWork(
            UNIQUE_DAILY_QUIZ_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}

class DailyQuizSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefsRepo = PreferencesRepository(applicationContext)
        val snapshot = prefsRepo.getSnapshot()
        if (!snapshot.dailyQuizAutoRenewEnabled && !snapshot.dailyWisdomAutoRenewEnabled) {
            return Result.success()
        }

        val dateKey = AdhkarRepository.dateKeyFor(snapshot.location.timeZoneId)
        var anyRetryNeeded = false

        if (snapshot.dailyQuizAutoRenewEnabled) {
            val quizRepo = DailyIslamicQuizRepository(applicationContext)
            val cachedQuiz = quizRepo.loadCachedPack()
            if (cachedQuiz == null || cachedQuiz.dateKey != dateKey || !cachedQuiz.syncedFromInternet) {
                if (quizRepo.syncDailyQuizFromInternet(dateKey = dateKey, batchIndex = 0).isFailure) {
                    anyRetryNeeded = true
                }
            }
        }

        if (snapshot.dailyWisdomEnabled && snapshot.dailyWisdomAutoRenewEnabled) {
            val wisdomRepo = DailyWisdomRepository(applicationContext)
            val cachedWisdom = wisdomRepo.loadCachedPack()
            if (cachedWisdom == null || cachedWisdom.dateKey != dateKey || !cachedWisdom.syncedFromInternet) {
                if (wisdomRepo.syncDailyWisdomFromInternet(dateKey = dateKey, offsetIndex = 0).isFailure) {
                    anyRetryNeeded = true
                }
            }
        }

        return if (anyRetryNeeded) Result.retry() else Result.success()
    }
}
