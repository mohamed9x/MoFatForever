package com.example.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAG = "MosqueFinderApi"

data class MosquePlace(
    val id: String,
    val name: String,
    val address: String,
    val lat: Double,
    val lon: Double,
    val distanceMeters: Double,
    val bearingDeg: Double
) {
    val distanceLabel: String
        get() = if (distanceMeters < 1000.0) {
            "${distanceMeters.roundToInt()} م"
        } else {
            String.format("%.2f كم", distanceMeters / 1000.0)
        }

    val walkMinutes: Int
        get() = (distanceMeters / 75.0).roundToInt().coerceAtLeast(1)

    val driveMinutes: Int
        get() = (distanceMeters / 550.0).roundToInt().coerceAtLeast(1)

    val directionArabic: String
        get() = when (((bearingDeg + 22.5) % 360.0).toInt() / 45) {
            0 -> "الشمال"
            1 -> "الشمال الشرقي"
            2 -> "الشرق"
            3 -> "الجنوب الشرقي"
            4 -> "الجنوب"
            5 -> "الجنوب الغربي"
            6 -> "الغرب"
            else -> "الشمال الغربي"
        }
}

object MosqueFinderApi {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val OVERPASS_ENDPOINTS = listOf(
        "https://overpass-api.de/api/interpreter",
        "https://overpass.kumi.systems/api/interpreter"
    )

    suspend fun searchNearbyMosques(
        userLat: Double,
        userLon: Double,
        radiusMeters: Int
    ): Result<List<MosquePlace>> = withContext(Dispatchers.IO) {
        val safeRadius = radiusMeters.coerceIn(500, 30_000)
        val query = """
            [out:json][timeout:18];
            (
              node["amenity"="place_of_worship"]["religion"="muslim"](around:$safeRadius,$userLat,$userLon);
              way["amenity"="place_of_worship"]["religion"="muslim"](around:$safeRadius,$userLat,$userLon);
              node["building"="mosque"](around:$safeRadius,$userLat,$userLon);
              way["building"="mosque"](around:$safeRadius,$userLat,$userLon);
            );
            out center tags 60;
        """.trimIndent()

        val body = ("data=" + URLEncoder.encode(query, "UTF-8"))
            .toRequestBody("application/x-www-form-urlencoded; charset=UTF-8".toMediaType())

        var lastError: Exception? = null
        for (endpoint in OVERPASS_ENDPOINTS) {
            try {
                val request = Request.Builder()
                    .url(endpoint)
                    .header("User-Agent", "MoFatForeverapp/1.0 (Android Mosque Finder)")
                    .post(body)
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    val raw = response.body?.string().orEmpty()
                    val places = parseOverpassResponse(raw, userLat, userLon)
                    return@withContext Result.success(places)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Overpass endpoint $endpoint failed: ${e.message}")
                lastError = e
            }
        }
        Result.failure(lastError ?: IllegalStateException("تعذر الاتصال بخادم الخرائط."))
    }

