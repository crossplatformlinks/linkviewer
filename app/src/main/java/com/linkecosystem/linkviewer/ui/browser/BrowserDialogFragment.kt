package com.linkecosystem.linkviewer.ui.browser

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Message
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.view.*
import android.view.inputmethod.EditorInfo
import android.webkit.*
import android.widget.FrameLayout
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import com.linkecosystem.linkviewer.MainActivity
import com.linkecosystem.linkviewer.R
import com.linkecosystem.linkviewer.databinding.FragmentBrowserDialogBinding
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

class BrowserDialogFragment : DialogFragment() {

    private var _binding: FragmentBrowserDialogBinding? = null
    private val binding get() = _binding!!

    private lateinit var historyDb: BrowserHistoryDb
    private lateinit var bookmarkDb: BrowserBookmarkDb
    private lateinit var downloadDb: BrowserDownloadDb
    private lateinit var printedPdfDb: BrowserPrintedPdfDb
    private lateinit var prefs: BrowserPrefs

    private lateinit var tabAdapter: TabAdapter

    // Tab state — these must survive hide/show cycles (minimize = hide, not destroy)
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

        historyDb     = BrowserHistoryDb(requireContext())
        bookmarkDb    = BrowserBookmarkDb(requireContext())
        downloadDb    = BrowserDownloadDb(requireContext())
        printedPdfDb  = BrowserPrintedPdfDb(requireContext())
        prefs         = BrowserPrefs(requireContext())

        AdBlocker.isAdBlockEnabled      = prefs.blockAds
        AdBlocker.isYtAdBlockEnabled    = prefs.blockYtAds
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

        setupHomeScreen()
        setupInteractions()
        setupMenuOverlay()
        setupResizeHandle()

        // Auto-hide destination_container when its back stack empties
        childFragmentManager.addOnBackStackChangedListener {
            if (childFragmentManager.backStackEntryCount == 0) {
                binding.destinationContainer.isVisible = false
            }
        }

        if (savedInstanceState != null) {
            val urls = savedInstanceState.getStringArrayList("tabUrls")
            val titles = savedInstanceState.getStringArrayList("tabTitles")
            val privates = savedInstanceState.getBooleanArray("tabPrivates")
            val current = savedInstanceState.getInt("currentTabIndex", -1)
            
            if (urls != null && titles != null && privates != null && current >= 0) {
                tabs.clear()
                for (i in urls.indices) {
                    val wv = WebView(requireContext())
                    setupWebView(wv, privates[i])
                    val tab = BrowserTab(webView = wv, isPrivate = privates[i], title = titles[i], url = urls[i])
                    tabs.add(tab)
                    if (urls[i].isNotEmpty()) wv.loadUrl(urls[i])
                }
                showTab(current)
            } else {
                addNewTab(arguments?.getString(EXTRA_URL), isPrivate = false)
            }
        } else if (tabs.isEmpty()) {
            addNewTab(arguments?.getString(EXTRA_URL), isPrivate = false)
        } else {
            showTab(currentTabIndex)
        }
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

