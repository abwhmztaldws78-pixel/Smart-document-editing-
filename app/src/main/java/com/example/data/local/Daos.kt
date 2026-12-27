package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAllFolders(): Flow<List<FolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity)

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolderById(folderId: String)
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents ORDER BY isPinned DESC, updatedAt DESC")
    fun observeAllDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getDocumentById(id: String): DocumentEntity?

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    fun observeDocumentById(id: String): Flow<DocumentEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocument(document: DocumentEntity)

    @Query(
        "UPDATE documents SET title = :title, updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun renameDocument(id: String, title: String, updatedAt: Long)

    @Query("UPDATE documents SET folderId = :folderId, updatedAt = :updatedAt WHERE id = :id")
    suspend fun moveDocumentToFolder(id: String, folderId: String?, updatedAt: Long)

    @Query("UPDATE documents SET folderId = NULL WHERE folderId = :folderId")
    suspend fun detachFolder(folderId: String)

    @Query("UPDATE documents SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean)

    @Query("UPDATE documents SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query(
        """
        UPDATE documents
        SET hasPendingDraft = 1,
            draftTitle = :draftTitle,
            draftBlocksJson = :draftBlocksJson,
            draftPageSetupJson = :draftPageSetupJson,
            draftUpdatedAt = :draftUpdatedAt
        WHERE id = :id
        """
    )
    suspend fun saveDraft(
        id: String,
        draftTitle: String,
        draftBlocksJson: String,
        draftPageSetupJson: String,
        draftUpdatedAt: Long
    )

    @Query(
        """
        UPDATE documents
        SET hasPendingDraft = 0,
            draftTitle = NULL,
            draftBlocksJson = NULL,
            draftPageSetupJson = NULL,
            draftUpdatedAt = NULL
        WHERE id = :id
        """
    )
    suspend fun clearDraft(id: String)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteDocumentById(id: String)

    @Query("SELECT COUNT(*) FROM documents")
    fun observeDocumentCount(): Flow<Int>
}
