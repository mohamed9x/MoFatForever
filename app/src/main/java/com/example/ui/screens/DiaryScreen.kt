package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DiaryEntryItem
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalRomanticPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiaryScreen(
    title: String,
    diaryState: UiState<List<DiaryEntryItem>>,
    onSaveDiary: (id: String?, title: String, body: String, dateIso: String, daySlot: String, mood: String) -> Unit,
    onDeleteDiary: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalRomanticPalette.current
    var filterSlot by remember { mutableStateOf("ALL") }
    var editing by remember { mutableStateOf<DiaryEntryItem?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showEditor = true },
                containerColor = Color(0xFFFFB4CE),
                contentColor = Color(0xFF280B19),
                shape = CircleShape,
                modifier = Modifier.testTag("add_diary_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "تدوينة جديدة")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SectionTopBar(title = title, subtitle = "ما مررت به خلال اليومين الماضيين", onBack = onBack)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL" to "الكل", "TODAY" to "اليوم", "YESTERDAY" to "أمس", "ARCHIVE" to "الأرشيف").forEach { (code, lbl) ->
                    FilterChip(
                        selected = filterSlot == code,
                        onClick = { filterSlot = code },
                        label = { Text(lbl) }
                    )
                }
            }

            when (diaryState) {
                UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = palette.primaryGlow)
                }
                is UiState.Error -> EmptyStateView(
                    icon = Icons.Default.Book,
                    title = "تعذر تحميل اليوميات",
                    subtitle = diaryState.message
                )
                is UiState.Success -> {
                    val entries = diaryState.data
                        .filter { filterSlot == "ALL" || it.daySlot == filterSlot }
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                    if (entries.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.Book,
                            title = "اكتب حكاية يومك",
                            subtitle = "سجّل ما شعرت به وما مررت به خلال اليوم وأمس",
                            actionLabel = "كتابة تدوينة",
                            onAction = { editing = null; showEditor = true }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(entries, key = { it.id }) { entry ->
                                GlassCard(
                                    borderColor = Color(0x66FFB4CE),
                                    onClick = { editing = entry; showEditor = true }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = AmiriFontFamily),
                                            color = Color.White,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = palette.primaryGlow.copy(alpha = 0.22f)
                                        ) {
                                            Text(
                                                text = when (entry.daySlot) { "TODAY" -> "اليوم"; "YESTERDAY" -> "أمس"; else -> "أرشيف" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.goldAccent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        IconButton(onClick = { onDeleteDiary(entry.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف التدوينة", tint = palette.mutedText)
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(entry.body, style = MaterialTheme.typography.bodyLarge, color = Color(0xFFF3E2E9))
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "المزاج: ${entry.mood} • ${entry.dateIso}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = palette.goldAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        var dTitle by remember { mutableStateOf(editing?.title.orEmpty()) }
        var dBody by remember { mutableStateOf(editing?.body.orEmpty()) }
        var dSlot by remember { mutableStateOf(editing?.daySlot ?: "TODAY") }
        var dMood by remember { mutableStateOf(editing?.mood ?: "هادئ ومحب") }

        AlertDialog(
            onDismissRequest = { showEditor = false },
            containerColor = Color(0xFF280E20),
            title = { Text(if (editing == null) "تدوينة جديدة" else "تعديل اليومية", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dTitle, onValueChange = { dTitle = it }, label = { Text("العنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dBody, onValueChange = { dBody = it }, label = { Text("ماذا حدث في يومك؟") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dMood, onValueChange = { dMood = it }, label = { Text("حالتك النفسية / مزاجك") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("TODAY" to "اليوم", "YESTERDAY" to "أمس", "ARCHIVE" to "الأرشيف").forEach { (code, lbl) ->
                            FilterChip(selected = dSlot == code, onClick = { dSlot = code }, label = { Text(lbl) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveDiary(editing?.id, dTitle, dBody, editing?.dateIso ?: todayIso, dSlot, dMood)
                    showEditor = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text("إلغاء") } }
        )
    }
}
