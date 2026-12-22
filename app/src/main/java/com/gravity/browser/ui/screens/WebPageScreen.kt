package com.gravity.browser.ui.screens

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.gravity.browser.data.GravityShieldManager
import com.gravity.browser.model.BrowserPrivacySettings
import com.gravity.browser.extensions.GravityExtensionRuntime
import com.gravity.browser.model.JsSecurityMode
import com.gravity.browser.model.OpenTab
import com.gravity.browser.model.SafeBrowsingMode
import com.gravity.browser.model.ThirdPartyCookiesMode
import com.gravity.browser.omnibox.FuseboxState
import com.gravity.browser.omnibox.LocationBarPhone
import com.gravity.browser.toolbar.ToolbarPhoneConstants
import com.gravity.browser.toolbar.ToolbarPhoneLayout
import com.gravity.browser.toolbar.ToolbarPhoneRules
import com.gravity.browser.toolbar.ToolbarTabSwitcherState
import com.gravity.browser.toolbar.ToolbarVisualState
import com.gravity.browser.ui.components.ExtensionsPuzzleIcon
import com.gravity.browser.ui.theme.BrowserAccentBlue
import com.gravity.browser.ui.theme.BrowserDivider
import com.gravity.browser.ui.theme.InterFontFamily
import org.json.JSONArray

/* ==================== Exact Sampled Tokens from image_ec39d66d.png & Find-in-page ==================== */

private val WebLightChromeBg = Color(0xFFF5FAFD)
private val WebLightAddressBg = Color(0xFFE3E8EB)
private val WebLightInk = Color(0xFF171C1F)
private val WebLightSubtleInk = Color(0xFF3F494B)

private val WebIncognitoBg = Color(0xFF202124)
private val WebIncognitoAddressBg = Color(0xFF303134)
private val WebIncognitoInk = Color(0xFFE8EAED)
private val WebIncognitoSubtleInk = Color(0xFFBDC1C6)

private val FindBarBgLight = Color(0xFFFFFFFF)
private val FindCursorTeal = Color(0xFF016877)
private val FindDividerColor = Color(0xFFDEE3E6)
private val FindArrowDisabled = Color(0xFFA0A5AA)
private val FindTickStripBg = Color(0xC8FFFFFF)
private val FindTickStripLine = Color(0xFFD5D9DC)
private val FindTickYellow = Color(0xFFFFDE17)
private val FindTickYellowBorder = Color(0xFFD1AE00)
private val FindTickOrange = Color(0xFFFF9133)
private val FindTickOrangeBorder = Color(0xFFC25E00)
private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

