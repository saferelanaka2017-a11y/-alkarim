package com.example.domain

import com.example.data.model.ManualPrayerOffsets
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

data class DstStatusInfo(
    val autoEnabled: Boolean,
    val isSummerTimeActive: Boolean,
    val activeUtcOffsetHours: Double,
    val autoAppliedMinutes: Int,
    val statusLabelAr: String,
    val ruleDescriptionAr: String
) {
    val formattedUtcOffset: String
        get() {
            val wholeHours = activeUtcOffsetHours.toInt()
            val remMinutes = ((abs(activeUtcOffsetHours) - abs(wholeHours)) * 60).toInt()
            val sign = if (activeUtcOffsetHours >= 0) "+" else ""
            return if (remMinutes == 0) {
                "UTC$sign$wholeHours"
            } else {
                String.format(Locale.US, "UTC%s%d:%02d", sign, wholeHours, remMinutes)
            }
        }
}

object DstAutoHelper {

    /**
     * Egypt DST official rule (Law No. 24 of 2023):
     * Starts at 00:00 on the last Friday of April and ends at 24:00 on the last Thursday of October.
     */
    fun isEgyptDstActive(year: Int, month1To12: Int, dayOfMonth: Int): Boolean {
        if (month1To12 < 4 || month1To12 > 10) return false
        if (month1To12 in 5..9) return true

        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month1To12 - 1, dayOfMonth, 12, 0, 0)
        }
        return if (month1To12 == 4) {
            val lastFriday = lastWeekdayOfMonth(year, Calendar.APRIL, Calendar.FRIDAY)
            dayOfMonth >= lastFriday
        } else {
            // October: DST active up to and including the last Thursday of October
            val lastThursday = lastWeekdayOfMonth(year, Calendar.OCTOBER, Calendar.THURSDAY)
            dayOfMonth <= lastThursday
        }
    }

    private fun lastWeekdayOfMonth(year: Int, calendarMonth: Int, targetDayOfWeek: Int): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, calendarMonth, 1, 12, 0, 0)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        for (d in maxDay downTo 1) {
            cal.set(Calendar.DAY_OF_MONTH, d)
            if (cal.get(Calendar.DAY_OF_WEEK) == targetDayOfWeek) return d
        }
        return maxDay
    }

    fun resolveDstStatus(
        timeZoneId: String,
        referenceTimeMillis: Long = System.currentTimeMillis(),
        manualOffsets: ManualPrayerOffsets = ManualPrayerOffsets()
    ): DstStatusInfo {
        val tz = TimeZone.getTimeZone(timeZoneId.ifBlank { TimeZone.getDefault().id })
        val cal = Calendar.getInstance(tz).apply { timeInMillis = referenceTimeMillis }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)

        val tzReportsDst = tz.inDaylightTime(Date(referenceTimeMillis))
        val isCairoZone = tz.id.equals("Africa/Cairo", ignoreCase = true)
        val egyptFallbackActive = isCairoZone && !tz.useDaylightTime() && isEgyptDstActive(year, month, day)

        val autoSummerActive = tzReportsDst || egyptFallbackActive
        val extraAutoMinutes = if (manualOffsets.autoDstEnabled && egyptFallbackActive) 60 else 0

        val baseOffsetHours = (tz.getOffset(referenceTimeMillis) + extraAutoMinutes * 60_000L) / 3_600_000.0
        val effectiveUtcHours = if (manualOffsets.autoDstEnabled) {
            baseOffsetHours
        } else {
            baseOffsetHours + manualOffsets.dstOffsetMinutes / 60.0
        }

        val utcString = run {
            val whole = effectiveUtcHours.toInt()
            val mins = ((abs(effectiveUtcHours) - abs(whole)) * 60).toInt()
            val sign = if (effectiveUtcHours >= 0) "+" else ""
            if (mins == 0) "UTC$sign$whole" else String.format(Locale.US, "UTC%s%d:%02d", sign, whole, mins)
        }

        return if (manualOffsets.autoDstEnabled) {
            val statusLabel = if (autoSummerActive) {
                "التوقيت الصيفي مفعّل تلقائياً ($utcString)"
            } else {
                "التوقيت الشتوي مفعّل تلقائياً ($utcString)"
            }
            val ruleDesc = when {
                isCairoZone -> "يتحول تلقائياً للتوقيت الصيفي (آخر جمعة من أبريل) والشتوي (آخر خميس من أكتوبر)"
                tz.useDaylightTime() -> "يتم الضبط تلقائياً بين الصيفي والشتوي حسب المنطقة الزمنية (${tz.id})"
                else -> "المنطقة الزمنية (${tz.id}) تعتمد توقيتاً ثابتاً طوال العام ($utcString)"
            }
            DstStatusInfo(
                autoEnabled = true,
                isSummerTimeActive = autoSummerActive,
                activeUtcOffsetHours = effectiveUtcHours,
                autoAppliedMinutes = extraAutoMinutes,
                statusLabelAr = statusLabel,
                ruleDescriptionAr = ruleDesc
            )
        } else {
            val manualLabel = when {
                manualOffsets.dstOffsetMinutes > 0 -> "توقيت صيفي يدوي (+${manualOffsets.dstOffsetMinutes} د • $utcString)"
                manualOffsets.dstOffsetMinutes < 0 -> "تعديل يدوي (${manualOffsets.dstOffsetMinutes} د • $utcString)"
                else -> "توقيت قياسي يدوي ($utcString)"
            }
            DstStatusInfo(
                autoEnabled = false,
                isSummerTimeActive = manualOffsets.dstOffsetMinutes > 0 || (manualOffsets.dstOffsetMinutes == 0 && autoSummerActive),
                activeUtcOffsetHours = effectiveUtcHours,
                autoAppliedMinutes = 0,
                statusLabelAr = manualLabel,
                ruleDescriptionAr = "الوضع اليدوي مفعّل — فعّل التوقيت التلقائي ليعود التحويل أوتوماتيكياً"
            )
        }
    }
}
