package com.example.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.R

enum class RamadanAlertKind(
    val id: String,
    val arabicTitle: String,
    val notificationId: Int
) {
    PRE_SUHOOR_60("pre_suhoor_60", "تنبيه قبل السحور بساعة (اصحى يا نايم)", 5104),
    PRE_SUHOOR_30("pre_suhoor_30", "تنبيه قبل السحور بنصف ساعة", 5101),
    SUHOOR("suhoor", "موعد السحور", 5102),
    IFTAR("iftar", "موعد الإفطار", 5103);

    companion object {
        fun fromId(raw: String?): RamadanAlertKind =
            entries.firstOrNull { it.id == raw } ?: SUHOOR
    }
}

object RamadanVoiceHelper {

    fun buildEgyptianPhrase(kind: RamadanAlertKind): String = when (kind) {
        RamadanAlertKind.PRE_SUHOOR_60 ->
            "اصحى يا نايم وحد الدايم، فاضل ساعة على موعد السحور في شهر رمضان المبارك، استعدوا للسحور فإن في السحور بركة"
        RamadanAlertKind.PRE_SUHOOR_30 ->
            "تنبيه رمضان، فاضل نص ساعة على موعد السحور، اصحوا واستعدوا للسحور فإن في السحور بركة"
        RamadanAlertKind.SUHOOR ->
            "حان الآن موعد السحور في شهر رمضان المبارك، تسحروا فإن في السحور بركة، وافتكروا نية الصيام"
        RamadanAlertKind.IFTAR ->
            "حان الآن موعد الإفطار وأذان المغرب في رمضان، ذهب الظمأ وابتلت العروق وثبت الأجر إن شاء الله، صوماً مقبولاً وإفطاراً شهياً"
    }

    fun notificationTitle(kind: RamadanAlertKind): String = when (kind) {
        RamadanAlertKind.PRE_SUHOOR_60 -> "اصحى يا نايم • قبل السحور بساعة في رمضان"
        RamadanAlertKind.PRE_SUHOOR_30 -> "قبل السحور بنصف ساعة • صلوات ودعاء"
        RamadanAlertKind.SUHOOR -> "اصحى يا نايم • موعد السحور في رمضان"
        RamadanAlertKind.IFTAR -> "موعد الإفطار في رمضان • صوت مصري"
    }

    @androidx.annotation.RawRes
    fun rawResForKind(kind: RamadanAlertKind): Int = when (kind) {
        RamadanAlertKind.PRE_SUHOOR_60 -> R.raw.ramadan_suhoor_alarm
        RamadanAlertKind.PRE_SUHOOR_30 -> R.raw.ramadan_pre_suhoor_salawat
        RamadanAlertKind.SUHOOR -> R.raw.ramadan_suhoor_alarm
        RamadanAlertKind.IFTAR -> 0
    }

    fun maxDurationMsForKind(kind: RamadanAlertKind): Long = when (kind) {
        RamadanAlertKind.PRE_SUHOOR_60 -> 35_000L
        RamadanAlertKind.PRE_SUHOOR_30 -> 210_000L
        RamadanAlertKind.SUHOOR -> 35_000L
        RamadanAlertKind.IFTAR -> 25_000L
    }

    fun startEgyptianRamadanVoiceService(
        context: Context,
        kind: RamadanAlertKind
    ): Boolean {
        val phrase = buildEgyptianPhrase(kind)
        val rawResId = rawResForKind(kind)
        return runCatching {
            val intent = Intent(context, DhikrVoiceService::class.java).apply {
                action = DhikrVoiceService.ACTION_SPEAK_DHIKR
                putExtra(DhikrVoiceService.EXTRA_VOICE_PHRASE, phrase)
                putExtra(DhikrVoiceService.EXTRA_VOICE_PROFILE, DhikrVoiceProfile.EGYPTIAN_MALE.id)
                putExtra(DhikrVoiceService.EXTRA_NOTIFICATION_TITLE, notificationTitle(kind))
                if (rawResId != 0) {
                    putExtra(DhikrVoiceService.EXTRA_RAW_RES_ID, rawResId)
                    putExtra(DhikrVoiceService.EXTRA_MAX_DURATION_MS, maxDurationMsForKind(kind))
                }
            }
            ContextCompat.startForegroundService(context, intent)
            true
        }.getOrDefault(false)
    }
}
