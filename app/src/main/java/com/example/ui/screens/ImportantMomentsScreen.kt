package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.sp
import com.example.data.MomentItem
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.LocalRomanticPalette
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

@Composable
fun ImportantMomentsScreen(
    title: String,
    momentsState: UiState<List<MomentItem>>,
    onAddMoment: (title: String, subtitle: String, dateIso: String, category: String, pinned: Boolean) -> Unit,
    onDeleteMoment: (String) -> Unit,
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
                containerColor = Color(0xFFFF9F68),
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.testTag("add_moment_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "إضافة لحظة مهمة")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SectionTopBar(title = title, subtitle = "عداد الأيام للحظاتنا الخالدة", onBack = onBack)

            when (momentsState) {
                UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = palette.goldAccent)
                }
                is UiState.Error -> EmptyStateView(
                    icon = Icons.Default.Stars,
                    title = "تعذر تحميل اللحظات",
                    subtitle = momentsState.message
                )
                is UiState.Success -> {
                    val itemsList = momentsState.data.sortedByDescending { it.pinned }
                    if (itemsList.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.Stars,
                            title = "أضف أهم تواريخ حياتكما",
                            subtitle = "احسب الأيام منذ أول لقاء، الخطوبة، أو الذكرى القادمة",
                            actionLabel = "إضافة لحظة",
                            onAction = { showAdd = true }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(itemsList, key = { it.id }) { moment ->
                                val (daysCount, label) = computeDaysDelta(moment.dateIso)
                                GlassCard(borderColor = Color(0x66FF9F68)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = Color(0x28FF9F68),
                                            border = BorderStroke(1.dp, Color(0x77FF9F68)),
                                            modifier = Modifier.width(86.dp)
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                                            ) {
                                                Text(
                                                    text = "$daysCount",
                                                    style = MaterialTheme.typography.headlineMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 24.sp
                                                    ),
                                                    color = palette.goldAccent
                                                )
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = moment.title,
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                            if (moment.subtitle.isNotBlank()) {
                                                Text(moment.subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.mutedText)
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "${moment.category} • ${moment.dateIso}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFFFB990)
                                            )
                                        }
                                        IconButton(onClick = { onDeleteMoment(moment.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = palette.mutedText)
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
        var mTitle by remember { mutableStateOf("") }
        var mSubtitle by remember { mutableStateOf("") }
        var mDate by remember { mutableStateOf("2026-10-29") }
        var mCategory by remember { mutableStateOf("ذكرى مميزة") }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = Color(0xFF280E20),
            title = { Text("إضافة لحظة مهمة", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mTitle, onValueChange = { mTitle = it }, label = { Text("عنوان اللحظة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mSubtitle, onValueChange = { mSubtitle = it }, label = { Text("وصف مختصر") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mDate, onValueChange = { mDate = it }, label = { Text("التاريخ (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mCategory, onValueChange = { mCategory = it }, label = { Text("التصنيف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddMoment(mTitle, mSubtitle, mDate, mCategory, true)
                    showAdd = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("إلغاء") } }
        )
    }
}

private fun computeDaysDelta(dateIso: String): Pair<Long, String> {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = sdf.parse(dateIso.trim()) ?: return 0L to "يوم"
        val now = System.currentTimeMillis()
        val diffMs = parsed.time - now
        val days = TimeUnit.MILLISECONDS.toDays(abs(diffMs))
        when {
            days == 0L -> 0L to "اليوم!"
            diffMs > 0 -> days to "يوم قادم"
            else -> days to "يوم مضى"
        }
    } catch (_: Exception) {
        0L to "تاريخ"
    }
}
