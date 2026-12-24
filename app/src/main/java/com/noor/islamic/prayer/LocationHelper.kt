package com.noor.islamic.prayer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import kotlin.coroutines.resume

/** اسم مكان دقيق: الحي والمدينة والدولة. */
data class PlaceName(
    val district: String?,
    val city: String?,
    val country: String?
) {
    val display: String
        get() = listOfNotNull(
            district?.let { "حي $it" }, city, country
        ).joinToString("، ")
}

object LocationHelper {

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

    /**
     * تحديد دقيق: يستمع لـGPS والشبكة معًا حتى ٢٠ ثانية ويأخذ أدق قراءة،
     * ويتوقف مبكرًا عند دقة ٢٠ مترًا أو أفضل.
     */
    @Suppress("MissingPermission", "DEPRECATION")
    suspend fun fetchLocation(context: Context): Location? {
        if (!hasPermission(context)) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE)
            as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        ).filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
        if (providers.isEmpty()) {
            return runCatching {
                manager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
            }.getOrNull()
        }
        val best = withTimeoutOrNull(20_000) {
            suspendCancellableCoroutine<Location?> { cont ->
                var bestSoFar: Location? = providers.mapNotNull {
                    runCatching { manager.getLastKnownLocation(it) }.getOrNull()
                }.filter { System.currentTimeMillis() - it.time < 120_000 }
                    .minByOrNull { if (it.hasAccuracy()) it.accuracy else Float.MAX_VALUE }
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        val current = bestSoFar
                        if (current == null ||
                            (location.hasAccuracy() &&
                                (!current.hasAccuracy() ||
                                    location.accuracy < current.accuracy))
                        ) {
                            bestSoFar = location
                        }
                        if (location.hasAccuracy() && location.accuracy <= 20f) {
                            providers.forEach {
                                runCatching { manager.removeUpdates(this) }
                            }
                            if (cont.isActive) cont.resume(bestSoFar)
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(
                        provider: String?, status: Int, extras: Bundle?
                    ) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }
                cont.invokeOnCancellation {
                    runCatching { manager.removeUpdates(listener) }
                }
                providers.forEach { provider ->
                    runCatching {
                        manager.requestLocationUpdates(
                            provider, 1000L, 0f, listener, Looper.getMainLooper())
                    }
                }
            }
        }
        if (best != null) return best
        return providers.mapNotNull {
            runCatching { manager.getLastKnownLocation(it) }.getOrNull()
        }.minByOrNull { if (it.hasAccuracy()) it.accuracy else Float.MAX_VALUE }
    }

    /**
     * ترميز عكسي دقيق بالحي: Geocoder الجهاز بالعربية أولًا،
     * ثم OpenStreetMap Nominatim عند الحاجة (يحتاج إنترنت).
     */
    suspend fun reverseGeocode(
        context: Context, latitude: Double, longitude: Double
    ): PlaceName? = withContext(Dispatchers.IO) {
        geocoderPlace(context, latitude, longitude)
            ?: nominatimPlace(latitude, longitude)
    }

    private fun cleanDistrict(raw: String?): String? {
        val value = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return value.removePrefix("حي ").removePrefix("حى ").trim()
            .takeIf { it.isNotBlank() && !it.all { ch -> ch.isDigit() } }
    }

    private suspend fun geocoderPlace(
        context: Context, latitude: Double, longitude: Double
    ): PlaceName? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale("ar"))
        val address: Address? = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(latitude, longitude, 1) { list ->
                        if (cont.isActive) cont.resume(list.firstOrNull())
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
            }
        } catch (e: Exception) { null }
        address ?: return null
        val district = cleanDistrict(address.subLocality)
            ?: cleanDistrict(address.thoroughfare)
        val city = address.locality ?: address.subAdminArea ?: address.adminArea
        val country = address.countryName
        if (district == null && city == null) return null
        return PlaceName(district, city, country)
    }

    private fun nominatimPlace(latitude: Double, longitude: Double): PlaceName? {
        return try {
            val url = URL(
                "https://nominatim.openstreetmap.org/reverse?format=jsonv2" +
                    "&lat=$latitude&lon=$longitude&zoom=16&accept-language=ar")
            val conn = url.openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "ZadAlMumin/3.8 (charity app)")
            conn.connectTimeout = 8000; conn.readTimeout = 8000
            val text = conn.inputStream.bufferedReader().readText()
            val address = JSONObject(text).optJSONObject("address") ?: return null
            fun field(vararg keys: String): String? =
                keys.firstNotNullOfOrNull {
                    address.optString(it).takeIf { v -> v.isNotBlank() }
                }
            val district = cleanDistrict(field(
                "suburb", "neighbourhood", "quarter", "city_district", "district"))
            val city = field("city", "town", "village", "municipality", "county", "state")
            val country = field("country")
            if (district == null && city == null) null
            else PlaceName(district, city, country)
        } catch (e: Exception) { null }
    }
}
