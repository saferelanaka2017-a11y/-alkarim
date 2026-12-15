package com.example.domain

import android.os.Build
import com.example.data.local.UserPreferencesSnapshot
import com.example.data.model.CalculationMethod
import com.example.data.model.CityLocation
import com.example.data.model.DayPrayerSchedule
import com.example.data.model.HighLatitudeRule
import com.example.data.model.JuristicMethod
import com.example.data.model.ManualPrayerOffsets
import com.example.data.model.OnlinePrayerCache
import com.example.data.model.PrayerTimeEntry
import com.example.data.model.PrayerTimingSource
import com.example.data.model.PrayerType
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

object PrayerTimesCalculator {

    private val arabicMonths = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val arabicDays = arrayOf(
        "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    )

    private val hijriMonths = arrayOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    fun locationKeyFor(
        location: CityLocation,
        calculationMethod: CalculationMethod,
        juristicMethod: JuristicMethod
    ): String {
        return String.format(
            Locale.US,
            "%.3f,%.3f|%s|%s|%s",
            location.latitude,
            location.longitude,
            location.timeZoneId,
            calculationMethod.id,
            juristicMethod.id
        )
    }

    fun calculateWithPreferences(
        prefs: UserPreferencesSnapshot,
        referenceTimeMillis: Long = System.currentTimeMillis(),
        dayOffset: Int = 0
    ): DayPrayerSchedule {
        return calculateForDate(
            location = prefs.location,
            calculationMethod = prefs.calculationMethod,
            juristicMethod = prefs.juristicMethod,
            highLatitudeRule = prefs.highLatitudeRule,
            use24HourFormat = prefs.appearance.use24HourFormat,
            referenceTimeMillis = referenceTimeMillis,
            dayOffset = dayOffset,
            manualOffsets = prefs.manualOffsets,
            onlineCache = prefs.onlineCache,
            useOnlineCacheIfMatching = prefs.timingSource == PrayerTimingSource.ONLINE_ALADHAN
        )
    }

    fun calculateForDate(
        location: CityLocation,
        calculationMethod: CalculationMethod,
        juristicMethod: JuristicMethod,
        highLatitudeRule: HighLatitudeRule,
        use24HourFormat: Boolean,
        referenceTimeMillis: Long = System.currentTimeMillis(),
        dayOffset: Int = 0,
        manualOffsets: ManualPrayerOffsets = ManualPrayerOffsets(),
        onlineCache: OnlinePrayerCache? = null,
        useOnlineCacheIfMatching: Boolean = false
    ): DayPrayerSchedule {
        val tz = TimeZone.getTimeZone(location.timeZoneId)
        val cal = Calendar.getInstance(tz).apply {
            timeInMillis = referenceTimeMillis
            add(Calendar.DAY_OF_YEAR, dayOffset)
        }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

        val dstStatus = DstAutoHelper.resolveDstStatus(
            timeZoneId = location.timeZoneId,
            referenceTimeMillis = cal.timeInMillis,
            manualOffsets = manualOffsets
        )
        val extraAutoDstMillis = if (manualOffsets.autoDstEnabled) dstStatus.autoAppliedMinutes * 60_000L else 0L
        val tzOffsetHours = (tz.getOffset(cal.timeInMillis) + extraAutoDstMillis) / 3_600_000.0
        val jd = julianDate(year, month, day) - location.longitude / (15.0 * 24.0)

        var fajr = computeSunAngleTime(jd, 5.0 / 24.0, location.latitude, calculationMethod.fajrAngle, ccw = true)
        var sunrise = computeSunAngleTime(jd, 6.0 / 24.0, location.latitude, 0.833, ccw = true)
        val dhuhr = computeMidDay(jd, 12.0 / 24.0)
        val asr = computeAsrTime(jd, 13.0 / 24.0, location.latitude, juristicMethod.asrShadowFactor)
        val sunset = computeSunAngleTime(jd, 18.0 / 24.0, location.latitude, 0.833, ccw = false)
        var isha = if (calculationMethod.ishaMinutesAfterMaghrib != null) {
            sunset + calculationMethod.ishaMinutesAfterMaghrib / 60.0
        } else {
            computeSunAngleTime(jd, 18.0 / 24.0, location.latitude, calculationMethod.ishaAngle, ccw = false)
        }

        // Apply timezone & longitude shift
        val shift = tzOffsetHours - location.longitude / 15.0
        fajr = fixHour(fajr + shift)
        sunrise = fixHour(sunrise + shift)
        val dhuhrLocal = fixHour(dhuhr + shift + 1.0 / 60.0) // +1 min safety احتياط
        val asrLocal = fixHour(asr + shift)
        val maghribLocal = fixHour(sunset + shift)
        isha = fixHour(isha + shift)

        // High latitude fallback adjustment
        val nightDuration = timeDiff(maghribLocal, sunrise)
        if (fajr.isNaN() || timeDiff(fajr, sunrise) > nightPortion(calculationMethod.fajrAngle, nightDuration, highLatitudeRule)) {
            fajr = fixHour(sunrise - nightPortion(calculationMethod.fajrAngle, nightDuration, highLatitudeRule))
        }
        if (isha.isNaN() || (calculationMethod.ishaMinutesAfterMaghrib == null && timeDiff(maghribLocal, isha) > nightPortion(calculationMethod.ishaAngle, nightDuration, highLatitudeRule))) {
            isha = fixHour(maghribLocal + nightPortion(calculationMethod.ishaAngle, nightDuration, highLatitudeRule))
        }

        val rawHours = listOf(
            PrayerType.FAJR to fajr,
            PrayerType.SUNRISE to sunrise,
            PrayerType.DHUHR to dhuhrLocal,
            PrayerType.ASR to asrLocal,
            PrayerType.MAGHRIB to maghribLocal,
            PrayerType.ISHA to isha
        )

        val dayMidnightCal = Calendar.getInstance(tz).apply {
            timeInMillis = cal.timeInMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val expectedLocationKey = locationKeyFor(location, calculationMethod, juristicMethod)
        val canUseOnline = useOnlineCacheIfMatching &&
            onlineCache != null &&
            onlineCache.dateKey == dateKey &&
            onlineCache.locationKey == expectedLocationKey &&
            onlineCache.timingsHm.size >= 6

        val entriesWithoutFlags = rawHours.map { (type, fractionalHour) ->
            var h: Int
            var m: Int
            val onlineHm = if (canUseOnline) onlineCache?.timingsHm?.get(type.id) else null
            val parsedOnline = onlineHm?.split(":")?.takeIf { it.size == 2 }
            if (parsedOnline != null) {
                h = parsedOnline[0].toIntOrNull()?.coerceIn(0, 23) ?: 0
                m = parsedOnline[1].toIntOrNull()?.coerceIn(0, 59) ?: 0
            } else {
                val roundedMinutes = kotlin.math.round(fixHour(fractionalHour) * 60.0).toInt()
                h = (roundedMinutes / 60) % 24
                m = roundedMinutes % 60
            }

            // Apply manual per-prayer adjustment and regional DST offset
            val totalMinutesAdjusted = ((h * 60 + m + manualOffsets.totalOffsetFor(type)) % 1440 + 1440) % 1440
            val adjH = totalMinutesAdjusted / 60
            val adjM = totalMinutesAdjusted % 60

            val triggerCal = (dayMidnightCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, adjH)
                set(Calendar.MINUTE, adjM)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            PrayerTimeEntry(
                type = type,
                hour = adjH,
                minute = adjM,
                triggerTimeMillis = triggerCal.timeInMillis,
                formattedTime = formatHourMinute(adjH, adjM, use24HourFormat)
            )
        }

        // Determine next & previous prayer relative to referenceTimeMillis
        val nextIndex = entriesWithoutFlags.indexOfFirst { it.triggerTimeMillis > referenceTimeMillis }
        val entries = entriesWithoutFlags.mapIndexed { idx, entry ->
            entry.copy(
                isNext = idx == nextIndex,
                isPassed = entry.triggerTimeMillis <= referenceTimeMillis
            )
        }

        val nextEntry: PrayerTimeEntry?
        val prevEntry: PrayerTimeEntry?
        if (nextIndex >= 0) {
            nextEntry = entries[nextIndex]
            prevEntry = if (nextIndex > 0) entries[nextIndex - 1] else null
        } else {
            // After Isha: next prayer is tomorrow's Fajr
            val tomorrow = if (dayOffset == 0) {
                calculateForDate(
                    location = location,
                    calculationMethod = calculationMethod,
                    juristicMethod = juristicMethod,
                    highLatitudeRule = highLatitudeRule,
                    use24HourFormat = use24HourFormat,
                    referenceTimeMillis = referenceTimeMillis,
                    dayOffset = 1,
                    manualOffsets = manualOffsets,
                    onlineCache = onlineCache,
                    useOnlineCacheIfMatching = useOnlineCacheIfMatching
                )
            } else null
            nextEntry = tomorrow?.entries?.firstOrNull()
            prevEntry = entries.lastOrNull()
        }

        val remainingMillis = ((nextEntry?.triggerTimeMillis ?: referenceTimeMillis) - referenceTimeMillis).coerceAtLeast(0L)
        val totalSpanMillis = if (prevEntry != null && nextEntry != null) {
            (nextEntry.triggerTimeMillis - prevEntry.triggerTimeMillis).coerceAtLeast(1L)
        } else {
            6 * 3_600_000L
        }
        val elapsedMillis = (totalSpanMillis - remainingMillis).coerceIn(0L, totalSpanMillis)
        val progress = (elapsedMillis.toFloat() / totalSpanMillis.toFloat()).coerceIn(0f, 1f)

        val dayName = arabicDays[cal.get(Calendar.DAY_OF_WEEK) - 1]
        val gregorianDateAr = "$dayName، $day ${arabicMonths[month - 1]} $year"
        val hijriDateAr = formatHijriDateAr(year, month, day)

        return DayPrayerSchedule(
            dateKey = dateKey,
            gregorianDateAr = gregorianDateAr,
            hijriDateAr = hijriDateAr,
            entries = entries,
            nextPrayer = nextEntry,
            previousPrayer = prevEntry,
            remainingMillis = remainingMillis,
            progressToNext = progress
        )
    }

    fun formatCountdown(millis: Long): String {
        val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatHourMinute(hour24: Int, minute: Int, use24Hour: Boolean): String {
        if (use24Hour) {
            return String.format(Locale.US, "%02d:%02d", hour24, minute)
        }
        val period = if (hour24 < 12) "ص" else "م"
        val h12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%02d:%02d %s", h12, minute, period)
    }

    fun isRamadan(year: Int, month: Int, day: Int): Boolean {
        return hijriYearMonthDay(year, month, day).second == 9
    }

    fun isRamadan(
        referenceTimeMillis: Long = System.currentTimeMillis(),
        timeZoneId: String = TimeZone.getDefault().id,
        dayOffset: Int = 0
    ): Boolean {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val cal = Calendar.getInstance(tz).apply {
            timeInMillis = referenceTimeMillis
            add(Calendar.DAY_OF_YEAR, dayOffset)
        }
        return isRamadan(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun hijriYearMonthDay(year: Int, month: Int, day: Int): Triple<Int, Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val localDate = java.time.LocalDate.of(year, month, day)
                val hijri = HijrahDate.from(localDate)
                val hDay = hijri.get(ChronoField.DAY_OF_MONTH)
                val hMonth = hijri.get(ChronoField.MONTH_OF_YEAR)
                val hYear = hijri.get(ChronoField.YEAR)
                return Triple(hYear, hMonth, hDay)
            } catch (_: Exception) {
                // Fall back to tabular Hijri calculation
            }
        }
        return tabularHijriYearMonthDay(year, month, day)
    }

    private fun formatHijriDateAr(year: Int, month: Int, day: Int): String {
        val (hYear, hMonth, hDay) = hijriYearMonthDay(year, month, day)
        return "$hDay ${hijriMonths[(hMonth - 1).coerceIn(0, 11)]} $hYear هـ"
    }

    private fun tabularHijriYearMonthDay(year: Int, month: Int, day: Int): Triple<Int, Int, Int> {
        val jd = julianDate(year, month, day) + 0.5
        val l = floor(jd - 1948439.5).toLong() + 10632L
        val n = (l - 1) / 10631L
        val l1 = l - 10631L * n + 354L
        val j = ((10985L - l1) / 5316L) * ((50L * l1) / 17719L) + (l1 / 5670L) * ((43L * l1) / 15238L)
        val l2 = l1 - ((30L - j) / 15L) * ((17719L * j) / 50L) - (j / 16L) * ((15238L * j) / 43L) + 29L
        val hMonth = ((24L * l2) / 709L).toInt().coerceIn(1, 12)
        val hDay = (l2 - (709L * hMonth) / 24L).toInt().coerceIn(1, 30)
        val hYear = (30L * n + j - 30L).toInt()
        return Triple(hYear, hMonth, hDay)
    }

    private fun nightPortion(angle: Double, night: Double, rule: HighLatitudeRule): Double = when (rule) {
        HighLatitudeRule.MIDNIGHT -> night / 2.0
        HighLatitudeRule.ONE_SEVENTH -> night / 7.0
        HighLatitudeRule.ANGLE_BASED -> night * (angle / 60.0)
    }

    private fun timeDiff(t1: Double, t2: Double): Double = fixHour(t2 - t1)

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private data class SunCoords(val declination: Double, val equationOfTime: Double)

    private fun sunPosition(jd: Double): SunCoords {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dSin(g) + 0.020 * dSin(2.0 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = dArctan2(dCos(e) * dSin(l), dCos(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = dArcsin(dSin(e) * dSin(l))
        return SunCoords(declination = decl, equationOfTime = eqt)
    }

    private fun computeMidDay(jd: Double, dayFraction: Double): Double {
        val eqt = sunPosition(jd + dayFraction).equationOfTime
        return fixHour(12.0 - eqt)
    }

    private fun computeSunAngleTime(
        jd: Double,
        dayFraction: Double,
        latitude: Double,
        angle: Double,
        ccw: Boolean
    ): Double {
        val decl = sunPosition(jd + dayFraction).declination
        val noon = computeMidDay(jd, dayFraction)
        val numerator = -dSin(angle) - dSin(decl) * dSin(latitude)
        val denominator = dCos(decl) * dCos(latitude)
        val cosVal = numerator / denominator
        if (abs(cosVal) > 1.0) return Double.NaN
        val t = dArccos(cosVal) / 15.0
        return noon + if (ccw) -t else t
    }

    private fun computeAsrTime(
        jd: Double,
        dayFraction: Double,
        latitude: Double,
        shadowFactor: Double
    ): Double {
        val decl = sunPosition(jd + dayFraction).declination
        val angle = -dArccot(shadowFactor + dTan(abs(latitude - decl)))
        return computeSunAngleTime(jd, dayFraction, latitude, angle, ccw = false)
    }

    private fun fixAngle(a: Double): Double {
        val res = a - 360.0 * floor(a / 360.0)
        return if (res < 0) res + 360.0 else res
    }

    private fun fixHour(h: Double): Double {
        if (h.isNaN()) return h
        val res = h - 24.0 * floor(h / 24.0)
        return if (res < 0) res + 24.0 else res
    }

    private fun dSin(deg: Double): Double = sin(deg * PI / 180.0)
    private fun dCos(deg: Double): Double = cos(deg * PI / 180.0)
    private fun dTan(deg: Double): Double = tan(deg * PI / 180.0)
    private fun dArcsin(x: Double): Double = asin(x.coerceIn(-1.0, 1.0)) * 180.0 / PI
    private fun dArccos(x: Double): Double = acos(x.coerceIn(-1.0, 1.0)) * 180.0 / PI
    private fun dArctan2(y: Double, x: Double): Double = atan2(y, x) * 180.0 / PI
    private fun dArccot(x: Double): Double = atan(1.0 / x) * 180.0 / PI
}
