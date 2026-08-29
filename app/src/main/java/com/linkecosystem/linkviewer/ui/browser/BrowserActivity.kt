package com.linkecosystem.linkviewer.ui.browser

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.linkecosystem.linkviewer.R
import com.linkecosystem.linkviewer.ads.Ads
import com.linkecosystem.linkviewer.databinding.ActivityBrowserBinding

class BrowserActivity : AppCompatActivity() {
    private lateinit var binding: ActivityBrowserBinding
    private lateinit var historyDb: BrowserHistoryDb
    private lateinit var bookmarkDb: BrowserBookmarkDb
    private lateinit var prefs: BrowserPrefs
    private var sessionAdsBlocked = 0
    private var sessionYtAdsBlocked = 0
    private lateinit var shortcutAdapter: ShortcutAdapter
    private lateinit var homeHistoryAdapter: HistoryAdapter

    companion object {
        const val EXTRA_URL = "extra_url"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBrowserBinding.inflate(layoutInflater)
        setContentView(binding.root)
        historyDb = BrowserHistoryDb(this)
        bookmarkDb = BrowserBookmarkDb(this)
        prefs = BrowserPrefs(this)

        // Sync AdBlocker flags with persisted prefs
        AdBlocker.isAdBlockEnabled      = prefs.blockAds
        AdBlocker.isYtAdBlockEnabled    = prefs.blockYtAds
        AdBlocker.isTrackerBlockEnabled = prefs.blockTrackers

        Ads.attach(binding.adBannerContainer.adBanner)
        updateStats()
        setupWebView()
        setupInteractions()
        setupHomeScreen()

        // If launched with a URL (e.g. from history), load it immediately
        intent?.getStringExtra(EXTRA_URL)?.let { url -> navigateTo(url) }
    }

    // ── Home screen ──────────────────────────────────────────────────────────

