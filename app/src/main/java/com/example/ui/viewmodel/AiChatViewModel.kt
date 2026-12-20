package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiAssistantsCatalog
import com.example.data.AiEngine
import com.example.data.AiPersona
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.UUID

private const val TAG = "AiChatViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiChatBubble(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val engineLabel: String? = null,
    val hasImage: Boolean = false,
    val isError: Boolean = false
)

sealed interface AiTurnState {
    data object Idle : AiTurnState
    data object Loading : AiTurnState
    data class Streaming(val partialText: String) : AiTurnState
    data class Error(val message: String) : AiTurnState
}

class AiChatViewModel : ViewModel() {

    private val _selectedPersona = MutableStateFlow(AiAssistantsCatalog.defaultPersona)
    val selectedPersona: StateFlow<AiPersona> = _selectedPersona.asStateFlow()

    private val _selectedEngine = MutableStateFlow(AiEngine.HYDROGEN)
    val selectedEngine: StateFlow<AiEngine> = _selectedEngine.asStateFlow()

    private val _highAccuracyMode = MutableStateFlow(true)
    val highAccuracyMode: StateFlow<Boolean> = _highAccuracyMode.asStateFlow()

    private val _messages = MutableStateFlow<List<AiChatBubble>>(emptyList())
    val messages: StateFlow<List<AiChatBubble>> = _messages.asStateFlow()

    private val _turnState = MutableStateFlow<AiTurnState>(AiTurnState.Idle)
    val turnState: StateFlow<AiTurnState> = _turnState.asStateFlow()

    // Per-persona in-memory multi-turn chat history
    private val histories = mutableMapOf<String, MutableList<Content>>()
    private val bubbleCache = mutableMapOf<String, List<AiChatBubble>>()

    // Lazy fallback model reference for default config
    private val defaultModel by lazy {
        createModel(
            modelName = AiEngine.HYDROGEN.modelName,
            level = AiEngine.HYDROGEN.thinkingLevel,
            systemPrompt = AiAssistantsCatalog.defaultPersona.systemPrompt
        )
    }

    private val defaultFallbackModel by lazy {
        createModel(
            modelName = AiEngine.FLASH_LITE.modelName,
            level = AiEngine.FLASH_LITE.thinkingLevel,
            systemPrompt = AiAssistantsCatalog.defaultPersona.systemPrompt
        )
    }

    private var activeJob: Job? = null

