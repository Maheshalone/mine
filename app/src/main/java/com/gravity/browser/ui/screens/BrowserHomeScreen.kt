package com.gravity.browser.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.launch
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gravity.browser.R
import com.gravity.browser.data.LargeFilesScanResult
import com.gravity.browser.data.NativeAudioPlayerController
import com.gravity.browser.data.ToolsFileCategory
import com.gravity.browser.data.ToolsStorageRepository
import com.gravity.browser.data.ToolsStorageSnapshot
import com.gravity.browser.data.VideoCleanBucket
import com.gravity.browser.data.VideoCleanScanResult
import com.gravity.browser.data.WebCacheBreakdown
import com.gravity.browser.extensions.ExtensionBrowserDelegate
import com.gravity.browser.extensions.GravityExtensionRuntime
import com.gravity.browser.model.ActiveScreen
import org.json.JSONArray
import org.json.JSONObject
import com.gravity.browser.model.BrowserStaticContent
import com.gravity.browser.model.CardOverlayStyle
import com.gravity.browser.model.DiscoverArticle
import com.gravity.browser.model.OpenTab
import com.gravity.browser.model.ShortcutItem
import com.gravity.browser.omnibox.OmniboxRequestType
import com.gravity.browser.omnibox.QueryFulfillmentTarget
import com.gravity.browser.omnibox.computeAiModeButtonState
import com.gravity.browser.toolbar.ToolbarPhoneLayout
import com.gravity.browser.toolbar.ToolbarPhoneRules
import com.gravity.browser.toolbar.ToolbarTabSwitcherState
import com.gravity.browser.ui.components.AddShortcutDialog
import com.gravity.browser.ui.components.AiModeActivationChip
import com.gravity.browser.ui.components.BrowserCloudUploadIcon
import com.gravity.browser.ui.components.BrowserFolderIcon
import com.gravity.browser.ui.components.BrowserHomeIcon
import com.gravity.browser.ui.components.BrowserMenuIcon
import android.content.Intent
import android.net.Uri
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.gravity.browser.ui.components.BrowserOverflowMenuOverlay
import com.gravity.browser.ui.components.BrowserPlusIcon
import com.gravity.browser.ui.components.ExtensionsPuzzleIcon
import com.gravity.browser.ui.components.GoogleGIcon
import com.gravity.browser.ui.components.GoogleLensIcon
import com.gravity.browser.ui.components.GravityShieldDialogOverlay
import com.gravity.browser.ui.components.ReadingModeOverlay
import com.gravity.browser.ui.components.PublisherMiniBadge
import com.gravity.browser.ui.components.ShortcutBrand
import com.gravity.browser.ui.components.ShortcutBrandGraphic
import com.gravity.browser.ui.components.ShortcutContextMenuOverlay
import com.gravity.browser.ui.components.SiteControlsOverlay
import com.gravity.browser.ui.components.TabCounterIcon
import com.gravity.browser.ui.state.MultiWindowTabCoordinator
import com.gravity.browser.ui.state.rememberBrowserStateHolder
import com.gravity.browser.ui.theme.BrowserAccentBlue
import com.gravity.browser.ui.theme.BrowserBottomBarBg
import com.gravity.browser.ui.theme.BrowserBottomBarBorder
import com.gravity.browser.ui.theme.BrowserChromiumBg
import com.gravity.browser.ui.theme.BrowserDivider
import com.gravity.browser.ui.theme.BrowserIconDefault
import com.gravity.browser.ui.theme.BrowserIconSubtle
import com.gravity.browser.ui.theme.BrowserImageHairline
import com.gravity.browser.ui.theme.BrowserInkHeadline
import com.gravity.browser.ui.theme.BrowserInkMuted
import com.gravity.browser.ui.theme.BrowserInkPrimary
import com.gravity.browser.ui.theme.BrowserInkSecondary
import com.gravity.browser.ui.theme.BrowserPureWhite
import com.gravity.browser.ui.theme.BrowserSearchPillBg
import com.gravity.browser.ui.theme.BrowserSearchPillHairline
import com.gravity.browser.ui.theme.BrowserShortcutCircleBg
import com.gravity.browser.ui.theme.InterFontFamily
import com.gravity.browser.ui.theme.PlusJakartaSansFamily
import com.gravity.browser.ui.theme.PublisherAutocarRed
import com.gravity.browser.ui.theme.ScoopBadgeBlack
import com.gravity.browser.ui.theme.ScoopBadgeYellow

