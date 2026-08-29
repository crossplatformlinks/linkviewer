package com.linkecosystem.linkviewer.ui.browser

import android.net.Uri

object AdBlocker {
    // A tiny sample list for demonstration
    private val AD_HOSTS = setOf(
        "doubleclick.net",
        "googleadservices.com",
        "googlesyndication.com",
        "adservice.google.com",
        "amazon-adsystem.com",
        "adnxs.com",
        "adsrvr.org"
    )

    private val YT_AD_PATHS = setOf(
        "youtube.com/api/stats/ads",
        "youtube.com/get_video_info",
        "googlevideo.com/videoplayback"
    )

    private val TRACKER_HOSTS = setOf(
        "google-analytics.com",
        "connect.facebook.net",
        "pixel.facebook.com",
        "analytics.twitter.com"
    )

    var isAdBlockEnabled = true
    var isYtAdBlockEnabled = true
    var isTrackerBlockEnabled = true

    fun isAdOrTracker(url: String): Boolean {
        try {
            val uri = Uri.parse(url)
            val host = uri.host ?: return false

            if (isAdBlockEnabled && AD_HOSTS.any { host.contains(it) }) return true
            if (isYtAdBlockEnabled && YT_AD_PATHS.any { url.contains(it) }) return true
            if (isTrackerBlockEnabled && TRACKER_HOSTS.any { host.contains(it) }) return true
        } catch (e: Exception) {
            // Ignore parse errors
        }
        return false
    }
}
