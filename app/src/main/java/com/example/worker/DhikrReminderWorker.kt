package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.alarm.DhikrDeliveryTracker
import com.example.alarm.DhikrReminderReceiver
import com.example.alarm.DhikrReminderScheduler
import com.example.data.local.PreferencesRepository
import com.example.service.DhikrVoiceProfile

/**
 * WorkManager reliability backup for scheduled periodic Dhikr reminders.
 * Delivers the audible Dhikr reminder if AlarmManager was throttled by OEM Doze/battery settings,
 * deduplicating cleanly via DhikrDeliveryTracker.
 */
class DhikrReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val repo = PreferencesRepository(applicationContext)
        val settings = repo.getSnapshot().dhikrTimer
        if (!settings.periodicEnabled) return Result.success()

        val now = System.currentTimeMillis()
        if (!DhikrDeliveryTracker.wasDeliveredRecently(applicationContext, DhikrReminderScheduler.KIND_PERIODIC, now)) {
            DhikrDeliveryTracker.markDelivered(applicationContext, DhikrReminderScheduler.KIND_PERIODIC, now)

            val wantsVoice = settings.soundEnabled && settings.voiceAnnouncementEnabled
            val voiceStarted = if (wantsVoice) {
                DhikrReminderReceiver.startVoiceService(
                    context = applicationContext,
                    phrase = settings.phrase,
                    customVoicePath = settings.customVoiceFilePath,
                    voiceProfileId = settings.voiceProfile.id
                )
            } else {
                false
            }
            val useSalawatSound = settings.phrase.contains("اللهم صل") ||
                settings.voiceProfile == DhikrVoiceProfile.BUILTIN_SALAWAT

            DhikrReminderReceiver.showDhikrNotification(
                context = applicationContext,
                kind = DhikrReminderScheduler.KIND_PERIODIC,
                phrase = settings.phrase,
                soundEnabled = settings.soundEnabled && !voiceStarted,
                useSalawatChannel = useSalawatSound
            )

            val nextTrigger = DhikrReminderScheduler.scheduleAll(applicationContext, settings)
            repo.updateNextDhikrTriggerMillis(nextTrigger)
        }

        return Result.success()
    }

    companion object {
        const val UNIQUE_PERIODIC_BACKUP_WORK = "alkarim_dhikr_periodic_backup"
    }
}