@Composable
fun BrowserHomeScreen(
    windowId: Int = 1,
    initialMovedTab: OpenTab? = null,
    modifier: Modifier = Modifier
) {
    val state = rememberBrowserStateHolder(
        windowId = windowId,
        initialMovedTab = initialMovedTab
    )
    val activeTab = state.activeTab
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddShortcutDialog by remember { mutableStateOf(false) }
    var contextMenuShortcut by remember { mutableStateOf<ShortcutItem?>(null) }
    var contextMenuAnchorPx by remember { mutableStateOf(IntOffset.Zero) }
    var rootSizePx by remember { mutableStateOf(IntSize.Zero) }

    val toolsRepo = remember(context) { ToolsStorageRepository(context.applicationContext) }
    val extensionRuntime = remember(context) { GravityExtensionRuntime(context.applicationContext) }
    DisposableEffect(extensionRuntime, state) {
        extensionRuntime.browserDelegate = object : ExtensionBrowserDelegate {
            override fun getTabsJson(): String {
                val arr = JSONArray()
                val snapshot = runCatching { state.tabs.toList() }.getOrDefault(emptyList())
                snapshot.forEachIndexed { idx, tab ->
                    arr.put(
                        JSONObject().apply {
                            put("id", idx + 1)
                            put("index", idx)
                            put("active", tab.id == state.activeTabId)
                            put("incognito", tab.isIncognito)
                            put("title", tab.title)
                            put("url", tab.url.ifBlank { "about:blank" })
                            put("status", "complete")
                        }
                    )
                }
                return arr.toString()
            }

            override fun createTab(url: String, active: Boolean): Int {
                state.createNewTab(url = url, openImmediately = active)
                return state.tabs.size
            }

            override fun updateTabUrl(tabId: Int, url: String) {
                val target = state.tabs.getOrNull(tabId - 1)
                if (target != null) {
                    state.selectTab(target.id)
                }
                state.openUrlInActiveTab(url)
            }

            override fun closeTab(tabId: Int) {
                val target = state.tabs.getOrNull(tabId - 1)
                if (target != null) {
                    state.closeTab(target.id)
                }
            }

            override fun reloadActiveTab() {
                state.webViewRef?.reload()
            }

            override fun getActiveWebView(): android.webkit.WebView? = state.webViewRef
        }
        onDispose {
            extensionRuntime.browserDelegate = null
        }
    }
    val audioPlayerController = remember(context, toolsRepo) {
        NativeAudioPlayerController(context.applicationContext, toolsRepo)
    }
    val audioPlayerState by audioPlayerController.uiState.collectAsStateWithLifecycle()
    androidx.compose.runtime.DisposableEffect(audioPlayerController) {
        onDispose {
            audioPlayerController.release()
        }
    }
    var toolsSnapshot by remember { mutableStateOf(ToolsStorageSnapshot()) }
    var webCacheBreakdown by remember { mutableStateOf(WebCacheBreakdown()) }
    var largeFilesResult by remember { mutableStateOf(LargeFilesScanResult()) }
    var videosCleanResult by remember { mutableStateOf(VideoCleanScanResult()) }
    var selectedVideoBucket by remember { mutableStateOf(VideoCleanBucket.CAMERA) }
    var selectedCleanVideoIds by remember { mutableStateOf(setOf<String>()) }
    var selectedVideoAlbumFilter by remember { mutableStateOf<String?>(null) }
    var selectedImageAlbumFilter by remember { mutableStateOf<String?>(null) }
    var selectedWaCategory by remember { mutableStateOf(ToolsFileCategory.IMAGES) }
    var whatsAppReturnScreen by remember { mutableStateOf(ActiveScreen.TOOLS) }
    var whatsAppFilesReturnScreen by remember { mutableStateOf(ActiveScreen.TOOLS) }
    var isPlayingToolsAudio by remember { mutableStateOf(false) }
    var playingToolsAudioName by remember { mutableStateOf<String?>(null) }

    fun showToast(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    fun refreshToolsSnapshot() {
        coroutineScope.launch {
            toolsSnapshot = toolsRepo.loadSnapshot()
        }
    }

    LaunchedEffect(state.activeScreen) {
        if (state.activeScreen in setOf(
                ActiveScreen.TOOLS,
                ActiveScreen.STATUS_SAVER,
                ActiveScreen.STATUS_RECENT,
                ActiveScreen.STATUS_SAVED,
                ActiveScreen.WHATSAPP_CLEAN_RESULT,
                ActiveScreen.WHATSAPP_FILES
            )
        ) {
            toolsSnapshot = toolsRepo.loadSnapshot()
        }
    }

    DisposableEffect(toolsRepo) {
        onDispose { toolsRepo.stopAudio() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BrowserChromiumBg)
            .onSizeChanged { rootSizePx = it }
    ) {
        when (state.activeScreen) {
            ActiveScreen.EXTENSIONS -> {
                ExtensionsScreen(
                    runtime = extensionRuntime,
                    activePageUrl = state.webViewRef?.url?.takeIf { it.isNotBlank() } ?: activeTab?.url,
                    onBack = { state.activeScreen = ActiveScreen.HOME_OR_WEB },
                    onReloadActiveTab = { state.webViewRef?.reload() },
                    onShowToast = { msg -> showToast(msg) }
                )
            }

            ActiveScreen.SETTINGS -> {
                SettingsScreen(
                    selectedSearchEngineName = state.activeSearchEngine.name,
                    onOpenSearchEngine = { state.activeScreen = ActiveScreen.SEARCH_ENGINE },
                    onOpenPrivacySecurity = { state.activeScreen = ActiveScreen.PRIVACY_SECURITY },
                    onBack = { state.activeScreen = ActiveScreen.HOME_OR_WEB }
                )
            }

            ActiveScreen.SEARCH_ENGINE -> {
                SearchEngineScreen(
                    searchEngines = state.searchEngines,
                    selectedEngineId = state.selectedSearchEngineId,
                    onSelectEngine = { engine ->
                        state.selectSearchEngine(engine)
                        showToast("Search engine set to ${engine.name}")
                    },
                    onOpenManageEngines = {
                        state.activeScreen = ActiveScreen.MANAGE_SEARCH_ENGINES
                    },
                    onBack = { state.activeScreen = ActiveScreen.SETTINGS }
                )
            }

            ActiveScreen.MANAGE_SEARCH_ENGINES -> {
                ManageSearchEnginesScreen(
                    searchEngines = state.searchEngines,
                    selectedEngineId = state.selectedSearchEngineId,
                    onSelectEngine = { engine ->
                        state.selectSearchEngine(engine)
                        showToast("Search engine set to ${engine.name}")
                    },
                    onAddCustomEngine = { name, domain, template ->
                        val err = state.addCustomSearchEngine(name, domain, template)
                        if (err == null) showToast("Added $name")
                        err
                    },
                    onDeleteCustomEngine = { id ->
                        state.deleteCustomSearchEngine(id)
                        showToast("Removed search engine")
                    },
                    onBack = { state.activeScreen = ActiveScreen.SEARCH_ENGINE }
                )
            }

            ActiveScreen.PRIVACY_SECURITY -> {
                PrivacySecurityScreen(
                    settings = state.privacySettings,
                    onUpdateSettings = { updated -> state.updatePrivacySettings(updated) },
                    onClearBrowsingData = { history, cookies, cache, siteData ->
                        state.clearBrowsingDataSelective(history, cookies, cache, siteData)
                        showToast("Browsing data deleted")
                    },
                    onBack = { state.activeScreen = ActiveScreen.SETTINGS }
                )
            }

            ActiveScreen.HISTORY -> {
                HistoryScreen(
                    historyItems = state.history,
                    onClose = { state.activeScreen = ActiveScreen.HOME_OR_WEB },
                    onOpenUrl = { url -> state.openUrlInActiveTab(url) },
                    onRemoveItem = { id -> state.removeHistoryItem(id) },
                    onDeleteBrowsingData = { state.clearBrowsingData() }
                )
            }

            ActiveScreen.DOWNLOADS -> {
                DownloadsScreen(
                    onClose = { state.activeScreen = ActiveScreen.HOME_OR_WEB },
                    onOpenSettings = { state.activeScreen = ActiveScreen.SETTINGS }
                )
            }

            ActiveScreen.TOOLS -> {
                ToolsScreen(
                    snapshot = toolsSnapshot,
                    tabCount = state.tabs.size,
                    isIncognito = activeTab?.isIncognito == true,
                    isPlayingAudio = isPlayingToolsAudio,
                    playingAudioName = playingToolsAudioName,
                    onBackHome = { state.activeScreen = ActiveScreen.HOME_OR_WEB },
                    onNewTab = { state.createNewTab() },
                    onOpenTabs = { state.openTabsScreen() },
                    onOpenSettings = { state.activeScreen = ActiveScreen.SETTINGS },
                    onOpenSearch = { state.showSearchOverlay = true },
                    onOpenStatusSaver = { state.activeScreen = ActiveScreen.STATUS_SAVER },
                    onOpenDownloads = { state.activeScreen = ActiveScreen.DOWNLOADS },
                    onOpenFileManagerRecent = { state.activeScreen = ActiveScreen.FILE_MANAGER_RECENT },
                    onOpenHistory = { state.activeScreen = ActiveScreen.HISTORY },
                    onOpenWhatsAppScan = {
                        whatsAppReturnScreen = ActiveScreen.TOOLS
                        state.activeScreen = ActiveScreen.WHATSAPP_CLEAN_SCAN
                    },
                    onOpenLargeFilesScan = {
                        state.activeScreen = ActiveScreen.LARGE_FILES_SCAN
                    },
                    onOpenVideosCleanScan = {
                        selectedCleanVideoIds = emptySet()
                        state.activeScreen = ActiveScreen.VIDEOS_CLEAN_SCAN
                    },
                    onOpenMusicLibrary = {
                        state.activeScreen = ActiveScreen.MUSIC_LIBRARY
                    },
                    onOpenFileManagerVideos = {
                        selectedVideoAlbumFilter = null
                        state.activeScreen = ActiveScreen.FILE_MANAGER_VIDEOS
                    },
                    onOpenFileManagerImages = {
                        selectedImageAlbumFilter = null
                        state.activeScreen = ActiveScreen.FILE_MANAGER_IMAGES
                    },
                    onOpenFileManagerApps = {
                        state.activeScreen = ActiveScreen.FILE_MANAGER_APPS
                    },
                    onOpenFileManagerZips = {
                        state.activeScreen = ActiveScreen.FILE_MANAGER_ZIPPED
                    },
                    onOpenFileManagerPages = {
                        state.activeScreen = ActiveScreen.FILE_MANAGER_PAGES
                    },
                    onOpenFileManagerInstagram = {
                        state.activeScreen = ActiveScreen.FILE_MANAGER_INSTAGRAM
                    },
                    onOpenFileManagerOthers = {
                        state.activeScreen = ActiveScreen.FILE_MANAGER_OTHERS
                    },
                    onOpenFileManagerStorage = {
                        state.activeScreen = ActiveScreen.FILE_MANAGER_STORAGE
                    },
                    onOpenWhatsAppFilesCategory = { category ->
                        whatsAppReturnScreen = ActiveScreen.TOOLS
                        whatsAppFilesReturnScreen = ActiveScreen.TOOLS
                        selectedWaCategory = category
                        state.activeScreen = ActiveScreen.WHATSAPP_FILES
                    },
                    onToggleAudio = { uri, displayName ->
                        if (uri != null) {
                            toolsRepo.toggleAudioPlayback(
                                uri = uri,
                                onStateChanged = { playing, _ ->
                                    isPlayingToolsAudio = playing
                                    playingToolsAudioName = if (playing) displayName else null
                                },
                                onError = { msg -> showToast(msg) }
                            )
                        }
                    },
                    onCleanJunk = {
                        coroutineScope.launch {
                            val freed = toolsRepo.cleanAppJunk()
                            toolsSnapshot = toolsRepo.loadSnapshot()
                            showToast("Cleaned ${ToolsStorageRepository.formatBytes(freed)} junk files")
                        }
                    },
                    onCleanWebCache = {
                        state.activeScreen = ActiveScreen.WEB_CACHE_SCAN
                    },
                    onRefresh = { refreshToolsSnapshot() },
                    onConnectStatusFolder = { uri ->
                        toolsRepo.persistTreePermission(uri, isStatusFolder = true)
                        refreshToolsSnapshot()
                        showToast("Connected WhatsApp Status folder")
                    },
                    onConnectWhatsAppFolder = { uri ->
                        toolsRepo.persistTreePermission(uri, isStatusFolder = false)
                        refreshToolsSnapshot()
                        showToast("Connected WhatsApp folder")
                    }
                )
            }

            ActiveScreen.FILE_MANAGER_RECENT -> {
                FileManagerRecentScreen(
                    snapshot = toolsSnapshot,
                    toolsRepo = toolsRepo,
                    onBack = { state.activeScreen = ActiveScreen.TOOLS },
                    onRefreshStorage = { refreshToolsSnapshot() },
                    onPlayAudio = { uri, displayName ->
                        toolsRepo.toggleAudioPlayback(
                            uri = uri,
                            onStateChanged = { playing, _ ->
                                isPlayingToolsAudio = playing
                                playingToolsAudioName = if (playing) displayName else null
                            },
                            onError = { msg -> showToast(msg) }
                        )
                    }
                )
            }

            ActiveScreen.WEB_CACHE_SCAN -> {
                WebCacheScanScreen(
                    onPerformScan = { toolsRepo.scanWebCacheBreakdown() },
                    onScanComplete = { breakdown ->
                        webCacheBreakdown = breakdown
                        state.activeScreen = ActiveScreen.WEB_CACHE_RESULT
                    },
                    onBack = { state.activeScreen = ActiveScreen.TOOLS }
                )
            }

            ActiveScreen.WEB_CACHE_RESULT -> {
                WebCacheResultScreen(
                    breakdown = webCacheBreakdown,
                    historyCount = state.history.size,
                    onBack = { state.activeScreen = ActiveScreen.TOOLS },
                    onExecuteCleanup = { selection ->
                        val bytesBefore = selection.selectedBytes(webCacheBreakdown)
                        if (selection.browsingHistory || selection.cookies || selection.siteData) {
                            state.clearBrowsingDataSelective(
                                clearHistory = selection.browsingHistory,
                                clearCookies = selection.cookies,
                                clearCache = selection.cachedImages || selection.cachedVideos,
                                clearSiteData = selection.siteData
                            )
                        }
                        val updated = toolsRepo.cleanWebCacheSelective(
                            webView = state.webViewRef,
                            cleanVideos = selection.cachedVideos,
                            cleanImages = selection.cachedImages,
                            cleanSystemData = selection.systemData,
                            cleanSiteData = selection.siteData,
                            cleanInputRecord = selection.inputRecord,
                            cleanCookies = selection.cookies,
                            cleanSavedPasswords = selection.savedPasswords
                        )
                        webCacheBreakdown = updated
                        toolsSnapshot = toolsRepo.loadSnapshot()
                        val freedLabel = if (bytesBefore > 0L) {
                            "Cleaned up ${ToolsStorageRepository.formatBytesExact(bytesBefore)}"
                        } else {
                            "Cleaned selected browser data"
                        }
                        showToast(freedLabel)
                        updated
                    }
                )
            }

            ActiveScreen.LARGE_FILES_SCAN -> {
                LargeFilesScanScreen(
                    onPerformScan = { toolsRepo.scanLargeFiles() },
                    onScanComplete = { result ->
                        largeFilesResult = result
                        state.activeScreen = ActiveScreen.LARGE_FILES_RESULT
                    },
                    onBack = { state.activeScreen = ActiveScreen.TOOLS }
                )
            }

            ActiveScreen.LARGE_FILES_RESULT -> {
                LargeFilesResultScreen(
                    scanResult = largeFilesResult,
                    onBack = { state.activeScreen = ActiveScreen.TOOLS },
                    onOpenLargeMedia = { state.activeScreen = ActiveScreen.LARGE_MEDIA_FILES },
                    onConnectStorageFolder = { uri ->
                        toolsRepo.persistLargeFilesFolder(uri)
                        state.activeScreen = ActiveScreen.LARGE_FILES_SCAN
                    },
                    onOpenFile = { file ->
                        val openIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(file.uri, file.mimeType)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching {
                            context.startActivity(openIntent)
                        }.onFailure {
                            showToast("No app found to open ${file.name}")
                        }
                    },
                    onDeleteFiles = { files ->
                        val bytesBefore = files.sumOf { it.sizeBytes }
                        val deleted = toolsRepo.deleteWhatsAppFiles(files)
                        val refreshed = toolsRepo.scanLargeFiles()
                        largeFilesResult = refreshed
                        toolsSnapshot = toolsRepo.loadSnapshot()
                        showToast(
                            if (deleted > 0) {
                                "Cleaned up ${ToolsStorageRepository.formatBytesExact(bytesBefore)} ($deleted files)"
                            } else {
                                "Could not delete selected files"
                            }
                        )
                        refreshed
                    }
                )
            }

            ActiveScreen.LARGE_MEDIA_FILES -> {
                LargeMediaFilesScreen(
                    scanResult = largeFilesResult,
                    onBack = { state.activeScreen = ActiveScreen.LARGE_FILES_RESULT },
                    onConnectStorageFolder = { uri ->
                        toolsRepo.persistLargeFilesFolder(uri)
                        state.activeScreen = ActiveScreen.LARGE_FILES_SCAN
                    },
                    onDeleteFiles = { files ->
                        val bytesBefore = files.sumOf { it.sizeBytes }
                        val deleted = toolsRepo.deleteWhatsAppFiles(files)
                        val refreshed = toolsRepo.scanLargeFiles()
                        largeFilesResult = refreshed
                        toolsSnapshot = toolsRepo.loadSnapshot()
                        showToast(
                            if (deleted > 0) {
                                "Cleaned up ${ToolsStorageRepository.formatBytesExact(bytesBefore)} ($deleted files)"
                            } else {
                                "Could not delete selected files"
                            }
                        )
                        refreshed
                    }
                )
            }

            ActiveScreen.VIDEOS_CLEAN_SCAN -> {
                VideosScanScreen(
                    onPerformScan = { toolsRepo.scanVideosByCategory() },
                    onScanComplete = { result ->
                        videosCleanResult = result
                        selectedCleanVideoIds = emptySet()
                        state.activeScreen = ActiveScreen.VIDEOS_CLEAN_RESULT
                    },
                    onBack = { state.activeScreen = ActiveScreen.TOOLS }
                )
            }

            ActiveScreen.VIDEOS_CLEAN_RESULT -> {
                VideosResultScreen(
                    scanResult = videosCleanResult,
                    selectedVideoIds = selectedCleanVideoIds,
                    onBack = { state.activeScreen = ActiveScreen.TOOLS },
                    onOpenBucket = { bucket ->
                        selectedVideoBucket = bucket
                        state.activeScreen = ActiveScreen.VIDEOS_CLEAN_CATEGORY_GRID
                    },
                    onConnectStorageFolder = { uri ->
                        toolsRepo.persistLargeFilesFolder(uri)
                        state.activeScreen = ActiveScreen.VIDEOS_CLEAN_SCAN
                    },
                    onDeleteSelected = { files ->
                        val bytesBefore = files.sumOf { it.sizeBytes }
                        val deleted = toolsRepo.deleteWhatsAppFiles(files)
                        val refreshed = toolsRepo.scanVideosByCategory()
                        videosCleanResult = refreshed
                        selectedCleanVideoIds = emptySet()
                        toolsSnapshot = toolsRepo.loadSnapshot()
                        showToast(
                            if (deleted > 0) {
                                "Cleaned up ${ToolsStorageRepository.formatBytesExact(bytesBefore)} ($deleted videos)"
                            } else {
                                "Could not delete selected videos"
                            }
                        )
                        refreshed
                    }
                )
            }

            ActiveScreen.VIDEOS_CLEAN_CATEGORY_GRID -> {
                VideoCategoryGridScreen(
                    bucket = selectedVideoBucket,
                    videos = videosCleanResult.filesFor(selectedVideoBucket),
                    selectedVideoIds = selectedCleanVideoIds,
                    onToggleSelect = { id ->
                        selectedCleanVideoIds = if (id in selectedCleanVideoIds) {
                            selectedCleanVideoIds - id
                        } else {
                            selectedCleanVideoIds + id
                        }
                    },
                    onToggleSelectAll = { bucketIds ->
                        val allAlreadySelected = bucketIds.isNotEmpty() && bucketIds.all { it in selectedCleanVideoIds }
                        selectedCleanVideoIds = if (allAlreadySelected) {
                            selectedCleanVideoIds - bucketIds.toSet()
                        } else {
                            selectedCleanVideoIds + bucketIds.toSet()
                        }
                    },
                    onBack = { state.activeScreen = ActiveScreen.VIDEOS_CLEAN_RESULT },
                    onOpenVideo = { file ->
                        val openIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(file.uri, file.mimeType)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching {
                            context.startActivity(openIntent)
                        }.onFailure {
                            showToast("No app found to play ${file.name}")
                        }
                    },
                    onConnectStorageFolder = { uri ->
                        toolsRepo.persistLargeFilesFolder(uri)
                        state.activeScreen = ActiveScreen.VIDEOS_CLEAN_SCAN
                    },
                    onDeleteSelected = { files ->
                        val bytesBefore = files.sumOf { it.sizeBytes }
                        val deletedIds = files.map { it.id }.toSet()
                        val deleted = toolsRepo.deleteWhatsAppFiles(files)
                        val refreshed = toolsRepo.scanVideosByCategory()
                        videosCleanResult = refreshed
                        selectedCleanVideoIds = selectedCleanVideoIds - deletedIds
                        toolsSnapshot = toolsRepo.loadSnapshot()
                        showToast(
                            if (deleted > 0) {
                                "Cleaned up ${ToolsStorageRepository.formatBytesExact(bytesBefore)} ($deleted videos)"
                            } else {
                                "Could not delete selected videos"
                            }
                        )
                    }
                )
            }

            ActiveScreen.MUSIC_LIBRARY -> {
                MusicLibraryScreen(
                    controller = audioPlayerController,
                    onBack = { state.activeScreen = ActiveScreen.TOOLS },
                    onOpenNowPlaying = { state.activeScreen = ActiveScreen.MUSIC_NOW_PLAYING },
                    onOpenSelectSongs = { state.activeScreen = ActiveScreen.MUSIC_SELECT_SONGS },
                    onOpenMusicSettings = { state.activeScreen = ActiveScreen.MUSIC_SETTINGS },
                    onShowToast = { msg -> showToast(msg) }
                )
            }

            ActiveScreen.MUSIC_NOW_PLAYING -> {
                MusicNowPlayingScreen(
                    controller = audioPlayerController,
                    onCollapse = { state.activeScreen = ActiveScreen.MUSIC_LIBRARY },
                    onShowToast = { msg -> showToast(msg) }
                )
            }

            ActiveScreen.MUSIC_SELECT_SONGS -> {
                MusicSelectSongsScreen(
                    controller = audioPlayerController,
                    onBack = { state.activeScreen = ActiveScreen.MUSIC_LIBRARY },
                    onShowToast = { msg -> showToast(msg) }
                )
            }

            ActiveScreen.MUSIC_SETTINGS -> {
                MusicSettingsScreen(
                    controller = audioPlayerController,
                    onBack = { state.activeScreen = ActiveScreen.MUSIC_LIBRARY },
                    onShowToast = { msg -> showToast(msg) }
                )
            }

            ActiveScreen.FILE_MANAGER_VIDEOS -> {
                FileManagerVideosHubScreen(
                    toolsRepo = toolsRepo,
                    onBack = { state.activeScreen = ActiveScreen.TOOLS },
                    onOpenAllVideos = { albumName ->
                        selectedVideoAlbumFilter = albumName
                        state.activeScreen = ActiveScreen.FILE_MANAGER_VIDEOS_ALL
                    },
                    onShowToast = { msg -> showToast(msg) }
                )
            }

            ActiveScreen.FILE_MANAGER_VIDEOS_ALL -> {
                FileManagerVideosAllScreen(
                    toolsRepo = toolsRepo,
                    albumFilter = selectedVideoAlbumFilter,
                    onBack = { state.activeScreen = ActiveScreen.FILE_MANAGER_VIDEOS },
                    onShowToast = { msg -> showToast(msg) }
                )
            }

            ActiveScreen.FILE_MANAGER_IMAGES -> {
                FileManagerImagesHubScreen(
                    toolsRepo = toolsRepo,
                    onBack = { state.activeScreen = ActiveScreen.TOOLS },
                    onOpenAllImages = { albumName ->
                        selectedImageAlbumFilter = albumName
                        state.activeScreen = ActiveScreen.FILE_MANAGER_IMAGES_ALL
                    },
                    onShowToast = { msg -> showToast(msg) }
                )
            }

            ActiveScreen.FILE_MANAGER_IMAGES_ALL -> {
                FileManagerImagesAllScreen(
                    toolsRepo = toolsRepo,
                    albumFilter = selectedImageAlbumFilter,
                    onBack = { state.activeScreen = ActiveScreen.FILE_MANAGER_IMAGES },
                    onShowToast = { msg -> showToast(msg) }
                )
            }

            ActiveScreen.FILE_MANAGER_APPS -> {
                FileManagerAppsScreen(
                    toolsRepo = toolsRepo,
                    onBack = { state.activeScreen = ActiveScreen.TOOLS },
                    onRefreshStorage = { refreshToolsSnapshot() },
                    onShowToast = { msg -> showToast(msg) }
                )
            }

            ActiveScreen.FILE_MANAGER_ZIPPED -> {
                FileManagerZippedScreen(
                    toolsRepo = toolsRepo,
                    onBack = { state.activeScreen = ActiveScreen.TOOLS },
                    onRefreshStorage = { refreshToolsSnapshot() },
                    onShowToast = { msg -> showToast(msg) }
                )
            }

            ActiveScreen.FILE_MANAGER_PAGES -> {
                FileManagerPagesScreen(
                    toolsRepo = toolsRepo,
                    onBack = { state.activeScreen = ActiveScreen.TOOLS },
                    onRefreshStorage = { refreshToolsSnapshot() },
                    onShowToast = { msg -> showToast(msg) }
                )
            }

            ActiveScreen.FILE_MANAGER_INSTAGRAM -> {
                FileManagerInstagramScreen(
                    toolsRepo = toolsRepo,
                    onBack = { state.activeScreen = ActiveScreen.TOOLS },
                    onRefreshStorage = { refreshToolsSnapshot() },
                    onShowToast = { msg -> showToast(msg) }
                )
            }

            ActiveScreen.FILE_MANAGER_OTHERS -> {
                FileManagerOthersScreen(
                    toolsRepo = toolsRepo,
                    onBack = { state.activeScreen = ActiveScreen.TOOLS },
                    onRefreshStorage = { refreshToolsSnapshot() },
                    onShowToast = { msg -> showToast(msg) }
                )
            }

            ActiveScreen.FILE_MANAGER_STORAGE -> {
                FileManagerStorageScreen(
                    toolsRepo = toolsRepo,
                    onBack = { state.activeScreen = ActiveScreen.TOOLS },
                    onRefreshStorage = { refreshToolsSnapshot() },
                    onShowToast = { msg -> showToast(msg) }
                )
            }

            ActiveScreen.STATUS_SAVER -> {
                StatusSaverHubScreen(
                    snapshot = toolsSnapshot,
                    onBack = { state.activeScreen = ActiveScreen.TOOLS },
                    onConnectStatusFolder = { uri ->
                        toolsRepo.persistTreePermission(uri, isStatusFolder = true)
                        refreshToolsSnapshot()
                        showToast("Connected WhatsApp Status folder")
                    },
                    onSaveAll = {
                        coroutineScope.launch {
                            val saved = toolsRepo.saveAllStatuses(toolsSnapshot.unsavedStatuses)
                            toolsSnapshot = toolsRepo.loadSnapshot()
                            showToast(if (saved > 0) "Saved $saved statuses" else "All statuses already saved")
                        }
                    },
                    onOpenRecentStatuses = { state.activeScreen = ActiveScreen.STATUS_RECENT },
                    onOpenSavedStatuses = { state.activeScreen = ActiveScreen.STATUS_SAVED },
                    onOpenCleanWhatsApp = {
                        whatsAppReturnScreen = ActiveScreen.STATUS_SAVER
                        state.activeScreen = ActiveScreen.WHATSAPP_CLEAN_SCAN
                    },
                    onOpenWhatsAppFiles = {
                        whatsAppReturnScreen = ActiveScreen.STATUS_SAVER
                        whatsAppFilesReturnScreen = ActiveScreen.STATUS_SAVER
                        selectedWaCategory = ToolsFileCategory.IMAGES
                        state.activeScreen = ActiveScreen.WHATSAPP_FILES
                    },
                    onRefresh = { refreshToolsSnapshot() }
                )
            }

            ActiveScreen.STATUS_RECENT -> {
                StatusMediaListScreen(
                    title = "Statuses within 24 hours",
                    items = toolsSnapshot.recentStatuses,
                    isSavedScreen = false,
                    whatsAppTotalBytes = toolsSnapshot.totalWhatsAppBytes,
                    onBack = { state.activeScreen = ActiveScreen.STATUS_SAVER },
                    onSaveItem = { item ->
                        coroutineScope.launch {
                            val ok = toolsRepo.saveStatus(item)
                            toolsSnapshot = toolsRepo.loadSnapshot()
                            showToast(if (ok) "Status saved" else "Could not save status")
                        }
                    },
                    onDeleteSavedItem = {},
                    onShareItem = { item ->
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = item.mimeType
                            putExtra(Intent.EXTRA_STREAM, item.uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(shareIntent, "Share status"))
                        }.onFailure {
                            showToast("No app available to share")
                        }
                    },
                    onCleanClick = { state.activeScreen = ActiveScreen.WHATSAPP_CLEAN_SCAN },
                    onSelectStatusFolder = { uri ->
                        toolsRepo.persistTreePermission(uri, isStatusFolder = true)
                        refreshToolsSnapshot()
                    }
                )
            }

            ActiveScreen.STATUS_SAVED -> {
                StatusMediaListScreen(
                    title = "Saved statuses",
                    items = toolsSnapshot.savedStatuses,
                    isSavedScreen = true,
                    whatsAppTotalBytes = toolsSnapshot.totalWhatsAppBytes,
                    onBack = { state.activeScreen = ActiveScreen.STATUS_SAVER },
                    onSaveItem = {},
                    onDeleteSavedItem = { item ->
                        coroutineScope.launch {
                            val ok = toolsRepo.deleteSavedStatus(item)
                            toolsSnapshot = toolsRepo.loadSnapshot()
                            showToast(if (ok) "Deleted saved status" else "Could not delete status")
                        }
                    },
                    onShareItem = { item ->
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = item.mimeType
                            putExtra(Intent.EXTRA_STREAM, item.uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(shareIntent, "Share status"))
                        }.onFailure {
                            showToast("No app available to share")
                        }
                    },
                    onCleanClick = {
                        whatsAppReturnScreen = ActiveScreen.STATUS_SAVER
                        state.activeScreen = ActiveScreen.WHATSAPP_CLEAN_SCAN
                    },
                    onSelectStatusFolder = { uri ->
                        toolsRepo.persistTreePermission(uri, isStatusFolder = true)
                        refreshToolsSnapshot()
                    }
                )
            }

            ActiveScreen.WHATSAPP_CLEAN_SCAN -> {
                WhatsAppScanScreen(
                    onPerformScan = { onProgress ->
                        toolsRepo.runWhatsAppScan(onProgress = onProgress)
                    },
                    onScanComplete = { scanned ->
                        coroutineScope.launch {
                            toolsSnapshot = toolsRepo.loadSnapshot().copy(whatsAppFiles = scanned)
                            state.activeScreen = ActiveScreen.WHATSAPP_CLEAN_RESULT
                        }
                    },
                    onBack = { state.activeScreen = whatsAppReturnScreen }
                )
            }

            ActiveScreen.WHATSAPP_CLEAN_RESULT -> {
                WhatsAppCleanResultScreen(
                    snapshot = toolsSnapshot,
                    onBack = { state.activeScreen = whatsAppReturnScreen },
                    onConnectWhatsAppFolder = { uri ->
                        toolsRepo.persistTreePermission(uri, isStatusFolder = false)
                        state.activeScreen = ActiveScreen.WHATSAPP_CLEAN_SCAN
                    },
                    onOpenCategory = { category ->
                        whatsAppFilesReturnScreen = ActiveScreen.WHATSAPP_CLEAN_RESULT
                        selectedWaCategory = category
                        state.activeScreen = ActiveScreen.WHATSAPP_FILES
                    },
                    onDeleteFiles = { files ->
                        val bytesBefore = files.sumOf { it.sizeBytes }
                        val deleted = toolsRepo.deleteWhatsAppFiles(files)
                        toolsSnapshot = toolsRepo.loadSnapshot()
                        showToast(
                            if (deleted > 0) {
                                "Cleaned $deleted files (${ToolsStorageRepository.formatBytesExact(bytesBefore)})"
                            } else {
                                "Could not delete selected files"
                            }
                        )
                    }
                )
            }

            ActiveScreen.WHATSAPP_FILES -> {
                WhatsAppFilesScreen(
                    snapshot = toolsSnapshot,
                    initialCategory = selectedWaCategory,
                    onBack = { state.activeScreen = whatsAppFilesReturnScreen },
                    onConnectWhatsAppFolder = { uri ->
                        toolsRepo.persistTreePermission(uri, isStatusFolder = false)
                        refreshToolsSnapshot()
                        showToast("Connected WhatsApp folder")
                    },
                    onOpenFile = { file ->
                        if (file.category == ToolsFileCategory.AUDIO || file.category == ToolsFileCategory.VOICE_NOTES) {
                            toolsRepo.toggleAudioPlayback(
                                uri = file.uri,
                                onStateChanged = { playing, _ ->
                                    isPlayingToolsAudio = playing
                                    playingToolsAudioName = if (playing) file.name else null
                                },
                                onError = { msg -> showToast(msg) }
                            )
                            showToast("Playing ${file.name}")
                        } else {
                            val openIntent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(file.uri, file.mimeType)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            runCatching {
                                context.startActivity(openIntent)
                            }.onFailure {
                                showToast("No app found to open ${file.name}")
                            }
                        }
                    },
                    onDeleteFiles = { files ->
                        val bytesBefore = files.sumOf { it.sizeBytes }
                        val deleted = toolsRepo.deleteWhatsAppFiles(files)
                        toolsSnapshot = toolsRepo.loadSnapshot()
                        showToast(
                            if (deleted > 0) {
                                "Cleaned $deleted files (${ToolsStorageRepository.formatBytesExact(bytesBefore)})"
                            } else {
                                "Could not delete selected files"
                            }
                        )
                    }
                )
            }

            ActiveScreen.TABS -> {
                TabsScreen(
                    tabs = state.tabs,
                    tabGroups = state.tabGroups,
                    inactiveTabs = state.inactiveTabs,
                    activeTabId = state.activeTabId,
                    onBack = { state.activeScreen = ActiveScreen.HOME_OR_WEB },
                    onSelectTab = { id -> state.selectTab(id) },
                    onCloseTab = { id -> state.closeTab(id) },
                    onCloseTabs = { ids -> state.closeTabs(ids) },
                    onCloseAllTabs = { state.closeAllTabs() },
                    onNewTab = { state.createNewTab() },
                    onNewIncognitoTab = { state.createNewTab(isIncognito = true) },
                    onCreateGroupForTabs = { ids, title -> state.createGroupForTabs(ids, title) },
                    onOpenHistory = { state.activeScreen = ActiveScreen.HISTORY },
                    onDeleteBrowsingData = { state.clearBrowsingData() },
                    onOpenSettings = { state.activeScreen = ActiveScreen.SETTINGS },
                    hasOtherWindow = MultiWindowTabCoordinator.getOtherWindowIds(state.windowId).isNotEmpty(),
                    onMoveTabsToOtherWindow = { ids ->
                        var lastMsg = ""
                        for (id in ids) {
                            lastMsg = MultiWindowTabCoordinator.moveTabToOtherOrNewWindow(
                                context = context,
                                sourceWindowId = state.windowId,
                                tabId = id
                            )
                        }
                        if (lastMsg.isNotBlank()) showToast(lastMsg)
                    }
                )
            }

            ActiveScreen.RECENT_TABS -> {
                RecentTabsScreen(
                    items = state.recentlyClosed,
                    tabCount = state.tabs.size,
                    onBack = { state.activeScreen = ActiveScreen.HOME_OR_WEB },
                    onSearchClick = { state.showSearchOverlay = true },
                    onRestoreTab = { item -> state.restoreRecentlyClosedTab(item) },
                    onShowFullHistory = { state.activeScreen = ActiveScreen.HISTORY },
                    onHomeClick = { state.goHomeInActiveTab() },
                    onNewTabClick = { state.createNewTab() },
                    onTabsClick = { state.openTabsScreen() },
                    onMoreClick = { state.showOverflowMenu = true },
                    onExtensionsClick = { state.activeScreen = ActiveScreen.EXTENSIONS }
                )
            }

            ActiveScreen.HOME_OR_WEB -> {
                if (activeTab != null && !activeTab.isNewTab) {
                    WebPageScreen(
                        tab = activeTab,
                        tabCount = state.tabs.size,
                        privacySettings = state.privacySettings,
                        shieldManager = state.shieldManager,
                        extensionRuntime = extensionRuntime,
                        showFindInPage = state.showFindInPage,
                        onDismissFindInPage = { state.showFindInPage = false },
                        onWebViewAttached = { wv -> state.webViewRef = wv },
                        onTitleChanged = { id, title -> state.onWebPageTitleChanged(id, title) },
                        onPageNavigated = { id, url, back, fwd ->
                            state.onWebPageNavigated(id, url, back, fwd)
                        },
                        onNavStateUpdated = { id, back, fwd ->
                            state.onNavStateUpdated(id, back, fwd)
                        },
                        onSnapshotCaptured = { id, bmp -> state.saveCapturedBitmap(id, bmp) },
                        onSubmitUrl = { query -> state.openUrlInActiveTab(query) },
                        onGoHome = {
                            state.showFindInPage = false
                            state.goHomeInActiveTab()
                        },
                        onNewTab = {
                            state.showFindInPage = false
                            state.createNewTab()
                        },
                        onOpenTabs = {
                            state.showFindInPage = false
                            state.openTabsScreen()
                        },
                        onMoreClick = { state.showOverflowMenu = true },
                        onOpenExtensions = {
                            state.showFindInPage = false
                            state.activeScreen = ActiveScreen.EXTENSIONS
                        },
                        onOpenSearchOverlay = { state.showSearchOverlay = true },
                        onFilesClick = {
                            state.showFindInPage = false
                            state.activeScreen = ActiveScreen.TOOLS
                        }
                    )
                } else {
                    val isIncognitoHome = activeTab?.isIncognito == true
                    val homeBg = if (isIncognitoHome) IncognitoPageBg else BrowserChromiumBg
                    val ntpFeedListState = rememberLazyListState()
                    val ntpScrollFraction by remember(isIncognitoHome) {
                        derivedStateOf {
                            if (isIncognitoHome) {
                                0f
                            } else {
                                when {
                                    ntpFeedListState.firstVisibleItemIndex > 0 -> 1f
                                    else -> (ntpFeedListState.firstVisibleItemScrollOffset / 180f)
                                        .coerceIn(0f, 1f)
                                }
                            }
                        }
                    }
                    val ntpUrlExpansionFraction = ToolbarPhoneRules.computeUrlExpansionFraction(
                        ntpSearchBoxScrollFraction = ntpScrollFraction,
                        urlFocusChangeFraction = if (state.showSearchOverlay) 1f else 0f
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(homeBg)
                    ) {
                        if (isIncognitoHome) {
                            IncognitoTopOmniboxBar(
                                tabCount = state.tabs.size,
                                onSearchClick = { state.openSearchOverlay(aiMode = false) },
                                onAiModeClick = { state.openSearchOverlay(aiMode = true) },
                                onOpenTabsClick = { state.openTabsScreen() },
                                onNewTabClick = { state.createNewTab() },
                                onMoreClick = { state.showOverflowMenu = true },
                                onExtensionsClick = { state.activeScreen = ActiveScreen.EXTENSIONS }
                            )
                        } else {
                            BrowserTopToolbar(
                                isIncognito = false,
                                tabCount = state.tabs.size,
                                ntpScrollFraction = ntpScrollFraction,
                                urlExpansionFraction = ntpUrlExpansionFraction,
                                onSearchClick = { state.openSearchOverlay(aiMode = false) },
                                onAiModeClick = { state.openSearchOverlay(aiMode = true) },
                                onOpenTabsClick = { state.openTabsScreen() },
                                onNewTabClick = { state.createNewTab() },
                                onExtensionsClick = { state.activeScreen = ActiveScreen.EXTENSIONS },
                                onMoreClick = { state.showOverflowMenu = true }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            if (isIncognitoHome) {
                                IncognitoNewTabContent(
                                    onLearnMoreClick = {
                                        state.openUrlInActiveTab(
                                            "https://support.google.com/chrome/answer/95464",
                                            "Browse in private"
                                        )
                                    },
                                    onCookieHelpClick = {
                                        state.openUrlInActiveTab(
                                            "https://support.google.com/chrome/answer/95647",
                                            "Third-party cookies"
                                        )
                                    }
                                )
                            } else {
                                LazyColumn(
                                    state = ntpFeedListState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 600.dp)
                                        .testTag("browser_home_feed"),
                                    contentPadding = PaddingValues(bottom = 16.dp)
                                ) {
                                    item(key = "search_pill") {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        SearchPillBar(
                                            onClick = { state.openSearchOverlay(aiMode = false) },
                                            onAiModeClick = { state.openSearchOverlay(aiMode = true) },
                                            modifier = Modifier
                                                .padding(horizontal = 16.dp)
                                                .alpha((1f - ntpScrollFraction * 1.4f).coerceIn(0f, 1f))
                                        )
                                    }

                                    item(key = "shortcuts_grid") {
                                        Spacer(modifier = Modifier.height(14.dp))
                                        ShortcutGridSection(
                                            shortcuts = state.shortcuts,
                                            onShortcutClick = { item ->
                                                if (item.brand == ShortcutBrand.ADD_ACTION) {
                                                    showAddShortcutDialog = true
                                                } else if (item.url.isNotBlank()) {
                                                    state.openUrlInActiveTab(item.url, item.title)
                                                } else {
                                                    state.showSearchOverlay = true
                                                }
                                            },
                                            onShortcutLongClick = { item, anchorOffset ->
                                                contextMenuAnchorPx = anchorOffset
                                                contextMenuShortcut = item
                                            },
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        HorizontalDivider(
                                            thickness = 0.6.dp,
                                            color = BrowserDivider
                                        )
                                    }

                                    item(key = "discover_header") {
                                        DiscoverHeaderRow(
                                            onSettingsClick = {
                                                state.activeScreen = ActiveScreen.SETTINGS
                                            }
                                        )
                                    }

                                    items(
                                        items = BrowserStaticContent.discoverArticles,
                                        key = { it.id }
                                    ) { article ->
                                        if (article.isLeadCompactHeadline) {
                                            LeadHeadlineItem(
                                                article = article,
                                                onClick = {
                                                    state.openUrlInActiveTab(article.headline)
                                                }
                                            )
                                        } else {
                                            DiscoverStoryCard(
                                                article = article,
                                                onClick = {
                                                    state.openUrlInActiveTab(article.headline)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        BrowserBottomBar(
                            tabCount = state.tabs.size,
                            isIncognito = isIncognitoHome,
                            onHomeClick = { state.goHomeInActiveTab() },
                            onFilesClick = { state.activeScreen = ActiveScreen.TOOLS },
                            onNewTabClick = { state.createNewTab() },
                            onTabsClick = { state.openTabsScreen() }
                        )
                    }
                }

                // Exact Screenshot 1: Long-press shortcut context menu
                ShortcutContextMenuOverlay(
                    shortcut = contextMenuShortcut,
                    anchorOffsetPx = contextMenuAnchorPx,
                    containerWidthPx = rootSizePx.width,
                    containerHeightPx = rootSizePx.height,
                    onDismiss = { contextMenuShortcut = null },
                    onOpenInNewTab = { item ->
                        state.createNewTab(url = item.url, openImmediately = true)
                    },
                    onOpenInNewTabInGroup = { item ->
                        state.openShortcutInNewTabGroup(item)
                    },
                    onOpenInIncognitoTab = { item ->
                        state.createNewTab(url = item.url, isIncognito = true, openImmediately = true)
                    },
                    onOpenInNewWindow = { item ->
                        state.createNewTab(url = item.url, openImmediately = true)
                    },
                    onDownloadLink = { item ->
                        val msg = state.downloadShortcutLink(context, item)
                        showToast(msg)
                    },
                    onRemove = { item ->
                        state.removeShortcut(item.id)
                        showToast("Removed ${item.title}")
                    },
                    onTogglePin = { item ->
                        val pinned = state.togglePinShortcut(item.id)
                        showToast(if (pinned) "Pinned ${item.title}" else "Unpinned ${item.title}")
                    }
                )

                // Exact Screenshot 2: Add shortcut dialog
                if (showAddShortcutDialog) {
                    AddShortcutDialog(
                        onDismiss = { showAddShortcutDialog = false },
                        onSave = { name, url ->
                            val added = state.addShortcut(name, url)
                            showAddShortcutDialog = false
                            if (added != null) {
                                showToast("Added ${added.title}")
                            }
                        }
                    )
                }
            }
        }

        // Shared focused Search / URL omnibox overlay (works from Home, Web, Incognito, & Recent tabs)
        if (state.showSearchOverlay) {
            SearchOmniboxOverlay(
                activeTab = activeTab,
                openTabs = state.tabs,
                history = state.history,
                initialAiMode = state.openSearchInAiMode,
                onDismiss = {
                    state.showSearchOverlay = false
                    state.openSearchInAiMode = false
                },
                onSubmitUrl = { input ->
                    state.openSearchInAiMode = false
                    state.openUrlInActiveTab(input)
                },
                onShowMessage = { msg -> showToast(msg) }
            )
        }

        // Pixel-exact 3-dot overflow menu (Home vs Search/Web page extra items)
        val isOnWebPage = activeTab != null && !activeTab.isNewTab
        BrowserOverflowMenuOverlay(
            visible = state.showOverflowMenu,
            onDismiss = { state.showOverflowMenu = false },
            isOnWebPage = isOnWebPage,
            isDesktopSite = activeTab?.isDesktopSite == true,
            canGoBack = activeTab?.canGoBack == true,
            canGoForward = activeTab?.canGoForward == true,
            canDownload = isOnWebPage,
            onBackClick = { state.webViewRef?.goBack() },
            onForwardClick = { state.webViewRef?.goForward() },
            onReloadClick = { state.webViewRef?.reload() },
            onNewTabClick = { state.createNewTab() },
            onNewIncognitoTabClick = { state.createNewTab(isIncognito = true) },
            onAddTabToGroupClick = {
                state.openTabGroupWithActive()
                state.openTabsScreen()
            },
            onSiteControlsClick = { state.showSiteControls = true },
            onGravityShieldClick = { state.showGravityShield = true },
            onFindInPageClick = {
                if (isOnWebPage) {
                    state.activeScreen = ActiveScreen.HOME_OR_WEB
                    state.showFindInPage = true
                } else {
                    showToast("Open a web page to find text")
                }
            },
            onRecentTabsClick = { state.activeScreen = ActiveScreen.RECENT_TABS },
            onDeleteBrowsingDataClick = { state.clearBrowsingData() },
            onHistoryClick = { state.activeScreen = ActiveScreen.HISTORY },
            onDownloadsClick = { state.activeScreen = ActiveScreen.DOWNLOADS },
            onShareClick = {
                val shareUrl = state.webViewRef?.url?.takeIf { it.isNotBlank() } ?: activeTab?.url.orEmpty()
                val shareTitle = state.webViewRef?.title?.takeIf { it.isNotBlank() } ?: activeTab?.title.orEmpty()
                launchNativeAndroidShare(context, shareTitle, shareUrl)
            },
            onAskGeminiClick = {
                val currentUrl = state.webViewRef?.url?.takeIf { it.isNotBlank() } ?: activeTab?.url.orEmpty()
                val currentTitle = state.webViewRef?.title?.takeIf { it.isNotBlank() } ?: activeTab?.title.orEmpty()
                val prompt = if (isOnWebPage && currentTitle.isNotBlank()) {
                    "Tell me about $currentTitle ($currentUrl)"
                } else {
                    "Ask anything"
                }
                state.openUrlInActiveTab("https://www.google.com/search?udm=50&q=${Uri.encode(prompt)}")
            },
            onReadingModeClick = {
                if (isOnWebPage) {
                    state.showReadingMode = true
                } else {
                    showToast("Open a web page for Reading mode")
                }
            },
            onInstallShortcutClick = {
                val pageUrl = state.webViewRef?.url?.takeIf { it.isNotBlank() } ?: activeTab?.url.orEmpty()
                val pageTitle = state.webViewRef?.title?.takeIf { it.isNotBlank() }
                    ?: activeTab?.title?.takeIf { it.isNotBlank() }
                    ?: activeTab?.domain.orEmpty()
                if (pageUrl.isNotBlank()) {
                    state.addShortcut(pageTitle.take(20), pageUrl)
                    val pinned = runCatching {
                        if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                            val shortcutIntent = Intent(Intent.ACTION_VIEW, Uri.parse(pageUrl)).apply {
                                `package` = context.packageName
                            }
                            val info = ShortcutInfoCompat.Builder(context, "site_${pageUrl.hashCode()}")
                                .setShortLabel(pageTitle.take(18))
                                .setLongLabel(pageTitle.take(40))
                                .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                                .setIntent(shortcutIntent)
                                .build()
                            ShortcutManagerCompat.requestPinShortcut(context, info, null)
                        } else {
                            false
                        }
                    }.getOrDefault(false)
                    showToast(
                        if (pinned) "Shortcut dialog opened"
                        else "Added ${pageTitle.take(20)} to shortcuts"
                    )
                }
            },
            onToggleDesktopSite = {
                val enabled = state.toggleDesktopSiteForActiveTab()
                showToast(if (enabled) "Desktop site turned on" else "Mobile site restored")
            },
            onSettingsClick = { state.activeScreen = ActiveScreen.SETTINGS },
            onExtensionsClick = { state.activeScreen = ActiveScreen.EXTENSIONS },
            hasOtherWindow = MultiWindowTabCoordinator.getOtherWindowIds(state.windowId).isNotEmpty(),
            onMoveToOtherWindowClick = {
                val targetId = activeTab?.id
                if (targetId != null) {
                    val msg = MultiWindowTabCoordinator.moveTabToOtherOrNewWindow(
                        context = context,
                        sourceWindowId = state.windowId,
                        tabId = targetId
                    )
                    showToast(msg)
                }
            }
        )

        // Real distraction-free Reading mode overlay extracted from WebView
        ReadingModeOverlay(
            visible = state.showReadingMode,
            webView = state.webViewRef,
            fallbackTitle = state.webViewRef?.title?.takeIf { it.isNotBlank() } ?: activeTab?.title.orEmpty(),
            fallbackUrl = state.webViewRef?.url?.takeIf { it.isNotBlank() } ?: activeTab?.url.orEmpty(),
            onDismiss = { state.showReadingMode = false },
            onShare = { title, url -> launchNativeAndroidShare(context, title, url) }
        )

        // Pixel-exact Gravity Shield ad & tracker blocker dialog
        val shield = state.shieldManager
        GravityShieldDialogOverlay(
            visible = state.showGravityShield,
            siteDomain = if (isOnWebPage) activeTab?.domain.orEmpty().ifBlank { "page" } else "newtab",
            shieldEnabled = shield.shieldEnabled,
            blockAds = shield.blockAds,
            blockTrackers = shield.blockTrackers,
            cosmeticHiding = shield.cosmeticHiding,
            adsBlocked = shield.adsBlocked,
            trackersBlocked = shield.trackersBlocked,
            pageBlocked = shield.getBlockedForTab(activeTab?.id),
            activeRulesLabel = shield.formattedActiveRules(),
            updatedAgoLabel = shield.formattedUpdatedAgo(),
            isUpdating = shield.isUpdating,
            onDismiss = { state.showGravityShield = false },
            onToggleShield = { enabled ->
                shield.updateShieldEnabled(enabled)
                if (isOnWebPage) state.webViewRef?.reload()
            },
            onToggleAds = { enabled ->
                shield.updateBlockAds(enabled)
                if (isOnWebPage) state.webViewRef?.reload()
            },
            onToggleTrackers = { enabled ->
                shield.updateBlockTrackers(enabled)
                if (isOnWebPage) state.webViewRef?.reload()
            },
            onToggleCosmetic = { enabled ->
                shield.updateCosmeticHiding(enabled)
                if (isOnWebPage) state.webViewRef?.reload()
            },
            onUpdateLists = {
                coroutineScope.launch {
                    val msg = shield.updateFilterLists()
                    showToast(msg)
                }
            }
        )

        // Real working Site controls top sheet (Security, Cert, Cookies, History)
        SiteControlsOverlay(
            visible = state.showSiteControls,
            currentUrl = state.webViewRef?.url?.takeIf { it.isNotBlank() } ?: activeTab?.url.orEmpty(),
            webView = state.webViewRef,
            historyItems = state.history,
            onDismiss = { state.showSiteControls = false },
            onOpenUrl = { url -> state.openUrlInActiveTab(url) },
            onOpenPrivacySettings = { state.activeScreen = ActiveScreen.PRIVACY_SECURITY },
            onRemoveHistoryItem = { id -> state.removeHistoryItem(id) },
            onSiteDataCleared = { siteDomain ->
                showToast("Cleared data for $siteDomain")
            }
        )

        // Exact Image 2: Floating vinyl disc audio pill across app when Music Library is closed with active track
        val floatingTrack = audioPlayerState.currentTrack
        val isOnMusicScreen = state.activeScreen in setOf(
            ActiveScreen.MUSIC_LIBRARY,
            ActiveScreen.MUSIC_NOW_PLAYING,
            ActiveScreen.MUSIC_SELECT_SONGS,
            ActiveScreen.MUSIC_SETTINGS
        )
        if (floatingTrack != null && !isOnMusicScreen) {
            FloatingAudioPlayerPill(
                track = floatingTrack,
                isPlaying = audioPlayerState.isPlaying,
                onOpenPlayer = { state.activeScreen = ActiveScreen.MUSIC_NOW_PLAYING },
                onTogglePlayPause = { audioPlayerController.togglePlayPause() },
                onStopAndClose = { audioPlayerController.stopAndClear() },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(start = 10.dp, bottom = 58.dp)
            )
        }

        // Subtle feedback snackbar above the bottom bar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 62.dp)
        )
    }
}

@Composable
private fun BrowserTopToolbar(
    isIncognito: Boolean,
    tabCount: Int = 1,
    ntpScrollFraction: Float = 0f,
    urlExpansionFraction: Float = 0f,
    onSearchClick: () -> Unit = {},
    onAiModeClick: () -> Unit = onSearchClick,
    onOpenTabsClick: () -> Unit = {},
    onNewTabClick: () -> Unit = {},
    onExtensionsClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val visualState = ToolbarPhoneRules.computeVisualState(
        isLocationBarShownInNtp = !isIncognito,
        isGeneralNtp = !isIncognito,
        isIncognito = isIncognito,
        isUsingBrandColor = false
    )
    val bgAlpha = ToolbarPhoneRules.computeToolbarBackgroundAlpha(
        visualState = visualState,
        urlExpansionFraction = urlExpansionFraction,
        inLayoutTransition = false
    ) / 255f
    val baseBg = if (isIncognito) Color(0xFF202124) else BrowserChromiumBg
    val toolbarBg = if (isIncognito) baseBg else baseBg.copy(alpha = 0.2f + bgAlpha * 0.8f)
    val tint = if (isIncognito) Color(0xFFE8EAED) else BrowserIconDefault
    val showPinnedPill = !isIncognito && ntpScrollFraction > 0.15f
    val pinnedAlpha = ((ntpScrollFraction - 0.15f) / 0.85f).coerceIn(0f, 1f)
    val cornerRadius = ToolbarPhoneRules.computeLocationBarCornerRadiusDp(
        isLocationBarShownInNtp = true,
        urlFocusChangeFraction = ntpScrollFraction
    ).dp
    val showHairline = ToolbarPhoneRules.shouldDrawHairline(
        tabSwitcherState = ToolbarTabSwitcherState.STATIC_TAB,
        isIncognito = isIncognito,
        isToolbarBottomAnchored = false,
        isNtpUrl = true,
        isErrorPage = false,
        urlHasFocus = false,
        ntpSearchBoxScrollFraction = ntpScrollFraction
    )
    val openMenuDesc = stringResource(R.string.cd_open_menu)
    val openExtDesc = stringResource(R.string.cd_open_extensions)

    ToolbarPhoneLayout(
        backgroundColor = toolbarBg,
        iconTint = tint,
        tabCount = tabCount,
        showHomeButton = false,
        showBackButton = false,
        showTabSwitcherButton = showPinnedPill,
        onOpenTabsClick = onOpenTabsClick,
        onNewTabClick = onNewTabClick,
        onMenuClick = onMoreClick,
        tabSwitcherTestTag = "top_tab_switcher_button",
        menuButtonTestTag = "top_more_button",
        optionalButton = {
            IconButton(
                onClick = onExtensionsClick,
                modifier = Modifier
                    .testTag("top_extensions_button")
                    .semantics { contentDescription = openExtDesc }
            ) {
                ExtensionsPuzzleIcon(
                    tint = tint,
                    size = 24.dp
                )
            }
        },
        locationBarContent = {
            if (!showPinnedPill) {
                IconButton(
                    onClick = {},
                    modifier = Modifier
                        .testTag("top_menu_button")
                        .semantics { contentDescription = openMenuDesc }
                ) {
                    BrowserMenuIcon(
                        tint = tint,
                        size = 23.dp
                    )
                }
            } else {
                // Pinned compact search pill morphing in as NTP scrolls (ToolbarPhone.updateNtpTransitionAnimation)
                Surface(
                    color = BrowserSearchPillBg,
                    shape = RoundedCornerShape(cornerRadius),
                    border = BorderStroke(0.5.dp, BrowserSearchPillHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .alpha(pinnedAlpha)
                        .clip(RoundedCornerShape(cornerRadius))
                        .clickable(role = Role.Button, onClick = onSearchClick)
                        .testTag("ntp_pinned_search_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GoogleGIcon(size = 22.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = BrowserInkSecondary,
                                fontSize = 14.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        AiModeActivationChip(
                            state = computeAiModeButtonState(
                                fulfillmentTarget = QueryFulfillmentTarget.SRP,
                                requestType = OmniboxRequestType.SEARCH,
                                hasText = false,
                                hasAttachments = false,
                                isAiModeEnabled = true
                            ),
                            isIncognito = false,
                            onClick = onAiModeClick
                        )
                    }
                }
            }
        },
        contentBelow = {
            if (showHairline) {
                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = BrowserDivider
                )
            }
        }
    )
}

@Composable
private fun SearchPillBar(
    onClick: () -> Unit,
    onAiModeClick: () -> Unit = onClick,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(27.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("search_pill_bar"),
        color = BrowserSearchPillBg,
        shape = RoundedCornerShape(27.dp),
        border = BorderStroke(0.5.dp, BrowserSearchPillHairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GoogleGIcon(size = 30.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.search_placeholder),
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = BrowserInkSecondary,
                    fontSize = 15.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            AiModeActivationChip(
                state = computeAiModeButtonState(
                    fulfillmentTarget = QueryFulfillmentTarget.SRP,
                    requestType = OmniboxRequestType.SEARCH,
                    hasText = false,
                    hasAttachments = false,
                    isAiModeEnabled = true
                ),
                isIncognito = false,
                onClick = onAiModeClick
            )
            IconButton(
                onClick = onClick,
                modifier = Modifier.testTag("search_voice_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = stringResource(R.string.cd_voice_search),
                    tint = BrowserIconDefault,
                    modifier = Modifier.size(21.dp)
                )
            }
            val lensDesc = stringResource(R.string.cd_google_lens)
            IconButton(
                onClick = onClick,
                modifier = Modifier
                    .testTag("search_lens_button")
                    .semantics { contentDescription = lensDesc }
            ) {
                GoogleLensIcon(
                    tint = BrowserIconDefault,
                    size = 21.dp
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortcutGridSection(
    shortcuts: List<ShortcutItem>,
    onShortcutClick: (ShortcutItem) -> Unit,
    onShortcutLongClick: (ShortcutItem, IntOffset) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = shortcuts.chunked(4)
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                rowItems.forEach { item ->
                    val isAdd = item.brand == ShortcutBrand.ADD_ACTION
                    var tileAnchorPx by remember(item.id) { mutableStateOf(IntOffset.Zero) }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                val pos = coords.positionInRoot()
                                tileAnchorPx = IntOffset(
                                    x = pos.x.toInt(),
                                    y = (pos.y + coords.size.height * 0.65f).toInt()
                                )
                            }
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(
                                onClick = { onShortcutClick(item) },
                                onLongClick = if (isAdd) null else {
                                    {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onShortcutLongClick(item, tileAnchorPx)
                                    }
                                }
                            )
                            .padding(vertical = 1.dp)
                            .testTag(if (isAdd) "shortcut_add_button" else "shortcut_${item.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(BrowserShortcutCircleBg),
                            contentAlignment = Alignment.Center
                        ) {
                            ShortcutBrandGraphic(
                                brand = item.brand,
                                iconUrl = item.iconUrl,
                                customLabel = item.title
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = BrowserInkPrimary,
                                fontSize = 12.sp,
                                letterSpacing = (-0.1).sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
                repeat(4 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DiscoverHeaderRow(
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, top = 2.dp, bottom = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.discover_title),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = BrowserInkPrimary
            )
        )
        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier.testTag("discover_settings_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.cd_discover_settings),
                tint = BrowserIconSubtle,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun LeadHeadlineItem(
    article: DiscoverArticle,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 10.dp)
            .testTag("discover_lead_${article.id}")
    ) {
        Text(
            text = article.headline,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = PlusJakartaSansFamily,
                fontSize = 16.5.sp,
                lineHeight = 22.sp,
                letterSpacing = (-0.2).sp,
                fontWeight = FontWeight.Medium,
                color = BrowserInkHeadline
            ),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DiscoverStoryCard(
    article: DiscoverArticle,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(top = 2.dp)
            .testTag("discover_card_${article.id}")
    ) {
        if (article.showImageInFeed && article.imageRes != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .aspectRatio(16f / 8.2f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(0.5.dp, BrowserImageHairline, RoundedCornerShape(14.dp))
            ) {
                Image(
                    painter = painterResource(id = article.imageRes),
                    contentDescription = article.headline,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                if (article.overlayStyle == CardOverlayStyle.AUTOCAR_OLD_NEW_SCOOP) {
                    AutocarScoopOverlayBadges(modifier = Modifier.fillMaxSize())
                }
            }
            Spacer(modifier = Modifier.height(9.dp))
        }

        Text(
            text = article.headline,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = PlusJakartaSansFamily,
                fontSize = 16.sp,
                lineHeight = 21.5.sp,
                letterSpacing = (-0.15).sp,
                fontWeight = FontWeight.Medium,
                color = BrowserInkHeadline
            ),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(1.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, bottom = 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PublisherMiniBadge(
                style = article.publisherBadge,
                iconUrl = article.publisherIconUrl
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = article.publisherName,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = BrowserInkSecondary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = " · ${article.timeAgo}",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = BrowserInkMuted,
                    fontSize = 11.5.sp
                ),
                maxLines = 1
            )

            Spacer(modifier = Modifier.weight(1f))

            IconButton(
                onClick = {},
                modifier = Modifier.testTag("share_${article.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(R.string.cd_share_article),
                    tint = BrowserIconSubtle,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = {},
                modifier = Modifier.testTag("more_${article.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.cd_article_options),
                    tint = BrowserIconSubtle,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        HorizontalDivider(
            thickness = 0.6.dp,
            color = BrowserDivider,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
        )
    }
}

@Composable
private fun AutocarScoopOverlayBadges(modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 10.dp, top = 8.dp)
                .size(46.dp)
                .rotate(-12f)
                .shadow(elevation = 3.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(BrowserPureWhite)
                .border(1.dp, Color(0xFFE0E3E7), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "AUTOCAR",
                    color = PublisherAutocarRed,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 7.5.sp,
                    lineHeight = 8.sp,
                    letterSpacing = (-0.2).sp
                )
                Text(
                    text = "SCOOP",
                    color = ScoopBadgeBlack,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    fontSize = 9.5.sp,
                    lineHeight = 10.5.sp
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp, start = 84.dp, end = 58.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScoopComparisonTag(label = "OLD")
            ScoopComparisonTag(label = "NEW")
        }
    }
}

@Composable
private fun ScoopComparisonTag(label: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(ScoopBadgeBlack)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = ScoopBadgeYellow,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 10.5.sp,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
internal fun BrowserBottomBar(
    tabCount: Int,
    isIncognito: Boolean,
    onHomeClick: () -> Unit,
    onFilesClick: () -> Unit = {},
    onNewTabClick: () -> Unit,
    onTabsClick: () -> Unit
) {
    val barBg = if (isIncognito) IncognitoBottomBarBg else BrowserBottomBarBg
    val border = if (isIncognito) IncognitoBottomBarBorder else BrowserBottomBarBorder
    val tint = if (isIncognito) Color(0xFFECEEF0) else BrowserIconDefault

    Surface(
        color = barBg,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 0.6.dp, color = border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(54.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val homeDesc = stringResource(R.string.cd_nav_home)
                val bookmarksDesc = stringResource(R.string.cd_nav_bookmarks)
                val cloudDesc = stringResource(R.string.cd_nav_cloud_sync)
                val newTabDesc = stringResource(R.string.cd_nav_new_tab)
                val tabsDesc = stringResource(R.string.cd_nav_tabs)

                IconButton(
                    onClick = onHomeClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bottom_nav_home")
                        .semantics { contentDescription = homeDesc }
                ) {
                    BrowserHomeIcon(
                        tint = tint,
                        size = 23.dp
                    )
                }

                IconButton(
                    onClick = onFilesClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bottom_nav_bookmarks")
                        .semantics { contentDescription = bookmarksDesc }
                ) {
                    BrowserFolderIcon(
                        tint = tint,
                        size = 23.dp
                    )
                }

                IconButton(
                    onClick = {},
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bottom_nav_cloud")
                        .semantics { contentDescription = cloudDesc }
                ) {
                    BrowserCloudUploadIcon(
                        tint = tint,
                        size = 25.dp
                    )
                }

                IconButton(
                    onClick = onNewTabClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bottom_nav_new_tab")
                        .semantics { contentDescription = newTabDesc }
                ) {
                    BrowserPlusIcon(
                        tint = tint,
                        size = 22.dp
                    )
                }

                IconButton(
                    onClick = onTabsClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bottom_nav_tabs")
                        .semantics { contentDescription = tabsDesc }
                ) {
                    TabCounterIcon(
                        tabCount = tabCount,
                        tint = tint
                    )
                }
            }
        }
    }
}
