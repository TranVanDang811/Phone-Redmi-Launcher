package com.dang.launcher.feature.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import com.dang.launcher.domain.model.WeatherInfo
import com.dang.launcher.domain.model.WeatherStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/**
 * Fetches real weather from Open-Meteo using either live approximate location
 * (ACCESS_COARSE_LOCATION) or a manual city name.
 * Never fabricates temperature when offline, unpermitted, or unconfigured.
 */
class WeatherRepository(private val context: Context) {

    fun hasLocationPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    suspend fun fetchWeather(locationQuery: String): WeatherInfo = withContext(Dispatchers.IO) {
        val trimmed = locationQuery.trim()
        if (trimmed.isEmpty()) {
            return@withContext WeatherInfo(status = WeatherStatus.UNAVAILABLE)
        }
        if (trimmed == USE_APPROXIMATE_LOCATION && !hasLocationPermission()) {
            return@withContext WeatherInfo(status = WeatherStatus.PERMISSION_REQUIRED)
        }
        if (!isNetworkAvailable()) {
            return@withContext WeatherInfo(
                status = WeatherStatus.ERROR,
                condition = "Không có mạng"
            )
        }

        val coords = if (trimmed == USE_APPROXIMATE_LOCATION) {
            readLiveApproximateCoordinates() ?: return@withContext WeatherInfo(
                status = WeatherStatus.ERROR,
                condition = "Bật Vị trí (GPS) trên máy"
            )
        } else {
            geocodeCity(trimmed) ?: return@withContext WeatherInfo(
                status = WeatherStatus.ERROR,
                condition = "Không tìm thấy nơi này"
            )
        }

        fetchForecast(
            latitude = coords.first,
            longitude = coords.second,
            displayLocation = coords.third
        ) ?: WeatherInfo(
            status = WeatherStatus.ERROR,
            condition = "Lỗi tải thời tiết"
        )
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    @SuppressLint("MissingPermission")
    private suspend fun readLiveApproximateCoordinates(): Triple<Double, Double, String>? {
        if (!hasLocationPermission()) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null

        val cached = runCatching {
            lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
        }.getOrNull()

        val thirtyMinutesMs = 30L * 60L * 1000L
        val location = if (cached != null && (System.currentTimeMillis() - cached.time) < thirtyMinutesMs) {
            cached
        } else {
            requestFreshLocation(lm) ?: cached
        } ?: return null

        val placeName = reverseGeocodeName(location.latitude, location.longitude)
        return Triple(location.latitude, location.longitude, placeName)
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFreshLocation(lm: LocationManager): Location? {
        val provider = when {
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> return null
        }

        return withTimeoutOrNull(6000L) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                suspendCancellableCoroutine { cont ->
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    runCatching {
                        lm.getCurrentLocation(
                            provider,
                            signal,
                            context.mainExecutor
                        ) { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            } else {
                suspendCancellableCoroutine { cont ->
                    val listener = object : LocationListener {
                        override fun onLocationChanged(location: Location) {
                            lm.removeUpdates(this)
                            if (cont.isActive) cont.resume(location)
                        }
                    }
                    cont.invokeOnCancellation { lm.removeUpdates(listener) }
                    runCatching {
                        @Suppress("DEPRECATION")
                        lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocodeName(lat: Double, lon: Double): String {
        if (!Geocoder.isPresent()) return "Vị trí hiện tại"
        return runCatching {
            val geocoder = Geocoder(context, Locale("vi", "VN"))
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            val addr = addresses?.firstOrNull()
            addr?.subAdminArea
                ?: addr?.locality
                ?: addr?.adminArea
                ?: "Vị trí hiện tại"
        }.getOrDefault("Vị trí hiện tại")
    }

    private fun geocodeCity(cityName: String): Triple<Double, Double, String>? {
        val encoded = URLEncoder.encode(cityName, "UTF-8")
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=vi&format=json"
        val body = httpGet(url) ?: return null
        return runCatching {
            val root = JSONObject(body)
            val results = root.optJSONArray("results") ?: return null
            if (results.length() == 0) return null
            val first = results.getJSONObject(0)
            Triple(
                first.getDouble("latitude"),
                first.getDouble("longitude"),
                first.optString("name", cityName)
            )
        }.getOrNull()
    }

    private fun fetchForecast(
        latitude: Double,
        longitude: Double,
        displayLocation: String
    ): WeatherInfo? {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$latitude&longitude=$longitude&current=temperature_2m,weather_code&timezone=auto"
        val body = httpGet(url) ?: return null
        return runCatching {
            val root = JSONObject(body)
            val current = root.getJSONObject("current")
            val temp = current.getDouble("temperature_2m").roundToInt()
            val code = current.getInt("weather_code")
            WeatherInfo(
                temperatureCelsius = temp,
                condition = mapWmoCodeToVietnamese(code),
                location = displayLocation,
                lastUpdatedMillis = System.currentTimeMillis(),
                status = WeatherStatus.READY
            )
        }.getOrNull()
    }

    private fun httpGet(urlString: String): String? {
        var connection: HttpURLConnection? = null
        return runCatching {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
            }
            if (connection!!.responseCode in 200..299) {
                connection!!.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        }.getOrNull().also {
            connection?.disconnect()
        }
    }

    companion object {
        const val USE_APPROXIMATE_LOCATION = "__APPROXIMATE_LOCATION__"

        fun mapWmoCodeToVietnamese(code: Int): String = when (code) {
            0 -> "Trời quang"
            1, 2 -> "Ít mây"
            3 -> "Nhiều mây"
            45, 48 -> "Sương mù"
            in 51..57 -> "Mưa phùn"
            in 61..67 -> "Có mưa"
            in 71..77 -> "Tuyết"
            in 80..82 -> "Mưa rào"
            in 95..99 -> "Có dông"
            else -> "Không rõ"
        }
    }
}
