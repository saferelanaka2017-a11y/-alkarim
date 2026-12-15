package com.example.alarm

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Helper responsible for posting the optional 30-minute pre-Fajr wake-up notification
 * with high priority and alarm-channel sound/vibration so it helps wake the user up.
 */
object FajrWakeupNotificationHelper {

    const val NOTIFICATION_ID = 2030
    const val PRE_FAJR_WAKEUP_MINUTES = 30

    fun showNotification(
        context: Context,
        fajrFormattedTime: String = "",
        cityName: String = "",
        isTest: Boolean = false
    ) {
        NotificationChannels.createAll(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val title = if (isTest) {
            "تجربة: استيقاظ لصلاة الفجر • بعد $PRE_FAJR_WAKEUP_MINUTES دقيقة"
        } else {
            "استيقاظ لصلاة الفجر • بعد $PRE_FAJR_WAKEUP_MINUTES دقيقة"
        }

        val timeSuffix = if (fajrFormattedTime.isNotBlank()) " ($fajrFormattedTime)" else ""
        val citySuffix = if (cityName.isNotBlank()) " — $cityName" else ""
        val body = "الصلاة خير من النوم — بقي $PRE_FAJR_WAKEUP_MINUTES دقيقة على أذان الفجر$timeSuffix$citySuffix. حان وقت الاستيقاظ والوضوء والاستعداد لصلاة الفجر."

        val tapIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, NotificationChannels.ADHAN_ALERTS_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setSilent(false)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    fun formatWakeupClockLabel(
        fajrTriggerMillis: Long,
        timeZoneId: String,
        use24HourFormat: Boolean
    ): String {
        val wakeupMillis = fajrTriggerMillis - PRE_FAJR_WAKEUP_MINUTES * 60_000L
        val tz = TimeZone.getTimeZone(timeZoneId)
        val pattern = if (use24HourFormat) "HH:mm" else "hh:mm a"
        val formatter = SimpleDateFormat(pattern, Locale.US).apply {
            timeZone = tz
        }
        val formatted = formatter.format(Date(wakeupMillis))
        return if (use24HourFormat) {
            formatted
        } else {
            formatted.replace("AM", "ص").replace("PM", "م")
        }
    }
}
