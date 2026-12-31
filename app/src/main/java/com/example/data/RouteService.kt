package com.example.data

import com.example.BuildConfig
import com.example.model.GeoCoordinate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** A route along real roads: the line to draw, its length in metres and the driving time in seconds. */
data class RoadRoute(val points: List<GeoCoordinate>, val meters: Double, val seconds: Double) {
    val km get() = meters / 1000
    val minutes get() = Math.round(seconds / 60).toInt().coerceAtLeast(1)
}

/**
 * Road routes from an OSRM server (ROUTER_URL in .env). The default is OSRM's public demo server, which is
 * fine for testing but has no uptime promise and asks for light use: run your own OSRM or use a paid
 * router before launch. When no route comes back, the maps fall back to a straight guide line.
 */
object RouteService {
    private val cache = ConcurrentHashMap<String, RoadRoute>()

    fun parseOsrm(json: String): RoadRoute? {
        return runCatching {
            val root = JSONObject(json)
            if (root.optString("code") != "Ok") return null
            val route = root.getJSONArray("routes").getJSONObject(0)
            val coords = route.getJSONObject("geometry").getJSONArray("coordinates")
            val points = (0 until coords.length()).map { i -> coords.getJSONArray(i).let { GeoCoordinate(it.getDouble(1), it.getDouble(0)) } }
            if (points.size < 2) null else RoadRoute(points, route.optDouble("distance", 0.0), route.optDouble("duration", 0.0))
        }.getOrNull()
    }

    suspend fun road(from: GeoCoordinate, to: GeoCoordinate, baseUrl: String = BuildConfig.ROUTER_URL): RoadRoute? {
        if (baseUrl.isBlank() || !baseUrl.startsWith("https://")) return null
        val key = String.format(Locale.US, "%.5f,%.5f;%.5f,%.5f", from.lng, from.lat, to.lng, to.lat)
        cache[key]?.let { return it }
        val route = withContext(Dispatchers.IO) {
            runCatching {
                val connection = URL("${baseUrl.trimEnd('/')}/route/v1/driving/$key?overview=full&geometries=geojson").openConnection() as HttpURLConnection
                connection.connectTimeout = 8_000
                connection.readTimeout = 8_000
                connection.setRequestProperty("User-Agent", "TerbDelivery/${BuildConfig.VERSION_NAME}")
                try {
                    if (connection.responseCode == 200) parseOsrm(connection.inputStream.bufferedReader().use { it.readText() }) else null
                } finally { connection.disconnect() }
            }.getOrNull()
        }
        return route?.also { cache[key] = it }
    }
}