/**
 * Real Android WebView browser / search results screen featuring:
 * - Rounded address pill with Back arrow, truncated domain/path URL, and native Android Share button
 * - Live Chromium Find-in-page top bar (image_6a81ec27, image_6b827932, image_25dd41a6) with
 *   WebView.findAllAsync, active/total counter, up/down match stepping, and right-edge tick scrollbar
 * - Shared persistent BrowserBottomBar that hides smoothly on scroll down and returns on scroll up
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPageScreen(
    tab: OpenTab,
    tabCount: Int,
    privacySettings: BrowserPrivacySettings = BrowserPrivacySettings(),
    shieldManager: GravityShieldManager? = null,
    extensionRuntime: GravityExtensionRuntime? = null,
    showFindInPage: Boolean = false,
    onDismissFindInPage: () -> Unit = {},
    onWebViewAttached: (WebView?) -> Unit,
    onTitleChanged: (tabId: String, title: String) -> Unit,
    onPageNavigated: (tabId: String, url: String, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    onNavStateUpdated: (tabId: String, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    onSnapshotCaptured: (tabId: String, bitmap: Bitmap) -> Unit,
    onSubmitUrl: (String) -> Unit,
    onGoHome: () -> Unit,
    onNewTab: () -> Unit,
    onOpenTabs: () -> Unit,
    onMoreClick: () -> Unit,
    onOpenExtensions: () -> Unit = {},
    onOpenSearchOverlay: () -> Unit = {},
    onFilesClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isIncognito = tab.isIncognito
    var extractedBrandColorArgb by remember(tab.id) { mutableStateOf<Int?>(null) }
    var pageHasError by remember(tab.id) { mutableStateOf(false) }
    var isEditingAddress by remember(tab.id) { mutableStateOf(false) }

    val visualState = ToolbarPhoneRules.computeVisualState(
        isLocationBarShownInNtp = false,
        isGeneralNtp = false,
        isIncognito = isIncognito,
        isUsingBrandColor = !isIncognito && extractedBrandColorArgb != null
    )
    val defaultChromeArgb = if (isIncognito) 0xFF202124.toInt() else 0xFFFFFFFF.toInt()
    val targetChromeArgb = when (visualState) {
        ToolbarVisualState.BRAND_COLOR -> extractedBrandColorArgb ?: defaultChromeArgb
        else -> defaultChromeArgb
    }
    val targetAddressArgb = ToolbarPhoneRules.getTextBoxColorForToolbarBackground(
        toolbarColor = targetChromeArgb,
        isIncognito = isIncognito
    )
    val useDarkFg = if (isIncognito) false else ToolbarPhoneRules.shouldUseDarkForeground(targetChromeArgb)
    val targetPrimaryInk = if (useDarkFg) WebLightInk else Color(0xFFFFFFFF)
    val targetSubtleInk = if (useDarkFg) WebLightSubtleInk else Color(0xFFDADCE0)

    val brandTransitionSpec = tween<Color>(
        durationMillis = ToolbarPhoneConstants.THEME_COLOR_TRANSITION_DURATION_MS.toInt(),
        easing = FastOutSlowInEasing
    )
    val chromeBg by animateColorAsState(Color(targetChromeArgb), brandTransitionSpec, label = "toolbar_bg")
    val addressBg by animateColorAsState(Color(targetAddressArgb), brandTransitionSpec, label = "address_bg")
    val primaryInk by animateColorAsState(targetPrimaryInk, brandTransitionSpec, label = "toolbar_ink")
    val subtleInk by animateColorAsState(targetSubtleInk, brandTransitionSpec, label = "toolbar_subtle_ink")

    val shouldShowHairline = ToolbarPhoneRules.shouldDrawHairline(
        tabSwitcherState = ToolbarTabSwitcherState.STATIC_TAB,
        isIncognito = isIncognito,
        isToolbarBottomAnchored = false,
        isNtpUrl = false,
        isErrorPage = pageHasError,
        urlHasFocus = isEditingAddress,
        ntpSearchBoxScrollFraction = 1f
    )
    val hairlineAlpha by animateFloatAsState(
        targetValue = if (shouldShowHairline) 1f else 0f,
        animationSpec = tween(
            durationMillis = ToolbarPhoneConstants.URL_FOCUS_CHANGE_ANIMATION_DURATION_MS,
            easing = FastOutSlowInEasing
        ),
        label = "toolbar_hairline_alpha"
    )
    val progressColor = if (visualState == ToolbarVisualState.BRAND_COLOR && !useDarkFg) {
        Color.White.copy(alpha = 0.92f)
    } else {
        BrowserAccentBlue
    }

    var loadProgress by remember(tab.id) { mutableIntStateOf(0) }
    var addressInput by remember(tab.id, tab.url) { mutableStateOf(tab.url) }
    var localWebView by remember(tab.id) { mutableStateOf<WebView?>(null) }
    var isBottomBarVisible by remember(tab.id) { mutableStateOf(true) }
    var scrollAccum by remember(tab.id) { mutableIntStateOf(0) }
    var defaultMobileUa by remember(tab.id) { mutableStateOf<String?>(null) }
    var lastAppliedDesktopMode by remember(tab.id) { mutableStateOf(tab.isDesktopSite) }
    val addressFocusRequester = remember { FocusRequester() }

    // Find in page state
    var findQuery by remember(tab.id, showFindInPage) { mutableStateOf("") }
    var findActiveIndex by remember(tab.id, showFindInPage) { mutableIntStateOf(0) }
    var findTotalMatches by remember(tab.id, showFindInPage) { mutableIntStateOf(0) }
    var findTickFractions by remember(tab.id, showFindInPage) { mutableStateOf<List<Float>>(emptyList()) }

    val latestTabId by rememberUpdatedState(tab.id)
    val latestTabUrl by rememberUpdatedState(tab.url)
    val latestOnTitleChanged by rememberUpdatedState(onTitleChanged)
    val latestOnPageNavigated by rememberUpdatedState(onPageNavigated)
    val latestOnNavStateUpdated by rememberUpdatedState(onNavStateUpdated)
    val latestOnSnapshotCaptured by rememberUpdatedState(onSnapshotCaptured)

    fun captureAndRun(action: () -> Unit) {
        localWebView?.let { wv ->
            captureWebViewBitmap(wv)?.let { bmp ->
                latestOnSnapshotCaptured(latestTabId, bmp)
            }
        }
        action()
    }

    fun closeFindInPage() {
        localWebView?.clearMatches()
        findQuery = ""
        findActiveIndex = 0
        findTotalMatches = 0
        findTickFractions = emptyList()
        keyboardController?.hide()
        onDismissFindInPage()
    }

    fun navigateBackOrHome() {
        val wv = localWebView
        if (showFindInPage) {
            closeFindInPage()
        } else if (isEditingAddress) {
            isEditingAddress = false
        } else if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            captureAndRun(onGoHome)
        }
    }

    BackHandler(onBack = ::navigateBackOrHome)

    LaunchedEffect(isEditingAddress) {
        if (isEditingAddress) {
            runCatching { addressFocusRequester.requestFocus() }
        }
    }

    // Run real WebView findAllAsync + collect real match tick positions when query changes
    LaunchedEffect(showFindInPage, findQuery, localWebView) {
        val wv = localWebView ?: return@LaunchedEffect
        if (!showFindInPage) {
            wv.clearMatches()
            return@LaunchedEffect
        }
        wv.setFindListener { activeOrdinal, numberOfMatches, isDoneCounting ->
            findTotalMatches = numberOfMatches
            findActiveIndex = if (numberOfMatches > 0) activeOrdinal + 1 else 0
            if (isDoneCounting && numberOfMatches > 0 && findQuery.isNotBlank()) {
                collectMatchPositions(wv, findQuery) { ticks ->
                    findTickFractions = ticks
                }
            } else if (numberOfMatches == 0) {
                findTickFractions = emptyList()
            }
        }
        if (findQuery.isBlank()) {
            wv.clearMatches()
            findActiveIndex = 0
            findTotalMatches = 0
            findTickFractions = emptyList()
        } else {
            wv.findAllAsync(findQuery)
        }
    }

    // Apply real Desktop/Mobile user-agent switching and reload immediately when toggled
    LaunchedEffect(tab.id, tab.isDesktopSite, localWebView) {
        val wv = localWebView ?: return@LaunchedEffect
        val targetUa = if (tab.isDesktopSite) DESKTOP_USER_AGENT else defaultMobileUa
        if (wv.settings.userAgentString != targetUa) {
            wv.settings.userAgentString = targetUa
        }
        wv.settings.useWideViewPort = true
        wv.settings.loadWithOverviewMode = true
        if (lastAppliedDesktopMode != tab.isDesktopSite) {
            lastAppliedDesktopMode = tab.isDesktopSite
            wv.reload()
        }
    }

    // Load updated URL with optional DNT header and reveal the bottom bar for new navigations
    LaunchedEffect(tab.id, tab.url, privacySettings.sendDoNotTrack) {
        isBottomBarVisible = true
        scrollAccum = 0
        val wv = localWebView
        if (wv != null && tab.url.isNotBlank()) {
            val currentLoaded = wv.url.orEmpty()
            if (currentLoaded != tab.url) {
                val headers = if (privacySettings.sendDoNotTrack) mapOf("DNT" to "1") else emptyMap()
                if (headers.isNotEmpty()) wv.loadUrl(tab.url, headers) else wv.loadUrl(tab.url)
            }
        }
    }

    DisposableEffect(tab.id) {
        onDispose {
            localWebView?.let { wv ->
                wv.clearMatches()
                captureWebViewBitmap(wv)?.let { bmp ->
                    latestOnSnapshotCaptured(latestTabId, bmp)
                }
            }
            onWebViewAttached(null)
        }
    }

    val displayUrl = remember(tab.url) {
        formatShortOmniboxUrl(tab.url)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(chromeBg)
            .testTag("web_page_screen")
    ) {
        if (showFindInPage) {
            // Exact Find-in-page bar (image_6a81ec27, image_6b827932, image_25dd41a6)
            FindInPageTopBar(
                query = findQuery,
                activeIndex = findActiveIndex,
                totalMatches = findTotalMatches,
                isIncognito = isIncognito,
                onQueryChange = { findQuery = it },
                onFindPrevious = {
                    if (findTotalMatches > 0) {
                        localWebView?.findNext(false)
                    }
                },
                onFindNext = {
                    if (findTotalMatches > 0) {
                        localWebView?.findNext(true)
                    }
                },
                onClose = ::closeFindInPage
            )
        } else {
            // Exact Chromium res/layout/toolbar_phone.xml layout
            ToolbarPhoneLayout(
                backgroundColor = chromeBg,
                iconTint = primaryInk,
                tabCount = tabCount,
                showHomeButton = true,
                showBackButton = tab.canGoBack,
                showTabSwitcherButton = true,
                onHomeClick = { captureAndRun(onGoHome) },
                onBackClick = ::navigateBackOrHome,
                onOpenTabsClick = { captureAndRun(onOpenTabs) },
                onNewTabClick = { captureAndRun(onNewTab) },
                onMenuClick = onMoreClick,
                homeButtonTestTag = "web_home_button",
                backButtonTestTag = "web_back_button",
                tabSwitcherTestTag = "web_tab_switcher_button",
                menuButtonTestTag = "web_more_button",
                optionalButton = {
                    IconButton(
                        onClick = onOpenExtensions,
                        modifier = Modifier
                            .testTag("web_extensions_button")
                            .semantics { contentDescription = "Extensions" }
                    ) {
                        ExtensionsPuzzleIcon(
                            tint = primaryInk,
                            size = 22.dp
                        )
                    }
                },
                locationBarContent = {
                    LocationBarPhone(
                        displayUrl = displayUrl,
                        fullUrl = localWebView?.url?.takeIf { it.isNotBlank() } ?: tab.url,
                        isEditingAddress = isEditingAddress,
                        addressInput = addressInput,
                        backgroundColor = addressBg,
                        primaryInk = primaryInk,
                        subtleInk = subtleInk,
                        addressFocusRequester = addressFocusRequester,
                        isNtpUrl = tab.isNewTab,
                        fuseboxState = if (isEditingAddress) FuseboxState.EXPANDED else FuseboxState.COLLAPSED,
                        onPillClick = onOpenSearchOverlay,
                        onPillLongClick = {
                            addressInput = localWebView?.url?.takeIf { it.isNotBlank() } ?: tab.url
                            isEditingAddress = true
                        },
                        onAddressInputChange = { addressInput = it },
                        onSubmitAddress = { submitted ->
                            isEditingAddress = false
                            onSubmitUrl(submitted)
                        },
                        onClearOrCancelEdit = {
                            if (addressInput.isNotBlank()) addressInput = ""
                            else isEditingAddress = false
                        },
                        onShareClick = {
                            val shareUrl = localWebView?.url?.takeIf { it.isNotBlank() } ?: tab.url
                            val shareTitle = localWebView?.title?.takeIf { it.isNotBlank() } ?: tab.title
                            launchNativeAndroidShare(context, shareTitle, shareUrl)
                        }
                    )
                },
                contentBelow = {
                    if (loadProgress in 1..99) {
                        LinearProgressIndicator(
                            progress = { loadProgress / 100f },
                            color = progressColor,
                            trackColor = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                        )
                    } else if (hairlineAlpha > 0.01f) {
                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = (if (useDarkFg) BrowserDivider else Color.White.copy(alpha = 0.2f))
                                .copy(alpha = hairlineAlpha)
                        )
                    }
                }
            )
        }

        // Full-page WebView Surface + Find tick bar + auto-hiding shared BrowserBottomBar
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            key(tab.id) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White)
                        .testTag("browser_webview"),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(android.graphics.Color.WHITE)
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            settings.apply {
                                defaultMobileUa = userAgentString
                                if (tab.isDesktopSite) {
                                    userAgentString = DESKTOP_USER_AGENT
                                }
                                javaScriptEnabled =
                                    privacySettings.jsSecurityMode == JsSecurityMode.OPTIMIZED
                                domStorageEnabled = true
                                loadsImagesAutomatically = true
                                useWideViewPort = true
                                loadWithOverviewMode = true
                                setSupportZoom(true)
                                builtInZoomControls = true
                                displayZoomControls = false
                                cacheMode = if (isIncognito) {
                                    WebSettings.LOAD_NO_CACHE
                                } else {
                                    WebSettings.LOAD_DEFAULT
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    isAlgorithmicDarkeningAllowed = false
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    @Suppress("DEPRECATION")
                                    forceDark = WebSettings.FORCE_DARK_OFF
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    safeBrowsingEnabled =
                                        privacySettings.safeBrowsingMode != SafeBrowsingMode.NONE
                                }
                            }
                            runCatching {
                                val allowThirdParty = when (privacySettings.thirdPartyCookiesMode) {
                                    ThirdPartyCookiesMode.ALLOW -> true
                                    ThirdPartyCookiesMode.BLOCK_IN_INCOGNITO -> !isIncognito
                                    ThirdPartyCookiesMode.BLOCK -> false
                                }
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, allowThirdParty)
                            }

                            setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                                val dy = scrollY - oldScrollY
                                if (scrollY <= 24) {
                                    scrollAccum = 0
                                    if (!isBottomBarVisible) isBottomBarVisible = true
                                } else {
                                    if ((dy > 0 && scrollAccum < 0) || (dy < 0 && scrollAccum > 0)) {
                                        scrollAccum = 0
                                    }
                                    scrollAccum += dy
                                    if (scrollAccum > 28 && isBottomBarVisible) {
                                        isBottomBarVisible = false
                                        scrollAccum = 0
                                    } else if (scrollAccum < -18 && !isBottomBarVisible) {
                                        isBottomBarVisible = true
                                        scrollAccum = 0
                                    }
                                }
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                }

                                override fun onReceivedTitle(view: WebView?, title: String?) {
                                    if (!title.isNullOrBlank()) {
                                        latestOnTitleChanged(latestTabId, title)
                                    }
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    val reqUrl = request?.url?.toString() ?: return null
                                    val extBlocked = extensionRuntime?.interceptRequest(
                                        requestUrl = reqUrl,
                                        initiatorUrl = latestTabUrl,
                                        isMainFrame = request.isForMainFrame,
                                        acceptHeader = request.requestHeaders?.get("Accept")
                                    )
                                    if (extBlocked != null) return extBlocked
                                    if (request.isForMainFrame) return null
                                    return shieldManager?.interceptIfBlocked(reqUrl, latestTabId)
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val reqUrl = request?.url?.toString() ?: return false
                                    return !(reqUrl.startsWith("http://") || reqUrl.startsWith("https://"))
                                }

                                override fun onPageStarted(
                                    view: WebView?,
                                    url: String?,
                                    favicon: Bitmap?
                                ) {
                                    super.onPageStarted(view, url, favicon)
                                    isBottomBarVisible = true
                                    scrollAccum = 0
                                    pageHasError = false
                                    if (!isIncognito) {
                                        extractedBrandColorArgb = null
                                    }
                                    shieldManager?.resetTabCount(latestTabId)
                                    if (view != null && !url.isNullOrBlank()) {
                                        extensionRuntime?.injectContentScriptsForPage(
                                            webView = view,
                                            pageUrl = url,
                                            isDocumentStart = true
                                        )
                                        latestOnPageNavigated(
                                            latestTabId,
                                            url,
                                            view.canGoBack(),
                                            view.canGoForward()
                                        )
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    loadProgress = 100
                                    if (view != null) {
                                        val finishedUrl = url ?: view.url
                                        if (!finishedUrl.isNullOrBlank()) {
                                            extensionRuntime?.injectContentScriptsForPage(
                                                webView = view,
                                                pageUrl = finishedUrl,
                                                isDocumentStart = false
                                            )
                                        }
                                        shieldManager?.cosmeticHidingScript()?.let { js ->
                                            runCatching { view.evaluateJavascript(js, null) }
                                        }
                                        // Extract real HTML <meta name="theme-color"> for ToolbarPhone brand-color transitions
                                        if (!isIncognito && ToolbarPhoneRules.isVisualStateValidForBrandColorTransition(visualState)) {
                                            runCatching {
                                                view.evaluateJavascript(
                                                    "(function(){var m=document.querySelector('meta[name=\"theme-color\"]');return m?m.content:'';})();"
                                                ) { rawResult ->
                                                    val parsed = ToolbarPhoneRules.parseCssThemeColor(rawResult)
                                                    extractedBrandColorArgb = parsed
                                                }
                                            }
                                        }
                                        latestOnNavStateUpdated(
                                            latestTabId,
                                            view.canGoBack(),
                                            view.canGoForward()
                                        )
                                        val pageTitle = view.title
                                        if (!pageTitle.isNullOrBlank()) {
                                            latestOnTitleChanged(latestTabId, pageTitle)
                                        }
                                        view.postDelayed({
                                            captureWebViewBitmap(view)?.let { bmp ->
                                                latestOnSnapshotCaptured(latestTabId, bmp)
                                            }
                                        }, 350L)
                                        view.postDelayed({
                                            captureWebViewBitmap(view)?.let { bmp ->
                                                latestOnSnapshotCaptured(latestTabId, bmp)
                                            }
                                        }, 1100L)
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: android.webkit.WebResourceError?
                                ) {
                                    super.onReceivedError(view, request, error)
                                    if (request?.isForMainFrame == true) {
                                        pageHasError = true
                                    }
                                }
                            }

                            if (tab.url.isNotBlank()) {
                                val headers = if (privacySettings.sendDoNotTrack) mapOf("DNT" to "1") else emptyMap()
                                if (headers.isNotEmpty()) loadUrl(tab.url, headers) else loadUrl(tab.url)
                            }
                            localWebView = this
                            onWebViewAttached(this)
                        }
                    },
                    update = { webView ->
                        localWebView = webView
                        webView.settings.javaScriptEnabled =
                            privacySettings.jsSecurityMode == JsSecurityMode.OPTIMIZED
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            webView.settings.safeBrowsingEnabled =
                                privacySettings.safeBrowsingMode != SafeBrowsingMode.NONE
                        }
                        runCatching {
                            val allowThirdParty = when (privacySettings.thirdPartyCookiesMode) {
                                ThirdPartyCookiesMode.ALLOW -> true
                                ThirdPartyCookiesMode.BLOCK_IN_INCOGNITO -> !isIncognito
                                ThirdPartyCookiesMode.BLOCK -> false
                            }
                            CookieManager.getInstance().setAcceptThirdPartyCookies(webView, allowThirdParty)
                        }
                        onWebViewAttached(webView)
                    }
                )
            }

            // Right-edge Find-in-page translucent match tick bar matching image_25dd41a6.png
            if (showFindInPage) {
                FindMatchesTickStrip(
                    tickFractions = findTickFractions,
                    activeIndex = findActiveIndex,
                    totalMatches = findTotalMatches,
                    onJumpToFraction = { frac ->
                        localWebView?.let { wv ->
                            val maxScroll = (wv.contentHeight * wv.resources.displayMetrics.density - wv.height)
                                .coerceAtLeast(0f)
                            wv.scrollTo(0, (frac * maxScroll).toInt())
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(bottom = if (isBottomBarVisible) 54.dp else 0.dp)
                )
            }

            // Shared bottom bar that slides away on scroll down and returns on scroll up
            androidx.compose.animation.AnimatedVisibility(
                visible = isBottomBarVisible,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(durationMillis = 190)
                ) + fadeIn(animationSpec = tween(durationMillis = 140)),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(durationMillis = 190)
                ) + fadeOut(animationSpec = tween(durationMillis = 140)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                BrowserBottomBar(
                    tabCount = tabCount,
                    isIncognito = isIncognito,
                    onHomeClick = { captureAndRun(onGoHome) },
                    onFilesClick = { captureAndRun(onFilesClick) },
                    onNewTabClick = { captureAndRun(onNewTab) },
                    onTabsClick = { captureAndRun(onOpenTabs) }
                )
            }
        }
    }
}

/* ==================== Find In Page Top Bar & Match Tick Strip ==================== */

