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
import com.example.domain.PrayerTimesCalculator
import com.example.service.RamadanAlertKind
import com.example.service.RamadanVoiceHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.TimeZone

class RamadanAlertReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        NotificationChannels.createAll(context)

        val evalMillis = intent.getLongExtra(EXTRA_REFERENCE_TIME_MILLIS, -1L)
            .let { if (it > 0L) it else System.currentTimeMillis() }
        val timeZoneId = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_TIME_ZONE_ID)
            ?.takeIf { it.isNotBlank() }
            ?: TimeZone.getDefault().id

        // Enforce Ramadan-only execution strictly
        if (!PrayerTimesCalculator.isRamadan(referenceTimeMillis = evalMillis, timeZoneId = timeZoneId)) {
            return
        }

        val kind = RamadanAlertKind.fromId(intent.getStringExtra(PrayerAlarmScheduler.EXTRA_RAMADAN_KIND))
        val phrase = RamadanVoiceHelper.buildEgyptianPhrase(kind)
        val voiceStarted = RamadanVoiceHelper.startEgyptianRamadanVoiceService(context, kind)

        postRamadanNotification(
            context = context,
            kind = kind,
            body = phrase,
            silent = voiceStarted
        )

        val pendingResult: PendingResult? = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val snapshot = PreferencesRepository(context.applicationContext).getSnapshot()
                PrayerAlarmScheduler.scheduleUpcomingAlarms(context.applicationContext, snapshot)
            } finally {
                pendingResult?.finish()
            }
        }
    }

    private fun postRamadanNotification(
        context: Context,
        kind: RamadanAlertKind,
        body: String,
        silent: Boolean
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
            .setContentTitle("${kind.arabicTitle} • رمضان")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSilent(silent)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .build()

        NotificationManagerCompat.from(context).notify(kind.notificationId, notification)
    }

    companion object {
        const val ACTION_RAMADAN_ALERT = "com.example.action.RAMADAN_ALERT"
        const val EXTRA_REFERENCE_TIME_MILLIS = "extra_reference_time_millis"
    }
}
