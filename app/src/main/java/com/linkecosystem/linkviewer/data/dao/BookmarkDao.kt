package com.linkecosystem.linkviewer.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.linkecosystem.linkviewer.data.model.Bookmark
import com.linkecosystem.linkviewer.data.model.BookmarkWithDocument
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(bookmark: Bookmark): Long

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM bookmarks WHERE document_id = :documentId AND page_number = :pageNumber")
    suspend fun deleteByPage(documentId: Long, pageNumber: Int)

    @Query("SELECT * FROM bookmarks WHERE document_id = :documentId AND page_number = :pageNumber LIMIT 1")
    suspend fun getByPage(documentId: Long, pageNumber: Int): Bookmark?

    @Query("SELECT * FROM bookmarks WHERE document_id = :documentId ORDER BY page_number ASC")
    fun observeForDocument(documentId: Long): Flow<List<Bookmark>>

    /** Bookmarks aggregated across every file, newest first. */
    @Transaction
    @Query("SELECT * FROM bookmarks ORDER BY created_at DESC")
    fun observeAllWithDocuments(): Flow<List<BookmarkWithDocument>>

    @Query("DELETE FROM bookmarks")
    suspend fun deleteAll()
}
