package com.example.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.local.UserPreferencesSnapshot
import com.example.data.model.PrayerAlertMode
import com.example.domain.PrayerTimesCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

object PrayerWorkScheduler {

    const val TAG_PRAYER_NOTIFICATION = "miqat_prayer_notification_work"
    const val UNIQUE_DAILY_RESCHEDULE_WORK = "miqat_daily_prayer_reschedule_periodic"

    fun scheduleAllUpcomingPrayerWork(
        context: Context,
        prefs: UserPreferencesSnapshot,
        schedulePeriodicKeeper: Boolean = true
    ) {
        val workManager = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull()
            ?: return
        val now = System.currentTimeMillis()

        // Ensure periodic background keeper runs twice daily to refresh schedules & online times
        if (schedulePeriodicKeeper) {
            val periodicRequest = PeriodicWorkRequestBuilder<DailyPrayerRescheduleWorker>(
                12L, TimeUnit.HOURS,
                1L, TimeUnit.HOURS
            )
                .setInitialDelay(6L, TimeUnit.HOURS)
                .addTag("miqat_daily_keeper")
                .build()

            workManager.enqueueUniquePeriodicWork(
                UNIQUE_DAILY_RESCHEDULE_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                periodicRequest
            )
        }

        // Replace queued one-shot prayer notification workers with fresh schedule
        workManager.cancelAllWorkByTag(TAG_PRAYER_NOTIFICATION)

        val todaySchedule = PrayerTimesCalculator.calculateWithPreferences(
            prefs = prefs,
            referenceTimeMillis = now,
            dayOffset = 0
        )
        val tomorrowSchedule = PrayerTimesCalculator.calculateWithPreferences(
            prefs = prefs,
            referenceTimeMillis = now,
            dayOffset = 1
        )

        val combined = listOf(todaySchedule, tomorrowSchedule)
        for (daySchedule in combined) {
            for (entry in daySchedule.entries) {
                val config = prefs.alertConfigs[entry.type] ?: continue
                if (config.mode == PrayerAlertMode.OFF) continue

                if (entry.triggerTimeMillis > now + 2_000L) {
                    val delayMillis = entry.triggerTimeMillis - now
                    val uniqueName = "prayer_notif_${daySchedule.dateKey}_${entry.type.id}_main"
                    val request = OneTimeWorkRequestBuilder<PrayerNotificationWorker>()
                        .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                        .addTag(TAG_PRAYER_NOTIFICATION)
                        .setInputData(
                            workDataOf(
                                PrayerNotificationWorker.KEY_DATE_KEY to daySchedule.dateKey,
                                PrayerNotificationWorker.KEY_PRAYER_ID to entry.type.id,
                                PrayerNotificationWorker.KEY_PRAYER_NAME to entry.type.arabicName,
                                PrayerNotificationWorker.KEY_FORMATTED_TIME to entry.formattedTime,
                                PrayerNotificationWorker.KEY_CITY_NAME to prefs.location.nameAr,
                                PrayerNotificationWorker.KEY_IS_PRE_REMINDER to false,
                                PrayerNotificationWorker.KEY_TRIGGER_MILLIS to entry.triggerTimeMillis,
                                PrayerNotificationWorker.KEY_IS_TEST to false
                            )
                        )
                        .build()

                    workManager.enqueueUniqueWork(uniqueName, ExistingWorkPolicy.REPLACE, request)
                }

                if (config.preReminderMinutes > 0) {
                    val preTriggerMillis = entry.triggerTimeMillis - config.preReminderMinutes * 60_000L
                    if (preTriggerMillis > now + 2_000L) {
                        val effectiveName = com.example.service.PrePrayerVoiceHelper.effectivePrayerDisplayName(
                            prayerId = entry.type.id,
                            prayerName = entry.type.arabicName,
                            triggerTimeMillis = entry.triggerTimeMillis,
                            timeZoneId = prefs.location.timeZoneId
                        )
                        val preDelay = preTriggerMillis - now
                        val uniquePreName = "prayer_notif_${daySchedule.dateKey}_${entry.type.id}_pre"
                        val preRequest = OneTimeWorkRequestBuilder<PrayerNotificationWorker>()
                            .setInitialDelay(preDelay, TimeUnit.MILLISECONDS)
                            .addTag(TAG_PRAYER_NOTIFICATION)
                            .setInputData(
                                workDataOf(
                                    PrayerNotificationWorker.KEY_DATE_KEY to daySchedule.dateKey,
                                    PrayerNotificationWorker.KEY_PRAYER_ID to entry.type.id,
                                    PrayerNotificationWorker.KEY_PRAYER_NAME to effectiveName,
                                    PrayerNotificationWorker.KEY_FORMATTED_TIME to entry.formattedTime,
                                    PrayerNotificationWorker.KEY_CITY_NAME to prefs.location.nameAr,
                                    PrayerNotificationWorker.KEY_IS_PRE_REMINDER to true,
                                    PrayerNotificationWorker.KEY_PRE_MINUTES to config.preReminderMinutes,
                                    PrayerNotificationWorker.KEY_PRE_VOICE_ENABLED to prefs.preReminderVoiceEnabled,
                                    PrayerNotificationWorker.KEY_PRE_SOUND_PACK to prefs.preReminderSoundPack.id,
                                    PrayerNotificationWorker.KEY_TRIGGER_MILLIS to preTriggerMillis,
                                    PrayerNotificationWorker.KEY_PRAYER_TRIGGER_MILLIS to entry.triggerTimeMillis,
                                    PrayerNotificationWorker.KEY_TIME_ZONE_ID to prefs.location.timeZoneId,
                                    PrayerNotificationWorker.KEY_IS_TEST to false
                                )
                            )
                            .build()

                        workManager.enqueueUniqueWork(uniquePreName, ExistingWorkPolicy.REPLACE, preRequest)
                    }
                }
            }

            if (prefs.fajrWakeupReminderEnabled) {
                val fajrEntry = daySchedule.entries.firstOrNull {
                    it.type == com.example.data.model.PrayerType.FAJR
                }
                if (fajrEntry != null) {
                    val wakeupMillis = fajrEntry.triggerTimeMillis -
                        com.example.alarm.FajrWakeupNotificationHelper.PRE_FAJR_WAKEUP_MINUTES * 60_000L
                    if (wakeupMillis > now + 2_000L) {
                        val wakeupDelay = wakeupMillis - now
                        val uniqueWakeupName = "prayer_notif_${daySchedule.dateKey}_fajr_wakeup_30"
                        val wakeupRequest = OneTimeWorkRequestBuilder<PrayerNotificationWorker>()
                            .setInitialDelay(wakeupDelay, TimeUnit.MILLISECONDS)
                            .addTag(TAG_PRAYER_NOTIFICATION)
                            .setInputData(
                                workDataOf(
                                    PrayerNotificationWorker.KEY_DATE_KEY to daySchedule.dateKey,
                                    PrayerNotificationWorker.KEY_PRAYER_ID to com.example.data.model.PrayerType.FAJR.id,
                                    PrayerNotificationWorker.KEY_PRAYER_NAME to com.example.data.model.PrayerType.FAJR.arabicName,
                                    PrayerNotificationWorker.KEY_FORMATTED_TIME to fajrEntry.formattedTime,
                                    PrayerNotificationWorker.KEY_CITY_NAME to prefs.location.nameAr,
                                    PrayerNotificationWorker.KEY_IS_PRE_REMINDER to false,
                                    PrayerNotificationWorker.KEY_IS_FAJR_WAKEUP to true,
                                    PrayerNotificationWorker.KEY_TRIGGER_MILLIS to wakeupMillis,
                                    PrayerNotificationWorker.KEY_PRAYER_TRIGGER_MILLIS to fajrEntry.triggerTimeMillis,
                                    PrayerNotificationWorker.KEY_TIME_ZONE_ID to prefs.location.timeZoneId,
                                    PrayerNotificationWorker.KEY_IS_TEST to false
                                )
                            )
                            .build()
                        workManager.enqueueUniqueWork(uniqueWakeupName, ExistingWorkPolicy.REPLACE, wakeupRequest)
                    }
                }
            }
        }
    }

