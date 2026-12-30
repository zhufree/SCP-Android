package info.free.scp.view.detail

import android.content.*
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.*
import android.view.Gravity.CENTER
import android.view.View.GONE
import android.view.View.VISIBLE
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.activity.OnBackPressedCallback
import androidx.core.view.children
import androidx.core.view.doOnLayout
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.ViewModelProvider
import info.free.scp.BuildConfig
import info.free.scp.R
import info.free.scp.SCPConstants.SCP_SITE_URL
import info.free.scp.SCPConstants.SIMPLE
import info.free.scp.SCPConstants.TRADITIONAL
import info.free.scp.bean.ScpModel
import info.free.scp.data.detail.DetailHtmlComposer
import info.free.scp.data.detail.DetailLinkResolver
import info.free.scp.data.detail.DetailTitleFormatter
import info.free.scp.data.detail.LinkTarget
import info.free.scp.data.detail.DetailPageColors
import info.free.scp.data.settings.DetailSettingsStore
import info.free.scp.data.settings.PreferenceDetailSettingsStore
import info.free.scp.service.HtmlParserService
import info.free.scp.ui.MainTheme
import info.free.scp.ui.detail.DetailMenuAction
import info.free.scp.ui.detail.DetailToolbarActions
import info.free.scp.util.EventUtil
import info.free.scp.util.ScpDialogs
import info.free.scp.util.ThemeUtil
import info.free.scp.util.ThemeUtil.DAY_THEME
import info.free.scp.util.ThemeUtil.NIGHT_THEME
import info.free.scp.util.Utils
import info.free.scp.view.base.BaseActivity
import info.free.scp.view.random.RandomReadingQueue
import info.free.scp.view.tag.TagDetailActivity
import com.google.android.material.chip.Chip
import com.google.android.material.color.MaterialColors
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import taobe.tec.jcc.JChineseConvertor
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader


class DetailActivity : BaseActivity() {

    private companion object {
        // 每次间隔 100ms
        const val MIN_RESTORE_ATTEMPTS = 50
        const val MAX_RESTORE_ATTEMPTS = 600
    }

    private val detailSettings: DetailSettingsStore = PreferenceDetailSettingsStore()
    private val onlineModeState = mutableIntStateOf(0)
    // 0 离线 1 网页；菜单文案读取它，所以是 Compose 状态；顶栏副标题随它显示
    private var onlineMode: Int
        get() = onlineModeState.intValue
        set(value) {
            onlineModeState.intValue = value
            refreshModeSubtitle()
        }
    private var liked by mutableStateOf(false)
    private var readType = 0 // 0 普通（按顺序） 1 随机 2 TODO 未读列表

    //    private var randomType = 0 // 0 所有，1仅scp，2 故事，3 joke
    private var randomLinkList = emptyList<String>()
    private var randomTitleList = emptyList<String>()
    private var url = ""
        set(value) {
            field = DetailLinkResolver.toLocalLink(value)
            fullUrl = DetailLinkResolver.toFullUrl(value)
        }
    private var title = ""
    private var index = 0
    private var scpType = 0

    private var scp: ScpModel? = null
    private var detailHtml = ""
    private val htmlComposer = DetailHtmlComposer(
        textSize = detailSettings.detailTextSize,
        initialNightTheme = ThemeUtil.currentTheme == NIGHT_THEME
    )
    private val barsPolicy by lazy {
        ReadingBarsPolicy(
            hideThresholdPx = Utils.dp2px(24, this),
            showThresholdPx = Utils.dp2px(16, this),
            edgeSlackPx = Utils.dp2px(8, this)
        )
    }
    private var commentsRequested = false
    private var readSnackbar: Snackbar? = null
    private var currentTags: String? = null
    // 返回后要恢复到的阅读位置，0 表示不需要
    private var pendingScrollY = 0
    // 离线正文里打开了网页时，离开前的阅读位置；-1 表示还停在正文上
    private var leftArticleScrollY = -1
    // 点链接那一刻的位置：onPageStarted 来得晚时，内容高度已经变化，滚动值会被压小
    private var linkScrollY = -1
    private val webEntry = WebEntryBoundary()
    private var restoredArticleScrollY = 0
    // 返回到上一层时要续上的网页（它们已经不在 WebView 历史里了）
    private var restoredWebUrls = emptyList<String>()
    // 正在打开的网页；它的重定向交给 WebView，不再当成点链接
    private var openingWebKey: String? = null
    private var lookupJob: Job? = null

    private var randomIndex = 0
    private var fullUrl = ""
    private var forceOnline = false
    private var renderedArticle = DetailUiState()

    private var tvLoad: TextView? = null

    private val viewModel by lazy {
        ViewModelProvider(this)[DetailViewModel::class.java]
    }
    private val cookieDialog by lazy { DetailCookieDialog(this) }

    private lateinit var binding: DetailActivityLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DetailActivityLayout.create(this)
        setContentView(binding.root)
        tvLoad = TextView(this)
        tvLoad?.text = "评论加载中..."
        tvLoad?.gravity = CENTER
        tvLoad?.setTextColor(ThemeUtil.darkText)
        tvLoad?.setPadding(0, Utils.dp2px(16, this), 0, Utils.dp2px(16, this))

        EventUtil.onEvent(this, EventUtil.clickReadDetail)
        binding.webView.setBackgroundColor(0) // 设置背景色
        binding.webView.background?.alpha = 0 // 设置填充透明度 范围：0-255
        binding.webView.setBackgroundColor(ThemeUtil.containerBg)
        binding.webView.settings.javaScriptEnabled = true

