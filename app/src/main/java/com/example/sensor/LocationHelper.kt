package com.example.sensor

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import com.example.data.model.CityLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

sealed class LocationResult {
    data class Success(
        val location: CityLocation,
        val countryCode: String? = null
    ) : LocationResult()

    data class Error(val messageAr: String) : LocationResult()
}

class LocationHelper(private val context: Context) {

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(): LocationResult = withContext(Dispatchers.IO) {
        try {
            val fusedLocation = withTimeoutOrNull(8_000L) {
                fetchFromFusedClient()
            }
            val androidLocation = fusedLocation ?: fetchFromPlatformLocationManager()
                ?: return@withContext LocationResult.Error(
                    "تعذّر تحديد الموقع الحالي. تأكد من تفعيل خدمة الموقع GPS أو اختر مدينتك من القائمة."
                )

            val resolved = resolveCityCountry(
                androidLocation.latitude,
                androidLocation.longitude
            )

            LocationResult.Success(
                location = CityLocation(
                    nameAr = resolved.first,
                    countryAr = resolved.second,
                    latitude = androidLocation.latitude,
                    longitude = androidLocation.longitude,
                    timeZoneId = TimeZone.getDefault().id,
                    isGpsDetected = true
                ),
                countryCode = resolved.third
            )
        } catch (_: SecurityException) {
            LocationResult.Error("يرجى منح إذن الوصول للموقع لتحديد مدينتك وضبط المواقيت بدقة.")
        } catch (e: Exception) {
            LocationResult.Error("حدث خطأ أثناء تحديد الموقع: ${e.localizedMessage ?: "غير معروف"}")
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFromFusedClient(): Location? = suspendCancellableCoroutine { cont ->
        try {
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        if (cont.isActive) cont.resume(loc)
                    } else {
                        fusedClient.lastLocation
                            .addOnSuccessListener { last -> if (cont.isActive) cont.resume(last) }
                            .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                    }
                }
                .addOnFailureListener {
                    fusedClient.lastLocation
                        .addOnSuccessListener { last -> if (cont.isActive) cont.resume(last) }
                        .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                }
        } catch (_: Exception) {
            if (cont.isActive) cont.resume(null)
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchFromPlatformLocationManager(): Location? {
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            providers.mapNotNull { provider ->
                runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            }.maxByOrNull { it.time }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun resolveCityCountry(lat: Double, lon: Double): Triple<String, String, String?> {
        return try {
            val geocoder = Geocoder(context, Locale("ar"))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(4_000L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lon, 1) { addresses ->
                            val addr = addresses.firstOrNull()
                            val city = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: "موقعك الحالي"
                            val country = addr?.countryName ?: "تحديد تلقائي GPS"
                            if (cont.isActive) cont.resume(Triple(city, country, addr?.countryCode))
                        }
                    }
                } ?: Triple("موقعك الحالي", String.format(Locale.US, "%.2f°, %.2f°", lat, lon), null)
            } else {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(lat, lon, 1)
                val addr = addresses?.firstOrNull()
                val city = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: "موقعك الحالي"
                val country = addr?.countryName ?: "تحديد تلقائي GPS"
                Triple(city, country, addr?.countryCode)
            }
        } catch (_: Exception) {
            Triple("موقعك الحالي", String.format(Locale.US, "%.2f°, %.2f°", lat, lon), null)
        }
    }
}
