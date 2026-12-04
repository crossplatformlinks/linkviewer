package com.linkecosystem.linkviewer.ui.reader

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.linkecosystem.linkviewer.data.model.DocumentSearchMatch
import com.linkecosystem.linkviewer.data.model.DocumentType
import com.linkecosystem.linkviewer.utils.PptxMetadataExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.libreoffice.kit.DirectBufferAllocator
import org.libreoffice.kit.Document
import org.libreoffice.kit.LibreOfficeKit
import org.libreoffice.kit.Office
import java.io.File
import java.nio.ByteBuffer

/**
 * PowerPoint (.pptx) implementation of DocumentRenderer backed by LibreOfficeKit (LOK).
 */
class PptxDocumentRenderer(
    private val context: Context,
    private val file: File
) : DocumentRenderer {

    override val documentType: DocumentType = DocumentType.PPTX

    private var office: Office? = null
    private var lokDoc: Document? = null
    private var slideInfos: List<PptxMetadataExtractor.SlideInfo> = emptyList()

    private var cachedWidth: Long = 1920L
    private var cachedHeight: Long = 1080L
    private var cachedParts: Int = 0

    // Mutex to serialize access to LOK calls because LOK document operations are not thread-safe
    private val lokMutex = Mutex()

    companion object {
        private const val TAG = "PptxDocumentRenderer"
        private val initMutex = Mutex()
        private var isLokInitialized = false

        suspend fun ensureInitialized(activity: Activity) = withContext(Dispatchers.IO) {
            initMutex.withLock {
                if (!isLokInitialized) {
                    try {
                        LibreOfficeKit.init(activity)
                        isLokInitialized = true
                        Log.i(TAG, "LibreOfficeKit successfully initialized.")
                    } catch (e: Throwable) {
                        Log.e(TAG, "Failed to initialize LibreOfficeKit", e)
                        throw e
                    }
                }
            }
        }
    }

    suspend fun initialize(activity: Activity? = null) = withContext(Dispatchers.IO) {
        if (activity != null) {
            ensureInitialized(activity)
        }
        
        // 1. Fast XML metadata extraction
        slideInfos = PptxMetadataExtractor.extract(file)

        // 2. Load via LibreOfficeKit
        lokMutex.withLock {
            try {
                val handle = LibreOfficeKit.getLibreOfficeKitHandle()
                if (handle != null) {
                    val off = Office(handle)
                    office = off
                    val doc = off.documentLoad(file.absolutePath)
                    if (doc != null) {
                        doc.initializeForRendering()
                        lokDoc = doc
                        cachedParts = doc.parts
                        cachedWidth = doc.documentWidth.takeIf { it > 0 } ?: 1920L
                        cachedHeight = doc.documentHeight.takeIf { it > 0 } ?: 1080L
                    } else {
                        Log.e(TAG, "LOK failed to load document: " + off.error)
                    }
                }
            } catch (e: Throwable) {
                Log.e(TAG, "Error opening presentation with LOK", e)
            }
        }

        if (cachedParts <= 0 && slideInfos.isNotEmpty()) {
            cachedParts = slideInfos.size
        }
    }

    override val pageCount: Int
        get() = if (cachedParts > 0) cachedParts else slideInfos.size

    override val aspectRatio: Float
        get() {
            val w = cachedWidth.toFloat()
            val h = cachedHeight.toFloat()
            return if (h > 0) w / h else 1.777f
        }

    override val aspectRatioString: String
        get() {
            val ratio = aspectRatio
            return when {
                ratio in 1.70f..1.85f -> "16:9"
                ratio in 1.55f..1.68f -> "16:10"
                ratio in 1.30f..1.40f -> "4:3"
                ratio in 0.95f..1.05f -> "1:1"
                else -> String.format("%.2f:1", ratio)
            }
        }

    override val documentWidth: Long
        get() = cachedWidth

    override val documentHeight: Long
        get() = cachedHeight

    override fun getPageTitle(pageIndex: Int): String {
        return if (pageIndex in slideInfos.indices) {
            slideInfos[pageIndex].title
        } else {
            "Slide ${pageIndex + 1}"
        }
    }

    override fun getSpeakerNotes(pageIndex: Int): String {
        return if (pageIndex in slideInfos.indices) {
            slideInfos[pageIndex].speakerNotes
        } else {
            ""
        }
    }

    override suspend fun renderPage(pageIndex: Int, targetWidth: Int, targetHeight: Int): Bitmap? = withContext(Dispatchers.IO) {
        val doc = lokDoc ?: return@withContext null
        if (pageIndex < 0 || pageIndex >= pageCount) return@withContext null
        if (targetWidth <= 0 || targetHeight <= 0) return@withContext null

        lokMutex.withLock {
            try {
                // Set the slide part
                doc.setPart(pageIndex)
                val widthTwips = doc.documentWidth.toInt()
                val heightTwips = doc.documentHeight.toInt()

                // RGBA buffer: width * height * 4 bytes
                val bufferSize = targetWidth * targetHeight * 4
                val buffer: ByteBuffer = DirectBufferAllocator.guardedAllocate(bufferSize)
                    ?: return@withLock null

                doc.paintTile(buffer, targetWidth, targetHeight, 0, 0, widthTwips, heightTwips)
                buffer.rewind()

                val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                bitmap.copyPixelsFromBuffer(buffer)
                return@withLock bitmap
            } catch (e: Throwable) {
                Log.e(TAG, "Error rendering slide $pageIndex", e)
                return@withLock null
            }
        }
    }

    override suspend fun search(query: String): List<DocumentSearchMatch> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()

        val titleMatches = mutableListOf<DocumentSearchMatch>()
        val bodyMatches = mutableListOf<DocumentSearchMatch>()

        for (info in slideInfos) {
            val titleHasMatch = info.title.contains(q, ignoreCase = true)
            val bodyHasMatch = info.bodyText.contains(q, ignoreCase = true)

            if (titleHasMatch) {
                val snippet = if (bodyHasMatch) createSnippet(info.bodyText, q) else info.title
                titleMatches.add(
                    DocumentSearchMatch(
                        pageIndex = info.slideIndex,
                        title = info.title,
                        snippet = snippet,
                        isTitleMatch = true
                    )
                )
            } else if (bodyHasMatch) {
                val snippet = createSnippet(info.bodyText, q)
                bodyMatches.add(
                    DocumentSearchMatch(
                        pageIndex = info.slideIndex,
                        title = info.title,
                        snippet = snippet,
                        isTitleMatch = false
                    )
                )
            }
        }

        // Section 6.5 spec order: "slides whose title matches first, then slides whose body matches, each in slide order."
        return@withContext titleMatches + bodyMatches
    }

    private fun createSnippet(text: String, query: String): String {
        val idx = text.indexOf(query, ignoreCase = true)
        if (idx == -1) return text.take(60)
        val start = (idx - 25).coerceAtLeast(0)
        val end = (idx + query.length + 35).coerceAtMost(text.length)
        var snip = text.substring(start, end).replace('\n', ' ').trim()
        if (start > 0) snip = "...$snip"
        if (end < text.length) snip = "$snip..."
        return snip
    }

    override suspend fun exportToPdf(targetPdfPath: String): Boolean = withContext(Dispatchers.IO) {
        val doc = lokDoc ?: return@withContext false
        lokMutex.withLock {
            try {
                // saveAs(url, format, options)
                doc.saveAs(targetPdfPath, "pdf", null)
                return@withLock File(targetPdfPath).exists()
            } catch (e: Throwable) {
                Log.e(TAG, "Error exporting presentation to PDF", e)
                return@withLock false
            }
        }
    }

    override fun close() {
        try {
            lokDoc?.destroy()
        } catch (e: Exception) {
            Log.e(TAG, "Error destroying lokDoc", e)
        }
        lokDoc = null
        office = null
    }
}
