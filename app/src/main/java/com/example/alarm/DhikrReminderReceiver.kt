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
import com.example.service.DhikrVoiceProfile
import com.example.service.DhikrVoiceService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object DhikrDeliveryTracker {
    private const val PREFS_NAME = "alkarim_dhikr_delivery_tracker"
    private const val DEDUP_WINDOW_MS = 90_000L

    fun markDelivered(context: Context, kind: String, nowMillis: Long = System.currentTimeMillis()) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong("last_$kind", nowMillis)
            .apply()
    }

    fun wasDeliveredRecently(
        context: Context,
        kind: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val lastMillis = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong("last_$kind", 0L)
        return lastMillis > 0L && (nowMillis - lastMillis) in 0L..DEDUP_WINDOW_MS
    }
}

class DhikrReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        NotificationChannels.createAll(context)

        val kind = intent.getStringExtra(DhikrReminderScheduler.EXTRA_REMINDER_KIND)
            ?: DhikrReminderScheduler.KIND_PERIODIC
        val phrase = intent.getStringExtra(DhikrReminderScheduler.EXTRA_DHIKR_PHRASE)
            ?: "اللهم صلِّ على سيدنا محمد"
        val soundEnabled = intent.getBooleanExtra(DhikrReminderScheduler.EXTRA_SOUND_ENABLED, true)
        val voiceEnabled = intent.getBooleanExtra(DhikrReminderScheduler.EXTRA_VOICE_ENABLED, true)
        val voiceProfileId = intent.getStringExtra(DhikrReminderScheduler.EXTRA_VOICE_PROFILE)
            ?: DhikrVoiceProfile.BUILTIN_SALAWAT.id
        val customVoicePath = intent.getStringExtra(DhikrReminderScheduler.EXTRA_CUSTOM_VOICE_PATH).orEmpty()

        val now = System.currentTimeMillis()
        if (DhikrDeliveryTracker.wasDeliveredRecently(context, kind, now)) {
            return
        }
        DhikrDeliveryTracker.markDelivered(context, kind, now)

        val wantsVoice = soundEnabled && voiceEnabled
        val voiceServiceStarted = if (wantsVoice) {
            startVoiceService(context, phrase, customVoicePath, voiceProfileId)
        } else {
            false
        }
        val useSalawatChannel = phrase.contains("اللهم صل") ||
            voiceProfileId == DhikrVoiceProfile.BUILTIN_SALAWAT.id

        // If background foreground-service start is restricted on Android 12–15,
        // automatically play sound via the high-importance Salawat/Chime notification channel.
        showDhikrNotification(
            context = context,
            kind = kind,
            phrase = phrase,
            soundEnabled = soundEnabled && !voiceServiceStarted,
            useSalawatChannel = useSalawatChannel
        )

        val pendingResult: PendingResult? = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = PreferencesRepository(context.applicationContext)
                val settings = repo.getSnapshot().dhikrTimer
                val nextTrigger = DhikrReminderScheduler.scheduleAll(context.applicationContext, settings)
                repo.updateNextDhikrTriggerMillis(nextTrigger)
            } finally {
                pendingResult?.finish()
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_DHIKR_FROM_NOTIFICATION = "extra_open_dhikr_from_notification"

        fun showDhikrNotification(
            context: Context,
            kind: String,
            phrase: String,
            soundEnabled: Boolean,
            useSalawatChannel: Boolean = phrase.contains("اللهم صل")
        ) {
            NotificationChannels.createAll(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            val channelId = when {
                !soundEnabled -> NotificationChannels.DHIKR_REMINDERS_SILENT_CHANNEL_ID
                useSalawatChannel -> NotificationChannels.DHIKR_SALAWAT_CHANNEL_ID
                else -> NotificationChannels.DHIKR_CHIME_CHANNEL_ID
            }

            val title = when (kind) {
                DhikrReminderScheduler.KIND_MORNING -> "أذكار الصباح • alkarim"
                DhikrReminderScheduler.KIND_EVENING -> "أذكار المساء • alkarim"
                else -> "تذكير بالذكر • alkarim"
            }

            val notifId = when (kind) {
                DhikrReminderScheduler.KIND_MORNING -> 4202
                DhikrReminderScheduler.KIND_EVENING -> 4203
                else -> 4201
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_DHIKR_FROM_NOTIFICATION, true)
                putExtra(DhikrReminderScheduler.EXTRA_REMINDER_KIND, kind)
                putExtra(DhikrReminderScheduler.EXTRA_DHIKR_PHRASE, phrase)
            }
            val tapIntent = PendingIntent.getActivity(
                context,
                notifId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(phrase)
                .setStyle(NotificationCompat.BigTextStyle().bigText(phrase))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(tapIntent)
                .build()

            NotificationManagerCompat.from(context).notify(notifId, notification)
        }

        fun startVoiceService(
            context: Context,
            phrase: String,
            customVoicePath: String = "",
            voiceProfileId: String = DhikrVoiceProfile.BUILTIN_SALAWAT.id
        ): Boolean {
            return runCatching {
                val serviceIntent = Intent(context, DhikrVoiceService::class.java).apply {
                    action = DhikrVoiceService.ACTION_SPEAK_DHIKR
                    putExtra(DhikrVoiceService.EXTRA_VOICE_PHRASE, phrase)
                    putExtra(DhikrVoiceService.EXTRA_CUSTOM_VOICE_PATH, customVoicePath)
                    putExtra(DhikrVoiceService.EXTRA_VOICE_PROFILE, voiceProfileId)
                }
                ContextCompat.startForegroundService(context, serviceIntent)
                true
            }.getOrDefault(false)
        }
    }
}