    suspend fun geocodeCity(query: String): Result<Triple<Double, Double, String>> =
        withContext(Dispatchers.IO) {
            try {
                val encoded = URLEncoder.encode(query.trim(), "UTF-8")
                val url = "https://nominatim.openstreetmap.org/search?format=json&limit=1&accept-language=ar&q=$encoded"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "MoFatForeverapp/1.0 (Android Mosque Finder)")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("HTTP ${response.code}"))
                    }
                    val arr = JSONArray(response.body?.string().orEmpty())
                    if (arr.length() == 0) {
                        return@withContext Result.failure(IllegalArgumentException("لم يتم العثور على هذه المدينة"))
                    }
                    val obj = arr.getJSONObject(0)
                    val lat = obj.getString("lat").toDouble()
                    val lon = obj.getString("lon").toDouble()
                    val display = obj.optString("display_name", query).split(",").take(2).joinToString("، ")
                    Result.success(Triple(lat, lon, display))
                }
            } catch (e: Exception) {
                Log.w(TAG, "Geocoding failed: ${e.message}")
                Result.failure(e)
            }
        }

    suspend fun reverseGeocode(lat: Double, lon: Double): String? =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://nominatim.openstreetmap.org/reverse?format=json&accept-language=ar&lat=$lat&lon=$lon&zoom=16"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "MoFatForeverapp/2.0 (Android Location Finder)")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val obj = JSONObject(response.body?.string().orEmpty())
                    val addr = obj.optJSONObject("address")
                    val parts = listOfNotNull(
                        addr?.optString("suburb")?.takeIf { it.isNotBlank() }
                            ?: addr?.optString("neighbourhood")?.takeIf { it.isNotBlank() }
                            ?: addr?.optString("road")?.takeIf { it.isNotBlank() },
                        addr?.optString("city")?.takeIf { it.isNotBlank() }
                            ?: addr?.optString("town")?.takeIf { it.isNotBlank() }
                            ?: addr?.optString("village")?.takeIf { it.isNotBlank() }
                            ?: addr?.optString("state")?.takeIf { it.isNotBlank() },
                        addr?.optString("country")?.takeIf { it.isNotBlank() }
                    )
                    if (parts.isNotEmpty()) {
                        parts.joinToString("، ")
                    } else {
                        obj.optString("display_name", "")
                            .split(",")
                            .take(2)
                            .joinToString("، ")
                            .takeIf { it.isNotBlank() }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Reverse geocoding failed: ${e.message}")
                null
            }
        }

    private fun parseOverpassResponse(
        jsonRaw: String,
        userLat: Double,
        userLon: Double
    ): List<MosquePlace> {
        val root = JSONObject(jsonRaw)
        val elements = root.optJSONArray("elements") ?: return emptyList()
        val seenKeys = mutableSetOf<String>()
        val results = mutableListOf<MosquePlace>()

        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val lat: Double
            val lon: Double
            if (el.has("lat") && el.has("lon")) {
                lat = el.optDouble("lat", Double.NaN)
                lon = el.optDouble("lon", Double.NaN)
            } else {
                val center = el.optJSONObject("center") ?: continue
                lat = center.optDouble("lat", Double.NaN)
                lon = center.optDouble("lon", Double.NaN)
            }
            if (lat.isNaN() || lon.isNaN()) continue

            val tags = el.optJSONObject("tags")
            val name = tags?.optString("name:ar")?.takeIf { it.isNotBlank() }
                ?: tags?.optString("name")?.takeIf { it.isNotBlank() }
                ?: tags?.optString("name:fr")?.takeIf { it.isNotBlank() }
                ?: tags?.optString("name:en")?.takeIf { it.isNotBlank() }
                ?: "مسجد"

            val dedupKey = "${name.lowercase()}_${(lat * 1000).roundToInt()}_${(lon * 1000).roundToInt()}"
            if (!seenKeys.add(dedupKey)) continue

            val addressParts = listOfNotNull(
                tags?.optString("addr:street")?.takeIf { it.isNotBlank() },
                tags?.optString("addr:suburb")?.takeIf { it.isNotBlank() },
                tags?.optString("addr:district")?.takeIf { it.isNotBlank() },
                tags?.optString("addr:city")?.takeIf { it.isNotBlank() }
            )
            val address = if (addressParts.isNotEmpty()) {
                addressParts.joinToString(" • ")
            } else {
                String.format("%.5f, %.5f", lat, lon)
            }

            val distM = haversineMeters(userLat, userLon, lat, lon)
            val bearing = bearingDegrees(userLat, userLon, lat, lon)

            results += MosquePlace(
                id = "${el.optString("type", "n")}_${el.optLong("id", i.toLong())}",
                name = name,
                address = address,
                lat = lat,
                lon = lon,
                distanceMeters = distM,
                bearingDeg = bearing
            )
        }

        return results.sortedBy { it.distanceMeters }
    }

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    private fun bearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val dLon = Math.toRadians(lon2 - lon1)
        val y = sin(dLon) * cos(rLat2)
        val x = cos(rLat1) * sin(rLat2) - sin(rLat1) * cos(rLat2) * cos(dLon)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }
}
