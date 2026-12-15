package com.example.data.remote

import com.example.data.model.CalculationMethod
import com.example.data.model.CityLocation
import com.example.data.model.JuristicMethod
import com.example.data.model.OnlinePrayerCache
import com.example.data.model.PrayerType
import com.example.domain.PrayerTimesCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

sealed class OnlineSyncResult {
    data class Success(
        val cache: OnlinePrayerCache,
        val resolvedLocation: CityLocation? = null
    ) : OnlineSyncResult()

    data class Error(val messageAr: String) : OnlineSyncResult()
}

class OnlinePrayerTimesService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()
) {

    suspend fun fetchTimingsByCoordinates(
        location: CityLocation,
        method: CalculationMethod,
        juristic: JuristicMethod,
        referenceMillis: Long = System.currentTimeMillis()
    ): OnlineSyncResult = withContext(Dispatchers.IO) {
        val dateSegment = formatApiDate(referenceMillis, location.timeZoneId)
        val url = "https://api.aladhan.com/v1/timings/$dateSegment".toHttpUrl().newBuilder()
            .addQueryParameter("latitude", String.format(Locale.US, "%.6f", location.latitude))
            .addQueryParameter("longitude", String.format(Locale.US, "%.6f", location.longitude))
            .addQueryParameter("method", method.aladhanMethodId.toString())
            .addQueryParameter("school", if (juristic == JuristicMethod.HANAFI) "1" else "0")
            .build()

        executeAndParse(
            url = url.toString(),
            fallbackLocation = location,
            method = method,
            juristic = juristic,
            referenceMillis = referenceMillis
        )
    }

    suspend fun fetchRegionByCityQuery(
        cityName: String,
        countryName: String,
        method: CalculationMethod,
        juristic: JuristicMethod,
        referenceMillis: Long = System.currentTimeMillis()
    ): OnlineSyncResult = withContext(Dispatchers.IO) {
        val cleanCity = cityName.trim()
        val cleanCountry = countryName.trim()
        if (cleanCity.isEmpty()) {
            return@withContext OnlineSyncResult.Error("يرجى إدخال اسم المدينة أولاً")
        }

        val dateSegment = formatApiDate(referenceMillis, TimeZone.getDefault().id)
        val urlBuilder = "https://api.aladhan.com/v1/timingsByCity/$dateSegment".toHttpUrl().newBuilder()
            .addQueryParameter("city", cleanCity)
            .addQueryParameter("method", method.aladhanMethodId.toString())
            .addQueryParameter("school", if (juristic == JuristicMethod.HANAFI) "1" else "0")
        if (cleanCountry.isNotEmpty()) {
            urlBuilder.addQueryParameter("country", cleanCountry)
        } else {
            urlBuilder.addQueryParameter("country", cleanCity)
        }

        executeAndParse(
            url = urlBuilder.build().toString(),
            fallbackLocation = null,
            cityLabelOverride = cleanCity,
            countryLabelOverride = cleanCountry.ifEmpty { "تحديد أونلاين" },
            method = method,
            juristic = juristic,
            referenceMillis = referenceMillis
        )
    }

    private fun executeAndParse(
        url: String,
        fallbackLocation: CityLocation?,
        cityLabelOverride: String? = null,
        countryLabelOverride: String? = null,
        method: CalculationMethod,
        juristic: JuristicMethod,
        referenceMillis: Long
    ): OnlineSyncResult {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return OnlineSyncResult.Error("تعذر جلب المواقيت أونلاين (رمز ${response.code})")
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return OnlineSyncResult.Error("استجابة فارغة من خادم المواقيت")
                }

                val root = JSONObject(body)
                val data = root.optJSONObject("data")
                    ?: return OnlineSyncResult.Error("لم يتم العثور على بيانات للمنطقة المطلوبة")
                val timings = data.optJSONObject("timings")
                    ?: return OnlineSyncResult.Error("صيغة المواقيت غير صالحة")
                val meta = data.optJSONObject("meta")

                val resolvedLat = meta?.optDouble("latitude", fallbackLocation?.latitude ?: 0.0)
                    ?: (fallbackLocation?.latitude ?: 0.0)
                val resolvedLon = meta?.optDouble("longitude", fallbackLocation?.longitude ?: 0.0)
                    ?: (fallbackLocation?.longitude ?: 0.0)
                val resolvedTz = meta?.optString("timezone", "")
                    ?.takeIf { it.isNotBlank() }
                    ?: (fallbackLocation?.timeZoneId ?: TimeZone.getDefault().id)

                val resolvedLocation = fallbackLocation ?: CityLocation(
                    nameAr = cityLabelOverride ?: "منطقة مخصصة",
                    countryAr = countryLabelOverride ?: resolvedTz,
                    latitude = resolvedLat,
                    longitude = resolvedLon,
                    timeZoneId = resolvedTz,
                    isGpsDetected = false
                )

                val authorityName = meta?.optJSONObject("method")
                    ?.optString("name", "")
                    ?.takeIf { it.isNotBlank() }
                    ?: method.arabicName

                val mappedTimings = linkedMapOf<String, String>()
                parseCleanHm(timings.optString("Fajr"))?.let { mappedTimings[PrayerType.FAJR.id] = it }
                parseCleanHm(timings.optString("Sunrise"))?.let { mappedTimings[PrayerType.SUNRISE.id] = it }
                parseCleanHm(timings.optString("Dhuhr"))?.let { mappedTimings[PrayerType.DHUHR.id] = it }
                parseCleanHm(timings.optString("Asr"))?.let { mappedTimings[PrayerType.ASR.id] = it }
                parseCleanHm(timings.optString("Maghrib"))?.let { mappedTimings[PrayerType.MAGHRIB.id] = it }
                parseCleanHm(timings.optString("Isha"))?.let { mappedTimings[PrayerType.ISHA.id] = it }

                if (mappedTimings.size < 6) {
                    return OnlineSyncResult.Error("بعض مواقيت الصلاة غير مكتملة في استجابة الخادم")
                }

                val dateKey = formatLocalDateKey(referenceMillis, resolvedLocation.timeZoneId)
                val locKey = PrayerTimesCalculator.locationKeyFor(resolvedLocation, method, juristic)

                OnlineSyncResult.Success(
                    cache = OnlinePrayerCache(
                        dateKey = dateKey,
                        locationKey = locKey,
                        lastSyncedMillis = System.currentTimeMillis(),
                        authorityName = authorityName,
                        timingsHm = mappedTimings
                    ),
                    resolvedLocation = if (fallbackLocation == null) resolvedLocation else null
                )
            }
        } catch (_: Exception) {
            OnlineSyncResult.Error("تعذر الاتصال بالإنترنت؛ يستمر التطبيق بالحساب الفلكي المحلي")
        }
    }

    private fun parseCleanHm(raw: String): String? {
        val match = Regex("(\\d{1,2}):(\\d{2})").find(raw) ?: return null
        val h = match.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: return null
        val m = match.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: return null
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    private fun formatApiDate(millis: Long, timeZoneId: String): String {
        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone(timeZoneId)
        }
        return sdf.format(Date(millis))
    }

    private fun formatLocalDateKey(millis: Long, timeZoneId: String): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone(timeZoneId)
        }
        return sdf.format(Date(millis))
    }
}
