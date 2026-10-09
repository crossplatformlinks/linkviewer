package com.linkecosystem.linkviewer.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.linkecosystem.linkviewer.data.model.PdfDocument
import kotlinx.coroutines.flow.Flow

@Dao
interface PdfDocumentDao {

    @Query("SELECT * FROM pdf_documents WHERE id = :id")
    suspend fun getById(id: Long): PdfDocument?

    @Query("SELECT * FROM pdf_documents WHERE uri = :uri LIMIT 1")
    suspend fun getByUri(uri: String): PdfDocument?

    @Query("SELECT * FROM pdf_documents WHERE filename = :filename AND file_size = :size LIMIT 1")
    suspend fun getByFilenameAndSize(filename: String, size: Long): PdfDocument?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(document: PdfDocument): Long

    @Update
    suspend fun update(document: PdfDocument)

    /** All documents; the ViewModel applies search/sort in memory. */
    @Query("SELECT * FROM pdf_documents")
    fun observeAll(): Flow<List<PdfDocument>>

    /** Recently opened files, most recent first. */
    @Query("SELECT * FROM pdf_documents WHERE last_opened > 0 ORDER BY last_opened DESC")
    fun observeRecent(): Flow<List<PdfDocument>>

    @Query("UPDATE pdf_documents SET last_opened = :timestamp WHERE id = :id")
    suspend fun setLastOpened(id: Long, timestamp: Long)

    @Query("UPDATE pdf_documents SET page_count = :pageCount WHERE id = :id")
    suspend fun setPageCount(id: Long, pageCount: Int)

    @Query("UPDATE pdf_documents SET thumbnail_path = :path WHERE id = :id")
    suspend fun setThumbnailPath(id: Long, path: String)

    @Query("UPDATE pdf_documents SET file_size = :size WHERE id = :id")
    suspend fun setFileSize(id: Long, size: Long)

    @Query("UPDATE pdf_documents SET date_modified = :ts WHERE id = :id")
    suspend fun setDateModified(id: Long, ts: Long)

    @Query("UPDATE pdf_documents SET last_opened = 0")
    suspend fun clearLastOpened()

    @Query("UPDATE pdf_documents SET last_opened = 0 WHERE id IN (:ids)")
    suspend fun clearLastOpenedForIds(ids: List<Long>)

    @Query("DELETE FROM pdf_documents")
    suspend fun deleteAll()

    @Query("SELECT uri FROM pdf_documents")
    suspend fun getAllUris(): List<String>

    @Query("DELETE FROM pdf_documents WHERE uri = :uri")
    suspend fun deleteByUri(uri: String)
}
