package com.linkecosystem.linkviewer.ui.browser

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.linkecosystem.linkviewer.databinding.ActivityBrowserBinding
import com.linkecosystem.linkviewer.ads.Ads

class BrowserActivity : AppCompatActivity() {
    private lateinit var binding: ActivityBrowserBinding
    private lateinit var historyDb: BrowserHistoryDb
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
        prefs = BrowserPrefs(this)

        // Sync AdBlocker flags with persisted prefs
        AdBlocker.isAdBlockEnabled      = prefs.blockAds
        AdBlocker.isYtAdBlockEnabled    = prefs.blockYtAds
        AdBlocker.isTrackerBlockEnabled = prefs.blockTrackers

        Ads.attach(binding.adBannerContainer.adBanner)
        updateStats()
        setupWebView()
        setupInteractions()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        binding.webview.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
        }

        binding.webview.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                // TODO: Show progress bar
            }
        }

        binding.webview.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                binding.urlInput.setText(url)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                url?.let { historyDb.insert(it, view?.title ?: it) }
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
    }

    private fun setupInteractions() {
        binding.btnClose.setOnClickListener { finish() }

        binding.btnHome.setOnClickListener {
            binding.webview.isVisible = false
            binding.homeLayout.isVisible = true
            binding.urlInput.setText("")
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
        binding.btnMenu.setOnClickListener { showBrowserMenu() }

        binding.urlInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_SEARCH) {
                var query = binding.urlInput.text.toString().trim()
                if (query.isNotEmpty()) {
                    if (!query.startsWith("http://") && !query.startsWith("https://")) {
                        if (query.contains(".") && !query.contains(" ")) {
                            query = "https://$query"
                        } else {
                            query = "https://www.google.com/search?q=$query"
                        }
                    }
                    binding.webview.loadUrl(query)
                    binding.webview.isVisible = true
                    binding.homeLayout.isVisible = false
                    
                    // Hide keyboard
                    val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                    imm.hideSoftInputFromWindow(binding.urlInput.windowToken, 0)
                }
                true
            } else {
                false
            }
        }
    }
    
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

    private fun showBrowserMenu() {
        val sheet = BrowserMenuBottomSheet()
        sheet.setListener(object : BrowserMenuBottomSheet.Listener {
            override fun onNewTab() {
                binding.webview.isVisible = false
                binding.homeLayout.isVisible = true
                binding.urlInput.setText("")
            }
            override fun onBookmarks() { /* TODO */ }
            override fun onHistory()   { /* TODO */ }
            override fun onDownloads() { /* TODO */ }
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
                startActivity(android.content.Intent(this@BrowserActivity, BrowserSettingsActivity::class.java))
            }
            override fun onNewPrivateTab() {
                binding.webview.clearCache(true)
                binding.webview.clearHistory()
                binding.webview.isVisible = false
                binding.homeLayout.isVisible = true
                binding.urlInput.setText("")
            }
        })
        sheet.show(supportFragmentManager, BrowserMenuBottomSheet.TAG)
    }

    private fun updateNavButtons() {
        // Visual state for back/forward could be set here
    }

    override fun onBackPressed() {
        if (binding.webview.isVisible && binding.webview.canGoBack()) {
            binding.webview.goBack()
        } else if (binding.webview.isVisible) {
            binding.btnHome.performClick()
        } else {
            super.onBackPressed()
        }
    }
}
