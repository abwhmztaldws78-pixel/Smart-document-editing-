package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.AiProviderType
import com.example.core.LocalAppStrings
import com.example.data.repository.AiStreamState
import com.example.data.repository.AiTaskAction
import com.example.data.repository.AiTone
import com.example.ui.AiSheetUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantSheet(
    state: AiSheetUiState,
    providerType: AiProviderType,
    isOnline: Boolean,
    onDismiss: () -> Unit,
    onSelectAction: (AiTaskAction) -> Unit,
    onSelectTone: (AiTone) -> Unit,
    onSelectTargetLang: (String) -> Unit,
    onPromptChange: (String) -> Unit,
    onRun: () -> Unit,
    onInsert: (String) -> Unit,
    onReplaceSelected: (String) -> Unit,
    onCopy: (String) -> Unit,
    onToggleVoiceInput: () -> Unit = {},
    onDismissVoiceError: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.aiTitle, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = if (providerType == AiProviderType.FIREBASE_GEMINI) s.aiProviderFirebaseLabel else s.aiProviderCustomLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!isOnline) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            s.aiOfflineNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                Text(
                    text = s.aiRequiresInternet,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Action chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    AiTaskAction.WRITE to s.aiActionWrite,
                    AiTaskAction.EXPAND to s.aiActionExpand,
                    AiTaskAction.SUMMARIZE to s.aiActionSummarize,
                    AiTaskAction.PROOFREAD to s.aiActionProofread,
                    AiTaskAction.REPHRASE to s.aiActionRephrase,
                    AiTaskAction.TRANSLATE to s.aiActionTranslate
                ).forEach { (action, label) ->
                    FilterChip(
                        selected = state.action == action,
                        onClick = { onSelectAction(action) },
                        label = { Text(label) },
                        modifier = Modifier.testTag("ai_action_${action.name.lowercase()}")
                    )
                }
            }

            // Tone selector for Write/Expand/Rephrase
            if (state.action == AiTaskAction.WRITE || state.action == AiTaskAction.EXPAND || state.action == AiTaskAction.REPHRASE) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.aiToneLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf(
                        AiTone.FORMAL to s.toneFormal,
                        AiTone.SIMPLE to s.toneSimple,
                        AiTone.ACADEMIC to s.toneAcademic,
                        AiTone.CREATIVE to s.toneCreative
                    ).forEach { (tone, label) ->
                        FilterChip(
                            selected = state.tone == tone,
                            onClick = { onSelectTone(tone) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Target Language for Translate
            if (state.action == AiTaskAction.TRANSLATE) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.targetLangLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf("Arabic", "English", "French", "German", "Spanish", "Turkish").forEach { lang ->
                        FilterChip(
                            selected = state.targetLanguage == lang,
                            onClick = { onSelectTargetLang(lang) },
                            label = { Text(lang) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = state.promptText,
                    onValueChange = onPromptChange,
                    label = { Text(s.aiPromptHint) },
                    minLines = 3,
                    maxLines = 6,
                    trailingIcon = {
                        Box(
                            modifier = Modifier.padding(end = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                state.isVoiceTranscribing -> {
                                    Box(
                                        modifier = Modifier.size(48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .testTag("ai_cloud_mic_loading"),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                state.isVoiceRecording -> {
                                    IconButton(
                                        onClick = onToggleVoiceInput,
                                        modifier = Modifier.testTag("ai_cloud_mic_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.error),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Stop,
                                                contentDescription = s.aiCloudMicStop,
                                                tint = MaterialTheme.colorScheme.onError,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    IconButton(
                                        onClick = onToggleVoiceInput,
                                        modifier = Modifier.testTag("ai_cloud_mic_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isOnline) MaterialTheme.colorScheme.secondaryContainer
                                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Mic,
                                                contentDescription = s.aiCloudMic,
                                                tint = if (isOnline) MaterialTheme.colorScheme.onSecondaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_prompt_input")
                )

                AnimatedVisibility(
                    visible = state.isVoiceRecording || state.isVoiceTranscribing || state.voiceErrorMessage != null
                ) {
                    when {
                        state.isVoiceRecording -> {
                            val mins = state.voiceRecordingSeconds / 60
                            val secs = state.voiceRecordingSeconds % 60
                            val timeLabel = String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_cloud_mic_recording_bar")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.error)
                                    )
                                    Text(
                                        text = "${s.aiCloudMicRecording} ($timeLabel)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = onToggleVoiceInput) {
                                        Text(
                                            text = s.voiceStop,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                        state.isVoiceTranscribing -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = s.aiCloudMicTranscribing,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                        state.voiceErrorMessage != null -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = state.voiceErrorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = onDismissVoiceError) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = s.close,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onRun,
                enabled = isOnline &&
                    state.promptText.isNotBlank() &&
                    state.resultState !is AiStreamState.Loading &&
                    !state.isVoiceRecording &&
                    !state.isVoiceTranscribing,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_run_button")
            ) {
                if (state.resultState is AiStreamState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(s.aiGenerating)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.runAi)
                }
            }

            when (val res = state.resultState) {
                is AiStreamState.Streaming, is AiStreamState.Success -> {
                    val resultText = when (res) {
                        is AiStreamState.Streaming -> res.text
                        is AiStreamState.Success -> res.text
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (res is AiStreamState.Success) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (res is AiStreamState.Success) s.aiTitle else s.aiGenerating,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = resultText,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp)
                            )
                            if (res is AiStreamState.Success) {
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onInsert(resultText) },
                                        modifier = Modifier.testTag("ai_insert_button")
                                    ) {
                                        Icon(Icons.Rounded.PostAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(s.aiInsertIntoDoc)
                                    }
                                    OutlinedButton(onClick = { onReplaceSelected(resultText) }) {
                                        Icon(Icons.Rounded.FindReplace, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(s.aiReplaceSelected)
                                    }
                                    TextButton(onClick = { onCopy(resultText) }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(s.aiCopyResult)
                                    }
                                }
                            }
                        }
                    }
                }
                is AiStreamState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(8.dp))
                            Text(res.message, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                else -> Unit
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
