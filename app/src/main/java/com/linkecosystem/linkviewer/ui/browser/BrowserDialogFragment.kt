package com.linkecosystem.linkviewer.ui.browser

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.*
import android.view.inputmethod.EditorInfo
import android.webkit.*
import android.widget.FrameLayout
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import com.linkecosystem.linkviewer.MainActivity
import com.linkecosystem.linkviewer.R
import com.linkecosystem.linkviewer.ads.Ads
import com.linkecosystem.linkviewer.databinding.FragmentBrowserDialogBinding
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class BrowserDialogFragment : DialogFragment() {

    private var _binding: FragmentBrowserDialogBinding? = null
    private val binding get() = _binding!!

    private lateinit var historyDb: BrowserHistoryDb
    private lateinit var bookmarkDb: BrowserBookmarkDb
    private lateinit var prefs: BrowserPrefs

    private var sessionAdsBlocked = 0
    private var sessionYtAdsBlocked = 0
    private lateinit var shortcutAdapter: ShortcutAdapter
    private lateinit var homeHistoryAdapter: HistoryAdapter
    private lateinit var tabAdapter: TabAdapter

    // Tab state
    private val tabs = mutableListOf<BrowserTab>()
    private var currentTabIndex = -1

    companion object {
        const val TAG = "BrowserDialogFragment"
        private const val EXTRA_URL = "extra_url"

        // Remember session size
        var sessionWidthPx = -1
        var sessionHeightPx = -1

        fun newInstance(url: String? = null): BrowserDialogFragment {
            return BrowserDialogFragment().apply {
                arguments = Bundle().apply {
                    if (url != null) putString(EXTRA_URL, url)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NO_TITLE, R.style.BrowserDialogTheme)
        
        historyDb = BrowserHistoryDb(requireContext())
        bookmarkDb = BrowserBookmarkDb(requireContext())
        prefs = BrowserPrefs(requireContext())
        
        AdBlocker.isAdBlockEnabled = prefs.blockAds
        AdBlocker.isYtAdBlockEnabled = prefs.blockYtAds
        AdBlocker.isTrackerBlockEnabled = prefs.blockTrackers
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBrowserDialogBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        Ads.attach(binding.adBannerContainer.adBanner)
        
        setupHomeScreen()
        setupInteractions()
        setupResizeHandle()

        if (tabs.isEmpty()) {
            addNewTab(arguments?.getString(EXTRA_URL), isPrivate = false)
        } else {
            showTab(currentTabIndex)
        }

        updateStats()
    }

    override fun onStart() {
        super.onStart()
        val window = dialog?.window ?: return
        
        val displayMetrics = resources.displayMetrics
        val screenW = displayMetrics.widthPixels
        val screenH = displayMetrics.heightPixels

        val w = if (sessionWidthPx > 0) sessionWidthPx else (screenW * 0.90).toInt()
        val h = if (sessionHeightPx > 0) sessionHeightPx else (screenH * 0.75).toInt()
        
        window.setLayout(w, h)
        window.setGravity(Gravity.CENTER)
    }

    // ── Resizing ─────────────────────────────────────────────────────────────
    @SuppressLint("ClickableViewAccessibility")
    private fun setupResizeHandle() {
        var isResizing = false
        var startX = 0f; var startY = 0f
        var startW = 0; var startH = 0

        val displayMetrics = resources.displayMetrics
        val minW = (displayMetrics.widthPixels * 0.40).toInt()
        val minH = (displayMetrics.heightPixels * 0.50).toInt()
        val maxW = (displayMetrics.widthPixels * 0.95).toInt()
        val maxH = (displayMetrics.heightPixels * 0.95).toInt()

        binding.resizeHandle.setOnTouchListener { _, event ->
            val window = dialog?.window ?: return@setOnTouchListener false
            
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    isResizing = true
                    startX = event.rawX
                    startY = event.rawY
                    startW = window.attributes.width
                    startH = window.attributes.height
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (isResizing) {
                        val dx = event.rawX - startX
                        val dy = event.rawY - startY
                        
                        // Handle resizing from bottom-right (center anchored means both sides grow)
                        // If dialog is centered, dx increases width by 2*dx.
                        val newW = (startW + dx * 2).toInt().coerceIn(minW, maxW)
                        val newH = (startH + dy * 2).toInt().coerceIn(minH, maxH)
                        
                        window.setLayout(newW, newH)
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (isResizing) {
                        sessionWidthPx = window.attributes.width
                        sessionHeightPx = window.attributes.height
                    }
                    isResizing = false
                    true
                }
                else -> false
            }
        }
    }

    fun restoreFromMinimize(url: String?) {
        dialog?.show()
        if (url != null) {
            addNewTab(url, false)
        }
    }

    private fun minimize() {
        val ma = activity as? com.linkecosystem.linkviewer.MainActivity
        ma?.onBrowserMinimized()
        dialog?.hide()
    }

    private fun closeBrowser() {
        dismissAllowingStateLoss()
        (activity as? MainActivity)?.onBrowserClosed()
    }

    // ── Home screen ──────────────────────────────────────────────────────────
    private fun setupHomeScreen() {
        shortcutAdapter = ShortcutAdapter(
            onShortcutClick = { navigateTo(it.url) },
            onAddClick = {}
        )
        binding.shortcutRecycler.layoutManager = androidx.recyclerview.widget.GridLayoutManager(requireContext(), 4)
        binding.shortcutRecycler.adapter = shortcutAdapter
        shortcutAdapter.submitList(ShortcutAdapter.DEFAULT_SHORTCUTS)

        homeHistoryAdapter = HistoryAdapter { entry -> navigateTo(entry.url) }
        binding.historyRecycler.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(requireContext())
        binding.historyRecycler.adapter = homeHistoryAdapter
        refreshHomeHistory()
    }

    private fun refreshHomeHistory() {
        val entries = historyDb.getRecent(10)
        homeHistoryAdapter.submitList(entries)
    }

    // ── Tab Management ───────────────────────────────────────────────────────
    private fun addNewTab(url: String?, isPrivate: Boolean) {
        val wv = WebView(requireContext())
        setupWebView(wv, isPrivate)
        
        val tab = BrowserTab(
            webView = wv,
            isPrivate = isPrivate,
            title = "New Tab",
            url = url ?: ""
        )
        tabs.add(tab)
        val index = tabs.size - 1
        showTab(index)
        
        if (url != null) {
            wv.loadUrl(url)
        }
        
        updateTabSwitcherUi()
    }

    private fun showTab(index: Int) {
        if (index < 0 || index >= tabs.size) return
        
        // Capture thumbnail of outgoing tab
        if (currentTabIndex >= 0 && currentTabIndex < tabs.size) {
            val oldWv = tabs[currentTabIndex].webView
            if (oldWv.width > 0 && oldWv.height > 0) {
                val bm = Bitmap.createBitmap(oldWv.width, oldWv.height, Bitmap.Config.ARGB_8888)
                oldWv.draw(Canvas(bm))
                tabs[currentTabIndex].thumbnail = bm
            }
        }
        
        currentTabIndex = index
        val tab = tabs[currentTabIndex]
        
        binding.contentArea.removeView(binding.webview)
        
        // Replace webview in layout (we reuse the id so bindings keep working if we were to look it up, 
        // but here we just manually insert it)
        val parent = binding.contentArea
        // Remove any existing webviews from parent
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            if (child is WebView) {
                parent.removeView(child)
            }
        }
        
        tab.webView.id = R.id.webview
        tab.webView.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, 
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        parent.addView(tab.webView, 1) // Add behind overlay but above scrollview
        
        if (tab.url.isEmpty()) {
            tab.webView.isVisible = false
            binding.homeLayout.isVisible = true
            binding.urlInput.setText("")
        } else {
            tab.webView.isVisible = true
            binding.homeLayout.isVisible = false
            binding.urlInput.setText(tab.url)
        }
        
        updateNavButtons()
        binding.tabCount.text = tabs.size.toString()
    }

    private fun closeTab(index: Int) {
        if (index < 0 || index >= tabs.size) return
        val tab = tabs.removeAt(index)
        tab.webView.destroy()
        
        if (tabs.isEmpty()) {
            closeBrowser()
            return
        }
        
        if (currentTabIndex == index) {
            currentTabIndex = max(0, currentTabIndex - 1)
            showTab(currentTabIndex)
        } else if (currentTabIndex > index) {
            currentTabIndex--
        }
        
        // Cleanup private data if last private tab closed
        if (tab.isPrivate && tabs.none { it.isPrivate }) {
            WebStorage.getInstance().deleteAllData()
        }
        
        updateTabSwitcherUi()
    }

    // ── Tab Switcher UI ──────────────────────────────────────────────────────
    private fun setupTabSwitcher() {
        tabAdapter = TabAdapter(
            tabs = tabs,
            currentIndex = currentTabIndex,
            onTabSelected = { idx ->
                binding.tabSwitcherOverlay.root.isVisible = false
                showTab(idx)
            },
            onTabClosed = { idx ->
                closeTab(idx)
            }
        )
        
        val overlayBinding = com.linkecosystem.linkviewer.databinding.OverlayTabSwitcherBinding.bind(binding.tabSwitcherOverlay.root)
        overlayBinding.tabsGrid.layoutManager = androidx.recyclerview.widget.GridLayoutManager(requireContext(), 2)
        overlayBinding.tabsGrid.adapter = tabAdapter
        
        overlayBinding.btnNewTab.setOnClickListener {
            binding.tabSwitcherOverlay.root.isVisible = false
            addNewTab(null, false)
        }
        
        overlayBinding.btnNewPrivateTab.setOnClickListener {
            binding.tabSwitcherOverlay.root.isVisible = false
            addNewTab(null, true)
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    private fun updateTabSwitcherUi() {
        if (::tabAdapter.isInitialized) {
            tabAdapter.notifyDataSetChanged()
        }
    }

    // ── WebView ──────────────────────────────────────────────────────────────
    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView(wv: WebView, isPrivate: Boolean) {
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = !isPrivate
            databaseEnabled = !isPrivate
        }

        if (isPrivate) {
            CookieManager.getInstance().setAcceptCookie(false)
        } else {
            CookieManager.getInstance().setAcceptCookie(true)
        }

        wv.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (currentTab()?.webView == view) {
                    binding.pageProgress.progress = newProgress
                    binding.pageProgress.isVisible = newProgress < 100
                }
            }
            override fun onReceivedTitle(view: WebView?, title: String?) {
                tabs.find { it.webView == view }?.title = title ?: "New Tab"
                if (binding.tabSwitcherOverlay.root.isVisible) updateTabSwitcherUi()
            }
        }

        wv.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val tab = tabs.find { it.webView == view } ?: return
                tab.url = url ?: ""
                
                if (currentTab() == tab) {
                    binding.urlInput.setText(url)
                    binding.pageProgress.isVisible = true
                    updateNavButtons()
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                val tab = tabs.find { it.webView == view } ?: return
                tab.url = url ?: ""
                
                if (currentTab() == tab) {
                    binding.pageProgress.isVisible = false
                    if (!isPrivate && url != null) {
                        historyDb.insert(url, view?.title ?: url)
                    }
                    updateNavButtons()
                }
            }

            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                request?.url?.toString()?.let { url ->
                    if (AdBlocker.isAdOrTracker(url)) {
                        val isYt = url.contains("youtube.com") || url.contains("googlevideo.com")
                        activity?.runOnUiThread {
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

        wv.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setMimeType(mimeType)
                addRequestHeader("cookie", CookieManager.getInstance().getCookie(url))
                addRequestHeader("User-Agent", userAgent)
                setDescription("Downloading file…")
                setTitle(URLUtil.guessFileName(url, contentDisposition, mimeType))
                allowScanningByMediaScanner()
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, URLUtil.guessFileName(url, contentDisposition, mimeType))
            }
            val dm = requireContext().getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(request)
            Toast.makeText(requireContext(), "Download started", Toast.LENGTH_SHORT).show()
        }
    }

    private fun currentTab(): BrowserTab? = if (currentTabIndex in tabs.indices) tabs[currentTabIndex] else null

    private fun currentWebView(): WebView? = currentTab()?.webView

    private fun navigateTo(url: String) {
        val tab = currentTab() ?: return
        tab.url = url
        tab.webView.loadUrl(url)
        tab.webView.isVisible = true
        binding.homeLayout.isVisible = false
    }

    // ── Interactions ─────────────────────────────────────────────────────────
    private fun setupInteractions() {
        binding.btnMinimize.setOnClickListener { minimize() }
        binding.btnClose.setOnClickListener { closeBrowser() }
        
        binding.btnHome.setOnClickListener {
            val tab = currentTab() ?: return@setOnClickListener
            tab.webView.isVisible = false
            binding.homeLayout.isVisible = true
            binding.urlInput.setText("")
            tab.url = ""
            refreshHomeHistory()
        }

        binding.btnBack.setOnClickListener {
            val wv = currentWebView()
            if (wv?.canGoBack() == true) {
                wv.goBack()
            } else if (wv?.isVisible == true) {
                binding.btnHome.performClick()
            }
        }

        binding.btnForward.setOnClickListener {
            val wv = currentWebView()
            if (wv?.canGoForward() == true) wv.goForward()
        }

        binding.btnMenu.setOnClickListener { showBrowserMenu() }
        binding.btnRefresh.setOnClickListener { currentWebView()?.reload() }

        binding.tabCount.setOnClickListener {
            if (!::tabAdapter.isInitialized) setupTabSwitcher()
            // Capture current tab thumb before showing
            if (currentTabIndex >= 0 && currentTabIndex < tabs.size) {
                val wv = tabs[currentTabIndex].webView
                if (wv.width > 0 && wv.height > 0) {
                    val bm = Bitmap.createBitmap(wv.width, wv.height, Bitmap.Config.ARGB_8888)
                    wv.draw(Canvas(bm))
                    tabs[currentTabIndex].thumbnail = bm
                }
            }
            updateTabSwitcherUi()
            binding.tabSwitcherOverlay.root.isVisible = true
        }

        binding.urlInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_SEARCH) {
                val raw = binding.urlInput.text.toString().trim()
                if (raw.isNotEmpty()) {
                    val url = when {
                        raw.startsWith("http://") || raw.startsWith("https://") -> raw
                        raw.contains(".") && !raw.contains(" ") -> "https://$raw"
                        else -> prefs.buildSearchUrl(raw)
                    }
                    navigateTo(url)
                    val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                    imm.hideSoftInputFromWindow(binding.urlInput.windowToken, 0)
                }
                true
            } else false
        }
    }

    private fun updateNavButtons() {
        val wv = currentWebView()
        val canBack = wv?.isVisible == true && wv.canGoBack()
        val canForward = wv?.isVisible == true && wv.canGoForward()
        binding.btnBack.alpha = if (canBack) 1f else 0.3f
        binding.btnForward.alpha = if (canForward) 1f else 0.3f
    }

    private fun updateStats() {
        binding.statAds.text = prefs.adsBlockedCount.toString()
        binding.statYt.text = prefs.ytAdsBlockedCount.toString()
        val timeSaved = (prefs.adsBlockedCount * 0.3 + prefs.ytAdsBlockedCount * 15.0)
        binding.statTime.text = when {
            timeSaved >= 3600 -> "%.1fh".format(timeSaved / 3600)
            timeSaved >= 60 -> "%.0fm".format(timeSaved / 60)
            else -> "%.0fs".format(timeSaved)
        }
    }

    private fun showBrowserMenu() {
        val sheet = BrowserMenuBottomSheet()
        sheet.setListener(object : BrowserMenuBottomSheet.Listener {
            override fun onNewTab() { addNewTab(null, false) }
            override fun onBookmarks() { startActivity(Intent(requireContext(), BrowserBookmarksActivity::class.java)) }
            override fun onHistory() { startActivity(Intent(requireContext(), BrowserHistoryActivity::class.java)) }
            override fun onDownloads() {
                try {
                    startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), "Downloads app not available", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFindInPage() { currentWebView()?.showFindDialog("", true) }
            override fun onDesktopSite() {
                val wv = currentWebView() ?: return
                val ws = wv.settings
                val isDesktop = ws.userAgentString.contains("X11")
                ws.userAgentString = if (isDesktop) "" else "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36"
                wv.reload()
            }
            override fun onSettings() { startActivity(Intent(requireContext(), BrowserSettingsActivity::class.java)) }
            override fun onNewPrivateTab() { addNewTab(null, true) }
        })
        sheet.show(childFragmentManager, BrowserMenuBottomSheet.TAG)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        // WebViews are not Parcelable and cannot survive process death.
        // If we let the FragmentManager save and restore this fragment, the
        // restored instance will have no tab state but a fresh View — leading
        // to crashes on relaunch. Dismiss before state is saved so the system
        // never tries to restore us.
        dismissAllowingStateLoss()
        super.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Destroy all WebViews to free renderer resources before nulling the binding.
        for (tab in tabs) {
            tab.webView.stopLoading()
            tab.webView.destroy()
        }
        tabs.clear()
        currentTabIndex = -1
        _binding = null
    }
}
