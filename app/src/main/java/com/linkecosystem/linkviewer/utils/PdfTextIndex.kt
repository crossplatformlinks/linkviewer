package com.linkecosystem.linkviewer.utils

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File

/**
 * Extracts text from a PDF (via PDFBox) to support in-document search.
 * Matches are reported per page with a short highlighted snippet, and
 * "next/previous match" navigation jumps between matching pages.
 *
 * Runs on an IO dispatcher — PDFBox is not main-thread safe.
 */
class PdfTextIndex(private val file: File) {

    data class Match(
        val page: Int,          // 0-based page index
        val snippet: String,
        val matchCount: Int
    )

    private val pageTextCache = HashMap<Int, String>()

    @Synchronized
    fun search(query: String): List<Match> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val lowered = q.lowercase()

        val results = mutableListOf<Match>()
        PDDocument.load(file).use { doc ->
            if (doc.numberOfPages == 0) return emptyList()
            for (pageIndex in 0 until doc.numberOfPages) {
                val text = pageText(pageIndex, doc)
                if (text.isEmpty()) continue
                var count = 0
                var idx = text.indexOf(lowered, 0, ignoreCase = true)
                while (idx >= 0) {
                    count++
                    idx = text.indexOf(lowered, idx + q.length, ignoreCase = true)
                }
                if (count > 0) {
                    results.add(Match(pageIndex, snippet(text, text.indexOf(lowered), q.length), count))
                }
            }
        }
        return results
    }

    @Synchronized
    fun pageText(page: Int): String =
        pageTextCache.getOrPut(page) {
            PDDocument.load(file).use { doc ->
                if (doc.numberOfPages == 0) "" else {
                    val stripper = PDFTextStripper()
                    stripper.startPage = page + 1
                    stripper.endPage = page + 1
                    normalize(stripper.getText(doc))
                }
            }
        }

    private fun pageText(page: Int, doc: PDDocument): String =
        pageTextCache.getOrPut(page) {
            if (doc.numberOfPages == 0) "" else {
                val stripper = PDFTextStripper()
                stripper.startPage = page + 1
                stripper.endPage = page + 1
                normalize(stripper.getText(doc))
            }
        }

    private fun normalize(text: String): String =
        text.replace("\u0000", "").trim()

    /** Pulls a compact window around the first match in [text]. */
    private fun snippet(text: String, matchStart: Int, queryLength: Int): String {
        val start = (matchStart - 40).coerceAtLeast(0)
        val end = (matchStart + queryLength + 60).coerceAtMost(text.length)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < text.length) "…" else ""
        return prefix + text.substring(start, end).replace('\n', ' ') + suffix
    }
}
