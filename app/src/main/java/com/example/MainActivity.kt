package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.AppContainer
import com.example.core.AppLanguage
import com.example.core.ArabicStrings
import com.example.core.CloudAudioRecorder
import com.example.core.DictationLanguage
import com.example.core.EnglishStrings
import com.example.core.LocalAppStrings
import com.example.core.VoiceDictationManager
import com.example.core.configureAppCheck
import com.example.data.engine.FileExportHelper
import com.example.ui.AppTab
import com.example.ui.SmartDocViewModel
import com.example.ui.screens.AiAssistantSheet
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.OcrScreen
import com.example.ui.screens.PdfViewerScreen
import com.example.ui.screens.RichEditorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.SmartDocEditorTheme

class MainActivity : ComponentActivity() {

    private val appContainer by lazy { AppContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI, ViewModels, or AI calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val viewModel: SmartDocViewModel = viewModel(factory = SmartDocViewModel.Factory(appContainer))

            // Handle ACTION_VIEW intents for opening .docx or .pdf files from file managers
            LaunchedEffect(intent?.data) {
                val dataUri = intent?.data
                if (intent?.action == Intent.ACTION_VIEW && dataUri != null) {
                    val mime = contentResolver.getType(dataUri).orEmpty()
                    if (mime.contains("pdf") || dataUri.toString().endsWith(".pdf", true)) {
                        viewModel.openPdfFromUri(this@MainActivity, dataUri)
                    } else {
                        viewModel.importDocxFromUri(this@MainActivity, dataUri)
                    }
                }
            }

            SmartDocumentEditorApp(viewModel = viewModel)
        }
    }
}

