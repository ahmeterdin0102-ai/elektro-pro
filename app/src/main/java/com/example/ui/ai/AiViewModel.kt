package com.example.ui.ai

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ui.regulations.RegulationsRepository
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "AiViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

/**
 * Strictly free-tier (no Cloud Billing / Blaze required) Gemini chat modes.
 * Paid Google Search grounding and multi-step Deep Research have been removed.
 */
enum class AiChatMode(val label: String, val badge: String) {
    FAST("Hızlı", "Flash-Lite • Ücretsiz"),
    STANDARD("Standart", "Hydrogen • Ücretsiz"),
    DEEP_REASONING("Derin Analiz", "Hydrogen Med • Ücretsiz")
}

enum class AiRole(val label: String, val instruction: String) {
    REGULATIONS("Mevzuat Uzmanı", "Türk elektrik yönetmelikleri, madde numaraları ve 2025-2026 RG güncellemeleri konusunda uzman olarak yanıt ver."),
    ENGINEER("Proje Mühendisi", "Elektrik mühendisi gibi formül, kablo kesiti, gerilim düşümü, sigorta ve kompanzasyon hesaplarını adım adım göster."),
    ENERGY_EV("GES & EV Danışmanı", "2026 EPDK tarifeleri, lisanssız saatlik/aylık mahsuplaşma, çatı GES amortisman ve elektrikli araç şarj maliyetleri konusunda danışmanlık ver."),
    FIELD_TECH("Saha Arıza Ustası", "Sahada arıza tespiti, ölçüm adımları, pano kontrolü ve can güvenliği (LOTO, EKAT, 30 mA RCD) odaklı pratik yanıtlar ver.")
}

data class SmartMatchResult(
    val articleId: String,
    val score: Int,
    val reason: String
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val modeLabel: String? = null,
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val usedAppData: Boolean = false
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data object Streaming : AiUiState
    data class Error(val message: String) : AiUiState
}

sealed interface SmartSearchState {
    data object Idle : SmartSearchState
    data object Loading : SmartSearchState
    data class Results(val query: String, val matches: List<SmartMatchResult>, val suggestion: String) : SmartSearchState
    data class Error(val message: String) : SmartSearchState
}

class AiViewModel : ViewModel() {

    private fun buildSystemInstruction(
        role: AiRole,
        includeAppData: Boolean,
        appContext: Context?
    ): Content = content("system") {
        val dataBlock = if (includeAppData) {
            AppKnowledgeProvider.buildFullContext(appContext)
        } else {
            "Not: Kullanıcı bu soru için uygulama içi veri bağlamını kapattı. Genel elektrik mühendisliği bilginle yanıt ver."
        }
        text(
            """
            Sen ElektroPro uygulamasının uzman Türk Elektrik Mühendisliği asistanısın.
            Aktif Rolün: ${role.label}. ${role.instruction}
            Yanıtlarını Türkçe, net, madde madde ve uygulama içi 2026 verileriyle uyumlu oluştur.
            Canlı web araması yapmadığını bil; veri güncelliği gerektiriyorsa kullanıcının resmi Resmî Gazete/EPDK kaynaklarını teyit etmesini hatırlat.
            Can güvenliği uyarılarını (30 mA RCD, 50 V dokunma gerilimi, EKAT, LOTO) vurgula.

            $dataBlock
            """.trimIndent()
        )
    }

    private fun createGenerativeModel(
        modelName: String,
        level: ThinkingLevel,
        role: AiRole,
        includeAppData: Boolean,
        appContext: Context?
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = buildSystemInstruction(role, includeAppData, appContext)
    )

