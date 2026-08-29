package com.linkecosystem.linkviewer.data.model

import androidx.room.Embedded
import androidx.room.Relation

/**
 * A bookmark joined with its owning document, used by the global "Bookmarks"
 * drawer screen which aggregates bookmarks across all files.
 */
data class BookmarkWithDocument(
    @Embedded
    val bookmark: Bookmark,
    @Relation(parentColumn = "document_id", entityColumn = "id")
    val document: PdfDocument
)
