package com.rajat.pdfviewer.util

import android.graphics.Bitmap
import java.util.*

class CommonUtils {

    companion object {

        const val MAX_CACHED_PDFS = 5

        /**
         * Supersampling factor applied when rendering PDF pages: every page bitmap
         * is rendered at this multiple of the view width so that pinch-zoom (which
         * only canvas-scales the already-rendered bitmap) stays crisp up to the
         * max zoom level instead of pixelating.
         */
        const val RENDER_SCALE = 2.0f

        object BitmapPool {
            // Byte-bounded pool. Counting objects instead of bytes is unsafe with
            // supersampled (2x) pages — a handful of large bitmaps would exceed the
            // nominal budget many times over.
            private const val MAX_POOL_BYTES = 16L * 1024 * 1024
            private val pool = LinkedList<Bitmap>()
            private var pooledBytes = 0L

            @Synchronized
            fun getBitmap(width: Int, height: Int, config: Bitmap.Config = Bitmap.Config.ARGB_8888): Bitmap {
                val iterator = pool.iterator()
                while (iterator.hasNext()) {
                    val bitmap = iterator.next()
                    if (!bitmap.isRecycled && bitmap.width == width && bitmap.height == height && bitmap.config == config) {
                        iterator.remove()
                        pooledBytes -= bitmap.byteCount
                        bitmap.eraseColor(0)
                        return bitmap
                    }
                }
                return Bitmap.createBitmap(width, height, config)
            }

            @Synchronized
            fun recycleBitmap(bitmap: Bitmap) {
                if (bitmap.isRecycled) return
                val bytes = bitmap.byteCount
                while (pooledBytes + bytes > MAX_POOL_BYTES && pool.isNotEmpty()) {
                    val victim = pool.removeFirst()
                    pooledBytes -= victim.byteCount
                    if (!victim.isRecycled) victim.recycle()
                }
                if (pooledBytes + bytes <= MAX_POOL_BYTES) {
                    pool.add(bitmap)
                    pooledBytes += bytes
                } else {
                    bitmap.recycle()
                }
            }
        }
    }
}