    fun enqueueImmediateTestNotification(context: Context, prefs: UserPreferencesSnapshot) {
        val workManager = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull()
            ?: return
        val schedule = PrayerTimesCalculator.calculateWithPreferences(
            prefs = prefs,
            referenceTimeMillis = System.currentTimeMillis(),
            dayOffset = 0
        )
        val next = schedule.nextPrayer
        val request = OneTimeWorkRequestBuilder<PrayerNotificationWorker>()
            .addTag("miqat_prayer_test_work")
            .setInputData(
                workDataOf(
                    PrayerNotificationWorker.KEY_DATE_KEY to schedule.dateKey,
                    PrayerNotificationWorker.KEY_PRAYER_ID to (next?.type?.id ?: "fajr"),
                    PrayerNotificationWorker.KEY_PRAYER_NAME to (next?.type?.arabicName ?: "الفجر"),
                    PrayerNotificationWorker.KEY_FORMATTED_TIME to (next?.formattedTime ?: ""),
                    PrayerNotificationWorker.KEY_CITY_NAME to prefs.location.nameAr,
                    PrayerNotificationWorker.KEY_IS_PRE_REMINDER to false,
                    PrayerNotificationWorker.KEY_TRIGGER_MILLIS to System.currentTimeMillis(),
                    PrayerNotificationWorker.KEY_IS_TEST to true
                )
            )
            .build()

        workManager.enqueueUniqueWork("miqat_prayer_notif_test", ExistingWorkPolicy.REPLACE, request)
    }

    fun observeQueuedPrayerWorkCount(context: Context): Flow<Int> = flow {
        val manager = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull()
        if (manager == null) {
            emit(0)
        } else {
            emitAll(
                manager.getWorkInfosByTagFlow(TAG_PRAYER_NOTIFICATION)
                    .map { infos ->
                        infos.count {
                            it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.RUNNING
                        }
                    }
            )
        }
    }
}
