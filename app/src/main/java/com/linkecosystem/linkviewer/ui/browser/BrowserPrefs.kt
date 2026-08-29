package com.linkecosystem.linkviewer.ui.browser

import android.content.Context

class BrowserPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("browser_prefs", Context.MODE_PRIVATE)

    var blockAds: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_ADS, true)
        set(v) = prefs.edit().putBoolean(KEY_BLOCK_ADS, v).apply()

    var blockYtAds: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_YT_ADS, true)
        set(v) = prefs.edit().putBoolean(KEY_BLOCK_YT_ADS, v).apply()

    var blockTrackers: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_TRACKERS, true)
        set(v) = prefs.edit().putBoolean(KEY_BLOCK_TRACKERS, v).apply()

    var showFab: Boolean
        get() = prefs.getBoolean(KEY_SHOW_FAB, true)
        set(v) = prefs.edit().putBoolean(KEY_SHOW_FAB, v).apply()

    var fabCorner: String
        get() = prefs.getString(KEY_FAB_CORNER, CORNER_BOTTOM_RIGHT) ?: CORNER_BOTTOM_RIGHT
        set(v) = prefs.edit().putString(KEY_FAB_CORNER, v).apply()

    var askDownloadLocation: Boolean
        get() = prefs.getBoolean(KEY_ASK_DOWNLOAD, false)
        set(v) = prefs.edit().putBoolean(KEY_ASK_DOWNLOAD, v).apply()

    var adsBlockedCount: Int
        get() = prefs.getInt(KEY_ADS_BLOCKED, 0)
        set(v) = prefs.edit().putInt(KEY_ADS_BLOCKED, v).apply()

    var ytAdsBlockedCount: Int
        get() = prefs.getInt(KEY_YT_ADS_BLOCKED, 0)
        set(v) = prefs.edit().putInt(KEY_YT_ADS_BLOCKED, v).apply()

    companion object {
        private const val KEY_BLOCK_ADS = "block_ads"
        private const val KEY_BLOCK_YT_ADS = "block_yt_ads"
        private const val KEY_BLOCK_TRACKERS = "block_trackers"
        private const val KEY_SHOW_FAB = "show_fab"
        private const val KEY_FAB_CORNER = "fab_corner"
        private const val KEY_ASK_DOWNLOAD = "ask_download"
        private const val KEY_ADS_BLOCKED = "ads_blocked_count"
        private const val KEY_YT_ADS_BLOCKED = "yt_ads_blocked_count"

        const val CORNER_TOP_LEFT     = "top_left"
        const val CORNER_TOP_RIGHT    = "top_right"
        const val CORNER_BOTTOM_LEFT  = "bottom_left"
        const val CORNER_BOTTOM_RIGHT = "bottom_right"
    }
}
