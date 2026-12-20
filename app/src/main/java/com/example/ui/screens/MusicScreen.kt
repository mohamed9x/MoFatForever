package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MusicEngine
import com.example.data.MusicTrack
import com.example.data.RomanticAudioController
import com.example.ui.components.GlassCard
import com.example.ui.components.PermissionGateCard
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.LocalRomanticPalette
import kotlinx.coroutines.launch

@Composable
fun MusicScreen(
    title: String,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalRomanticPalette.current
    val controller = remember(context) { RomanticAudioController(context) }

    DisposableEffect(Unit) {
        onDispose { controller.stop() }
    }

    var activeCategory by remember { mutableStateOf("CALM") } // CALM | FAMOUS | DEVICE
    var currentTrack by remember { mutableStateOf<MusicTrack?>(MusicEngine.calmTracks.first()) }
    var isPlaying by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("Fairuz") }
    var searching by remember { mutableStateOf(false) }
    val famousTracks = remember { mutableStateListOf<MusicTrack>() }
    val deviceTracks = remember { mutableStateListOf<MusicTrack>() }
    var deviceAudioApproved by remember { mutableStateOf(false) }
    var deviceAudioDenied by remember { mutableStateOf(false) }

    val transition = rememberInfiniteTransition(label = "vinyl")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "vinyl_spin"
    )

    val pickAudioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            var displayName = "مقطع صوتي من الهاتف"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) displayName = cursor.getString(idx) ?: displayName
            }
            deviceTracks.add(
                MusicTrack(
                    id = "dev_${uri.hashCode()}_${System.currentTimeMillis()}",
                    title = displayName,
                    artist = "ملفات الهاتف",
                    category = "DEVICE",
                    durationSec = 180,
                    deviceUri = uri
                )
            )
        }
        if (uris.isNotEmpty()) {
            onToast("تمت إضافة ${uris.size} ملف صوتي ✨")
        }
    }

    fun playTrack(track: MusicTrack) {
        currentTrack = track
        isPlaying = true
        controller.play(
            track = track,
            scope = scope,
            onError = { msg ->
                isPlaying = false
                onToast(msg)
            },
            onCompleted = {
                isPlaying = false
            }
        )
    }

    fun currentPlaylist(): List<MusicTrack> = when (activeCategory) {
        "FAMOUS" -> famousTracks
        "DEVICE" -> deviceTracks
        else -> MusicEngine.calmTracks
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SectionTopBar(title = title, subtitle = "موسيقى هادئة • مشهورة • ملفات هاتفك", onBack = onBack)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Now Playing Vinyl Card
            item {
                GlassCard(borderColor = palette.primaryGlow.copy(alpha = 0.5f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_music_vinyl_1797730368174),
                            contentDescription = "قرص موسيقي رومانسي",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .rotate(if (isPlaying) rotation else 0f)
                                .border(2.dp, palette.goldAccent.copy(alpha = 0.6f), CircleShape)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentTrack?.title ?: "اختر مقطوعة",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentTrack?.artist ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.goldAccent
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val pl = currentPlaylist()
                                        val idx = pl.indexOfFirst { it.id == currentTrack?.id }
                                        if (pl.isNotEmpty()) playTrack(pl[if (idx <= 0) pl.lastIndex else idx - 1])
                                    }
                                ) {
                                    Icon(Icons.Default.SkipPrevious, contentDescription = "السابق", tint = Color.White)
                                }
                                IconButton(
                                    onClick = {
                                        if (isPlaying) {
                                            controller.stop()
                                            isPlaying = false
                                        } else {
                                            currentTrack?.let { playTrack(it) }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(palette.primaryGlow)
                                        .testTag("music_play_pause_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "تشغيل أو إيقاف",
                                        tint = Color.White
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val pl = currentPlaylist()
                                        val idx = pl.indexOfFirst { it.id == currentTrack?.id }
                                        if (pl.isNotEmpty()) playTrack(pl[(idx + 1) % pl.size])
                                    }
                                ) {
                                    Icon(Icons.Default.SkipNext, contentDescription = "التالي", tint = Color.White)
                                }
                                IconButton(onClick = { controller.stop(); isPlaying = false }) {
                                    Icon(Icons.Default.Stop, contentDescription = "إيقاف", tint = palette.mutedText)
                                }
                            }
                        }
                    }
                }
            }

            // Category Chips
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = activeCategory == "CALM", onClick = { activeCategory = "CALM" }, label = { Text("هادئة ورومانسية") })
                    FilterChip(selected = activeCategory == "FAMOUS", onClick = { activeCategory = "FAMOUS" }, label = { Text("مشهورة") })
                    FilterChip(selected = activeCategory == "DEVICE", onClick = { activeCategory = "DEVICE" }, label = { Text("ملفات الهاتف") })
                }
            }

            when (activeCategory) {
                "CALM" -> {
                    items(MusicEngine.calmTracks, key = { it.id }) { track ->
                        TrackRowCard(track = track, playing = isPlaying && currentTrack?.id == track.id) {
                            playTrack(track)
                        }
                    }
                }
                "FAMOUS" -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = { Text("ابحث عن فنان أو أغنية") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    scope.launch {
                                        searching = true
                                        MusicEngine.searchFamousTracks(searchQuery)
                                            .onSuccess {
                                                famousTracks.clear()
                                                famousTracks.addAll(it)
                                            }
                                            .onFailure { onToast(it.localizedMessage ?: "تعذر البحث") }
                                        searching = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryGlow),
                                modifier = Modifier.height(54.dp)
                            ) {
                                if (searching) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                else Icon(Icons.Default.Search, contentDescription = "بحث")
                            }
                        }
                    }
                    if (famousTracks.isEmpty()) {
                        item {
                            Text("اضغط بحث لجلب معاينات الأغاني الشهيرة (فيروز، أم كلثوم، كاظم، أو أي أغنية تفضلها).", color = palette.mutedText)
                        }
                    } else {
                        items(famousTracks, key = { it.id }) { track ->
                            TrackRowCard(track = track, playing = isPlaying && currentTrack?.id == track.id) {
                                playTrack(track)
                            }
                        }
                    }
                }
                "DEVICE" -> {
                    if (!deviceAudioApproved) {
                        item {
                            PermissionGateCard(
                                permissionTitle = "إذن اختيار الملفات الصوتية من الهاتف",
                                description = "لإضافة وتشغيل الموسيقى المحفوظة في هاتفك عبر منتقي الملفات الآمن، نحتاج موافقتك الاختيارية.",
                                denied = deviceAudioDenied,
                                icon = Icons.Default.AudioFile,
                                onRequestPermission = {
                                    deviceAudioApproved = true
                                    deviceAudioDenied = false
                                },
                                onOpenSettings = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                        }
                                    )
                                }
                            )
                            TextButton(
                                onClick = { deviceAudioDenied = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("لا أوافق الآن", color = palette.mutedText)
                            }
                        }
                    } else {
                        item {
                            Button(
                                onClick = { pickAudioLauncher.launch(arrayOf("audio/*")) },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.goldAccent),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = Color(0xFF231304))
                                Spacer(Modifier.width(8.dp))
                                Text("اختيار مقاطع MP3 / صوتية من الهاتف", color = Color(0xFF231304), fontWeight = FontWeight.Bold)
                            }
                        }
                        items(deviceTracks, key = { it.id }) { track ->
                            TrackRowCard(track = track, playing = isPlaying && currentTrack?.id == track.id) {
                                playTrack(track)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackRowCard(track: MusicTrack, playing: Boolean, onClick: () -> Unit) {
    val palette = LocalRomanticPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (playing) palette.primaryGlow.copy(alpha = 0.24f) else palette.glassSurface,
        border = BorderStroke(1.dp, if (playing) palette.goldAccent else palette.glassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(palette.primaryGlow.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (playing) Icons.Default.Pause else Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = palette.goldAccent
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = MaterialTheme.typography.bodySmall, color = palette.mutedText)
            }
        }
    }
}
