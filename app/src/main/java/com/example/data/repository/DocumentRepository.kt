package com.example.data.repository

import com.example.data.local.DocumentDao
import com.example.data.local.DocumentEntity
import com.example.data.local.FolderDao
import com.example.data.local.FolderEntity
import com.example.data.model.BlockType
import com.example.data.model.DocBlock
import com.example.data.model.DocumentSerializer
import com.example.data.model.PageSetup
import com.example.data.model.RichDocumentData
import com.example.data.model.TextStyleSpec
import kotlinx.coroutines.flow.Flow
import java.util.UUID

enum class DocumentSortOption {
    UPDATED_DESC,
    CREATED_DESC,
    TITLE_ASC,
    WORD_COUNT_DESC
}

class DocumentRepository(
    private val documentDao: DocumentDao,
    private val folderDao: FolderDao
) {
    val allDocuments: Flow<List<DocumentEntity>> = documentDao.observeAllDocuments()
    val allFolders: Flow<List<FolderEntity>> = folderDao.observeAllFolders()
    val documentCount: Flow<Int> = documentDao.observeDocumentCount()

    suspend fun getDocumentById(id: String): DocumentEntity? = documentDao.getDocumentById(id)

    fun observeDocument(id: String): Flow<DocumentEntity?> = documentDao.observeDocumentById(id)

    suspend fun createDocument(
        title: String,
        blocks: List<DocBlock> = listOf(DocBlock()),
        folderId: String? = null,
        sourceFormat: String = "native",
        defaultFontKey: String = "ibm_plex_sans_arabic",
        pageSetup: PageSetup = PageSetup()
    ): DocumentEntity {
        val finalBlocks = blocks.ifEmpty {
            listOf(DocBlock(style = TextStyleSpec(fontFamilyKey = defaultFontKey)))
        }
        val docData = RichDocumentData(title = title, blocks = finalBlocks, pageSetup = pageSetup)
        val now = System.currentTimeMillis()
        val entity = DocumentEntity(
            id = UUID.randomUUID().toString(),
            title = title,
            folderId = folderId,
            blocksJson = DocumentSerializer.toJson(finalBlocks),
            previewText = docData.previewSnippet(),
            wordCount = docData.wordCount(),
            charCount = docData.charCount(),
            createdAt = now,
            updatedAt = now,
            sourceFormat = sourceFormat,
            pageSetupJson = DocumentSerializer.pageSetupToJson(pageSetup)
        )
        documentDao.upsertDocument(entity)
        return entity
    }

    suspend fun createFromPlainText(
        title: String,
        text: String,
        folderId: String? = null,
        sourceFormat: String = "ocr",
        defaultFontKey: String = "ibm_plex_sans_arabic"
    ): DocumentEntity {
        val lines = text.split("\n").map { it.trimEnd() }
        val blocks = if (lines.all { it.isBlank() }) {
            listOf(DocBlock(type = BlockType.PARAGRAPH, text = "", style = TextStyleSpec(fontFamilyKey = defaultFontKey)))
        } else {
            lines.filter { it.isNotBlank() }.map { line ->
                DocBlock(
                    type = BlockType.PARAGRAPH,
                    text = line,
                    style = TextStyleSpec(fontFamilyKey = defaultFontKey)
                )
            }
        }
        return createDocument(
            title = title,
            blocks = blocks,
            folderId = folderId,
            sourceFormat = sourceFormat,
            defaultFontKey = defaultFontKey
        )
    }

    suspend fun saveDocument(
        id: String,
        title: String,
        blocks: List<DocBlock>,
        pageSetup: PageSetup? = null
    ) {
        val existing = documentDao.getDocumentById(id) ?: return
        val resolvedSetup = pageSetup ?: DocumentSerializer.pageSetupFromJson(existing.pageSetupJson)
        val docData = RichDocumentData(id = id, title = title, blocks = blocks, pageSetup = resolvedSetup)
        val updated = existing.copy(
            title = title,
            blocksJson = DocumentSerializer.toJson(blocks),
            previewText = docData.previewSnippet(),
            wordCount = docData.wordCount(),
            charCount = docData.charCount(),
            hasPendingDraft = false,
            draftTitle = null,
            draftBlocksJson = null,
            draftPageSetupJson = null,
            draftUpdatedAt = null,
            updatedAt = System.currentTimeMillis(),
            pageSetupJson = DocumentSerializer.pageSetupToJson(resolvedSetup)
        )
        documentDao.upsertDocument(updated)
    }

    suspend fun saveDraft(
        id: String,
        title: String,
        blocks: List<DocBlock>,
        pageSetup: PageSetup = PageSetup()
    ) {
        documentDao.saveDraft(
            id = id,
            draftTitle = title,
            draftBlocksJson = DocumentSerializer.toJson(blocks),
            draftPageSetupJson = DocumentSerializer.pageSetupToJson(pageSetup),
            draftUpdatedAt = System.currentTimeMillis()
        )
    }

    suspend fun restoreDraft(id: String): DocumentEntity? {
        val existing = documentDao.getDocumentById(id) ?: return null
        if (!existing.hasPendingDraft || existing.draftBlocksJson == null) return existing
        val blocks = DocumentSerializer.fromJson(existing.draftBlocksJson)
        val title = existing.draftTitle ?: existing.title
        val setup = existing.draftPageSetupJson?.let { DocumentSerializer.pageSetupFromJson(it) }
            ?: DocumentSerializer.pageSetupFromJson(existing.pageSetupJson)
        saveDocument(id, title, blocks, setup)
        return documentDao.getDocumentById(id)
    }

    suspend fun discardDraft(id: String) {
        documentDao.clearDraft(id)
    }

    suspend fun renameDocument(id: String, newTitle: String) {
        documentDao.renameDocument(id, newTitle.trim(), System.currentTimeMillis())
    }

    suspend fun duplicateDocument(id: String, copySuffix: String): DocumentEntity? {
        val source = documentDao.getDocumentById(id) ?: return null
        val now = System.currentTimeMillis()
        val copy = source.copy(
            id = UUID.randomUUID().toString(),
            title = "${source.title} $copySuffix",
            hasPendingDraft = false,
            draftTitle = null,
            draftBlocksJson = null,
            draftPageSetupJson = null,
            draftUpdatedAt = null,
            createdAt = now,
            updatedAt = now
        )
        documentDao.upsertDocument(copy)
        return copy
    }

    suspend fun moveDocument(id: String, folderId: String?) {
        documentDao.moveDocumentToFolder(id, folderId, System.currentTimeMillis())
    }

    suspend fun setPinned(id: String, pinned: Boolean) {
        documentDao.setPinned(id, pinned)
    }

    suspend fun setFavorite(id: String, favorite: Boolean) {
        documentDao.setFavorite(id, favorite)
    }

    suspend fun deleteDocument(id: String) {
        documentDao.deleteDocumentById(id)
    }

    suspend fun createFolder(name: String, colorHex: String = "#0F4C4A"): FolderEntity {
        val folder = FolderEntity(name = name.trim(), colorHex = colorHex)
        folderDao.insertFolder(folder)
        return folder
    }

    suspend fun deleteFolder(folderId: String) {
        documentDao.detachFolder(folderId)
        folderDao.deleteFolderById(folderId)
    }
}
