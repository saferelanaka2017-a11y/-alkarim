package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.UserPreferencesSnapshot
import com.example.data.model.DayPrayerSchedule
import com.example.data.model.PrayerAlertMode
import com.example.data.model.PrayerType
import com.example.domain.PrayerTimesCalculator
import com.example.service.RamadanAlertKind
import com.example.worker.PrayerWorkScheduler

object PrayerAlarmScheduler {

    const val EXTRA_DATE_KEY = "extra_date_key"
    const val EXTRA_PRAYER_ID = "extra_prayer_id"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_ALERT_MODE = "extra_alert_mode"
    const val EXTRA_IS_PRE_REMINDER = "extra_is_pre_reminder"
    const val EXTRA_PRE_MINUTES = "extra_pre_minutes"
    const val EXTRA_PRE_VOICE_ENABLED = "extra_pre_voice_enabled"
    const val EXTRA_PRE_SOUND_PACK = "extra_pre_sound_pack"
    const val EXTRA_MUEZZIN_ID = "extra_muezzin_id"
    const val EXTRA_RAMADAN_KIND = "extra_ramadan_kind"
    const val EXTRA_TIME_ZONE_ID = "extra_time_zone_id"
    const val EXTRA_PRAYER_TRIGGER_MILLIS = "extra_prayer_trigger_millis"
    const val ACTION_FAJR_WAKEUP_REMINDER = "com.example.action.FAJR_WAKEUP_REMINDER"
    const val EXTRA_IS_FAJR_WAKEUP = "extra_is_fajr_wakeup"
    const val EXTRA_FORMATTED_TIME = "extra_formatted_time"
    const val EXTRA_CITY_NAME = "extra_city_name"

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            return alarmManager.canScheduleExactAlarms()
        }
        return true
    }

    fun scheduleUpcomingAlarms(
        context: Context,
        prefs: UserPreferencesSnapshot,
        scheduleWorkManager: Boolean = true,
        referenceTimeMillis: Long = System.currentTimeMillis()
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = referenceTimeMillis

        // Cancel existing scheduled slots first
        cancelAll(context, alarmManager)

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

        val combinedEntries = todaySchedule.entries.map { Triple(0, todaySchedule.dateKey, it) } +
            tomorrowSchedule.entries.map { Triple(1, tomorrowSchedule.dateKey, it) }

        for ((dayOffset, dateKey, entry) in combinedEntries) {
            val config = prefs.alertConfigs[entry.type] ?: continue

            // Main prayer alarm (also advances the Home/Lock widget at exact prayer boundary)
            if (entry.triggerTimeMillis > now + 2_000L) {
                val requestCode = requestCodeFor(entry.type, dayOffset, isPre = false)
                val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
                    putExtra(EXTRA_DATE_KEY, dateKey)
                    putExtra(EXTRA_PRAYER_ID, entry.type.id)
                    putExtra(EXTRA_PRAYER_NAME, entry.type.arabicName)
                    putExtra(EXTRA_ALERT_MODE, config.mode.id)
                    putExtra(EXTRA_IS_PRE_REMINDER, false)
                    putExtra(EXTRA_MUEZZIN_ID, prefs.effectiveMuezzinId(entry.type))
                }
                scheduleSingle(
                    context = context,
                    alarmManager = alarmManager,
                    triggerAtMillis = entry.triggerTimeMillis,
                    requestCode = requestCode,
                    intent = intent,
                    useAlarmClock = config.mode == PrayerAlertMode.FULL_ADHAN || config.mode == PrayerAlertMode.SHORT_TAKBIR,
                    prayerName = entry.type.arabicName,
                    muezzinId = prefs.effectiveMuezzinId(entry.type)
                )
            }

            if (config.mode == PrayerAlertMode.OFF) continue

            // Optional pre-prayer reminder
            if (config.preReminderMinutes > 0) {
                val preMillis = entry.triggerTimeMillis - config.preReminderMinutes * 60_000L
                if (preMillis > now + 2_000L) {
                    val effectiveName = com.example.service.PrePrayerVoiceHelper.effectivePrayerDisplayName(
                        prayerId = entry.type.id,
                        prayerName = entry.type.arabicName,
                        triggerTimeMillis = entry.triggerTimeMillis,
                        timeZoneId = prefs.location.timeZoneId
                    )
                    val requestCode = requestCodeFor(entry.type, dayOffset, isPre = true)
                    val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
                        putExtra(EXTRA_DATE_KEY, dateKey)
                        putExtra(EXTRA_PRAYER_ID, entry.type.id)
                        putExtra(EXTRA_PRAYER_NAME, effectiveName)
                        putExtra(EXTRA_ALERT_MODE, PrayerAlertMode.SILENT_NOTIFICATION.id)
                        putExtra(EXTRA_IS_PRE_REMINDER, true)
                        putExtra(EXTRA_PRE_MINUTES, config.preReminderMinutes)
                        putExtra(EXTRA_PRE_VOICE_ENABLED, prefs.preReminderVoiceEnabled)
                        putExtra(EXTRA_PRE_SOUND_PACK, prefs.preReminderSoundPack.id)
                        putExtra(EXTRA_MUEZZIN_ID, prefs.selectedMuezzinId)
                        putExtra(EXTRA_TIME_ZONE_ID, prefs.location.timeZoneId)
                        putExtra(EXTRA_PRAYER_TRIGGER_MILLIS, entry.triggerTimeMillis)
                    }
                    scheduleSingle(
                        context = context,
                        alarmManager = alarmManager,
                        triggerAtMillis = preMillis,
                        requestCode = requestCode,
                        intent = intent,
                        useAlarmClock = false,
                        prayerName = effectiveName,
                        muezzinId = prefs.selectedMuezzinId
                    )
                }
            }
        }

        PrayerSilentController.scheduleUpcomingSilentWindows(context, prefs, now)
        scheduleRamadanAlarms(
            context = context,
            alarmManager = alarmManager,
            prefs = prefs,
            todaySchedule = todaySchedule,
            tomorrowSchedule = tomorrowSchedule,
            now = now
        )
        scheduleFajrWakeupAlarms(
            context = context,
            alarmManager = alarmManager,
            prefs = prefs,
            todaySchedule = todaySchedule,
            tomorrowSchedule = tomorrowSchedule,
            now = now
        )

        if (scheduleWorkManager) {
            PrayerWorkScheduler.scheduleAllUpcomingPrayerWork(context, prefs)
        }
    }

    private fun scheduleFajrWakeupAlarms(
        context: Context,
        alarmManager: AlarmManager,
        prefs: UserPreferencesSnapshot,
        todaySchedule: DayPrayerSchedule,
        tomorrowSchedule: DayPrayerSchedule,
        now: Long
    ) {
        if (!prefs.fajrWakeupReminderEnabled) return
        val offsetMillis = FajrWakeupNotificationHelper.PRE_FAJR_WAKEUP_MINUTES * 60_000L

        for ((dayOffset, schedule) in listOf(0 to todaySchedule, 1 to tomorrowSchedule)) {
            val fajrEntry = schedule.entries.firstOrNull { it.type == PrayerType.FAJR } ?: continue
            val wakeupMillis = fajrEntry.triggerTimeMillis - offsetMillis
            if (wakeupMillis <= now + 2_000L) continue

            val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
                action = ACTION_FAJR_WAKEUP_REMINDER
                putExtra(EXTRA_DATE_KEY, schedule.dateKey)
                putExtra(EXTRA_PRAYER_ID, PrayerType.FAJR.id)
                putExtra(EXTRA_PRAYER_NAME, PrayerType.FAJR.arabicName)
                putExtra(EXTRA_ALERT_MODE, PrayerAlertMode.SILENT_NOTIFICATION.id)
                putExtra(EXTRA_IS_PRE_REMINDER, false)
                putExtra(EXTRA_IS_FAJR_WAKEUP, true)
                putExtra(EXTRA_FORMATTED_TIME, fajrEntry.formattedTime)
                putExtra(EXTRA_CITY_NAME, prefs.location.nameAr)
                putExtra(EXTRA_TIME_ZONE_ID, prefs.location.timeZoneId)
                putExtra(EXTRA_PRAYER_TRIGGER_MILLIS, fajrEntry.triggerTimeMillis)
            }
            scheduleSingle(
                context = context,
                alarmManager = alarmManager,
                triggerAtMillis = wakeupMillis,
                requestCode = fajrWakeupRequestCodeFor(dayOffset),
                intent = intent,
                useAlarmClock = false,
                prayerName = PrayerType.FAJR.arabicName,
                muezzinId = prefs.effectiveMuezzinId(PrayerType.FAJR)
            )
        }
    }

    private fun scheduleRamadanAlarms(
        context: Context,
        alarmManager: AlarmManager,
        prefs: UserPreferencesSnapshot,
        todaySchedule: DayPrayerSchedule,
        tomorrowSchedule: DayPrayerSchedule,
        now: Long
    ) {
        val settings = prefs.ramadanAlerts
        if (!settings.enabled) return

        val suhoorBeforeFajrMillis = settings.suhoorMinutesBeforeFajr.coerceIn(15, 120) * 60_000L
        val thirtyMinutesMillis = 30 * 60_000L
        val sixtyMinutesMillis = 60 * 60_000L

        for ((dayOffset, schedule) in listOf(0 to todaySchedule, 1 to tomorrowSchedule)) {
            val isRamadanDay = PrayerTimesCalculator.isRamadan(
                referenceTimeMillis = now,
                timeZoneId = prefs.location.timeZoneId,
                dayOffset = dayOffset
            )
            if (!isRamadanDay) continue

            val fajrMillis = schedule.entries.firstOrNull { it.type == PrayerType.FAJR }?.triggerTimeMillis
            val maghribMillis = schedule.entries.firstOrNull { it.type == PrayerType.MAGHRIB }?.triggerTimeMillis

            val suhoorMillis = fajrMillis?.minus(suhoorBeforeFajrMillis)
            val preSuhoor60Millis = suhoorMillis?.minus(sixtyMinutesMillis)
            val preSuhoor30Millis = suhoorMillis?.minus(thirtyMinutesMillis)

            val slots = listOf(
                Triple(RamadanAlertKind.PRE_SUHOOR_60, settings.preSuhoor60MinEnabled, preSuhoor60Millis),
                Triple(RamadanAlertKind.PRE_SUHOOR_30, settings.preSuhoor30MinEnabled, preSuhoor30Millis),
                Triple(RamadanAlertKind.SUHOOR, settings.suhoorEnabled, suhoorMillis),
                Triple(RamadanAlertKind.IFTAR, settings.iftarEnabled, maghribMillis)
            )

            for ((kind, enabled, triggerMillis) in slots) {
                if (!enabled || triggerMillis == null || triggerMillis <= now + 2_000L) continue
                val intent = Intent(context, RamadanAlertReceiver::class.java).apply {
                    action = RamadanAlertReceiver.ACTION_RAMADAN_ALERT
                    putExtra(EXTRA_DATE_KEY, schedule.dateKey)
                    putExtra(EXTRA_RAMADAN_KIND, kind.id)
                    putExtra(EXTRA_TIME_ZONE_ID, prefs.location.timeZoneId)
                }
                scheduleSingle(
                    context = context,
                    alarmManager = alarmManager,
                    triggerAtMillis = triggerMillis,
                    requestCode = ramadanRequestCodeFor(kind, dayOffset),
                    intent = intent,
                    useAlarmClock = false,
                    prayerName = kind.arabicTitle,
                    muezzinId = prefs.selectedMuezzinId
                )
            }
        }
    }

    private fun scheduleSingle(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        requestCode: Int,
        intent: Intent,
        useAlarmClock: Boolean,
        prayerName: String,
        muezzinId: String
    ) {
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val useExact = canScheduleExactAlarms(context)
        if (useExact && useAlarmClock) {
            val showIntent = PendingIntent.getActivity(
                context,
                requestCode + 5000,
                Intent(context, com.example.AdhanAlertActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(com.example.AdhanAlertActivity.EXTRA_ADHAN_TRIGGERED, true)
                    putExtra(EXTRA_PRAYER_NAME, prayerName)
                    putExtra(EXTRA_MUEZZIN_ID, muezzinId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val scheduled = runCatching {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    pendingIntent
                )
            }.isSuccess
            if (scheduled) return
        }
        if (useExact) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }.onFailure {
                runCatching {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            }
        } else {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }
    }

    private fun cancelAll(context: Context, alarmManager: AlarmManager) {
        for (dayOffset in 0..1) {
            for (type in PrayerType.entries) {
                for (isPre in listOf(false, true)) {
                    val pi = PendingIntent.getBroadcast(
                        context,
                        requestCodeFor(type, dayOffset, isPre),
                        Intent(context, AdhanAlarmReceiver::class.java),
                        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                    )
                    if (pi != null) {
                        alarmManager.cancel(pi)
                        pi.cancel()
                    }
                }
            }
        }
        for (dayOffset in 0..1) {
            for (kind in RamadanAlertKind.entries) {
                val pi = PendingIntent.getBroadcast(
                    context,
                    ramadanRequestCodeFor(kind, dayOffset),
                    Intent(context, RamadanAlertReceiver::class.java).apply {
                        action = RamadanAlertReceiver.ACTION_RAMADAN_ALERT
                    },
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pi != null) {
                    alarmManager.cancel(pi)
                    pi.cancel()
                }
            }
        }
        for (dayOffset in 0..1) {
            val pi = PendingIntent.getBroadcast(
                context,
                fajrWakeupRequestCodeFor(dayOffset),
                Intent(context, AdhanAlarmReceiver::class.java).apply {
                    action = ACTION_FAJR_WAKEUP_REMINDER
                },
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
    }

    private fun requestCodeFor(type: PrayerType, dayOffset: Int, isPre: Boolean): Int {
        return 1000 + dayOffset * 100 + type.ordinal * 2 + (if (isPre) 1 else 0)
    }

    private fun ramadanRequestCodeFor(kind: RamadanAlertKind, dayOffset: Int): Int {
        return 7000 + dayOffset * 10 + kind.ordinal
    }

    private fun fajrWakeupRequestCodeFor(dayOffset: Int): Int {
        return 8000 + dayOffset
    }
}