    // ── Resize ────────────────────────────────────────────────────────────────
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
                    startX = event.rawX; startY = event.rawY
                    startW = window.attributes.width
                    startH = window.attributes.height
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (isResizing) {
                        val dx = event.rawX - startX
                        val dy = event.rawY - startY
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

    // ── Minimize / Close ─────────────────────────────────────────────────────
    //
    // IMPORTANT: minimize() must ONLY hide the dialog window — it must NOT
    // destroy the fragment, tabs, or WebViews. The fragment remains attached
    // and alive; only the window surface is hidden. Calling dismiss() or
    // dismissAllowingStateLoss() here would be wrong; only closeBrowser() does that.
    //
    fun restoreFromMinimize(url: String?) {
        dialog?.show()
        if (url != null) addNewTab(url, false)
    }

    private fun minimize() {
        val ma = activity as? MainActivity
        ma?.onBrowserMinimized()
        dialog?.hide()          // hides window only — fragment + tabs stay alive
    }

    private fun closeBrowser() {
        dismissAllowingStateLoss()
        (activity as? MainActivity)?.onBrowserClosed()
    }

    // ── Home screen ──────────────────────────────────────────────────────────
    private fun setupHomeScreen() {
        binding.urlInputHome.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_SEARCH) {
                val raw = binding.urlInputHome.text.toString().trim()
                if (raw.isNotEmpty()) {
                    val url = resolveUrl(raw)
                    navigateTo(url)
                    hideKeyboard(binding.urlInputHome)
                }
                true
            } else false
        }
    }

    private fun resolveUrl(raw: String) = when {
        raw.startsWith("http://") || raw.startsWith("https://") -> raw
        raw.contains(".") && !raw.contains(" ")                 -> "https://$raw"
        else                                                     -> prefs.buildSearchUrl(raw)
    }

    private fun hideKeyboard(v: View) {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.hideSoftInputFromWindow(v.windowToken, 0)
    }

    // ── Tab Management ───────────────────────────────────────────────────────
    private fun addNewTab(url: String?, isPrivate: Boolean) {
        val wv = WebView(requireContext())
        setupWebView(wv, isPrivate)

        val tab = BrowserTab(
            webView  = wv,
            isPrivate = isPrivate,
            title    = "New Tab",
            url      = url ?: ""
        )
        tabs.add(tab)
        showTab(tabs.size - 1)
        if (url != null) wv.loadUrl(url)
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

        val parent = binding.contentArea
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            if (child is WebView) parent.removeView(child)
        }

        tab.webView.id = R.id.webview
        tab.webView.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        (tab.webView.parent as? ViewGroup)?.removeView(tab.webView)
        parent.addView(tab.webView, 1) // behind overlays

        if (tab.url.isEmpty()) {
            tab.webView.isVisible   = false
            binding.homeLayout.isVisible = true
            binding.urlInput.setText("")
        } else {
            tab.webView.isVisible   = true
            binding.homeLayout.isVisible = false
            binding.urlInput.setText(tab.url)
        }

        updateNavButtons()
        updateBookmarkButton(tab.url.ifEmpty { null })
        binding.tabCount.text = tabs.size.toString()
    }

    private fun closeTab(index: Int) {
        if (index < 0 || index >= tabs.size) return
        val tab = tabs.removeAt(index)
        tab.webView.destroy()

        if (tabs.isEmpty()) { closeBrowser(); return }

        if (currentTabIndex == index) {
            currentTabIndex = max(0, currentTabIndex - 1)
            showTab(currentTabIndex)
        } else if (currentTabIndex > index) {
            currentTabIndex--
        }

        if (tab.isPrivate && tabs.none { it.isPrivate }) {
            WebStorage.getInstance().deleteAllData()
        }
        updateTabSwitcherUi()
    }

    // ── Tab Switcher UI ──────────────────────────────────────────────────────
    private fun setupTabSwitcher() {
        tabAdapter = TabAdapter(
            tabs         = tabs,
            currentIndex = currentTabIndex,
            onTabSelected = { idx ->
                binding.tabSwitcherOverlay.root.isVisible = false
                showTab(idx)
            },
            onTabClosed = { idx -> closeTab(idx) }
        )

        val overlayBinding = com.linkecosystem.linkviewer.databinding.OverlayTabSwitcherBinding
            .bind(binding.tabSwitcherOverlay.root)
        overlayBinding.tabsGrid.layoutManager =
            androidx.recyclerview.widget.GridLayoutManager(requireContext(), 2)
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
        if (::tabAdapter.isInitialized) tabAdapter.notifyDataSetChanged()
    }

    // ── WebView ──────────────────────────────────────────────────────────────
    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView(wv: WebView, isPrivate: Boolean) {
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = !isPrivate
            databaseEnabled   = !isPrivate
            // Required for window.open() / target="_blank" support
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = true
        }

        CookieManager.getInstance().setAcceptCookie(!isPrivate)

        // ── ChromeClient (progress, title, new windows) ───────────────────
        wv.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (currentTab()?.webView == view) {
                    binding.pageProgress.progress  = newProgress
                    binding.pageProgress.isVisible = newProgress < 100
                }
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                tabs.find { it.webView == view }?.title = title ?: "New Tab"
                if (binding.tabSwitcherOverlay.root.isVisible) updateTabSwitcherUi()
            }

            // ── Fix #2: handle window.open() / target="_blank" ────────────
            override fun onCreateWindow(
                view: WebView?, isDialog: Boolean, isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                val newWv = WebView(requireContext())
                setupWebView(newWv, isPrivate)
                val tab = BrowserTab(webView = newWv, isPrivate = isPrivate, title = "New Tab", url = "")
                tabs.add(tab)
                updateTabSwitcherUi()
                binding.tabCount.text = tabs.size.toString()

                // Wire up the new window transport
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                transport.webView = newWv
                resultMsg.sendToTarget()

                // Switch to the new tab immediately
                showTab(tabs.size - 1)
                return true
            }

            override fun onCloseWindow(window: WebView?) {
                val idx = tabs.indexOfFirst { it.webView == window }
                if (idx >= 0) closeTab(idx)
            }
        }

        // ── WebViewClient (page events, ad-blocking) ──────────────────────
        wv.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val tab = tabs.find { it.webView == view } ?: return
                tab.url = url ?: ""
                if (currentTab() == tab) {
                    binding.urlInput.setText(url)
                    binding.pageProgress.isVisible = true
                    tab.webView.isVisible = true
                    binding.homeLayout.isVisible = false
                    updateNavButtons()
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                val tab = tabs.find { it.webView == view } ?: return
                tab.url = url ?: ""
                if (currentTab() == tab) {
                    binding.pageProgress.isVisible = false
                    if (!isPrivate && url != null) historyDb.insert(url, view?.title ?: url)
                    updateNavButtons()
                    updateBookmarkButton(url)
                }
            }

            override fun shouldInterceptRequest(
                view: WebView?, request: WebResourceRequest?
            ): WebResourceResponse? {
                request?.url?.toString()?.let { url ->
                    if (AdBlocker.isAdOrTracker(url)) {
                        val isYt = url.contains("youtube.com") || url.contains("googlevideo.com")
                        activity?.runOnUiThread {
                            if (isYt) prefs.ytAdsBlockedCount++ else prefs.adsBlockedCount++
                        }
                        return WebResourceResponse("text/plain", "UTF-8", null)
                    }
                }
                return super.shouldInterceptRequest(view, request)
            }
        }

        // ── Fix #3: Long-press context menu for links ─────────────────────
        wv.setOnLongClickListener {
            val result = wv.hitTestResult
            val linkUrl = result.extra
            if (!linkUrl.isNullOrBlank() &&
                result.type in listOf(
                    WebView.HitTestResult.SRC_ANCHOR_TYPE,
                    WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE,
                    WebView.HitTestResult.IMAGE_TYPE
                )
            ) {
                showLinkContextMenu(linkUrl)
                true
            } else false
        }

        // ── Fix #4: Capture downloads in-app ─────────────────────────────
        wv.setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
            val filename = URLUtil.guessFileName(url, contentDisposition, mimeType)
            // Insert a pending record immediately so the user sees it appear
            val rowId = downloadDb.insert(url, filename, contentLength, "downloading")
            Toast.makeText(requireContext(), "Downloading $filename…", Toast.LENGTH_SHORT).show()

            // Download on a background thread to the app's own external files dir
            val ctx = requireContext().applicationContext
            Thread {
                val destDir = File(ctx.getExternalFilesDir(null), "downloads")
                destDir.mkdirs()
                val destFile = File(destDir, filename)
                var downloadedBytes = 0L
                try {
                    val conn = URL(url).openConnection() as HttpURLConnection
                    conn.setRequestProperty("User-Agent", userAgent)
                    conn.setRequestProperty("Cookie", CookieManager.getInstance().getCookie(url))
                    conn.connect()

                    FileOutputStream(destFile).use { out ->
                        conn.inputStream.use { inp ->
                            val buf = ByteArray(8192)
                            var n: Int
                            while (inp.read(buf).also { n = it } != -1) {
                                out.write(buf, 0, n)
                                downloadedBytes += n
                            }
                        }
                    }
                    downloadDb.updateStatus(rowId, "completed", downloadedBytes)
                    activity?.runOnUiThread {
                        Toast.makeText(ctx, "Downloaded: $filename", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    downloadDb.updateStatus(rowId, "failed", downloadedBytes)
                    activity?.runOnUiThread {
                        Toast.makeText(ctx, "Download failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }.start()
        }
    }

    private fun currentTab(): BrowserTab? =
        if (currentTabIndex in tabs.indices) tabs[currentTabIndex] else null

    private fun currentWebView(): WebView? = currentTab()?.webView

    private fun navigateTo(url: String) {
        val tab = currentTab() ?: return
        tab.url = url
        tab.webView.loadUrl(url)
        tab.webView.isVisible   = true
        binding.homeLayout.isVisible = false
    }

    // Public for use from child fragments (history / bookmarks clicking an entry)
    fun navigateToFromDestination(url: String) {
        hideDestination()
        navigateTo(url)
    }

    // ── Fix #3: Link long-press context menu ─────────────────────────────────
    private fun showLinkContextMenu(url: String) {
        val items = arrayOf("Open in New Tab", "Copy Link")
        android.app.AlertDialog.Builder(requireContext())
            .setItems(items) { _, which ->
                when (which) {
                    0 -> addNewTab(url, isPrivate = currentTab()?.isPrivate == true)
                    1 -> {
                        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Link", url))
                        Toast.makeText(requireContext(), "Link copied", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    // ── Interactions ─────────────────────────────────────────────────────────
    private fun setupInteractions() {
        binding.btnMinimize.setOnClickListener { minimize() }
        binding.btnClose.setOnClickListener { closeBrowser() }

        binding.btnHome.setOnClickListener {
            val tab = currentTab() ?: return@setOnClickListener
            tab.webView.isVisible   = false
            binding.homeLayout.isVisible = true
            binding.urlInput.setText("")
            tab.url = ""
        }

        binding.btnBack.setOnClickListener {
            // If a destination (history/bookmarks/etc) is showing, go back there first
            if (binding.destinationContainer.isVisible) {
                childFragmentManager.popBackStack()
                if (childFragmentManager.backStackEntryCount <= 1) hideDestination()
                return@setOnClickListener
            }
            val wv = currentWebView()
            if (wv?.canGoBack() == true) wv.goBack()
            else if (wv?.isVisible == true) binding.btnHome.performClick()
        }

        binding.btnForward.setOnClickListener {
            val wv = currentWebView()
            if (wv?.canGoForward() == true) wv.goForward()
        }

        // Fix #5: menu and downloads stay inside the modal
        binding.btnMenu.setOnClickListener { showMenuOverlay() }
        binding.btnNavMenu.setOnClickListener { showMenuOverlay() }
        binding.btnRefresh.setOnClickListener { currentWebView()?.reload() }

        // Fix #4 + #5: downloads button opens in-app downloads screen
        binding.btnDownloads.setOnClickListener { showDestination(BrowserDownloadsFragment()) }

        binding.tabCount.setOnClickListener {
            if (!::tabAdapter.isInitialized) setupTabSwitcher()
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
                    navigateTo(resolveUrl(raw))
                    hideKeyboard(binding.urlInput)
                }
                true
            } else false
        }

        // ── Bookmark button in address bar ────────────────────────────────
        binding.btnBookmark.setOnClickListener {
            val url   = currentWebView()?.url ?: return@setOnClickListener
            val title = currentWebView()?.title ?: url
            if (bookmarkDb.isBookmarked(url)) {
                bookmarkDb.remove(url)
                Toast.makeText(requireContext(), "Bookmark removed", Toast.LENGTH_SHORT).show()
            } else {
                bookmarkDb.add(url, title)
                Toast.makeText(requireContext(), "Bookmarked!", Toast.LENGTH_SHORT).show()
            }
            updateBookmarkButton(url)
        }
    }

    private fun updateBookmarkButton(url: String?) {
        if (url.isNullOrEmpty() || currentWebView()?.isVisible != true) {
            binding.btnBookmark.isVisible = false
            return
        }
        binding.btnBookmark.isVisible = true
        val bookmarked = bookmarkDb.isBookmarked(url)
        binding.btnBookmark.setImageResource(
            if (bookmarked) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark
        )
        val tint = if (bookmarked) requireContext().getColor(R.color.accent)
                   else            requireContext().getColor(R.color.text_dim)
        binding.btnBookmark.setColorFilter(tint)
    }

    private fun printCurrentPage() {
        val wv    = currentWebView() ?: return
        val title = wv.title?.replace(Regex("[^a-zA-Z0-9_\\- ]"), "") ?: "page"
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val filename  = "${title}_$stamp.pdf"
        val destDir   = File(requireContext().getExternalFilesDir(null), "printed_pdfs")
        destDir.mkdirs()
        val destFile  = File(destDir, filename)
        val pageUrl   = wv.url ?: ""

        val printAdapter = wv.createPrintDocumentAdapter(title)

        // Intercept onWrite to capture the bytes to our own file
        val intercepted = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                printAdapter.onLayout(oldAttributes, newAttributes, cancellationSignal, callback, extras)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    ParcelFileDescriptor.open(destFile, ParcelFileDescriptor.MODE_READ_WRITE or
                            ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_TRUNCATE)
                        .use { pfd ->
                            printAdapter.onWrite(pages, pfd, cancellationSignal,
                                object : WriteResultCallback() {
                                    override fun onWriteFinished(writtenPages: Array<out PageRange>) {
                                        printedPdfDb.insert(pageUrl, filename)
                                        activity?.runOnUiThread {
                                            Toast.makeText(
                                                requireContext(),
                                                "Saved: $filename",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        callback.onWriteFinished(writtenPages)
                                    }
                                    override fun onWriteFailed(error: CharSequence?) {
                                        callback.onWriteFailed(error)
                                    }
                                })
                        }
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }

        val pm = requireContext().getSystemService(Context.PRINT_SERVICE) as PrintManager
        pm.print(title, intercepted, PrintAttributes.Builder().build())
    }

    private fun updateNavButtons() {
        val wv = currentWebView()
        val canBack    = wv?.isVisible == true && wv.canGoBack()
        val canForward = wv?.isVisible == true && wv.canGoForward()
        binding.btnBack.alpha    = if (canBack) 1f else 0.3f
        binding.btnForward.alpha = if (canForward) 1f else 0.3f
    }

    // ── Fix #5: In-modal menu overlay ────────────────────────────────────────
    private fun setupMenuOverlay() {
        val menu = binding.menuOverlay
        menu.menuScrim.setOnClickListener { hideMenuOverlay() }

        menu.itemNewTab.setOnClickListener {
            hideMenuOverlay()
            addNewTab(null, false)
        }
        menu.itemBookmarks.setOnClickListener {
            hideMenuOverlay()
            showDestination(BrowserBookmarksFragment())
        }
        menu.itemHistory.setOnClickListener {
            hideMenuOverlay()
            showDestination(BrowserHistoryFragment())
        }
        menu.itemDownloads.setOnClickListener {
            hideMenuOverlay()
            showDestination(BrowserDownloadsFragment())
        }
        menu.itemFindInPage.setOnClickListener {
            hideMenuOverlay()
            currentWebView()?.showFindDialog("", true)
        }
        menu.itemDesktopSite.setOnClickListener {
            hideMenuOverlay()
            val wv = currentWebView() ?: return@setOnClickListener
            val ws = wv.settings
            val isDesktop = ws.userAgentString.contains("X11")
            ws.userAgentString = if (isDesktop) "" else
                "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36"
            wv.reload()
        }
        menu.itemSettings.setOnClickListener {
            hideMenuOverlay()
            showDestination(BrowserSettingsFragment())
        }
        menu.itemPrintPdf.setOnClickListener {
            hideMenuOverlay()
            printCurrentPage()
        }
        menu.itemPrivateTab.setOnClickListener {
            hideMenuOverlay()
            addNewTab(null, true)
        }
    }

    private fun showMenuOverlay() {
        binding.menuOverlay.root.isVisible = true
    }

    private fun hideMenuOverlay() {
        binding.menuOverlay.root.isVisible = false
    }

    // ── Fix #5: Destination fragment container (inside modal) ─────────────────
    private fun showDestination(fragment: androidx.fragment.app.Fragment) {
        binding.destinationContainer.isVisible = true
        childFragmentManager.beginTransaction()
            .replace(R.id.destination_container, fragment)
            .addToBackStack(null)
            .commit()
    }

    private fun hideDestination() {
        binding.destinationContainer.isVisible = false
        // Pop any back-stack entries
        repeat(childFragmentManager.backStackEntryCount) {
            childFragmentManager.popBackStackImmediate()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        // Intentionally do NOT call dismissAllowingStateLoss() here.
        // That was the regression: it destroyed the fragment on rotation / background.
        // WebViews cannot be saved in a Bundle; we simply don't persist them,
        // and MainActivity.onSaveInstanceState handles dismissal when the process
        // is truly going away (not on a simple hide/minimize).
        super.onSaveInstanceState(outState)
        
        val tabUrls = ArrayList(tabs.map { it.url })
        val tabTitles = ArrayList(tabs.map { it.title })
        val tabPrivates = BooleanArray(tabs.size) { tabs[it].isPrivate }
        outState.putStringArrayList("tabUrls", tabUrls)
        outState.putStringArrayList("tabTitles", tabTitles)
        outState.putBooleanArray("tabPrivates", tabPrivates)
        outState.putInt("currentTabIndex", currentTabIndex)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Only actually destroy WebViews when the fragment is being fully removed
        // (i.e. closeBrowser() was called). On hide (minimize), onDestroyView is
        // NOT called — the view stays alive. We destroy tabs here only when we
        // know the fragment is finishing.
        if (isRemoving) {
            for (tab in tabs) {
                tab.webView.stopLoading()
                tab.webView.destroy()
            }
            tabs.clear()
            currentTabIndex = -1
        }
        _binding = null
    }
}
