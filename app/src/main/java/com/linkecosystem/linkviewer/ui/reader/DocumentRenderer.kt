package com.linkecosystem.linkviewer.data.model

import android.graphics.Bitmap

/**
 * Common document type abstraction across PDF, PowerPoint, etc.
 */
enum class DocumentType(val mimeType: String, val extension: String, val label: String) {
    PDF("application/pdf", "pdf", "PDF"),
    PPTX("application/vnd.openxmlformats-officedocument.presentationml.presentation", "pptx", "PPT");

    companion object {
        fun fromFilenameOrUri(filenameOrUri: String, mimeType: String? = null): DocumentType {
            if (mimeType != null) {
                if (mimeType.equals("application/pdf", ignoreCase = true)) return PDF
                if (mimeType.equals("application/vnd.openxmlformats-officedocument.presentationml.presentation", ignoreCase = true) ||
                    mimeType.equals("application/vnd.ms-powerpoint", ignoreCase = true)) return PPTX
            }
            val lower = filenameOrUri.lowercase()
            return if (lower.endsWith(".pptx")) PPTX else PDF
        }
    }
}

/**
 * Unified text search result item across document types.
 */
data class DocumentSearchMatch(
    val pageIndex: Int, // 0-based
    val title: String,
    val snippet: String,
    val isTitleMatch: Boolean = false
)

/**
 * Common abstraction for rendering documents (PDF, PowerPoint, etc.)
 * as specified in Link Viewer architecture.
 */
interface DocumentRenderer : AutoCloseable {
    val documentType: DocumentType
    val pageCount: Int
    
    /** Natural aspect ratio of the document/slide (e.g. 1.777f for 16:9, 1.333f for 4:3) */
    val aspectRatio: Float
    
    /** Aspect ratio string representation (e.g. "16:9", "4:3", or "A4") */
    val aspectRatioString: String

    /** Native document width in logical units/points/twips */
    val documentWidth: Long

    /** Native document height in logical units/points/twips */
    val documentHeight: Long

    /** Title for a given 0-based page/slide index */
    fun getPageTitle(pageIndex: Int): String

    /** Speaker notes text for a given 0-based page/slide index, or empty string */
    fun getSpeakerNotes(pageIndex: Int): String

    /** Check if a page has non-empty speaker notes */
    fun hasSpeakerNotes(pageIndex: Int): Boolean {
        return getSpeakerNotes(pageIndex).trim().isNotEmpty()
    }

    /**
     * Renders a given page index at target pixel width and height into a Bitmap.
     * Guaranteed to run on a background worker thread.
     */
    suspend fun renderPage(pageIndex: Int, targetWidth: Int, targetHeight: Int): Bitmap?

    /**
     * Performs a text search across all pages/slides.
     * Order: title matches first, then body matches, in page/slide order.
     */
    suspend fun search(query: String): List<DocumentSearchMatch>

    /**
     * Export the entire document to a PDF file at targetPdfPath (e.g. for printing).
     */
    suspend fun exportToPdf(targetPdfPath: String): Boolean
}
