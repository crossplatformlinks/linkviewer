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

    // Per-file mutex so we open the PDDocument once per file at a time,
    // but different files don't block each other.
    private val fileLocks = ConcurrentHashMap<String, Any>()

    fun getPageTextData(file: File, pageIndex: Int): PageTextData {
        val cacheKey = "${file.absolutePath}_$pageIndex"
        pageCharsCache[cacheKey]?.let { return it }

        // Lock per-file, not globally, to allow parallel loading of different files
        val lock = fileLocks.getOrPut(file.absolutePath) { Any() }
        synchronized(lock) {
            // double-check after acquiring lock
            pageCharsCache[cacheKey]?.let { return it }

            val chars = mutableListOf<PdfChar>()
            var pWidth = 1f
            var pHeight = 1f
            try {
                PDDocument.load(file).use { doc ->
                    if (doc.numberOfPages == 0 || pageIndex >= doc.numberOfPages) return@use

                    val page = doc.getPage(pageIndex)
                    val mediaBox = page.mediaBox
                    pWidth = mediaBox.width
                    pHeight = mediaBox.height

                    val stripper = object : PDFTextStripper() {
                        override fun writeString(text: String, textPositions: List<TextPosition>?) {
                            textPositions?.forEach { pos ->
                                val x = pos.xDirAdj
                                val y = pos.yDirAdj - pos.heightDir
                                val w = pos.widthDirAdj
                                val h = pos.heightDir
                                val uni = pos.unicode ?: return@forEach
                                if (uni.isNotBlank() && w > 0 && h > 0) {
                                    chars.add(
                                        PdfChar(
                                            unicode = uni,
                                            bounds = RectF(x, y, x + w, y + h)
                                        )
                                    )
                                }
                            }
                        }
                    }
                    stripper.sortByPosition = true
                    stripper.startPage = pageIndex + 1
                    stripper.endPage = pageIndex + 1
                    stripper.getText(doc)
                }
            } catch (e: Exception) {
                // Non-fatal: text extraction is best-effort; PDF still renders
                AppLogger.e("PdfTextExtractor page $pageIndex", e)
            }

            val result = PageTextData(chars, pWidth, pHeight)
            pageCharsCache[cacheKey] = result
            return result
        }
    }

    /** Call when a document is closed so we don't hold stale data */
    fun evict(file: File) {
        val prefix = file.absolutePath
        pageCharsCache.keys.filter { it.startsWith(prefix) }.forEach { pageCharsCache.remove(it) }
        fileLocks.remove(prefix)
    }
}
