package com.example.service

import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.Context
import android.os.PowerManager

/**
 * Coordinates CPU and display wakeup handoff when an Adhan alarm triggers
 * while the device is locked or in deep sleep.
 */
object AdhanWakeLockHelper {

    private const val CPU_TAG = "alkarim:adhan_cpu_handoff"
    private const val SCREEN_TAG = "alkarim:adhan_screen_wake"
    private const val PLAYBACK_TAG = "alkarim:adhan_playback_cpu"

    private val lock = Any()
    private var handoffCpuLock: PowerManager.WakeLock? = null
    private var handoffScreenLock: PowerManager.WakeLock? = null

    @SuppressLint("WakelockTimeout")
    @Suppress("DEPRECATION")
    fun wakeScreenForAdhan(context: Context, timeoutMs: Long = 15_000L) {
        val powerManager = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return

        synchronized(lock) {
            runCatching {
                if (handoffCpuLock?.isHeld == true) {
                    handoffCpuLock?.release()
                }
                handoffCpuLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, CPU_TAG).apply {
                    setReferenceCounted(false)
                    acquire(timeoutMs)
                }
            }

            runCatching {
                if (handoffScreenLock?.isHeld == true) {
                    handoffScreenLock?.release()
                }
                handoffScreenLock = powerManager.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                        PowerManager.ACQUIRE_CAUSES_WAKEUP or
                        PowerManager.ON_AFTER_RELEASE,
                    SCREEN_TAG
                ).apply {
                    setReferenceCounted(false)
                    acquire(timeoutMs)
                }
            }
        }
    }

    fun acquirePlaybackCpuLock(context: Context, maxDurationMs: Long = 10 * 60_000L): PowerManager.WakeLock? {
        val powerManager = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return null
        return runCatching {
            powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, PLAYBACK_TAG).apply {
                setReferenceCounted(false)
                acquire(maxDurationMs)
            }
        }.getOrNull()
    }

    fun releaseWakeLock(wakeLock: PowerManager.WakeLock?) {
        if (wakeLock == null) return
        runCatching {
            if (wakeLock.isHeld) {
                wakeLock.release()
            }
        }
    }

    fun isScreenOffOrLocked(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val screenOff = powerManager != null && !powerManager.isInteractive
        val locked = keyguardManager != null && keyguardManager.isKeyguardLocked
        return screenOff || locked
    }
}
