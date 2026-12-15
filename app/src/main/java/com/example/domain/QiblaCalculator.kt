package com.example.domain

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object QiblaCalculator {
    // Kaaba coordinates in Makkah Al-Mukarramah
    private const val KAABA_LAT = 21.422487
    private const val KAABA_LON = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0

    /**
     * Returns Qibla bearing in degrees clockwise from True North [0, 360).
     */
    fun calculateBearing(latitude: Double, longitude: Double): Double {
        val lat1 = Math.toRadians(latitude)
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lon2 = Math.toRadians(KAABA_LON)

        val dLon = lon2 - lon1
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val bearingRad = atan2(y, x)
        val bearingDeg = (Math.toDegrees(bearingRad) + 360.0) % 360.0
        return bearingDeg
    }

    /**
     * Returns Haversine great-circle distance to the Kaaba in kilometers.
     */
    fun distanceToKaabaKm(latitude: Double, longitude: Double): Int {
        val dLat = Math.toRadians(KAABA_LAT - latitude)
        val dLon = Math.toRadians(KAABA_LON - longitude)
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LAT)

        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (EARTH_RADIUS_KM * c).roundToInt()
    }

    /**
     * Shortest signed angular delta in [-180, +180] between device azimuth and Qibla bearing.
     */
    fun shortestAngleDelta(currentAzimuth: Float, qiblaBearing: Double): Float {
        var delta = ((qiblaBearing - currentAzimuth + 540.0) % 360.0) - 180.0
        if (delta == -180.0) delta = 180.0
        return delta.toFloat()
    }

    fun cardinalDirectionAr(bearingDeg: Double): String {
        val norm = ((bearingDeg % 360.0) + 360.0) % 360.0
        return when {
            norm < 22.5 || norm >= 337.5 -> "الشمال"
            norm < 67.5 -> "الشمال الشرقي"
            norm < 112.5 -> "الشرق"
            norm < 157.5 -> "الجنوب الشرقي"
            norm < 202.5 -> "الجنوب"
            norm < 247.5 -> "الجنوب الغربي"
            norm < 292.5 -> "الغرب"
            else -> "الشمال الغربي"
        }
    }
}
