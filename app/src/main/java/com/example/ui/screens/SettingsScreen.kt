package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.AiProviderType
import com.example.core.AppColorPalette
import com.example.core.AppLanguage
import com.example.core.DictationLanguage
import com.example.core.LocalAppStrings
import com.example.core.ThemeMode
import com.example.core.UserPreferences
import com.example.core.VoiceDictationState
import com.example.core.VoicePackInfo
import com.example.core.VoicePackStatus
import com.example.ui.AiConnectionTestState
import com.example.ui.components.FontPickerDialog
import com.example.ui.theme.EditorFontOption
import com.example.ui.theme.accentColor
import com.example.ui.theme.swatchColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    totalDocCount: Int,
    hasSavedCustomKey: Boolean,
    maskedKeyPreview: String,
    testState: AiConnectionTestState,
    voiceState: VoiceDictationState = VoiceDictationState(),
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onColorPaletteChange: (AppColorPalette) -> Unit = {},
    onAutoSaveChange: (Boolean) -> Unit,
    onDefaultFontChange: (String) -> Unit,
    onAiProviderChange: (AiProviderType) -> Unit,
    onSaveCustomConfig: (String, String) -> Unit,
    onSaveCustomKey: (String) -> Unit,
    onClearCustomKey: () -> Unit,
    onTestConnection: () -> Unit,
    onDownloadVoicePack: (DictationLanguage) -> Unit = {},
    onRefreshVoicePacks: () -> Unit = {},
    onOpenVoiceSettings: () -> Unit = {}
) {
    val s = LocalAppStrings.current
    var showFontDialog by remember { mutableStateOf(false) }
    var endpointDraft by remember(preferences.customEndpointUrl) { mutableStateOf(preferences.customEndpointUrl) }
    var modelDraft by remember(preferences.customModelName) { mutableStateOf(preferences.customModelName) }
    var apiKeyDraft by remember { mutableStateOf("") }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(s.settingsTitle, style = MaterialTheme.typography.headlineMedium)

                // Appearance & Language
                SettingsCard(title = s.sectionAppearance, icon = Icons.Rounded.Language) {
                    Text(s.languageLabel, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = preferences.language == AppLanguage.ARABIC,
                            onClick = { onLanguageChange(AppLanguage.ARABIC) },
                            label = { Text(s.arabicLang) },
                            modifier = Modifier.testTag("settings_lang_ar")
                        )
                        FilterChip(
                            selected = preferences.language == AppLanguage.ENGLISH,
                            onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                            label = { Text(s.englishLang) },
                            modifier = Modifier.testTag("settings_lang_en")
                        )
                    }
                    Spacer(Modifier.size(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text(s.themeLabel, style = MaterialTheme.typography.labelLarge)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = preferences.themeMode == ThemeMode.SYSTEM,
                            onClick = { onThemeChange(ThemeMode.SYSTEM) },
                            label = { Text(s.themeSystem) }
                        )
                        FilterChip(
                            selected = preferences.themeMode == ThemeMode.LIGHT,
                            onClick = { onThemeChange(ThemeMode.LIGHT) },
                            label = { Text(s.themeLight) }
                        )
                        FilterChip(
                            selected = preferences.themeMode == ThemeMode.DARK,
                            onClick = { onThemeChange(ThemeMode.DARK) },
                            label = { Text(s.themeDark) },
                            modifier = Modifier.testTag("settings_theme_dark")
                        )
                    }
                    Spacer(Modifier.size(6.dp))
                    val paletteLabel: (AppColorPalette) -> String = { palette ->
                        when (palette) {
                            AppColorPalette.EMERALD -> s.paletteEmerald
                            AppColorPalette.ROYAL_BLUE -> s.paletteBlue
                            AppColorPalette.BURGUNDY -> s.paletteBurgundy
                            AppColorPalette.PURPLE -> s.palettePurple
                            AppColorPalette.FOREST -> s.paletteForest
                            AppColorPalette.OBSIDIAN -> s.paletteObsidian
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.ColorLens,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(s.appColorPaletteLabel, style = MaterialTheme.typography.labelLarge)
                        }
                        Text(
                            text = paletteLabel(preferences.colorPalette),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppColorPalette.entries.forEach { palette ->
                            val isSelected = preferences.colorPalette == palette
                            val label = paletteLabel(palette)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(
                                            brush = Brush.linearGradient(
                                                colors = listOf(palette.swatchColor(), palette.accentColor())
                                            )
                                        )
                                        .border(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape
                                        )
                                        .clickable(
                                            role = Role.RadioButton,
                                            onClick = { onColorPaletteChange(palette) }
                                        )
                                        .semantics { contentDescription = label }
                                        .testTag("settings_palette_${palette.key}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Editor & Auto-Save
                SettingsCard(title = s.sectionEditor, icon = Icons.Rounded.FontDownload) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.autoSaveLabel, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                s.autoSaveDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.autoSaveEnabled,
                            onCheckedChange = onAutoSaveChange,
                            modifier = Modifier.testTag("settings_autosave_switch")
                        )
                    }
                    val currentFont = EditorFontOption.fromKey(preferences.defaultFontKey)
                    OutlinedButton(
                        onClick = { showFontDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.FontDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${s.defaultFontLabel}: ${if (s.isArabic) currentFont.labelAr else currentFont.labelEn}")
                    }
                }

                // Offline Voice Dictation Packs
                SettingsCard(title = s.sectionOfflineVoice, icon = Icons.Rounded.Mic) {
                    Text(
                        s.offlineVoiceDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DictationLanguage.entries.forEach { lang ->
                        val info = voiceState.packs[lang] ?: VoicePackInfo(lang)
                        VoicePackRow(
                            info = info,
                            onDownload = { onDownloadVoicePack(lang) },
                            onOpenSystemSettings = onOpenVoiceSettings
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRefreshVoicePacks,
                            modifier = Modifier.weight(1f).testTag("settings_voice_refresh")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.voicePackRefresh)
                        }
                        OutlinedButton(
                            onClick = onOpenVoiceSettings,
                            modifier = Modifier.weight(1f).testTag("settings_voice_system")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.voicePackOpenSettings, maxLines = 1)
                        }
                    }
                }

                // AI Provider Configuration
                SettingsCard(title = s.sectionAi, icon = Icons.Rounded.AutoAwesome) {
                    ProviderOptionRow(
                        title = s.aiProviderFirebaseLabel,
                        desc = s.aiProviderFirebaseDesc,
                        selected = preferences.aiProvider == AiProviderType.FIREBASE_GEMINI,
                        onClick = { onAiProviderChange(AiProviderType.FIREBASE_GEMINI) }
                    )
                    ProviderOptionRow(
                        title = s.aiProviderCustomLabel,
                        desc = s.aiProviderCustomDesc,
                        selected = preferences.aiProvider == AiProviderType.CUSTOM_OPENAI_COMPATIBLE,
                        onClick = { onAiProviderChange(AiProviderType.CUSTOM_OPENAI_COMPATIBLE) }
                    )

                    if (preferences.aiProvider == AiProviderType.CUSTOM_OPENAI_COMPATIBLE) {
                        OutlinedTextField(
                            value = endpointDraft,
                            onValueChange = { endpointDraft = it },
                            label = { Text(s.endpointUrlLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = modelDraft,
                            onValueChange = { modelDraft = it },
                            label = { Text(s.modelNameLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onSaveCustomConfig(endpointDraft, modelDraft) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(s.save) }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.apiKeyLabel, style = MaterialTheme.typography.titleSmall)
                                }
                                if (hasSavedCustomKey) {
                                    Text(
                                        "${s.apiKeySavedBadge}: $maskedKeyPreview",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                OutlinedTextField(
                                    value = apiKeyDraft,
                                    onValueChange = { apiKeyDraft = it },
                                    placeholder = { Text(s.apiKeyPlaceholder) },
                                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("settings_api_key_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            if (apiKeyDraft.isNotBlank()) {
                                                onSaveCustomKey(apiKeyDraft)
                                                apiKeyDraft = ""
                                            }
                                        },
                                        enabled = apiKeyDraft.isNotBlank(),
                                        modifier = Modifier.weight(1f)
                                    ) { Text(s.saveApiKey) }
                                    if (hasSavedCustomKey) {
                                        TextButton(onClick = onClearCustomKey) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.clearApiKey)
                                        }
                                    }
                                }
                                Text(
                                    s.keyStoredSecurelyNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onTestConnection,
                        enabled = testState !is AiConnectionTestState.Testing,
                        modifier = Modifier.fillMaxWidth().testTag("settings_test_ai_button")
                    ) {
                        if (testState is AiConnectionTestState.Testing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(s.testConnection)
                    }

                    when (testState) {
                        is AiConnectionTestState.Success -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${s.connectionSuccess} (${testState.reply.take(40)})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        is AiConnectionTestState.Error -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(testState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        else -> Unit
                    }
                }

                // Storage & Version
                SettingsCard(title = s.sectionStorage, icon = Icons.Rounded.Storage) {
                    Text(
                        s.storageOfflineNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(s.storageDocsCount, style = MaterialTheme.typography.bodyMedium)
                        Text("$totalDocCount", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(s.versionLabel, style = MaterialTheme.typography.bodyMedium)
                        Text(BuildConfig.VERSION_NAME, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showFontDialog) {
        FontPickerDialog(
            selectedKey = preferences.defaultFontKey,
            onDismiss = { showFontDialog = false },
            onSelect = { opt ->
                onDefaultFontChange(opt.key)
                showFontDialog = false
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}

@Composable
private fun ProviderOptionRow(
    title: String,
    desc: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceContainer,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Spacer(Modifier.width(4.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun VoicePackRow(
    info: VoicePackInfo,
    onDownload: () -> Unit,
    onOpenSystemSettings: () -> Unit
) {
    val s = LocalAppStrings.current
    val label = if (info.language == DictationLanguage.ARABIC) s.voicePackArabicLabel else s.voicePackEnglishLabel

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.bodyLarge)
                    val statusText = when (info.status) {
                        VoicePackStatus.CHECKING -> s.voicePackChecking
                        VoicePackStatus.INSTALLED -> "${s.voicePackInstalled} (${info.resolvedLocaleTag})"
                        VoicePackStatus.DOWNLOADABLE -> "${s.voicePackDownload} (${info.resolvedLocaleTag})"
                        VoicePackStatus.DOWNLOADING -> "${s.voicePackDownloading}... ${info.downloadProgressPercent}%"
                        VoicePackStatus.SCHEDULED -> s.voicePackScheduled
                        VoicePackStatus.UNSUPPORTED -> s.voicePackUnsupported
                        VoicePackStatus.NEEDS_SYSTEM_SETTINGS -> s.voicePackNeedsSystemNote
                    }
                    val statusColor = when (info.status) {
                        VoicePackStatus.INSTALLED -> MaterialTheme.colorScheme.primary
                        VoicePackStatus.UNSUPPORTED -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Text(statusText, style = MaterialTheme.typography.bodySmall, color = statusColor)
                }

                when (info.status) {
                    VoicePackStatus.INSTALLED -> {
                        Icon(
                            imageVector = Icons.Rounded.OfflinePin,
                            contentDescription = s.voicePackInstalled,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    VoicePackStatus.CHECKING, VoicePackStatus.DOWNLOADING -> {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                    VoicePackStatus.DOWNLOADABLE, VoicePackStatus.SCHEDULED -> {
                        Button(
                            onClick = onDownload,
                            modifier = Modifier.testTag("settings_voice_download_${info.language.name.lowercase()}")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.voicePackDownload)
                        }
                    }
                    VoicePackStatus.NEEDS_SYSTEM_SETTINGS -> {
                        IconButton(
                            onClick = onOpenSystemSettings,
                            modifier = Modifier.testTag("settings_voice_open_sys_${info.language.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = s.voicePackOpenSettings,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    VoicePackStatus.UNSUPPORTED -> Unit
                }
            }

            if (info.status == VoicePackStatus.DOWNLOADING) {
                LinearProgressIndicator(
                    progress = { (info.downloadProgressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
