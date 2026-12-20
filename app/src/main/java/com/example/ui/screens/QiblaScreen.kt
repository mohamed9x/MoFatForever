package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.GpsResult
import com.example.data.LocationHelper
import com.example.ui.components.GlassCard
import com.example.ui.components.PermissionGateCard
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.LocalRomanticPalette
import com.example.ui.theme.QiblaEmerald
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// Exact Kaaba Coordinates in Makkah
private const val KAABA_LAT = 21.422487
private const val KAABA_LON = 39.826206

@OptIn(ExperimentalLayoutApi::class)
@SuppressLint("MissingPermission")
@Composable
fun QiblaScreen(
    title: String,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalRomanticPalette.current

    var granted by remember { mutableStateOf(LocationHelper.hasLocationPermission(context)) }
    var denied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val ok = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        granted = ok
        denied = !ok
    }

    var userLat by remember { mutableDoubleStateOf(Double.NaN) }
    var userLon by remember { mutableDoubleStateOf(Double.NaN) }
    var declinationDeg by remember { mutableFloatStateOf(0f) }
    var accuracyLabel by remember { mutableStateOf<String?>(null) }
    var placeName by remember { mutableStateOf<String?>(null) }
    var locationLabel by remember { mutableStateOf("جارٍ تحديد موقعك عبر GPS...") }
    var isLocating by remember { mutableStateOf(false) }
    var gpsDisabled by remember { mutableStateOf(false) }
    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }
    var lastVibratedAligned by remember { mutableStateOf(false) }

    fun fetchLocation() {
        if (!granted || isLocating) return
        scope.launch {
            isLocating = true
            gpsDisabled = false
            locationLabel = "جارٍ التقاط إشارة GPS مباشرة..."
            when (val res = LocationHelper.getCurrentFix(context)) {
                is GpsResult.Success -> {
                    val fix = res.fix
                    userLat = fix.lat
                    userLon = fix.lon
                    declinationDeg = LocationHelper.computeMagneticDeclination(
                        fix.lat, fix.lon, fix.altitudeMeters
                    )
                    accuracyLabel = if (fix.accuracyMeters > 0f) {
                        "${fix.providerLabel} • الدقة ±${fix.accuracyMeters.roundToInt()} م"
                    } else {
                        fix.providerLabel
                    }
                    locationLabel = String.format("خط العرض: %.4f • خط الطول: %.4f", fix.lat, fix.lon)
                    placeName = LocationHelper.resolvePlaceName(context, fix.lat, fix.lon)
                }
                GpsResult.LocationDisabled -> {
                    gpsDisabled = true
                    locationLabel = "خدمة الموقع (GPS) مغلقة على الجهاز — فعّلها لتحديد القبلة بدقة."
                }
                GpsResult.PermissionMissing -> {
                    granted = false
                }
                is GpsResult.Unavailable -> {
                    locationLabel = res.message
                }
            }
            isLocating = false
        }
    }

    LaunchedEffect(granted) {
        if (granted) fetchLocation()
    }

    // Live hardware compass sensor listener
    DisposableEffect(granted) {
        if (!granted) return@DisposableEffect onDispose {}
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        val rMat = FloatArray(9)
        val orient = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawAzimuth = when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rMat, event.values)
                        SensorManager.getOrientation(rMat, orient)
                        Math.toDegrees(orient[0].toDouble()).toFloat()
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        if (SensorManager.getRotationMatrix(rMat, null, gravity, geomagnetic)) {
                            SensorManager.getOrientation(rMat, orient)
                            Math.toDegrees(orient[0].toDouble()).toFloat()
                        } else return
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        if (SensorManager.getRotationMatrix(rMat, null, gravity, geomagnetic)) {
                            SensorManager.getOrientation(rMat, orient)
                            Math.toDegrees(orient[0].toDouble()).toFloat()
                        } else return
                    }
                    else -> return
                }
                val normalized = (rawAzimuth + 360f) % 360f
                // Low-pass smoothing
                azimuthDeg = smoothAngle(azimuthDeg, normalized, 0.22f)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (rotSensor != null) {
            sm.registerListener(listener, rotSensor, SensorManager.SENSOR_DELAY_UI)
        } else if (accel != null && mag != null) {
            sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            sm.registerListener(listener, mag, SensorManager.SENSOR_DELAY_UI)
        } else {
            hasSensor = false
        }

        onDispose {
            sm.unregisterListener(listener)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SectionTopBar(
            title = title,
            subtitle = "تحديد دقيق لاتجاه الكعبة المشرفة",
            onBack = onBack
        )

        if (!granted) {
            PermissionGateCard(
                permissionTitle = "إذن الموقع GPS لبوصلة القبلة",
                description = "لتحديد اتجاه قبلة المسجد بدقة عالية من موقعك الحالي، نحتاج إلى موافقتك الاختيارية على إذن الموقع (GPS). في حال الرفض لن يتم فتح هذا القسم.",
                denied = denied,
                icon = Icons.Default.Explore,
                onRequestPermission = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                },
                onOpenSettings = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                    )
                }
            )
            return@Column
        }

        val hasFix = !userLat.isNaN() && !userLon.isNaN()
        val qiblaBearing = if (hasFix) calculateQiblaBearing(userLat, userLon) else 136.0
        val distanceKm = if (hasFix) calculateDistanceKm(userLat, userLon, KAABA_LAT, KAABA_LON) else 0.0
        // Convert Magnetic North heading from phone sensors to True North using GeomagneticField declination
        val trueHeadingDeg = (azimuthDeg + declinationDeg + 360f) % 360f
        val needleRelative = ((qiblaBearing.toFloat() - trueHeadingDeg) + 360f) % 360f
        val diffFromNorth = minOf(needleRelative, 360f - needleRelative)
        val isAligned = hasFix && diffFromNorth <= 6f

        LaunchedEffect(isAligned) {
            if (isAligned && !lastVibratedAligned) {
                vibrateLight(context)
            }
            lastVibratedAligned = isAligned
        }

        val animatedNeedle by animateFloatAsState(
            targetValue = needleRelative,
            animationSpec = spring(stiffness = 120f),
            label = "qibla_needle"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Alignment Status Pill
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = if (isAligned) QiblaEmerald.copy(alpha = 0.25f) else palette.glassSurface,
                border = BorderStroke(1.2.dp, if (isAligned) QiblaEmerald else palette.goldAccent.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.GpsFixed,
                        contentDescription = null,
                        tint = if (isAligned) QiblaEmerald else palette.goldAccent
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isAligned) "أنت الآن متجه نحو القبلة تماماً 🕋" else "درجة القبلة: ${qiblaBearing.toInt()}° من الشمال",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isAligned) Color(0xFFBDF7DF) else Color.White
                    )
                }
            }

            // High-precision Compass Canvas
            GlassCard(
                modifier = Modifier.size(300.dp),
                cornerRadius = 150.dp,
                borderColor = if (isAligned) QiblaEmerald else palette.goldAccent.copy(alpha = 0.55f)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension / 2f

                        // Outer brass dial
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFF1A2F2A), Color(0xFF0E1816)),
                                center = center,
                                radius = radius
                            ),
                            radius = radius,
                            center = center
                        )
                        drawCircle(
                            color = if (isAligned) QiblaEmerald else Color(0xFFD4AF37),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 4f)
                        )

                        // Degree ticks rotated with true-north phone heading
                        rotate(degrees = -trueHeadingDeg, pivot = center) {
                            for (deg in 0 until 360 step 10) {
                                val isMajor = deg % 30 == 0
                                val rad = Math.toRadians(deg.toDouble() - 90.0)
                                val rOuter = radius - 10f
                                val rInner = radius - if (isMajor) 28f else 18f
                                val start = Offset(
                                    center.x + (rInner * cos(rad)).toFloat(),
                                    center.y + (rInner * sin(rad)).toFloat()
                                )
                                val end = Offset(
                                    center.x + (rOuter * cos(rad)).toFloat(),
                                    center.y + (rOuter * sin(rad)).toFloat()
                                )
                                drawLine(
                                    color = if (deg == 0) Color(0xFFFF6B6B) else Color(0x88E9C46A),
                                    start = start,
                                    end = end,
                                    strokeWidth = if (isMajor) 3.5f else 1.5f
                                )
                            }
                        }

                        // Golden Qibla Needle pointing toward Makkah
                        rotate(degrees = animatedNeedle, pivot = center) {
                            val arrow = Path().apply {
                                moveTo(center.x, center.y - radius + 24f)
                                lineTo(center.x - 18f, center.y + 12f)
                                lineTo(center.x, center.y - 4f)
                                lineTo(center.x + 18f, center.y + 12f)
                                close()
                            }
                            drawPath(
                                path = arrow,
                                color = if (isAligned) QiblaEmerald else Color(0xFFFFD166)
                            )
                            // Kaaba dot at tip
                            drawCircle(
                                color = Color(0xFF140712),
                                radius = 11f,
                                center = Offset(center.x, center.y - radius + 48f)
                            )
                            drawCircle(
                                color = Color(0xFFD4AF37),
                                radius = 11f,
                                center = Offset(center.x, center.y - radius + 48f),
                                style = Stroke(width = 2.5f)
                            )
                        }

                        // Center jewel pivot
                        drawCircle(color = Color(0xFFD4AF37), radius = 12f, center = center)
                        drawCircle(color = Color(0xFF140712), radius = 5f, center = center)
                    }
                    Text(
                        text = "🕋",
                        fontSize = 24.sp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 38.dp)
                    )
                }
            }

            // Info Card
            GlassCard(borderColor = QiblaEmerald.copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = QiblaEmerald)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (!placeName.isNullOrBlank()) {
                            Text(
                                text = placeName!!,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFBDF7DF)
                            )
                        }
                        Text(locationLabel, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        if (!accuracyLabel.isNullOrBlank()) {
                            Text(accuracyLabel!!, style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("المسافة إلى الكعبة:", color = palette.mutedText)
                    Text(
                        text = if (hasFix) String.format("%.0f كم", distanceKm) else "بانتظار GPS",
                        color = palette.goldAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("اتجاه الهاتف (الشمال الحقيقي):", color = palette.mutedText)
                    Text("${trueHeadingDeg.toInt()}°", color = Color.White, fontWeight = FontWeight.Bold)
                }
                if (hasFix) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("تصحيح الانحراف المغناطيسي:", color = palette.mutedText)
                        Text(String.format("%+.1f°", declinationDeg), color = Color(0xFFBDF7DF), fontWeight = FontWeight.Medium)
                    }
                }
                if (!hasSensor) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "هاتفك لا يحتوي على مستشعر بوصلة مدمج — استخدم زاوية القبلة (${qiblaBearing.toInt()}° من الشمال).",
                        color = palette.goldAccent,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (gpsDisabled) {
                OutlinedButton(
                    onClick = { LocationHelper.openLocationSettings(context) },
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("تفعيل خدمة الموقع (GPS) من الإعدادات", color = palette.goldAccent)
                }
            }

            Button(
                onClick = { fetchLocation() },
                enabled = !isLocating,
                colors = ButtonDefaults.buttonColors(containerColor = QiblaEmerald),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("refresh_qibla_gps_button")
            ) {
                if (isLocating) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("جارٍ تحديث موقع GPS...")
                } else {
                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("تحديث موقع GPS")
                }
            }

            // Quick reference city buttons only when user lacks indoor GPS signal
            Text(
                "إذا كنت داخل مبنى بلا إشارة GPS يمكنك اختيار مدينتك:",
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedText,
                textAlign = TextAlign.Center
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = {
                    userLat = 33.5731; userLon = -7.5898
                    declinationDeg = LocationHelper.computeMagneticDeclination(33.5731, -7.5898)
                    placeName = "الدار البيضاء، المغرب"
                    accuracyLabel = "مرجع تقريبي (اخترت المدينة يدوياً)"
                    locationLabel = "خط العرض: 33.5731 • خط الطول: -7.5898"
                }) { Text("الدار البيضاء") }
                OutlinedButton(onClick = {
                    userLat = 24.7136; userLon = 46.6753
                    declinationDeg = LocationHelper.computeMagneticDeclination(24.7136, 46.6753)
                    placeName = "الرياض، السعودية"
                    accuracyLabel = "مرجع تقريبي (اخترت المدينة يدوياً)"
                    locationLabel = "خط العرض: 24.7136 • خط الطول: 46.6753"
                }) { Text("الرياض") }
                OutlinedButton(onClick = {
                    userLat = 30.0444; userLon = 31.2357
                    declinationDeg = LocationHelper.computeMagneticDeclination(30.0444, 31.2357)
                    placeName = "القاهرة، مصر"
                    accuracyLabel = "مرجع تقريبي (اخترت المدينة يدوياً)"
                    locationLabel = "خط العرض: 30.0444 • خط الطول: 31.2357"
                }) { Text("القاهرة") }
            }
            Text(
                "لأعلى دقة: حرّك الهاتف على شكل رقم 8 لمعايرة البوصلة وأبعده عن المعادن.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.mutedText,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun calculateQiblaBearing(latDeg: Double, lonDeg: Double): Double {
    val lat1 = Math.toRadians(latDeg)
    val lat2 = Math.toRadians(KAABA_LAT)
    val dLon = Math.toRadians(KAABA_LON - lonDeg)
    val y = sin(dLon) * cos(lat2)
    val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
    return ((Math.toDegrees(atan2(y, x)) + 360.0) % 360.0)
}

private fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return r * c
}

private fun smoothAngle(current: Float, target: Float, alpha: Float): Float {
    var diff = target - current
    while (diff > 180f) diff -= 360f
    while (diff < -180f) diff += 360f
    return (current + diff * alpha + 360f) % 360f
}

private fun vibrateLight(context: Context) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    } catch (_: Exception) {
    }
}
