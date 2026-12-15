package com.example.domain

import android.os.Build
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.floor

data class HijriOccasion(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val hijriMonth: Int,
    val hijriDay: Int,
    val durationDays: Int = 1,
    val isOfficialHoliday: Boolean = false,
    val categoryLabelAr: String
)

data class UpcomingHijriOccasion(
    val occasion: HijriOccasion,
    val hijriYear: Int,
    val hijriDateAr: String,
    val gregorianDateAr: String,
    val daysRemaining: Int
)

data class HijriCalendarCell(
    val hijriDay: Int,
    val hijriMonth: Int,
    val hijriYear: Int,
    val dayOfWeekIndex: Int, // 1=Sunday..7=Saturday
    val gregorianDateAr: String,
    val isToday: Boolean,
    val isWhiteDay: Boolean,
    val occasions: List<HijriOccasion>
)

object HijriCalendarCatalog {

    val hijriMonthNames = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    private val arabicGregorianMonths = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    val arabicWeekDaysShort = listOf("ح", "ن", "ث", "ر", "خ", "ج", "س")

    val occasions: List<HijriOccasion> = listOf(
        HijriOccasion(
            id = "hijri_new_year",
            titleAr = "رأس السنة الهجرية",
            subtitleAr = "بداية العام الهجري الجديد • هجرة النبي ﷺ",
            hijriMonth = 1,
            hijriDay = 1,
            isOfficialHoliday = true,
            categoryLabelAr = "إجازة رسمية"
        ),
        HijriOccasion(
            id = "tasua",
            titleAr = "يوم تاسوعاء",
            subtitleAr = "يُستحب صيامه مع يوم عاشوراء",
            hijriMonth = 1,
            hijriDay = 9,
            isOfficialHoliday = false,
            categoryLabelAr = "صيام مستحب"
        ),
        HijriOccasion(
            id = "ashura",
            titleAr = "يوم عاشوراء",
            subtitleAr = "صيامه يكفّر السنة الماضية",
            hijriMonth = 1,
            hijriDay = 10,
            isOfficialHoliday = false,
            categoryLabelAr = "مناسبة وصيام"
        ),
        HijriOccasion(
            id = "mawlid",
            titleAr = "المولد النبوي الشريف",
            subtitleAr = "ذكرى مولد خير الأنام محمد ﷺ",
            hijriMonth = 3,
            hijriDay = 12,
            isOfficialHoliday = true,
            categoryLabelAr = "إجازة رسمية"
        ),
        HijriOccasion(
            id = "isra_miraj",
            titleAr = "ليلة الإسراء والمعراج",
            subtitleAr = "ذكرى رحلة الإسراء والمعراج المباركة",
            hijriMonth = 7,
            hijriDay = 27,
            isOfficialHoliday = false,
            categoryLabelAr = "مناسبة إسلامية"
        ),
        HijriOccasion(
            id = "mid_shaban",
            titleAr = "ليلة النصف من شعبان",
            subtitleAr = "ليلة مباركة يُستحب فيها الدعاء والاستغفار",
            hijriMonth = 8,
            hijriDay = 15,
            isOfficialHoliday = false,
            categoryLabelAr = "مناسبة إسلامية"
        ),
        HijriOccasion(
            id = "ramadan_start",
            titleAr = "أول شهر رمضان المبارك",
            subtitleAr = "غرة شهر الصيام والقيام والقرآن",
            hijriMonth = 9,
            hijriDay = 1,
            isOfficialHoliday = false,
            categoryLabelAr = "مناسبة كبرى"
        ),
        HijriOccasion(
            id = "badr",
            titleAr = "ذكرى غزوة بدر الكبرى",
            subtitleAr = "يوم الفرقان في 17 رمضان",
            hijriMonth = 9,
            hijriDay = 17,
            isOfficialHoliday = false,
            categoryLabelAr = "ذكرى تاريخية"
        ),
        HijriOccasion(
            id = "fath_makkah",
            titleAr = "ذكرى فتح مكة",
            subtitleAr = "الفتح الأعظم في 20 رمضان",
            hijriMonth = 9,
            hijriDay = 20,
            isOfficialHoliday = false,
            categoryLabelAr = "ذكرى تاريخية"
        ),
        HijriOccasion(
            id = "laylat_al_qadr",
            titleAr = "العشر الأواخر وليلة القدر",
            subtitleAr = "تحرّوا ليلة القدر في الوتر من العشر الأواخر (وأرجاها ٢٧ رمضان)",
            hijriMonth = 9,
            hijriDay = 27,
            isOfficialHoliday = false,
            categoryLabelAr = "ليلة مباركة"
        ),
        HijriOccasion(
            id = "eid_al_fitr",
            titleAr = "عيد الفطر المبارك",
            subtitleAr = "أيام فرح وبهجة وتواصل وصلة رحم (١–٣ شوال)",
            hijriMonth = 10,
            hijriDay = 1,
            durationDays = 3,
            isOfficialHoliday = true,
            categoryLabelAr = "إجازة رسمية"
        ),
        HijriOccasion(
            id = "six_shawwal",
            titleAr = "بداية صيام الست من شوال",
            subtitleAr = "من صام رمضان ثم أتبعه ستاً من شوال كان كصيام الدهر",
            hijriMonth = 10,
            hijriDay = 2,
            isOfficialHoliday = false,
            categoryLabelAr = "صيام مستحب"
        ),
        HijriOccasion(
            id = "dhul_hijjah_ten",
            titleAr = "بداية العشر الأوائل من ذي الحجة",
            subtitleAr = "أفضل أيام الدنيا للعمل الصالح والتكبير",
            hijriMonth = 12,
            hijriDay = 1,
            isOfficialHoliday = false,
            categoryLabelAr = "أيام مباركة"
        ),
        HijriOccasion(
            id = "tarwiyah",
            titleAr = "يوم التروية",
            subtitleAr = "انطلاق الحجاج إلى مشعر منى في 8 ذو الحجة",
            hijriMonth = 12,
            hijriDay = 8,
            isOfficialHoliday = false,
            categoryLabelAr = "مناسك الحج"
        ),
        HijriOccasion(
            id = "arafah",
            titleAr = "يوم وقفة عرفات",
            subtitleAr = "صيامه يكفّر السنة الماضية والباقية لغير الحاج",
            hijriMonth = 12,
            hijriDay = 9,
            isOfficialHoliday = true,
            categoryLabelAr = "إجازة رسمية"
        ),
        HijriOccasion(
            id = "eid_al_adha",
            titleAr = "عيد الأضحى المبارك",
            subtitleAr = "عيد النحر والأضاحي والبهجة (١٠–١٣ ذو الحجة)",
            hijriMonth = 12,
            hijriDay = 10,
            durationDays = 4,
            isOfficialHoliday = true,
            categoryLabelAr = "إجازة رسمية"
        )
    )

