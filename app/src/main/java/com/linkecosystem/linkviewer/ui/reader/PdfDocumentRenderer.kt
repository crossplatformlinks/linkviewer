package com.linkecosystem.linkviewer.ui.reader

import android.content.Context
import android.graphics.Bitmap
import com.linkecosystem.linkviewer.data.model.DocumentSearchMatch
import com.linkecosystem.linkviewer.data.model.DocumentType
import com.linkecosystem.linkviewer.utils.PdfTextIndex
import com.rajat.pdfviewer.PdfRendererCore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * PDF implementation of DocumentRenderer wrapping existing PdfRendererCore / PdfTextIndex.
 */
class PdfDocumentRenderer(
    private val context: Context,
    private val file: File
) : DocumentRenderer {

    override val documentType: DocumentType = DocumentType.PDF
    private var core: PdfRendererCore? = null
    private var textIndex: PdfTextIndex? = null

    init {
        core = PdfRendererCore(context, file)
        textIndex = PdfTextIndex(file)
    }

    override val pageCount: Int
        get() = core?.totalPageCount ?: 0

    override val aspectRatio: Float
        get() = 0.707f // A4 standard portrait ~ 1 / sqrt(2)

    override val aspectRatioString: String
        get() = "A4"

    override val documentWidth: Long
        get() = 595L // standard A4 pt

    override val documentHeight: Long
        get() = 842L // standard A4 pt

    override fun getPageTitle(pageIndex: Int): String {
        return "Page ${pageIndex + 1}"
    }

    override fun getSpeakerNotes(pageIndex: Int): String {
        return "" // PDFs don't have presentation speaker notes
    }

    override suspend fun renderPage(pageIndex: Int, targetWidth: Int, targetHeight: Int): Bitmap? = withContext(Dispatchers.IO) {
        val c = core ?: return@withContext null
        if (pageIndex !in 0 until c.totalPageCount) return@withContext null
        // PdfRendererCore getBitmapByPage
        c.getBitmapByPage(pageIndex)
    }

    override suspend fun search(query: String): List<DocumentSearchMatch> = withContext(Dispatchers.IO) {
        val idx = textIndex ?: return@withContext emptyList()
        val matches = idx.search(query)
        matches.map { m ->
            DocumentSearchMatch(
                pageIndex = m.page,
                title = "Page ${m.page + 1}",
                snippet = m.snippet,
                isTitleMatch = false
            )
        }
    }

    override suspend fun exportToPdf(targetPdfPath: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val target = File(targetPdfPath)
            file.copyTo(target, overwrite = true)
            true
        } catch (e: Exception) {
            false
        }
    }

    override fun close() {
        core?.closePdfRender()
        core = null
        textIndex = null
    }
}
