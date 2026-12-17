package com.example.data.network

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.model.WeatherCondition
import com.example.model.WeatherInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import java.util.concurrent.TimeUnit

data class DeviceGeoSnapshot(
    val country: String = "",
    val countryCode: String = "",
    val city: String = "",
    val publicIp: String = "",
    val isp: String = "",
    val timezone: String = "",
)

object WeatherLocationService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }
    @Volatile
    private var cachedGeo: DeviceGeoSnapshot? = null
    @Volatile
    private var cachedGeoFetchedMs: Long = 0L

    fun cachedTimezoneId(): String = cachedGeo?.timezone?.takeIf { it.isNotBlank() }.orEmpty()

    suspend fun fetchDeviceGeoSnapshot(forceRefresh: Boolean = false): DeviceGeoSnapshot? = withContext(Dispatchers.IO) {
        val existing = cachedGeo
        val now = System.currentTimeMillis()
        if (!forceRefresh && existing != null && (now - cachedGeoFetchedMs) < 30 * 60_000L) {
            return@withContext existing
        }
        val primary = runCatching {
            val req = Request.Builder().url("https://ipwho.is/").get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val obj = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val ok = obj["success"]?.jsonPrimitive?.content?.toBooleanStrictOrNull() ?: true
                if (!ok) return@use null
                DeviceGeoSnapshot(
                    country = obj["country"]?.jsonPrimitive?.content.orEmpty().trim(),
                    countryCode = obj["country_code"]?.jsonPrimitive?.content.orEmpty().trim().uppercase(Locale.ROOT),
                    city = obj["city"]?.jsonPrimitive?.content.orEmpty().trim(),
                    publicIp = obj["ip"]?.jsonPrimitive?.content.orEmpty().trim(),
                    isp = obj["connection"]?.jsonObject?.get("isp")?.jsonPrimitive?.content.orEmpty().trim(),
                    timezone = obj["timezone"]?.jsonObject?.get("id")?.jsonPrimitive?.content.orEmpty()
                        .ifBlank { java.util.TimeZone.getDefault().id },
                )
            }
        }.getOrNull()

        val resolved = primary ?: runCatching {
            val req = Request.Builder()
                .url("https://ipapi.co/json/")
                .header("User-Agent", "Plexo-Android/1.4")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val obj = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val cityVal = obj["city"]?.jsonPrimitive?.content.orEmpty().trim()
                val countryVal = obj["country_name"]?.jsonPrimitive?.content.orEmpty().trim()
                val tzVal = obj["timezone"]?.jsonPrimitive?.content.orEmpty().trim()
                if (cityVal.isBlank() && countryVal.isBlank() && tzVal.isBlank()) return@use null
                DeviceGeoSnapshot(
                    country = countryVal,
                    countryCode = obj["country_code"]?.jsonPrimitive?.content.orEmpty().trim().uppercase(Locale.ROOT),
                    city = cityVal,
                    publicIp = obj["ip"]?.jsonPrimitive?.content.orEmpty().trim(),
                    isp = obj["org"]?.jsonPrimitive?.content.orEmpty().trim(),
                    timezone = tzVal.ifBlank { java.util.TimeZone.getDefault().id },
                )
            }
        }.getOrNull()

        if (resolved != null) {
            cachedGeo = resolved
            cachedGeoFetchedMs = now
            resolved
        } else {
            existing
        }
    }

    suspend fun fetchLiveWeatherAndLocation(context: Context): WeatherInfo? = withContext(Dispatchers.IO) {
        var lat: Double? = null
        var lon: Double? = null
        var city = ""
        var country = ""
        var detectedTimezoneId = java.util.TimeZone.getDefault().id

        // 1) Use coarse device location only if already granted (never blocks TVs without GPS)
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCoarse) {
            runCatching {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                val providers = lm?.getProviders(true).orEmpty()
                val bestLoc = providers.mapNotNull { p ->
                    runCatching { lm?.getLastKnownLocation(p) }.getOrNull()
                }.maxByOrNull { it.time }
                if (bestLoc != null) {
                    val locLat = bestLoc.latitude
                    val locLon = bestLoc.longitude
                    lat = locLat
                    lon = locLon
                    @Suppress("DEPRECATION")
                    val addr = runCatching {
                        Geocoder(context, Locale.getDefault()).getFromLocation(locLat, locLon, 1)?.firstOrNull()
                    }.getOrNull()
                    if (addr != null) {
                        city = addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: ""
                        country = addr.countryName ?: ""
                    }
                }
            }
        }

        // 2) IP geolocation lookup (reliable on Android TV, Fire TV, Ethernet & phones without GPS)
        if (lat == null || lon == null || city.isBlank()) {
            var geoOk = false
            runCatching {
                val req = Request.Builder().url("https://ipwho.is/").get().build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val obj = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                        val ok = obj["success"]?.jsonPrimitive?.content?.toBooleanStrictOrNull() ?: true
                        if (ok) {
                            geoOk = true
                            if (lat == null) lat = obj["latitude"]?.jsonPrimitive?.doubleOrNull
                            if (lon == null) lon = obj["longitude"]?.jsonPrimitive?.doubleOrNull
                            if (city.isBlank()) city = obj["city"]?.jsonPrimitive?.content.orEmpty()
                            if (country.isBlank()) country = obj["country"]?.jsonPrimitive?.content.orEmpty()
                            val ipTz = obj["timezone"]?.jsonObject?.get("id")?.jsonPrimitive?.content.orEmpty()
                            if (ipTz.isNotBlank()) detectedTimezoneId = ipTz
                            cachedGeo = DeviceGeoSnapshot(
                                country = country,
                                countryCode = obj["country_code"]?.jsonPrimitive?.content.orEmpty().trim().uppercase(Locale.ROOT),
                                city = city,
                                publicIp = obj["ip"]?.jsonPrimitive?.content.orEmpty().trim(),
                                isp = obj["connection"]?.jsonObject?.get("isp")?.jsonPrimitive?.content.orEmpty().trim(),
                                timezone = detectedTimezoneId,
                            )
                            cachedGeoFetchedMs = System.currentTimeMillis()
                        }
                    }
                }
            }
            if (!geoOk) {
                runCatching {
                    val req = Request.Builder()
                        .url("https://ipapi.co/json/")
                        .header("User-Agent", "Plexo-Android/1.4")
                        .get()
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val obj = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                            if (lat == null) lat = obj["latitude"]?.jsonPrimitive?.doubleOrNull
                            if (lon == null) lon = obj["longitude"]?.jsonPrimitive?.doubleOrNull
                            if (city.isBlank()) city = obj["city"]?.jsonPrimitive?.content.orEmpty()
                            if (country.isBlank()) country = obj["country_name"]?.jsonPrimitive?.content.orEmpty()
                            val ipTz = obj["timezone"]?.jsonPrimitive?.content.orEmpty()
                            if (ipTz.isNotBlank()) detectedTimezoneId = ipTz
                            cachedGeo = DeviceGeoSnapshot(
                                country = country,
                                countryCode = obj["country_code"]?.jsonPrimitive?.content.orEmpty().trim().uppercase(Locale.ROOT),
                                city = city,
                                publicIp = obj["ip"]?.jsonPrimitive?.content.orEmpty().trim(),
                                isp = obj["org"]?.jsonPrimitive?.content.orEmpty().trim(),
                                timezone = detectedTimezoneId,
                            )
                            cachedGeoFetchedMs = System.currentTimeMillis()
                        }
                    }
                }
            }
        }

        val finalLat = lat ?: return@withContext null
        val finalLon = lon ?: return@withContext null

        // 3) Live Open-Meteo weather query (zero API key required)
        runCatching {
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$finalLat&longitude=$finalLon&current=temperature_2m,weather_code&timezone=auto"
            val req = Request.Builder().url(url).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val current = root["current"]?.jsonObject ?: return@withContext null
                val temp = current["temperature_2m"]?.jsonPrimitive?.doubleOrNull?.toInt() ?: return@withContext null
                val code = current["weather_code"]?.jsonPrimitive?.intOrNull ?: 0
                val meteoTz = root["timezone"]?.jsonPrimitive?.content.orEmpty()
                val finalTz = meteoTz.ifBlank { detectedTimezoneId }
                WeatherInfo(
                    city = city.ifBlank { country }.ifBlank { "Local" },
                    country = country,
                    temperatureC = temp,
                    condition = mapWmoCode(code),
                    timezoneId = finalTz,
                    fetchedAtMs = System.currentTimeMillis(),
                )
            }
        }.getOrNull()
    }

    fun mapWmoCode(code: Int): WeatherCondition {
        return when (code) {
            0, 1 -> WeatherCondition.CLEAR
            2, 3 -> WeatherCondition.CLOUDY
            45, 48 -> WeatherCondition.FOG
            in 51..67, in 80..82 -> WeatherCondition.RAIN
            in 71..77, 85, 86 -> WeatherCondition.SNOW
            in 95..99 -> WeatherCondition.STORM
            else -> WeatherCondition.CLOUDY
        }
    }
}
