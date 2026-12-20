package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GpsResult
import com.example.data.LocationHelper
import com.example.data.MosqueFinderApi
import com.example.data.MosquePlace
import com.example.ui.components.GlassCard
import com.example.ui.components.PermissionGateCard
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.LocalRomanticPalette
import com.example.ui.theme.QiblaEmerald
import kotlinx.coroutines.launch
import java.net.URLEncoder
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@SuppressLint("MissingPermission")
@Composable
fun NearestMosqueScreen(
    title: String,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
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
    var placeName by remember { mutableStateOf<String?>(null) }
    var accuracyLabel by remember { mutableStateOf<String?>(null) }
    var gpsDisabled by remember { mutableStateOf(false) }
    var locationLabel by remember { mutableStateOf("جارٍ تحديد موقعك...") }
    var radiusMeters by remember { mutableIntStateOf(5000) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var mosques by remember { mutableStateOf<List<MosquePlace>>(emptyList()) }
    var filterQuery by remember { mutableStateOf("") }
    var cityInput by remember { mutableStateOf("") }

    fun searchFromCoords(lat: Double, lon: Double, radius: Int) {
        scope.launch {
            isLoading = true
            errorMsg = null
            MosqueFinderApi.searchNearbyMosques(lat, lon, radius)
                .onSuccess { list ->
                    mosques = list
                    if (list.isEmpty()) {
                        errorMsg = "لم يتم العثور على مساجد مسجّلة في نطاق ${radius / 1000} كم. جرّب توسيع نطاق البحث."
                    }
                }
                .onFailure { err ->
                    errorMsg = err.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "تعذر الاتصال بخدمة الخرائط للبحث عن المساجد. تحقق من الإنترنت وأعد المحاولة."
                }
            isLoading = false
        }
    }

    fun locateAndSearch() {
        if (!granted || isLoading) return
        scope.launch {
            isLoading = true
            errorMsg = null
            gpsDisabled = false
            locationLabel = "جارٍ التقاط إشارة GPS مباشرة..."
            when (val res = LocationHelper.getCurrentFix(context)) {
                is GpsResult.Success -> {
                    val fix = res.fix
                    userLat = fix.lat
                    userLon = fix.lon
                    accuracyLabel = if (fix.accuracyMeters > 0f) {
                        "${fix.providerLabel} • الدقة ±${fix.accuracyMeters.roundToInt()} م"
                    } else {
                        fix.providerLabel
                    }
                    locationLabel = String.format("الإحداثيات: %.4f، %.4f", fix.lat, fix.lon)
                    // Resolve readable city/neighborhood name in parallel without delaying mosque search
                    launch {
                        placeName = LocationHelper.resolvePlaceName(context, fix.lat, fix.lon)
                    }
                    searchFromCoords(fix.lat, fix.lon, radiusMeters)
                }
                GpsResult.LocationDisabled -> {
                    isLoading = false
                    gpsDisabled = true
                    locationLabel = "خدمة الموقع (GPS) مغلقة على الجهاز"
                    errorMsg = "فعّل الموقع (GPS) من الإعدادات للبحث حولك مباشرة، أو ابحث باسم مدينتك بالأسفل."
                }
                GpsResult.PermissionMissing -> {
                    isLoading = false
                    granted = false
                }
                is GpsResult.Unavailable -> {
                    isLoading = false
                    locationLabel = "لا توجد إشارة GPS حالياً"
                    errorMsg = res.message
                }
            }
        }
    }

    fun searchByCity() {
        val city = cityInput.trim()
        if (city.isEmpty()) {
            onToast("اكتب اسم المدينة أو الحي أولاً")
            return
        }
        scope.launch {
            isLoading = true
            errorMsg = null
            MosqueFinderApi.geocodeCity(city)
                .onSuccess { (lat, lon, display) ->
                    userLat = lat
                    userLon = lon
                    gpsDisabled = false
                    placeName = display
                    accuracyLabel = "بحث يدوي بالمدينة / الحي"
                    locationLabel = String.format("الإحداثيات: %.4f، %.4f", lat, lon)
                    searchFromCoords(lat, lon, radiusMeters)
                }
                .onFailure {
                    isLoading = false
                    errorMsg = "تعذر العثور على المدينة المطلوبة. تأكد من الاسم والاتصال بالإنترنت."
                }
        }
    }

    LaunchedEffect(granted) {
        if (granted && userLat.isNaN()) {
            locateAndSearch()
        }
    }

    val displayedMosques = remember(mosques, filterQuery) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) mosques else mosques.filter {
            it.name.lowercase().contains(q) || it.address.lowercase().contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SectionTopBar(
            title = title,
            subtitle = "بحث حقيقي عن أقرب المساجد والاتجاهات إليك",
            onBack = onBack,
            trailing = {
                if (granted) {
                    IconButton(
                        onClick = { locateAndSearch() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mosque_refresh_gps_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "تحديث البحث", tint = QiblaEmerald)
                    }
                }
            }
        )

        if (!granted) {
            PermissionGateCard(
                permissionTitle = "إذن الموقع GPS للبحث عن أقرب مسجد",
                description = "للعثور على أقرب المساجد الحقيقية حولك مع المسافة والاتجاهات المباشرة، نحتاج موافقتك الاختيارية على إذن الموقع (GPS). في حال الرفض لن يتم فتح هذا القسم.",
                denied = denied,
                icon = Icons.Default.Mosque,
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Controls Card
            item {
                GlassCard(borderColor = QiblaEmerald.copy(alpha = 0.45f)) {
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
                            Text(
                                text = locationLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                            if (!accuracyLabel.isNullOrBlank()) {
                                Text(
                                    text = accuracyLabel!!,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedText
                                )
                            }
                        }
                    }

                    if (gpsDisabled) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { LocationHelper.openLocationSettings(context) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("تفعيل خدمة الموقع (GPS) من الإعدادات", color = palette.goldAccent)
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Radius chips
                    Text("نطاق البحث:", style = MaterialTheme.typography.labelLarge, color = palette.mutedText)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(2000 to "2 كم", 5000 to "5 كم", 10000 to "10 كم", 20000 to "20 كم").forEach { (r, label) ->
                            FilterChip(
                                selected = radiusMeters == r,
                                onClick = {
                                    radiusMeters = r
                                    if (!userLat.isNaN() && !userLon.isNaN()) {
                                        searchFromCoords(userLat, userLon, r)
                                    }
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("mosque_radius_${r}")
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Manual city search (works indoors / without GPS fix)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = cityInput,
                            onValueChange = { cityInput = it },
                            placeholder = { Text("أو ابحث باسم مدينة/حي...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mosque_city_input")
                        )
                        Button(
                            onClick = { searchByCity() },
                            colors = ButtonDefaults.buttonColors(containerColor = QiblaEmerald),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("mosque_city_search_button")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "بحث")
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { locateAndSearch() },
                        colors = ButtonDefaults.buttonColors(containerColor = QiblaEmerald),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("mosque_use_gps_button")
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("البحث حول موقعي الحالي الآن")
                    }
                }
            }

            // Filter existing results
            if (mosques.isNotEmpty()) {
                item {
                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        placeholder = { Text("تصفية حسب اسم المسجد (${mosques.size} مسجد)...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.goldAccent) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Loading state
            if (isLoading) {
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                color = QiblaEmerald,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text("جارٍ البحث عن المساجد القريبة من خرائط OpenStreetMap...", color = Color.White)
                        }
                    }
                }
            }

            // Error / Empty state
            if (!isLoading && errorMsg != null) {
                item {
                    GlassCard(borderColor = palette.goldAccent.copy(alpha = 0.45f)) {
                        Text(errorMsg!!, color = Color(0xFFFFE5B4), style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (!userLat.isNaN() && !userLon.isNaN()) {
                                    radiusMeters = (radiusMeters * 2).coerceAtMost(20000)
                                    searchFromCoords(userLat, userLon, radiusMeters)
                                } else {
                                    locateAndSearch()
                                }
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("إعادة المحاولة / توسيع النطاق", color = palette.goldAccent)
                        }
                    }
                }
            }

            // Mosque results
            itemsIndexed(displayedMosques, key = { _, m -> m.id }) { index, mosque ->
                MosqueCard(
                    rank = index + 1,
                    mosque = mosque,
                    onDirections = { openDirections(context, mosque, onToast) },
                    onCopyCoords = {
                        clipboard.setText(AnnotatedString("${mosque.name}\n${mosque.lat}, ${mosque.lon}"))
                        onToast("تم نسخ إحداثيات ${mosque.name}")
                    }
                )
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "البيانات الحقيقية من خرائط OpenStreetMap • التوجيه يفتح تطبيق الخرائط على هاتفك.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun MosqueCard(
    rank: Int,
    mosque: MosquePlace,
    onDirections: () -> Unit,
    onCopyCoords: () -> Unit
) {
    val palette = LocalRomanticPalette.current
    val isNearest = rank == 1

    GlassCard(
        borderColor = if (isNearest) QiblaEmerald else palette.glassBorder,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(QiblaEmerald.copy(alpha = if (isNearest) 0.32f else 0.16f))
                    .border(1.dp, QiblaEmerald.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Mosque,
                    contentDescription = mosque.name,
                    tint = if (isNearest) Color(0xFFBDF7DF) else QiblaEmerald,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isNearest) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = QiblaEmerald.copy(alpha = 0.25f)
                        ) {
                            Text(
                                text = "الأقرب",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFBDF7DF),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = mosque.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = mosque.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.goldAccent.copy(alpha = 0.18f),
                border = BorderStroke(0.8.dp, palette.goldAccent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = mosque.distanceLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                    color = palette.goldAccent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MiniInfo(Icons.Default.NearMe, "اتجاه ${mosque.directionArabic} (${mosque.bearingDeg.toInt()}°)")
            MiniInfo(Icons.Default.DirectionsWalk, "~${mosque.walkMinutes} د مشياً")
            MiniInfo(Icons.Default.DirectionsCar, "~${mosque.driveMinutes} د بالسيارة")
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onDirections,
                colors = ButtonDefaults.buttonColors(containerColor = QiblaEmerald),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("الانتقال والاتجاهات")
            }
            IconButton(
                onClick = onCopyCoords,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.glassSurface)
                    .border(1.dp, palette.glassBorder, RoundedCornerShape(14.dp))
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "نسخ الإحداثيات", tint = palette.goldAccent)
            }
        }
    }
}

@Composable
private fun MiniInfo(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val palette = LocalRomanticPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = palette.mutedText, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = Color(0xFFEBD9E1))
    }
}

private fun openDirections(context: Context, mosque: MosquePlace, onToast: (String) -> Unit) {
    val label = URLEncoder.encode(mosque.name, "UTF-8")
    val geoUri = Uri.parse("geo:${mosque.lat},${mosque.lon}?q=${mosque.lat},${mosque.lon}($label)")
    val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
    try {
        context.startActivity(mapIntent)
    } catch (_: Exception) {
        try {
            val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${mosque.lat},${mosque.lon}")
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
        } catch (_: Exception) {
            onToast("تعذر فتح تطبيق الخرائط على الجهاز")
        }
    }
}
