package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.example.data.NoteItem
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.LocalRomanticPalette
import com.example.ui.theme.NoteColorsHex

@Composable
fun NotesScreen(
    title: String,
    notesState: UiState<List<NoteItem>>,
    onSaveNote: (id: String?, title: String, content: String, colorHex: String, pinned: Boolean) -> Unit,
    onTogglePin: (id: String, pinned: Boolean) -> Unit,
    onDeleteNote: (id: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalRomanticPalette.current
    var search by remember { mutableStateOf("") }
    var editingNote by remember { mutableStateOf<NoteItem?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingNote = null; showEditor = true },
                containerColor = palette.primaryGlow,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.testTag("add_note_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "إضافة ملاحظة")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SectionTopBar(title = title, subtitle = "خواطرك وملاحظاتك المحفوظة سحابياً", onBack = onBack)

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("ابحث في ملاحظاتك...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.goldAccent) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            when (notesState) {
                UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = palette.primaryGlow)
                }
                is UiState.Error -> EmptyStateView(
                    icon = Icons.Default.EditNote,
                    title = "تعذر تحميل الملاحظات",
                    subtitle = notesState.message
                )
                is UiState.Success -> {
                    val filtered = notesState.data
                        .filter {
                            search.isBlank() ||
                                it.title.contains(search, ignoreCase = true) ||
                                it.content.contains(search, ignoreCase = true)
                        }
                        .sortedWith(compareByDescending<NoteItem> { it.pinned }.thenByDescending { it.updatedAt?.toDate()?.time ?: 0L })

                    if (filtered.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.EditNote,
                            title = "لا توجد ملاحظات بعد",
                            subtitle = "اضغط + لتدوين أول خاطرة أو ملاحظة جميلة",
                            actionLabel = "إضافة ملاحظة",
                            onAction = { editingNote = null; showEditor = true }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { note ->
                                val cardColor = remember(note.colorHex) {
                                    try { Color(note.colorHex.toColorInt()).copy(alpha = 0.88f) }
                                    catch (_: Exception) { palette.glassSurface }
                                }
                                GlassCard(
                                    backgroundColor = cardColor,
                                    borderColor = if (note.pinned) palette.goldAccent.copy(alpha = 0.7f) else palette.glassBorder,
                                    onClick = { editingNote = note; showEditor = true }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = note.title,
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { onTogglePin(note.id, !note.pinned) }) {
                                            Icon(
                                                imageVector = if (note.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                contentDescription = "تثبيت",
                                                tint = if (note.pinned) palette.goldAccent else palette.mutedText
                                            )
                                        }
                                        IconButton(onClick = { onDeleteNote(note.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = palette.mutedText)
                                        }
                                    }
                                    if (note.content.isNotBlank()) {
                                        Text(
                                            text = note.content,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = Color(0xFFF3E2E9),
                                            maxLines = 5,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        NoteEditorDialog(
            initial = editingNote,
            onDismiss = { showEditor = false },
            onSave = { t, c, colorHex, pinned ->
                onSaveNote(editingNote?.id, t, c, colorHex, pinned)
                showEditor = false
            }
        )
    }
}

@Composable
private fun NoteEditorDialog(
    initial: NoteItem?,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, colorHex: String, pinned: Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var content by remember { mutableStateOf(initial?.content.orEmpty()) }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: NoteColorsHex.first()) }
    var pinned by remember { mutableStateOf(initial?.pinned ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF280E20),
        title = { Text(if (initial == null) "ملاحظة جديدة" else "تعديل الملاحظة", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("العنوان") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("نص الملاحظة") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("لون البطاقة", style = MaterialTheme.typography.labelMedium, color = Color(0xFFD8B2C3))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoteColorsHex.forEach { hex ->
                        val c = Color(hex.toColorInt())
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (colorHex == hex) 2.5.dp else 1.dp,
                                    color = if (colorHex == hex) Color.White else Color(0x55FFFFFF),
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, content, colorHex, pinned) }) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
