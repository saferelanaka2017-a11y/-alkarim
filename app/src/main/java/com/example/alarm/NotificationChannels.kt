package com.example.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import com.example.R

object NotificationChannels {
    const val ADHAN_ALERTS_CHANNEL_ID = "miqat_adhan_alerts_v3"
    private const val LEGACY_ADHAN_ALERTS_CHANNEL_ID = "miqat_adhan_alerts"
    private const val LEGACY_ADHAN_ALERTS_V2_CHANNEL_ID = "miqat_adhan_alerts_v2"
    const val ADHAN_PLAYBACK_CHANNEL_ID = "miqat_adhan_playback"
    const val DHIKR_REMINDERS_CHANNEL_ID = "miqat_dhikr_reminders_sound_v3"
    const val DHIKR_SALAWAT_CHANNEL_ID = "miqat_dhikr_salawat_v3"
    const val DHIKR_CHIME_CHANNEL_ID = "miqat_dhikr_chime_v4"
    const val DHIKR_REMINDERS_SILENT_CHANNEL_ID = "miqat_dhikr_reminders_silent"
    const val APP_UPDATES_CHANNEL_ID = "miqat_app_updates"

    fun createAll(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            runCatching { manager.deleteNotificationChannel(LEGACY_ADHAN_ALERTS_CHANNEL_ID) }
            runCatching { manager.deleteNotificationChannel(LEGACY_ADHAN_ALERTS_V2_CHANNEL_ID) }
            runCatching { manager.deleteNotificationChannel("miqat_dhikr_reminders_sound") }
            runCatching { manager.deleteNotificationChannel("miqat_dhikr_reminders_sound_v2") }
            runCatching { manager.deleteNotificationChannel("miqat_dhikr_salawat_v2") }
            runCatching { manager.deleteNotificationChannel("miqat_dhikr_chime_v2") }
            runCatching { manager.deleteNotificationChannel("miqat_dhikr_chime_v3") }

            val alertsChannel = NotificationChannel(
                ADHAN_ALERTS_CHANNEL_ID,
                context.getString(R.string.notif_channel_adhan_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_adhan_desc)
                enableVibration(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
                // Audio alerts are played exclusively by AdhanPlaybackService / DhikrVoiceService (no device alarm music)
                setSound(null, null)
            }

            val playbackChannel = NotificationChannel(
                ADHAN_PLAYBACK_CHANNEL_ID,
                context.getString(R.string.notif_channel_playback_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notif_channel_playback_desc)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setSound(null, null)
            }

            val salawatUri = Uri.parse("android.resource://${context.packageName}/${R.raw.salawat_default_voice}")
            val speechAlarmAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()

            val dhikrSoundChannel = NotificationChannel(
                DHIKR_REMINDERS_CHANNEL_ID,
                context.getString(R.string.notif_channel_dhikr_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_dhikr_desc)
                enableVibration(true)
                setSound(salawatUri, speechAlarmAttributes)
            }

            val dhikrSalawatChannel = NotificationChannel(
                DHIKR_SALAWAT_CHANNEL_ID,
                "مؤقت الذكر — الصلاة على النبي بصوت مدمج",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_dhikr_desc)
                enableVibration(true)
                setSound(salawatUri, speechAlarmAttributes)
            }

            val dhikrChimeChannel = NotificationChannel(
                DHIKR_CHIME_CHANNEL_ID,
                "مؤقت الذكر — تنبيه صوتي بالذكر (بدون موسيقى)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_dhikr_desc)
                enableVibration(true)
                setSound(salawatUri, speechAlarmAttributes)
            }

            val dhikrSilentChannel = NotificationChannel(
                DHIKR_REMINDERS_SILENT_CHANNEL_ID,
                "${context.getString(R.string.notif_channel_dhikr_name)} (إشعار مرئي)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_dhikr_desc)
                setSound(null, null)
                enableVibration(true)
            }

            val updatesChannel = NotificationChannel(
                APP_UPDATES_CHANNEL_ID,
                context.getString(R.string.notif_channel_updates_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_updates_desc)
                enableVibration(true)
            }

            manager.createNotificationChannel(alertsChannel)
            manager.createNotificationChannel(playbackChannel)
            manager.createNotificationChannel(dhikrSoundChannel)
            manager.createNotificationChannel(dhikrSalawatChannel)
            manager.createNotificationChannel(dhikrChimeChannel)
            manager.createNotificationChannel(dhikrSilentChannel)
            manager.createNotificationChannel(updatesChannel)
        }
    }
}
