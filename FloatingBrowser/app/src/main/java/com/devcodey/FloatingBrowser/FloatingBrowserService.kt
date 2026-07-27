package com.floatingbrowser

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.*
import android.webkit.*
import android.widget.*
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.floatingbrowser.database.AppDatabase
import com.floatingbrowser.database.HistoryEntity
import com.floatingbrowser.model.Tab
import kotlinx.coroutines.launch

class FloatingBrowserService : LifecycleService() {

    private lateinit var windowManager: WindowManager
    private var floatingView: View? = null
    private var params: WindowManager.LayoutParams? = null

    private lateinit var tabManager: TabManager
    private lateinit var bookmarkManager: BookmarkManager
    private lateinit var passwordManager: PasswordManager
    private lateinit var adBlocker: AdBlocker
    private lateinit var downloadHandler: DownloadHandler
    private lateinit var themeManager: ThemeManager
    private lateinit var smartSearch: SmartSearch
    private lateinit var aiSummarizer: AiSummarizer

    private var webViewContainer: FrameLayout? = null
    private var tabContainer: LinearLayout? = null
    private var etUrl: EditText? = null
    private var progressBar: ProgressBar? = null
    private var btnBookmark: ImageButton? = null

    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f
    private var initialWidth = 0
    private var initialHeight = 0
    private var isMinimized = false
    private var isIncognito = false
    private var currentWebView: WebView? = null

