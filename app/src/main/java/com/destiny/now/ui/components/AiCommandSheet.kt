package com.destiny.now.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import com.destiny.now.ai.VoiceAssistantController
import com.destiny.now.ai.VoiceModeState
import com.destiny.now.ui.theme.bouncyPress
import androidx.compose.ui.unit.dp

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val actionSummaries: List<String> = emptyList(),
    val isError: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCommandSheet(
    messages: List<AiChatMessage>,
    isLoading: Boolean,
    startInVoiceMode: Boolean = false,
    onGeminiTts: (suspend (String) -> ByteArray?)? = null,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var prompt by remember { mutableStateOf("") }
    var voiceActive by remember { mutableStateOf(false) }
    var lastSpokenCount by remember { mutableIntStateOf(messages.size) }

    val voiceController = remember(context) {
        VoiceAssistantController(
            context = context,
            onFinalTranscript = { spoken -> onSubmit(spoken) },
            onExitVoice = { voiceActive = false },
            geminiTtsProvider = onGeminiTts
        )
    }
    val voiceState by voiceController.state.collectAsState()
    val partialTranscript by voiceController.partialTranscript.collectAsState()
    val rmsDb by voiceController.rmsDb.collectAsState()
    val voiceError by voiceController.errorMessage.collectAsState()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceActive = true
            voiceController.startListening(continuous = true)
        }
    }

    val startVoice: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            voiceActive = true
            voiceController.startListening(continuous = true)
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(startInVoiceMode) {
        if (startInVoiceMode) {
            startVoice()
        }
    }

    LaunchedEffect(messages.size, isLoading, voiceActive) {
        if (voiceActive && !isLoading && messages.size > lastSpokenCount) {
            val latest = messages.lastOrNull()
            if (latest != null && !latest.fromUser) {
                lastSpokenCount = messages.size
                voiceController.speakReply(latest.text)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceController.release()
        }
    }

    val quickPrompts = listOf(
        "Break down my top task into tiny steps",
        "Move low priority tasks today to tomorrow",
        "Add a 20m review task for tonight"
    )

    val sendInteraction = remember { MutableInteractionSource() }
    val micInteraction = remember { MutableInteractionSource() }
    val orbScale by animateFloatAsState(
        targetValue = if (voiceState == VoiceModeState.LISTENING) {
            1f + (rmsDb / 18f).coerceIn(0f, 0.25f)
        } else {
            1f
        },
        label = "voice_orb_scale"
    )
    val micBg by animateColorAsState(
        targetValue = if (voiceActive) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        label = "mic_bg"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Assistant", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "BYO Gemini key · Every edit supports Undo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalIconButton(
                    onClick = {
                        if (voiceActive) {
                            voiceActive = false
                            voiceController.stop()
                        } else {
                            lastSpokenCount = messages.size
                            startVoice()
                        }
                    },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = micBg),
                    interactionSource = micInteraction,
                    modifier = Modifier
                        .size(44.dp)
                        .scale(orbScale)
                        .bouncyPress(micInteraction)
                ) {
                    Icon(
                        imageVector = if (voiceActive) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (voiceActive) "Stop voice mode" else "Start voice mode",
                        tint = if (voiceActive) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            if (voiceActive || voiceError != null) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = if (voiceState == VoiceModeState.ERROR) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val statusLabel = when (voiceState) {
                            VoiceModeState.LISTENING -> "Listening..."
                            VoiceModeState.THINKING -> "Thinking..."
                            VoiceModeState.SPEAKING -> "Speaking..."
                            VoiceModeState.ERROR -> voiceError ?: "Voice unavailable"
                            VoiceModeState.IDLE -> "Voice ready · Tap mic"
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (voiceState == VoiceModeState.ERROR) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                        if (partialTranscript.isNotBlank()) {
                            Text(
                                text = partialTranscript,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            if (messages.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPrompts.forEach { suggestion ->
                        AssistChip(
                            onClick = { prompt = suggestion },
                            label = { Text(suggestion, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = if (msg.fromUser) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (msg.fromUser) 16.dp else 4.dp,
                                    bottomEnd = if (msg.fromUser) 4.dp else 16.dp
                                ),
                                color = when {
                                    msg.isError -> MaterialTheme.colorScheme.errorContainer
                                    msg.fromUser -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier.widthIn(max = 300.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = when {
                                            msg.isError -> MaterialTheme.colorScheme.onErrorContainer
                                            msg.fromUser -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    msg.actionSummaries.forEach { summary ->
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = summary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = { Text("Ask to add, split, or reschedule...") },
                    maxLines = 3,
                    enabled = !isLoading,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.weight(1f)
                )
                FilledIconButton(
                    onClick = {
                        val cleaned = prompt.trim()
                        if (cleaned.isNotEmpty()) {
                            onSubmit(cleaned)
                            prompt = ""
                        }
                    },
                    enabled = !isLoading && prompt.isNotBlank(),
                    interactionSource = sendInteraction,
                    modifier = Modifier
                        .size(48.dp)
                        .bouncyPress(sendInteraction)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send")
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
