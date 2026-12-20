package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatCodeEntry
import com.example.data.ChatMessage
import com.example.data.UiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.RomanticPrimaryButton
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.LocalRomanticPalette

@Composable
fun LoveChatScreen(
    title: String,
    currentUserId: String,
    activeRoomId: String?,
    activeRoomTitle: String,
    savedCodesState: UiState<List<ChatCodeEntry>>,
    messagesState: UiState<List<ChatMessage>>,
    onJoinByCode: (secretCode: String, partnerName: String) -> Unit,
    onOpenSavedRoom: (ChatCodeEntry) -> Unit,
    onCloseRoom: () -> Unit,
    onSendMessage: (text: String, moodEmoji: String) -> Unit,
    onDeleteMessage: (messageId: String) -> Unit,
    onDeleteSavedCode: (codeId: String) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalRomanticPalette.current
    BackHandler {
        if (activeRoomId != null) onCloseRoom() else onBack()
    }

    if (activeRoomId == null) {
        // Lobby: Enter secret code to chat with anyone possessing the same code!
        var codeInput by remember { mutableStateOf("") }
        var partnerName by remember { mutableStateOf("") }

        Column(modifier = Modifier.fillMaxSize()) {
            SectionTopBar(
                title = title,
                subtitle = "كل رمز يفتح غرفة دردشة خاصة مع من يملكه",
                onBack = onBack
            )

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GlassCard(borderColor = palette.primaryGlow.copy(alpha = 0.55f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Key, contentDescription = null, tint = palette.goldAccent)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "افتح دردشة برمز سري مشترك",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "أدخل أي رمز سري خاص بكما؛ كل شخص يكتب نفس الرمز يدخل معك لنفس غرفة الحب مباشرة، ويمكنك امتلاك رموز مختلفة لأشخاص مختلفين.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.mutedText
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = partnerName,
                            onValueChange = { partnerName = it },
                            label = { Text("اسم الشخص أو عنوان الغرفة") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { codeInput = it },
                            label = { Text("الرمز السري المشترك (مثال: MoFat2910)") },
                            leadingIcon = { Icon(Icons.Default.LockOpen, contentDescription = null, tint = palette.goldAccent) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_secret_code_input")
                        )
                        Spacer(Modifier.height(14.dp))
                        RomanticPrimaryButton(
                            text = "دخول إلى غرفة رسائل الحب",
                            icon = Icons.Default.Favorite,
                            enabled = codeInput.trim().length >= 2,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "join_chat_room_button",
                            onClick = {
                                onJoinByCode(codeInput, partnerName.ifBlank { "محادثة خاصة" })
                                codeInput = ""
                                partnerName = ""
                            }
                        )
                    }
                }

                item {
                    Text(
                        "رموزك المحفوظة",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.goldAccent
                    )
                }

                when (savedCodesState) {
                    UiState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(18.dp), Alignment.Center) {
                            CircularProgressIndicator(color = palette.primaryGlow)
                        }
                    }
                    is UiState.Error -> item {
                        Text(savedCodesState.message, color = MaterialTheme.colorScheme.error)
                    }
                    is UiState.Success -> {
                        val codes = savedCodesState.data
                        if (codes.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Default.Forum,
                                    title = "لا توجد غرف محفوظة بعد",
                                    subtitle = "أدخل رمزاً أعلاه لبدء أول محادثة سرية دافئة"
                                )
                            }
                        } else {
                            items(codes, key = { it.id }) { entry ->
                                GlassCard(
                                    onClick = { onOpenSavedRoom(entry) },
                                    borderColor = palette.goldAccent.copy(alpha = 0.4f)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(CircleShape)
                                                .background(palette.primaryGlow.copy(alpha = 0.22f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Favorite, contentDescription = null, tint = palette.primaryGlow)
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.partnerName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                            Text("تلميح الرمز: ${entry.codeHint}", style = MaterialTheme.typography.bodyMedium, color = palette.goldAccent)
                                        }
                                        IconButton(onClick = { onDeleteSavedCode(entry.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف الرمز", tint = palette.mutedText)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Active Real-Time Chat Room
        var messageText by remember { mutableStateOf("") }
        var selectedEmoji by remember { mutableStateOf("❤️") }
        val emojis = listOf("❤️", "💕", "🌹", "✨", "🥰", "🌙")
        val listState = rememberLazyListState()

        val messages = (messagesState as? UiState.Success)?.data.orEmpty()
        LaunchedEffect(messages.size) {
            if (messages.isNotEmpty()) {
                listState.animateScrollToItem(messages.size - 1)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            SectionTopBar(
                title = activeRoomTitle,
                subtitle = "غرفة رسائل حب مشفّرة بالرمز المشترك",
                onBack = onCloseRoom
            )

            Box(modifier = Modifier.weight(1f)) {
                when (messagesState) {
                    UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                        CircularProgressIndicator(color = palette.primaryGlow)
                    }
                    is UiState.Error -> EmptyStateView(
                        icon = Icons.Default.Forum,
                        title = "تعذر تحميل الرسائل",
                        subtitle = messagesState.message
                    )
                    is UiState.Success -> {
                        if (messages.isEmpty()) {
                            EmptyStateView(
                                icon = Icons.Default.Favorite,
                                title = "ابدأ أول رسالة حب",
                                subtitle = "كل شخص يملك نفس الرمز سيرى رسائلك فوراً"
                            )
                        } else {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(messages, key = { it.id }) { msg ->
                                    val isMine = msg.senderId == currentUserId
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(
                                                topStart = 20.dp,
                                                topEnd = 20.dp,
                                                bottomStart = if (isMine) 20.dp else 6.dp,
                                                bottomEnd = if (isMine) 6.dp else 20.dp
                                            ),
                                            color = if (isMine) Color.Transparent else palette.glassSurface,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isMine) palette.goldAccent.copy(alpha = 0.4f) else palette.glassBorder
                                            ),
                                            modifier = Modifier
                                                .widthIn(max = 285.dp)
                                                .clip(RoundedCornerShape(20.dp))
                                                .then(
                                                    if (isMine) Modifier.background(
                                                        Brush.horizontalGradient(
                                                            listOf(palette.primaryGlow.copy(alpha = 0.85f), Color(0xFF9F2F64))
                                                        )
                                                    ) else Modifier
                                                )
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = "${msg.moodEmoji} ${msg.senderName}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isMine) Color(0xFFFFE599) else palette.goldAccent,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (isMine) {
                                                        Spacer(Modifier.width(8.dp))
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = "حذف الرسالة",
                                                            tint = Color.White.copy(alpha = 0.7f),
                                                            modifier = Modifier
                                                                .size(16.dp)
                                                                .clickable { onDeleteMessage(msg.id) }
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = msg.text,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = Color.White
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

            // Emoji Mood Strip + Input Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xCC180814))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    emojis.forEach { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 20.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selectedEmoji == emoji) palette.primaryGlow.copy(alpha = 0.35f) else Color.Transparent)
                                .clickable { selectedEmoji = emoji }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        placeholder = { Text("اكتب رسالة حب...") },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (messageText.isNotBlank()) {
                                onSendMessage(messageText, selectedEmoji)
                                messageText = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.primaryGlow)
                            .testTag("send_chat_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال", tint = Color.White)
                    }
                }
            }
        }
    }
}
