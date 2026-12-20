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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.DailyTaskItem
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.LocalRomanticPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DailyTasksScreen(
    title: String,
    tasksState: UiState<List<DailyTaskItem>>,
    onAddTask: (title: String, priority: String, category: String, dueDateIso: String) -> Unit,
    onToggleTask: (id: String, completed: Boolean) -> Unit,
    onDeleteTask: (String) -> Unit,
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
                containerColor = Color(0xFF63D4A5),
                contentColor = Color(0xFF062016),
                shape = CircleShape,
                modifier = Modifier.testTag("add_task_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "إضافة مهمة")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SectionTopBar(title = title, subtitle = "نظم مهام يومك بسلاسة وهدوء", onBack = onBack)

            when (tasksState) {
                UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = palette.primaryGlow)
                }
                is UiState.Error -> EmptyStateView(
                    icon = Icons.Default.CheckCircle,
                    title = "تعذر تحميل المهام",
                    subtitle = tasksState.message
                )
                is UiState.Success -> {
                    val list = tasksState.data.sortedWith(compareBy<DailyTaskItem> { it.completed }.thenByDescending { it.createdAt?.toDate()?.time ?: 0L })
                    val done = list.count { it.completed }
                    val progress = if (list.isEmpty()) 0f else done.toFloat() / list.size

                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        borderColor = Color(0x6663D4A5)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("إنجاز اليوم", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("$done / ${list.size} (${(progress * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge, color = Color(0xFF63D4A5))
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = Color(0xFF63D4A5),
                            trackColor = Color(0x3363D4A5),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }

                    if (list.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.CheckCircle,
                            title = "قائمة مهامك فارغة",
                            subtitle = "أضف مهام اليوم وتابع إنجازك بكل يسر",
                            actionLabel = "إضافة مهمة",
                            onAction = { showAdd = true }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(list, key = { it.id }) { task ->
                                val prioColor = when (task.priority) {
                                    "HIGH" -> Color(0xFFFF6B6B)
                                    "LOW" -> Color(0xFF64B5F6)
                                    else -> Color(0xFFE9C46A)
                                }
                                GlassCard(contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = task.completed,
                                            onCheckedChange = { onToggleTask(task.id, it) },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = Color(0xFF63D4A5),
                                                uncheckedColor = palette.mutedText
                                            )
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = task.title,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                                ),
                                                color = if (task.completed) palette.mutedText else Color.White
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = prioColor.copy(alpha = 0.18f)
                                                ) {
                                                    Text(
                                                        text = when (task.priority) { "HIGH" -> "عالية"; "LOW" -> "هادئة"; else -> "متوسطة" },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = prioColor,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Text(task.category, style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                                            }
                                        }
                                        IconButton(onClick = { onDeleteTask(task.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف المهمة", tint = palette.mutedText)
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
        var taskTitle by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("يومي") }
        var priority by remember { mutableStateOf("MEDIUM") }
        val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = Color(0xFF280E20),
            title = { Text("مهمة يومية جديدة", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = taskTitle, onValueChange = { taskTitle = it }, label = { Text("المهمة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("التصنيف") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("HIGH" to "عالية", "MEDIUM" to "متوسطة", "LOW" to "هادئة").forEach { (code, lbl) ->
                            FilterChip(selected = priority == code, onClick = { priority = code }, label = { Text(lbl) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddTask(taskTitle, priority, category, todayIso)
                    showAdd = false
                }) { Text("إضافة") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("إلغاء") } }
        )
    }
}
