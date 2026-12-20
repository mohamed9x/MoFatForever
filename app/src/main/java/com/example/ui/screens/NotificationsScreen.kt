package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppNotificationItem
import com.example.data.AppSection
import com.example.data.NotificationHelper
import com.example.data.UiState
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.LocalRomanticPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class NotifFilter(val label: String) {
    ALL("الكل"),
    UNREAD("غير مقروء"),
    MESSAGE("رسائل"),
    ACTIVITY("نشاطاتي"),
    REMINDER("تذكيرات")
}

@Composable
fun NotificationsScreen(
    title: String,
    notificationsState: UiState<List<AppNotificationItem>>,
    onAddReminder: (title: String, message: String, pushSystem: Boolean) -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: (List<AppNotificationItem>) -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: (List<AppNotificationItem>) -> Unit,
    onOpenSection: (AppSection) -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val palette = LocalRomanticPalette.current

    var systemEnabled by remember { mutableStateOf(NotificationHelper.hasSystemNotificationPermission(context)) }
    var filter by remember { mutableStateOf(NotifFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        systemEnabled = granted
        if (granted) {
            NotificationHelper.ensureChannel(context)
            onToast("تم تفعيل إشعارات الهاتف بنجاح 🔔")
        } else {
            onToast("يمكنك متابعة جميع الإشعارات داخل هذا القسم دائماً")
        }
    }

    val allItems = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = allItems.count { !it.isRead }
    val filteredItems = remember(allItems, filter) {
        when (filter) {
            NotifFilter.ALL -> allItems
            NotifFilter.UNREAD -> allItems.filter { !it.isRead }
            NotifFilter.MESSAGE -> allItems.filter { it.category == "MESSAGE" }
            NotifFilter.ACTIVITY -> allItems.filter { it.category == "ACTIVITY" || it.category == "SYSTEM" }
            NotifFilter.REMINDER -> allItems.filter { it.category == "REMINDER" }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            SectionTopBar(
                title = title,
                subtitle = if (unreadCount > 0) "$unreadCount إشعار غير مقروء • سجل خطواتك ورسائلك" else "كل الإشعارات مقروءة ✨",
                onBack = onBack,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (unreadCount > 0) {
                            IconButton(
                                onClick = { onMarkAllRead(allItems) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("notif_mark_all_read_button")
                            ) {
                                Icon(Icons.Default.DoneAll, contentDescription = "تحديد الكل كمقروء", tint = palette.goldAccent)
                            }
                        }
                        if (allItems.isNotEmpty()) {
                            IconButton(
                                onClick = { onClearAll(allItems) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("notif_clear_all_button")
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = "مسح السجل", tint = palette.mutedText)
                            }
                        }
                    }
                }
            )

            // System notification permission banner (optional)
            GlassCard(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                borderColor = if (systemEnabled) Color(0xFF63D4A5).copy(alpha = 0.5f) else palette.goldAccent.copy(alpha = 0.45f),
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (systemEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                        contentDescription = null,
                        tint = if (systemEnabled) Color(0xFF63D4A5) else palette.goldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (systemEnabled) "تنبيهات الهاتف مفعّلة" else "تنبيهات الهاتف اختيارية",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = if (systemEnabled) {
                                "تصلك إشعارات الرسائل والتذكيرات حتى خارج الشاشة."
                            } else {
                                "فعّلها ليصلك تنبيه فوري عند وصول رسالة أو تذكير."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    if (!systemEnabled) {
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.height(48.dp).testTag("notif_enable_system_button")
                        ) {
                            Text("تفعيل", color = palette.goldAccent)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                NotificationHelper.showLocalNotification(
                                    context,
                                    "إشعارات MoFatForeverapp",
                                    "التنبيهات تعمل بنجاح! ستصلك رسائلك وتذكيراتك هنا."
                                )
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = "تجربة تنبيه", tint = Color(0xFF63D4A5))
                        }
                    }
                }
            }

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NotifFilter.entries.forEach { f ->
                    val label = if (f == NotifFilter.UNREAD && unreadCount > 0) "${f.label} ($unreadCount)" else f.label
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(label) },
                        modifier = Modifier.testTag("notif_filter_${f.name.lowercase()}")
                    )
                }
            }

            when (notificationsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = palette.goldAccent)
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(notificationsState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UiState.Success -> {
                    if (filteredItems.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = null,
                                    tint = palette.goldAccent.copy(alpha = 0.6f),
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "لا توجد إشعارات في هذا التصنيف بعد",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "كل خطوة تقوم بها أو رسالة تصلك أو تذكير تضيفه سيظهر هنا تلقائياً.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedText
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredItems, key = { it.id }) { item ->
                                NotificationCard(
                                    item = item,
                                    onClick = {
                                        if (!item.isRead) onMarkRead(item.id)
                                        val target = AppSection.entries.firstOrNull { it.id == item.targetSectionId }
                                        if (target != null && target != AppSection.NOTIFICATIONS) {
                                            onOpenSection(target)
                                        }
                                    },
                                    onDelete = { onDelete(item.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = palette.goldAccent,
            contentColor = Color(0xFF231104),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("notif_add_reminder_fab")
        ) {
            Icon(Icons.Default.AddAlert, contentDescription = "إضافة تذكير")
        }
    }

    if (showAddDialog) {
        var rTitle by remember { mutableStateOf("") }
        var rMessage by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = Color(0xFF240B1B),
            title = { Text("إضافة تذكير أو إشعار خاص", color = palette.goldAccent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = rTitle,
                        onValueChange = { rTitle = it },
                        label = { Text("عنوان التذكير") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rMessage,
                        onValueChange = { rMessage = it },
                        label = { Text("التفاصيل") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (rTitle.isNotBlank()) {
                            onAddReminder(rTitle.trim(), rMessage.trim(), systemEnabled)
                            showAddDialog = false
                        } else {
                            onToast("أدخل عنوان التذكير أولاً")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryGlow)
                ) { Text("حفظ التذكير") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("إلغاء", color = palette.mutedText) }
            }
        )
    }
}

@Composable
private fun NotificationCard(
    item: AppNotificationItem,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalRomanticPalette.current
    val (icon, color, badge) = categoryMeta(item.category)
    val timeText = remember(item.createdAt) {
        val date: Date? = item.createdAt?.toDate()
        if (date != null) {
            SimpleDateFormat("dd MMM • HH:mm", Locale.forLanguageTag("ar")).format(date)
        } else "الآن"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (!item.isRead) color.copy(alpha = 0.16f) else palette.glassSurface,
        border = BorderStroke(
            width = if (!item.isRead) 1.3.dp else 0.8.dp,
            color = if (!item.isRead) color.copy(alpha = 0.6f) else palette.glassBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("notif_item_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.2f))
                    .border(1.dp, color.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = badge, tint = color, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!item.isRead) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(palette.goldAccent)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (!item.isRead) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (item.message.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFEBD9E1),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$badge • $timeText",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Default.Delete, contentDescription = "حذف الإشعار", tint = palette.mutedText)
            }
        }
    }
}

private fun categoryMeta(category: String): Triple<ImageVector, Color, String> = when (category) {
    "MESSAGE" -> Triple(Icons.Default.Forum, Color(0xFFFF5D8F), "رسالة")
    "REMINDER" -> Triple(Icons.Default.NotificationsActive, Color(0xFFFFD166), "تذكير")
    "SYSTEM" -> Triple(Icons.Default.Settings, Color(0xFF72EFDD), "النظام")
    else -> Triple(Icons.Default.History, Color(0xFF64B5F6), "نشاط")
}