    fun monthName(hMonth: Int): String = hijriMonthNames[(hMonth - 1).coerceIn(0, 11)]

    fun formatHijri(hYear: Int, hMonth: Int, hDay: Int): String =
        "$hDay ${monthName(hMonth)} $hYear هـ"

    fun todayHijriYmd(
        referenceTimeMillis: Long = System.currentTimeMillis(),
        timeZoneId: String = TimeZone.getDefault().id
    ): Triple<Int, Int, Int> {
        val tz = TimeZone.getTimeZone(timeZoneId.ifBlank { TimeZone.getDefault().id })
        val cal = Calendar.getInstance(tz).apply { timeInMillis = referenceTimeMillis }
        return PrayerTimesCalculator.hijriYearMonthDay(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun hijriMonthLength(hYear: Int, hMonth: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                return HijrahDate.of(hYear, hMonth, 1).lengthOfMonth()
            } catch (_: Exception) {
            }
        }
        return if (hMonth % 2 == 1 || (hMonth == 12 && isTabularLeapYear(hYear))) 30 else 29
    }

    fun hijriToGregorianTriple(hYear: Int, hMonth: Int, hDay: Int): Triple<Int, Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val safeDay = hDay.coerceIn(1, hijriMonthLength(hYear, hMonth))
                val g = LocalDate.from(HijrahDate.of(hYear, hMonth, safeDay))
                return Triple(g.year, g.monthValue, g.dayOfMonth)
            } catch (_: Exception) {
            }
        }
        // Tabular Hijri -> Julian Day -> Gregorian
        val l = ((11L * hYear + 3L) / 30L) + 354L * hYear + 30L * hMonth - ((hMonth - 1L) / 2L) + hDay + 1948440L - 385L
        var a = l + 68569L
        val n = (4L * a) / 146097L
        a -= (146097L * n + 3L) / 4L
        val i = (4000L * (a + 1L)) / 1461001L
        a = a - (1461L * i) / 4L + 31L
        val j = (80L * a) / 2447L
        val day = (a - (2447L * j) / 80L).toInt()
        val k = j / 11L
        val month = (j + 2L - 12L * k).toInt()
        val year = (100L * (n - 49L) + i + k).toInt()
        return Triple(year, month, day)
    }

    fun formatGregorianTripleAr(year: Int, month: Int, day: Int): String =
        "$day ${arabicGregorianMonths[(month - 1).coerceIn(0, 11)]} $year"

    fun occasionsForHijriDate(hMonth: Int, hDay: Int): List<HijriOccasion> {
        return occasions.filter { occ ->
            occ.hijriMonth == hMonth && hDay in occ.hijriDay until (occ.hijriDay + occ.durationDays)
        }
    }

    fun buildHijriMonthCells(
        hYear: Int,
        hMonth: Int,
        todayYmd: Triple<Int, Int, Int>
    ): List<HijriCalendarCell> {
        val daysInMonth = hijriMonthLength(hYear, hMonth)
        return (1..daysInMonth).map { day ->
            val (gY, gM, gD) = hijriToGregorianTriple(hYear, hMonth, day)
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(gY, gM - 1, gD, 12, 0, 0)
            }
            HijriCalendarCell(
                hijriDay = day,
                hijriMonth = hMonth,
                hijriYear = hYear,
                dayOfWeekIndex = cal.get(Calendar.DAY_OF_WEEK),
                gregorianDateAr = formatGregorianTripleAr(gY, gM, gD),
                isToday = todayYmd.first == hYear && todayYmd.second == hMonth && todayYmd.third == day,
                isWhiteDay = day in 13..15,
                occasions = occasionsForHijriDate(hMonth, day)
            )
        }
    }

    fun upcomingOccasions(
        referenceTimeMillis: Long = System.currentTimeMillis(),
        timeZoneId: String = TimeZone.getDefault().id,
        holidaysOnly: Boolean = false
    ): List<UpcomingHijriOccasion> {
        val tz = TimeZone.getTimeZone(timeZoneId.ifBlank { TimeZone.getDefault().id })
        val todayCal = Calendar.getInstance(tz).apply { timeInMillis = referenceTimeMillis }
        val todayG = Triple(
            todayCal.get(Calendar.YEAR),
            todayCal.get(Calendar.MONTH) + 1,
            todayCal.get(Calendar.DAY_OF_MONTH)
        )
        val todayJd = gregorianJulianDayNumber(todayG.first, todayG.second, todayG.third)
        val (currentHYear, currentHMonth, currentHDay) = PrayerTimesCalculator.hijriYearMonthDay(
            todayG.first,
            todayG.second,
            todayG.third
        )

        return occasions
            .filter { !holidaysOnly || it.isOfficialHoliday }
            .mapNotNull { occ ->
                val targetYear = if (
                    occ.hijriMonth > currentHMonth ||
                    (occ.hijriMonth == currentHMonth && (occ.hijriDay + occ.durationDays - 1) >= currentHDay)
                ) {
                    currentHYear
                } else {
                    currentHYear + 1
                }
                val (gY, gM, gD) = hijriToGregorianTriple(targetYear, occ.hijriMonth, occ.hijriDay)
                val targetJd = gregorianJulianDayNumber(gY, gM, gD)
                val endDayOffset = (occ.durationDays - 1).coerceAtLeast(0)
                val diff = (targetJd - todayJd).toInt()
                val effectiveDaysRemaining = if (diff < 0 && diff + endDayOffset >= 0) 0 else diff
                if (effectiveDaysRemaining < 0) return@mapNotNull null

                UpcomingHijriOccasion(
                    occasion = occ,
                    hijriYear = targetYear,
                    hijriDateAr = formatHijri(targetYear, occ.hijriMonth, occ.hijriDay),
                    gregorianDateAr = formatGregorianTripleAr(gY, gM, gD),
                    daysRemaining = effectiveDaysRemaining
                )
            }
            .sortedBy { it.daysRemaining }
    }

    private fun gregorianJulianDayNumber(year: Int, month: Int, day: Int): Long {
        var y = year.toDouble()
        var m = month.toDouble()
        if (m <= 2) {
            y -= 1.0
            m += 12.0
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return (floor(365.25 * (y + 4716.0)) + floor(30.6001 * (m + 1.0)) + day + b - 1524.5).toLong()
    }

    private fun isTabularLeapYear(hYear: Int): Boolean {
        val mod = ((hYear % 30) + 30) % 30
        return mod in setOf(2, 5, 7, 10, 13, 16, 18, 21, 24, 26, 29)
    }
}
