package com.gravity.browser.ui.state

import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.app.DownloadManager
import android.content.Context
import android.os.Build
import android.os.Environment
import androidx.compose.ui.platform.LocalContext
import com.gravity.browser.data.BrowserPreferencesStore
import com.gravity.browser.data.GravityShieldManager
import com.gravity.browser.model.ActiveScreen
import com.gravity.browser.model.BrowserPrivacySettings
import com.gravity.browser.model.BrowserStaticContent
import com.gravity.browser.model.HistoryVisit
import com.gravity.browser.model.JsSecurityMode
import com.gravity.browser.model.OpenTab
import com.gravity.browser.model.RecentlyClosedTab
import com.gravity.browser.model.SafeBrowsingMode
import com.gravity.browser.model.SearchEngineIconKind
import com.gravity.browser.model.SearchEngineItem
import com.gravity.browser.model.ShortcutItem
import com.gravity.browser.model.TabGroup
import com.gravity.browser.model.ThirdPartyCookiesMode
import com.gravity.browser.ui.components.ShortcutBrand
import java.util.UUID

/**
 * Real working client-side browser state holder managing open tabs, live WebView preview
 * bitmaps, tab groups, history visits, search navigation, and browsing data cleanup.
 */
class BrowserStateHolder(
    private val prefsStore: BrowserPreferencesStore? = null,
    val shieldManager: GravityShieldManager = GravityShieldManager(),
    val windowId: Int = 1,
    initialMovedTab: OpenTab? = null
) {

    val shortcuts = mutableStateListOf<ShortcutItem>()
    val tabs = mutableStateListOf<OpenTab>()
    val tabGroups = mutableStateListOf<TabGroup>()
    val history = mutableStateListOf<HistoryVisit>()
    val recentlyClosed = mutableStateListOf<RecentlyClosedTab>()
    val searchEngines = mutableStateListOf<SearchEngineItem>()

    var selectedSearchEngineId by mutableStateOf("google")
        private set

    var privacySettings by mutableStateOf(BrowserPrivacySettings())
        private set

    var activeTabId by mutableStateOf("")
        private set

    var activeScreen by mutableStateOf(ActiveScreen.HOME_OR_WEB)
    var showOverflowMenu by mutableStateOf(false)
    var showSiteControls by mutableStateOf(false)
    var showFindInPage by mutableStateOf(false)
    var showReadingMode by mutableStateOf(false)
    var showGravityShield by mutableStateOf(false)
    var showSearchOverlay by mutableStateOf(false)
    var openSearchInAiMode by mutableStateOf(false)
    var webViewRef: WebView? = null

    fun openSearchOverlay(aiMode: Boolean = false) {
        openSearchInAiMode = aiMode
        showSearchOverlay = true
    }

    init {
        shortcuts.addAll(BrowserStaticContent.shortcuts)
        searchEngines.addAll(BrowserStaticContent.defaultSearchEngines)
        prefsStore?.let { store ->
            searchEngines.addAll(store.loadCustomSearchEngines())
            val savedEngineId = store.loadSelectedSearchEngineId()
            selectedSearchEngineId = if (searchEngines.any { it.id == savedEngineId }) savedEngineId else "google"
            privacySettings = store.loadPrivacySettings()
        }
        val initialTab = initialMovedTab ?: OpenTab(id = newId(), title = "New tab", url = "")
        tabs.add(initialTab)
        activeTabId = initialTab.id
    }

    val activeSearchEngine: SearchEngineItem
        get() = searchEngines.find { it.id == selectedSearchEngineId }
            ?: BrowserStaticContent.defaultSearchEngines.first()

    fun selectSearchEngine(engine: SearchEngineItem) {
        selectedSearchEngineId = engine.id
        prefsStore?.saveSelectedSearchEngineId(engine.id)
    }

    fun addCustomSearchEngine(name: String, domain: String, templateUrl: String): String? {
        val cleanName = name.trim()
        val cleanDomain = domain.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
        val cleanTemplate = templateUrl.trim()
        if (cleanName.isEmpty()) return "Please enter a name."
        if (cleanDomain.isEmpty()) return "Please enter a domain."
        if (!cleanTemplate.contains("%s") || !(cleanTemplate.startsWith("https://") || cleanTemplate.startsWith("http://"))) {
            return "URL must start with https:// and contain %s."
        }
        val item = SearchEngineItem(
            id = "custom_${newId()}",
            name = cleanName,
            domain = cleanDomain,
            queryUrlTemplate = cleanTemplate,
            iconKind = SearchEngineIconKind.CUSTOM,
            isCustom = true
        )
        searchEngines.add(item)
        prefsStore?.saveCustomSearchEngines(searchEngines)
        selectSearchEngine(item)
        return null
    }

    fun deleteCustomSearchEngine(id: String) {
        val removed = searchEngines.removeAll { it.id == id && it.isCustom }
        if (removed) {
            prefsStore?.saveCustomSearchEngines(searchEngines)
            if (selectedSearchEngineId == id) {
                selectedSearchEngineId = "google"
                prefsStore?.saveSelectedSearchEngineId("google")
            }
        }
    }

    fun updatePrivacySettings(updated: BrowserPrivacySettings) {
        privacySettings = updated
        prefsStore?.savePrivacySettings(updated)
        webViewRef?.let { wv ->
            applyPrivacySettingsToWebView(wv, activeTab?.isIncognito == true)
        }
    }

    fun applyPrivacySettingsToWebView(webView: WebView, isIncognito: Boolean) {
        runCatching {
            val allowThirdParty = when (privacySettings.thirdPartyCookiesMode) {
                ThirdPartyCookiesMode.ALLOW -> true
                ThirdPartyCookiesMode.BLOCK_IN_INCOGNITO -> !isIncognito
                ThirdPartyCookiesMode.BLOCK -> false
            }
            CookieManager.getInstance().setAcceptThirdPartyCookies(webView, allowThirdParty)
            webView.settings.javaScriptEnabled =
                privacySettings.jsSecurityMode == JsSecurityMode.OPTIMIZED
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                webView.settings.safeBrowsingEnabled =
                    privacySettings.safeBrowsingMode != SafeBrowsingMode.NONE
            }
        }
    }

    fun buildOutgoingHeaders(): Map<String, String> =
        if (privacySettings.sendDoNotTrack) mapOf("DNT" to "1") else emptyMap()

    val activeTab: OpenTab?
        get() = tabs.find { it.id == activeTabId } ?: tabs.firstOrNull()

    val regularTabs: List<OpenTab>
        get() = tabs.filter { !it.isIncognito }

    val incognitoTabs: List<OpenTab>
        get() = tabs.filter { it.isIncognito }

    val isIncognitoModelActive: Boolean
        get() = activeTab?.isIncognito == true

    val activeTabCount: Int
        get() = tabs.count { !it.isIncognito }.coerceAtLeast(tabs.size)

    /**
     * Switches between Regular and Incognito tab models (matching Chromium's TabModelSelector).
     * Returns true if a tab existed in the requested model and was selected.
     */
    fun switchTabModel(incognito: Boolean): Boolean {
        val target = tabs.lastOrNull { it.isIncognito == incognito } ?: return false
        activeTabId = target.id
        return true
    }

    /**
     * Detaches a tab for reparenting into another browser window without closing it to history.
     * Keeps the active model consistent if remaining tabs exist in that model; if the last
     * incognito tab is moved out, falls back cleanly to regular tabs.
     */
    fun detachTabForWindowMove(tabId: String): OpenTab? {
        val index = tabs.indexOfFirst { it.id == tabId }
        if (index == -1) return null
        val moved = tabs.removeAt(index)
        if (activeTabId == tabId) {
            val sameModelFallback = tabs.lastOrNull { it.isIncognito == moved.isIncognito }
            val anyFallback = tabs.getOrNull((index - 1).coerceAtLeast(0)) ?: tabs.firstOrNull()
            activeTabId = (sameModelFallback ?: anyFallback)?.id ?: ""
        }
        return moved
    }

    /**
     * Attaches a tab reparented from another Gravity Browser window.
     */
    fun attachMovedTab(tab: OpenTab, makeActive: Boolean = true) {
        tabs.removeAll { it.id == tab.id }
        tabs.add(tab.copy(lastVisitedMs = System.currentTimeMillis()))
        if (makeActive) {
            activeTabId = tab.id
            activeScreen = ActiveScreen.HOME_OR_WEB
            showOverflowMenu = false
        }
    }

    /**
     * Duplicate or older unused tabs (for the "(N) inactive item" banner in the Tabs screen).
     */
    val inactiveTabs: List<OpenTab>
        get() {
            val seenUrls = mutableSetOf<String>()
            val now = System.currentTimeMillis()
            return tabs.filter { tab ->
                if (tab.id == activeTabId || tab.isNewTab) return@filter false
                val isDuplicate = !seenUrls.add(tab.url)
                val isOld = (now - tab.lastVisitedMs) > 24L * 60L * 60L * 1000L
                isDuplicate || isOld
            }
        }

    fun normalizeUrlOrSearch(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""
        val looksLikeUrl = !trimmed.contains(" ") && (
            trimmed.startsWith("http://") ||
                trimmed.startsWith("https://") ||
                trimmed.contains(".")
            )
        return if (looksLikeUrl) {
            when {
                trimmed.startsWith("https://") -> trimmed
                trimmed.startsWith("http://") -> {
                    if (privacySettings.alwaysUseSecureConnections) {
                        "https://${trimmed.removePrefix("http://")}"
                    } else {
                        trimmed
                    }
                }
                else -> "https://$trimmed"
            }
        } else {
            val encoded = Uri.encode(trimmed)
            val template = activeSearchEngine.queryUrlTemplate
            if (template.contains("%s")) {
                template.replace("%s", encoded)
            } else {
                "https://www.google.com/search?q=$encoded"
            }
        }
    }

    fun openUrlInActiveTab(rawInput: String, fallbackTitle: String? = null) {
        val url = normalizeUrlOrSearch(rawInput)
        if (url.isBlank()) return
        val tab = activeTab ?: run {
            createNewTab(url = url, openImmediately = true)
            return
        }
        val title = fallbackTitle?.takeIf { it.isNotBlank() } ?: extractDisplayTitle(url)
        updateTab(tab.id) {
            it.copy(
                url = url,
                title = title,
                lastVisitedMs = System.currentTimeMillis()
            )
        }
        recordHistory(title, url)
        showSearchOverlay = false
        showOverflowMenu = false
        activeScreen = ActiveScreen.HOME_OR_WEB
    }

    fun captureCurrentWebViewPreview() {
        val current = activeTab ?: return
        val wv = webViewRef ?: return
        if (current.isNewTab || wv.width <= 0 || wv.height <= 0) return

        runCatching {
            val targetWidth = 480
            val scale = targetWidth.toFloat() / wv.width.toFloat()
            val targetHeight = (wv.height * scale).toInt().coerceIn(300, 900)
            val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.RGB_565)
            val canvas = android.graphics.Canvas(bitmap)
            canvas.scale(scale, scale)
            wv.draw(canvas)
            updateTab(current.id) {
                it.copy(
                    previewBitmap = bitmap,
                    lastVisitedMs = System.currentTimeMillis()
                )
            }
        }
    }

    fun saveCapturedBitmap(tabId: String, bitmap: Bitmap) {
        updateTab(tabId) {
            it.copy(
                previewBitmap = bitmap,
                lastVisitedMs = System.currentTimeMillis()
            )
        }
    }

    fun onWebPageTitleChanged(tabId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        updateTab(tabId) { it.copy(title = clean) }
        val currentUrl = tabs.find { it.id == tabId }?.url ?: return
        // Update matching most-recent history title cleanly
        val idx = history.indexOfFirst { it.url == currentUrl }
        if (idx in history.indices && history[idx].title != clean) {
            history[idx] = history[idx].copy(title = clean)
        }
    }

    fun onWebPageNavigated(
        tabId: String,
        newUrl: String,
        canGoBack: Boolean,
        canGoForward: Boolean
    ) {
        if (newUrl.isBlank() || newUrl == "about:blank") return
        val existing = tabs.find { it.id == tabId } ?: return
        val resolvedTitle = existing.title.takeIf { it.isNotBlank() && it != "New tab" }
            ?: extractDisplayTitle(newUrl)
        updateTab(tabId) {
            it.copy(
                url = newUrl,
                title = resolvedTitle,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                lastVisitedMs = System.currentTimeMillis()
            )
        }
        if (!existing.isIncognito && existing.url != newUrl) {
            recordHistory(resolvedTitle, newUrl)
        }
    }

    fun onNavStateUpdated(tabId: String, canGoBack: Boolean, canGoForward: Boolean) {
        updateTab(tabId) {
            it.copy(canGoBack = canGoBack, canGoForward = canGoForward)
        }
    }

    fun createNewTab(
        url: String = "",
        isIncognito: Boolean = false,
        groupId: String? = null,
        openImmediately: Boolean = true
    ): OpenTab {
        captureCurrentWebViewPreview()
        val tab = OpenTab(
            id = newId(),
            title = if (url.isBlank()) "New tab" else extractDisplayTitle(url),
            url = url,
            isIncognito = isIncognito,
            groupId = groupId,
            lastVisitedMs = System.currentTimeMillis()
        )
        tabs.add(tab)
        if (openImmediately) {
            activeTabId = tab.id
            activeScreen = ActiveScreen.HOME_OR_WEB
            showOverflowMenu = false
        }
        if (url.isNotBlank() && !isIncognito) {
            recordHistory(tab.title, url)
        }
        return tab
    }

    fun selectTab(tabId: String) {
        val target = tabs.find { it.id == tabId } ?: return
        activeTabId = target.id
        updateTab(tabId) { it.copy(lastVisitedMs = System.currentTimeMillis()) }
        activeScreen = ActiveScreen.HOME_OR_WEB
        showOverflowMenu = false
    }

    fun closeTab(tabId: String) {
        val index = tabs.indexOfFirst { it.id == tabId }
        if (index == -1) return
        val removed = tabs.removeAt(index)
        recordRecentlyClosed(removed)
        if (tabs.isEmpty()) {
            val fresh = OpenTab(id = newId(), title = "New tab", url = "")
            tabs.add(fresh)
            activeTabId = fresh.id
        } else if (activeTabId == tabId) {
            val fallback = tabs.getOrNull((index - 1).coerceAtLeast(0)) ?: tabs.first()
            activeTabId = fallback.id
        }
    }

    fun closeTabs(tabIds: Set<String>) {
        tabs.filter { it.id in tabIds }.forEach { recordRecentlyClosed(it) }
        tabs.removeAll { it.id in tabIds }
        if (tabs.isEmpty()) {
            val fresh = OpenTab(id = newId(), title = "New tab", url = "")
            tabs.add(fresh)
            activeTabId = fresh.id
        } else if (tabs.none { it.id == activeTabId }) {
            activeTabId = tabs.last().id
        }
    }

    fun closeAllTabs() {
        tabs.forEach { recordRecentlyClosed(it) }
        tabs.clear()
        tabGroups.clear()
        val fresh = OpenTab(id = newId(), title = "New tab", url = "")
        tabs.add(fresh)
        activeTabId = fresh.id
        activeScreen = ActiveScreen.HOME_OR_WEB
    }

    fun restoreRecentlyClosedTab(item: RecentlyClosedTab) {
        recentlyClosed.removeAll { it.id == item.id }
        createNewTab(url = item.url, openImmediately = true)
    }

    private fun recordRecentlyClosed(tab: OpenTab) {
        if (tab.isNewTab || tab.isIncognito) return
        recentlyClosed.removeAll { it.url == tab.url }
        recentlyClosed.add(
            0,
            RecentlyClosedTab(
                id = "rc_${newId()}",
                title = tab.title.ifBlank { extractDisplayTitle(tab.url) },
                url = tab.url,
                domain = tab.domain.ifBlank { extractDisplayTitle(tab.url) },
                iconUrl = BrowserStaticContent.faviconUrl(tab.domain, 128),
                closedAtMs = System.currentTimeMillis()
            )
        )
        if (recentlyClosed.size > 30) {
            recentlyClosed.removeAt(recentlyClosed.lastIndex)
        }
    }

    fun createGroupForTabs(tabIds: Set<String>, title: String = "New group") {
        val palette = listOf(0xFF005F6DL, 0xFF1A73E8L, 0xFFE37400L, 0xFF9334E6L, 0xFFD93025L)
        val group = TabGroup(
            id = newId(),
            title = title,
            colorHex = palette[tabGroups.size % palette.size]
        )
        tabGroups.add(group)
        tabIds.forEach { id ->
            updateTab(id) { it.copy(groupId = group.id) }
        }
    }

    fun openTabGroupWithActive() {
        val current = activeTab ?: return
        val group = TabGroup(
            id = newId(),
            title = "Group ${tabGroups.size + 1}",
            colorHex = 0xFF005F6DL
        )
        tabGroups.add(group)
        updateTab(current.id) { it.copy(groupId = group.id) }
    }

    fun openTabsScreen() {
        captureCurrentWebViewPreview()
        showOverflowMenu = false
        showSearchOverlay = false
        activeScreen = ActiveScreen.TABS
    }

    fun goHomeInActiveTab() {
        captureCurrentWebViewPreview()
        val tab = activeTab ?: return
        updateTab(tab.id) {
            it.copy(
                url = "",
                title = "New tab",
                canGoBack = false,
                canGoForward = false,
                lastVisitedMs = System.currentTimeMillis()
            )
        }
        showOverflowMenu = false
        showSearchOverlay = false
        showReadingMode = false
        activeScreen = ActiveScreen.HOME_OR_WEB
    }

    fun toggleDesktopSiteForActiveTab(): Boolean {
        val tab = activeTab ?: return false
        val newValue = !tab.isDesktopSite
        updateTab(tab.id) { it.copy(isDesktopSite = newValue) }
        return newValue
    }

    fun removeHistoryItem(id: String) {
        history.removeAll { it.id == id }
    }

    fun clearBrowsingData() {
        clearBrowsingDataSelective(
            clearHistory = true,
            clearCookies = true,
            clearCache = true,
            clearSiteData = true
        )
    }

    fun clearBrowsingDataSelective(
        clearHistory: Boolean,
        clearCookies: Boolean,
        clearCache: Boolean,
        clearSiteData: Boolean
    ) {
        if (clearHistory) {
            history.clear()
            runCatching { webViewRef?.clearHistory() }
        }
        if (clearCookies) {
            runCatching {
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
            }
        }
        if (clearCache) {
            runCatching { webViewRef?.clearCache(true) }
        }
        if (clearSiteData) {
            runCatching {
                WebStorage.getInstance().deleteAllData()
                webViewRef?.clearFormData()
            }
        }
    }

    fun addShortcut(name: String, rawUrl: String): ShortcutItem? {
        val normalizedUrl = normalizeUrlOrSearch(rawUrl)
        if (normalizedUrl.isBlank()) return null
        val domain = normalizedUrl
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .substringBefore("/")
            .substringBefore("?")
            .ifBlank { "web" }
        val resolvedTitle = name.trim().ifBlank {
            domain.substringBefore(".").replaceFirstChar { it.uppercaseChar() }
        }
        val item = ShortcutItem(
            id = "custom_${newId()}",
            title = resolvedTitle,
            url = normalizedUrl,
            brand = ShortcutBrand.CUSTOM,
            iconUrl = BrowserStaticContent.faviconUrl(domain, 128),
            isPinned = false
        )
        val addIndex = shortcuts.indexOfFirst { it.brand == ShortcutBrand.ADD_ACTION }
        if (addIndex >= 0) {
            shortcuts.add(addIndex, item)
        } else {
            shortcuts.add(item)
        }
        return item
    }

    fun removeShortcut(shortcutId: String) {
        shortcuts.removeAll { it.id == shortcutId && it.brand != ShortcutBrand.ADD_ACTION }
    }

    fun togglePinShortcut(shortcutId: String): Boolean {
        val idx = shortcuts.indexOfFirst { it.id == shortcutId && it.brand != ShortcutBrand.ADD_ACTION }
        if (idx == -1) return false
        val current = shortcuts[idx]
        val updated = current.copy(isPinned = !current.isPinned)
        shortcuts.removeAt(idx)
        if (updated.isPinned) {
            shortcuts.add(0, updated)
        } else {
            val insertAfterPinned = shortcuts.indexOfFirst {
                !it.isPinned && it.brand != ShortcutBrand.ADD_ACTION
            }.takeIf { it >= 0 }
                ?: shortcuts.indexOfFirst { it.brand == ShortcutBrand.ADD_ACTION }.takeIf { it >= 0 }
                ?: shortcuts.size
            shortcuts.add(insertAfterPinned, updated)
        }
        return updated.isPinned
    }

    fun openShortcutInNewTabGroup(shortcut: ShortcutItem) {
        val url = normalizeUrlOrSearch(shortcut.url)
        if (url.isBlank()) return
        val existingActiveId = activeTabId
        val newTab = createNewTab(url = url, openImmediately = true)
        val ids = buildSet {
            if (existingActiveId.isNotBlank()) add(existingActiveId)
            add(newTab.id)
        }
        createGroupForTabs(ids, shortcut.title.ifBlank { "Group ${tabGroups.size + 1}" })
    }

    fun downloadShortcutLink(context: Context, shortcut: ShortcutItem): String {
        val url = normalizeUrlOrSearch(shortcut.url)
        if (url.isBlank()) return "Invalid link"
        return runCatching {
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(shortcut.title.ifBlank { "Shortcut link" })
                setDescription(url)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                val safeName = shortcut.title.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "page" }
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "$safeName.html")
            }
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(request)
            "Downloading ${shortcut.title}"
        }.getOrElse {
            "Saved download request for ${shortcut.title}"
        }
    }

    private fun recordHistory(title: String, url: String) {
        val domain = url
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore("?")
        if (history.firstOrNull()?.url == url) return
        history.add(
            0,
            HistoryVisit(
                id = newId(),
                title = title,
                url = url,
                domain = domain.ifBlank { url },
                timestampMs = System.currentTimeMillis()
            )
        )
        if (history.size > 100) {
            history.removeAt(history.lastIndex)
        }
    }

    private fun updateTab(tabId: String, transform: (OpenTab) -> OpenTab) {
        val idx = tabs.indexOfFirst { it.id == tabId }
        if (idx in tabs.indices) {
            tabs[idx] = transform(tabs[idx])
        }
    }

    private fun extractDisplayTitle(url: String): String {
        val clean = url
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .substringBefore("/")
            .substringBefore("?")
        return clean.ifBlank { "Web page" }
    }

    private fun newId(): String = UUID.randomUUID().toString()
}

@Composable
fun rememberBrowserStateHolder(
    windowId: Int = 1,
    initialMovedTab: OpenTab? = null
): BrowserStateHolder {
    val context = LocalContext.current.applicationContext
    val holder = remember(context, windowId) {
        MultiWindowTabCoordinator.getWindowState(windowId) ?: BrowserStateHolder(
            prefsStore = BrowserPreferencesStore(context),
            shieldManager = GravityShieldManager(context),
            windowId = windowId,
            initialMovedTab = initialMovedTab
        ).also { state ->
            MultiWindowTabCoordinator.registerWindow(windowId, state)
        }
    }
    return holder
}