    private fun effectiveSystemPrompt(basePrompt: String, strictAccuracy: Boolean): String {
        return if (strictAccuracy) {
            basePrompt + "\n\nتعليمات الدقة والصدق الصارمة: تحرّ الدقة الواقعية 100% قدر الإمكان، لا تختلق حقائق أو أرقاماً أو تواريخ أو روابط أو مصادر، وإذا لم تكن متأكداً من معلومة أو كانت تحتاج تحققاً مباشراً من مصدر حديث فاذكر ذلك بوضوح بدلاً من التخمين، وميّز بين الحقائق المؤكدة والآراء."
        } else {
            basePrompt
        }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String,
        strictAccuracy: Boolean = true
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            temperature = if (strictAccuracy) 0.35f else 0.85f
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(effectiveSystemPrompt(systemPrompt, strictAccuracy)) }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        onFallbackTriggered: () -> Unit,
        block: suspend (GenerativeModel, Boolean) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, false) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        onFallbackTriggered()
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, true) }
    }

    fun selectPersona(persona: AiPersona) {
        activeJob?.cancel()
        val oldId = _selectedPersona.value.id
        bubbleCache[oldId] = _messages.value

        _selectedPersona.value = persona
        _selectedEngine.value = persona.defaultEngine
        _messages.value = bubbleCache[persona.id].orEmpty()
        _turnState.value = AiTurnState.Idle
    }

    fun selectEngine(engine: AiEngine) {
        _selectedEngine.value = engine
    }

    fun toggleHighAccuracyMode() {
        _highAccuracyMode.value = !_highAccuracyMode.value
    }

    fun verifyAnswer(context: Context, answerText: String) {
        val snippet = answerText.take(1200)
        val prompt = "راجع الإجابة التالية بدقة وموضوعية:\n\n\"$snippet\"\n\nهل تحتوي على أي خطأ أو مبالغة أو معلومة غير مؤكدة؟ صحّح أي خطأ واذكر ما هو مؤكد وما يحتاج إلى تحقق من مصدر خارجي."
        sendMessage(context, prompt, null)
    }

    fun clearCurrentChat() {
        activeJob?.cancel()
        val id = _selectedPersona.value.id
        histories.remove(id)
        bubbleCache.remove(id)
        _messages.value = emptyList()
        _turnState.value = AiTurnState.Idle
    }

    fun sendMessage(
        context: Context,
        rawText: String,
        attachedImageUri: Uri? = null
    ) {
        val text = rawText.trim()
        if (text.isEmpty() && attachedImageUri == null) return
        if (_turnState.value is AiTurnState.Loading || _turnState.value is AiTurnState.Streaming) return

        val persona = _selectedPersona.value
        val engine = _selectedEngine.value
        val displayText = if (text.isEmpty()) "صف هذه الصورة واشرح محتواها." else text

        val userBubble = AiChatBubble(
            isUser = true,
            text = displayText,
            hasImage = attachedImageUri != null
        )
        _messages.value = _messages.value + userBubble
        bubbleCache[persona.id] = _messages.value
        _turnState.value = AiTurnState.Loading

        val strict = _highAccuracyMode.value
        val primary = if (persona.id == AiAssistantsCatalog.defaultPersona.id && engine == AiEngine.HYDROGEN && strict) {
            defaultModel
        } else {
            createModel(engine.modelName, engine.thinkingLevel, persona.systemPrompt, strict)
        }
        val fallback = if (persona.id == AiAssistantsCatalog.defaultPersona.id && strict) {
            defaultFallbackModel
        } else {
            createModel(
                AiEngine.FLASH_LITE.modelName,
                AiEngine.FLASH_LITE.thinkingLevel,
                persona.systemPrompt,
                strict
            )
        }

        val personaHistory = histories.getOrPut(persona.id) { mutableListOf() }

        activeJob = viewModelScope.launch {
            try {
                val bitmap: Bitmap? = attachedImageUri?.let { uri ->
                    withContext(Dispatchers.IO) { decodeScaledBitmap(context, uri, 1280) }
                }

                var usedFallback = false
                val replyText = if (engine == AiEngine.FLASH_LITE && bitmap == null) {
                    // Direct fast path on Flash-Lite
                    withTimeout(FALLBACK_TIMEOUT_MS) {
                        val chat = fallback.startChat(history = personaHistory.toList())
                        val buffer = StringBuilder()
                        chat.sendMessageStream(displayText).collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) {
                                buffer.append(delta)
                                _turnState.value = AiTurnState.Streaming(buffer.toString())
                            }
                        }
                        buffer.toString()
                    }
                } else {
                    runWithFallback(
                        primary = primary,
                        fallback = fallback,
                        onFallbackTriggered = { usedFallback = true }
                    ) { model, _ ->
                        _turnState.value = AiTurnState.Loading
                        val buffer = StringBuilder()
                        val stream = if (bitmap != null) {
                            val promptContent = content {
                                image(bitmap)
                                text(displayText)
                            }
                            model.generateContentStream(promptContent)
                        } else {
                            val chat = model.startChat(history = personaHistory.toList())
                            chat.sendMessageStream(displayText)
                        }
                        stream.collect { chunk ->
                            val delta = chunk.text
                            if (!delta.isNullOrEmpty()) {
                                buffer.append(delta)
                                _turnState.value = AiTurnState.Streaming(buffer.toString())
                            }
                        }
                        buffer.toString()
                    }
                }

                if (replyText.isNotBlank()) {
                    if (bitmap == null) {
                        personaHistory.add(content("user") { text(displayText) })
                        personaHistory.add(content("model") { text(replyText) })
                    }
                    val label = if (usedFallback) {
                        "${AiEngine.FLASH_LITE.labelAr} (تبديل تلقائي)"
                    } else {
                        engine.labelAr
                    }
                    _messages.value = _messages.value + AiChatBubble(
                        isUser = false,
                        text = replyText,
                        engineLabel = label
                    )
                    bubbleCache[persona.id] = _messages.value
                    _turnState.value = AiTurnState.Idle
                } else {
                    val msg = "لم يُرجِع المحرك أي نص. حاول إعادة إرسال سؤالك."
                    _messages.value = _messages.value + AiChatBubble(
                        isUser = false,
                        text = msg,
                        isError = true
                    )
                    _turnState.value = AiTurnState.Error(msg)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out after fallback attempt", e)
                val msg = "انتهت مهلة الرد. تحقق من الاتصال وحاول مرة أخرى."
                _messages.value = _messages.value + AiChatBubble(
                    isUser = false,
                    text = msg,
                    isError = true
                )
                _turnState.value = AiTurnState.Error(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI generation failed", e)
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "تعذر الاتصال بمحرك الذكاء الاصطناعي حالياً."
                _messages.value = _messages.value + AiChatBubble(
                    isUser = false,
                    text = msg,
                    isError = true
                )
                _turnState.value = AiTurnState.Error(msg)
            }
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode attached image", e)
            null
        }
    }
}
