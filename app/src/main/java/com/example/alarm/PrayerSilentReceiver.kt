package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AutoSilentMode

class PrayerSilentReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_ENTER_SILENT -> {
                val mode = AutoSilentMode.fromId(intent.getStringExtra(EXTRA_SILENT_MODE))
                val restoreAtMillis = intent.getLongExtra(
                    EXTRA_RESTORE_AT_MILLIS,
                    System.currentTimeMillis() + 20 * 60_000L
                )
                PrayerSilentController.enterPrayerSilentMode(
                    context = context,
                    mode = mode,
                    restoreAtMillis = restoreAtMillis
                )
            }
            ACTION_EXIT_SILENT -> {
                PrayerSilentController.restorePreviousRingerMode(context)
            }
        }
    }

    companion object {
        const val ACTION_ENTER_SILENT = "com.example.action.PRAYER_ENTER_SILENT"
        const val ACTION_EXIT_SILENT = "com.example.action.PRAYER_EXIT_SILENT"
        const val EXTRA_PRAYER_NAME = "extra_silent_prayer_name"
        const val EXTRA_SILENT_MODE = "extra_silent_mode"
        const val EXTRA_RESTORE_AT_MILLIS = "extra_restore_at_millis"
    }
}
