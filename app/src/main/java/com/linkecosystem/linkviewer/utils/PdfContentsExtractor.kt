package com.linkecosystem.linkviewer.utils

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.File
import java.util.IdentityHashMap

object PdfContentsExtractor {

    data class OutlineEntry(
        val title: String,
        val page: Int,
        val level: Int
    )

    fun serialize(entries: List<OutlineEntry>): String {
        val array = org.json.JSONArray()
        entries.forEach { e ->
            val obj = org.json.JSONObject()
            obj.put("title", e.title)
            obj.put("page", e.page)
            obj.put("level", e.level)
            array.put(obj)
        }
        return array.toString()
    }

    fun deserialize(json: String): List<OutlineEntry> {
        val results = mutableListOf<OutlineEntry>()
        if (json.isEmpty()) return results
        try {
            val array = org.json.JSONArray(json)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                results.add(OutlineEntry(obj.getString("title"), obj.getInt("page"), obj.getInt("level")))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return results
    }

    fun extract(file: File): List<OutlineEntry> {
        val results = mutableListOf<OutlineEntry>()
        try {
            PDDocument.load(file).use { doc ->
                val outline = doc.documentCatalog.documentOutline
                if (outline != null && outline.firstChild != null) {
                    val pageMap = IdentityHashMap<com.tom_roush.pdfbox.cos.COSDictionary, Int>()
                    for ((i, page) in doc.pages.withIndex()) {
                        pageMap[page.cosObject] = i
                    }
                    processOutline(outline.firstChild, 0, doc, pageMap, results)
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

    private fun processOutline(
        item: PDOutlineItem?, 
        level: Int, 
        doc: PDDocument, 
        pageMap: IdentityHashMap<com.tom_roush.pdfbox.cos.COSDictionary, Int>,
        results: MutableList<OutlineEntry>
    ) {
        var current = item
        while (current != null) {
            var pageIndex = -1
            try {
                val page = current.findDestinationPage(doc)
                if (page != null) {
                    pageIndex = pageMap[page.cosObject] ?: -1
                }
            } catch (e: Exception) {
                // Ignore page resolution errors
            }
            if (pageIndex >= 0) {
                results.add(OutlineEntry(current.title ?: "Untitled", pageIndex, level))
            }
            
            if (current.firstChild != null) {
                processOutline(current.firstChild, level + 1, doc, pageMap, results)
            }
            current = current.nextSibling
        }
    }

    private fun extractHeuristic(doc: PDDocument): List<OutlineEntry> {
        val results = mutableListOf<OutlineEntry>()
        try {
            val stripper = object : PDFTextStripper() {
                var currentPageIdx = 0
                
                override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                    super.writeString(text, textPositions)
                    if (text != null && textPositions != null && textPositions.isNotEmpty()) {
                        val size = textPositions.maxOfOrNull { it.fontSizeInPt } ?: 0f
                        val isBoldText = textPositions.any { 
                            val name = it.font.name.lowercase()
                            name.contains("bold") || name.contains("heavy") || name.contains("black")
                        }
                        
                        // Loosen the heuristic: larger font size or bold
                        if ((size > 12f || isBoldText) && text.trim().length in 3..100) {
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
            // Scan more pages since we cache this asynchronously
            stripper.endPage = 200.coerceAtMost(doc.numberOfPages)
            stripper.getText(doc)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return results
    }
}
