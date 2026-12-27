package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AiProviderType
import com.example.core.AppContainer
import com.example.core.AppLanguage
import com.example.core.OcrLanguage
import com.example.core.ThemeMode
import com.example.core.UserPreferences
import com.example.data.engine.DocxEngine
import com.example.data.engine.DocxResult
import com.example.data.engine.FileExportHelper
import com.example.data.engine.OcrOutcome
import com.example.data.engine.PdfEngine
import com.example.data.engine.PdfResult
import com.example.data.local.DocumentEntity
import com.example.data.local.FolderEntity
import com.example.data.model.BlockType
import com.example.data.model.DocBlock
import com.example.data.model.DocumentSearchUtils
import com.example.data.model.DocumentSerializer
import com.example.data.model.PageEstimator
import com.example.data.model.PageSetup
import com.example.data.model.RichDocumentData
import com.example.data.model.SearchMatch
import com.example.data.model.TableCellData
import com.example.data.model.TextStyleSpec
import com.example.data.model.UndoRedoStack
import com.example.data.repository.AiStreamState
import com.example.data.repository.AiTaskAction
import com.example.data.repository.AiTone
import com.example.data.repository.DocumentSortOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class AppTab {
    LIBRARY, OCR, PDF, SETTINGS
}

enum class SaveStatus {
    SAVED, SAVING, UNSAVED
}

enum class FolderFilter {
    ALL, FAVORITES, UNCATEGORIZED, FOLDER
}

data class LibraryUiState(
    val documents: List<DocumentEntity> = emptyList(),
    val folders: List<FolderEntity> = emptyList(),
    val searchQuery: String = "",
    val sortOption: DocumentSortOption = DocumentSortOption.UPDATED_DESC,
    val folderFilter: FolderFilter = FolderFilter.ALL,
    val selectedFolderId: String? = null,
    val totalDocCount: Int = 0
)

data class EditorUiState(
    val documentId: String? = null,
    val title: String = "",
    val blocks: List<DocBlock> = listOf(DocBlock()),
    val pageSetup: PageSetup = PageSetup(),
    val focusedBlockId: String? = null,
    val saveStatus: SaveStatus = SaveStatus.SAVED,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val hasPendingDraft: Boolean = false,
    val draftUpdatedAt: Long? = null,
    val isFindOpen: Boolean = false,
    val findQuery: String = "",
    val replaceQuery: String = "",
    val matches: List<SearchMatch> = emptyList(),
    val activeMatchIndex: Int = 0,
    val isBusy: Boolean = false
) {
    val wordCount: Int get() = RichDocumentData(documentId.orEmpty(), title, blocks, pageSetup).wordCount()
    val charCount: Int get() = RichDocumentData(documentId.orEmpty(), title, blocks, pageSetup).charCount()
    val estimatedPageCount: Int get() = PageEstimator.estimatePageCount(title, blocks, pageSetup)
    val focusedBlock: DocBlock? get() = blocks.firstOrNull { it.id == focusedBlockId } ?: blocks.firstOrNull()
}

data class OcrUiState(
    val sourceBitmap: Bitmap? = null,
    val sourcePdfFile: File? = null,
    val pdfPageCount: Int = 0,
    val pdfPageIndex: Int = 0,
    val selectedLanguage: OcrLanguage = OcrLanguage.BILINGUAL,
    val isExtracting: Boolean = false,
    val extractedText: String = "",
    val engineBadge: String? = null,
    val errorMessage: String? = null
)

