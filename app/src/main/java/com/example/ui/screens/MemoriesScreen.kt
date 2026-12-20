package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.MemoryItem
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalRomanticPalette

@Composable
fun MemoriesScreen(
    title: String,
    memoriesState: UiState<List<MemoryItem>>,
    onAddMemory: (title: String, story: String, dateLabel: String, place: String, mood: String, photoUri: String?) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalRomanticPalette.current
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = Color(0xFFC77DFF),
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.testTag("add_memory_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "إضافة ذكرى")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SectionTopBar(title = title, subtitle = "حكاياتنا وأجمل الأيام معاً", onBack = onBack)

            when (memoriesState) {
                UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = palette.primaryGlow)
                }
                is UiState.Error -> EmptyStateView(
                    icon = Icons.Default.AutoAwesome,
                    title = "تعذر تحميل الذكريات",
                    subtitle = memoriesState.message
                )
                is UiState.Success -> {
                    val list = memoriesState.data.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    if (list.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.AutoAwesome,
                            title = "دفتر الذكريات بانتظارك",
                            subtitle = "احفظ أول ذكرى جميلة مع المكان والقصة والصورة",
                            actionLabel = "إضافة ذكرى",
                            onAction = { showAdd = true }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(list, key = { it.id }) { item ->
                                GlassCard(borderColor = Color(0x66C77DFF)) {
                                    if (!item.photoUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = item.photoUri,
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(170.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                        )
                                        Spacer(Modifier.height(10.dp))
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = AmiriFontFamily),
                                            color = Color.White,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = palette.primaryGlow.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = item.mood,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.goldAccent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        IconButton(onClick = { onDeleteMemory(item.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف الذكرى", tint = palette.mutedText)
                                        }
                                    }
                                    if (item.story.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = item.story,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = Color(0xFFF3E2E9)
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (item.place.isNotBlank()) {
                                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = palette.goldAccent, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(item.place, style = MaterialTheme.typography.bodyMedium, color = palette.mutedText)
                                            Spacer(Modifier.width(14.dp))
                                        }
                                        if (item.dateLabel.isNotBlank()) {
                                            Text(item.dateLabel, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = palette.primaryGlow)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var memTitle by remember { mutableStateOf("") }
        var story by remember { mutableStateOf("") }
        var dateLabel by remember { mutableStateOf("ديسمبر 2026") }
        var place by remember { mutableStateOf("") }
        var mood by remember { mutableStateOf("سعيد ورومانسي") }
        var photoUri by remember { mutableStateOf<String?>(null) }

        val picker = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri -> if (uri != null) photoUri = uri.toString() }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = Color(0xFF280E20),
            title = { Text("تخليد ذكرى جديدة", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = memTitle, onValueChange = { memTitle = it }, label = { Text("عنوان الذكرى") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = story, onValueChange = { story = it }, label = { Text("تفاصيل الحكاية") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = place, onValueChange = { place = it }, label = { Text("المكان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dateLabel, onValueChange = { dateLabel = it }, label = { Text("التاريخ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mood, onValueChange = { mood = it }, label = { Text("الشعور") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoUri == null) "إرفاق صورة (اختياري)" else "تم اختيار صورة ✓")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddMemory(memTitle, story, dateLabel, place, mood, photoUri)
                    showAdd = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("إلغاء") } }
        )
    }
}
