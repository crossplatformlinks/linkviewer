package com.linkecosystem.linkviewer.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Formatting helpers for the numeric/technical fields shown in JetBrains Mono
 * across the app (file sizes, page counts, timestamps).
 */
object Formatters {

    fun fileSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }

    /** Compact timestamp, e.g. "12:04" today, "Mon" this week, "Jan 5" otherwise. */
    fun relativeTimestamp(epochMillis: Long): String {
        if (epochMillis <= 0) return "—"
        val now = System.currentTimeMillis()
        val diff = now - epochMillis
        return when {
            diff < TimeUnit.MINUTES.toMillis(1) -> "Just now"
            diff < TimeUnit.HOURS.toMillis(1) ->
                "${TimeUnit.MINUTES.convert(diff, TimeUnit.MILLISECONDS)}m ago"
            diff < TimeUnit.DAYS.toMillis(1) ->
                "${TimeUnit.HOURS.convert(diff, TimeUnit.MILLISECONDS)}h ago"
            diff < TimeUnit.DAYS.toMillis(7) -> {
                val date = Date(epochMillis)
                SimpleDateFormat("EEE", Locale.getDefault()).format(date)
            }
            else -> {
                val date = Date(epochMillis)
                SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
            }
        }
    }

    fun pageCount(pageCount: Int): String =
        if (pageCount > 0) "$pageCount ${"pages"}" else "—"
}
