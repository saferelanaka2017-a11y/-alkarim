package com.example.service

import android.content.Context
import android.content.Intent
import androidx.annotation.RawRes
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.PrayerType
import java.util.Calendar
import java.util.TimeZone

enum class PrePrayerSoundPack(
    val id: String,
    val arabicLabel: String,
    val arabicShortLabel: String,
    val arabicSubtitle: String
) {
    CLEAR_VOICE_V2(
        id = "clear_v2",
        arabicLabel = "صوت التنبيه الجديد (اقتربت صلاة...)",
        arabicShortLabel = "الصوت الجديد",
        arabicSubtitle = "تسجيلات «اقتربت صلاة الفجر/الظهر/الجمعة/العصر/المغرب/العشاء» الواضحة"
    ),
    CLASSIC_VOICE(
        id = "classic",
        arabicLabel = "صوت التنبيه السابق المدمج",
        arabicShortLabel = "الصوت الأول",
        arabicSubtitle = "التسجيل الأول المدمج لكل صلاة بالاسم"
    ),
    TTS_ONLY(
        id = "tts_only",
        arabicLabel = "نطق تلقائي بالدقائق المتبقية",
        arabicShortLabel = "نطق تلقائي",
        arabicSubtitle = "قراءة صوتية تلقائية باسم الصلاة والدقائق المتبقية"
    );

    companion object {
        fun fromId(raw: String?): PrePrayerSoundPack =
            entries.firstOrNull { it.id == raw } ?: CLEAR_VOICE_V2
    }
}

object PrePrayerVoiceHelper {

    const val PRE_PRAYER_MAX_DURATION_MS = 25_000L

    fun isFriday(
        triggerTimeMillis: Long = System.currentTimeMillis(),
        timeZoneId: String = TimeZone.getDefault().id
    ): Boolean {
        val tz = TimeZone.getTimeZone(timeZoneId.ifBlank { TimeZone.getDefault().id })
        val cal = Calendar.getInstance(tz).apply { timeInMillis = triggerTimeMillis }
        return cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY
    }

    fun effectivePrayerDisplayName(
        prayerId: String,
        prayerName: String,
        triggerTimeMillis: Long = System.currentTimeMillis(),
        timeZoneId: String = TimeZone.getDefault().id
    ): String {
        val clean = prayerName.trim()
        if (clean.contains("الجمعة") || clean.contains("جمعة")) return "الجمعة"
        if (prayerId == PrayerType.DHUHR.id && isFriday(triggerTimeMillis, timeZoneId)) {
            return "الجمعة"
        }
        return clean.ifEmpty {
            PrayerType.entries.firstOrNull { it.id == prayerId }?.arabicName ?: "الصلاة"
        }
    }

