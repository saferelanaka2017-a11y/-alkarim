package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.DhikrTimerSettings
import com.example.worker.DhikrReminderWorker
import java.util.Calendar
import java.util.concurrent.TimeUnit

object DhikrReminderScheduler {

    const val EXTRA_REMINDER_KIND = "extra_dhikr_kind"
    const val EXTRA_DHIKR_PHRASE = "extra_dhikr_phrase"
    const val EXTRA_SOUND_ENABLED = "extra_dhikr_sound"
    const val EXTRA_VOICE_ENABLED = "extra_dhikr_voice"
    const val EXTRA_VOICE_PROFILE = "extra_dhikr_voice_profile"
    const val EXTRA_CUSTOM_VOICE_PATH = "extra_dhikr_custom_voice_path"

    const val KIND_PERIODIC = "periodic"
    const val KIND_MORNING = "morning"
    const val KIND_EVENING = "evening"

    private const val REQ_PERIODIC = 4101
    private const val REQ_MORNING = 4102
    private const val REQ_EVENING = 4103

    /**
     * Schedules periodic Dhikr & daily Morning/Evening Adhkar reminders.
     * Returns the next scheduled periodic trigger epoch millis (or 0L if disabled).
     */
    fun scheduleAll(context: Context, settings: DhikrTimerSettings): Long {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelAll(context, alarmManager)

        var nextPeriodicMillis = 0L

        if (settings.periodicEnabled) {
            val now = System.currentTimeMillis()
            nextPeriodicMillis = computeNextPeriodicTrigger(
                nowMillis = now,
                intervalMinutes = settings.intervalMinutes.coerceAtLeast(5),
                quietNightEnabled = settings.quietNightEnabled
            )
            val intent = Intent(context, DhikrReminderReceiver::class.java).apply {
                putExtra(EXTRA_REMINDER_KIND, KIND_PERIODIC)
                putExtra(EXTRA_DHIKR_PHRASE, settings.phrase)
                putExtra(EXTRA_SOUND_ENABLED, settings.soundEnabled)
                putExtra(EXTRA_VOICE_ENABLED, settings.voiceAnnouncementEnabled)
                putExtra(EXTRA_VOICE_PROFILE, settings.voiceProfile.id)
                putExtra(EXTRA_CUSTOM_VOICE_PATH, settings.customVoiceFilePath)
            }
            scheduleSingle(context, alarmManager, nextPeriodicMillis, REQ_PERIODIC, intent)

            // WorkManager safety-net backup if OEM battery optimization defers AlarmManager
            runCatching {
                val delayMs = (nextPeriodicMillis - now).coerceAtLeast(5_000L)
                val backupWork = OneTimeWorkRequestBuilder<DhikrReminderWorker>()
                    .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                    .addTag("alkarim_dhikr_backup")
                    .build()
                WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                    DhikrReminderWorker.UNIQUE_PERIODIC_BACKUP_WORK,
                    ExistingWorkPolicy.REPLACE,
                    backupWork
                )
            }
        } else {
            runCatching {
                WorkManager.getInstance(context.applicationContext)
                    .cancelUniqueWork(DhikrReminderWorker.UNIQUE_PERIODIC_BACKUP_WORK)
            }
        }

        if (settings.morningReminderEnabled) {
            val morningMillis = computeNextDailyTrigger(settings.morningHour, settings.morningMinute)
            val intent = Intent(context, DhikrReminderReceiver::class.java).apply {
                putExtra(EXTRA_REMINDER_KIND, KIND_MORNING)
                putExtra(EXTRA_DHIKR_PHRASE, "حان وقت أذكار الصباح — حافظ على وردك اليومي")
                putExtra(EXTRA_SOUND_ENABLED, settings.soundEnabled)
                putExtra(EXTRA_VOICE_ENABLED, settings.voiceAnnouncementEnabled)
                putExtra(EXTRA_VOICE_PROFILE, settings.voiceProfile.id)
            }
            scheduleSingle(context, alarmManager, morningMillis, REQ_MORNING, intent)
        }

        if (settings.eveningReminderEnabled) {
            val eveningMillis = computeNextDailyTrigger(settings.eveningHour, settings.eveningMinute)
            val intent = Intent(context, DhikrReminderReceiver::class.java).apply {
                putExtra(EXTRA_REMINDER_KIND, KIND_EVENING)
                putExtra(EXTRA_DHIKR_PHRASE, "حان وقت أذكار المساء — طمأنينة لقلبك وحفظاً ليومك")
                putExtra(EXTRA_SOUND_ENABLED, settings.soundEnabled)
                putExtra(EXTRA_VOICE_ENABLED, settings.voiceAnnouncementEnabled)
                putExtra(EXTRA_VOICE_PROFILE, settings.voiceProfile.id)
            }
            scheduleSingle(context, alarmManager, eveningMillis, REQ_EVENING, intent)
        }

        return nextPeriodicMillis
    }

    fun isDeferredByQuietNight(
        nowMillis: Long,
        intervalMinutes: Int,
        quietNightEnabled: Boolean
    ): Boolean {
        if (!quietNightEnabled) return false
        val candidate = nowMillis + intervalMinutes * 60_000L
        val hour = Calendar.getInstance().apply { timeInMillis = candidate }.get(Calendar.HOUR_OF_DAY)
        return hour >= 23 || hour < 5
    }

    fun computeNextPeriodicTrigger(
        nowMillis: Long,
        intervalMinutes: Int,
        quietNightEnabled: Boolean
    ): Long {
        val candidate = nowMillis + intervalMinutes * 60_000L
        if (!quietNightEnabled) return candidate

        val cal = Calendar.getInstance().apply { timeInMillis = candidate }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        // Quiet hours: 23:00 to 05:00 -> advance to 05:00 AM
        return if (hour >= 23 || hour < 5) {
            if (hour >= 23) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            cal.set(Calendar.HOUR_OF_DAY, 5)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.timeInMillis
        } else {
            candidate
        }
    }

    fun computeNextDailyTrigger(
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis + 5_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    private fun scheduleSingle(
        context: Context,
        alarmManager: AlarmManager,
        triggerMillis: Long,
        requestCode: Int,
        intent: Intent
    ) {
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (PrayerAlarmScheduler.canScheduleExactAlarms(context)) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
        }
    }

    private fun cancelAll(context: Context, alarmManager: AlarmManager) {
        for (req in listOf(REQ_PERIODIC, REQ_MORNING, REQ_EVENING)) {
            val pi = PendingIntent.getBroadcast(
                context,
                req,
                Intent(context, DhikrReminderReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
    }
}
