package com.linkecosystem.linkviewer.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the first page of a PDF into a small cached thumbnail file, and
 * loads cached thumbnails for the library grid/list items.
 */
object ThumbnailUtils {

    private const val THUMB_DIR = "thumbnails"
    private const val THUMB_HEIGHT = 512

    /** In-memory bitmap cache keyed by cache file path. */
    private val memoryCache = object : LruCache<String, Bitmap>(20 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            value.byteCount / 1024
    }

    fun thumbnailFile(context: Context, documentId: Long): File =
        File(File(context.cacheDir, THUMB_DIR), "doc_$documentId.png")

    /**
     * Renders a specific page of a PDF file to a bitmap (used by the page
     * overview grid). Must run off the main thread.
     */
    fun renderPageBitmap(file: File, pageIndex: Int, heightPx: Int): Bitmap? {
        return try {
            val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            fd.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex !in 0 until renderer.pageCount) return null
                    renderer.openPage(pageIndex).use { page ->
                        val scale = heightPx.toFloat() / page.height
                        val w = (page.width * scale).toInt().coerceAtLeast(1)
                        val h = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Renders page 1 to [thumbnailFile]. Returns the absolute path or null on
     * failure. Throws on I/O problems; callers should run this off the main
     * thread.
     */
    fun generate(context: Context, uri: Uri, documentId: Long): String? {
        val dir = File(context.cacheDir, THUMB_DIR)
        if (!dir.exists()) dir.mkdirs()

        val file = thumbnailFile(context, documentId)
        val fd: ParcelFileDescriptor = try {
            context.contentResolver.openFileDescriptor(uri, "r") ?: return null
        } catch (_: Exception) {
            return null
        }

        fd.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (renderer.pageCount < 1) return null
                val page = renderer.openPage(0)
                val width = page.width
                val height = page.height
                val scale = THUMB_HEIGHT.toFloat() / height
                val bitmap = Bitmap.createBitmap(
                    (width * scale).toInt().coerceAtLeast(1),
                    THUMB_HEIGHT,
                    Bitmap.Config.ARGB_8888
                )
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()

                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
                }
                bitmap.recycle()
            }
        }
        return file.absolutePath
    }

    /**
     * Loads a cached thumbnail, scaled for the target width. Returns null if
     * the file does not exist or cannot be decoded.
     */
    fun load(path: String, targetWidth: Int): Bitmap? {
        memoryCache.get(path)?.let { return it }

        val file = File(path)
        if (!file.exists()) return null

        return try {
            BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }.let { bounds ->
                BitmapFactory.decodeFile(path, bounds)
                val scale = (bounds.outWidth.toFloat() / targetWidth.coerceAtLeast(1))
                val sample = (scale.toInt().coerceAtLeast(1)).let {
                    var s = 1
                    while (s < it) s *= 2
                    s
                }
                BitmapFactory.Options().apply { inSampleSize = sample }
            }.let { opts ->
                BitmapFactory.decodeFile(path, opts)
            }?.also {
                memoryCache.put(path, it)
            }
        } catch (_: Exception) {
            null
        }
    }
}
