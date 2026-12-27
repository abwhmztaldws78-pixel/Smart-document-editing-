package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorHex: String = "#0F4C4A",
    val createdAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0
)

@Entity(
    tableName = "documents",
    indices = [
        Index(value = ["folderId"]),
        Index(value = ["updatedAt"]),
        Index(value = ["isPinned"])
    ]
)
data class DocumentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val folderId: String? = null,
    val blocksJson: String,
    val previewText: String = "",
    val wordCount: Int = 0,
    val charCount: Int = 0,
    val isPinned: Boolean = false,
    val isFavorite: Boolean = false,
    val hasPendingDraft: Boolean = false,
    val draftTitle: String? = null,
    val draftBlocksJson: String? = null,
    val draftUpdatedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val sourceFormat: String = "native",
    val pageSetupJson: String = "",
    val draftPageSetupJson: String? = null
)
