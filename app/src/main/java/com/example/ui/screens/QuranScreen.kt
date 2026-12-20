package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.QuranAyah
import com.example.data.QuranBookmark
import com.example.data.QuranData
import com.example.data.QuranSurahMeta
import com.example.data.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalRomanticPalette
import kotlinx.coroutines.launch

@Composable
fun QuranScreen(
    title: String,
    bookmarksState: UiState<List<QuranBookmark>>,
    onAddBookmark: (surahNumber: Int, surahName: String, ayahNumber: Int, note: String) -> Unit,
    onDeleteBookmark: (id: String) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalRomanticPalette.current
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var selectedSurah by remember { mutableStateOf<QuranSurahMeta?>(null) }
    var ayahs by remember { mutableStateOf<List<QuranAyah>>(emptyList()) }
    var loadingAyahs by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var fontSizeSp by remember { mutableFloatStateOf(24f) }
    var showBookmarksOnly by remember { mutableStateOf(false) }

    BackHandler {
        if (selectedSurah != null) selectedSurah = null else onBack()
    }

    fun openSurah(meta: QuranSurahMeta) {
        selectedSurah = meta
        loadingAyahs = true
        loadError = null
        scope.launch {
            QuranData.fetchSurahAyahs(meta.number)
                .onSuccess { ayahs = it }
                .onFailure { loadError = it.localizedMessage ?: "تعذر تحميل السورة — تحقق من الاتصال بالإنترنت" }
            loadingAyahs = false
        }
    }

    if (selectedSurah != null) {
        val meta = selectedSurah!!
        Column(modifier = Modifier.fillMaxSize()) {
            SectionTopBar(
                title = "سورة ${meta.name}",
                subtitle = "${meta.revelation} • ${meta.ayahCount} آية",
                onBack = { selectedSurah = null },
                trailing = {
                    Row {
                        IconButton(onClick = { fontSizeSp = (fontSizeSp - 2f).coerceAtLeast(18f) }) {
                            Icon(Icons.Default.Remove, contentDescription = "تصغير الخط", tint = palette.goldAccent)
                        }
                        IconButton(onClick = { fontSizeSp = (fontSizeSp + 2f).coerceAtMost(38f) }) {
                            Icon(Icons.Default.Add, contentDescription = "تكبير الخط", tint = palette.goldAccent)
                        }
                        IconButton(onClick = {
                            onAddBookmark(meta.number, meta.name, ayahs.firstOrNull()?.numberInSurah ?: 1, "علامة توقف في التلاوة")
                        }) {
                            Icon(Icons.Default.Bookmark, contentDescription = "حفظ علامة", tint = palette.goldAccent)
                        }
                    }
                }
            )

            when {
                loadingAyahs -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = palette.goldAccent)
                }
                loadError != null -> Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
                    Text(loadError!!, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                }
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (meta.number != 1 && meta.number != 9) {
                        item {
                            Text(
                                text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = AmiriFontFamily,
                                    fontSize = (fontSizeSp + 2).sp
                                ),
                                color = palette.goldAccent,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            )
                        }
                    }
                    items(ayahs, key = { it.numberInSurah }) { ayah ->
                        GlassCard(
                            borderColor = Color(0x44D4AF37),
                            backgroundColor = Color(0xCC121E1D),
                            onClick = {
                                onAddBookmark(meta.number, meta.name, ayah.numberInSurah, "توقفت عند الآية ${ayah.numberInSurah}")
                            }
                        ) {
                            Text(
                                text = "${ayah.text}  ﴿${ayah.numberInSurah}﴾",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = AmiriFontFamily,
                                    fontSize = fontSizeSp.sp,
                                    lineHeight = (fontSizeSp * 1.85f).sp
                                ),
                                color = Color(0xFFFFF8E8),
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    } else {
        val bookmarks = (bookmarksState as? UiState.Success)?.data.orEmpty()
        Column(modifier = Modifier.fillMaxSize()) {
            SectionTopBar(title = title, subtitle = "المصحف الشريف • 114 سورة كاملة", onBack = onBack)

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Islamic Lantern Banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .clip(RoundedCornerShape(24.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_quran_header_1797730369411),
                            contentDescription = "خلفية القرآن الكريم",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.horizontalGradient(listOf(Color(0xBB0C1817), Color(0x330C1817))))
                                .padding(16.dp)
                        ) {
                            Column(modifier = Modifier.align(Alignment.CenterStart)) {
                                Text("آية الكرسي", style = MaterialTheme.typography.labelLarge, color = palette.goldAccent)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = QuranData.ayatAlKursi.take(78) + "…",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = AmiriFontFamily),
                                    color = Color(0xFFFFF8E8),
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }

                // Filter & Search
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !showBookmarksOnly, onClick = { showBookmarksOnly = false }, label = { Text("السور (114)") })
                        FilterChip(selected = showBookmarksOnly, onClick = { showBookmarksOnly = true }, label = { Text("العلامات (${bookmarks.size})") })
                    }
                    Spacer(Modifier.height(8.dp))
                    if (!showBookmarksOnly) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("ابحث عن اسم السورة...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.goldAccent) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (showBookmarksOnly) {
                    if (bookmarks.isEmpty()) {
                        item {
                            Text("اضغط على أي آية أثناء القراءة لحفظ علامة التلاوة.", color = palette.mutedText)
                        }
                    } else {
                        items(bookmarks, key = { it.id }) { bm ->
                            GlassCard(
                                borderColor = Color(0x66D4AF37),
                                onClick = {
                                    QuranData.allSurahs.firstOrNull { it.number == bm.surahNumber.toInt() }?.let { openSurah(it) }
                                }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Bookmark, contentDescription = null, tint = palette.goldAccent)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("سورة ${bm.surahName} • آية ${bm.ayahNumber}", color = Color.White, fontWeight = FontWeight.Bold)
                                        Text(bm.note, style = MaterialTheme.typography.bodySmall, color = palette.mutedText)
                                    }
                                    IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف العلامة", tint = palette.mutedText)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val filtered = QuranData.allSurahs.filter {
                        search.isBlank() || it.name.contains(search) || "${it.number}" == search.trim()
                    }
                    items(filtered, key = { it.number }) { meta ->
                        val isOfflineReady = QuranData.bundledSurahs.containsKey(meta.number)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.glassSurface,
                            border = BorderStroke(1.dp, if (isOfflineReady) Color(0x66D4AF37) else palette.glassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openSurah(meta) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x28D4AF37)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${meta.number}", color = palette.goldAccent, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "سورة ${meta.name}",
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = AmiriFontFamily, fontSize = 20.sp),
                                        color = Color.White
                                    )
                                    Text("${meta.revelation} • ${meta.ayahCount} آية", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                                }
                                if (isOfflineReady) {
                                    Text("دون نت", style = MaterialTheme.typography.labelSmall, color = Color(0xFF63D4A5))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
