package com.example.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/**
 * Unified multi-stream volume controller for Miqat:
 * - Routes core app playback (Adhan, Quran, Muallim, Muezzin previews, Dhikr) reliably via STREAM_ALARM + LoudnessEnhancer.
 * - Also exposes and synchronizes Android's Music/Media (STREAM_MUSIC), Ringtone (STREAM_RING),
 *   and Notification (STREAM_NOTIFICATION) streams so users can raise/adjust sound & alerts from
 *   Music, Ringtone, or Alarm controls and hardware volume keys together or individually.
 */
object AlarmVolumeController {

    private val _liveAlarmVolumePercent = MutableStateFlow(85)
    val liveAlarmVolumePercent: StateFlow<Int> = _liveAlarmVolumePercent.asStateFlow()

    private val _liveMusicVolumePercent = MutableStateFlow(85)
    val liveMusicVolumePercent: StateFlow<Int> = _liveMusicVolumePercent.asStateFlow()

    private val _liveRingVolumePercent = MutableStateFlow(85)
    val liveRingVolumePercent: StateFlow<Int> = _liveRingVolumePercent.asStateFlow()

    @Volatile
    private var activeBoostEnabled: Boolean = false

    @Volatile
    private var activeLoudnessGainMb: Int = 900

    @Volatile
    private var syncAllStreamsOnVolumeKeys: Boolean = true

    fun alarmAudioAttributes(contentType: Int = AudioAttributes.CONTENT_TYPE_SPEECH): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(contentType)
            .build()

    fun syncBoostSettings(boostEnabled: Boolean, loudnessGainMb: Int) {
        activeBoostEnabled = boostEnabled
        activeLoudnessGainMb = loudnessGainMb.coerceIn(0, 1500)
    }

    fun syncVolumeKeyBehavior(syncAllStreams: Boolean) {
        syncAllStreamsOnVolumeKeys = syncAllStreams
    }

    fun isHardwareVolumeSyncAllEnabled(): Boolean = syncAllStreamsOnVolumeKeys

    fun attachActiveAlarmBoost(audioSessionId: Int): LoudnessEnhancer? {
        if (!activeBoostEnabled || activeLoudnessGainMb <= 0) return null
        return attachAlarmLoudnessEnhancer(audioSessionId, activeLoudnessGainMb)
    }

    fun releaseLoudnessEnhancer(enhancer: LoudnessEnhancer?) {
        if (enhancer == null) return
        runCatching { enhancer.enabled = false }
        runCatching { enhancer.release() }
    }

