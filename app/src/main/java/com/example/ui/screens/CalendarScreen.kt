package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.CalendarEventItem
import com.example.data.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.LocalRomanticPalette
import java.util.Calendar
import java.util.Locale

private data class BuiltInOccasion(
    val title: String,
    val dateIso: String,
    val category: String,
    val details: String
)

private val builtInOccasions = listOf(
    BuiltInOccasion("يوم الحب العالمي", "2027-02-14", "ROMANTIC", "يوم خاص للاحتفال بالحب والذكريات"),
    BuiltInOccasion("عيد الفطر المبارك (تقريبي)", "2027-03-09", "EID", "كل عام وأنتِ بخير وعيد سعيد"),
    BuiltInOccasion("عيد الأضحى المبارك (تقريبي)", "2027-05-16", "EID", "أضحى مبارك وأيام مليئة بالفرح"),
    BuiltInOccasion("رأس السنة الهجرية (تقريبي)", "2027-06-06", "HOLIDAY", "بداية عام هجري جديد مبارك"),
    BuiltInOccasion("المولد النبوي الشريف (تقريبي)", "2027-08-15", "HOLIDAY", "ذكرى ميلاد خير الأنام ﷺ"),
    BuiltInOccasion("رأس السنة الميلادية", "2027-01-01", "HOLIDAY", "عام جديد يبدأ معك بحب وأمل")
)

