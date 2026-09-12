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

            // Open or reuse the document
            if (currentDocPath != file.absolutePath) {
                try { currentDoc?.close() } catch (_: Exception) {}
                currentDoc = null
                currentDocPath = null
                try {
                    currentDoc = PDDocument.load(file)
                    currentDocPath = file.absolutePath
                    pageCharsCache.clear()
                } catch (e: Exception) {
                    AppLogger.e("PdfTextExtractor: failed to open $file", e)
                    return@synchronized PageTextData(emptyList(), 1f, 1f)
                }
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
                // If extraction failed, try reopening the document on next call
                // by clearing the current doc reference
                try { currentDoc?.close() } catch (_: Exception) {}
                currentDoc = null
                currentDocPath = null
                // Return uncached empty result so it can be retried
                return@synchronized PageTextData(emptyList(), pWidth, pHeight)
            }

            val result = PageTextData(chars, pWidth, pHeight)
            // Only cache results that actually have text content, or pages that
            // genuinely have no text (identified by successful extraction with 0 chars)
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
