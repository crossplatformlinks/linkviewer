package com.linkecosystem.linkviewer.utils

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.File

object PdfContentsExtractor {

    data class OutlineEntry(
        val title: String,
        val page: Int,
        val level: Int
    )

    fun extract(file: File): List<OutlineEntry> {
        val results = mutableListOf<OutlineEntry>()
        try {
            PDDocument.load(file).use { doc ->
                val outline = doc.documentCatalog.documentOutline
                if (outline != null && outline.firstChild != null) {
                    processOutline(outline.firstChild, 0, doc, results)
                }
                
                if (results.isEmpty()) {
                    results.addAll(extractHeuristic(doc))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return results
    }

    private fun processOutline(item: PDOutlineItem?, level: Int, doc: PDDocument, results: MutableList<OutlineEntry>) {
        var current = item
        while (current != null) {
            var pageIndex = -1
            try {
                val page = current.findDestinationPage(doc)
                if (page != null) {
                    pageIndex = doc.pages.indexOf(page)
                }
            } catch (e: Exception) {
                // Ignore page resolution errors
            }
            if (pageIndex >= 0) {
                results.add(OutlineEntry(current.title ?: "Untitled", pageIndex, level))
            }
            
            if (current.firstChild != null) {
                processOutline(current.firstChild, level + 1, doc, results)
            }
            current = current.nextSibling
        }
    }

    private fun extractHeuristic(doc: PDDocument): List<OutlineEntry> {
        val results = mutableListOf<OutlineEntry>()
        try {
            val stripper = object : PDFTextStripper() {
                var currentPageIdx = 0
                var currentLineText = StringBuilder()
                var currentLineMaxFontSize = 0f
                var isBold = false
                
                override fun processTextPosition(text: TextPosition) {
                    super.processTextPosition(text)
                    val size = text.fontSizeInPt
                    if (size > currentLineMaxFontSize) currentLineMaxFontSize = size
                    if (text.font.name.contains("Bold", ignoreCase = true)) isBold = true
                }
                
                override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                    super.writeString(text, textPositions)
                    if (text != null && textPositions != null && textPositions.isNotEmpty()) {
                        val size = textPositions.maxOfOrNull { it.fontSizeInPt } ?: 0f
                        val isBoldText = textPositions.any { it.font.name.contains("Bold", ignoreCase = true) }
                        
                        // Heuristic: If size > 14 or bold, and text is short, it's a heading
                        if ((size > 14f || isBoldText) && text.trim().length in 3..60) {
                            if (!results.any { it.page == currentPageIdx && it.title == text.trim() }) {
                                results.add(OutlineEntry(text.trim(), currentPageIdx, 0))
                            }
                        }
                    }
                }
                
                override fun startPage(page: com.tom_roush.pdfbox.pdmodel.PDPage?) {
                    super.startPage(page)
                    currentPageIdx = this.currentPageNo - 1
                }
            }
            // Just scan first 50 pages for heuristics to save time
            stripper.endPage = 50.coerceAtMost(doc.numberOfPages)
            stripper.getText(doc)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return results
    }
}
