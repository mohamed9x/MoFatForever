package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class GpsFix(
    val lat: Double,
    val lon: Double,
    val accuracyMeters: Float,
    val altitudeMeters: Double,
    val providerLabel: String
)

sealed interface GpsResult {
    data class Success(val fix: GpsFix) : GpsResult
    data object PermissionMissing : GpsResult
    data object LocationDisabled : GpsResult
    data class Unavailable(val message: String) : GpsResult
}

object LocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    fun hasFineLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isLocationServiceEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm.isLocationEnabled
            } else {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }
        } catch (_: Exception) {
            false
        }
    }

    fun openLocationSettings(context: Context) {
        try {
            context.startActivity(
                Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Exception) {
        }
    }

    /**
     * Fetches a live GPS fix first (high accuracy, then balanced indoors),
     * falling back to Fused lastLocation and LocationManager cached providers.
     */
    @SuppressLint("MissingPermission")
    suspend fun getCurrentFix(context: Context): GpsResult {
        if (!hasLocationPermission(context)) return GpsResult.PermissionMissing
        if (!isLocationServiceEnabled(context)) return GpsResult.LocationDisabled

        val fused = try {
            LocationServices.getFusedLocationProviderClient(context)
        } catch (_: Exception) {
            null
        }

        val isFine = hasFineLocationPermission(context)

        // 1) Try fresh live high-accuracy fix (or balanced if only coarse granted)
        if (fused != null) {
            val primaryPriority = if (isFine) {
                Priority.PRIORITY_HIGH_ACCURACY
            } else {
                Priority.PRIORITY_BALANCED_POWER_ACCURACY
            }
            val livePrimary = requestFusedCurrent(fused, primaryPriority, timeoutMs = 9_000L)
            if (livePrimary != null) {
                return GpsResult.Success(livePrimary.toGpsFix(if (isFine) "GPS مباشر" else "شبكة/موقع تقريبي"))
            }

            // 2) Secondary balanced indoor fix (Wi-Fi / cell) if high accuracy timed out
            if (isFine) {
                val liveBalanced = requestFusedCurrent(fused, Priority.PRIORITY_BALANCED_POWER_ACCURACY, timeoutMs = 6_000L)
                if (liveBalanced != null) {
                    return GpsResult.Success(liveBalanced.toGpsFix("موقع مباشر (شبكة/واي فاي)"))
                }
            }

            // 3) Fused cached lastLocation
            val lastFused = withTimeoutOrNull(3_000L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    fused.lastLocation
                        .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                        .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                }
            }
            if (lastFused != null) {
                return GpsResult.Success(lastFused.toGpsFix("آخر موقع معروف"))
            }
        }

        // 4) Fallback to LocationManager providers (GPS, NETWORK, PASSIVE)
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val candidates = buildList {
            if (lm != null) {
                listOf(
                    LocationManager.GPS_PROVIDER,
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER
                ).forEach { provider ->
                    try {
                        lm.getLastKnownLocation(provider)?.let { add(it) }
                    } catch (_: Exception) {
                    }
                }
            }
        }
        val best = candidates.minByOrNull { if (it.hasAccuracy()) it.accuracy else Float.MAX_VALUE }
        if (best != null) {
            return GpsResult.Success(best.toGpsFix("موقع مخبّأ (${best.provider ?: "GPS"})"))
        }

        return GpsResult.Unavailable(
            "تعذر التقاط إشارة GPS حالياً. تحرك لمكان مكشوف أو تأكد من تفعيل الموقع عالي الدقة."
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFusedCurrent(
        fused: com.google.android.gms.location.FusedLocationProviderClient,
        priority: Int,
        timeoutMs: Long
    ): Location? = withTimeoutOrNull(timeoutMs) {
        val cts = CancellationTokenSource()
        suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { cts.cancel() }
            try {
                fused.getCurrentLocation(priority, cts.token)
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
                    .addOnCanceledListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    private fun Location.toGpsFix(providerLabel: String): GpsFix = GpsFix(
        lat = latitude,
        lon = longitude,
        accuracyMeters = if (hasAccuracy()) accuracy else 0f,
        altitudeMeters = if (hasAltitude()) altitude else 0.0,
        providerLabel = providerLabel
    )

    /**
     * Resolves a human-readable Arabic location name using Android Geocoder
     * with OpenStreetMap Nominatim fallback.
     */
    suspend fun resolvePlaceName(context: Context, lat: Double, lon: Double): String? {
        val androidResult = withContext(Dispatchers.IO) {
            if (!Geocoder.isPresent()) return@withContext null
            try {
                val geocoder = Geocoder(context, Locale("ar"))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    withTimeoutOrNull(4_000L) {
                        suspendCancellableCoroutine<String?> { cont ->
                            geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    if (cont.isActive) cont.resume(formatAddress(addresses.firstOrNull()))
                                }

                                override fun onError(errorMessage: String?) {
                                    if (cont.isActive) cont.resume(null)
                                }
                            })
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    formatAddress(geocoder.getFromLocation(lat, lon, 1)?.firstOrNull())
                }
            } catch (_: Exception) {
                null
            }
        }
        return androidResult ?: MosqueFinderApi.reverseGeocode(lat, lon)
    }

    private fun formatAddress(address: Address?): String? {
        if (address == null) return null
        val parts = listOfNotNull(
            address.subLocality?.takeIf { it.isNotBlank() }
                ?: address.thoroughfare?.takeIf { it.isNotBlank() },
            address.locality?.takeIf { it.isNotBlank() }
                ?: address.subAdminArea?.takeIf { it.isNotBlank() }
                ?: address.adminArea?.takeIf { it.isNotBlank() },
            address.countryName?.takeIf { it.isNotBlank() }
        ).distinct()
        return parts.joinToString("، ").takeIf { it.isNotBlank() }
    }

    /**
     * Magnetic declination in degrees to convert Magnetic North (sensor)
     * to True North (Qibla bearing calculation).
     */
    fun computeMagneticDeclination(lat: Double, lon: Double, altitudeMeters: Double = 0.0): Float {
        return try {
            GeomagneticField(
                lat.toFloat(),
                lon.toFloat(),
                altitudeMeters.toFloat(),
                System.currentTimeMillis()
            ).declination
        } catch (_: Exception) {
            0f
        }
    }
}