    // Transcribe model (billing not required: gemini-4-hydrogen LOW -> gemini-3.5-flash-lite MINIMAL)
    private val primaryTranscribeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }
    private val fallbackTranscribeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    // Semantic Smart Search schema + model (billing not required)
    private val smartSearchSchema = Schema.obj(
        properties = mapOf(
            "matches" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "articleId" to Schema.string(description = "Exact article id from provided list"),
                        "score" to Schema.integer(description = "Relevance score between 0 and 100"),
                        "reason" to Schema.string(description = "Short Turkish explanation why this article matches")
                    )
                ),
                description = "Top 4 most relevant regulation articles sorted by score descending"
            ),
            "suggestion" to Schema.string(description = "One-sentence practical Turkish engineering recommendation")
        )
    )

    private val smartSearchPrimary by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = smartSearchSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val smartSearchFallback by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = smartSearchSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val _selectedMode = MutableStateFlow(AiChatMode.STANDARD)
    val selectedMode: StateFlow<AiChatMode> = _selectedMode.asStateFlow()

    private val _selectedRole = MutableStateFlow(AiRole.REGULATIONS)
    val selectedRole: StateFlow<AiRole> = _selectedRole.asStateFlow()

    private val _useAppContext = MutableStateFlow(true)
    val useAppContext: StateFlow<Boolean> = _useAppContext.asStateFlow()

    private var lastPromptSent: String? = null

    private val _messages = MutableStateFlow(
        listOf(
            ChatMessage(
                isUser = false,
                modeLabel = AiChatMode.STANDARD.label,
                usedAppData = true,
                text = "Merhaba! ElektroPro Gemini Asistanı (ücretsiz katman) hazır. Mevzuat maddelerine, kayıtlı yer imlerine, saha denetim listene, kablo/RCD tablolarına, Çatı GES ve EV şarj ağlarına erişebiliyorum. Ücretli web araması ve derin araştırma özellikleri kaldırıldı. Sorunu yazabilir veya mikrofonla konuşabilirsin."
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private val _isTranscribing = MutableStateFlow(false)
    val isTranscribing: StateFlow<Boolean> = _isTranscribing.asStateFlow()

    private val _smartSearchState = MutableStateFlow<SmartSearchState>(SmartSearchState.Idle)
    val smartSearchState: StateFlow<SmartSearchState> = _smartSearchState.asStateFlow()

    private val chatHistory = mutableListOf<Content>()

    fun setMode(mode: AiChatMode) {
        _selectedMode.value = mode
    }

    fun setRole(role: AiRole) {
        _selectedRole.value = role
    }

    fun toggleAppContext() {
        _useAppContext.value = !_useAppContext.value
    }

    fun retryLastMessage(appContext: Context? = null) {
        val last = lastPromptSent ?: return
        sendMessage(last, appContext = appContext)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun sendMessage(
        rawPrompt: String,
        overrideMode: AiChatMode? = null,
        appContext: Context? = null
    ) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _uiState.value is AiUiState.Loading || _uiState.value is AiUiState.Streaming) {
            return
        }

        val mode = overrideMode ?: _selectedMode.value
        val role = _selectedRole.value
        val includeAppData = _useAppContext.value
        lastPromptSent = prompt

        val userMsg = ChatMessage(isUser = true, text = prompt)
        val assistantMsgId = UUID.randomUUID().toString()
        _messages.value = _messages.value + userMsg + ChatMessage(
            id = assistantMsgId,
            isUser = false,
            modeLabel = mode.label,
            usedAppData = includeAppData,
            text = "",
            isStreaming = true
        )
        _uiState.value = AiUiState.Loading

        val primary = when (mode) {
            AiChatMode.FAST -> createGenerativeModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, role, includeAppData, appContext)
            AiChatMode.STANDARD -> createGenerativeModel("gemini-4-hydrogen", ThinkingLevel.LOW, role, includeAppData, appContext)
            AiChatMode.DEEP_REASONING -> createGenerativeModel("gemini-4-hydrogen", ThinkingLevel.MEDIUM, role, includeAppData, appContext)
        }
        val fallback = createGenerativeModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            role = role,
            includeAppData = includeAppData,
            appContext = appContext
        )

        viewModelScope.launch {
            try {
                val fullReply = runWithFallback(primary, fallback) { model ->
                    val chat = model.startChat(history = chatHistory.toList())
                    val buffer = StringBuilder()
                    chat.sendMessageStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _uiState.value = AiUiState.Streaming
                            updateAssistantMessage(
                                id = assistantMsgId,
                                text = buffer.toString(),
                                isStreaming = true,
                                isError = false
                            )
                        }
                    }
                    buffer.toString()
                }

                if (fullReply.isNotBlank()) {
                    chatHistory.add(content("user") { text(prompt) })
                    chatHistory.add(content("model") { text(fullReply) })
                    updateAssistantMessage(
                        id = assistantMsgId,
                        text = fullReply,
                        isStreaming = false,
                        isError = false
                    )
                    _uiState.value = AiUiState.Idle
                } else {
                    val errText = "Model boş yanıt döndürdü. Lütfen tekrar deneyin."
                    updateAssistantMessage(assistantMsgId, errText, isStreaming = false, isError = true)
                    _uiState.value = AiUiState.Error(errText)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out", e)
                val errText = "İstek zaman aşımına uğradı. Lütfen tekrar deneyin."
                updateAssistantMessage(assistantMsgId, errText, isStreaming = false, isError = true)
                _uiState.value = AiUiState.Error(errText)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                val errText = "Gemini hatası: ${e.localizedMessage ?: "Yanıt alınamadı."}"
                updateAssistantMessage(assistantMsgId, errText, isStreaming = false, isError = true)
                _uiState.value = AiUiState.Error(errText)
            }
        }
    }

    fun transcribeAudio(audioBytes: ByteArray, mimeType: String = "audio/mp4", onResult: (String) -> Unit) {
        if (audioBytes.isEmpty()) return
        _isTranscribing.value = true
        viewModelScope.launch {
            try {
                val prompt = content {
                    inlineData(audioBytes, mimeType)
                    text("Bu Türkçe ses kaydını elektrik mühendisliği terimlerine (kWh, kWp, cosφ, RCD, EKAT, TT/TN, BTU, GES, AG/YG, madde numaraları) sadık kalarak yalnızca metne dök. Ek açıklama ekleme.")
                }
                val text = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
                    model.generateContent(prompt).text.orEmpty().trim()
                }
                if (text.isNotBlank()) {
                    onResult(text)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio transcription failed", e)
                _uiState.value = AiUiState.Error("Ses transkripsiyon hatası: ${e.localizedMessage ?: "Başarısız."}")
            } finally {
                _isTranscribing.value = false
            }
        }
    }

    fun smartSearchRegulations(query: String) {
        val q = query.trim()
        if (q.isEmpty()) {
            _smartSearchState.value = SmartSearchState.Idle
            return
        }
        _smartSearchState.value = SmartSearchState.Loading
        viewModelScope.launch {
            try {
                val catalog = RegulationsRepository.articles.joinToString("\n") { a ->
                    "id=${a.id} | ${a.regulationId.shortTitle} | ${a.articleNo} | ${a.title} | ${a.content.replace("\n", " ").take(180)}"
                }
                val prompt = """
                    Kullanıcının doğal dil sorgusunu aşağıdaki Türk elektrik mevzuatı maddeleriyle anlamsal olarak eşleştir ve en ilgili en fazla 4 maddeyi alaka puanına göre (0-100) sırala:
                    Sorgu: "$q"

                    Maddeler:
                    $catalog
                """.trimIndent()

                val rawJson = runWithFallback(smartSearchPrimary, smartSearchFallback) { model ->
                    val buf = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buf.append(chunk.text.orEmpty())
                    }
                    buf.toString()
                }
                if (rawJson.isBlank()) {
                    _smartSearchState.value = SmartSearchState.Error("Eşleştirme sonucu boş döndü.")
                    return@launch
                }
                val json = JSONObject(rawJson)
                val suggestion = json.optString("suggestion", "")
                val arr = json.optJSONArray("matches")
                val validIds = RegulationsRepository.articles.map { it.id }.toSet()
                val results = mutableListOf<SmartMatchResult>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val id = obj.optString("articleId")
                        if (id in validIds) {
                            results.add(
                                SmartMatchResult(
                                    articleId = id,
                                    score = obj.optInt("score", 70).coerceIn(0, 100),
                                    reason = obj.optString("reason", "")
                                )
                            )
                        }
                    }
                }
                _smartSearchState.value = SmartSearchState.Results(q, results.sortedByDescending { it.score }, suggestion)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart semantic search failed", e)
                _smartSearchState.value = SmartSearchState.Error("Akıllı eşleştirme hatası: ${e.localizedMessage ?: "Başarısız."}")
            }
        }
    }

    fun clearSmartSearch() {
        _smartSearchState.value = SmartSearchState.Idle
    }

    fun clearChat() {
        chatHistory.clear()
        _uiState.value = AiUiState.Idle
        _messages.value = listOf(
            ChatMessage(
                isUser = false,
                modeLabel = _selectedMode.value.label,
                usedAppData = _useAppContext.value,
                text = "Sohbet temizlendi. Yeni sorunuzu yazabilir veya mikrofonla sesli sorabilirsiniz."
            )
        )
    }

    private fun updateAssistantMessage(
        id: String,
        text: String,
        isStreaming: Boolean,
        isError: Boolean
    ) {
        _messages.value = _messages.value.map { msg ->
            if (msg.id == id) {
                msg.copy(
                    text = text,
                    isStreaming = isStreaming,
                    isError = isError
                )
            } else {
                msg
            }
        }
    }
}