    fun readStreamPercent(context: Context, streamType: Int): Int {
        val percent = runCatching {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return@runCatching 85
            val maxVol = audioManager.getStreamMaxVolume(streamType).coerceAtLeast(1)
            val currentVol = audioManager.getStreamVolume(streamType)
            ((currentVol.toFloat() / maxVol.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        }.getOrDefault(85)
        publishStreamPercent(streamType, percent)
        return percent
    }

    fun readAlarmStreamPercent(context: Context): Int =
        readStreamPercent(context, AudioManager.STREAM_ALARM)

    fun readMusicStreamPercent(context: Context): Int =
        readStreamPercent(context, AudioManager.STREAM_MUSIC)

    fun readRingStreamPercent(context: Context): Int =
        readStreamPercent(context, AudioManager.STREAM_RING)

    fun readAllStreamsPercent(context: Context) {
        readAlarmStreamPercent(context)
        readMusicStreamPercent(context)
        readRingStreamPercent(context)
    }

    fun applyStreamVolume(
        context: Context,
        streamType: Int,
        volumePercent: Int,
        showSystemUi: Boolean = false
    ): Boolean {
        return runCatching {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return@runCatching false
            val maxVol = audioManager.getStreamMaxVolume(streamType).coerceAtLeast(1)
            val safePercent = volumePercent.coerceIn(0, 100)
            val targetVol = if (safePercent == 0) {
                0
            } else {
                ((safePercent / 100f) * maxVol).roundToInt().coerceIn(1, maxVol)
            }
            val flags = if (showSystemUi) AudioManager.FLAG_SHOW_UI else 0
            try {
                audioManager.setStreamVolume(streamType, targetVol, flags)
            } catch (_: SecurityException) {
                // On Android devices with strict Do-Not-Disturb policy, setting STREAM_RING to 0 can throw SecurityException;
                // fall back to minimum audible level 1 without crashing.
                if (targetVol == 0 && (streamType == AudioManager.STREAM_RING || streamType == AudioManager.STREAM_NOTIFICATION)) {
                    runCatching { audioManager.setStreamVolume(streamType, 1.coerceAtMost(maxVol), flags) }
                } else {
                    return@runCatching false
                }
            }
            val actualPercent = ((audioManager.getStreamVolume(streamType).toFloat() / maxVol.toFloat()) * 100f)
                .roundToInt()
                .coerceIn(0, 100)
            publishStreamPercent(streamType, actualPercent)
            if (streamType == AudioManager.STREAM_RING) {
                // Keep notification alert volume aligned with Ringtone safely.
                runCatching {
                    val notifMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION).coerceAtLeast(1)
                    val notifTarget = if (safePercent == 0) 0 else ((safePercent / 100f) * notifMax).roundToInt().coerceIn(1, notifMax)
                    audioManager.setStreamVolume(AudioManager.STREAM_NOTIFICATION, notifTarget, 0)
                }
            }
            true
        }.getOrDefault(false)
    }

    fun applyAlarmStreamVolume(
        context: Context,
        volumePercent: Int,
        showSystemUi: Boolean = false
    ): Boolean = applyStreamVolume(context, AudioManager.STREAM_ALARM, volumePercent, showSystemUi)

    fun applyAllStreamsVolume(
        context: Context,
        volumePercent: Int,
        showSystemUi: Boolean = false
    ): Boolean {
        val alarmOk = applyStreamVolume(context, AudioManager.STREAM_ALARM, volumePercent, showSystemUi)
        val musicOk = applyStreamVolume(context, AudioManager.STREAM_MUSIC, volumePercent, false)
        val ringOk = applyStreamVolume(context, AudioManager.STREAM_RING, volumePercent, false)
        return alarmOk || musicOk || ringOk
    }

    fun adjustStreamStep(
        context: Context,
        streamType: Int,
        raise: Boolean,
        showSystemUi: Boolean = false
    ): Int {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return currentLivePercent(streamType)
        val maxVol = audioManager.getStreamMaxVolume(streamType).coerceAtLeast(1)
        val currentVol = audioManager.getStreamVolume(streamType).coerceIn(0, maxVol)
        val targetVol = (currentVol + if (raise) 1 else -1).coerceIn(0, maxVol)
        val flags = if (showSystemUi) AudioManager.FLAG_SHOW_UI else 0
        try {
            audioManager.setStreamVolume(streamType, targetVol, flags)
        } catch (_: SecurityException) {
            if (targetVol == 0 && (streamType == AudioManager.STREAM_RING || streamType == AudioManager.STREAM_NOTIFICATION)) {
                runCatching { audioManager.setStreamVolume(streamType, 1.coerceAtMost(maxVol), flags) }
            }
        }
        if (streamType == AudioManager.STREAM_RING) {
            runCatching {
                val notifMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION).coerceAtLeast(1)
                val notifPercent = ((targetVol.toFloat() / maxVol.toFloat()) * notifMax).roundToInt().coerceIn(0, notifMax)
                audioManager.setStreamVolume(AudioManager.STREAM_NOTIFICATION, notifPercent, 0)
            }
        }
        return readStreamPercent(context, streamType)
    }

    fun adjustAlarmStreamStep(
        context: Context,
        raise: Boolean,
        showSystemUi: Boolean = false
    ): Int = adjustStreamStep(context, AudioManager.STREAM_ALARM, raise, showSystemUi)

    fun adjustAllStreamsStep(
        context: Context,
        raise: Boolean,
        showSystemUi: Boolean = false
    ): Int {
        val alarmNext = adjustStreamStep(context, AudioManager.STREAM_ALARM, raise, showSystemUi)
        adjustStreamStep(context, AudioManager.STREAM_MUSIC, raise, false)
        adjustStreamStep(context, AudioManager.STREAM_RING, raise, false)
        return alarmNext
    }

    fun handleHardwareVolumeKey(
        context: Context,
        raise: Boolean,
        showSystemUi: Boolean = true
    ): Int {
        return if (syncAllStreamsOnVolumeKeys) {
            adjustAllStreamsStep(context, raise = raise, showSystemUi = showSystemUi)
        } else {
            adjustAlarmStreamStep(context, raise = raise, showSystemUi = showSystemUi)
        }
    }

    fun showSystemVolumePanel(context: Context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            audioManager.adjustStreamVolume(AudioManager.STREAM_ALARM, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
        }
    }

    fun attachAlarmLoudnessEnhancer(audioSessionId: Int, gainMb: Int): LoudnessEnhancer? {
        if (audioSessionId <= 0 || gainMb <= 0) return null
        return runCatching {
            LoudnessEnhancer(audioSessionId).apply {
                setTargetGain(gainMb.coerceIn(0, 1500))
                enabled = true
            }
        }.getOrNull()
    }

    private fun publishStreamPercent(streamType: Int, percent: Int) {
        when (streamType) {
            AudioManager.STREAM_ALARM -> _liveAlarmVolumePercent.value = percent
            AudioManager.STREAM_MUSIC -> _liveMusicVolumePercent.value = percent
            AudioManager.STREAM_RING -> _liveRingVolumePercent.value = percent
        }
    }

    private fun currentLivePercent(streamType: Int): Int = when (streamType) {
        AudioManager.STREAM_MUSIC -> _liveMusicVolumePercent.value
        AudioManager.STREAM_RING -> _liveRingVolumePercent.value
        else -> _liveAlarmVolumePercent.value
    }
}
