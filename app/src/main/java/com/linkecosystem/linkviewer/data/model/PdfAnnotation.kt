package com.linkecosystem.linkviewer.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pdf_annotations",
    foreignKeys = [
        ForeignKey(
            entity = PdfDocument::class,
            parentColumns = ["id"],
            childColumns = ["document_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["document_id", "page_number"])]
)
data class PdfAnnotation(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "document_id")
    val documentId: Long,

    @ColumnInfo(name = "page_number")
    val pageNumber: Int,

    @ColumnInfo(name = "type")
    val type: String, // "HIGHLIGHT" or "UNDERLINE"

    @ColumnInfo(name = "color")
    val color: Int, // ARGB

    @ColumnInfo(name = "rects_json")
    val rectsJson: String,
    
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
