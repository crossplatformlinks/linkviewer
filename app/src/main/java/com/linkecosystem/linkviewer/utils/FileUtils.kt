package com.linkecosystem.linkviewer.utils

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import java.io.File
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
     * Copies a content URI into the cache directory as a stable, readable file.
     * Returns the file, or null if the source could not be opened.
     */
    fun copyToCache(context: Context, uri: Uri, key: String): File? {
        val dir = File(context.cacheDir, "pdfs")
        if (!dir.exists()) dir.mkdirs()
        val out = File(dir, "$key.pdf")
        if (out.exists() && out.length() > 0) return out

        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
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
