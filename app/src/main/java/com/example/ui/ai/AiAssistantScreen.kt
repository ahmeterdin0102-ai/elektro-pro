package com.example.ui.ai

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.VoltageDanger

private val quickPrompts = listOf(
    "Saha denetim listemde hangi maddeler eksik?",
    "3F 15 kW motor kablo kesiti ve sigorta?",
    "2026 EPDK tarifeleri ve GES mahsuplaşması?",
    "Nötr kopmasında L2 fazı neden yükselir?",
    "ZES, Trugo, Eşarj güncel DC şarj fiyatları?",
    "23.12.2025 RG periyodik kontrol şartları?"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantScreen(
    viewModel: AiViewModel,
    pendingPrompt: String?,
    onPendingPromptConsumed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val selectedRole by viewModel.selectedRole.collectAsStateWithLifecycle()
    val useAppContext by viewModel.useAppContext.collectAsStateWithLifecycle()
    val isTranscribing by viewModel.isTranscribing.collectAsStateWithLifecycle()

    var inputText by rememberSaveable { mutableStateOf("") }
    var isRecording by remember { mutableStateOf(false) }
    var showDataSheet by rememberSaveable { mutableStateOf(false) }
    var micPermissionError by remember { mutableStateOf<String?>(null) }
    val recorder = remember(context) { VoiceRecorderHelper(context) }
    val listState = rememberLazyListState()

    val connectedModules = remember(showDataSheet, messages.size) {
        AppKnowledgeProvider.listModules(context)
    }

    DisposableEffect(Unit) {
        onDispose { recorder.stopAndDiscard() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionError = null
            if (recorder.startRecording()) {
                isRecording = true
            } else {
                micPermissionError = "Mikrofon başlatılamadı."
            }
        } else {
            micPermissionError = "Sesli soru için mikrofon izni gereklidir."
        }
    }

    val toggleRecording: () -> Unit = {
        if (isRecording) {
            isRecording = false
            val bytes = recorder.stopAndReadBytes()
            if (bytes != null) {
                viewModel.transcribeAudio(bytes, "audio/mp4") { transcript ->
                    inputText = if (inputText.isBlank()) transcript else "$inputText $transcript"
                }
            }
        } else {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                micPermissionError = null
                if (recorder.startRecording()) {
                    isRecording = true
                } else {
                    micPermissionError = "Mikrofon başlatılamadı."
                }
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    LaunchedEffect(pendingPrompt) {
        if (!pendingPrompt.isNullOrBlank()) {
            viewModel.sendMessage(pendingPrompt, appContext = context.applicationContext)
            onPendingPromptConsumed()
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val isBusy = uiState is AiUiState.Loading || uiState is AiUiState.Streaming

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        AiHeaderPanel(
            selectedMode = selectedMode,
            selectedRole = selectedRole,
            useAppContext = useAppContext,
            connectedModuleCount = connectedModules.size,
            onSelectMode = { viewModel.setMode(it) },
            onSelectRole = { viewModel.setRole(it) },
            onToggleAppContext = { viewModel.toggleAppContext() },
            onShowDataSheet = { showDataSheet = true },
            onClearChat = { viewModel.clearChat() }
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatBubble(
                    message = msg,
                    onRetry = if (msg.isError) {
                        { viewModel.retryLastMessage(context.applicationContext) }
                    } else null
                )
            }
        }

        if (micPermissionError != null) {
            Text(
                text = micPermissionError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = VoltageDanger,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        } else if (isRecording) {
            Surface(color = VoltageDanger.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "● Kaydediliyor... Bitirmek için kırmızı durdur düğmesine dokunun.",
                    style = MaterialTheme.typography.labelMedium,
                    color = VoltageDanger,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        } else if (isTranscribing) {
            Surface(color = EmeraldTertiary.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp), color = EmeraldTertiary)
                    Text(
                        text = "Ses kaydı Gemini ile yazıya dökülüyor...",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldTertiary
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { prompt ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(enabled = !isBusy) {
                            viewModel.sendMessage(prompt, appContext = context.applicationContext)
                        }
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledIconButton(
                    onClick = toggleRecording,
                    enabled = !isTranscribing && !isBusy,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isRecording) VoltageDanger else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (isRecording) Color.White else MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("gemini_mic_button")
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isRecording) "Kaydı durdur ve yazıya dök" else "Sesli soru sor"
                    )
                }
                Spacer(Modifier.width(6.dp))
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            "Soru yaz veya konuş...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gemini_prompt_input")
                )
                Spacer(Modifier.width(6.dp))
                FilledIconButton(
                    onClick = {
                        val toSend = inputText
                        inputText = ""
                        viewModel.sendMessage(toSend, appContext = context.applicationContext)
                    },
                    enabled = inputText.isNotBlank() && !isBusy && !isRecording,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("gemini_send_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp), color = Color.White)
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Gönder")
                    }
                }
            }
        }
    }

    if (showDataSheet) {
        ModalBottomSheet(onDismissRequest = { showDataSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Bağlı Uygulama İçi Veri Kaynakları",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (useAppContext) {
                        "Gemini bu modüllerin güncel verilerini ve canlı denetim/yer imi durumunuzu yanıtlara dahil eder."
                    } else {
                        "Uygulama içi veri erişimi kapalı. Üstteki 'Uygulama Verisi' çipinden açabilirsiniz."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                connectedModules.forEach { mod ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (useAppContext) EmeraldTertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mod.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(mod.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
