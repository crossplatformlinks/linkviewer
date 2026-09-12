package com.linkecosystem.linkviewer.utils

import android.graphics.RectF
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class PdfChar(
    val unicode: String,
    val bounds: RectF
)

data class PageTextData(
    val chars: List<PdfChar>,
    val pageWidth: Float,
    val pageHeight: Float
)

object PdfTextExtractor {
    // Key = absolutePath_pageIndex → cached result (immutable once computed)
    private val pageCharsCache = ConcurrentHashMap<String, PageTextData>()

    private var currentDoc: PDDocument? = null
    private var currentDocPath: String? = null

    fun getPageTextData(file: File, pageIndex: Int): PageTextData {
        val cacheKey = "${file.absolutePath}_$pageIndex"
        pageCharsCache[cacheKey]?.let { return it }

        return synchronized(this) {
            pageCharsCache[cacheKey]?.let { return@synchronized it }

            if (currentDocPath != file.absolutePath) {
                currentDoc?.close()
                currentDoc = PDDocument.load(file)
                currentDocPath = file.absolutePath
                pageCharsCache.clear() // Clear cache when switching documents to save memory
            }

            val doc = currentDoc ?: return@synchronized PageTextData(emptyList(), 1f, 1f)
            
            var pWidth = 1f
            var pHeight = 1f
            val chars = mutableListOf<PdfChar>()
            try {
                if (doc.numberOfPages == 0 || pageIndex >= doc.numberOfPages) {
                    return@synchronized PageTextData(emptyList(), 1f, 1f)
                }
                val page = doc.getPage(pageIndex)
                val cropBox = page.cropBox ?: page.mediaBox
                pWidth = cropBox.width
                pHeight = cropBox.height
                val cropX = cropBox.lowerLeftX
                val cropY = cropBox.lowerLeftY

                val stripper = object : PDFTextStripper() {
                    override fun writeString(text: String, textPositions: List<TextPosition>?) {
                        textPositions?.forEach { pos ->
                            val x = pos.xDirAdj - cropX
                            val y = pos.yDirAdj - pos.heightDir
                            val w = pos.widthDirAdj
                            val h = pos.heightDir
                            val uni = pos.unicode ?: return@forEach
                            if (uni.isNotBlank() && w > 0 && h > 0) {
                                chars.add(PdfChar(unicode = uni, bounds = RectF(x, y, x + w, y + h)))
                            }
                        }
                    }
                }
                stripper.sortByPosition = true
                stripper.startPage = pageIndex + 1
                stripper.endPage = pageIndex + 1
                stripper.getText(doc)
            } catch (e: Exception) {
                AppLogger.e("PdfTextExtractor page $pageIndex", e)
            }

            val result = PageTextData(chars, pWidth, pHeight)
            pageCharsCache[cacheKey] = result
            result
        }
    }

    /** Call when a document is closed so we don't hold stale data */
    fun evict(file: File) {
        synchronized(this) {
            val prefix = file.absolutePath
            pageCharsCache.keys.filter { it.startsWith(prefix) }.forEach { pageCharsCache.remove(it) }
            if (currentDocPath == prefix) {
                currentDoc?.close()
                currentDoc = null
                currentDocPath = null
            }
        }
    }
}
