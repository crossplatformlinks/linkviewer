package com.linkecosystem.linkviewer.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * Per-file reader settings, persisted independently of the global settings.
 * One row per [PdfDocument]; keyed 1:1 by document id.
 *
 * All "override" columns are nullable: a null value means "follow the global
 * setting". The last read page, by contrast, is ALWAYS tracked so reading can
 * be resumed automatically.
 */
@Entity(
    tableName = "file_settings",
    foreignKeys = [
        ForeignKey(
            entity = PdfDocument::class,
            parentColumns = ["id"],
            childColumns = ["document_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class FileSettings(
    @PrimaryKey
    @ColumnInfo(name = "document_id")
    val documentId: Long,

    @ColumnInfo(name = "last_read_page")
    val lastReadPage: Int = 0,

    @ColumnInfo(name = "zoom_level")
    val zoomLevel: Float? = null,

    /** @see ReadingMode — null means follow global. */
    @ColumnInfo(name = "reading_mode_override")
    val readingModeOverride: Int? = null,

    /** @see ColorMode — null means follow global. */
    @ColumnInfo(name = "color_mode_override")
    val colorModeOverride: Int? = null,

    @ColumnInfo(name = "outline_cache")
    val outlineCache: String? = null
)
