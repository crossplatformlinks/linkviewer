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
    private val pageCharsCache = ConcurrentHashMap<String, PageTextData>()

    @Synchronized
    fun getPageTextData(file: File, pageIndex: Int): PageTextData {
        val cacheKey = "${file.absolutePath}_$pageIndex"
        return pageCharsCache.getOrPut(cacheKey) {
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
                                val y = pos.yDirAdj - pos.heightDir // TextPosition y is baseline
                                val w = pos.widthDirAdj
                                val h = pos.heightDir
                                if (pos.unicode?.isNotBlank() == true) {
                                    chars.add(
                                        PdfChar(
                                            unicode = pos.unicode,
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
                e.printStackTrace()
            }
            PageTextData(chars, pWidth, pHeight)
        }
    }
}
