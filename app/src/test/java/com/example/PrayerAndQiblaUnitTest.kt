package com.example

import com.example.data.model.BuiltInCities
import com.example.data.model.CalculationMethod
import com.example.data.model.HighLatitudeRule
import com.example.data.model.JuristicMethod
import com.example.domain.PrayerTimesCalculator
import com.example.domain.QiblaCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PrayerAndQiblaUnitTest {

    @Test
    fun `prayer times are strictly chronological for Makkah`() {
        val makkah = BuiltInCities.all.first { it.nameAr == "مكة المكرمة" }
        val cal = Calendar.getInstance(TimeZone.getTimeZone(makkah.timeZoneId)).apply {
            set(2026, Calendar.NOVEMBER, 17, 10, 0, 0)
        }
        val schedule = PrayerTimesCalculator.calculateForDate(
            location = makkah,
            calculationMethod = CalculationMethod.UMM_AL_QURA,
            juristicMethod = JuristicMethod.SHAFI,
            highLatitudeRule = HighLatitudeRule.ANGLE_BASED,
            use24HourFormat = true,
            referenceTimeMillis = cal.timeInMillis
        )

        assertEquals(6, schedule.entries.size)
        for (i in 0 until schedule.entries.size - 1) {
            assertTrue(
                "Expected ${schedule.entries[i].type} before ${schedule.entries[i + 1].type}",
                schedule.entries[i].triggerTimeMillis < schedule.entries[i + 1].triggerTimeMillis
            )
        }
        val fajrHour = schedule.entries[0].hour
        assertTrue("Fajr hour should be 4 or 5, was $fajrHour", fajrHour in 4..5)
        val dhuhrHour = schedule.entries[2].hour
        assertTrue("Dhuhr hour should be 11 or 12, was $dhuhrHour", dhuhrHour in 11..12)
    }

    @Test
    fun `qibla bearing and distance are astronomically accurate`() {
        val cairoBearing = QiblaCalculator.calculateBearing(30.0444, 31.2357)
        assertTrue("Cairo Qibla should be ~136°, was $cairoBearing", cairoBearing in 134.0..138.0)

        val londonBearing = QiblaCalculator.calculateBearing(51.5072, -0.1276)
        assertTrue("London Qibla should be ~119°, was $londonBearing", londonBearing in 117.0..121.0)

        val nyBearing = QiblaCalculator.calculateBearing(40.7128, -74.0060)
        assertTrue("NY Qibla should be ~58.5°, was $nyBearing", nyBearing in 56.0..61.0)

        val makkahDist = QiblaCalculator.distanceToKaabaKm(21.4225, 39.8262)
        assertTrue("Makkah distance should be <= 1 km, was $makkahDist", makkahDist <= 1)
    }

    @Test
    fun `dhikr timer skips quiet night hours when enabled`() {
        val lateNight = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 17, 23, 15, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nextWithQuiet = com.example.alarm.DhikrReminderScheduler.computeNextPeriodicTrigger(
            nowMillis = lateNight.timeInMillis,
            intervalMinutes = 30,
            quietNightEnabled = true
        )
        val resultCal = Calendar.getInstance().apply { timeInMillis = nextWithQuiet }
        assertEquals(5, resultCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, resultCal.get(Calendar.MINUTE))

        val daytime = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 17, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nextDaytime = com.example.alarm.DhikrReminderScheduler.computeNextPeriodicTrigger(
            nowMillis = daytime.timeInMillis,
            intervalMinutes = 30,
            quietNightEnabled = true
        )
        assertEquals(daytime.timeInMillis + 30 * 60_000L, nextDaytime)
    }

    @Test
    fun `manual minute offsets and DST adjust calculated prayer trigger times`() {
        val makkah = BuiltInCities.all.first { it.nameAr == "مكة المكرمة" }
        val cal = Calendar.getInstance(TimeZone.getTimeZone(makkah.timeZoneId)).apply {
            set(2026, Calendar.NOVEMBER, 17, 10, 0, 0)
        }
        val baseline = PrayerTimesCalculator.calculateForDate(
            location = makkah,
            calculationMethod = CalculationMethod.UMM_AL_QURA,
            juristicMethod = JuristicMethod.SHAFI,
            highLatitudeRule = HighLatitudeRule.ANGLE_BASED,
            use24HourFormat = true,
            referenceTimeMillis = cal.timeInMillis
        )
        val offsets = com.example.data.model.ManualPrayerOffsets(
            fajrMinutes = 5,
            dhuhrMinutes = -3,
            dstOffsetMinutes = 60
        )
        val adjusted = PrayerTimesCalculator.calculateForDate(
            location = makkah,
            calculationMethod = CalculationMethod.UMM_AL_QURA,
            juristicMethod = JuristicMethod.SHAFI,
            highLatitudeRule = HighLatitudeRule.ANGLE_BASED,
            use24HourFormat = true,
            referenceTimeMillis = cal.timeInMillis,
            manualOffsets = offsets
        )

        val baseFajrMin = baseline.entries[0].hour * 60 + baseline.entries[0].minute
        val adjFajrMin = adjusted.entries[0].hour * 60 + adjusted.entries[0].minute
        assertEquals((baseFajrMin + 65) % 1440, adjFajrMin)

        val baseDhuhrMin = baseline.entries[2].hour * 60 + baseline.entries[2].minute
        val adjDhuhrMin = adjusted.entries[2].hour * 60 + adjusted.entries[2].minute
        assertEquals((baseDhuhrMin + 57) % 1440, adjDhuhrMin)
    }

    @Test
    fun `online cached regional timings override base calculation when matching and apply offsets`() {
        val cairo = BuiltInCities.all.first { it.nameAr == "القاهرة" }
        val cal = Calendar.getInstance(TimeZone.getTimeZone(cairo.timeZoneId)).apply {
            set(2026, Calendar.NOVEMBER, 17, 10, 0, 0)
        }
        val locKey = PrayerTimesCalculator.locationKeyFor(
            cairo,
            CalculationMethod.EGYPT,
            JuristicMethod.SHAFI
        )
        val cache = com.example.data.model.OnlinePrayerCache(
            dateKey = "2026-11-17",
            locationKey = locKey,
            lastSyncedMillis = cal.timeInMillis,
            authorityName = "Egyptian General Authority",
            timingsHm = mapOf(
                "fajr" to "04:55",
                "sunrise" to "06:22",
                "dhuhr" to "11:40",
                "asr" to "14:38",
                "maghrib" to "16:58",
                "isha" to "18:18"
            )
        )
        val result = PrayerTimesCalculator.calculateForDate(
            location = cairo,
            calculationMethod = CalculationMethod.EGYPT,
            juristicMethod = JuristicMethod.SHAFI,
            highLatitudeRule = HighLatitudeRule.ANGLE_BASED,
            use24HourFormat = true,
            referenceTimeMillis = cal.timeInMillis,
            manualOffsets = com.example.data.model.ManualPrayerOffsets(maghribMinutes = 2),
            onlineCache = cache,
            useOnlineCacheIfMatching = true
        )
        assertEquals("04:55", result.entries[0].formattedTime)
        assertEquals("17:00", result.entries[4].formattedTime)
    }

    @Test
    fun `default city is Cairo Egypt with accurate chronological Egypt survey prayer times`() {
        val defaultCity = BuiltInCities.defaultCity
        assertEquals("القاهرة", defaultCity.nameAr)
        assertEquals("مصر", defaultCity.countryAr)
        assertEquals("Africa/Cairo", defaultCity.timeZoneId)

        val cal = Calendar.getInstance(TimeZone.getTimeZone(defaultCity.timeZoneId)).apply {
            set(2026, Calendar.NOVEMBER, 17, 10, 0, 0)
        }
        val schedule = PrayerTimesCalculator.calculateForDate(
            location = defaultCity,
            calculationMethod = CalculationMethod.EGYPT,
            juristicMethod = JuristicMethod.SHAFI,
            highLatitudeRule = HighLatitudeRule.ANGLE_BASED,
            use24HourFormat = true,
            referenceTimeMillis = cal.timeInMillis
        )
        assertEquals(6, schedule.entries.size)
        for (i in 0 until schedule.entries.size - 1) {
            assertTrue(
                schedule.entries[i].triggerTimeMillis < schedule.entries[i + 1].triggerTimeMillis
            )
        }
    }
}
