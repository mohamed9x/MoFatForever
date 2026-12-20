package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.AiAssistantsCatalog
import com.example.data.AiCategory
import com.example.data.AiEngine
import com.example.data.AiPersona
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionTopBar
import com.example.ui.theme.LocalRomanticPalette
import com.example.ui.viewmodel.AiChatBubble
import com.example.ui.viewmodel.AiChatViewModel
import com.example.ui.viewmodel.AiTurnState

@Composable
fun AiChatScreen(
    title: String,
    viewModel: AiChatViewModel,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val palette = LocalRomanticPalette.current

    val selectedPersona by viewModel.selectedPersona.collectAsStateWithLifecycle()
    val selectedEngine by viewModel.selectedEngine.collectAsStateWithLifecycle()
    val highAccuracyMode by viewModel.highAccuracyMode.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val turnState by viewModel.turnState.collectAsStateWithLifecycle()

    var showDirectory by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var attachedImageUri by remember { mutableStateOf<Uri?>(null) }

    val listState = rememberLazyListState()

    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) attachedImageUri = uri
    }

    BackHandler {
        if (showDirectory) {
            showDirectory = false
        } else {
            onBack()
        }
    }

    // Auto-scroll when messages or streaming chunk updates
    LaunchedEffect(messages.size, (turnState as? AiTurnState.Streaming)?.partialText?.length) {
        val total = messages.size + if (turnState is AiTurnState.Loading || turnState is AiTurnState.Streaming) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    if (showDirectory) {
        AiDirectoryView(
            title = "مكتبة المساعدات الذكية (${AiAssistantsCatalog.allPersonas.size})",
            selectedPersona = selectedPersona,
            selectedEngine = selectedEngine,
            onSelectEngine = { viewModel.selectEngine(it) },
            onSelectPersona = {
                viewModel.selectPersona(it)
                showDirectory = false
                onToast("تم اختيار: ${it.name} ${it.emoji}")
            },
            onBack = { showDirectory = false }
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SectionTopBar(
            title = title,
            subtitle = "${selectedPersona.emoji} ${selectedPersona.name} • مجاني بـ Gemini",
            onBack = onBack,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showDirectory = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_open_directory_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "تبديل المساعد الذكي",
                            tint = palette.goldAccent
                        )
                    }
                    IconButton(
                        onClick = {
                            viewModel.clearCurrentChat()
                            onToast("تم مسح المحادثة الحالية")
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "مسح المحادثة",
                            tint = palette.mutedText
                        )
                    }
                }
            }
        )

        // Compact active engine + directory switcher strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.primaryGlow.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.5f)),
                modifier = Modifier
                    .clickable { showDirectory = true }
                    .testTag("ai_browse_120_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = palette.goldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${AiAssistantsCatalog.allPersonas.size} مساعداً",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }

            FilterChip(
                selected = highAccuracyMode,
                onClick = {
                    viewModel.toggleHighAccuracyMode()
                    onToast(
                        if (!highAccuracyMode) "تم تفعيل وضع الدقة العالية والتحقق ✅"
                        else "تم تفعيل الوضع الإبداعي المرن"
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(if (highAccuracyMode) "دقة عالية ✓" else "وضع مرن", maxLines = 1) },
                modifier = Modifier.testTag("ai_accuracy_mode_chip")
            )

            AiEngine.entries.forEach { engine ->
                val selected = engine == selectedEngine
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.selectEngine(engine) },
                    label = {
                        Text(
                            text = "${engine.labelAr.replace("Gemini ", "")} • ${engine.badgeAr}",
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("ai_engine_${engine.id}")
                )
            }
        }

        // Messages area
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && turnState is AiTurnState.Idle) {
                item {
                    AiWelcomeCard(
                        persona = selectedPersona,
                        engine = selectedEngine,
                        onPickSample = { sample ->
                            viewModel.sendMessage(context, sample, null)
                        },
                        onBrowseDirectory = { showDirectory = true }
                    )
                }
            }

            items(messages, key = { it.id }) { bubble ->
                val canVerify = !bubble.isUser && !bubble.isError &&
                    turnState !is AiTurnState.Loading && turnState !is AiTurnState.Streaming
                AiMessageBubble(
                    bubble = bubble,
                    personaEmoji = selectedPersona.emoji,
                    onCopy = {
                        clipboard.setText(AnnotatedString(bubble.text))
                        onToast("تم نسخ الرد ✨")
                    },
                    onVerify = if (canVerify) {
                        { viewModel.verifyAnswer(context, bubble.text) }
                    } else null
                )
            }

            when (val state = turnState) {
                is AiTurnState.Loading -> {
                    item(key = "loading_indicator") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.glassSurface,
                            border = BorderStroke(1.dp, palette.glassBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = palette.goldAccent,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${selectedPersona.emoji} يفكّر ويكتب الإجابة...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.goldAccent
                                )
                            }
                        }
                    }
                }
                is AiTurnState.Streaming -> {
                    item(key = "streaming_bubble") {
                        AiMessageBubble(
                            bubble = AiChatBubble(
                                isUser = false,
                                text = state.partialText,
                                engineLabel = selectedEngine.labelAr
                            ),
                            personaEmoji = selectedPersona.emoji,
                            onCopy = {},
                            onVerify = null
                        )
                    }
                }
                else -> Unit
            }
        }

        // Attached image preview
        AnimatedVisibility(visible = attachedImageUri != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.glassSurface,
                    border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = attachedImageUri,
                            contentDescription = "صورة مرفقة",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("صورة مرفقة للتحليل", style = MaterialTheme.typography.bodySmall, color = Color.White)
                        IconButton(
                            onClick = { attachedImageUri = null },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "إزالة الصورة", tint = palette.mutedText)
                        }
                    }
                }
            }
        }

        // Input bar
        val isBusy = turnState is AiTurnState.Loading || turnState is AiTurnState.Streaming
        Surface(
            color = palette.glassSurface,
            border = BorderStroke(1.dp, palette.glassBorder),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_attach_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = "إرفاق صورة",
                        tint = palette.goldAccent
                    )
                }

                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("اسأل ${selectedPersona.name}...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_message_input")
                )

                Spacer(Modifier.width(6.dp))

                IconButton(
                    onClick = {
                        val txt = draft
                        val img = attachedImageUri
                        draft = ""
                        attachedImageUri = null
                        viewModel.sendMessage(context, txt, img)
                    },
                    enabled = !isBusy && (draft.isNotBlank() || attachedImageUri != null),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (!isBusy && (draft.isNotBlank() || attachedImageUri != null)) {
                                palette.primaryGlow
                            } else {
                                Color.White.copy(alpha = 0.12f)
                            }
                        )
                        .testTag("ai_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "إرسال",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun AiWelcomeCard(
    persona: AiPersona,
    engine: AiEngine,
    onPickSample: (String) -> Unit,
    onBrowseDirectory: () -> Unit
) {
    val palette = LocalRomanticPalette.current
    val accent = Color(persona.accentHex)

    GlassCard(
        borderColor = accent.copy(alpha = 0.45f),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f))
                    .border(1.dp, accent.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(persona.emoji, fontSize = 26.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = persona.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    text = "يعمل مجاناً عبر ${engine.labelAr} بدون مفتاح API",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.goldAccent
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = persona.shortDesc,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFF3E2E9)
        )

        Spacer(Modifier.height(12.dp))
        // Honest transparency notice about Gemini vs external providers
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0x28102030),
            border = BorderStroke(0.8.dp, Color(0x6664B5F6))
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = Color(0xFF90CAF9),
                    modifier = Modifier.size(16.dp).padding(top = 2.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "تعمل جميع المساعدات الـ ${AiAssistantsCatalog.allPersonas.size} مجاناً عبر محرك Gemini المدمج في التطبيق دون الحاجة لأي مفتاح أو اشتراك. خدمات خارجية مثل Claude وChatGPT وPerplexity تتطلب حسابات ومفاتيح مستقلة خارج التطبيق، لذا نوفر هنا أساليب مساعدة مشابهة في التحليل والبحث والكتابة والبرمجة مدعومة بـ Gemini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD6E6F5)
                )
            }
        }

        if (persona.samplePrompts.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "جرّب البدء بـ:",
                style = MaterialTheme.typography.labelLarge,
                color = palette.mutedText
            )
            Spacer(Modifier.height(6.dp))
            persona.samplePrompts.forEach { sample ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clickable { onPickSample(sample) }
                ) {
                    Text(
                        text = sample,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = onBrowseDirectory,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(
                text = "تصفح جميع المساعدات المتخصصة (${AiAssistantsCatalog.allPersonas.size}) ←",
                color = palette.goldAccent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AiMessageBubble(
    bubble: AiChatBubble,
    personaEmoji: String,
    onCopy: () -> Unit,
    onVerify: (() -> Unit)?
) {
    val palette = LocalRomanticPalette.current
    val alignment = if (bubble.isUser) Alignment.End else Alignment.Start
    val bgColor = when {
        bubble.isError -> Color(0x44B00020)
        bubble.isUser -> palette.primaryGlow.copy(alpha = 0.35f)
        else -> palette.glassSurface
    }
    val borderColor = when {
        bubble.isError -> Color(0xAAFF5252)
        bubble.isUser -> palette.primaryGlow.copy(alpha = 0.65f)
        else -> palette.glassBorder
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (bubble.isUser) 20.dp else 4.dp,
                bottomEnd = if (bubble.isUser) 4.dp else 20.dp
            ),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (!bubble.isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (bubble.isError) "⚠️ تنبيه" else "$personaEmoji ${bubble.engineLabel ?: "Gemini"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (bubble.isError) Color(0xFFFFB4AB) else palette.goldAccent,
                            modifier = Modifier.weight(1f)
                        )
                        if (!bubble.isError) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (onVerify != null) {
                                    IconButton(
                                        onClick = onVerify,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FactCheck,
                                            contentDescription = "تحقق من دقة الإجابة",
                                            tint = Color(0xFF63D4A5),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onCopy,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "نسخ",
                                        tint = palette.mutedText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                } else if (bubble.hasImage) {
                    Text(
                        text = "🖼️ صورة مرفقة",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.goldAccent
                    )
                    Spacer(Modifier.height(2.dp))
                }

                Text(
                    text = bubble.text,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun AiDirectoryView(
    title: String,
    selectedPersona: AiPersona,
    selectedEngine: AiEngine,
    onSelectEngine: (AiEngine) -> Unit,
    onSelectPersona: (AiPersona) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalRomanticPalette.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AiCategory.ALL) }

    val filtered = remember(searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        AiAssistantsCatalog.allPersonas.filter { persona ->
            val catOk = selectedCategory == AiCategory.ALL || persona.category == selectedCategory
            val qOk = q.isEmpty() ||
                persona.name.lowercase().contains(q) ||
                persona.shortDesc.lowercase().contains(q) ||
                persona.category.labelAr.lowercase().contains(q)
            catOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SectionTopBar(
            title = title,
            subtitle = "اختر محرك Gemini المجاني أو المساعد المتخصص",
            onBack = onBack
        )

        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("ابحث بين ${AiAssistantsCatalog.allPersonas.size} مساعد ذكي...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.goldAccent) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_directory_search_input")
            )

            // Engine cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiEngine.entries.forEach { engine ->
                    val active = engine == selectedEngine
                    FilterChip(
                        selected = active,
                        onClick = { onSelectEngine(engine) },
                        label = { Text("${engine.labelAr} (${engine.badgeAr})") }
                    )
                }
            }

            // Categories
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text("${cat.emoji} ${cat.labelAr}") }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { persona ->
                val isSelected = persona.id == selectedPersona.id
                val accent = Color(persona.accentHex)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) accent.copy(alpha = 0.22f) else palette.glassSurface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 0.9.dp,
                        color = if (isSelected) accent else palette.glassBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectPersona(persona) }
                        .testTag("ai_persona_${persona.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(persona.emoji, fontSize = 22.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = persona.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = persona.shortDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "مفعّل",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}