@Composable
private fun FindInPageTopBar(
    query: String,
    activeIndex: Int,
    totalMatches: Int,
    isIncognito: Boolean,
    onQueryChange: (String) -> Unit,
    onFindPrevious: () -> Unit,
    onFindNext: () -> Unit,
    onClose: () -> Unit
) {
    val bg = if (isIncognito) WebIncognitoBg else FindBarBgLight
    val ink = if (isIncognito) WebIncognitoInk else WebLightInk
    val hintInk = if (isIncognito) WebIncognitoSubtleInk else Color(0xFF434B4E)
    val divider = if (isIncognito) Color(0xFF3C4043) else FindDividerColor
    val hasMatches = totalMatches > 0
    val arrowTint = if (hasMatches) ink else FindArrowDisabled
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Surface(
        color = bg,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("find_in_page_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(58.dp)
                    .padding(start = 18.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Find in page",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 17.sp,
                            color = hintInk
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 17.sp,
                            color = ink
                        ),
                        cursorBrush = SolidColor(FindCursorTeal),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onFindNext() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("find_in_page_input")
                    )
                }

                if (query.isNotEmpty()) {
                    Text(
                        text = "$activeIndex/$totalMatches",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 16.sp,
                        color = hintInk,
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .testTag("find_in_page_counter")
                    )
                }

                // Vertical hairline divider matching Chromium Find bar
                Box(
                    modifier = Modifier
                        .width(0.8.dp)
                        .height(30.dp)
                        .background(divider)
                )

                IconButton(
                    onClick = onFindPrevious,
                    enabled = hasMatches,
                    modifier = Modifier
                        .semantics { contentDescription = "Previous match" }
                        .testTag("find_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = null,
                        tint = arrowTint,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = onFindNext,
                    enabled = hasMatches,
                    modifier = Modifier
                        .semantics { contentDescription = "Next match" }
                        .testTag("find_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = arrowTint,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .semantics { contentDescription = "Close find in page" }
                        .testTag("find_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = ink,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = divider)
        }
    }
}

@Composable
private fun FindMatchesTickStrip(
    tickFractions: List<Float>,
    activeIndex: Int,
    totalMatches: Int,
    onJumpToFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeFrac = remember(tickFractions, activeIndex, totalMatches) {
        if (totalMatches <= 0 || tickFractions.isEmpty()) -1f
        else {
            val mappedIdx = ((activeIndex - 1).coerceAtLeast(0) * tickFractions.size / totalMatches)
                .coerceIn(0, tickFractions.lastIndex)
            tickFractions[mappedIdx]
        }
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(38.dp)
            .background(FindTickStripBg)
            .pointerInput(totalMatches) {
                detectTapGestures { offset ->
                    if (size.height > 0) {
                        onJumpToFraction((offset.y / size.height).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(totalMatches) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    if (size.height > 0) {
                        onJumpToFraction((change.position.y / size.height).coerceIn(0f, 1f))
                    }
                }
            }
            .testTag("find_match_tick_strip")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Left hairline border matching image_25dd41a6.png
            drawLine(
                color = FindTickStripLine,
                start = Offset(0f, 0f),
                end = Offset(0f, size.height),
                strokeWidth = 1.dp.toPx()
            )
            val tickH = 3.2.dp.toPx()
            val cr = CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())

            // Draw yellow ticks for all matches
            tickFractions.forEach { frac ->
                val y = (frac * (size.height - tickH)).coerceIn(0f, size.height - tickH)
                drawRoundRect(
                    color = FindTickYellow,
                    topLeft = Offset(0f, y),
                    size = Size(size.width, tickH),
                    cornerRadius = cr
                )
                drawRoundRect(
                    color = FindTickYellowBorder,
                    topLeft = Offset(0f, y),
                    size = Size(size.width, tickH),
                    cornerRadius = cr,
                    style = Stroke(width = 0.7.dp.toPx())
                )
            }

            // Highlight active match tick in bright orange on top
            if (activeFrac >= 0f) {
                val activeH = 4.5.dp.toPx()
                val y = (activeFrac * (size.height - activeH)).coerceIn(0f, size.height - activeH)
                drawRoundRect(
                    color = FindTickOrange,
                    topLeft = Offset(0f, y),
                    size = Size(size.width, activeH),
                    cornerRadius = cr
                )
                drawRoundRect(
                    color = FindTickOrangeBorder,
                    topLeft = Offset(0f, y),
                    size = Size(size.width, activeH),
                    cornerRadius = cr,
                    style = Stroke(width = 0.9.dp.toPx())
                )
            }
        }
    }
}

private fun collectMatchPositions(
    webView: WebView,
    query: String,
    onResult: (List<Float>) -> Unit
) {
    val escaped = query
        .replace("\\", "\\\\")
        .replace("'", "\\'")
        .replace("\n", "")
        .replace("\r", "")
    val js = """
        (function() {
          try {
            var q = '$escaped'.toLowerCase();
            if (!q || !document.body) return '[]';
            var h = Math.max(document.documentElement.scrollHeight, document.body.scrollHeight, 1);
            var w = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT, null, false);
            var out = [];
            var node;
            while ((node = w.nextNode()) && out.length < 180) {
              var txt = node.nodeValue;
              if (!txt || txt.toLowerCase().indexOf(q) === -1) continue;
              var el = node.parentElement;
              if (!el) continue;
              var tag = el.tagName;
              if (tag === 'SCRIPT' || tag === 'STYLE' || tag === 'NOSCRIPT') continue;
              var rect = el.getBoundingClientRect();
              if (rect.width === 0 && rect.height === 0) continue;
              var y = (rect.top + window.scrollY) / h;
              if (y >= 0 && y <= 1) out.push(Math.round(y * 1000) / 1000);
            }
            return JSON.stringify(out);
          } catch (e) { return '[]'; }
        })();
    """.trimIndent()
    runCatching {
        webView.evaluateJavascript(js) { raw ->
            val parsed = runCatching {
                val cleaned = raw?.trim()?.removePrefix("\"")?.removeSuffix("\"")
                    ?.replace("\\\"", "\"") ?: "[]"
                val arr = JSONArray(cleaned)
                buildList {
                    for (i in 0 until arr.length()) {
                        add(arr.getDouble(i).toFloat().coerceIn(0f, 1f))
                    }
                }
            }.getOrDefault(emptyList())
            onResult(parsed)
        }
    }
}

private fun formatShortOmniboxUrl(rawUrl: String): String {
    if (rawUrl.isBlank()) return ""
    return rawUrl
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
        .trimEnd('/')
}

/**
 * Opens the native Android Sharesheet (image_f8570dac.png) with page title and URL preview.
 */
fun launchNativeAndroidShare(context: Context, title: String, url: String) {
    if (url.isBlank()) return
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TITLE, title.ifBlank { url })
        putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { url })
        putExtra(Intent.EXTRA_TEXT, url)
        clipData = ClipData.newPlainText(title.ifBlank { "Link" }, url)
    }
    val chooser = Intent.createChooser(sendIntent, title.ifBlank { "Share link" }).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(chooser)
    }
}

/**
 * Captures a crisp RGB_565 thumbnail bitmap of the currently rendered WebView viewport.
 */
fun captureWebViewBitmap(webView: WebView): Bitmap? {
    if (webView.width <= 0 || webView.height <= 0) return null
    return runCatching {
        val targetWidth = 480
        val scale = targetWidth.toFloat() / webView.width.toFloat()
        val targetHeight = (webView.height * scale).toInt().coerceIn(300, 920)
        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)
        canvas.scale(scale, scale)
        webView.draw(canvas)
        bitmap
    }.getOrNull()
}
