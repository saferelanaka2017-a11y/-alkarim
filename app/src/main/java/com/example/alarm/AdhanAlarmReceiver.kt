package com.example.alarm

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.PreferencesRepository
import com.example.data.model.PrayerAlertMode
import com.example.service.AdhanPlaybackService
import com.example.service.AdhanWakeLockHelper
import com.example.widget.MiqatWidgetUpdater
import com.example.worker.PrayerNotificationTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AdhanAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        NotificationChannels.createAll(context)

        val dateKey = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_DATE_KEY) ?: ""
        val prayerId = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_ID) ?: ""
        val prayerName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: "الصلاة"
        val isFajrWakeup = intent.action == PrayerAlarmScheduler.ACTION_FAJR_WAKEUP_REMINDER ||
            intent.getBooleanExtra(PrayerAlarmScheduler.EXTRA_IS_FAJR_WAKEUP, false)

        if (isFajrWakeup) {
            if (dateKey.isNotEmpty()) {
                PrayerNotificationTracker.markDelivered(
                    context,
                    PrayerNotificationTracker.fajrWakeupDeliveryKey(dateKey)
                )
            }
            val formattedTime = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_FORMATTED_TIME) ?: ""
            val cityName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_CITY_NAME) ?: ""
            FajrWakeupNotificationHelper.showNotification(
                context = context,
                fajrFormattedTime = formattedTime,
                cityName = cityName
            )
            val pendingResult: PendingResult? = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val snapshot = PreferencesRepository(context.applicationContext).getSnapshot()
                    PrayerAlarmScheduler.scheduleUpcomingAlarms(context.applicationContext, snapshot)
                    MiqatWidgetUpdater.updateAll(context.applicationContext)
                } finally {
                    pendingResult?.finish()
                }
            }
            return
        }

        val alertModeId = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_ALERT_MODE) ?: PrayerAlertMode.SILENT_NOTIFICATION.id
        val isPreReminder = intent.getBooleanExtra(PrayerAlarmScheduler.EXTRA_IS_PRE_REMINDER, false)
        val preMinutes = intent.getIntExtra(PrayerAlarmScheduler.EXTRA_PRE_MINUTES, 10)
        val defaultMuezzinForPrayer = if (prayerId == com.example.data.model.PrayerType.FAJR.id) {
            com.example.data.model.MuezzinCatalog.DEFAULT_FAJR_ADHAN_ID
        } else {
            com.example.data.model.MuezzinCatalog.DEFAULT_ADHAN_ID
        }
        val muezzinId = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_MUEZZIN_ID) ?: defaultMuezzinForPrayer

        val mode = PrayerAlertMode.entries.firstOrNull { it.id == alertModeId } ?: PrayerAlertMode.SILENT_NOTIFICATION
        if (dateKey.isNotEmpty() && prayerId.isNotEmpty() && mode != PrayerAlertMode.OFF) {
            PrayerNotificationTracker.markDelivered(
                context,
                PrayerNotificationTracker.deliveryKey(dateKey, prayerId, isPreReminder)
            )
        }

        if (isPreReminder) {
            val preVoiceEnabled = intent.getBooleanExtra(PrayerAlarmScheduler.EXTRA_PRE_VOICE_ENABLED, true)
            val timeZoneId = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_TIME_ZONE_ID)
                ?: java.util.TimeZone.getDefault().id
            val prayerTriggerMillis = intent.getLongExtra(
                PrayerAlarmScheduler.EXTRA_PRAYER_TRIGGER_MILLIS,
                System.currentTimeMillis()
            )
            val effectivePrayerName = com.example.service.PrePrayerVoiceHelper.effectivePrayerDisplayName(
                prayerId = prayerId,
                prayerName = prayerName,
                triggerTimeMillis = prayerTriggerMillis,
                timeZoneId = timeZoneId
            )
            val egyptianPhrase = com.example.service.PrePrayerVoiceHelper.buildEgyptianReminderPhrase(
                effectivePrayerName,
                preMinutes
            )
            val soundPackRaw = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRE_SOUND_PACK)
            val soundPack = if (soundPackRaw.isNullOrBlank()) {
                com.example.service.PrePrayerSoundPack.CLASSIC_VOICE
            } else {
                com.example.service.PrePrayerSoundPack.fromId(soundPackRaw)
            }
            val voiceStarted = if (preVoiceEnabled) {
                com.example.service.PrePrayerVoiceHelper.startEgyptianPrePrayerVoiceService(
                    context = context,
                    prayerName = effectivePrayerName,
                    preMinutes = preMinutes,
                    prayerId = prayerId,
                    triggerTimeMillis = prayerTriggerMillis,
                    timeZoneId = timeZoneId,
                    soundPack = soundPack
                )
            } else {
                false
            }
            postSimpleNotification(
                context = context,
                title = "اقتربت صلاة $effectivePrayerName",
                body = egyptianPhrase,
                notifId = 2001,
                silent = voiceStarted
            )
        } else {
            when (mode) {
                PrayerAlertMode.FULL_ADHAN, PrayerAlertMode.SHORT_TAKBIR -> {
                    AdhanWakeLockHelper.wakeScreenForAdhan(context)
                    val serviceIntent = Intent(context, AdhanPlaybackService::class.java).apply {
                        action = AdhanPlaybackService.ACTION_START_ADHAN
                        putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, prayerName)
                        putExtra(PrayerAlarmScheduler.EXTRA_MUEZZIN_ID, muezzinId)
                        putExtra(AdhanPlaybackService.EXTRA_SHORT_MODE, mode == PrayerAlertMode.SHORT_TAKBIR)
                    }
                    val fgsStarted = runCatching {
                        ContextCompat.startForegroundService(context, serviceIntent)
                        true
                    }.getOrDefault(false)
                    if (!fgsStarted) {
                        postAdhanFullScreenFallbackNotification(
                            context = context,
                            prayerName = prayerName,
                            muezzinId = muezzinId
                        )
                    }
                }
                PrayerAlertMode.SILENT_NOTIFICATION -> {
                    postSimpleNotification(
                        context = context,
                        title = "حان الآن موعد صلاة $prayerName",
                        body = "حيّ على الصلاة، حيّ على الفلاح",
                        notifId = 2002
                    )
                }
                PrayerAlertMode.OFF -> Unit
            }
        }

        // Reschedule upcoming prayers and refresh Home/Lock Screen widget asynchronously
        val pendingResult: PendingResult? = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val snapshot = PreferencesRepository(context.applicationContext).getSnapshot()
                PrayerAlarmScheduler.scheduleUpcomingAlarms(context.applicationContext, snapshot)
                MiqatWidgetUpdater.updateAll(context.applicationContext)
            } finally {
                pendingResult?.finish()
            }
        }
    }

    private fun postAdhanFullScreenFallbackNotification(
        context: Context,
        prayerName: String,
        muezzinId: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        AdhanWakeLockHelper.wakeScreenForAdhan(context)
        val alertIntent = Intent(context, com.example.AdhanAlertActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION
            )
            putExtra(com.example.AdhanAlertActivity.EXTRA_ADHAN_TRIGGERED, true)
            putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, prayerName)
            putExtra(com.example.AdhanAlertActivity.EXTRA_MUEZZIN_NAME, "")
            putExtra(PrayerAlarmScheduler.EXTRA_MUEZZIN_ID, muezzinId)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            3005,
            alertIntent,
            PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { NotificationManagerCompat.from(context).cancel(AdhanPlaybackService.NOTIFICATION_ID) }
        runCatching { context.startActivity(alertIntent) }

        val notification = NotificationCompat.Builder(context, NotificationChannels.ADHAN_ALERTS_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("حان الآن موعد صلاة $prayerName")
            .setContentText("اللَّهُ أَكْبَرُ — اضغط لعرض شاشة الأذان")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setAutoCancel(true)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .build()

        NotificationManagerCompat.from(context).notify(AdhanPlaybackService.NOTIFICATION_ID, notification)
    }

    private fun postSimpleNotification(
        context: Context,
        title: String,
        body: String,
        notifId: Int,
        silent: Boolean = false
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val tapIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, NotificationChannels.ADHAN_ALERTS_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSilent(silent)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notifId, notification)
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val pendingResult: PendingResult? = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    PrayerSilentController.restoreIfExpired(context.applicationContext)
                    val repo = PreferencesRepository(context.applicationContext)
                    val snapshot = repo.getSnapshot()
                    PrayerAlarmScheduler.scheduleUpcomingAlarms(context.applicationContext, snapshot)
                    val nextDhikr = DhikrReminderScheduler.scheduleAll(context.applicationContext, snapshot.dhikrTimer)
                    repo.updateNextDhikrTriggerMillis(nextDhikr)
                    MiqatWidgetUpdater.updateAll(context.applicationContext)
                } finally {
                    pendingResult?.finish()
                }
            }
        }
    }
}