        val initialLink = intent.getStringExtra("link") ?: intent.dataString.orEmpty()
        url = initialLink
        title = intent.getStringExtra("title") ?: ""
        index = intent.getIntExtra("index", 0)
        scpType = intent.getIntExtra("scp_type", 0)
        // 0 普通（按顺序） 1 随机 2 TODO 未读列表
        readType = intent.getIntExtra("read_type", 0)
        if (readType == 1) {
            randomIndex = intent.getIntExtra("random_index", 0)
            randomLinkList = intent?.getStringArrayListExtra("random_link_list") ?: emptyList()
            val (links, position) = RandomReadingQueue.resolve(
                initialLink, intent.getIntExtra("random_queue_index", -1), randomLinkList, randomIndex
            )
            randomLinkList = links
            randomIndex = position
            randomTitleList = intent?.getStringArrayListExtra("random_title_list") ?: emptyList()
        }
        forceOnline = intent.getBooleanExtra("forceOnline", false)
        refreshModeSubtitle()
        onBackPressedDispatcher.addCallback(this, historyBackCallback)
        updateBackEnabled()
        initScrolling()
        initToolbar()
        initSwitchBtn()

        // 有些不是以/开头的而是完整链接
        configureWebViewClient()
        if (initialLink.isEmpty()) {
            // 入口都确定了有url，没有的话直接finish
            finish()
        } else if (!forceOnline) {
            if (viewModel.uiState.value?.articleKey.isNullOrEmpty()) viewModel.setScp(initialLink)
        } else {
            binding.pbLoading.visibility = VISIBLE
            loadWebArticle()
        }

        observeUiState()