@Composable
fun CalendarScreen(
    title: String,
    eventsState: UiState<List<CalendarEventItem>>,
    onAddEvent: (title: String, details: String, dateIso: String, category: String, reminderEnabled: Boolean) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val palette = LocalRomanticPalette.current
    val todayCal = remember { Calendar.getInstance() }
    var selectedYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableIntStateOf(todayCal.get(Calendar.DAY_OF_MONTH)) }
    var showAddDialog by remember { mutableStateOf(false) }

    var notifGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notifGranted = granted }

    val monthNames = remember {
        listOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
    }
    val dayHeaders = remember { listOf("ح", "ن", "ث", "ر", "خ", "ج", "س") }

    val monthCal = remember(selectedYear, selectedMonth) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYear)
            set(Calendar.MONTH, selectedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOffset = monthCal.get(Calendar.DAY_OF_WEEK) - 1

    val selectedDateIso = String.format(Locale.US, "%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay)

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = Color(0xFF64B5F6),
                contentColor = Color(0xFF061B2C),
                shape = CircleShape,
                modifier = Modifier.testTag("add_event_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "إضافة تذكير أو مناسبة")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SectionTopBar(title = title, subtitle = "الأعياد والعطل والمناسبات والتذكير", onBack = onBack)

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Optional Notification Permission Banner
                if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    item {
                        GlassCard(borderColor = palette.goldAccent.copy(alpha = 0.45f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = palette.goldAccent)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "تفعيل إذن الإشعارات الاختياري للتذكير بالمناسبات",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                    Text("تفعيل", color = palette.goldAccent)
                                }
                            }
                        }
                    }
                }

                // Monthly Calendar Card
                item {
                    GlassCard(borderColor = Color(0x5564B5F6)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = {
                                if (selectedMonth == 0) { selectedMonth = 11; selectedYear-- }
                                else selectedMonth--
                            }) { Text("السابق", color = palette.goldAccent) }
                            Text(
                                text = "${monthNames[selectedMonth]} $selectedYear",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            TextButton(onClick = {
                                if (selectedMonth == 11) { selectedMonth = 0; selectedYear++ }
                                else selectedMonth++
                            }) { Text("التالي", color = palette.goldAccent) }
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            dayHeaders.forEach { d ->
                                Text(
                                    text = d,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.mutedText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))

                        val totalCells = firstDayOffset + daysInMonth
                        val rows = (totalCells + 6) / 7
                        for (r in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                for (c in 0 until 7) {
                                    val cellIdx = r * 7 + c
                                    val dayNum = cellIdx - firstDayOffset + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val isSelected = dayNum == selectedDay
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1.1f)
                                                .padding(2.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) palette.primaryGlow else Color.Transparent)
                                                .border(
                                                    width = if (isSelected) 1.dp else 0.dp,
                                                    color = if (isSelected) palette.goldAccent else Color.Transparent,
                                                    shape = CircleShape
                                                )
                                                .clickable { selectedDay = dayNum },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                ),
                                                color = if (isSelected) Color.White else Color(0xFFEBD9E1)
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Custom User Events
                item {
                    Text(
                        text = "مناسباتك وتذكيراتك",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.goldAccent
                    )
                }

                when (eventsState) {
                    UiState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(20.dp), Alignment.Center) {
                            CircularProgressIndicator(color = palette.primaryGlow)
                        }
                    }
                    is UiState.Error -> item {
                        Text(eventsState.message, color = MaterialTheme.colorScheme.error)
                    }
                    is UiState.Success -> {
                        val userEvents = eventsState.data.sortedBy { it.dateIso }
                        if (userEvents.isEmpty()) {
                            item {
                                Text(
                                    "لا توجد تذكيرات مضافة بعد — اضغط + لإضافة ذكرى أو موعد في $selectedDateIso",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.mutedText
                                )
                            }
                        } else {
                            items(userEvents, key = { it.id }) { ev ->
                                EventRowCard(
                                    title = ev.title,
                                    details = ev.details,
                                    dateIso = ev.dateIso,
                                    category = ev.category,
                                    onDelete = { onDeleteEvent(ev.id) }
                                )
                            }
                        }
                    }
                }

                // Upcoming Eid, Holidays & Romantic Occasions
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "أهم الأعياد والعطل والمناسبات",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFF64B5F6)
                    )
                }
                items(builtInOccasions, key = { it.title }) { occ ->
                    EventRowCard(
                        title = occ.title,
                        details = occ.details,
                        dateIso = occ.dateIso,
                        category = occ.category,
                        onDelete = null
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        var evTitle by remember { mutableStateOf("") }
        var evDetails by remember { mutableStateOf("") }
        var evDate by remember { mutableStateOf(selectedDateIso) }
        var evCat by remember { mutableStateOf("ROMANTIC") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = Color(0xFF280E20),
            title = { Text("إضافة مناسبة أو تذكير", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = evTitle, onValueChange = { evTitle = it }, label = { Text("عنوان المناسبة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = evDetails, onValueChange = { evDetails = it }, label = { Text("التفاصيل") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = evDate, onValueChange = { evDate = it }, label = { Text("التاريخ (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ROMANTIC" to "حب", "EID" to "عيد", "HOLIDAY" to "عطلة", "REMINDER" to "تذكير").forEach { (code, lbl) ->
                            FilterChip(
                                selected = evCat == code,
                                onClick = { evCat = code },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddEvent(evTitle, evDetails, evDate, evCat, notifGranted)
                    showAddDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun EventRowCard(
    title: String,
    details: String,
    dateIso: String,
    category: String,
    onDelete: (() -> Unit)?
) {
    val accent = when (category) {
        "EID" -> Color(0xFF63D4A5)
        "HOLIDAY" -> Color(0xFF64B5F6)
        "ROMANTIC" -> Color(0xFFF46B96)
        else -> Color(0xFFE9C46A)
    }
    val label = when (category) {
        "EID" -> "عيد"
        "HOLIDAY" -> "عطلة"
        "ROMANTIC" -> "حب"
        else -> "تذكير"
    }
    GlassCard(borderColor = accent.copy(alpha = 0.45f), contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                if (details.isNotBlank()) {
                    Text(details, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD8B2C3))
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.18f),
                        border = BorderStroke(0.6.dp, accent.copy(alpha = 0.5f))
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = accent, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                    Text(dateIso, style = MaterialTheme.typography.labelSmall, color = Color(0xFFE9C46A))
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "حذف المناسبة", tint = Color(0xFFD8B2C3))
                }
            }
        }
    }
}
