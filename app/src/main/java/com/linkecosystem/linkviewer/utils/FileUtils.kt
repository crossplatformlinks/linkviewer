package com.linkecosystem.linkviewer.utils

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Helpers for materializing content:// URIs into cache files (needed by the
 * PDF engine and PDFBox, which work from real files) and for querying names.
 */
object FileUtils {

    fun queryDisplayName(context: Context, uri: Uri): String? {
        if (uri.scheme == "file") return uri.lastPathSegment
        return context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (!c.moveToFirst()) return null
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) c.getString(idx) else uri.lastPathSegment
        } ?: uri.lastPathSegment
    }

    fun querySize(context: Context, uri: Uri): Long? {
        if (uri.scheme == "file") return File(uri.path.orEmpty()).length().takeIf { it >= 0 }
        return context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (!c.moveToFirst()) return null
            val idx = c.getColumnIndex(OpenableColumns.SIZE)
            if (idx >= 0 && !c.isNull(idx)) c.getLong(idx) else null
        }
    }

    /**
     * Copies a URI into the cache directory as a stable, readable file.
     * Handles both content:// and file:// URIs safely.
     * For file:// URIs, reads directly via FileInputStream to avoid
     * FileUriExposedException on Android 7+.
     * Returns the cached File, or null if the source could not be opened.
     */
    fun copyToCache(context: Context, uri: Uri, key: String): File? {
        // If the URI points to a real file we can already read directly — no need to copy.
        if (uri.scheme == "file") {
            val src = File(uri.path ?: return null)
            if (src.exists() && src.canRead()) return src
        }

        val dir = File(context.cacheDir, "pdfs")
        if (!dir.exists()) dir.mkdirs()
        val out = File(dir, "$key.pdf")
        if (out.exists() && out.length() > 0) return out

        return try {
            val inputStream = if (uri.scheme == "file") {
                FileInputStream(File(uri.path!!))
            } else {
                context.contentResolver.openInputStream(uri) ?: return null
            }
            inputStream.use { input ->
                FileOutputStream(out).use { output ->
                    input.copyTo(output)
                }
            }
            out
        } catch (_: Exception) {
            null
        }
    }
}