        binding.webView.requestFocus()

    }

    private fun observeUiState() {
        viewModel.uiState.observe(this) { state ->
            val previous = renderedArticle
            renderedArticle = state
            if (forceOnline) {
                if (state.comments != previous.comments) state.comments?.let(::showComments)
                return@observe
            }
            val changedArticle = state.articleKey != previous.articleKey
            if (changedArticle) {
                cancelLookup()
                openingWebKey = null
                url = state.requestedLink
                title = state.document?.title ?: state.articleKey
                binding.tvDetailToolbar.text = title
                scp = null
                detailHtml = ""
                onlineMode = 0
                binding.webView.stopLoading()
                webEntry.reset()
                binding.webView.loadUrl("about:blank")
                readSnackbar?.dismiss()
                resetReadingPosition()
                leftArticleScrollY = -1
                clearTags()
                resetComments()
                binding.pbLoading.visibility = VISIBLE
                refreshLikeState()
                refreshReadBtnStatus()
            }
            if (changedArticle || state.document != previous.document) {
                scp = state.document
                state.document?.let(::setData)
            }
            if (changedArticle || state.body != previous.body) {
                when (val body = state.body) {
                    ArticleBody.Loading -> Unit
                    ArticleBody.Website -> {
                        onlineMode = 1
                        loadWebArticle()
                    }
                    is ArticleBody.Content -> {
                        setDetail(body.html)
                        body.tags?.takeIf(String::isNotBlank)?.let(::showTag)
                    }
                    is ArticleBody.Message -> showArticleMessage(body.text)
                    ArticleBody.NotFound -> showArticleMessage("文章不存在（404）")
                }
                if (state.body is ArticleBody.Content) resumeWebPages()
                else if (state.body != ArticleBody.Loading) restoredWebUrls = emptyList()
                if (state.body is ArticleBody.Content || state.body == ArticleBody.Website) restoreScroll()
            }
            if (state.comments != previous.comments) state.comments?.let(::showComments)
        }
    }

    private var articleMessage: String? = null

    private fun cssColor(color: Int) = String.format("#%06X", color and 0xFFFFFF)

    private fun showArticleMessage(message: String) {
        articleMessage = message
        binding.pbLoading.visibility = GONE
        // 消息页的背景和文字色跟随 ThemeUtil，避免和页面底色出现色差
        val style = "<style>body{background-color:${cssColor(ThemeUtil.containerBg)};}" +
            "* {color:${cssColor(ThemeUtil.darkText)};}</style>"
        binding.webView.loadDataWithBaseURL(null, "$style<p>$message</p>", "text/html", "utf-8", null)
    }

    private fun configureWebViewClient() {
        binding.webView.webViewClient = object : WebViewClient() {
            // 只有 Android 7 以下走这里，分不出内嵌框架：播放器地址原样放行，免得改写后带走整页
            @Deprecated("Deprecated in Java")
            override fun shouldOverrideUrlLoading(view: WebView, requestUrl: String): Boolean {
                if (requestUrl.contains("player.bilibili.com")) {
                    cancelLookup()
                    return false
                }
                return handleNavigation(requestUrl, isRedirect = false)
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                // 内嵌框架自己的跳转不能带走整个阅读页
                if (!request.isForMainFrame) return false
                val isRedirect = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && request.isRedirect
                return handleNavigation(request.url.toString(), isRedirect)
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                view?.let { webEntry.onVisited(url, it.copyBackForwardList().currentIndex) }
                updateBackEnabled()
            }

            override fun onPageCommitVisible(view: WebView?, url: String?) {
                if (url != "about:blank") binding.pbLoading.visibility = GONE
            }

            override fun onReceivedError(
                view: WebView, request: WebResourceRequest, error: WebResourceError
            ) {
                if (request.isForMainFrame && request.url.toString() == view.url) {
                    showArticleMessage("在线正文加载失败，请检查网络后重试")
                }
            }

            override fun onReceivedHttpError(
                view: WebView, request: WebResourceRequest, response: WebResourceResponse
            ) {
                // 点链接打开的网页保留站点自己的 404 页面，只有文章本身打不开才换成应用提示
                if (request.isForMainFrame && request.url.toString() == view.url && response.statusCode == 404 &&
                    !hasLeftOfflineArticle() && DetailLinkResolver.toLocalLink(view.url.orEmpty()) == url
                ) {
                    showArticleMessage("文章不存在（404）")
                }
            }

            private fun readJavaScriptFromAsset(fileName: String): String {
                val inputStream = assets.open(fileName)
                val reader = BufferedReader(InputStreamReader(inputStream))
                val script = StringBuilder()
                var line: String?

                while (reader.readLine().also { line = it } != null) {
                    script.append(line).append("\n")
                }

                reader.close()
                return script.toString()
            }
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                // 点击位置只对紧接着的这次导航有效
                val clickedScrollY = linkScrollY
                linkScrollY = -1
                if (onlineMode == 0 && !forceOnline && leftArticleScrollY < 0 && url?.startsWith("http") == true) {
                    leftArticleScrollY = if (clickedScrollY >= 0) clickedScrollY else binding.nsvWebWrapper.scrollY
                }
                updateBackEnabled()
                if (url != "about:blank") binding.pbLoading.visibility = VISIBLE
                if (view != null && (onlineMode == 1 || (url != null && url.startsWith("http"))) && ThemeUtil.currentTheme == NIGHT_THEME) {
                    // add dark reader to online mode
                    val darkReaderScript = readJavaScriptFromAsset("darkreader.min.js") + ""
                    view.evaluateJavascript(darkReaderScript, null)
                    // make dark reader work
                    view.evaluateJavascript("window.DarkReader.setFetchMethod((url) => {\n" +
                            "            return new Promise((resolve, reject) => {\n" +
                            "                const corsProxyUrl = \"https://cors-proxy.fringe.zone/\";\n" +
                            "                const proxiedUrl = corsProxyUrl + url;\n" +
                            "\n" +
                            "                // Now, use the proxied URL to fetch\n" +
                            "                window.fetch(proxiedUrl)\n" +
                            "                    .then(response => response.text())\n" +
                            "                    .then((responseText) => {\n" +
                            "                        resolve(new Response(responseText, {status: 200, statusText: \"OK\"}));\n" +
                            "                    })\n" +
                            "                    .catch((err) => {\n" +
                            "                        reject(err);\n" +
                            "                    });\n" +
                            "            });\n" +
                            "        });" +
                            "function runAfterDOMContentLoaded(callback) {\n" +
                            "    if (document.readyState === \"loading\") {\n" +
                                    "try{callback()}catch{}"+
                                    "document.addEventListener(\"DOMContentLoaded\", callback);\n" +
                                    "document.addEventListener(\"DOMContentLoaded\", ()=>{setTimeout(callback, 1000)});\n" +
                            "    } else {\n" +
                            "        callback();\n" +
                            "    }\n" +
                            "}\n" +
                            "\n" +
                            "runAfterDOMContentLoaded(() => {\n" +
                                "window.DarkReader.enable({ brightness: 100, contrast: 90, sepia: 10 });" +
                            "});", null)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (url != "about:blank") binding.pbLoading.visibility = GONE
                if ((view != null && url !== null) && (url.contains("wikidot.com"))) {
                    val cookies = CookieManager.getInstance().getCookie(url)
                    detailSettings.updateWebCredentials(cookies, view.settings.userAgentString)
                }
                Log.i("scp-detail", "webView.height = ${binding.webView.height}")
                Log.i("scp-detail", "nsv_web_wrapper.height = ${binding.nsvWebWrapper.height}")
                updateBackEnabled()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (detailSettings.shouldShowDetailNotice) {
            ScpDialogs.builder(this)
                    .setTitle("Notice")
                    .setMessage("1.右上角菜单可以切换网络阅读和离线阅读模式；离线阅读需要先在「我的 → 本地数据」下载正文分块\n" +
                            "2.所有显示尚无内容的即表示在网上是404状态，即禁止访问，可能存在数据更新不及时的情况，所以也可以切换阅读模式看原网页\n" +
                            "3.文档数量较多，如果发现有疏漏，如文不对题等，可右上角菜单选择反馈问题\n" +
                            "4.图片依然需要网络才能显示出来，另有一些网页上依赖代码等复杂的文章，请切换跳转网页查看\n")
                    .setPositiveButton("OK") { dialog, _ ->
                        detailSettings.markDetailNoticeShown()
                        dialog.dismiss()
                    }
                    .show()
        }

        refreshLikeState()
        refreshReadBtnStatus()
    }

    private fun setDetail(detail: String) {
        detailHtml = detail
        // 显示frame
        if (!detailHtml.contains("""<iframe src="//player.bilibili.com""")) {
            detailHtml = detailHtml.replace("""<iframe src="/""", """<iframe src="http://scp-wiki-cn.wikidot.com/""")
        }
        detailHtml = detailHtml.replace("html-block-iframe", "")
        if (detailHtml.isNotEmpty() && detailSettings.hanzType == TRADITIONAL) {
            detailHtml = toTraditional(detailHtml)
        }
        webEntry.reset()
        leftArticleScrollY = -1
        openingWebKey = null

        if (detailHtml.isEmpty()) {
            binding.pbLoading.visibility = VISIBLE
            binding.webView.loadUrl(fullUrl)
        } else {
            binding.pbLoading.visibility = GONE
            binding.webView.loadDataWithBaseURL(
                "file:///android_asset/", composeOfflineHtml(),
                "text/html", "utf-8", null
            )
        }
        resetReadingPosition()
        resetComments()
    }

    override fun refreshTheme() {
        super.refreshTheme()
        binding.root.setBackgroundColor(ThemeUtil.containerBg)
        binding.detailContainer.setBackgroundColor(ThemeUtil.containerBg)
        binding.refreshTheme()
        restoredWebUrls = emptyList()
        refreshStyle()
        refreshReadBtnStatus()
        currentTags?.let(::showTag)
        binding.llCommentContainer.children.forEach {
            if (it is CommentLayout) {
                it.refreshTheme()
            } else {
                (it as TextView).setTextColor(ThemeUtil.darkText)
            }
        }
    }

    /**
     * 不改变网页内容，只刷新样式
     */
    private fun refreshStyle() {
        articleMessage?.let {
            if (detailHtml.isEmpty()) {
                showArticleMessage(it)
                return
            }
        }
        if (detailHtml.isEmpty() || onlineMode == 1) return
        webEntry.reset()
        leftArticleScrollY = -1
        openingWebKey = null
        binding.webView.loadDataWithBaseURL(
            "file:///android_asset/", composeOfflineHtml(),
            "text/html", "utf-8", null
        )
    }

    private fun setData(s: ScpModel) {
        tvLoad?.text = "评论加载中..."
        viewModel.recordOpened(s.link, s.title)
        // 刷新toolbar（收藏状态
        refreshLikeState()
        // 更新标题
        supportActionBar?.setDisplayShowTitleEnabled(false)
        binding.tvDetailToolbar.text = s.title
        binding.tvDetailToolbar.isSelected = true
        title = s.title
        refreshReadBtnStatus()
    }

    private fun showTag(tagString: String) {
        currentTags = tagString
        binding.tagGroup.removeAllViews()
        tagString.split(",").map(String::trim).filter(String::isNotEmpty).forEach { t ->
            val chip = Chip(this).apply {
                text = t
                setOnClickListener {
                    startActivity(
                        Intent(this@DetailActivity, TagDetailActivity::class.java)
                            .putExtra("tag", t)
                    )
                }
            }
            binding.tagGroup.addView(chip)
        }
        binding.tagSection.visibility = if (binding.tagGroup.childCount > 0) VISIBLE else GONE
    }

    private fun clearTags() {
        currentTags = null
        binding.tagGroup.removeAllViews()
        binding.tagSection.visibility = GONE
    }

    private fun initToolbar() {
        baseToolbar = binding.detailToolbar
        supportActionBar?.setDisplayShowTitleEnabled(false)
        val actions = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                MainTheme {
                    DetailToolbarActions(
                        liked = liked,
                        webMode = onlineMode == 1,
                        onAction = ::handleMenuAction
                    )
                }
            }
        }
        // 顶栏返回箭头和系统返回键走同一套逻辑
        binding.detailToolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.toolbarActions.addView(actions, FrameLayout.LayoutParams(WRAP_CONTENT, MATCH_PARENT))
        refreshLikeState()
    }

    private fun handleMenuAction(action: DetailMenuAction) {
        when (action) {
            DetailMenuAction.SWITCH_READ_MODE -> {
                cancelLookup()
                viewModel.rewardReadModeSwitch()
                restoredWebUrls = emptyList()
                if (onlineMode == 0) {
                    if (Utils.enabledNetwork(this)) {
                        binding.pbLoading.visibility = VISIBLE
                        onlineMode = 1
                        loadWebArticle()
                    } else {
                        showToast("请先开启网络")
                    }
                } else if (detailHtml.isNotEmpty()) {
                    onlineMode = 0
                    refreshStyle()
                } else {
                    showToast("当前文章没有可切换的本地正文")
                }
            }
            DetailMenuAction.OPEN_IN_BROWSER -> {
                scp?.let { s->
                    EventUtil.onEvent(this, EventUtil.clickOpenInBrowser, s.link)
                }
                viewModel.rewardExternalOpen()
                startActivity(Utils.getUrlIntent(fullUrl))
            }
            DetailMenuAction.COPY_LINK -> {
                scp?.let { s ->
                    EventUtil.onEvent(this, EventUtil.clickCopyLink, s.link)
                }
                val clipboardManager =
                    getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager?
                val clipData = ClipData.newPlainText("scp_link", fullUrl)
                clipboardManager?.setPrimaryClip(clipData)
                showToast("已复制到剪贴板")
            }
            DetailMenuAction.TOGGLE_LIKE -> {
                likeScp()
            }
            DetailMenuAction.CHANGE_THEME -> {
                changeTheme(if (ThemeUtil.currentTheme == DAY_THEME) NIGHT_THEME else DAY_THEME)
            }
            DetailMenuAction.ADD_READ_LATER -> {
                scp?.let { s->
                    viewModel.addToLater(s.link, s.title)
                    showToast("已加入待读列表")
                }?:run {
                    showToast("本文只可在线浏览，不可加入待读")
                }
            }
            DetailMenuAction.SHARE_PICTURE -> {
                // 截屏分享
                scp?.let { s ->
                    EventUtil.onEvent(this, EventUtil.clickShareByPicture, s.link)
                }
                showToast("生成图片中...")
                binding.llShareContent.visibility = VISIBLE
                binding.detailContainer.viewTreeObserver?.addOnGlobalLayoutListener(object :
                    ViewTreeObserver.OnGlobalLayoutListener {
                    override fun onGlobalLayout() {
                        binding.detailContainer.viewTreeObserver?.removeOnGlobalLayoutListener(
                            this
                        )
                        val bitmap = Bitmap.createBitmap(
                            binding.webView.width, binding.detailContainer.height,
                            Bitmap.Config.RGB_565
                        )
                        //使用Canvas，调用自定义view控件的onDraw方法，绘制图片
                        val canvas = Canvas(bitmap)
                        binding.detailContainer.draw(canvas)
                        lifecycleScope.launch(Dispatchers.IO) {
                            val fileName = DetailTitleFormatter.toScreenshotFileName(
                                scp?.title.orEmpty()
                            )
                            Utils.saveBitmapFile(bitmap, fileName)
                            withContext(Dispatchers.Main) {
                                showToast("图片已保存")
                                binding.llShareContent.visibility = GONE
                            }
                        }
                    }
                })
            }

            DetailMenuAction.SET_COOKIE -> {
                showCookieDialog()
            }
        }
    }

    private fun showCookieDialog() {
        cookieDialog.show(
            credentials = detailSettings.webCredentials,
            onOpenHelp = {
                startActivity(Utils.getUrlIntent("https://mbd.pub/o/bread/YZicl55u"))
            },
            onOpenLogin = {
                cancelLookup()
                // 登录页不是点链接打开的，点过锚点等留下的位置不能沿用
                linkScrollY = -1
                showToast("\u6253\u5f00\u4e86\u767b\u5f55\u9875\u9762\uff0c\u4e0d\u5de5\u4f5c\u7684\u8bdd\u53ef\u4ee5\u70b9\u51fb\u201c\u5207\u6362\u7f51\u9875\u6a21\u5f0f\u201d\u624b\u52a8\u767b\u5f55")
                binding.webView.loadUrl("https://scp-wiki-cn.wikidot.com/scp-7616")
            },
            onSave = { cookie, userAgent ->
                detailSettings.updateWebCredentials(cookie, userAgent)
                showToast("\u8bbe\u7f6e\u5b8c\u6210")
            }
        )
    }

    private fun changeTheme(mode: Int) {
        ThemeUtil.changeTheme(this, mode)
    }


    /** 设置里选了“繁体”时转换正文；转换库读取失败则保持简体原文，不影响阅读。 */
    private fun toTraditional(html: String): String = try {
        JChineseConvertor.getInstance().s2t(html)
    } catch (e: Exception) {
        Log.w("scp", "s2t failed: ${e.javaClass.simpleName}")
        html
    }

    /**
     * 繁简转换
     */
    private fun translate(translateType: Int) {
        if (detailHtml.isEmpty() || onlineMode == 1) {
            showToast("当前没有可转换的正文")
            return
        }
        try {
            val converter = JChineseConvertor.getInstance()
            detailHtml = if (translateType == SIMPLE) converter.t2s(detailHtml) else converter.s2t(detailHtml)
            binding.webView.loadDataWithBaseURL(
                "file:///android_asset/", composeOfflineHtml(),
                "text/html", "utf-8", null
            )
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    /**
     * 先get or create一个scpInfo信息
     * 未收藏
     * 已收藏
     */
    private fun likeScp() {
        val currentScp = scp ?: return
        val scpInfo = viewModel.getLikeInfo(currentScp.link, currentScp.title)
        if (!scpInfo.like) {
            // 未收藏
            // 获取数据库中的收藏夹
            val boxList = viewModel.getLikeBoxList()
            val nameList = arrayListOf<String>()
            nameList.addAll(boxList.map { it.name })
            nameList.add("新建收藏夹")
            // 显示收藏夹列表和新建收藏夹选项：收藏夹数量不定，用底部面板
            ScpDialogs.showActionSheet(this, "加入收藏夹", nameList) { i ->
                if (i == boxList.size) {
                    createNewBox()
                } else {
                    viewModel.setLiked(currentScp.link, currentScp.title, boxList[i].id)
                    refreshLikeState()
                }
            }
        } else {
            viewModel.setUnliked(currentScp.link, currentScp.title)
            refreshLikeState()
        }
    }

    private fun createNewBox() {
        ScpDialogs.showInput(
            context = this,
            title = "输入收藏夹标题",
            label = "收藏夹标题",
            positiveText = "确定",
            negativeText = "取消"
        ) { boxName ->
            Log.i("scp-detail", "create like box: $boxName")
            viewModel.createLikeBox(boxName)
            likeScp()
        }
    }

    private fun toNextArticle() {
        index = if (scp?.index != -1) scp?.index ?: 0 else index
        scpType = if (scp?.scpType != -1) scp?.scpType ?: 0 else scpType
        viewModel.rewardArticleNavigation()
        when (readType) {
            0 -> {
                scp = viewModel.getNextDocument(index, scpType)
                scp?.let {
                    stepTo(it.link)
                } ?: showToast("已经是最后一篇了")
            }
            1 -> {// 随机模式
                // 下一篇
                if (randomIndex + 1 in randomLinkList.indices) {
                    randomIndex += 1
                    val nextLink = randomLinkList[randomIndex]
                    stepTo(nextLink) // TODO
                } else {
                    showToast("已经是最后一篇了")
                }
            }
            else -> {
            }
        }
    }


    private fun toPreviewArticle() {
        index = if (scp?.index != -1) scp?.index ?: 0 else index
        scpType = if (scp?.scpType != -1) scp?.scpType ?: 0 else scpType
        viewModel.rewardArticleNavigation()
        when (readType) {
            0 -> {
                when (index) {
                    0 -> showToast("已经是第一篇了")
                    else -> {
                        scp = viewModel.getPreviousDocument(index, scpType)
                        scp?.let {
                            stepTo(it.link, it)
                        }
                    }
                }
            }
            1 -> { // random
                if (randomIndex - 1 >= 0) {
                    randomIndex -= 1
                    val prevLink = randomLinkList[randomIndex]
                    stepTo(prevLink) // TODO
                } else {
                    showToast("已经是第一篇了")
                }
            }
            else -> {
            }
        }

    }

    private fun setHasRead() {
        val s = scp ?: return
        val hasRead = viewModel.toggleRead(s.link, s.title)
        refreshReadBtnStatus()
        readSnackbar = ScpDialogs.snackbar(
            this,
            getString(if (hasRead) R.string.read_marked else R.string.read_unmarked),
            getString(R.string.undo),
            binding.bottomBar
        ) {
            viewModel.toggleRead(s.link, s.title)
            if (scp?.link == s.link) refreshReadBtnStatus()
        }
    }

    private fun composeOfflineHtml(): String {
        return htmlComposer.compose(
            content = detailHtml,
            nightTheme = ThemeUtil.currentTheme == NIGHT_THEME,
            pageColors = pageColors()
        )
    }

    private fun refreshReadBtnStatus() {
        binding.bottomBar.setRead(viewModel.getDocumentStatus(url).hasRead)
    }

    private fun pageColors(): DetailPageColors {
        fun color(attr: Int) = MaterialColors.getColor(this, attr, Color.GRAY)
        return DetailPageColors(
            background = ThemeUtil.containerBg,
            primary = color(androidx.appcompat.R.attr.colorPrimary),
            primaryContainer = color(com.google.android.material.R.attr.colorPrimaryContainer),
            surface = color(com.google.android.material.R.attr.colorSurface),
            outline = color(com.google.android.material.R.attr.colorOutline),
            outlineVariant = color(com.google.android.material.R.attr.colorOutlineVariant),
            onSurfaceVariant = color(com.google.android.material.R.attr.colorOnSurfaceVariant)
        )
    }

    private fun initSwitchBtn() {
        binding.bottomBar.previous.setOnClickListener {
            toPreviewArticle()
        }

        binding.bottomBar.next.setOnClickListener {
            toNextArticle()
        }

        binding.bottomBar.read.setOnClickListener {
            setHasRead()
        }

        binding.bottomBar.comment.setOnClickListener {
            if (!detailSettings.hasCommentCredentials()) {
                showToast("先点击右上角菜单设置 cookie 才能加载评论")
            } else {
                binding.commentSection.visibility = VISIBLE
                if (!commentsRequested) {
                    commentsRequested = true
                    viewModel.loadComment(url)
                }
                binding.commentSection.doOnLayout {
                    // 评论标题落在屏幕顶部 16dp 处；向下滚动时顶栏会收起，所以不用给它留位置
                    val scrollView = binding.nsvWebWrapper
                    scrollView.smoothScrollTo(0, scrollView.paddingTop + binding.commentSection.top - Utils.dp2px(16, this))
                }
            }
        }
    }

    private fun refreshModeSubtitle() {
        binding.tvDetailSubtitle.visibility = if (onlineMode == 1 || forceOnline) VISIBLE else GONE
    }

    private fun resetComments() {
        commentsRequested = false
        binding.commentSection.visibility = GONE
        binding.llCommentContainer.removeAllViews()
        tvLoad?.let { binding.llCommentContainer.addView(it, ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT)) }
    }

    /** 回到文章开头：两栏展开、进度和滚动条归零。 */
    private fun resetReadingPosition() {
        binding.nsvWebWrapper.scrollTo(0, 0)
        barsPolicy.reset()
        setBarsExpanded(true, animate = false)
        binding.fastScroll.reset()
        binding.bottomBar.setProgress(0f)
    }

    private fun initScrolling() {
        binding.fastScroll.bind(binding.nsvWebWrapper)
        binding.nsvWebWrapper.setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
            onReadingScrolled(scrollY - oldScrollY)
            binding.fastScroll.onContentScrolled()
        }
        // 正文加载完、评论展开、窗口尺寸变化都会改变可滚动距离
        val onSizeChanged = View.OnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            if (bottom - top != oldBottom - oldTop) onReadingScrolled(0)
        }
        binding.detailContainer.addOnLayoutChangeListener(onSizeChanged)
        binding.nsvWebWrapper.addOnLayoutChangeListener(onSizeChanged)
    }

    private fun onReadingScrolled(dy: Int) {
        val scrollView = binding.nsvWebWrapper
        val content = scrollView.getChildAt(0) ?: return
        val range = ReadingScroll.range(content.height + scrollView.paddingTop + scrollView.paddingBottom, scrollView.height)
        val contentLoaded = binding.webView.contentHeight > 0
        binding.bottomBar.setProgress(if (contentLoaded) ReadingScroll.progress(scrollView.scrollY, range) else 0f)
        barsPolicy.onScrolled(dy, scrollView.scrollY, range, binding.fastScroll.isDragging)?.let { setBarsExpanded(it) }
    }

    /** 顶栏整体上移、底栏整体下移；底栏上沿的进度线留在手势条上方。 */
    private fun setBarsExpanded(expanded: Boolean, animate: Boolean = true) {
        slide(binding.detailToolbar, if (expanded) 0f else -binding.topBarHeight.toFloat(), animate)
        slide(binding.bottomBar, if (expanded) 0f else binding.bottomBar.barHeight.toFloat(), animate)
    }

    private fun slide(view: View, translationY: Float, animate: Boolean) {
        view.animate().cancel()
        if (animate) {
            view.animate().translationY(translationY).setDuration(200).start()
        } else {
            view.translationY = translationY
        }
    }

    private fun showComments(comments: List<info.free.scp.bean.CommentModel>) {
        if (comments.isEmpty()) {
            tvLoad?.text = if (HtmlParserService.noComment) {
                "这篇文档没有评论"
            } else {
                "因中分官网要求登录才能查看评论，暂时无法获取"
            }
            return
        }
        binding.llCommentContainer.removeAllViews()
        val commentLayoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            topMargin = Utils.dp2px(4)
        }
        comments.forEach { comment ->
            val commentView = CommentLayout(this).apply { setData(comment) }
            binding.llCommentContainer.addView(commentView, commentLayoutParams)
        }
    }

    private fun loadWebArticle() {
        webEntry.reset()
        binding.webView.loadUrl(fullUrl)
    }

    /** 主框架的导航。返回 false 表示交给 WebView 自己加载。 */
    private fun handleNavigation(requestUrl: String, isRedirect: Boolean): Boolean {
        Log.i("scp-detail", requestUrl)
        // 用户去了别处，还在路上的查询作废；重定向不算新的操作
        if (!isRedirect) {
            cancelLookup()
            rememberLinkScroll()
        }
        val target = DetailLinkResolver.toCanonicalUrl(requestUrl)
        val handled = routeLink(target, isRedirect)
        if (handled || target == requestUrl) return handled
        // 改写过的地址不能让 WebView 按原样加载
        openWebPage(target)
        return true
    }

    private fun routeLink(requestUrl: String, isRedirect: Boolean): Boolean {
        if (requestUrl.startsWith(SCP_SITE_URL) and requestUrl.contains("/html/")) {
            return false
        }
        if (requestUrl.contains("player.bilibili.com")) {
            return false
        }
        if (requestUrl == "https://www.wikidot.com/default--flow/login__LoginPopupScreen?originSiteId=530812&openerUri=https://scp-wiki-cn.wikidot.com/") {
            // login page is not allowed for google play
            if (BuildConfig.FLAVOR == "GooglePlayProduction") {
                return false
            }
        }

        when (val target = DetailLinkResolver.classify(requestUrl)) {
            LinkTarget.Anchor -> return false
            LinkTarget.Unsupported -> return true
            is LinkTarget.External -> {
                if (target.webUrl == requestUrl) return false
                openWebPage(target.webUrl)
                return true
            }
            LinkTarget.Site -> Unit
        }
        if (onlineMode == 1 || forceOnline) return false
        if (DetailLinkResolver.toLocalLink(requestUrl) == openingWebKey) return false
        val document = viewModel.findDocument(requestUrl)
        when {
            document != null -> followLink(requestUrl, document)
            // 网页自己的重定向不是点链接，让它走完
            isRedirect -> return false
            else -> lookupThenFollow(requestUrl)
        }
        return true
    }

    private fun rememberLinkScroll() {
        if (leftArticleScrollY < 0) linkScrollY = binding.nsvWebWrapper.scrollY
    }

    private fun openWebPage(url: String) {
        cancelLookup()
        // 查询完才打开的网页，以打开这一刻的位置为准
        rememberLinkScroll()
        openingWebKey = DetailLinkResolver.toLocalLink(url)
        binding.webView.loadUrl(url)
    }

    /** 先查到正文再跳转；查不到就在原文之上直接打开原网页，返回栈里不会多出一层。 */
    private fun lookupThenFollow(link: String) {
        cancelLookup()
        binding.pbLoading.visibility = VISIBLE
        lookupJob = lifecycleScope.launch {
            val body = viewModel.lookupArticle(link)
            binding.pbLoading.visibility = GONE
            val unavailable = body == ArticleBody.Website || body == ArticleBody.NotFound
            if (unavailable && Utils.enabledNetwork(this@DetailActivity)) {
                openWebPage(DetailLinkResolver.toWebUrl(link))
            } else {
                followLink(link, body = body)
            }
        }
    }

    /** 用户已经返回或去了别处，迟到的查询结果作废。 */
    private fun cancelLookup() {
        if (lookupJob?.isActive == true) binding.pbLoading.visibility = GONE
        lookupJob?.cancel()
        lookupJob = null
    }

    private fun followLink(link: String, document: ScpModel? = null, body: ArticleBody? = null) {
        // 从查询结果进来时，当前协程就是 lookupJob，取消它不影响下面的同步代码
        cancelLookup()
        pendingScrollY = 0
        val from = currentEntry()
        if (!viewModel.isCurrent(link)) {
            restoredWebUrls = emptyList()
            viewModel.followLink(link, from, document, body)
        } else if (hasLeftOfflineArticle()) {
            // 从网页点回当前这篇：文章状态不会变，自己重新排版
            restoredWebUrls = emptyList()
            viewModel.followLink(link, from, document)
            showCurrentArticle()
        }
        updateBackEnabled()
    }

    private fun stepTo(link: String, document: ScpModel? = null) {
        cancelLookup()
        pendingScrollY = 0
        val from = currentEntry()
        restoredWebUrls = emptyList()
        viewModel.stepTo(link, from, document)
        updateBackEnabled()
    }

    /** 当前这一层的位置，离开前记下来。 */
    private fun currentEntry(): ArticleBackEntry? {
        val scrollY = binding.nsvWebWrapper.scrollY
        if (!hasLeftOfflineArticle()) return viewModel.currentEntry(scrollY, emptyList(), 0)
        val (urls, currentIndex) = webHistory()
        val trail = restoredWebUrls + webEntry.trail(urls, currentIndex)
        return viewModel.currentEntry(leftArticleScrollY, trail, scrollY)
    }

    private fun webHistory(): Pair<List<String>, Int> {
        val history = binding.webView.copyBackForwardList()
        return (0 until history.size).map { history.getItemAtIndex(it).url.orEmpty() } to history.currentIndex
    }

    /** 离线正文被网页顶掉了（本地没有条目的站内链接、登录页等）。 */
    private fun hasLeftOfflineArticle(): Boolean =
        onlineMode == 0 && !forceOnline && detailHtml.isNotEmpty() && leftArticleScrollY >= 0

    /** 在网页里点过链接，WebView 自己可以后退；只退到当前文章的网页入口。 */
    private fun canWebGoBack(): Boolean =
        (onlineMode == 1 || forceOnline || hasLeftOfflineArticle()) &&
            binding.webView.url?.startsWith("http") == true && binding.webView.canGoBack() &&
            webHistory().let { (urls, currentIndex) -> webEntry.canGoBack(urls, currentIndex) }

    private fun updateBackEnabled() {
        historyBackCallback.isEnabled = viewModel.canGoBack || restoredWebUrls.isNotEmpty() ||
            hasLeftOfflineArticle() || canWebGoBack()
    }

    private fun loadRestoredWebPage() {
        val target = restoredWebUrls.last()
        restoredWebUrls = restoredWebUrls.dropLast(1)
        webEntry.reset()
        openWebPage(target)
    }

    /** 返回的那一层离开时停在网页上：正文排好后接着打开它。 */
    private fun resumeWebPages() {
        if (restoredWebUrls.isEmpty()) return
        loadRestoredWebPage()
        // 记住正文位置，退出网页时用
        leftArticleScrollY = restoredArticleScrollY
    }

    /** 重新排版当前文章的离线正文。 */
    private fun showCurrentArticle() {
        binding.webView.stopLoading()
        leftArticleScrollY = -1
        resetReadingPosition()
        refreshStyle()
    }

    /** 返回到上一层文章。 */
    private fun restoreLevel(previous: ArticleBackEntry, sameArticle: Boolean) {
        restoredWebUrls = previous.webUrls
        restoredArticleScrollY = previous.scrollY
        pendingScrollY = if (previous.webUrls.isEmpty()) previous.scrollY else previous.webScrollY
        // 同一篇的上一层没有状态变化可等，直接重新排版
        if (sameArticle) {
            showCurrentArticle()
            resumeWebPages()
            restoreScroll()
        }
    }

    /** 正文异步排版，等高度够了再滚回原位置；排版稳定前可能被重置，所以要连续几次都停在原处才算完。 */
    private fun restoreScroll(attempt: Int = 0, settled: Int = 0) {
        val target = pendingScrollY
        if (target <= 0) return
        val scrollView = binding.nsvWebWrapper
        val content = scrollView.getChildAt(0) ?: return
        val range = ReadingScroll.range(content.height + scrollView.paddingTop + scrollView.paddingBottom, scrollView.height)
        val stayed = scrollView.scrollY == target
        if (stayed && settled >= 2) {
            pendingScrollY = 0
        } else if (attempt >= MAX_RESTORE_ATTEMPTS ||
            (attempt >= MIN_RESTORE_ATTEMPTS && binding.webView.progress >= 100)
        ) {
            scrollView.scrollTo(0, minOf(target, range))
            pendingScrollY = 0
        } else {
            if (range >= target) scrollView.scrollTo(0, target)
            scrollView.postDelayed({
                if (pendingScrollY == target) restoreScroll(attempt + 1, if (stayed) settled + 1 else 0)
            }, 100)
        }
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        // 用户自己开始操作后不再抢滚动位置
        if (event.actionMasked == MotionEvent.ACTION_DOWN) pendingScrollY = 0
        return super.dispatchTouchEvent(event)
    }

    /** 站内跳转过的文章可以逐步返回；没有历史时交给系统返回（关闭页面）。 */
    private val historyBackCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            cancelLookup()
            when {
                canWebGoBack() -> binding.webView.goBack()
                restoredWebUrls.isNotEmpty() && viewModel.uiState.value?.body == ArticleBody.Loading -> {
                    // 此时加载网页会和随后到达的正文抢 WebView
                    val (remaining, scrollY) = skipPendingWebPage(restoredWebUrls, restoredArticleScrollY)
                    restoredWebUrls = remaining
                    pendingScrollY = scrollY
                }
                restoredWebUrls.isNotEmpty() -> loadRestoredWebPage()
                hasLeftOfflineArticle() -> {
                    val scrollY = leftArticleScrollY
                    showCurrentArticle()
                    pendingScrollY = scrollY
                    restoreScroll()
                }
                else -> {
                    val article = viewModel.uiState.value?.articleKey
                    val previous = viewModel.goBack()
                    if (previous == null) {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                        return
                    }
                    restoreLevel(previous, sameArticle = viewModel.uiState.value?.articleKey == article)
                }
            }
            updateBackEnabled()
        }
    }

    /** 刷新标题栏星标的收藏状态（原来由 onPrepareOptionsMenu 负责）。 */
    private fun refreshLikeState() {
        liked = viewModel.getDocumentStatus(url).isLiked
    }

    private fun showToast(message: String) {
        ScpDialogs.snackbar(this, message, anchor = binding.bottomBar)
    }
}