    private fun setupHomeScreen() {
        shortcutAdapter = ShortcutAdapter(
            onShortcutClick = { navigateTo(it.url) },
            onAddClick      = { /* TODO: add custom shortcut dialog */ }
        )
        binding.shortcutRecycler.apply {
            layoutManager = androidx.recyclerview.widget.GridLayoutManager(this@BrowserActivity, 4)
            adapter = shortcutAdapter
        }
        shortcutAdapter.submitList(ShortcutAdapter.DEFAULT_SHORTCUTS)

        homeHistoryAdapter = HistoryAdapter { entry -> navigateTo(entry.url) }
        binding.historyRecycler.apply {
            layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this@BrowserActivity)
            adapter = homeHistoryAdapter
        }
        refreshHomeHistory()
    }

    private fun refreshHomeHistory() {
        val entries = historyDb.getRecent(10)
        homeHistoryAdapter.submitList(entries)
    }

    // ── Navigation ───────────────────────────────────────────────────────────

    private fun navigateTo(url: String) {
        binding.webview.loadUrl(url)
        binding.webview.isVisible = true
        binding.homeLayout.isVisible = false
    }

    // ── WebView setup ────────────────────────────────────────────────────────

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        binding.webview.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled   = true
        }

        // ── Progress bar ─────────────────────────────────────────────────
        binding.webview.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                binding.pageProgress.progress = newProgress
                binding.pageProgress.isVisible = newProgress < 100
            }
        }

        // ── Page events, ad-blocking ──────────────────────────────────────
        binding.webview.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                binding.urlInput.setText(url)
                binding.pageProgress.isVisible = true
                updateNavButtons()
                updateBookmarkIcon(url)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                binding.pageProgress.isVisible = false
                url?.let {
                    historyDb.insert(it, view?.title ?: it)
                    updateBookmarkIcon(it)
                }
                updateNavButtons()
            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                request?.url?.toString()?.let { url ->
                    if (AdBlocker.isAdOrTracker(url)) {
                        val isYt = url.contains("youtube.com") || url.contains("googlevideo.com")
                        runOnUiThread {
                            if (isYt) {
                                sessionYtAdsBlocked++
                                prefs.ytAdsBlockedCount++
                            } else {
                                sessionAdsBlocked++
                                prefs.adsBlockedCount++
                            }
                            updateStats()
                        }
                        return WebResourceResponse("text/plain", "UTF-8", null)
                    }
                }
                return super.shouldInterceptRequest(view, request)
            }
        }

        // ── Download listener ─────────────────────────────────────────────
        binding.webview.setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setMimeType(mimeType)
                addRequestHeader("cookie", CookieManager.getInstance().getCookie(url))
                addRequestHeader("User-Agent", userAgent)
                setDescription("Downloading file…")
                setTitle(URLUtil.guessFileName(url, contentDisposition, mimeType))
                allowScanningByMediaScanner()
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS,
                    URLUtil.guessFileName(url, contentDisposition, mimeType)
                )
            }
            val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(request)
            Toast.makeText(this, "Download started", Toast.LENGTH_SHORT).show()
        })
    }

    // ── Interactions ─────────────────────────────────────────────────────────

    private fun setupInteractions() {
        binding.btnClose.setOnClickListener { finish() }

        binding.btnHome.setOnClickListener {
            binding.webview.isVisible = false
            binding.homeLayout.isVisible = true
            binding.urlInput.setText("")
            refreshHomeHistory()
        }

        binding.btnBack.setOnClickListener {
            if (binding.webview.canGoBack()) {
                binding.webview.goBack()
            } else if (binding.webview.isVisible) {
                binding.btnHome.performClick()
            }
        }

        binding.btnForward.setOnClickListener {
            if (binding.webview.canGoForward()) binding.webview.goForward()
        }

        binding.btnNavMenu.setOnClickListener { showBrowserMenu() }
        binding.btnMenu.setOnClickListener    { showBrowserMenu() }

        binding.urlInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_SEARCH) {
                var query = binding.urlInput.text.toString().trim()
                if (query.isNotEmpty()) {
                    if (!query.startsWith("http://") && !query.startsWith("https://")) {
                        query = if (query.contains(".") && !query.contains(" ")) {
                            "https://$query"
                        } else {
                            "https://www.google.com/search?q=$query"
                        }
                    }
                    navigateTo(query)
                    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                    imm.hideSoftInputFromWindow(binding.urlInput.windowToken, 0)
                }
                true
            } else false
        }

        // Bookmark star button (in address bar)
        binding.btnBookmark.setOnClickListener {
            val url   = binding.webview.url ?: return@setOnClickListener
            val title = binding.webview.title ?: url
            if (bookmarkDb.isBookmarked(url)) {
                bookmarkDb.remove(url)
                Toast.makeText(this, "Bookmark removed", Toast.LENGTH_SHORT).show()
            } else {
                bookmarkDb.add(url, title)
                Toast.makeText(this, "Bookmarked", Toast.LENGTH_SHORT).show()
            }
            updateBookmarkIcon(url)
        }
    }

    // ── Stats ─────────────────────────────────────────────────────────────────

    private fun updateStats() {
        binding.statAds.text  = prefs.adsBlockedCount.toString()
        binding.statYt.text   = prefs.ytAdsBlockedCount.toString()
        val timeSaved = (prefs.adsBlockedCount * 0.3 + prefs.ytAdsBlockedCount * 15.0)
        binding.statTime.text = when {
            timeSaved >= 3600 -> "%.1fh".format(timeSaved / 3600)
            timeSaved >= 60   -> "%.0fm".format(timeSaved / 60)
            else              -> "%.0fs".format(timeSaved)
        }
    }

    // ── Nav buttons visual state ──────────────────────────────────────────────

    private fun updateNavButtons() {
        val canBack    = binding.webview.isVisible && binding.webview.canGoBack()
        val canForward = binding.webview.isVisible && binding.webview.canGoForward()
        binding.btnBack.alpha    = if (canBack)    1f else 0.3f
        binding.btnForward.alpha = if (canForward) 1f else 0.3f
    }

    // ── Bookmark icon ─────────────────────────────────────────────────────────

    private fun updateBookmarkIcon(url: String?) {
        if (url == null || !binding.webview.isVisible) {
            binding.btnBookmark.isVisible = false
            return
        }
        binding.btnBookmark.isVisible = true
        val bookmarked = bookmarkDb.isBookmarked(url)
        binding.btnBookmark.setImageResource(
            if (bookmarked) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark
        )
        val tint = if (bookmarked) getColor(R.color.accent) else getColor(R.color.text_dim)
        binding.btnBookmark.setColorFilter(tint)
    }

    // ── Browser menu ──────────────────────────────────────────────────────────

    private fun showBrowserMenu() {
        val sheet = BrowserMenuBottomSheet()
        sheet.setListener(object : BrowserMenuBottomSheet.Listener {
            override fun onNewTab() {
                binding.webview.isVisible   = false
                binding.homeLayout.isVisible = true
                binding.urlInput.setText("")
                refreshHomeHistory()
            }
            override fun onBookmarks() {
                startActivity(Intent(this@BrowserActivity, BrowserBookmarksActivity::class.java))
            }
            override fun onHistory() {
                startActivity(Intent(this@BrowserActivity, BrowserHistoryActivity::class.java))
            }
            override fun onDownloads() {
                // Open system Downloads app
                try {
                    startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
                } catch (e: Exception) {
                    Toast.makeText(this@BrowserActivity, "Downloads app not available", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFindInPage() {
                binding.webview.showFindDialog("", true)
            }
            override fun onDesktopSite() {
                val ws = binding.webview.settings
                val isDesktop = ws.userAgentString.contains("X11")
                ws.userAgentString = if (isDesktop) "" else
                    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36"
                binding.webview.reload()
            }
            override fun onSettings() {
                startActivity(Intent(this@BrowserActivity, BrowserSettingsActivity::class.java))
            }
            override fun onNewPrivateTab() {
                binding.webview.clearCache(true)
                binding.webview.clearHistory()
                binding.webview.isVisible   = false
                binding.homeLayout.isVisible = true
                binding.urlInput.setText("")
            }
        })
        sheet.show(supportFragmentManager, BrowserMenuBottomSheet.TAG)
    }

    override fun onBackPressed() {
        if (binding.webview.isVisible && binding.webview.canGoBack()) {
            binding.webview.goBack()
        } else if (binding.webview.isVisible) {
            binding.btnHome.performClick()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }
}