    @RawRes
    fun rawResForPrayer(
        prayerId: String = "",
        prayerName: String = "",
        triggerTimeMillis: Long = System.currentTimeMillis(),
        timeZoneId: String = TimeZone.getDefault().id,
        soundPack: PrePrayerSoundPack = PrePrayerSoundPack.CLASSIC_VOICE
    ): Int {
        if (soundPack == PrePrayerSoundPack.TTS_ONLY) return 0
        val normalizedName = prayerName.trim()
        val isJumuah = normalizedName.contains("الجمعة") ||
            normalizedName.contains("جمعة") ||
            (prayerId == PrayerType.DHUHR.id && isFriday(triggerTimeMillis, timeZoneId))

        if (soundPack == PrePrayerSoundPack.CLEAR_VOICE_V2) {
            if (isJumuah) return R.raw.pre_prayer_v2_jumuah
            return when {
                prayerId == PrayerType.FAJR.id || normalizedName.contains("الفجر") -> R.raw.pre_prayer_v2_fajr
                prayerId == PrayerType.DHUHR.id || normalizedName.contains("الظهر") -> R.raw.pre_prayer_v2_dhuhr
                prayerId == PrayerType.ASR.id || normalizedName.contains("العصر") -> R.raw.pre_prayer_v2_asr
                prayerId == PrayerType.MAGHRIB.id || normalizedName.contains("المغرب") -> R.raw.pre_prayer_v2_maghrib
                prayerId == PrayerType.ISHA.id || normalizedName.contains("العشاء") -> R.raw.pre_prayer_v2_isha
                else -> 0
            }
        }

        if (isJumuah) {
            return R.raw.pre_prayer_jumuah
        }
        return when {
            prayerId == PrayerType.FAJR.id || normalizedName.contains("الفجر") -> R.raw.pre_prayer_fajr
            prayerId == PrayerType.DHUHR.id || normalizedName.contains("الظهر") -> R.raw.pre_prayer_dhuhr
            prayerId == PrayerType.ASR.id || normalizedName.contains("العصر") -> R.raw.pre_prayer_asr
            prayerId == PrayerType.MAGHRIB.id || normalizedName.contains("المغرب") -> R.raw.pre_prayer_maghrib
            prayerId == PrayerType.ISHA.id || normalizedName.contains("العشاء") -> R.raw.pre_prayer_isha
            else -> 0
        }
    }

    fun buildEgyptianReminderPhrase(prayerName: String, preMinutes: Int): String {
        val cleanPrayer = prayerName.trim().ifEmpty { "الصلاة" }
        val spokenTime = when (preMinutes) {
            1 -> "دقيقة واحدة"
            2 -> "دقيقتين"
            3 -> "تلات دقايق"
            5 -> "خمس دقايق"
            10 -> "عشر دقايق"
            15 -> "ربع ساعة"
            20 -> "تلت ساعة"
            30 -> "نص ساعة"
            else -> "$preMinutes دقيقة"
        }
        return "اقتربت صلاة $cleanPrayer، فاضل $spokenTime على أذان $cleanPrayer، استعد للصلاة"
    }

    fun startEgyptianPrePrayerVoiceService(
        context: Context,
        prayerName: String,
        preMinutes: Int,
        prayerId: String = "",
        triggerTimeMillis: Long = System.currentTimeMillis(),
        timeZoneId: String = TimeZone.getDefault().id,
        soundPack: PrePrayerSoundPack = PrePrayerSoundPack.CLASSIC_VOICE
    ): Boolean {
        val effectiveName = effectivePrayerDisplayName(
            prayerId = prayerId,
            prayerName = prayerName,
            triggerTimeMillis = triggerTimeMillis,
            timeZoneId = timeZoneId
        )
        val phrase = buildEgyptianReminderPhrase(effectiveName, preMinutes)
        val rawResId = rawResForPrayer(
            prayerId = prayerId,
            prayerName = effectiveName,
            triggerTimeMillis = triggerTimeMillis,
            timeZoneId = timeZoneId,
            soundPack = soundPack
        )
        return runCatching {
            val intent = Intent(context, DhikrVoiceService::class.java).apply {
                action = DhikrVoiceService.ACTION_SPEAK_DHIKR
                putExtra(DhikrVoiceService.EXTRA_VOICE_PHRASE, phrase)
                putExtra(DhikrVoiceService.EXTRA_VOICE_PROFILE, DhikrVoiceProfile.EGYPTIAN_MALE.id)
                putExtra(
                    DhikrVoiceService.EXTRA_NOTIFICATION_TITLE,
                    "اقتربت صلاة $effectiveName • تنبيه مسبق"
                )
                if (rawResId != 0) {
                    putExtra(DhikrVoiceService.EXTRA_RAW_RES_ID, rawResId)
                    putExtra(DhikrVoiceService.EXTRA_MAX_DURATION_MS, PRE_PRAYER_MAX_DURATION_MS)
                }
            }
            ContextCompat.startForegroundService(context, intent)
            true
        }.getOrDefault(false)
    }
}

