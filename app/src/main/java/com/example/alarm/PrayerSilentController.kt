package com.example.alarm

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import com.example.data.local.AutoSilentMode
import com.example.data.local.UserPreferencesSnapshot
import com.example.data.model.PrayerType
import com.example.domain.PrayerTimesCalculator

/**
 * Handles optional automatic silencing/vibration of the device ringer during
 * user-selected prayer times and restoring the previous ringer/DND state afterward.
 */
object PrayerSilentController {

    private const val PREFS_NAME = "alkarim_prayer_silent_state"
    private const val KEY_IS_MANAGING = "is_managing_silent"
    private const val KEY_PREV_RINGER_MODE = "prev_ringer_mode"
    private const val KEY_PREV_INTERRUPTION_FILTER = "prev_interruption_filter"
    private const val KEY_RESTORE_DEADLINE = "restore_deadline_millis"

    fun hasNotificationPolicyAccess(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            return nm?.isNotificationPolicyAccessGranted == true
        }
        return true
    }

    fun openNotificationPolicySettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false
        return runCatching {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun isManagingSilent(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_IS_MANAGING, false)

    fun enterPrayerSilentMode(
        context: Context,
        mode: AutoSilentMode,
        restoreAtMillis: Long
    ): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Capture original ringer and DND filter only once at the start of a silent window
        if (!prefs.getBoolean(KEY_IS_MANAGING, false)) {
            val currentFilter = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && nm != null) {
                nm.currentInterruptionFilter
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
            prefs.edit()
                .putInt(KEY_PREV_RINGER_MODE, am.ringerMode)
                .putInt(KEY_PREV_INTERRUPTION_FILTER, currentFilter)
                .apply()
        }

        val hasPolicy = hasNotificationPolicyAccess(context)
        val applied = when (mode) {
            AutoSilentMode.VIBRATE -> {
                val vibrateApplied = runCatching {
                    am.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                    am.ringerMode == AudioManager.RINGER_MODE_VIBRATE
                }.getOrDefault(false)
                vibrateApplied
            }
            AutoSilentMode.SILENT -> {
                if (!hasPolicy) {
                    false
                } else {
                    val ringerSilent = runCatching {
                        am.ringerMode = AudioManager.RINGER_MODE_SILENT
                        am.ringerMode == AudioManager.RINGER_MODE_SILENT
                    }.getOrDefault(false)
                    if (!ringerSilent && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && nm != null) {
                        // Keep Alarms audible so Adhan continues working while calls/notifications are silenced
                        runCatching {
                            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
                            true
                        }.getOrDefault(false)
                    } else {
                        ringerSilent
                    }
                }
            }
        }

        if (applied) {
            prefs.edit()
                .putBoolean(KEY_IS_MANAGING, true)
                .putLong(KEY_RESTORE_DEADLINE, restoreAtMillis)
                .apply()
        }
        return applied
    }

    fun restorePreviousRingerMode(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_IS_MANAGING, false)) return false

        val prevRinger = prefs.getInt(KEY_PREV_RINGER_MODE, AudioManager.RINGER_MODE_NORMAL)
        val prevFilter = prefs.getInt(
            KEY_PREV_INTERRUPTION_FILTER,
            NotificationManager.INTERRUPTION_FILTER_ALL
        )

        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val hasPolicy = hasNotificationPolicyAccess(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && nm != null && hasPolicy) {
            runCatching { nm.setInterruptionFilter(prevFilter) }
        }
        if (am != null) {
            val targetRinger = if (!hasPolicy && prevRinger == AudioManager.RINGER_MODE_SILENT) {
                AudioManager.RINGER_MODE_NORMAL
            } else {
                prevRinger
            }
            runCatching { am.ringerMode = targetRinger }
        }

        prefs.edit()
            .putBoolean(KEY_IS_MANAGING, false)
            .putLong(KEY_RESTORE_DEADLINE, 0L)
            .apply()
        return true
    }

    fun restoreIfExpired(context: Context, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_IS_MANAGING, false)) return false
        val deadline = prefs.getLong(KEY_RESTORE_DEADLINE, 0L)
        return if (deadline in 1L..nowMillis) {
            restorePreviousRingerMode(context)
        } else {
            false
        }
    }

    fun scheduleUpcomingSilentWindows(
        context: Context,
        prefs: UserPreferencesSnapshot,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        cancelAllSilentAlarms(context, alarmManager)

        val config = prefs.autoSilent
        if (!config.enabled || config.selectedPrayers.isEmpty()) {
            return
        }

        val todaySchedule = PrayerTimesCalculator.calculateWithPreferences(
            prefs = prefs,
            referenceTimeMillis = nowMillis,
            dayOffset = 0
        )
        val tomorrowSchedule = PrayerTimesCalculator.calculateWithPreferences(
            prefs = prefs,
            referenceTimeMillis = nowMillis,
            dayOffset = 1
        )

        val combined = todaySchedule.entries.map { 0 to it } + tomorrowSchedule.entries.map { 1 to it }
        val useExact = PrayerAlarmScheduler.canScheduleExactAlarms(context)

        for ((dayOffset, entry) in combined) {
            if (!entry.type.isObligatory || entry.type !in config.selectedPrayers) continue

            val enterMillis = entry.triggerTimeMillis + config.delayAfterAdhanMinutes * 60_000L
            val exitMillis = enterMillis + config.durationMinutes * 60_000L

            if (enterMillis > nowMillis + 1_000L) {
                val enterIntent = Intent(context, PrayerSilentReceiver::class.java).apply {
                    action = PrayerSilentReceiver.ACTION_ENTER_SILENT
                    putExtra(PrayerSilentReceiver.EXTRA_PRAYER_NAME, entry.type.arabicName)
                    putExtra(PrayerSilentReceiver.EXTRA_SILENT_MODE, config.silentMode.id)
                    putExtra(PrayerSilentReceiver.EXTRA_RESTORE_AT_MILLIS, exitMillis)
                }
                scheduleExactOrInexact(
                    alarmManager = alarmManager,
                    triggerMillis = enterMillis,
                    pendingIntent = PendingIntent.getBroadcast(
                        context,
                        requestCodeFor(entry.type, dayOffset, isEnter = true),
                        enterIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    ),
                    useExact = useExact
                )
            }

            if (exitMillis > nowMillis + 1_000L) {
                val exitIntent = Intent(context, PrayerSilentReceiver::class.java).apply {
                    action = PrayerSilentReceiver.ACTION_EXIT_SILENT
                    putExtra(PrayerSilentReceiver.EXTRA_PRAYER_NAME, entry.type.arabicName)
                }
                scheduleExactOrInexact(
                    alarmManager = alarmManager,
                    triggerMillis = exitMillis,
                    pendingIntent = PendingIntent.getBroadcast(
                        context,
                        requestCodeFor(entry.type, dayOffset, isEnter = false),
                        exitIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    ),
                    useExact = useExact
                )
            }
        }
    }

    fun cancelAllSilentAlarms(context: Context, alarmManager: AlarmManager) {
        for (dayOffset in 0..1) {
            for (type in PrayerType.entries) {
                if (!type.isObligatory) continue
                for (isEnter in listOf(true, false)) {
                    val actionName = if (isEnter) {
                        PrayerSilentReceiver.ACTION_ENTER_SILENT
                    } else {
                        PrayerSilentReceiver.ACTION_EXIT_SILENT
                    }
                    val pi = PendingIntent.getBroadcast(
                        context,
                        requestCodeFor(type, dayOffset, isEnter),
                        Intent(context, PrayerSilentReceiver::class.java).apply { action = actionName },
                        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                    )
                    if (pi != null) {
                        alarmManager.cancel(pi)
                        pi.cancel()
                    }
                }
            }
        }
    }

    private fun scheduleExactOrInexact(
        alarmManager: AlarmManager,
        triggerMillis: Long,
        pendingIntent: PendingIntent,
        useExact: Boolean
    ) {
        if (useExact) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            }.onFailure {
                runCatching {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                }
            }
        } else {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            }
        }
    }

    private fun requestCodeFor(type: PrayerType, dayOffset: Int, isEnter: Boolean): Int =
        6000 + dayOffset * 100 + type.ordinal * 2 + (if (isEnter) 0 else 1)
}