    private var shakeDetector: ShakeDetector? = null
    private var mediaSessionHelper: MediaSessionHelper? = null

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }

    override fun onCreate() {
        super.onCreate()
        initManagers()
        startForegroundService()
        createFloatingWindow()
        setupShakeDetector()
    }

    private fun initManagers() {
        tabManager = TabManager()
        bookmarkManager = BookmarkManager(this)
        passwordManager = PasswordManager(this)
        adBlocker = AdBlocker()
        downloadHandler = DownloadHandler(this)
        themeManager = ThemeManager(this)
        smartSearch = SmartSearch(this)
        aiSummarizer = AiSummarizer()

        tabManager.setOnTabChangedListener { tabs, activeId ->
            updateTabBar(tabs, activeId)
        }
    }

    private fun startForegroundService() {
        val channelId = "floating_browser_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                getString(R.string.notification_title),
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setSmallIcon(android.R.drawable.ic_menu_browser)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        startForeground(1, notification)
    }

    private fun createFloatingWindow() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        floatingView = LayoutInflater.from(this).inflate(R.layout.floating_browser, null)
        setupViews()

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            resources.getDimensionPixelSize(R.dimen.floating_width),
            resources.getDimensionPixelSize(R.dimen.floating_height),
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 50
            y = 100
        }

        windowManager.addView(floatingView, params)
        createNewTab("https://www.google.com")
        applyTheme()
    }

    private fun setupViews() {
        webViewContainer = floatingView?.findViewById(R.id.webViewContainer)
        tabContainer = floatingView?.findViewById(R.id.tabContainer)
        etUrl = floatingView?.findViewById(R.id.etUrl)
        progressBar = floatingView?.findViewById(R.id.progressBar)
        btnBookmark = floatingView?.findViewById(R.id.btnBookmark)

        floatingView?.findViewById<View>(R.id.titleBar)?.setOnTouchListener { _, event ->
            handleDrag(event)
        }

        floatingView?.findViewById<View>(R.id.resizeHandle)?.setOnTouchListener { _, event ->
            handleResize(event)
        }

        floatingView?.findViewById<ImageButton>(R.id.btnBack)?.setOnClickListener {
            currentWebView?.goBack()
        }
        floatingView?.findViewById<ImageButton>(R.id.btnForward)?.setOnClickListener {
            currentWebView?.goForward()
        }
        floatingView?.findViewById<ImageButton>(R.id.btnRefresh)?.setOnClickListener {
            currentWebView?.reload()
        }
        floatingView?.findViewById<ImageButton>(R.id.btnHome)?.setOnClickListener {
            currentWebView?.loadUrl("https://www.google.com")
        }

        floatingView?.findViewById<ImageButton>(R.id.btnGo)?.setOnClickListener {
            navigateToUrl()
        }

        etUrl?.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_GO) {
                navigateToUrl()
                true
            } else false
        }

        setupSearchSuggestions()

        btnBookmark?.setOnClickListener {
            toggleBookmark()
        }

        floatingView?.findViewById<ImageButton>(R.id.btnMenu)?.setOnClickListener {
            showBrowserMenu()
        }

        floatingView?.findViewById<ImageView>(R.id.btnMinimize)?.setOnClickListener {
            toggleMinimize()
        }
        floatingView?.findViewById<ImageView>(R.id.btnClose)?.setOnClickListener {
            stopSelf()
        }

        floatingView?.findViewById<SeekBar>(R.id.sbOpacity)?.apply {
            progress = (themeManager.windowOpacity * 100).toInt()
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val alpha = progress / 100f
                    floatingView?.alpha = alpha
                    themeManager.windowOpacity = alpha
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }

        floatingView?.findViewById<ImageButton>(R.id.btnNewTab)?.setOnClickListener {
            createNewTab()
        }

        floatingView?.findViewById<ImageButton>(R.id.btnFind)?.setOnClickListener {
            showFindDialog()
        }

        floatingView?.findViewById<ImageButton>(R.id.btnSummarize)?.setOnClickListener {
            summarizePage()
        }

        floatingView?.findViewById<ImageButton>(R.id.btnIncognito)?.setOnClickListener {
            toggleIncognito()
        }
    }

    private fun createNewTab(url: String = "https://www.google.com") {
        val webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setupWebView(this)
        }

        val tab = tabManager.createTab(url)
        tab.webView = webView
        webViewContainer?.addView(webView)
        webView.loadUrl(url)

        switchToTab(tab.id)
    }

    private fun switchToTab(tabId: String) {
        tabManager.switchToTab(tabId)
        val tab = tabManager.getActiveTab() ?: return

        for (i in 0 until (webViewContainer?.childCount ?: 0)) {
            webViewContainer?.getChildAt(i)?.visibility = View.GONE
        }

        tab.webView?.visibility = View.VISIBLE
        currentWebView = tab.webView

        etUrl?.setText(tab.url)

        lifecycleScope.launch {
            val isBookmarked = bookmarkManager.isBookmarked(tab.url)
            btnBookmark?.setImageResource(
                if (isBookmarked) R.drawable.ic_bookmark_filled
                else R.drawable.ic_bookmark_outline
            )
        }

        mediaSessionHelper?.release()
        tab.webView?.let {
            mediaSessionHelper = MediaSessionHelper(this, it)
        }
    }

    private fun closeTab(tabId: String) {
        val tab = tabManager.getTab(tabId)
        webViewContainer?.removeView(tab?.webView)
        tabManager.closeTab(tabId)

        if (tabManager.getTabCount() == 0) {
            createNewTab()
        }
    }

    private fun setupWebView(webView: WebView) {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            cacheMode = if (isIncognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            loadWithOverviewMode = true
            useWideViewPort = true
            allowFileAccess = true
            databaseEnabled = true
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                view?.loadUrl(request?.url.toString())
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                super.onPageStarted(view, url, favicon)
                progressBar?.visibility = View.VISIBLE
                progressBar?.progress = 0
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                progressBar?.visibility = View.GONE
                etUrl?.setText(url)

                tabManager.getActiveTab()?.let { tab ->
                    tab.url = url ?: ""
                    tab.title = view?.title ?: "Untitled"
                    tab.favicon = favicon
                    tabManager.updateTab(tab.id) {}
                }

                url?.let {
                    lifecycleScope.launch {
                        AppDatabase.getInstance(this@FloatingBrowserService)
                            .historyDao()
                            .insert(HistoryEntity(url = it, title = view?.title ?: ""))
                    }
                }

                if (themeManager.isDarkMode) {
                    injectDarkModeCss(webView)
                }

                injectPasswordAutofill(webView, url)
                injectVideoDetector(webView)
            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                return if (adBlocker.shouldBlock(request)) {
                    adBlocker.createEmptyResponse()
                } else super.shouldInterceptRequest(view, request)
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar?.progress = newProgress
            }

            override fun onReceivedIcon(view: WebView?, icon: android.graphics.Bitmap?) {
                tabManager.getActiveTab()?.let { tab ->
                    tab.favicon = icon
                    tabManager.updateTab(tab.id) {}
                }
            }
        }

        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            downloadHandler.handleDownload(url, userAgent, contentDisposition, mimeType)
        }

        val gestureController = GestureController(
            this,
            webView,
            onSwipeLeft = { webView.goForward() },
            onSwipeRight = { webView.goBack() },
            onDoubleTap = {
                webView.evaluateJavascript(
                    "document.body.style.zoom = document.body.style.zoom == '1.5' ? '1' : '1.5'",
                    null
                )
            },
            onLongPress = {}
        )
        webView.setOnTouchListener(gestureController)
    }

    private fun handleDrag(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                initialX = params?.x ?: 0
                initialY = params?.y ?: 0
                initialTouchX = event.rawX
                initialTouchY = event.rawY
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val newX = initialX + (event.rawX - initialTouchX).toInt()
                val newY = initialY + (event.rawY - initialTouchY).toInt()
                params?.x = newX
                params?.y = newY
                updateWindowLayout()
                return true
            }
            MotionEvent.ACTION_UP -> {
                snapToEdge()
                return true
            }
        }
        return false
    }

    private fun handleResize(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                initialWidth = params?.width ?: resources.getDimensionPixelSize(R.dimen.floating_width)
                initialHeight = params?.height ?: resources.getDimensionPixelSize(R.dimen.floating_height)
                initialTouchX = event.rawX
                initialTouchY = event.rawY
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val newWidth = initialWidth + (event.rawX - initialTouchX).toInt()
                val newHeight = initialHeight + (event.rawY - initialTouchY).toInt()
                params?.width = newWidth.coerceIn(
                    resources.getDimensionPixelSize(R.dimen.floating_min_width),
                    resources.getDimensionPixelSize(R.dimen.floating_max_width)
                )
                params?.height = newHeight.coerceIn(
                    resources.getDimensionPixelSize(R.dimen.floating_min_height),
                    resources.getDimensionPixelSize(R.dimen.floating_max_height)
                )
                updateWindowLayout()
                return true
            }
        }
        return false
    }

    private fun snapToEdge() {
        val metrics = resources.displayMetrics
        val screenWidth = metrics.widthPixels
        val screenHeight = metrics.heightPixels
        val snapThreshold = resources.getDimensionPixelSize(R.dimen.snap_threshold)

        params?.x = when {
            (params?.x ?: 0) < snapThreshold -> 0
            (params?.x ?: 0) > screenWidth - snapThreshold - (params?.width ?: 0) ->
                screenWidth - (params?.width ?: 0)
            else -> params?.x ?: 0
        }

        params?.y = when {
            (params?.y ?: 0) < snapThreshold -> 0
            (params?.y ?: 0) > screenHeight - snapThreshold - (params?.height ?: 0) ->
                screenHeight - (params?.height ?: 0)
            else -> params?.y ?: 0
        }

        updateWindowLayout()
    }

    private fun updateWindowLayout() {
        if (floatingView != null && params != null) {
            try {
                windowManager.updateViewLayout(floatingView, params)
            } catch (_: Exception) {
            }
        }
    }

    private fun toggleMinimize() {
        isMinimized = !isMinimized
        val contentView = floatingView?.findViewById<View>(R.id.contentContainer)

        if (isMinimized) {
            contentView?.visibility = View.GONE
            params?.height = WindowManager.LayoutParams.WRAP_CONTENT
            params?.width = 400
        } else {
            contentView?.visibility = View.VISIBLE
            params?.height = resources.getDimensionPixelSize(R.dimen.floating_height)
            params?.width = resources.getDimensionPixelSize(R.dimen.floating_width)
        }
        updateWindowLayout()
    }

    private fun navigateToUrl() {
        var url = etUrl?.text.toString()
        if (url.isBlank()) return

        if (!url.startsWith("http")) {
            url = if (url.contains(".") && !url.contains(" ")) {
                "https://$url"
            } else {
                "https://www.google.com/search?q=${android.net.Uri.encode(url)}"
            }
        }
        currentWebView?.loadUrl(url)
    }

    private fun setupSearchSuggestions() {
        val suggestionList = floatingView?.findViewById<ListView>(R.id.suggestionList)
        val suggestionAdapter = ArrayAdapter<String>(this, android.R.layout.simple_list_item_1)
        suggestionList?.adapter = suggestionAdapter

        etUrl?.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: android.text.Editable?) {
                val query = s.toString()
                if (query.length > resources.getInteger(R.integer.suggestion_min_chars)) {
                    lifecycleScope.launch {
                        val suggestions = smartSearch.getSuggestions(query)
                        val texts = suggestions.map { it.text }
                        suggestionAdapter.clear()
                        suggestionAdapter.addAll(texts)
                        suggestionList?.visibility = if (texts.isNotEmpty()) View.VISIBLE else View.GONE
                    }
                } else {
                    suggestionList?.visibility = View.GONE
                }
            }
        })

        suggestionList?.setOnItemClickListener { _, _, position, _ ->
            val text = suggestionAdapter.getItem(position)
            etUrl?.setText(text)
            navigateToUrl()
            suggestionList.visibility = View.GONE
        }
    }

    private fun toggleBookmark() {
        val url = currentWebView?.url ?: return
        val title = currentWebView?.title ?: "Untitled"

        lifecycleScope.launch {
            val isBookmarked = bookmarkManager.toggleBookmark(url, title)
            btnBookmark?.setImageResource(
                if (isBookmarked) R.drawable.ic_bookmark_filled
                else R.drawable.ic_bookmark_outline
            )
            Toast.makeText(
                this@FloatingBrowserService,
                if (isBookmarked) R.string.bookmark_added else R.string.bookmark_removed,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun showBrowserMenu() {
        val popup = PopupMenu(this, floatingView?.findViewById(R.id.btnMenu) ?: return)
        popup.menuInflater.inflate(R.menu.browser_menu, popup.menu)

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.menu_bookmarks -> showBookmarks()
                R.id.menu_history -> showHistory()
                R.id.menu_downloads -> openDownloads()
                R.id.menu_share -> sharePage()
                R.id.menu_desktop_site -> toggleDesktopSite()
                R.id.menu_find -> showFindDialog()
                R.id.menu_print -> printPage()
                R.id.menu_settings -> openSettings()
            }
            true
        }
        popup.show()
    }

    private fun showBookmarks() {
        Toast.makeText(this, R.string.bookmarks_title, Toast.LENGTH_SHORT).show()
    }

    private fun showHistory() {
        Toast.makeText(this, R.string.history_title, Toast.LENGTH_SHORT).show()
    }

    private fun openDownloads() {
        val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }

    private fun sharePage() {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, currentWebView?.url)
            putExtra(Intent.EXTRA_SUBJECT, currentWebView?.title)
        }
        val chooser = Intent.createChooser(shareIntent, "Share via")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(chooser)
    }

    private fun toggleDesktopSite() {
        currentWebView?.settings?.userAgentString = if (
            currentWebView?.settings?.userAgentString?.contains("Mobile") == true
        ) {
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
        } else {
            null
        }
        currentWebView?.reload()
    }

    private fun showFindDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_find, null)
        val etFind = dialogView.findViewById<EditText>(R.id.etFind)
        val tvMatches = dialogView.findViewById<TextView>(R.id.tvMatches)

        val dialog = android.app.AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog)
            .setView(dialogView)
            .create()

        dialog.window?.setType(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
            }
        )

        etFind.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) {
                currentWebView?.findAllAsync(s.toString())
                currentWebView?.setFindListener { _, numberOfMatches, _ ->
                    tvMatches.text = "$numberOfMatches matches"
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        dialogView.findViewById<Button>(R.id.btnPrev).setOnClickListener {
            currentWebView?.findNext(false)
        }
        dialogView.findViewById<Button>(R.id.btnNext).setOnClickListener {
            currentWebView?.findNext(true)
        }
        dialogView.findViewById<Button>(R.id.btnClose).setOnClickListener {
            currentWebView?.clearMatches()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun printPage() {
        val printManager = getSystemService(Context.PRINT_SERVICE) as android.print.PrintManager
        val jobName = "${currentWebView?.title} Document"
        val printAdapter = currentWebView?.createPrintDocumentAdapter(jobName)
        printManager.print(jobName, printAdapter!!, android.print.PrintAttributes.Builder().build())
    }

    private fun openSettings() {
        Toast.makeText(this, R.string.settings_title, Toast.LENGTH_SHORT).show()
    }

    private fun summarizePage() {
        lifecycleScope.launch {
            val summary = aiSummarizer.summarizePage(currentWebView)
            Toast.makeText(this@FloatingBrowserService, summary, Toast.LENGTH_LONG).show()
        }
    }

    private fun toggleIncognito() {
        isIncognito = !isIncognito
        Toast.makeText(
            this,
            if (isIncognito) R.string.incognito_on else R.string.incognito_off,
            Toast.LENGTH_SHORT
        ).show()

        if (!isIncognito) {
            currentWebView?.settings?.cacheMode = WebSettings.LOAD_DEFAULT
        } else {
            currentWebView?.settings?.cacheMode = WebSettings.LOAD_NO_CACHE
            currentWebView?.clearCache(true)
        }
    }

    private fun updateTabBar(tabs: List<Tab>, activeId: String?) {
        tabContainer?.removeAllViews()

        tabs.forEach { tab ->
            val tabView = LayoutInflater.from(this).inflate(R.layout.tab_item, tabContainer, false)

            tabView.findViewById<TextView>(R.id.tvTabTitle).text = tab.title.take(15)
            tabView.findViewById<ImageView>(R.id.ivTabFavicon).setImageBitmap(tab.favicon)

            tabView.setBackgroundResource(
                if (tab.id == activeId) R.drawable.tab_active else R.drawable.tab_inactive
            )

            tabView.setOnClickListener { switchToTab(tab.id) }

            tabView.findViewById<ImageView>(R.id.btnCloseTab).setOnClickListener {
                closeTab(tab.id)
            }

            tabContainer?.addView(tabView)
        }
    }

    private fun injectDarkModeCss(webView: WebView?) {
        val css = """
            javascript:(function() {
                if (!document.getElementById('dark-mode-style')) {
                    var style = document.createElement('style');
                    style.id = 'dark-mode-style';
                    style.innerHTML = `
                        html { filter: invert(1) hue-rotate(180deg) !important; background: #000 !important; }
                        img, video, iframe, canvas, svg { filter: invert(1) hue-rotate(180deg) !important; }
                    `;
                    document.head.appendChild(style);
                }
            })()
        """.trimIndent()
        webView?.evaluateJavascript(css, null)
    }

    private fun injectPasswordAutofill(webView: WebView?, url: String?) {
        url ?: return
        val domain = passwordManager.extractDomain(url)

        lifecycleScope.launch {
            val saved = passwordManager.getPassword(domain) ?: return@launch

            val js = """
                javascript:(function() {
                    var username = document.querySelector('input[type="email"], input[type="text"], input[name="username"]');
                    var password = document.querySelector('input[type="password"]');
                    if (username) username.value = '${saved.username}';
                    if (password) password.value = '${saved.password}';
                })()
            """.trimIndent()

            webView?.evaluateJavascript(js, null)
        }
    }

    private fun injectVideoDetector(webView: WebView?) {
        val js = """
            javascript:(function() {
                var videos = document.querySelectorAll('video');
                videos.forEach(function(v) {
                    v.addEventListener('play', function() {
                        if (window.VideoBridge) VideoBridge.onVideoPlay(v.src || v.currentSrc);
                    });
                });
            })()
        """.trimIndent()
        webView?.evaluateJavascript(js, null)
    }

    private fun applyTheme() {
        floatingView?.alpha = themeManager.windowOpacity
    }

    private fun setupShakeDetector() {
        shakeDetector = ShakeDetector(this) {
            currentWebView?.reload()
            Toast.makeText(this, R.string.page_refreshed, Toast.LENGTH_SHORT).show()
        }
        shakeDetector?.start()
    }

    override fun onDestroy() {
        super.onDestroy()
        shakeDetector?.stop()
        mediaSessionHelper?.release()

        tabManager.getAllTabs().forEach { tab ->
            tab.webView?.let { wv ->
                webViewContainer?.removeView(wv)
                wv.destroy()
            }
        }

        if (floatingView != null) {
            windowManager.removeView(floatingView)
            floatingView = null
        }
    }
}