data class PdfViewerUiState(
    val pdfFile: File? = null,
    val displayTitle: String = "",
    val pageCount: Int = 0,
    val currentPageIndex: Int = 0,
    val currentPageBitmap: Bitmap? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class AiSheetUiState(
    val isOpen: Boolean = false,
    val action: AiTaskAction = AiTaskAction.WRITE,
    val tone: AiTone = AiTone.FORMAL,
    val targetLanguage: String = "English",
    val promptText: String = "",
    val resultState: AiStreamState? = null,
    val testConnectionState: AiConnectionTestState = AiConnectionTestState.Idle,
    val isVoiceRecording: Boolean = false,
    val voiceRecordingSeconds: Int = 0,
    val isVoiceTranscribing: Boolean = false,
    val voiceErrorMessage: String? = null
)

sealed class AiConnectionTestState {
    data object Idle : AiConnectionTestState()
    data object Testing : AiConnectionTestState()
    data class Success(val reply: String) : AiConnectionTestState()
    data class Error(val message: String) : AiConnectionTestState()
}

private data class EditorSnapshot(
    val title: String,
    val blocks: List<DocBlock>,
    val pageSetup: PageSetup
)

class SmartDocViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val documentRepo = container.documentRepository
    private val prefsRepo = container.preferencesRepository
    private val aiRepo = container.aiRepository
    private val ocrEngine = container.ocrEngine
    val keyVault = container.secureKeyVault
    val isOnline: StateFlow<Boolean> = container.networkMonitor.isOnline

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UserPreferences()
    )

    private val _activeTab = MutableStateFlow(AppTab.LIBRARY)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _isEditorOpen = MutableStateFlow(false)
    val isEditorOpen: StateFlow<Boolean> = _isEditorOpen.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    private val _sortOption = MutableStateFlow(DocumentSortOption.UPDATED_DESC)
    private val _folderFilter = MutableStateFlow(FolderFilter.ALL)
    private val _selectedFolderId = MutableStateFlow<String?>(null)

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _editorState = MutableStateFlow(EditorUiState())
    val editorState: StateFlow<EditorUiState> = _editorState.asStateFlow()

    private val _ocrState = MutableStateFlow(OcrUiState())
    val ocrState: StateFlow<OcrUiState> = _ocrState.asStateFlow()

    private val _pdfViewerState = MutableStateFlow(PdfViewerUiState())
    val pdfViewerState: StateFlow<PdfViewerUiState> = _pdfViewerState.asStateFlow()

    private val _aiState = MutableStateFlow(AiSheetUiState())
    val aiState: StateFlow<AiSheetUiState> = _aiState.asStateFlow()

    private val _hasSavedCustomKey = MutableStateFlow(keyVault.hasApiKey())
    val hasSavedCustomKey: StateFlow<Boolean> = _hasSavedCustomKey.asStateFlow()

    private val undoRedo = UndoRedoStack<EditorSnapshot>(maxCapacity = 50)
    private var autoSaveJob: Job? = null
    private var aiJob: Job? = null
    private var aiTranscribeJob: Job? = null

    val libraryState: StateFlow<LibraryUiState> = combine(
        documentRepo.allDocuments,
        documentRepo.allFolders,
        _searchQuery,
        _sortOption,
        combine(_folderFilter, _selectedFolderId) { f, id -> f to id }
    ) { docs, folders, query, sort, (filter, folderId) ->
        val filtered = docs.filter { doc ->
            val matchesFolder = when (filter) {
                FolderFilter.ALL -> true
                FolderFilter.FAVORITES -> doc.isFavorite
                FolderFilter.UNCATEGORIZED -> doc.folderId == null
                FolderFilter.FOLDER -> doc.folderId == folderId
            }
            val matchesSearch = if (query.isBlank()) true else {
                doc.title.contains(query, ignoreCase = true) ||
                    doc.previewText.contains(query, ignoreCase = true) ||
                    doc.blocksJson.contains(query, ignoreCase = true)
            }
            matchesFolder && matchesSearch
        }
        val sorted = when (sort) {
            DocumentSortOption.UPDATED_DESC ->
                filtered.sortedWith(compareByDescending<DocumentEntity> { it.isPinned }.thenByDescending { it.updatedAt })
            DocumentSortOption.CREATED_DESC ->
                filtered.sortedWith(compareByDescending<DocumentEntity> { it.isPinned }.thenByDescending { it.createdAt })
            DocumentSortOption.TITLE_ASC ->
                filtered.sortedWith(compareByDescending<DocumentEntity> { it.isPinned }.thenBy { it.title.lowercase() })
            DocumentSortOption.WORD_COUNT_DESC ->
                filtered.sortedWith(compareByDescending<DocumentEntity> { it.isPinned }.thenByDescending { it.wordCount })
        }
        LibraryUiState(
            documents = sorted,
            folders = folders,
            searchQuery = query,
            sortOption = sort,
            folderFilter = filter,
            selectedFolderId = folderId,
            totalDocCount = docs.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    private fun currentStrings() =
        if (preferences.value.language == AppLanguage.ARABIC) com.example.core.ArabicStrings
        else com.example.core.EnglishStrings

    fun setTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOption(option: DocumentSortOption) {
        _sortOption.value = option
    }

    fun setFolderFilter(filter: FolderFilter, folderId: String? = null) {
        _folderFilter.value = filter
        _selectedFolderId.value = folderId
    }

    fun createNewDocument(folderId: String? = null) {
        viewModelScope.launch {
            val s = currentStrings()
            val fontKey = preferences.value.defaultFontKey
            val defaultBlock = DocBlock(
                id = UUID.randomUUID().toString(),
                type = BlockType.PARAGRAPH,
                text = "",
                style = TextStyleSpec(fontFamilyKey = fontKey)
            )
            val created = documentRepo.createDocument(
                title = s.untitledDoc,
                blocks = listOf(defaultBlock),
                folderId = folderId ?: _selectedFolderId.value,
                defaultFontKey = fontKey
            )
            openDocument(created.id)
        }
    }

    fun openDocument(id: String) {
        viewModelScope.launch {
            val entity = documentRepo.getDocumentById(id) ?: return@launch
            undoRedo.clear()
            autoSaveJob?.cancel()
            val blocks = DocumentSerializer.fromJson(entity.blocksJson)
            val pageSetup = DocumentSerializer.pageSetupFromJson(entity.pageSetupJson)
            _editorState.value = EditorUiState(
                documentId = entity.id,
                title = entity.title,
                blocks = blocks,
                pageSetup = pageSetup,
                focusedBlockId = blocks.firstOrNull()?.id,
                saveStatus = SaveStatus.SAVED,
                canUndo = false,
                canRedo = false,
                hasPendingDraft = entity.hasPendingDraft && !entity.draftBlocksJson.isNullOrBlank(),
                draftUpdatedAt = entity.draftUpdatedAt
            )
            _isEditorOpen.value = true
        }
    }

    fun closeEditor() {
        val state = _editorState.value
        if (state.documentId != null && state.saveStatus != SaveStatus.SAVED) {
            saveCurrentDocument(showToast = false)
        }
        _isEditorOpen.value = false
    }

    fun restoreDraft() {
        val id = _editorState.value.documentId ?: return
        viewModelScope.launch {
            val restored = documentRepo.restoreDraft(id) ?: return@launch
            val blocks = DocumentSerializer.fromJson(restored.blocksJson)
            val pageSetup = DocumentSerializer.pageSetupFromJson(restored.pageSetupJson)
            undoRedo.clear()
            _editorState.update {
                it.copy(
                    title = restored.title,
                    blocks = blocks,
                    pageSetup = pageSetup,
                    focusedBlockId = blocks.firstOrNull()?.id,
                    hasPendingDraft = false,
                    draftUpdatedAt = null,
                    saveStatus = SaveStatus.SAVED,
                    canUndo = false,
                    canRedo = false
                )
            }
            _toastMessage.emit(currentStrings().draftRestoredMsg)
        }
    }

    fun discardDraft() {
        val id = _editorState.value.documentId ?: return
        viewModelScope.launch {
            documentRepo.discardDraft(id)
            _editorState.update { it.copy(hasPendingDraft = false, draftUpdatedAt = null) }
        }
    }

    fun updateTitle(newTitle: String) {
        pushUndoSnapshot()
        _editorState.update { it.copy(title = newTitle, saveStatus = SaveStatus.UNSAVED) }
        scheduleAutoSave()
    }

    fun updatePageSetup(transform: (PageSetup) -> PageSetup) {
        val current = _editorState.value
        val updated = transform(current.pageSetup)
        if (updated == current.pageSetup) return
        pushUndoSnapshot()
        _editorState.update {
            it.copy(
                pageSetup = updated,
                saveStatus = SaveStatus.UNSAVED,
                canUndo = undoRedo.canUndo,
                canRedo = undoRedo.canRedo
            )
        }
        scheduleAutoSave()
    }

    fun setFocusedBlock(blockId: String) {
        _editorState.update { it.copy(focusedBlockId = blockId) }
    }

    fun updateBlockText(blockId: String, newText: String) {
        val current = _editorState.value
        val existing = current.blocks.firstOrNull { it.id == blockId } ?: return
        if (existing.text == newText) return
        pushUndoSnapshot()
        val updatedBlocks = current.blocks.map { if (it.id == blockId) it.copy(text = newText) else it }
        applyUpdatedBlocks(updatedBlocks)
    }

    /**
     * Appends recognized voice-dictated text directly into the currently focused text block
     * (or inserts a new paragraph if the focused block is a table, image, or link).
     */
    fun appendDictatedText(spokenText: String) {
        val cleaned = spokenText.trim()
        if (cleaned.isEmpty()) return
        val current = _editorState.value
        val focused = current.focusedBlock
        val canAppendInline = focused != null &&
            focused.type != BlockType.TABLE &&
            focused.type != BlockType.IMAGE &&
            focused.type != BlockType.LINK &&
            focused.type != BlockType.PAGE_BREAK
        if (canAppendInline && focused != null) {
            val existing = focused.text
            val separator = when {
                existing.isEmpty() -> ""
                existing.endsWith(" ") || existing.endsWith("\n") -> ""
                else -> " "
            }
            updateBlockText(focused.id, existing + separator + cleaned)
        } else {
            insertBlockAfterFocused(BlockType.PARAGRAPH, text = cleaned)
        }
    }

    fun updateBlockStyle(blockId: String, transform: (TextStyleSpec) -> TextStyleSpec) {
        pushUndoSnapshot()
        val updated = _editorState.value.blocks.map { block ->
            if (block.id == blockId) block.copy(style = transform(block.style)) else block
        }
        applyUpdatedBlocks(updated)
    }

    fun changeBlockType(blockId: String, type: BlockType) {
        pushUndoSnapshot()
        val updated = _editorState.value.blocks.map { block ->
            if (block.id != blockId) block
            else block.copy(
                type = type,
                style = when (type) {
                    BlockType.HEADING_1 -> block.style.copy(fontSizeSp = 24f, bold = true)
                    BlockType.HEADING_2 -> block.style.copy(fontSizeSp = 20f, bold = true)
                    BlockType.HEADING_3 -> block.style.copy(fontSizeSp = 18f, bold = true)
                    BlockType.CODE -> block.style.copy(fontFamilyKey = "jetbrains_mono", fontSizeSp = 14f)
                    BlockType.PARAGRAPH -> block.style.copy(fontSizeSp = 16f, bold = false)
                    else -> block.style
                }
            )
        }
        applyUpdatedBlocks(DocumentSearchUtils.renumberLists(updated))
    }

    fun toggleChecklist(blockId: String) {
        pushUndoSnapshot()
        val updated = _editorState.value.blocks.map { block ->
            if (block.id == blockId) block.copy(isChecked = !block.isChecked) else block
        }
        applyUpdatedBlocks(updated)
    }

    fun insertBlockAfterFocused(type: BlockType, text: String = "", linkUrl: String? = null, imagePath: String? = null) {
        pushUndoSnapshot()
        val current = _editorState.value
        val defaultFont = preferences.value.defaultFontKey
        val newBlock = DocBlock(
            id = UUID.randomUUID().toString(),
            type = type,
            text = text,
            linkUrl = linkUrl,
            imagePath = imagePath,
            tableRows = if (type == BlockType.TABLE) DocumentSearchUtils.defaultTable(3, 3) else emptyList(),
            style = TextStyleSpec(
                fontFamilyKey = if (type == BlockType.CODE) "jetbrains_mono" else defaultFont,
                fontSizeSp = when (type) {
                    BlockType.HEADING_1 -> 24f
                    BlockType.HEADING_2 -> 20f
                    BlockType.HEADING_3 -> 18f
                    BlockType.CODE -> 14f
                    else -> 16f
                },
                bold = type == BlockType.HEADING_1 || type == BlockType.HEADING_2 || type == BlockType.HEADING_3
            )
        )
        val idx = current.blocks.indexOfFirst { it.id == current.focusedBlockId }
        val mutable = current.blocks.toMutableList()
        if (idx >= 0) mutable.add(idx + 1, newBlock) else mutable.add(newBlock)
        val finalList = DocumentSearchUtils.renumberLists(mutable)
        _editorState.update {
            it.copy(
                blocks = finalList,
                focusedBlockId = newBlock.id,
                saveStatus = SaveStatus.UNSAVED,
                canUndo = undoRedo.canUndo,
                canRedo = undoRedo.canRedo
            )
        }
        refreshMatches()
        scheduleAutoSave()
    }

    fun updateLinkBlock(blockId: String, displayText: String, url: String) {
        pushUndoSnapshot()
        val updated = _editorState.value.blocks.map {
            if (it.id == blockId) it.copy(text = displayText, linkUrl = url) else it
        }
        applyUpdatedBlocks(updated)
    }

    fun updateImageCaption(blockId: String, caption: String) {
        pushUndoSnapshot()
        val updated = _editorState.value.blocks.map {
            if (it.id == blockId) it.copy(imageCaption = caption) else it
        }
        applyUpdatedBlocks(updated)
    }

    fun updateTableCell(blockId: String, rowIndex: Int, colIndex: Int, text: String) {
        pushUndoSnapshot()
        val updated = _editorState.value.blocks.map { block ->
            if (block.id != blockId) block
            else block.copy(
                tableRows = block.tableRows.mapIndexed { r, row ->
                    if (r != rowIndex) row
                    else row.mapIndexed { c, cell ->
                        if (c == colIndex) cell.copy(text = text) else cell
                    }
                }
            )
        }
        applyUpdatedBlocks(updated)
    }

    fun addTableRow(blockId: String) {
        pushUndoSnapshot()
        val updated = _editorState.value.blocks.map { block ->
            if (block.id != blockId) block
            else {
                val cols = block.tableRows.firstOrNull()?.size?.coerceAtLeast(1) ?: 3
                block.copy(tableRows = block.tableRows + listOf(List(cols) { TableCellData("") }))
            }
        }
        applyUpdatedBlocks(updated)
    }

    fun removeTableRow(blockId: String) {
        pushUndoSnapshot()
        val updated = _editorState.value.blocks.map { block ->
            if (block.id != blockId || block.tableRows.size <= 1) block
            else block.copy(tableRows = block.tableRows.dropLast(1))
        }
        applyUpdatedBlocks(updated)
    }

    fun addTableColumn(blockId: String) {
        pushUndoSnapshot()
        val updated = _editorState.value.blocks.map { block ->
            if (block.id != blockId) block
            else block.copy(tableRows = block.tableRows.map { row -> row + TableCellData("") })
        }
        applyUpdatedBlocks(updated)
    }

    fun removeTableColumn(blockId: String) {
        pushUndoSnapshot()
        val updated = _editorState.value.blocks.map { block ->
            if (block.id != blockId || (block.tableRows.firstOrNull()?.size ?: 0) <= 1) block
            else block.copy(tableRows = block.tableRows.map { row -> row.dropLast(1) })
        }
        applyUpdatedBlocks(updated)
    }

    fun moveBlock(blockId: String, direction: Int) {
        val blocks = _editorState.value.blocks.toMutableList()
        val idx = blocks.indexOfFirst { it.id == blockId }
        val target = idx + direction
        if (idx < 0 || target !in blocks.indices) return
        pushUndoSnapshot()
        val item = blocks.removeAt(idx)
        blocks.add(target, item)
        applyUpdatedBlocks(DocumentSearchUtils.renumberLists(blocks))
    }

    fun deleteBlock(blockId: String) {
        val current = _editorState.value
        pushUndoSnapshot()
        val remaining = current.blocks.filterNot { it.id == blockId }
        val finalBlocks = remaining.ifEmpty {
            listOf(DocBlock(style = TextStyleSpec(fontFamilyKey = preferences.value.defaultFontKey)))
        }
        val nextFocus = finalBlocks.firstOrNull()?.id
        _editorState.update {
            it.copy(
                blocks = DocumentSearchUtils.renumberLists(finalBlocks),
                focusedBlockId = nextFocus,
                saveStatus = SaveStatus.UNSAVED,
                canUndo = undoRedo.canUndo,
                canRedo = undoRedo.canRedo
            )
        }
        refreshMatches()
        scheduleAutoSave()
    }

    fun undo() {
        val state = _editorState.value
        val previous = undoRedo.undo(EditorSnapshot(state.title, state.blocks, state.pageSetup)) ?: return
        _editorState.update {
            it.copy(
                title = previous.title,
                blocks = previous.blocks,
                pageSetup = previous.pageSetup,
                canUndo = undoRedo.canUndo,
                canRedo = undoRedo.canRedo,
                saveStatus = SaveStatus.UNSAVED
            )
        }
        refreshMatches()
        scheduleAutoSave()
    }

    fun redo() {
        val state = _editorState.value
        val next = undoRedo.redo(EditorSnapshot(state.title, state.blocks, state.pageSetup)) ?: return
        _editorState.update {
            it.copy(
                title = next.title,
                blocks = next.blocks,
                pageSetup = next.pageSetup,
                canUndo = undoRedo.canUndo,
                canRedo = undoRedo.canRedo,
                saveStatus = SaveStatus.UNSAVED
            )
        }
        refreshMatches()
        scheduleAutoSave()
    }

    private fun pushUndoSnapshot() {
        val s = _editorState.value
        undoRedo.pushState(EditorSnapshot(s.title, s.blocks, s.pageSetup))
    }

    private fun applyUpdatedBlocks(blocks: List<DocBlock>) {
        _editorState.update {
            it.copy(
                blocks = blocks,
                saveStatus = SaveStatus.UNSAVED,
                canUndo = undoRedo.canUndo,
                canRedo = undoRedo.canRedo
            )
        }
        refreshMatches()
        scheduleAutoSave()
    }

    private fun scheduleAutoSave() {
        if (!preferences.value.autoSaveEnabled) return
        val docId = _editorState.value.documentId ?: return
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(1_200L)
            val snap = _editorState.value
            if (snap.documentId == docId) {
                _editorState.update { it.copy(saveStatus = SaveStatus.SAVING) }
                documentRepo.saveDraft(docId, snap.title, snap.blocks, snap.pageSetup)
                documentRepo.saveDocument(docId, snap.title, snap.blocks, snap.pageSetup)
                _editorState.update {
                    if (it.documentId == docId) it.copy(saveStatus = SaveStatus.SAVED, hasPendingDraft = false)
                    else it
                }
            }
        }
    }

    fun saveCurrentDocument(showToast: Boolean = true) {
        val state = _editorState.value
        val docId = state.documentId ?: return
        autoSaveJob?.cancel()
        viewModelScope.launch {
            _editorState.update { it.copy(saveStatus = SaveStatus.SAVING) }
            documentRepo.saveDocument(docId, state.title, state.blocks, state.pageSetup)
            _editorState.update { it.copy(saveStatus = SaveStatus.SAVED, hasPendingDraft = false) }
            if (showToast) _toastMessage.emit(currentStrings().docSavedMsg)
        }
    }

    // Find & Replace
    fun toggleFindBar() {
        _editorState.update {
            val open = !it.isFindOpen
            it.copy(
                isFindOpen = open,
                matches = if (open) DocumentSearchUtils.findMatches(it.blocks, it.findQuery) else emptyList(),
                activeMatchIndex = 0
            )
        }
    }

    fun updateFindQuery(query: String) {
        _editorState.update {
            val matches = DocumentSearchUtils.findMatches(it.blocks, query)
            it.copy(findQuery = query, matches = matches, activeMatchIndex = 0)
        }
    }

    fun updateReplaceQuery(query: String) {
        _editorState.update { it.copy(replaceQuery = query) }
    }

    fun nextMatch() {
        _editorState.update {
            if (it.matches.isEmpty()) it
            else it.copy(activeMatchIndex = (it.activeMatchIndex + 1) % it.matches.size)
        }
    }

    fun prevMatch() {
        _editorState.update {
            if (it.matches.isEmpty()) it
            else it.copy(activeMatchIndex = (it.activeMatchIndex - 1 + it.matches.size) % it.matches.size)
        }
    }

    fun replaceCurrentMatch() {
        val state = _editorState.value
        val match = state.matches.getOrNull(state.activeMatchIndex) ?: return
        pushUndoSnapshot()
        val updated = DocumentSearchUtils.replaceSingle(state.blocks, match, state.replaceQuery)
        applyUpdatedBlocks(updated)
    }

    fun replaceAllMatches() {
        val state = _editorState.value
        if (state.findQuery.isBlank()) return
        pushUndoSnapshot()
        val (updated, _) = DocumentSearchUtils.replaceAll(state.blocks, state.findQuery, state.replaceQuery)
        applyUpdatedBlocks(updated)
    }

    private fun refreshMatches() {
        _editorState.update { state ->
            if (!state.isFindOpen || state.findQuery.isBlank()) state.copy(matches = emptyList(), activeMatchIndex = 0)
            else {
                val matches = DocumentSearchUtils.findMatches(state.blocks, state.findQuery)
                state.copy(matches = matches, activeMatchIndex = state.activeMatchIndex.coerceIn(0, (matches.size - 1).coerceAtLeast(0)))
            }
        }
    }

    // Clipboard
    fun copyDocumentToClipboard(context: Context) {
        val state = _editorState.value
        val full = RichDocumentData(state.documentId.orEmpty(), state.title, state.blocks).plainText()
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText(state.title, full))
        emitToast(currentStrings().copiedToClipboard)
    }

    fun copyTextToClipboard(context: Context, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("SmartDoc", text))
        emitToast(currentStrings().copiedToClipboard)
    }

    fun pasteClipboardAsBlock(context: Context) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val pasted = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        if (pasted.isBlank()) {
            emitToast(currentStrings().clipboardEmpty)
        } else {
            insertBlockAfterFocused(BlockType.PARAGRAPH, text = pasted)
        }
    }

    // Document Management
    fun renameDocument(id: String, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            documentRepo.renameDocument(id, newTitle)
            if (_editorState.value.documentId == id) {
                _editorState.update { it.copy(title = newTitle.trim()) }
            }
            _toastMessage.emit(currentStrings().documentRenamed)
        }
    }

    fun duplicateDocument(id: String) {
        viewModelScope.launch {
            documentRepo.duplicateDocument(id, currentStrings().copySuffix)
            _toastMessage.emit(currentStrings().documentDuplicated)
        }
    }

    fun moveDocument(id: String, folderId: String?) {
        viewModelScope.launch {
            documentRepo.moveDocument(id, folderId)
            _toastMessage.emit(currentStrings().documentMoved)
        }
    }

    fun togglePinned(id: String, current: Boolean) {
        viewModelScope.launch { documentRepo.setPinned(id, !current) }
    }

    fun toggleFavorite(id: String, current: Boolean) {
        viewModelScope.launch { documentRepo.setFavorite(id, !current) }
    }

    fun deleteDocument(id: String) {
        viewModelScope.launch {
            documentRepo.deleteDocument(id)
            if (_editorState.value.documentId == id) {
                _isEditorOpen.value = false
            }
            _toastMessage.emit(currentStrings().documentDeleted)
        }
    }

    fun createFolder(name: String, colorHex: String = "#0F4C4A") {
        if (name.isBlank()) return
        viewModelScope.launch {
            documentRepo.createFolder(name, colorHex)
            _toastMessage.emit(currentStrings().folderCreated)
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            documentRepo.deleteFolder(folderId)
            if (_selectedFolderId.value == folderId) {
                _folderFilter.value = FolderFilter.ALL
                _selectedFolderId.value = null
            }
            _toastMessage.emit(currentStrings().folderDeleted)
        }
    }

    // Images
    fun insertImageFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) { FileExportHelper.copyUriToInternalImage(context, uri) }
            if (saved != null) {
                insertBlockAfterFocused(BlockType.IMAGE, imagePath = saved.absolutePath)
            } else {
                _toastMessage.emit(currentStrings().exportError)
            }
        }
    }

    // DOCX Import & Export
    fun importDocxFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val s = currentStrings()
            val rawName = FileExportHelper.getDisplayName(context, uri)?.substringBeforeLast('.')
                ?: s.untitledDoc
            val result = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    DocxEngine.importFromStream(stream, FileExportHelper.imagesDir(context), rawName)
                } ?: DocxResult.Error("Cannot open selected file")
            }
            when (result) {
                is DocxResult.Success -> {
                    val created = documentRepo.createDocument(
                        title = result.data.title,
                        blocks = result.data.blocks,
                        sourceFormat = "docx",
                        defaultFontKey = preferences.value.defaultFontKey,
                        pageSetup = result.data.pageSetup
                    )
                    openDocument(created.id)
                    _toastMessage.emit(s.importSuccessDocx)
                }
                is DocxResult.Error -> {
                    _toastMessage.emit("${s.importErrorDocx}\n${result.message}")
                }
            }
        }
    }

    fun exportDocxToUri(context: Context, uri: Uri) {
        val state = _editorState.value
        viewModelScope.launch {
            _editorState.update { it.copy(isBusy = true) }
            val docData = RichDocumentData(state.documentId.orEmpty(), state.title, state.blocks, state.pageSetup)
            val result = withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    DocxEngine.exportToStream(docData, os)
                } ?: DocxResult.Error("Cannot open output stream")
            }
            _editorState.update { it.copy(isBusy = false) }
            when (result) {
                is DocxResult.Success -> _toastMessage.emit(currentStrings().exportSuccessDocx)
                is DocxResult.Error -> _toastMessage.emit("${currentStrings().exportError}: ${result.message}")
            }
        }
    }

    fun shareCurrentAsDocx(context: Context) {
        val state = _editorState.value
        viewModelScope.launch {
            _editorState.update { it.copy(isBusy = true) }
            val docData = RichDocumentData(state.documentId.orEmpty(), state.title, state.blocks, state.pageSetup)
            val safeName = FileExportHelper.sanitizeFileName(state.title)
            val file = File(FileExportHelper.exportsDir(context), "$safeName.docx")
            val result = withContext(Dispatchers.IO) {
                file.outputStream().use { os -> DocxEngine.exportToStream(docData, os) }
            }
            _editorState.update { it.copy(isBusy = false) }
            when (result) {
                is DocxResult.Success -> FileExportHelper.shareFile(
                    context,
                    file,
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    currentStrings().shareDoc
                )
                is DocxResult.Error -> _toastMessage.emit("${currentStrings().exportError}: ${result.message}")
            }
        }
    }

    // PDF Export, Preview, Print & Share
    fun exportPdfToUri(context: Context, uri: Uri) {
        val state = _editorState.value
        viewModelScope.launch {
            _editorState.update { it.copy(isBusy = true) }
            val docData = RichDocumentData(state.documentId.orEmpty(), state.title, state.blocks, state.pageSetup)
            val result = withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    PdfEngine.exportToStream(context, docData, os)
                } ?: PdfResult.Error("Cannot open output stream")
            }
            _editorState.update { it.copy(isBusy = false) }
            when (result) {
                is PdfResult.Success -> _toastMessage.emit(currentStrings().exportSuccessPdf)
                is PdfResult.Error -> _toastMessage.emit("${currentStrings().exportError}: ${result.message}")
            }
        }
    }

    fun shareCurrentAsPdf(context: Context) {
        val state = _editorState.value
        viewModelScope.launch {
            _editorState.update { it.copy(isBusy = true) }
            val docData = RichDocumentData(state.documentId.orEmpty(), state.title, state.blocks, state.pageSetup)
            val file = File(FileExportHelper.exportsDir(context), "${FileExportHelper.sanitizeFileName(state.title)}.pdf")
            val result = withContext(Dispatchers.IO) {
                file.outputStream().use { os -> PdfEngine.exportToStream(context, docData, os) }
            }
            _editorState.update { it.copy(isBusy = false) }
            when (result) {
                is PdfResult.Success -> FileExportHelper.shareFile(context, file, "application/pdf", currentStrings().shareDoc)
                is PdfResult.Error -> _toastMessage.emit("${currentStrings().exportError}: ${result.message}")
            }
        }
    }

    fun printCurrentDocument(context: Context) {
        val state = _editorState.value
        viewModelScope.launch {
            _editorState.update { it.copy(isBusy = true) }
            val docData = RichDocumentData(state.documentId.orEmpty(), state.title, state.blocks, state.pageSetup)
            val file = File(FileExportHelper.cacheExportsDir(context), "${FileExportHelper.sanitizeFileName(state.title)}.pdf")
            val result = withContext(Dispatchers.IO) {
                file.outputStream().use { os -> PdfEngine.exportToStream(context, docData, os) }
            }
            _editorState.update { it.copy(isBusy = false) }
            when (result) {
                is PdfResult.Success -> {
                    val printRes = PdfEngine.printPdfFile(context, file, state.title, state.pageSetup)
                    if (printRes is PdfResult.Error) _toastMessage.emit(currentStrings().printError)
                }
                is PdfResult.Error -> _toastMessage.emit("${currentStrings().exportError}: ${result.message}")
            }
        }
    }

    fun previewCurrentDocumentAsPdf(context: Context) {
        val state = _editorState.value
        viewModelScope.launch {
            _editorState.update { it.copy(isBusy = true) }
            val docData = RichDocumentData(state.documentId.orEmpty(), state.title, state.blocks, state.pageSetup)
            val file = File(FileExportHelper.cacheExportsDir(context), "${FileExportHelper.sanitizeFileName(state.title)}_preview.pdf")
            val result = withContext(Dispatchers.IO) {
                file.outputStream().use { os -> PdfEngine.exportToStream(context, docData, os) }
            }
            _editorState.update { it.copy(isBusy = false) }
            when (result) {
                is PdfResult.Success -> {
                    _isEditorOpen.value = false
                    _activeTab.value = AppTab.PDF
                    loadPdfFileIntoViewer(file, state.title)
                }
                is PdfResult.Error -> _toastMessage.emit("${currentStrings().exportError}: ${result.message}")
            }
        }
    }

    fun openPdfFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _pdfViewerState.update { it.copy(isLoading = true, errorMessage = null) }
            val name = FileExportHelper.getDisplayName(context, uri) ?: "document.pdf"
            val tempFile = withContext(Dispatchers.IO) { FileExportHelper.copyUriToTempPdf(context, uri) }
            if (tempFile != null) {
                _isEditorOpen.value = false
                _activeTab.value = AppTab.PDF
                loadPdfFileIntoViewer(tempFile, name)
            } else {
                _pdfViewerState.update { it.copy(isLoading = false, errorMessage = currentStrings().pdfLoadError) }
            }
        }
    }

    private fun loadPdfFileIntoViewer(file: File, title: String) {
        viewModelScope.launch {
            _pdfViewerState.update { it.copy(isLoading = true, errorMessage = null) }
            val (count, firstPage) = withContext(Dispatchers.IO) {
                val c = PdfEngine.getPageCount(file)
                val bmp = if (c > 0) PdfEngine.renderPageToBitmap(file, 0) else null
                c to bmp
            }
            if (count <= 0 || firstPage == null) {
                _pdfViewerState.update { it.copy(isLoading = false, errorMessage = currentStrings().pdfLoadError) }
            } else {
                _pdfViewerState.value = PdfViewerUiState(
                    pdfFile = file,
                    displayTitle = title,
                    pageCount = count,
                    currentPageIndex = 0,
                    currentPageBitmap = firstPage,
                    isLoading = false
                )
            }
        }
    }

    fun goToPdfPage(index: Int) {
        val state = _pdfViewerState.value
        val file = state.pdfFile ?: return
        if (index !in 0 until state.pageCount) return
        viewModelScope.launch {
            _pdfViewerState.update { it.copy(isLoading = true) }
            val bmp = withContext(Dispatchers.IO) { PdfEngine.renderPageToBitmap(file, index) }
            _pdfViewerState.update {
                it.copy(currentPageIndex = index, currentPageBitmap = bmp ?: it.currentPageBitmap, isLoading = false)
            }
        }
    }

    fun sendCurrentPdfPageToOcr() {
        val state = _pdfViewerState.value
        val file = state.pdfFile ?: return
        _ocrState.update {
            it.copy(
                sourcePdfFile = file,
                sourceBitmap = state.currentPageBitmap,
                pdfPageCount = state.pageCount,
                pdfPageIndex = state.currentPageIndex,
                extractedText = "",
                engineBadge = null,
                errorMessage = null
            )
        }
        _activeTab.value = AppTab.OCR
    }

    // OCR
    fun setOcrLanguage(language: OcrLanguage) {
        _ocrState.update { it.copy(selectedLanguage = language, errorMessage = null) }
        viewModelScope.launch { prefsRepo.setDefaultOcrLanguage(language) }
    }

    fun loadOcrImageFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }
            if (bmp != null) {
                _ocrState.update {
                    it.copy(
                        sourceBitmap = bmp,
                        sourcePdfFile = null,
                        pdfPageCount = 0,
                        pdfPageIndex = 0,
                        extractedText = "",
                        engineBadge = null,
                        errorMessage = null
                    )
                }
            } else {
                _ocrState.update { it.copy(errorMessage = currentStrings().pdfLoadError) }
            }
        }
    }

    fun loadOcrPdfFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) { FileExportHelper.copyUriToTempPdf(context, uri) }
            if (file == null) {
                _ocrState.update { it.copy(errorMessage = currentStrings().pdfLoadError) }
                return@launch
            }
            val (count, bmp) = withContext(Dispatchers.IO) {
                val c = PdfEngine.getPageCount(file)
                val b = if (c > 0) PdfEngine.renderPageToBitmap(file, 0, targetWidthPx = 1500) else null
                c to b
            }
            if (count > 0 && bmp != null) {
                _ocrState.update {
                    it.copy(
                        sourceBitmap = bmp,
                        sourcePdfFile = file,
                        pdfPageCount = count,
                        pdfPageIndex = 0,
                        extractedText = "",
                        engineBadge = null,
                        errorMessage = null
                    )
                }
            } else {
                _ocrState.update { it.copy(errorMessage = currentStrings().pdfLoadError) }
            }
        }
    }

    fun changeOcrPdfPage(index: Int) {
        val state = _ocrState.value
        val file = state.sourcePdfFile ?: return
        if (index !in 0 until state.pdfPageCount) return
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) { PdfEngine.renderPageToBitmap(file, index, targetWidthPx = 1500) }
            if (bmp != null) {
                _ocrState.update { it.copy(pdfPageIndex = index, sourceBitmap = bmp, errorMessage = null) }
            }
        }
    }

    fun runOcrExtraction() {
        val state = _ocrState.value
        val bmp = state.sourceBitmap ?: return
        container.networkMonitor.refresh()
        viewModelScope.launch {
            _ocrState.update { it.copy(isExtracting = true, errorMessage = null, engineBadge = null) }
            val outcome = withContext(Dispatchers.IO) {
                ocrEngine.extractText(bmp, state.selectedLanguage, isOnline.value)
            }
            when (outcome) {
                is OcrOutcome.Success -> _ocrState.update {
                    it.copy(
                        isExtracting = false,
                        extractedText = outcome.text,
                        engineBadge = outcome.engineLabel,
                        errorMessage = if (outcome.text.isBlank()) currentStrings().ocrEmptyResult else null
                    )
                }
                is OcrOutcome.Error -> _ocrState.update {
                    it.copy(isExtracting = false, errorMessage = outcome.message)
                }
            }
        }
    }

    fun updateOcrExtractedText(text: String) {
        _ocrState.update { it.copy(extractedText = text) }
    }

    fun createDocumentFromOcr() {
        val text = _ocrState.value.extractedText
        if (text.isBlank()) return
        viewModelScope.launch {
            val s = currentStrings()
            val title = text.lineSequence().firstOrNull { it.isNotBlank() }?.take(48) ?: s.ocrTitle
            val entity = documentRepo.createFromPlainText(
                title = title,
                text = text,
                sourceFormat = "ocr",
                defaultFontKey = preferences.value.defaultFontKey
            )
            openDocument(entity.id)
        }
    }

    fun appendOcrToCurrentDocument() {
        val text = _ocrState.value.extractedText
        if (text.isBlank()) return
        if (_editorState.value.documentId == null) {
            emitToast(currentStrings().noDocOpenForAppend)
            return
        }
        insertBlockAfterFocused(BlockType.PARAGRAPH, text = text)
        _isEditorOpen.value = true
        emitToast(currentStrings().textAppended)
    }

    // AI Assistant
    fun openAiSheet(initialText: String = "") {
        val seed = initialText.ifBlank { _editorState.value.focusedBlock?.text.orEmpty() }
        _aiState.update {
            it.copy(
                isOpen = true,
                promptText = seed,
                resultState = null,
                isVoiceRecording = false,
                voiceRecordingSeconds = 0,
                isVoiceTranscribing = false,
                voiceErrorMessage = null
            )
        }
    }

    fun closeAiSheet() {
        aiJob?.cancel()
        aiTranscribeJob?.cancel()
        _aiState.update {
            it.copy(
                isOpen = false,
                isVoiceRecording = false,
                voiceRecordingSeconds = 0,
                isVoiceTranscribing = false,
                voiceErrorMessage = null
            )
        }
    }

    fun setAiAction(action: AiTaskAction) {
        _aiState.update { it.copy(action = action) }
    }

    fun setAiTone(tone: AiTone) {
        _aiState.update { it.copy(tone = tone) }
    }

    fun setAiTargetLanguage(lang: String) {
        _aiState.update { it.copy(targetLanguage = lang) }
    }

    fun updateAiPrompt(prompt: String) {
        _aiState.update { it.copy(promptText = prompt) }
    }

    fun setAiVoiceRecording(recording: Boolean, seconds: Int = 0) {
        _aiState.update {
            it.copy(
                isVoiceRecording = recording,
                voiceRecordingSeconds = if (recording) seconds else 0,
                voiceErrorMessage = if (recording) null else it.voiceErrorMessage
            )
        }
    }

    fun setAiVoiceError(message: String?) {
        _aiState.update {
            it.copy(
                isVoiceRecording = false,
                voiceRecordingSeconds = 0,
                isVoiceTranscribing = false,
                voiceErrorMessage = message
            )
        }
    }

    fun clearAiVoiceError() {
        _aiState.update { it.copy(voiceErrorMessage = null) }
    }

    fun appendAiPromptText(spokenText: String) {
        val cleaned = spokenText.trim()
        if (cleaned.isEmpty()) return
        _aiState.update { current ->
            val existing = current.promptText
            val sep = when {
                existing.isEmpty() -> ""
                existing.endsWith(" ") || existing.endsWith("\n") -> ""
                else -> " "
            }
            current.copy(promptText = existing + sep + cleaned)
        }
    }

    fun transcribeAiVoiceAudio(audioBytes: ByteArray) {
        container.networkMonitor.refresh()
        val s = currentStrings()
        if (!isOnline.value) {
            setAiVoiceError(s.aiCloudMicOfflineNote)
            return
        }
        if (audioBytes.isEmpty()) {
            setAiVoiceError(s.aiCloudMicEmpty)
            return
        }
        aiTranscribeJob?.cancel()
        aiTranscribeJob = viewModelScope.launch {
            _aiState.update {
                it.copy(
                    isVoiceRecording = false,
                    voiceRecordingSeconds = 0,
                    isVoiceTranscribing = true,
                    voiceErrorMessage = null
                )
            }
            val result = aiRepo.transcribeAudioWithGemini(
                audioBytes = audioBytes,
                mimeType = "audio/mp4",
                isOnline = isOnline.value
            )
            result.fold(
                onSuccess = { transcript ->
                    if (transcript.isBlank()) {
                        _aiState.update {
                            it.copy(
                                isVoiceTranscribing = false,
                                voiceErrorMessage = currentStrings().aiCloudMicEmpty
                            )
                        }
                    } else {
                        appendAiPromptText(transcript)
                        _aiState.update {
                            it.copy(
                                isVoiceTranscribing = false,
                                voiceErrorMessage = null
                            )
                        }
                    }
                },
                onFailure = { err ->
                    _aiState.update {
                        it.copy(
                            isVoiceTranscribing = false,
                            voiceErrorMessage = err.localizedMessage ?: currentStrings().aiCloudMicError
                        )
                    }
                }
            )
        }
    }

    fun runAiAssistant() {
        val state = _aiState.value
        if (state.promptText.isBlank()) return
        container.networkMonitor.refresh()
        val builtPrompt = aiRepo.buildPrompt(
            action = state.action,
            inputText = state.promptText,
            tone = state.tone,
            targetLanguage = state.targetLanguage,
            preferArabic = preferences.value.language == AppLanguage.ARABIC
        )
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            aiRepo.runTaskStream(builtPrompt, preferences.value, isOnline.value).collect { streamState ->
                _aiState.update { it.copy(resultState = streamState) }
            }
        }
    }

    fun insertAiResultIntoDocument(text: String) {
        if (text.isBlank()) return
        text.split(Regex("\\n{2,}"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .forEach { para ->
                insertBlockAfterFocused(BlockType.PARAGRAPH, text = para)
            }
        closeAiSheet()
    }

    fun replaceFocusedBlockWithAiResult(text: String) {
        val focusedId = _editorState.value.focusedBlock?.id ?: run {
            insertAiResultIntoDocument(text)
            return
        }
        updateBlockText(focusedId, text.trim())
        closeAiSheet()
    }

    // Settings
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsRepo.setLanguage(language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setColorPalette(palette: com.example.core.AppColorPalette) {
        viewModelScope.launch { prefsRepo.setColorPalette(palette) }
    }

    fun setAutoSaveEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoSaveEnabled(enabled) }
    }

    fun setDefaultFontKey(fontKey: String) {
        viewModelScope.launch { prefsRepo.setDefaultFontKey(fontKey) }
    }

    fun setAiProvider(provider: AiProviderType) {
        viewModelScope.launch { prefsRepo.setAiProvider(provider) }
        _aiState.update { it.copy(testConnectionState = AiConnectionTestState.Idle) }
    }

    fun saveCustomAiConfig(endpointUrl: String, modelName: String) {
        viewModelScope.launch {
            prefsRepo.setCustomAiConfig(endpointUrl, modelName)
            _toastMessage.emit(currentStrings().settingsSaved)
        }
    }

    fun saveCustomApiKey(rawKey: String) {
        val ok = keyVault.saveApiKey(rawKey)
        _hasSavedCustomKey.value = keyVault.hasApiKey()
        emitToast(if (ok) currentStrings().settingsSaved else currentStrings().apiKeySaveFailed)
    }

    fun clearCustomApiKey() {
        keyVault.clearApiKey()
        _hasSavedCustomKey.value = false
        emitToast(currentStrings().apiKeyCleared)
    }

    fun testAiProviderConnection() {
        container.networkMonitor.refresh()
        if (!isOnline.value) {
            _aiState.update { it.copy(testConnectionState = AiConnectionTestState.Error(currentStrings().aiOfflineNotice)) }
            return
        }
        viewModelScope.launch {
            _aiState.update { it.copy(testConnectionState = AiConnectionTestState.Testing) }
            val result = aiRepo.testConnection(preferences.value)
            _aiState.update {
                it.copy(
                    testConnectionState = result.fold(
                        onSuccess = { reply -> AiConnectionTestState.Success(reply) },
                        onFailure = { err -> AiConnectionTestState.Error(err.localizedMessage ?: "Connection failed") }
                    )
                )
            }
        }
    }

    fun emitToast(message: String) {
        viewModelScope.launch { _toastMessage.emit(message) }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SmartDocViewModel(container) as T
    }
}