@Composable
fun SmartDocumentEditorApp(viewModel: SmartDocViewModel) {
    val context = LocalContext.current
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val isEditorOpen by viewModel.isEditorOpen.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val ocrState by viewModel.ocrState.collectAsStateWithLifecycle()
    val pdfViewerState by viewModel.pdfViewerState.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val hasSavedCustomKey by viewModel.hasSavedCustomKey.collectAsStateWithLifecycle()

    val strings = if (preferences.language == AppLanguage.ARABIC) ArabicStrings else EnglishStrings
    val layoutDirection = if (preferences.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbarHostState = remember { SnackbarHostState() }

    val voiceDictationManager = remember(context) {
        VoiceDictationManager(context) { finalText ->
            viewModel.appendDictatedText(finalText)
        }
    }
    val voiceState by voiceDictationManager.state.collectAsStateWithLifecycle()

    LaunchedEffect(preferences.language) {
        if (!voiceDictationManager.state.value.isListening) {
            val defaultLang = if (preferences.language == AppLanguage.ARABIC) {
                DictationLanguage.ARABIC
            } else {
                DictationLanguage.ENGLISH
            }
            voiceDictationManager.setLanguage(defaultLang)
        }
    }

    val cloudAudioRecorder = remember(context) { CloudAudioRecorder(context) }

    val startAiCloudRecording: () -> Unit = {
        voiceDictationManager.stopListening()
        val started = cloudAudioRecorder.startRecording(
            onTick = { secs -> viewModel.setAiVoiceRecording(true, secs) },
            onAutoStopped = { bytes -> viewModel.transcribeAiVoiceAudio(bytes) },
            onError = { msg -> viewModel.setAiVoiceError(msg ?: strings.aiCloudMicError) }
        )
        if (!started) {
            viewModel.setAiVoiceRecording(false, 0)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(voiceDictationManager, cloudAudioRecorder, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                voiceDictationManager.refreshVoicePacks()
            } else if (event == Lifecycle.Event.ON_STOP && cloudAudioRecorder.isRecording) {
                cloudAudioRecorder.cancel()
                viewModel.setAiVoiceRecording(false, 0)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            cloudAudioRecorder.cancel()
            voiceDictationManager.release()
        }
    }

    LaunchedEffect(aiState.isOpen) {
        if (!aiState.isOpen && cloudAudioRecorder.isRecording) {
            cloudAudioRecorder.cancel()
            viewModel.setAiVoiceRecording(false, 0)
        }
    }

    val aiAudioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startAiCloudRecording()
        } else {
            viewModel.setAiVoiceError(strings.voicePermissionDenied)
        }
    }

    val onToggleAiCloudVoice: () -> Unit = {
        if (cloudAudioRecorder.isRecording) {
            val bytes = cloudAudioRecorder.stopAndReadBytes()
            viewModel.setAiVoiceRecording(false, 0)
            if (bytes != null && bytes.isNotEmpty()) {
                viewModel.transcribeAiVoiceAudio(bytes)
            } else {
                viewModel.setAiVoiceError(strings.aiCloudMicEmpty)
            }
        } else if (!isOnline) {
            viewModel.setAiVoiceError(strings.aiCloudMicOfflineNote)
        } else {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                startAiCloudRecording()
            } else {
                aiAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceDictationManager.startListening(
                preferOffline = !isOnline,
                isArabicUi = strings.isArabic
            )
        } else {
            viewModel.emitToast(strings.voicePermissionDenied)
        }
    }

    val onToggleVoiceDictation: () -> Unit = {
        if (voiceState.isListening) {
            voiceDictationManager.stopListening()
        } else {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                voiceDictationManager.startListening(
                    preferOffline = !isOnline,
                    isArabicUi = strings.isArabic
                )
            } else {
                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val onVoiceLanguageChange: (DictationLanguage) -> Unit = { lang ->
        val wasListening = voiceState.isListening
        voiceDictationManager.setLanguage(lang)
        if (wasListening) {
            voiceDictationManager.startListening(
                preferOffline = !isOnline,
                isArabicUi = strings.isArabic
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // SAF & Zero-permission Photo Picker launchers
    val importDocxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.importDocxFromUri(context, it) } }

    val openPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.openPdfFromUri(context, it) } }

    val ocrPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.loadOcrPdfFromUri(context, it) } }

    val ocrImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { viewModel.loadOcrImageFromUri(context, it) } }

    val editorImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { viewModel.insertImageFromUri(context, it) } }

    val exportDocxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
    ) { uri -> uri?.let { viewModel.exportDocxToUri(context, it) } }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> uri?.let { viewModel.exportPdfToUri(context, it) } }

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDirection
    ) {
        SmartDocEditorTheme(
            themeMode = preferences.themeMode,
            colorPalette = preferences.colorPalette
        ) {
            if (isEditorOpen) {
                Box(modifier = Modifier.fillMaxSize()) {
                    RichEditorScreen(
                        state = editorState,
                        onBack = {
                            voiceDictationManager.stopListening()
                            viewModel.closeEditor()
                        },
                        onTitleChange = { viewModel.updateTitle(it) },
                        onFocusBlock = { viewModel.setFocusedBlock(it) },
                        onBlockTextChange = { id, text -> viewModel.updateBlockText(id, text) },
                        onUpdateBlockStyle = { id, fn -> viewModel.updateBlockStyle(id, fn) },
                        onChangeBlockType = { id, type -> viewModel.changeBlockType(id, type) },
                        onToggleChecklist = { viewModel.toggleChecklist(it) },
                        onInsertBlock = { type, text, url, img -> viewModel.insertBlockAfterFocused(type, text, url, img) },
                        onUpdateLink = { id, label, url -> viewModel.updateLinkBlock(id, label, url) },
                        onUpdateImageCaption = { id, cap -> viewModel.updateImageCaption(id, cap) },
                        onUpdateTableCell = { id, r, c, t -> viewModel.updateTableCell(id, r, c, t) },
                        onAddTableRow = { viewModel.addTableRow(it) },
                        onRemoveTableRow = { viewModel.removeTableRow(it) },
                        onAddTableCol = { viewModel.addTableColumn(it) },
                        onRemoveTableCol = { viewModel.removeTableColumn(it) },
                        onMoveBlock = { id, dir -> viewModel.moveBlock(id, dir) },
                        onDeleteBlock = { viewModel.deleteBlock(it) },
                        onUndo = { viewModel.undo() },
                        onRedo = { viewModel.redo() },
                        onSave = { viewModel.saveCurrentDocument(true) },
                        onRestoreDraft = { viewModel.restoreDraft() },
                        onDiscardDraft = { viewModel.discardDraft() },
                        onToggleFind = { viewModel.toggleFindBar() },
                        onFindQueryChange = { viewModel.updateFindQuery(it) },
                        onReplaceQueryChange = { viewModel.updateReplaceQuery(it) },
                        onPrevMatch = { viewModel.prevMatch() },
                        onNextMatch = { viewModel.nextMatch() },
                        onReplaceOne = { viewModel.replaceCurrentMatch() },
                        onReplaceAll = { viewModel.replaceAllMatches() },
                        onCopyAll = { viewModel.copyDocumentToClipboard(context) },
                        onPasteBlock = { viewModel.pasteClipboardAsBlock(context) },
                        onPickImage = {
                            editorImageLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onExportDocx = {
                            val name = "${FileExportHelper.sanitizeFileName(editorState.title)}.docx"
                            exportDocxLauncher.launch(name)
                        },
                        onShareDocx = { viewModel.shareCurrentAsDocx(context) },
                        onExportPdf = {
                            val name = "${FileExportHelper.sanitizeFileName(editorState.title)}.pdf"
                            exportPdfLauncher.launch(name)
                        },
                        onSharePdf = { viewModel.shareCurrentAsPdf(context) },
                        onPreviewPdf = { viewModel.previewCurrentDocumentAsPdf(context) },
                        onPrint = { viewModel.printCurrentDocument(context) },
                        onOpenAi = { viewModel.openAiSheet() },
                        onUpdatePageSetup = { viewModel.updatePageSetup(it) },
                        voiceState = voiceState,
                        onToggleVoiceDictation = onToggleVoiceDictation,
                        onVoiceLanguageChange = onVoiceLanguageChange,
                        onDownloadVoicePack = { lang ->
                            voiceDictationManager.downloadLanguagePack(lang, isArabicUi = strings.isArabic)
                        },
                        onDismissVoiceError = { voiceDictationManager.clearError() },
                        snackbarHostState = snackbarHostState
                    )

                    if (aiState.isOpen) {
                        AiAssistantSheet(
                            state = aiState,
                            providerType = preferences.aiProvider,
                            isOnline = isOnline,
                            onDismiss = { viewModel.closeAiSheet() },
                            onSelectAction = { viewModel.setAiAction(it) },
                            onSelectTone = { viewModel.setAiTone(it) },
                            onSelectTargetLang = { viewModel.setAiTargetLanguage(it) },
                            onPromptChange = { viewModel.updateAiPrompt(it) },
                            onRun = { viewModel.runAiAssistant() },
                            onInsert = { viewModel.insertAiResultIntoDocument(it) },
                            onReplaceSelected = { viewModel.replaceFocusedBlockWithAiResult(it) },
                            onCopy = { viewModel.copyTextToClipboard(context, it) },
                            onToggleVoiceInput = onToggleAiCloudVoice,
                            onDismissVoiceError = { viewModel.clearAiVoiceError() }
                        )
                    }
                }
            } else {
                // Secondary tabs return to Library on back press
                BackHandler(enabled = activeTab != AppTab.LIBRARY) {
                    viewModel.setTab(AppTab.LIBRARY)
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    val tabItems = listOf(
                        Triple(AppTab.LIBRARY, strings.navDocuments, Icons.Rounded.Description to Icons.Outlined.Description),
                        Triple(AppTab.OCR, strings.navOcr, Icons.Rounded.DocumentScanner to Icons.Outlined.DocumentScanner),
                        Triple(AppTab.PDF, strings.navPdf, Icons.Rounded.PictureAsPdf to Icons.Outlined.PictureAsPdf),
                        Triple(AppTab.SETTINGS, strings.navSettings, Icons.Rounded.Settings to Icons.Outlined.Settings)
                    )

                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar {
                                    tabItems.forEach { (tab, label, icons) ->
                                        val selected = activeTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.setTab(tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) icons.first else icons.second,
                                                    contentDescription = label
                                                )
                                            },
                                            label = { Text(label, maxLines = 1) },
                                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                                ) {
                                    Spacer(Modifier.weight(1f))
                                    tabItems.forEach { (tab, label, icons) ->
                                        val selected = activeTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { viewModel.setTab(tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) icons.first else icons.second,
                                                    contentDescription = label
                                                )
                                            },
                                            label = { Text(label, maxLines = 1) },
                                            modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                when (activeTab) {
                                    AppTab.LIBRARY -> LibraryScreen(
                                        state = libraryState,
                                        isOnline = isOnline,
                                        onCreateDocument = { viewModel.createNewDocument() },
                                        onOpenDocument = { viewModel.openDocument(it) },
                                        onImportDocx = {
                                            importDocxLauncher.launch(
                                                arrayOf(
                                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                                    "application/octet-stream"
                                                )
                                            )
                                        },
                                        onOpenPdf = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                                        onOpenOcr = { viewModel.setTab(AppTab.OCR) },
                                        onSearchChange = { viewModel.setSearchQuery(it) },
                                        onSortChange = { viewModel.setSortOption(it) },
                                        onFolderFilterChange = { f, id -> viewModel.setFolderFilter(f, id) },
                                        onCreateFolder = { viewModel.createFolder(it) },
                                        onRenameDocument = { id, t -> viewModel.renameDocument(id, t) },
                                        onDuplicateDocument = { viewModel.duplicateDocument(it) },
                                        onMoveDocument = { id, fId -> viewModel.moveDocument(id, fId) },
                                        onTogglePin = { id, cur -> viewModel.togglePinned(id, cur) },
                                        onToggleFavorite = { id, cur -> viewModel.toggleFavorite(id, cur) },
                                        onDeleteDocument = { viewModel.deleteDocument(it) }
                                    )
                                    AppTab.OCR -> OcrScreen(
                                        state = ocrState,
                                        isOnline = isOnline,
                                        onPickImage = {
                                            ocrImageLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onPickPdf = { ocrPdfLauncher.launch(arrayOf("application/pdf")) },
                                        onLanguageChange = { viewModel.setOcrLanguage(it) },
                                        onPdfPageChange = { viewModel.changeOcrPdfPage(it) },
                                        onExtract = { viewModel.runOcrExtraction() },
                                        onResultTextChange = { viewModel.updateOcrExtractedText(it) },
                                        onCopyResult = { viewModel.copyTextToClipboard(context, ocrState.extractedText) },
                                        onCreateDoc = { viewModel.createDocumentFromOcr() },
                                        onAppendToOpenDoc = { viewModel.appendOcrToCurrentDocument() }
                                    )
                                    AppTab.PDF -> PdfViewerScreen(
                                        state = pdfViewerState,
                                        onPickPdf = { openPdfLauncher.launch(arrayOf("application/pdf")) },
                                        onPageChange = { viewModel.goToPdfPage(it) },
                                        onSendPageToOcr = { viewModel.sendCurrentPdfPageToOcr() }
                                    )
                                    AppTab.SETTINGS -> SettingsScreen(
                                        preferences = preferences,
                                        totalDocCount = libraryState.totalDocCount,
                                        hasSavedCustomKey = hasSavedCustomKey,
                                        maskedKeyPreview = if (hasSavedCustomKey) viewModel.keyVault.maskedKeyPreview() else "",
                                        testState = aiState.testConnectionState,
                                        voiceState = voiceState,
                                        onLanguageChange = { viewModel.setLanguage(it) },
                                        onThemeChange = { viewModel.setThemeMode(it) },
                                        onColorPaletteChange = { viewModel.setColorPalette(it) },
                                        onAutoSaveChange = { viewModel.setAutoSaveEnabled(it) },
                                        onDefaultFontChange = { viewModel.setDefaultFontKey(it) },
                                        onAiProviderChange = { viewModel.setAiProvider(it) },
                                        onSaveCustomConfig = { url, model -> viewModel.saveCustomAiConfig(url, model) },
                                        onSaveCustomKey = { viewModel.saveCustomApiKey(it) },
                                        onClearCustomKey = { viewModel.clearCustomApiKey() },
                                        onTestConnection = { viewModel.testAiProviderConnection() },
                                        onDownloadVoicePack = { lang ->
                                            voiceDictationManager.downloadLanguagePack(lang, isArabicUi = strings.isArabic)
                                        },
                                        onRefreshVoicePacks = { voiceDictationManager.refreshVoicePacks() },
                                        onOpenVoiceSettings = { voiceDictationManager.openVoiceSettings() }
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
