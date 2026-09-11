package com.linkecosystem.linkviewer.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.linkecosystem.linkviewer.data.model.PdfAnnotation
import kotlinx.coroutines.flow.Flow

@Dao
interface PdfAnnotationDao {
    @Insert
    suspend fun insert(annotation: PdfAnnotation): Long

    @Update
    suspend fun update(annotation: PdfAnnotation)

    @Query("DELETE FROM pdf_annotations WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM pdf_annotations WHERE document_id = :documentId AND page_number = :pageNumber")
    fun observeForPage(documentId: Long, pageNumber: Int): Flow<List<PdfAnnotation>>
    
    @Query("SELECT * FROM pdf_annotations WHERE document_id = :documentId")
    fun observeForDocument(documentId: Long): Flow<List<PdfAnnotation>>
}
