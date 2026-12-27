package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.FormatIndentDecrease
import androidx.compose.material.icons.rounded.FormatIndentIncrease
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.DictationLanguage
import com.example.core.LocalAppStrings
import com.example.core.VoiceDictationState
import com.example.core.VoicePackStatus
import com.example.data.engine.FileExportHelper
import com.example.data.model.BlockDirection
import com.example.data.model.BlockType
import com.example.data.model.DocAlignment
import com.example.data.model.DocBlock
import com.example.data.model.DocumentSearchUtils
import com.example.data.model.PageBorderStyle
import com.example.data.model.PageSetup
import com.example.ui.EditorUiState
import com.example.ui.SaveStatus
import com.example.ui.components.ColorPickerDialog
import com.example.ui.components.EditorHighlightPalette
import com.example.ui.components.EditorPageColorPalette
import com.example.ui.components.EditorTextColorPalette
import com.example.ui.components.FontPickerDialog
import com.example.ui.components.LinkEditorDialog
import com.example.ui.components.PageSetupSheet
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.EditorFontOption
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RichEditorScreen(
    state: EditorUiState,
    onBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onFocusBlock: (String) -> Unit,
    onBlockTextChange: (String, String) -> Unit,
    onUpdateBlockStyle: (String, (com.example.data.model.TextStyleSpec) -> com.example.data.model.TextStyleSpec) -> Unit,
    onChangeBlockType: (String, BlockType) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onInsertBlock: (BlockType, String, String?, String?) -> Unit,
    onUpdateLink: (String, String, String) -> Unit,
    onUpdateImageCaption: (String, String) -> Unit,
    onUpdateTableCell: (String, Int, Int, String) -> Unit,
    onAddTableRow: (String) -> Unit,
    onRemoveTableRow: (String) -> Unit,
    onAddTableCol: (String) -> Unit,
    onRemoveTableCol: (String) -> Unit,
    onMoveBlock: (String, Int) -> Unit,
    onDeleteBlock: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onRestoreDraft: () -> Unit,
    onDiscardDraft: () -> Unit,
    onToggleFind: () -> Unit,
    onFindQueryChange: (String) -> Unit,
    onReplaceQueryChange: (String) -> Unit,
    onPrevMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onReplaceOne: () -> Unit,
    onReplaceAll: () -> Unit,
    onCopyAll: () -> Unit,
    onPasteBlock: () -> Unit,
    onPickImage: () -> Unit,
    onExportDocx: () -> Unit,
    onShareDocx: () -> Unit,
    onExportPdf: () -> Unit,
    onSharePdf: () -> Unit,
    onPreviewPdf: () -> Unit,
    onPrint: () -> Unit,
    onOpenAi: () -> Unit,
    onUpdatePageSetup: ((PageSetup) -> PageSetup) -> Unit = {},
    voiceState: VoiceDictationState = VoiceDictationState(),
    onToggleVoiceDictation: () -> Unit = {},
    onVoiceLanguageChange: (DictationLanguage) -> Unit = {},
    onDownloadVoicePack: (DictationLanguage) -> Unit = {},
    onDismissVoiceError: () -> Unit = {},
    snackbarHostState: SnackbarHostState? = null
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    BackHandler { onBack() }

    var showMoreMenu by remember { mutableStateOf(false) }
    var showTypeMenu by remember { mutableStateOf(false) }
    var showLineSpacingMenu by remember { mutableStateOf(false) }
    var showFontDialog by remember { mutableStateOf(false) }
    var showTextColorDialog by remember { mutableStateOf(false) }
    var showHighlightDialog by remember { mutableStateOf(false) }
    var showPageColorDialog by remember { mutableStateOf(false) }
    var showPageSetupSheet by remember { mutableStateOf(false) }
    var showInsertLinkDialog by remember { mutableStateOf(false) }
    var linkToEdit by remember { mutableStateOf<DocBlock?>(null) }

    val focusedBlock = state.focusedBlock
    val pageSetup = state.pageSetup
    val isDarkPage = pageSetup.isDarkPageColor()
    val paperBgColor = remember(pageSetup.pageColorHex) { parseColorSafe(pageSetup.pageColorHex, Color.White) }
    val paperBorderColor = remember(pageSetup.borderColorHex) { parseColorSafe(pageSetup.borderColorHex, Color(0xFF0F4C4A)) }
    val paperInkColor = if (isDarkPage) Color(0xFFF5F5F0) else Color(0xFF1A2120)
    val paperMutedColor = if (isDarkPage) Color(0xFFB8C4C2) else Color(0xFF64706D)
    val paperHeadingColor = if (isDarkPage) Color(0xFF8FE0DA) else Color(0xFF0F4C4A)
    val paperOutlineVariant = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val pageMarginStartDp = (pageSetup.effectiveMarginStartMm * 0.65f).coerceIn(10f, 38f).dp
    val pageMarginEndDp = (pageSetup.effectiveMarginEndMm * 0.65f).coerceIn(10f, 38f).dp

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { snackbarHostState?.let { SnackbarHost(it) } },
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back)
                        }
                    },
                    title = {
                        Column {
                            val statusText = when (state.saveStatus) {
                                SaveStatus.SAVED -> s.saved
                                SaveStatus.SAVING -> s.saving
                                SaveStatus.UNSAVED -> s.unsavedChanges
                            }
                            Text(
                                text = "${state.wordCount} ${s.words} • ${state.estimatedPageCount} ${s.pages} • $statusText",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.saveStatus == SaveStatus.SAVED) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onUndo,
                            enabled = state.canUndo,
                            modifier = Modifier.testTag("editor_undo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = s.undo)
                        }
                        IconButton(
                            onClick = onRedo,
                            enabled = state.canRedo,
                            modifier = Modifier.testTag("editor_redo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = s.redo)
                        }
                        IconButton(
                            onClick = onToggleFind,
                            modifier = Modifier.testTag("editor_find_button")
                        ) {
                            Icon(Icons.Rounded.FindReplace, contentDescription = s.findInDoc)
                        }
                        IconButton(
                            onClick = onOpenAi,
                            modifier = Modifier.testTag("editor_ai_button")
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = s.aiAssistant,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showMoreMenu = true },
                                modifier = Modifier.testTag("editor_more_button")
                            ) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = s.moreOptions)
                            }
                            DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text(s.save) },
                                    leadingIcon = { Icon(Icons.Rounded.Save, contentDescription = null) },
                                    onClick = { showMoreMenu = false; onSave() }
                                )
                                DropdownMenuItem(
                                    text = { Text(s.copyAll) },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                    onClick = { showMoreMenu = false; onCopyAll() }
                                )
                                DropdownMenuItem(
                                    text = { Text(s.pasteBlock) },
                                    leadingIcon = { Icon(Icons.Rounded.ContentPaste, contentDescription = null) },
                                    onClick = { showMoreMenu = false; onPasteBlock() }
                                )
                                DropdownMenuItem(
                                    text = { Text(s.pageSetup) },
                                    leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                                    onClick = { showMoreMenu = false; showPageSetupSheet = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(s.pageColorLabel) },
                                    leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                                    onClick = { showMoreMenu = false; showPageColorDialog = true }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(s.exportDocx) },
                                    leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                                    onClick = { showMoreMenu = false; onExportDocx() }
                                )
                                DropdownMenuItem(
                                    text = { Text("${s.shareDoc} DOCX") },
                                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                    onClick = { showMoreMenu = false; onShareDocx() }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(s.exportPdf) },
                                    leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
                                    onClick = { showMoreMenu = false; onExportPdf() }
                                )
                                DropdownMenuItem(
                                    text = { Text(s.previewPdf) },
                                    leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null) },
                                    onClick = { showMoreMenu = false; onPreviewPdf() }
                                )
                                DropdownMenuItem(
                                    text = { Text("${s.shareDoc} PDF") },
                                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                    onClick = { showMoreMenu = false; onSharePdf() }
                                )
                                DropdownMenuItem(
                                    text = { Text(s.printDoc) },
                                    leadingIcon = { Icon(Icons.Rounded.Print, contentDescription = null) },
                                    onClick = { showMoreMenu = false; onPrint() }
                                )
                            }
                        }
                    }
                )
                if (state.isBusy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        },
        bottomBar = {
            // Docked rich formatting toolbar (respects IME + navigation bars)
            Surface(
                tonalElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Column {
                    // Live streaming voice dictation bar / pack download progress / error notice
                    val activePack = voiceState.packs[voiceState.language]
                    val isPackDownloading = activePack?.status == VoicePackStatus.DOWNLOADING
                    AnimatedVisibility(visible = voiceState.isListening || isPackDownloading || voiceState.errorMessage != null) {
                        if (voiceState.isListening) {
                            val pulseScale by animateFloatAsState(
                                targetValue = 1f + (voiceState.rmsDb / 12f).coerceIn(0f, 1f) * 0.25f,
                                label = "voice_pulse_scale"
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_listening_strip")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .graphicsLayer(scaleX = pulseScale, scaleY = pulseScale)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.error),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Mic,
                                            contentDescription = s.voiceListening,
                                            tint = MaterialTheme.colorScheme.onError,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = voiceState.partialText.ifBlank { s.voiceListening },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val modeHint = when {
                                            voiceState.isUsingOnDevice -> s.voicePackLocalBadge
                                            voiceState.partialText.isBlank() && voiceState.preferOffline -> s.voiceOfflineHint
                                            else -> null
                                        }
                                        if (modeHint != null) {
                                            Text(
                                                text = modeHint,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    val nextLang = if (voiceState.language == DictationLanguage.ARABIC) {
                                        DictationLanguage.ENGLISH
                                    } else {
                                        DictationLanguage.ARABIC
                                    }
                                    TextButton(
                                        onClick = { onVoiceLanguageChange(nextLang) },
                                        modifier = Modifier.testTag("voice_language_toggle")
                                    ) {
                                        Text(
                                            text = if (s.isArabic) voiceState.language.shortLabelAr else voiceState.language.shortLabelEn,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    IconButton(
                                        onClick = onToggleVoiceDictation,
                                        modifier = Modifier.testTag("voice_stop_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Stop,
                                            contentDescription = s.voiceStop,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
                        } else if (isPackDownloading && activePack != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_downloading_strip")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${s.voicePackDownloading} (${activePack.resolvedLocaleTag})... ${activePack.downloadProgressPercent}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    LinearProgressIndicator(
                                        progress = { (activePack.downloadProgressPercent / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        } else if (voiceState.errorMessage != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_error_strip")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = voiceState.errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val downloadLang = voiceState.needsPackDownloadForLanguage
                                    if (downloadLang != null) {
                                        TextButton(
                                            onClick = { onDownloadVoicePack(downloadLang) },
                                            modifier = Modifier.testTag("voice_error_download_button")
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.voicePackDownload, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                    IconButton(
                                        onClick = onDismissVoiceError,
                                        modifier = Modifier.testTag("voice_error_dismiss")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = s.close,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }

                    // Row 1: Pinned Voice Dictation mic + scrollable formatting controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            IconButton(
                                onClick = onToggleVoiceDictation,
                                modifier = Modifier.testTag("editor_voice_dictation_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (voiceState.isListening) MaterialTheme.colorScheme.error
                                            else MaterialTheme.colorScheme.primaryContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (voiceState.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                        contentDescription = if (voiceState.isListening) s.voiceStop else s.voiceDictation,
                                        tint = if (voiceState.isListening) MaterialTheme.colorScheme.onError
                                        else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        VerticalDivider(
                            modifier = Modifier.height(28.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                        Box {
                            TextButton(
                                onClick = { showTypeMenu = true },
                                modifier = Modifier.testTag("toolbar_block_type")
                            ) {
                                Icon(Icons.Rounded.Title, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(blockTypeLabel(focusedBlock?.type ?: BlockType.PARAGRAPH, s), style = MaterialTheme.typography.labelMedium)
                            }
                            DropdownMenu(expanded = showTypeMenu, onDismissRequest = { showTypeMenu = false }) {
                                listOf(
                                    BlockType.PARAGRAPH to s.normalText,
                                    BlockType.HEADING_1 to s.heading1,
                                    BlockType.HEADING_2 to s.heading2,
                                    BlockType.HEADING_3 to s.heading3,
                                    BlockType.QUOTE to s.quote,
                                    BlockType.CODE to s.codeBlock,
                                    BlockType.BULLET_LIST to s.bulletList,
                                    BlockType.NUMBERED_LIST to s.numberedList,
                                    BlockType.CHECKLIST to s.checklist
                                ).forEach { (type, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            showTypeMenu = false
                                            focusedBlock?.let { onChangeBlockType(it.id, type) }
                                        }
                                    )
                                }
                            }
                        }

                        ToolbarIconToggle(
                            icon = Icons.Rounded.FormatBold,
                            desc = s.bold,
                            active = focusedBlock?.style?.bold == true,
                            onClick = { focusedBlock?.let { b -> onUpdateBlockStyle(b.id) { it.copy(bold = !it.bold) } } }
                        )
                        ToolbarIconToggle(
                            icon = Icons.Rounded.FormatItalic,
                            desc = s.italic,
                            active = focusedBlock?.style?.italic == true,
                            onClick = { focusedBlock?.let { b -> onUpdateBlockStyle(b.id) { it.copy(italic = !it.italic) } } }
                        )
                        ToolbarIconToggle(
                            icon = Icons.Rounded.FormatUnderlined,
                            desc = s.underline,
                            active = focusedBlock?.style?.underline == true,
                            onClick = { focusedBlock?.let { b -> onUpdateBlockStyle(b.id) { it.copy(underline = !it.underline) } } }
                        )
                        ToolbarIconToggle(
                            icon = Icons.Rounded.FormatStrikethrough,
                            desc = s.strikethrough,
                            active = focusedBlock?.style?.strikethrough == true,
                            onClick = { focusedBlock?.let { b -> onUpdateBlockStyle(b.id) { it.copy(strikethrough = !it.strikethrough) } } }
                        )
                        IconButton(onClick = { showFontDialog = true }) {
                            Icon(Icons.Rounded.FontDownload, contentDescription = s.fontLabel, modifier = Modifier.size(20.dp))
                        }
                        // Font size stepper
                        IconButton(onClick = {
                            focusedBlock?.let { b ->
                                onUpdateBlockStyle(b.id) { it.copy(fontSizeSp = (it.fontSizeSp - 2f).coerceAtLeast(12f)) }
                            }
                        }) {
                            Text("A-", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "${(focusedBlock?.style?.fontSizeSp ?: 16f).toInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(onClick = {
                            focusedBlock?.let { b ->
                                onUpdateBlockStyle(b.id) { it.copy(fontSizeSp = (it.fontSizeSp + 2f).coerceAtMost(32f)) }
                            }
                        }) {
                            Text("A+", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { showTextColorDialog = true }) {
                            Icon(Icons.Rounded.FormatColorText, contentDescription = s.colorLabel, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { showHighlightDialog = true }) {
                            Icon(Icons.Rounded.FormatColorFill, contentDescription = s.highlightLabel, modifier = Modifier.size(20.dp))
                        }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Row 2: Alignment, RTL/LTR, Lists & Insert elements
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ToolbarIconToggle(
                            icon = Icons.AutoMirrored.Rounded.FormatAlignRight,
                            desc = s.alignStart,
                            active = focusedBlock?.style?.alignment == DocAlignment.START,
                            onClick = { focusedBlock?.let { b -> onUpdateBlockStyle(b.id) { it.copy(alignment = DocAlignment.START) } } }
                        )
                        ToolbarIconToggle(
                            icon = Icons.Rounded.FormatAlignCenter,
                            desc = s.alignCenter,
                            active = focusedBlock?.style?.alignment == DocAlignment.CENTER,
                            onClick = { focusedBlock?.let { b -> onUpdateBlockStyle(b.id) { it.copy(alignment = DocAlignment.CENTER) } } }
                        )
                        ToolbarIconToggle(
                            icon = Icons.AutoMirrored.Rounded.FormatAlignLeft,
                            desc = s.alignEnd,
                            active = focusedBlock?.style?.alignment == DocAlignment.END,
                            onClick = { focusedBlock?.let { b -> onUpdateBlockStyle(b.id) { it.copy(alignment = DocAlignment.END) } } }
                        )
                        ToolbarIconToggle(
                            icon = Icons.Rounded.FormatAlignJustify,
                            desc = s.alignJustify,
                            active = focusedBlock?.style?.alignment == DocAlignment.JUSTIFY,
                            onClick = { focusedBlock?.let { b -> onUpdateBlockStyle(b.id) { it.copy(alignment = DocAlignment.JUSTIFY) } } }
                        )
                        // Direction toggle
                        TextButton(
                            onClick = {
                                focusedBlock?.let { b ->
                                    val next = when (b.style.direction) {
                                        BlockDirection.RTL -> BlockDirection.LTR
                                        else -> BlockDirection.RTL
                                    }
                                    onUpdateBlockStyle(b.id) { it.copy(direction = next) }
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = if (focusedBlock?.style?.direction == BlockDirection.LTR) "LTR" else "RTL",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        IconButton(onClick = { onInsertBlock(BlockType.PARAGRAPH, "", null, null) }) {
                            Icon(Icons.Rounded.Add, contentDescription = s.addBlock, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onInsertBlock(BlockType.BULLET_LIST, "", null, null) }) {
                            Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = s.bulletList, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onInsertBlock(BlockType.NUMBERED_LIST, "", null, null) }) {
                            Icon(Icons.Rounded.FormatListNumbered, contentDescription = s.numberedList, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onInsertBlock(BlockType.CHECKLIST, "", null, null) }) {
                            Icon(Icons.Rounded.CheckBox, contentDescription = s.checklist, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onInsertBlock(BlockType.QUOTE, "", null, null) }) {
                            Icon(Icons.Rounded.FormatQuote, contentDescription = s.quote, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onInsertBlock(BlockType.CODE, "", null, null) }) {
                            Icon(Icons.Rounded.Code, contentDescription = s.codeBlock, modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = { onInsertBlock(BlockType.TABLE, "", null, null) },
                            modifier = Modifier.testTag("toolbar_insert_table")
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = s.table, modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = onPickImage,
                            modifier = Modifier.testTag("toolbar_insert_image")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = s.image, modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = { showInsertLinkDialog = true },
                            modifier = Modifier.testTag("toolbar_insert_link")
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = s.link, modifier = Modifier.size(20.dp))
                        }
                        VerticalDivider(
                            modifier = Modifier.height(24.dp).padding(horizontal = 2.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        // Line spacing & paragraph spacing menu
                        Box {
                            IconButton(
                                onClick = { showLineSpacingMenu = true },
                                modifier = Modifier.testTag("toolbar_line_spacing")
                            ) {
                                Icon(Icons.Rounded.FormatLineSpacing, contentDescription = s.lineSpacingLabel, modifier = Modifier.size(20.dp))
                            }
                            DropdownMenu(expanded = showLineSpacingMenu, onDismissRequest = { showLineSpacingMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text(s.lineSpacingLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) },
                                    onClick = {},
                                    enabled = false
                                )
                                listOf(1.0f, 1.15f, 1.5f, 2.0f, 2.5f).forEach { factor ->
                                    val selected = focusedBlock != null && kotlin.math.abs(focusedBlock.style.lineSpacing - factor) < 0.05f
                                    DropdownMenuItem(
                                        text = { Text("${if (selected) "✓ " else ""}${factor}x") },
                                        onClick = {
                                            showLineSpacingMenu = false
                                            focusedBlock?.let { b -> onUpdateBlockStyle(b.id) { it.copy(lineSpacing = factor) } }
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(s.spaceAfterLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) },
                                    onClick = {},
                                    enabled = false
                                )
                                listOf(0f, 6f, 12f, 18f).forEach { pts ->
                                    val selected = focusedBlock != null && kotlin.math.abs(focusedBlock.style.spaceAfterPt - pts) < 0.5f
                                    DropdownMenuItem(
                                        text = { Text("${if (selected) "✓ " else ""}${pts.toInt()} pt") },
                                        onClick = {
                                            showLineSpacingMenu = false
                                            focusedBlock?.let { b -> onUpdateBlockStyle(b.id) { it.copy(spaceAfterPt = pts) } }
                                        }
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                focusedBlock?.let { b ->
                                    onUpdateBlockStyle(b.id) { it.copy(indentLevel = (it.indentLevel - 1).coerceAtLeast(0)) }
                                }
                            },
                            modifier = Modifier.testTag("toolbar_indent_decrease")
                        ) {
                            Icon(Icons.Rounded.FormatIndentDecrease, contentDescription = s.indentDecrease, modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = {
                                focusedBlock?.let { b ->
                                    onUpdateBlockStyle(b.id) { it.copy(indentLevel = (it.indentLevel + 1).coerceAtMost(4)) }
                                }
                            },
                            modifier = Modifier.testTag("toolbar_indent_increase")
                        ) {
                            Icon(Icons.Rounded.FormatIndentIncrease, contentDescription = s.indentIncrease, modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = { onInsertBlock(BlockType.PAGE_BREAK, "", null, null) },
                            modifier = Modifier.testTag("toolbar_insert_page_break")
                        ) {
                            Icon(Icons.Rounded.HorizontalRule, contentDescription = s.pageBreak, modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = { showPageSetupSheet = true },
                            modifier = Modifier.testTag("toolbar_page_setup")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = s.pageSetup, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 780.dp)
            ) {
                // Draft Recovery Banner
                AnimatedVisibility(visible = state.hasPendingDraft) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = s.draftRecoveredBanner,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDiscardDraft) { Text(s.discardDraft) }
                            Button(onClick = onRestoreDraft) { Text(s.restoreDraft) }
                        }
                    }
                }

                // Inline Find & Replace Panel
                AnimatedVisibility(visible = state.isFindOpen) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = state.findQuery,
                                    onValueChange = onFindQueryChange,
                                    placeholder = { Text(s.findHint) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("find_input")
                                )
                                Text(
                                    text = if (state.matches.isEmpty()) "0" else "${state.activeMatchIndex + 1}/${state.matches.size}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                IconButton(onClick = onPrevMatch) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null)
                                }
                                IconButton(onClick = onNextMatch) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = state.replaceQuery,
                                    onValueChange = onReplaceQueryChange,
                                    placeholder = { Text(s.replaceHint) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("replace_input")
                                )
                                TextButton(onClick = onReplaceOne, enabled = state.matches.isNotEmpty()) {
                                    Text(s.replaceOne)
                                }
                                TextButton(onClick = onReplaceAll, enabled = state.matches.isNotEmpty()) {
                                    Text(s.replaceAll)
                                }
                            }
                        }
                    }
                }

                // Framed Document Paper Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Surface(
                        color = paperBgColor,
                        shape = RoundedCornerShape(10.dp),
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.dp, paperOutlineVariant),
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                if (pageSetup.borderStyle != PageBorderStyle.NONE) {
                                    val inset = 6.dp.toPx()
                                    val outerW = (size.width - inset * 2).coerceAtLeast(10f)
                                    val outerH = (size.height - inset * 2).coerceAtLeast(10f)
                                    when (pageSetup.borderStyle) {
                                        PageBorderStyle.THIN -> drawRect(
                                            color = paperBorderColor,
                                            topLeft = Offset(inset, inset),
                                            size = Size(outerW, outerH),
                                            style = Stroke(width = 1.5.dp.toPx())
                                        )
                                        PageBorderStyle.THICK -> drawRect(
                                            color = paperBorderColor,
                                            topLeft = Offset(inset, inset),
                                            size = Size(outerW, outerH),
                                            style = Stroke(width = 3.5.dp.toPx())
                                        )
                                        PageBorderStyle.DOUBLE -> {
                                            drawRect(
                                                color = paperBorderColor,
                                                topLeft = Offset(inset, inset),
                                                size = Size(outerW, outerH),
                                                style = Stroke(width = 1.5.dp.toPx())
                                            )
                                            val innerInset = inset + 4.dp.toPx()
                                            drawRect(
                                                color = paperBorderColor,
                                                topLeft = Offset(innerInset, innerInset),
                                                size = Size(
                                                    (size.width - innerInset * 2).coerceAtLeast(10f),
                                                    (size.height - innerInset * 2).coerceAtLeast(10f)
                                                ),
                                                style = Stroke(width = 1.5.dp.toPx())
                                            )
                                        }
                                        PageBorderStyle.NONE -> Unit
                                    }
                                }
                            }
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            // Subtle watermark overlay behind editable text
                            if (pageSetup.watermarkText.isNotBlank()) {
                                Text(
                                    text = pageSetup.watermarkText,
                                    fontFamily = CairoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 42.sp,
                                    color = if (isDarkPage) Color.White.copy(alpha = 0.08f) else primaryColor.copy(alpha = 0.07f),
                                    maxLines = 1,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .rotate(-30f)
                                )
                            }

                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = pageMarginStartDp,
                                    end = pageMarginEndDp,
                                    top = 14.dp,
                                    bottom = 28.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Optional Header preview
                                if (pageSetup.headerText.isNotBlank()) {
                                    item {
                                        Text(
                                            text = pageSetup.headerText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = paperMutedColor,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 4.dp)
                                        )
                                        HorizontalDivider(
                                            color = paperMutedColor.copy(alpha = 0.25f),
                                            thickness = 0.7.dp,
                                            modifier = Modifier.padding(bottom = 8.dp)
                                        )
                                    }
                                }

                                // Title input
                                item {
                                    BasicTextField(
                                        value = state.title,
                                        onValueChange = onTitleChange,
                                        textStyle = TextStyle(
                                            fontFamily = CairoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 26.sp,
                                            lineHeight = 34.sp,
                                            color = paperHeadingColor,
                                            textDirection = TextDirection.Content
                                        ),
                                        cursorBrush = SolidColor(primaryColor),
                                        decorationBox = { inner ->
                                            Box(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                                if (state.title.isEmpty()) {
                                                    Text(
                                                        text = s.docTitleHint,
                                                        style = MaterialTheme.typography.headlineLarge,
                                                        color = paperMutedColor.copy(alpha = 0.55f)
                                                    )
                                                }
                                                inner()
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("editor_title_input")
                                    )
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                                        thickness = 1.5.dp,
                                        modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
                                    )
                                }

                                // Rich Document Blocks
                                itemsIndexed(state.blocks, key = { _, b -> b.id }) { index, block ->
                                    val isFocused = block.id == focusedBlock?.id
                                    val hasMatch = state.isFindOpen && state.matches.any { it.blockId == block.id }
                                    DocBlockEditorItem(
                                        block = block,
                                        index = index,
                                        total = state.blocks.size,
                                        isFocused = isFocused,
                                        hasMatch = hasMatch,
                                        isDarkPage = isDarkPage,
                                        paperInkColor = paperInkColor,
                                        paperMutedColor = paperMutedColor,
                                        onFocus = { onFocusBlock(block.id) },
                                        onTextChange = { onBlockTextChange(block.id, it) },
                                        onToggleChecklist = { onToggleChecklist(block.id) },
                                        onEditLink = { linkToEdit = block },
                                        onOpenLink = { url -> FileExportHelper.openExternalUrl(context, url) },
                                        onUpdateImageCaption = { onUpdateImageCaption(block.id, it) },
                                        onUpdateTableCell = { r, c, txt -> onUpdateTableCell(block.id, r, c, txt) },
                                        onAddRow = { onAddTableRow(block.id) },
                                        onRemoveRow = { onRemoveTableRow(block.id) },
                                        onAddCol = { onAddTableCol(block.id) },
                                        onRemoveCol = { onRemoveTableCol(block.id) },
                                        onMoveUp = { onMoveBlock(block.id, -1) },
                                        onMoveDown = { onMoveBlock(block.id, 1) },
                                        onDelete = { onDeleteBlock(block.id) }
                                    )
                                }

                                item {
                                    val quickInsertColor = if (isDarkPage) Color(0xFFF5F5F0) else Color.Black
                                    val quickInsertColors = ButtonDefaults.textButtonColors(contentColor = quickInsertColor)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(top = 12.dp, bottom = 14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        TextButton(
                                            onClick = { onInsertBlock(BlockType.PARAGRAPH, "", null, null) },
                                            colors = quickInsertColors,
                                            modifier = Modifier.testTag("quick_insert_paragraph")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, tint = quickInsertColor, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.normalText, color = quickInsertColor)
                                        }
                                        TextButton(
                                            onClick = { onInsertBlock(BlockType.HEADING_2, "", null, null) },
                                            colors = quickInsertColors,
                                            modifier = Modifier.testTag("quick_insert_heading2")
                                        ) {
                                            Icon(Icons.Rounded.Title, contentDescription = null, tint = quickInsertColor, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.heading2, color = quickInsertColor)
                                        }
                                        TextButton(
                                            onClick = { onInsertBlock(BlockType.TABLE, "", null, null) },
                                            colors = quickInsertColors,
                                            modifier = Modifier.testTag("quick_insert_table")
                                        ) {
                                            Icon(Icons.Rounded.TableChart, contentDescription = null, tint = quickInsertColor, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.table, color = quickInsertColor)
                                        }
                                        TextButton(
                                            onClick = { onInsertBlock(BlockType.PAGE_BREAK, "", null, null) },
                                            colors = quickInsertColors,
                                            modifier = Modifier.testTag("quick_insert_page_break")
                                        ) {
                                            Icon(Icons.Rounded.HorizontalRule, contentDescription = null, tint = quickInsertColor, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.pageBreak, color = quickInsertColor)
                                        }
                                    }
                                }

                                // Optional Footer / Page Number preview
                                if (pageSetup.footerText.isNotBlank() || pageSetup.showPageNumbers) {
                                    item {
                                        HorizontalDivider(
                                            color = paperMutedColor.copy(alpha = 0.25f),
                                            thickness = 0.7.dp,
                                            modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
                                        )
                                        val footerLabel = buildString {
                                            if (pageSetup.footerText.isNotBlank()) append(pageSetup.footerText)
                                            if (pageSetup.footerText.isNotBlank() && pageSetup.showPageNumbers) append("  •  ")
                                            if (pageSetup.showPageNumbers) append("1 / ${state.estimatedPageCount}")
                                        }
                                        Text(
                                            text = footerLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = paperMutedColor,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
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

    if (showPageSetupSheet) {
        PageSetupSheet(
            pageSetup = pageSetup,
            estimatedPages = state.estimatedPageCount,
            onUpdate = onUpdatePageSetup,
            onDismiss = { showPageSetupSheet = false }
        )
    }

    if (showPageColorDialog) {
        ColorPickerDialog(
            title = s.pageColorLabel,
            selectedHex = pageSetup.pageColorHex,
            colors = EditorPageColorPalette,
            onDismiss = { showPageColorDialog = false },
            onSelect = { hex ->
                if (hex != null) onUpdatePageSetup { it.copy(pageColorHex = hex) }
                showPageColorDialog = false
            }
        )
    }

    if (showFontDialog && focusedBlock != null) {
        FontPickerDialog(
            selectedKey = focusedBlock.style.fontFamilyKey,
            onDismiss = { showFontDialog = false },
            onSelect = { opt ->
                onUpdateBlockStyle(focusedBlock.id) { it.copy(fontFamilyKey = opt.key) }
                showFontDialog = false
            }
        )
    }

    if (showTextColorDialog && focusedBlock != null) {
        ColorPickerDialog(
            title = s.colorLabel,
            selectedHex = focusedBlock.style.textColorHex,
            colors = EditorTextColorPalette,
            onDismiss = { showTextColorDialog = false },
            onSelect = { hex ->
                if (hex != null) onUpdateBlockStyle(focusedBlock.id) { it.copy(textColorHex = hex) }
                showTextColorDialog = false
            }
        )
    }

    if (showHighlightDialog && focusedBlock != null) {
        ColorPickerDialog(
            title = s.highlightLabel,
            selectedHex = focusedBlock.style.highlightColorHex,
            allowClear = true,
            colors = EditorHighlightPalette,
            onDismiss = { showHighlightDialog = false },
            onSelect = { hex ->
                onUpdateBlockStyle(focusedBlock.id) { it.copy(highlightColorHex = hex) }
                showHighlightDialog = false
            }
        )
    }

    if (showInsertLinkDialog) {
        LinkEditorDialog(
            onDismiss = { showInsertLinkDialog = false },
            onConfirm = { label, url ->
                onInsertBlock(BlockType.LINK, label, url, null)
                showInsertLinkDialog = false
            }
        )
    }

    linkToEdit?.let { target ->
        LinkEditorDialog(
            initialText = target.text,
            initialUrl = target.linkUrl ?: "https://",
            onDismiss = { linkToEdit = null },
            onConfirm = { label, url ->
                onUpdateLink(target.id, label, url)
                linkToEdit = null
            }
        )
    }
}

@Composable
private fun ToolbarIconToggle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = desc,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun DocBlockEditorItem(
    block: DocBlock,
    index: Int,
    total: Int,
    isFocused: Boolean,
    hasMatch: Boolean,
    isDarkPage: Boolean,
    paperInkColor: Color,
    paperMutedColor: Color,
    onFocus: () -> Unit,
    onTextChange: (String) -> Unit,
    onToggleChecklist: () -> Unit,
    onEditLink: () -> Unit,
    onOpenLink: (String) -> Unit,
    onUpdateImageCaption: (String) -> Unit,
    onUpdateTableCell: (Int, Int, String) -> Unit,
    onAddRow: () -> Unit,
    onRemoveRow: () -> Unit,
    onAddCol: () -> Unit,
    onRemoveCol: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val s = LocalAppStrings.current

    val resolvedColor = remember(block.style.textColorHex, isDarkPage, paperInkColor) {
        if (isDarkPage && block.style.textColorHex.equals("#1A2120", true)) paperInkColor
        else parseColorSafe(block.style.textColorHex, paperInkColor)
    }
    val highlightColor = remember(block.style.highlightColorHex) {
        block.style.highlightColorHex?.let { parseColorSafe(it) }
    }
    val fontFamily = remember(block.style.fontFamilyKey, block.type) {
        if (block.type == BlockType.CODE) JetBrainsMonoFontFamily
        else EditorFontOption.fromKey(block.style.fontFamilyKey).fontFamily
    }
    val textAlign = when (block.style.alignment) {
        DocAlignment.START -> TextAlign.Start
        DocAlignment.CENTER -> TextAlign.Center
        DocAlignment.END -> TextAlign.End
        DocAlignment.JUSTIFY -> TextAlign.Justify
    }
    val textDir = when (block.style.direction) {
        BlockDirection.RTL -> TextDirection.Rtl
        BlockDirection.LTR -> TextDirection.Ltr
        BlockDirection.AUTO -> TextDirection.Content
    }
    val decorations = buildList {
        if (block.style.underline || block.type == BlockType.LINK) add(TextDecoration.Underline)
        if (block.style.strikethrough || (block.type == BlockType.CHECKLIST && block.isChecked)) {
            add(TextDecoration.LineThrough)
        }
    }.let {
        if (it.isEmpty()) TextDecoration.None else TextDecoration.combine(it)
    }

    val effectiveSize = when (block.type) {
        BlockType.HEADING_1 -> maxOf(block.style.fontSizeSp, 24f)
        BlockType.HEADING_2 -> maxOf(block.style.fontSizeSp, 20f)
        BlockType.HEADING_3 -> maxOf(block.style.fontSizeSp, 18f)
        BlockType.CODE -> 14f
        else -> block.style.fontSizeSp
    }
    val indentPaddingDp = (block.style.indentLevel.coerceIn(0, 4) * 18).dp
    val spaceAfterDp = (block.style.spaceAfterPt.coerceIn(0f, 36f) * 0.6f).dp

    val bgColor = when {
        hasMatch -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        block.type == BlockType.PAGE_BREAK -> Color.Transparent
        block.type == BlockType.QUOTE -> if (isDarkPage) Color(0xFF293545) else Color(0xFFF4F1EA)
        block.type == BlockType.CODE -> if (isDarkPage) Color(0xFF16202C) else Color(0xFFECE9E1)
        highlightColor != null -> highlightColor.copy(alpha = if (isDarkPage) 0.35f else 0.72f)
        isFocused -> if (isDarkPage) Color.White.copy(alpha = 0.06f) else Color(0xFF0F4C4A).copy(alpha = 0.03f)
        else -> Color.Transparent
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = if (isFocused) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        else if (hasMatch) BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
        else null,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = indentPaddingDp, bottom = spaceAfterDp)
            .clickable { onFocus() }
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            when (block.type) {
                BlockType.PAGE_BREAK -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .testTag("page_break_marker_$index"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = paperMutedColor.copy(alpha = 0.45f),
                            thickness = 1.dp
                        )
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = if (isDarkPage) Color(0xFF2C3E50) else Color(0xFFE4EFEF)
                        ) {
                            Text(
                                text = s.pageBreakMarker,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDarkPage) Color(0xFF8FE0DA) else Color(0xFF0F4C4A),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = paperMutedColor.copy(alpha = 0.45f),
                            thickness = 1.dp
                        )
                    }
                }
                BlockType.TABLE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val tableActionColor = if (isDarkPage) Color(0xFFF5F5F0) else Color.Black
                        val tableActionColors = ButtonDefaults.textButtonColors(contentColor = tableActionColor)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TextButton(onClick = onAddRow, colors = tableActionColors) { Text("+ ${s.addRow}", style = MaterialTheme.typography.labelSmall, color = tableActionColor) }
                            TextButton(onClick = onRemoveRow, colors = tableActionColors) { Text("- ${s.removeRow}", style = MaterialTheme.typography.labelSmall, color = tableActionColor) }
                            TextButton(onClick = onAddCol, colors = tableActionColors) { Text("+ ${s.addColumn}", style = MaterialTheme.typography.labelSmall, color = tableActionColor) }
                            TextButton(onClick = onRemoveCol, colors = tableActionColors) { Text("- ${s.removeColumn}", style = MaterialTheme.typography.labelSmall, color = tableActionColor) }
                        }
                        Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            Column {
                                block.tableRows.forEachIndexed { rIdx, row ->
                                    Row {
                                        row.forEachIndexed { cIdx, cell ->
                                            val isHeader = rIdx == 0
                                            Box(
                                                modifier = Modifier
                                                    .width(128.dp)
                                                    .background(
                                                        if (isHeader) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                                        else MaterialTheme.colorScheme.surface
                                                    )
                                                    .padding(1.dp)
                                            ) {
                                                OutlinedTextField(
                                                    value = cell.text,
                                                    onValueChange = {
                                                        onFocus()
                                                        onUpdateTableCell(rIdx, cIdx, it)
                                                    },
                                                    placeholder = {
                                                        Text(
                                                            if (isHeader) s.tableHeaderHint else s.cellHint,
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                    },
                                                    textStyle = TextStyle(
                                                        fontFamily = fontFamily,
                                                        fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
                                                        fontSize = 13.sp,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        textDirection = TextDirection.Content
                                                    ),
                                                    singleLine = false,
                                                    maxLines = 3
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                BlockType.IMAGE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val file = block.imagePath?.let { File(it) }
                        if (file != null && file.exists()) {
                            AsyncImage(
                                model = file,
                                contentDescription = block.imageCaption.ifBlank { s.image },
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        OutlinedTextField(
                            value = block.imageCaption,
                            onValueChange = { onFocus(); onUpdateImageCaption(it) },
                            placeholder = { Text(s.imageCaptionHint) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                BlockType.LINK -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = block.text.ifBlank { block.linkUrl.orEmpty() },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary,
                                textDecoration = TextDecoration.Underline
                            )
                            Text(
                                text = block.linkUrl.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onEditLink) {
                            Icon(Icons.Rounded.Edit, contentDescription = s.link, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { block.linkUrl?.let(onOpenLink) }) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = s.openLink, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        if (block.type == BlockType.QUOTE) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.secondary)
                            )
                            Spacer(Modifier.width(10.dp))
                        } else if (block.type == BlockType.BULLET_LIST) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 2.dp, end = 8.dp, start = 4.dp)
                            )
                        } else if (block.type == BlockType.NUMBERED_LIST) {
                            Text(
                                text = "${block.listIndex}.",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp, end = 8.dp, start = 2.dp)
                            )
                        } else if (block.type == BlockType.CHECKLIST) {
                            Checkbox(
                                checked = block.isChecked,
                                onCheckedChange = { onToggleChecklist() }
                            )
                        }

                        BasicTextField(
                            value = block.text,
                            onValueChange = onTextChange,
                            textStyle = TextStyle(
                                fontFamily = fontFamily,
                                fontSize = effectiveSize.sp,
                                lineHeight = (effectiveSize * block.style.lineSpacing.coerceIn(1.0f, 3.0f) * 1.25f).sp,
                                fontWeight = if (block.style.bold || block.type == BlockType.HEADING_1 || block.type == BlockType.HEADING_2 || block.type == BlockType.HEADING_3) FontWeight.Bold else FontWeight.Normal,
                                fontStyle = if (block.style.italic || block.type == BlockType.QUOTE) FontStyle.Italic else FontStyle.Normal,
                                textDecoration = decorations,
                                color = resolvedColor,
                                textAlign = textAlign,
                                textDirection = textDir
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            decorationBox = { inner ->
                                Box(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    if (block.text.isEmpty()) {
                                        Text(
                                            text = if (block.type == BlockType.HEADING_1) s.heading1
                                            else if (block.type == BlockType.HEADING_2) s.heading2
                                            else if (block.type == BlockType.HEADING_3) s.heading3
                                            else s.paragraphHint,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = paperMutedColor.copy(alpha = 0.5f)
                                        )
                                    }
                                    inner()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { if (it.isFocused) onFocus() }
                                .testTag("editor_block_input_$index")
                        )
                    }
                }
            }

            if (isFocused) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (index > 0) {
                        IconButton(onClick = onMoveUp) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = s.moveUp, tint = paperInkColor, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (index < total - 1) {
                        IconButton(onClick = onMoveDown) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = s.moveDown, tint = paperInkColor, modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = s.deleteBlock,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun blockTypeLabel(type: BlockType, s: com.example.core.AppStrings): String = when (type) {
    BlockType.PARAGRAPH -> s.normalText
    BlockType.HEADING_1 -> s.heading1
    BlockType.HEADING_2 -> s.heading2
    BlockType.HEADING_3 -> s.heading3
    BlockType.QUOTE -> s.quote
    BlockType.CODE -> s.codeBlock
    BlockType.BULLET_LIST -> s.bulletList
    BlockType.NUMBERED_LIST -> s.numberedList
    BlockType.CHECKLIST -> s.checklist
    BlockType.TABLE -> s.table
    BlockType.IMAGE -> s.image
    BlockType.LINK -> s.link
    BlockType.PAGE_BREAK -> s.pageBreak
}

private fun parseColorSafe(hex: String, fallback: Color = Color(0xFF1A2120)): Color = try {
    Color(android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex"))
} catch (_: Exception) {
    fallback
}
