package com.example.worker

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.alarm.NotificationChannels
import com.example.alarm.PrayerAlarmScheduler
import com.example.data.local.PreferencesRepository
import com.example.data.model.PrayerTimingSource
import com.example.data.remote.OnlinePrayerTimesService
import com.example.data.remote.OnlineSyncResult
import com.example.widget.MiqatWidgetUpdater

object PrayerNotificationTracker {
    private const val PREFS_NAME = "miqat_prayer_delivery_tracker"
    private const val DEDUP_WINDOW_MS = 10 * 60_000L

    fun deliveryKey(dateKey: String, prayerId: String, isPreReminder: Boolean): String =
        "${dateKey}_${prayerId}_${if (isPreReminder) "pre" else "main"}"

    fun fajrWakeupDeliveryKey(dateKey: String): String =
        "${dateKey}_fajr_wakeup_30"

    fun markDelivered(context: Context, key: String, nowMillis: Long = System.currentTimeMillis()) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(key, nowMillis)
            .apply()
    }

    fun wasDeliveredRecently(
        context: Context,
        key: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val lastMillis = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(key, 0L)
        return lastMillis > 0L && (nowMillis - lastMillis) in 0L..DEDUP_WINDOW_MS
    }
}

class PrayerNotificationWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        NotificationChannels.createAll(applicationContext)

        val dateKey = inputData.getString(KEY_DATE_KEY) ?: ""
        val prayerId = inputData.getString(KEY_PRAYER_ID) ?: "fajr"
        val prayerName = inputData.getString(KEY_PRAYER_NAME) ?: "الصلاة"
        val formattedTime = inputData.getString(KEY_FORMATTED_TIME) ?: ""
        val cityName = inputData.getString(KEY_CITY_NAME) ?: ""
        val isPreReminder = inputData.getBoolean(KEY_IS_PRE_REMINDER, false)
        val preMinutes = inputData.getInt(KEY_PRE_MINUTES, 10)
        val preVoiceEnabled = inputData.getBoolean(KEY_PRE_VOICE_ENABLED, true)
        val preSoundPackRaw = inputData.getString(KEY_PRE_SOUND_PACK)
        val preSoundPack = if (preSoundPackRaw.isNullOrBlank()) {
            com.example.service.PrePrayerSoundPack.CLASSIC_VOICE
        } else {
            com.example.service.PrePrayerSoundPack.fromId(preSoundPackRaw)
        }
        val triggerMillis = inputData.getLong(KEY_TRIGGER_MILLIS, 0L)
        val prayerTriggerMillis = inputData.getLong(KEY_PRAYER_TRIGGER_MILLIS, triggerMillis.takeIf { it > 0L } ?: System.currentTimeMillis())
        val timeZoneId = inputData.getString(KEY_TIME_ZONE_ID) ?: java.util.TimeZone.getDefault().id
        val isTest = inputData.getBoolean(KEY_IS_TEST, false)
        val isFajrWakeup = inputData.getBoolean(KEY_IS_FAJR_WAKEUP, false)

        val now = System.currentTimeMillis()
        if (!isTest && triggerMillis > 0L && (now - triggerMillis) > MAX_STALE_WINDOW_MS) {
            // Too stale (e.g., device was powered off for hours); reschedule fresh upcoming work instead
            val snapshot = PreferencesRepository(applicationContext).getSnapshot()
            PrayerWorkScheduler.scheduleAllUpcomingPrayerWork(applicationContext, snapshot)
            return Result.success()
        }

        if (isFajrWakeup) {
            val wakeupKey = PrayerNotificationTracker.fajrWakeupDeliveryKey(dateKey)
            if (!isTest && dateKey.isNotEmpty() && PrayerNotificationTracker.wasDeliveredRecently(applicationContext, wakeupKey, now)) {
                return Result.success()
            }
            com.example.alarm.FajrWakeupNotificationHelper.showNotification(
                context = applicationContext,
                fajrFormattedTime = formattedTime,
                cityName = cityName,
                isTest = isTest
            )
            if (!isTest && dateKey.isNotEmpty()) {
                PrayerNotificationTracker.markDelivered(applicationContext, wakeupKey, now)
                val snapshot = PreferencesRepository(applicationContext).getSnapshot()
                PrayerWorkScheduler.scheduleAllUpcomingPrayerWork(applicationContext, snapshot)
                MiqatWidgetUpdater.updateAll(applicationContext)
            }
            return Result.success()
        }

        val key = PrayerNotificationTracker.deliveryKey(dateKey, prayerId, isPreReminder)
        if (!isTest && dateKey.isNotEmpty() && PrayerNotificationTracker.wasDeliveredRecently(applicationContext, key, now)) {
            return Result.success()
        }

        val effectivePrayerName = if (isPreReminder) {
            com.example.service.PrePrayerVoiceHelper.effectivePrayerDisplayName(
                prayerId = prayerId,
                prayerName = prayerName,
                triggerTimeMillis = prayerTriggerMillis,
                timeZoneId = timeZoneId
            )
        } else {
            prayerName
        }

        val (title, body) = buildNotificationContent(
            prayerName = effectivePrayerName,
            formattedTime = formattedTime,
            cityName = cityName,
            isPreReminder = isPreReminder,
            preMinutes = preMinutes,
            isTest = isTest
        )

        var triggeredVoiceOrAdhanService = false
        if (isPreReminder && !isTest && preVoiceEnabled) {
            triggeredVoiceOrAdhanService = com.example.service.PrePrayerVoiceHelper.startEgyptianPrePrayerVoiceService(
                context = applicationContext,
                prayerName = effectivePrayerName,
                preMinutes = preMinutes,
                prayerId = prayerId,
                triggerTimeMillis = prayerTriggerMillis,
                timeZoneId = timeZoneId,
                soundPack = preSoundPack
            )
        } else if (!isPreReminder && !isTest) {
            val snapshot = PreferencesRepository(applicationContext).getSnapshot()
            val prayerType = com.example.data.model.PrayerType.entries.firstOrNull { it.id == prayerId }
            val alertMode = prayerType?.let { snapshot.alertConfigs[it]?.mode }
            if (alertMode == com.example.data.model.PrayerAlertMode.FULL_ADHAN ||
                alertMode == com.example.data.model.PrayerAlertMode.SHORT_TAKBIR
            ) {
                com.example.service.AdhanWakeLockHelper.wakeScreenForAdhan(applicationContext)
                val muezzinId = snapshot.effectiveMuezzinId(prayerType)
                val serviceIntent = Intent(applicationContext, com.example.service.AdhanPlaybackService::class.java).apply {
                    action = com.example.service.AdhanPlaybackService.ACTION_START_ADHAN
                    putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, prayerName)
                    putExtra(PrayerAlarmScheduler.EXTRA_MUEZZIN_ID, muezzinId)
                    putExtra(
                        com.example.service.AdhanPlaybackService.EXTRA_SHORT_MODE,
                        alertMode == com.example.data.model.PrayerAlertMode.SHORT_TAKBIR
                    )
                }
                triggeredVoiceOrAdhanService = runCatching {
                    ContextCompat.startForegroundService(applicationContext, serviceIntent)
                    true
                }.getOrDefault(false)
            }
        }

        showPrayerNotification(
            context = applicationContext,
            title = title,
            body = body,
            notifId = computeNotificationId(prayerId, isPreReminder, isTest),
            launchAdhanScreen = !isPreReminder && !isTest,
            useFullScreenIntent = !isPreReminder && !isTest && !triggeredVoiceOrAdhanService,
            prayerName = prayerName,
            silent = triggeredVoiceOrAdhanService
        )

        if (!isTest && dateKey.isNotEmpty()) {
            PrayerNotificationTracker.markDelivered(applicationContext, key, now)
            val snapshot = PreferencesRepository(applicationContext).getSnapshot()
            PrayerWorkScheduler.scheduleAllUpcomingPrayerWork(applicationContext, snapshot)
            MiqatWidgetUpdater.updateAll(applicationContext)
        }

        return Result.success()
    }

    private fun buildNotificationContent(
        prayerName: String,
        formattedTime: String,
        cityName: String,
        isPreReminder: Boolean,
        preMinutes: Int,
        isTest: Boolean
    ): Pair<String, String> {
        val cityPart = if (cityName.isNotBlank()) " — $cityName" else ""
        val timePart = if (formattedTime.isNotBlank()) " ($formattedTime)" else ""
        return when {
            isTest -> {
                "تنبيه صلاة $prayerName — اختبار الخلفية" to
                    "خدمة WorkManager تعمل بنجاح وجاهزة للتنبيه في وقت كل صلاة$cityPart$timePart"
            }
            isPreReminder -> {
                val egyptianReminder = com.example.service.PrePrayerVoiceHelper.buildEgyptianReminderPhrase(
                    prayerName = prayerName,
                    preMinutes = preMinutes
                )
                "اقتربت صلاة $prayerName$cityPart" to "$egyptianReminder$timePart"
            }
            else -> {
                "حان الآن موعد صلاة $prayerName$timePart" to
                    "حيّ على الصلاة، حيّ على الفلاح$cityPart"
            }
        }
    }

    private fun showPrayerNotification(
        context: Context,
        title: String,
        body: String,
        notifId: Int,
        launchAdhanScreen: Boolean = false,
        useFullScreenIntent: Boolean = false,
        prayerName: String = "الصلاة",
        silent: Boolean = false
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val targetIntent = if (launchAdhanScreen) {
            Intent(context, com.example.AdhanAlertActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NO_USER_ACTION
                )
                putExtra(com.example.AdhanAlertActivity.EXTRA_ADHAN_TRIGGERED, true)
                putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, prayerName)
                putExtra(com.example.AdhanAlertActivity.EXTRA_MUEZZIN_NAME, "")
            }
        } else {
            Intent(context, MainActivity::class.java)
        }

        val tapIntent = PendingIntent.getActivity(
            context,
            notifId,
            targetIntent,
            PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, NotificationChannels.ADHAN_ALERTS_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (useFullScreenIntent) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (launchAdhanScreen) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setSilent(silent)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)

        if (useFullScreenIntent) {
            builder.setFullScreenIntent(tapIntent, true)
        }

        NotificationManagerCompat.from(context).notify(notifId, builder.build())
    }

    private fun computeNotificationId(prayerId: String, isPreReminder: Boolean, isTest: Boolean): Int {
        if (isTest) return 3999
        val base = 3100 + (prayerId.hashCode() and 0xFF)
        return if (isPreReminder) base + 500 else base
    }

    companion object {
        const val KEY_DATE_KEY = "key_date_key"
        const val KEY_PRAYER_ID = "key_prayer_id"
        const val KEY_PRAYER_NAME = "key_prayer_name"
        const val KEY_FORMATTED_TIME = "key_formatted_time"
        const val KEY_CITY_NAME = "key_city_name"
        const val KEY_IS_PRE_REMINDER = "key_is_pre_reminder"
        const val KEY_PRE_MINUTES = "key_pre_minutes"
        const val KEY_PRE_VOICE_ENABLED = "key_pre_voice_enabled"
        const val KEY_PRE_SOUND_PACK = "key_pre_sound_pack"
        const val KEY_TRIGGER_MILLIS = "key_trigger_millis"
        const val KEY_PRAYER_TRIGGER_MILLIS = "key_prayer_trigger_millis"
        const val KEY_TIME_ZONE_ID = "key_time_zone_id"
        const val KEY_IS_TEST = "key_is_test"
        const val KEY_IS_FAJR_WAKEUP = "key_is_fajr_wakeup"

        private const val MAX_STALE_WINDOW_MS = 25 * 60_000L
    }
}

class DailyPrayerRescheduleWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefsRepo = PreferencesRepository(applicationContext)
        var snapshot = prefsRepo.getSnapshot()

        if (snapshot.timingSource == PrayerTimingSource.ONLINE_ALADHAN) {
            val onlineResult = OnlinePrayerTimesService().fetchTimingsByCoordinates(
                location = snapshot.location,
                method = snapshot.calculationMethod,
                juristic = snapshot.juristicMethod
            )
            if (onlineResult is OnlineSyncResult.Success) {
                prefsRepo.saveOnlineCache(onlineResult.cache)
                snapshot = prefsRepo.getSnapshot()
            }
        }

        PrayerAlarmScheduler.scheduleUpcomingAlarms(
            context = applicationContext,
            prefs = snapshot,
            scheduleWorkManager = false
        )
        PrayerWorkScheduler.scheduleAllUpcomingPrayerWork(
            context = applicationContext,
            prefs = snapshot,
            schedulePeriodicKeeper = false
        )
        MiqatWidgetUpdater.updateAll(applicationContext)
        return Result.success()
    }
}
