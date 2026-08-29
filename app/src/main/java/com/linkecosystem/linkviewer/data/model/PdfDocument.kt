package com.linkecosystem.linkviewer.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A single PDF file known to Link Viewer, indexed from MediaStore scans
 * and/or opened directly through the "Open with" intent.
 */
@Entity(
    tableName = "pdf_documents",
    indices = [Index(value = ["uri"], unique = true)]
)
data class PdfDocument(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    /** Canonical content:// URI (or file:// for legacy SAF paths). */
    @ColumnInfo(name = "uri")
    val uri: String,

    @ColumnInfo(name = "filename")
    val filename: String,

    @ColumnInfo(name = "file_size")
    val fileSize: Long,

    @ColumnInfo(name = "page_count")
    val pageCount: Int,

    /** Epoch millis when the file was first indexed. */
    @ColumnInfo(name = "date_added")
    val dateAdded: Long,

    /** Epoch millis of the file's last modification (from MediaStore). */
    @ColumnInfo(name = "date_modified")
    val dateModified: Long = dateAdded,

    /** Epoch millis of the last time it was opened; 0 if never opened. */
    @ColumnInfo(name = "last_opened")
    val lastOpened: Long = 0L,

    /** Absolute path to the cached first-page thumbnail, or null. */
    @ColumnInfo(name = "thumbnail_path")
    val thumbnailPath: String? = null
)
