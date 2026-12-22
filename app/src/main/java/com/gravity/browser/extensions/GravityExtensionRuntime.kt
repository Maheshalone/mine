package com.gravity.browser.extensions

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.MimeTypeMap
import android.webkit.WebResourceResponse
import android.webkit.WebView
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Bridge callback interface connecting `chrome.tabs` & `chrome.scripting` calls
 * from trusted extension popups directly to Gravity Browser's real tab manager and active WebView.
 */
interface ExtensionBrowserDelegate {
    fun getTabsJson(): String
    fun createTab(url: String, active: Boolean): Int
    fun updateTabUrl(tabId: Int, url: String)
    fun closeTab(tabId: Int)
    fun reloadActiveTab()
    fun getActiveWebView(): WebView?
}

/**
 * Gravity Browser's native Chromium-compatible Extension Runtime.
 *
 * Security model:
 *  - Untrusted web pages (`WebPageScreen`) have ZERO `@JavascriptInterface` attached; untrusted
 *    web page JS cannot reach any privileged `chrome.*` API.
 *  - Content scripts execute inside a strict IIFE closure with local `const chrome`/`browser`
 *    (never assigned to `window`) containing only content-script-safe unprivileged snapshots.
 *  - Trusted extension popup WebViews (`chrome-extension://<extId>/...`) receive a single-extension,
 *    256-bit random session-token authenticated `ExtensionPopupBridge` that enforces constant-time
 *    token validation, `ext.enabled`, per-API `grantedPermissions`, and URL/filename sanitization.
 *  - Domain-indexed `declarativeNetRequest` engine provides O(1) host-bucket lookups across
 *    large real-world adblock rulesets (e.g., uBlock Origin Lite).
 */
class GravityExtensionRuntime(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val secureRandom = SecureRandom()
    private val registryPrefs = context.getSharedPreferences(PREFS_REGISTRY, Context.MODE_PRIVATE)
    private val extensionsRootDir: File = File(context.filesDir, "gravity_extensions").apply { mkdirs() }

    val extensions = mutableStateListOf<InstalledExtension>()

    // Live in-memory DNR rules + fast domain bucket index per extension
    private val staticRulesByExt = ConcurrentHashMap<String, List<DnrRule>>()
    private val dynamicRulesByExt = ConcurrentHashMap<String, MutableList<DnrRule>>()
    private val dnrIndexByExt = ConcurrentHashMap<String, DnrRuleIndex>()
    private val blockedCounterByExt = ConcurrentHashMap<String, AtomicLong>()

    @Volatile
    var browserDelegate: ExtensionBrowserDelegate? = null

    val totalLoadedDnrRules: Int
        get() = extensions.filter { it.enabled }.sumOf { it.loadedDnrRuleCount }

    val totalBlockedRequests: Long
        get() = extensions.sumOf { it.blockedRequestCount }

    init {
        loadPersistedExtensions()
    }

    private data class DnrRuleIndex(
        val byDomain: Map<String, List<DnrRule>>,
        val generic: List<DnrRule>
    )

    private fun rebuildDnrIndex(extId: String) {
        val byDomain = HashMap<String, MutableList<DnrRule>>()
        val generic = ArrayList<DnrRule>()

        fun addRule(rule: DnrRule) {
            when {
                rule.requestDomains.isNotEmpty() -> {
                    for (dom in rule.requestDomains) {
                        byDomain.computeIfAbsent(dom) { ArrayList() }.add(rule)
                    }
                }
                else -> {
                    val anchored = ExtensionUrlMatcher.extractAnchoredDomain(rule.urlFilter)
                    if (anchored != null) {
                        byDomain.computeIfAbsent(anchored) { ArrayList() }.add(rule)
                    } else {
                        generic.add(rule)
                    }
                }
            }
        }

        dynamicRulesByExt[extId]?.forEach(::addRule)
        staticRulesByExt[extId]?.forEach(::addRule)

        byDomain.values.forEach { it.sortByDescending { r -> r.priority } }
        generic.sortByDescending { it.priority }
        dnrIndexByExt[extId] = DnrRuleIndex(byDomain = byDomain, generic = generic)
    }

    private fun loadPersistedExtensions() {
        val raw = registryPrefs.getString(KEY_INSTALLED_JSON, null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            val loaded = mutableListOf<InstalledExtension>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val extId = obj.optString("id")
                val installDir = File(obj.optString("installDirPath"))
                if (extId.isBlank() || !File(installDir, "manifest.json").isFile) continue

                val unpack = CrxUnpackResult(
                    extensionId = extId,
                    format = runCatching { ExtensionPackageFormat.valueOf(obj.optString("format")) }
                        .getOrDefault(ExtensionPackageFormat.ZIP),
                    signatureVerified = obj.optBoolean("signatureVerified", false),
                    verificationNote = obj.optString("verificationNote", ""),
                    extractedFileCount = 0
                )
                val parsed = ExtensionManifestParser.parseManifest(installDir, unpack)
                val enabled = obj.optBoolean("enabled", true)
                val blocked = obj.optLong("blockedRequestCount", 0L)
                val installedAt = obj.optLong("installedAtMs", System.currentTimeMillis())
                val grantedArr = obj.optJSONArray("grantedPermissions")
                val granted = if (grantedArr != null) {
                    (0 until grantedArr.length()).mapNotNull { grantedArr.optString(it).takeIf(String::isNotBlank) }.toSet()
                } else {
                    parsed.grantedPermissions
                }

                val staticRules = ExtensionManifestParser.loadDnrRules(parsed)
                staticRulesByExt[extId] = staticRules
                val dynRules = loadPersistedDynamicRules(extId)
                dynamicRulesByExt[extId] = dynRules
                rebuildDnrIndex(extId)
                blockedCounterByExt[extId] = AtomicLong(blocked)

                loaded.add(
                    parsed.copy(
                        enabled = enabled,
                        grantedPermissions = granted,
                        loadedDnrRuleCount = staticRules.size + dynRules.size,
                        blockedRequestCount = blocked,
                        installedAtMs = installedAt
                    )
                )
            }
            extensions.clear()
            extensions.addAll(loaded.sortedByDescending { it.installedAtMs })
        }
    }

    private fun persistRegistry() {
        val arr = JSONArray()
        for (ext in extensions) {
            val obj = JSONObject().apply {
                put("id", ext.id)
                put("installDirPath", ext.installDirPath)
                put("format", ext.packageFormat.name)
                put("signatureVerified", ext.signatureVerified)
                put("verificationNote", ext.verificationNote)
                put("enabled", ext.enabled)
                put("blockedRequestCount", blockedCounterByExt[ext.id]?.get() ?: ext.blockedRequestCount)
                put("installedAtMs", ext.installedAtMs)
                put("grantedPermissions", JSONArray(ext.grantedPermissions.toList()))
            }
            arr.put(obj)
        }
        registryPrefs.edit().putString(KEY_INSTALLED_JSON, arr.toString()).apply()
    }

    suspend fun installFromUri(uri: Uri): ExtensionInstallOutcome = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(uri) ?: "extension.crx"
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: return@withContext ExtensionInstallOutcome(errorMessage = "Could not open selected file.")
        inputStream.use { stream ->
            installFromStreamInternal(stream, displayName)
        }
    }

    suspend fun installFromFile(file: File): ExtensionInstallOutcome = withContext(Dispatchers.IO) {
        if (!file.isFile) {
            return@withContext ExtensionInstallOutcome(errorMessage = "Extension file does not exist.")
        }
        FileInputStream(file).use { stream ->
            installFromStreamInternal(stream, file.name)
        }
    }

    private suspend fun installFromStreamInternal(
        stream: InputStream,
        displayName: String
    ): ExtensionInstallOutcome {
        return try {
            val (unpack, normalizedRoot) = CrxPackageVerifier.unpackAndVerify(
                inputStream = stream,
                sourceFileName = displayName,
                stagingRootDir = File(context.cacheDir, "ext_staging").apply { mkdirs() }
            )

            val finalDir = File(extensionsRootDir, unpack.extensionId)
            if (finalDir.exists()) finalDir.deleteRecursively()
            normalizedRoot.copyRecursively(finalDir, overwrite = true)
            runCatching {
                val stagingRoot = File(context.cacheDir, "ext_staging")
                stagingRoot.listFiles()?.forEach { it.deleteRecursively() }
            }

            val parsed = ExtensionManifestParser.parseManifest(finalDir, unpack)
            val staticRules = ExtensionManifestParser.loadDnrRules(parsed)
            staticRulesByExt[parsed.id] = staticRules
            val dynRules = loadPersistedDynamicRules(parsed.id)
            dynamicRulesByExt[parsed.id] = dynRules
            rebuildDnrIndex(parsed.id)
            blockedCounterByExt[parsed.id] = AtomicLong(0L)

            val installed = parsed.copy(
                loadedDnrRuleCount = staticRules.size + dynRules.size
            )

            withContext(Dispatchers.Main) {
                extensions.removeAll { it.id == installed.id }
                extensions.add(0, installed)
                persistRegistry()
            }
            ExtensionInstallOutcome(extension = installed)
        } catch (t: Throwable) {
            ExtensionInstallOutcome(errorMessage = t.message ?: "Failed to install extension package.")
        }
    }

    fun setExtensionEnabled(extId: String, enabled: Boolean) {
        val idx = extensions.indexOfFirst { it.id == extId }
        if (idx >= 0) {
            extensions[idx] = extensions[idx].copy(enabled = enabled)
            persistRegistry()
        }
    }

    fun togglePermission(extId: String, permission: String, granted: Boolean) {
        val idx = extensions.indexOfFirst { it.id == extId }
        if (idx < 0) return
        val current = extensions[idx]
        val nextGranted = if (granted) current.grantedPermissions + permission else current.grantedPermissions - permission
        extensions[idx] = current.copy(grantedPermissions = nextGranted)
        persistRegistry()
    }

    fun uninstallExtension(extId: String) {
        val target = extensions.firstOrNull { it.id == extId } ?: return
        extensions.removeAll { it.id == extId }
        staticRulesByExt.remove(extId)
        dynamicRulesByExt.remove(extId)
        dnrIndexByExt.remove(extId)
        blockedCounterByExt.remove(extId)
        runCatching { File(target.installDirPath).deleteRecursively() }
        context.getSharedPreferences(storagePrefsName(extId), Context.MODE_PRIVATE).edit().clear().apply()
        persistRegistry()
    }

    /**
     * Domain-indexed Declarative Net Request (`declarativeNetRequest`) request filter invoked from
     * `WebViewClient.shouldInterceptRequest` on every subresource load.
     */
    fun interceptRequest(
        requestUrl: String,
        initiatorUrl: String?,
        isMainFrame: Boolean,
        acceptHeader: String?
    ): WebResourceResponse? {
        if (isMainFrame) return null
        val parsedReq = runCatching { Uri.parse(requestUrl) }.getOrNull() ?: return null
        val reqHost = parsedReq.host?.lowercase(Locale.ROOT) ?: return null
        val initHost = initiatorUrl?.let { runCatching { Uri.parse(it).host?.lowercase(Locale.ROOT) }.getOrNull() }
        val resourceType = inferResourceType(requestUrl, acceptHeader)
        val suffixes = ExtensionUrlMatcher.hostSuffixes(reqHost)

        val snapshot = extensions.toList()
        var winningExtId: String? = null
        var winningRule: DnrRule? = null

        fun evaluateCandidateList(extId: String, rules: List<DnrRule>) {
            for (rule in rules) {
                val curWin = winningRule
                if (curWin != null && rule.priority < curWin.priority) break
                if (ExtensionUrlMatcher.matchesDnrRule(rule, requestUrl, reqHost, initHost, resourceType)) {
                    if (curWin == null || rule.priority > curWin.priority ||
                        (rule.priority == curWin.priority &&
                            (rule.actionType == DnrActionType.ALLOW || rule.actionType == DnrActionType.ALLOW_ALL_REQUESTS))
                    ) {
                        winningRule = rule
                        winningExtId = extId
                    }
                }
            }
        }

        for (ext in snapshot) {
            if (!ext.enabled) continue
            val hasDnrPerm = ext.grantedPermissions.any {
                it.equals("declarativeNetRequest", true) ||
                    it.equals("declarativeNetRequestWithHostAccess", true)
            }
            if (!hasDnrPerm) continue

            val index = dnrIndexByExt[ext.id] ?: continue
            for (suffix in suffixes) {
                index.byDomain[suffix]?.let { evaluateCandidateList(ext.id, it) }
            }
            if (index.generic.isNotEmpty()) {
                evaluateCandidateList(ext.id, index.generic)
            }
        }

        val winner = winningRule ?: return null
        return when (winner.actionType) {
            DnrActionType.ALLOW, DnrActionType.ALLOW_ALL_REQUESTS -> null
            DnrActionType.BLOCK -> {
                if (winningExtId != null) {
                    val newCount = blockedCounterByExt
                        .computeIfAbsent(winningExtId) { AtomicLong(0L) }
                        .incrementAndGet()
                    if (newCount == 1L || newCount % 5L == 0L) {
                        mainHandler.post {
                            val idx = extensions.indexOfFirst { it.id == winningExtId }
                            if (idx >= 0) {
                                extensions[idx] = extensions[idx].copy(blockedRequestCount = newCount)
                            }
                        }
                    }
                }
                WebResourceResponse(
                    "text/plain",
                    "utf-8",
                    204,
                    "Blocked by Gravity Extension",
                    mapOf("X-Gravity-Extension-Blocked" to (winningExtId ?: "dnr")),
                    ByteArrayInputStream(ByteArray(0))
                )
            }
            else -> null
        }
    }

    /**
     * Injects matching `content_scripts` (CSS + JS) wrapped inside a strict IIFE closure.
     * Security guarantee:
     *  - Does NOT expose any `@JavascriptInterface` on untrusted web pages.
     *  - Does NOT write to `window.chrome` or `window.browser`.
     *  - Provides only unprivileged content-script-safe APIs (`runtime.id`, `runtime.getURL`,
     *    `runtime.getManifest`, `i18n.getMessage`, and a scoped storage snapshot).
     */
    fun injectContentScriptsForPage(
        webView: WebView,
        pageUrl: String,
        isDocumentStart: Boolean
    ): Int {
        val payloads = collectContentScriptPayloads(pageUrl, isDocumentStart)
        for (js in payloads) {
            runCatching { webView.evaluateJavascript(js, null) }
        }
        return payloads.size
    }

    internal fun collectContentScriptPayloads(
        pageUrl: String,
        isDocumentStart: Boolean
    ): List<String> {
        if (!pageUrl.startsWith("http://") && !pageUrl.startsWith("https://")) return emptyList()
        val activeExts = extensions.toList().filter { it.enabled }
        if (activeExts.isEmpty()) return emptyList()

        val scriptsToEvaluate = mutableListOf<String>()
        for (ext in activeExts) {
            val installDir = File(ext.installDirPath)
            if (!installDir.isDirectory) continue
            val canonicalRoot = installDir.canonicalPath + File.separator

            for (script in ext.contentScripts) {
                val matchesPhase = if (isDocumentStart) {
                    script.runAt == ContentScriptRunAt.DOCUMENT_START
                } else {
                    script.runAt == ContentScriptRunAt.DOCUMENT_END || script.runAt == ContentScriptRunAt.DOCUMENT_IDLE
                }
                if (!matchesPhase) continue
                if (!ExtensionUrlMatcher.matchesContentScript(script, pageUrl)) continue

                for (cssRel in script.cssFiles) {
                    val cssFile = File(installDir, cssRel)
                    if (cssFile.isFile && cssFile.canonicalPath.startsWith(canonicalRoot)) {
                        val cssText = runCatching { cssFile.readText(Charsets.UTF_8) }.getOrNull() ?: continue
                        scriptsToEvaluate.add(buildCssInjectionJs(ext.id, cssRel, cssText))
                    }
                }

                for (jsRel in script.jsFiles) {
                    val jsFile = File(installDir, jsRel)
                    if (jsFile.isFile && jsFile.canonicalPath.startsWith(canonicalRoot)) {
                        val code = runCatching { jsFile.readText(Charsets.UTF_8) }.getOrNull() ?: continue
                        scriptsToEvaluate.add(wrapContentScriptIsolated(ext, code))
                    }
                }
            }
        }
        return scriptsToEvaluate
    }

    /**
     * Serves local `chrome-extension://<extId>/<path>` assets securely inside extension popups
     * with automatic token-authenticated `chrome.*` bridge bootstrap injection for HTML pages.
     */
    fun serveExtensionResource(
        extId: String,
        rawPath: String,
        popupSessionToken: String? = null
    ): WebResourceResponse? {
        val ext = extensions.firstOrNull { it.id == extId } ?: return null
        val installDir = File(ext.installDirPath)
        val cleanPath = rawPath.trimStart('/').substringBefore('?').substringBefore('#')
        if (cleanPath.isEmpty() || cleanPath.contains("..")) return null
        val file = File(installDir, cleanPath)
        val canonicalRoot = installDir.canonicalPath + File.separator
        if (!file.isFile || !file.canonicalPath.startsWith(canonicalRoot)) return null

        val mime = guessMime(cleanPath)
        return if (mime == "text/html") {
            val html = runCatching { file.readText(Charsets.UTF_8) }.getOrNull() ?: return null
            val bridgeJs = if (!popupSessionToken.isNullOrBlank()) {
                buildPopupChromeApiPolyfillJs(ext, popupSessionToken)
            } else {
                buildContentScriptChromeShimJs(ext)
            }
            val bridgeTag = "<script>$bridgeJs</script>"
            val patched = when {
                html.contains("<head>", ignoreCase = true) ->
                    html.replaceFirst(Regex("<head>", RegexOption.IGNORE_CASE), "<head>$bridgeTag")
                html.contains("<html>", ignoreCase = true) ->
                    html.replaceFirst(Regex("<html>", RegexOption.IGNORE_CASE), "<html><head>$bridgeTag</head>")
                else -> "$bridgeTag$html"
            }
            WebResourceResponse("text/html", "utf-8", ByteArrayInputStream(patched.toByteArray(Charsets.UTF_8)))
        } else {
            WebResourceResponse(mime, "utf-8", FileInputStream(file))
        }
    }

    fun getExtensionIconFile(ext: InstalledExtension): File? {
        val rel = ext.iconRelativePath ?: return null
        val f = File(ext.installDirPath, rel)
        return if (f.isFile) f else null
    }

    /**
     * Creates a single-extension, random 256-bit session-token authenticated bridge intended
     * EXCLUSIVELY for trusted `chrome-extension://<extId>/...` popup WebViews.
     * NEVER attach this bridge to untrusted `http(s)://` webpage WebViews.
     */
    fun createPopupBridge(extId: String): Pair<ExtensionPopupBridge, String> {
        val raw = ByteArray(32)
        secureRandom.nextBytes(raw)
        val token = Base64.encodeToString(raw, Base64.NO_WRAP or Base64.URL_SAFE)
        return ExtensionPopupBridge(this, extId, token) to token
    }

    /**
     * Trusted popup-only `@JavascriptInterface` bound to one specific `extId` and one random `sessionToken`.
     * Enforces:
     *  - Constant-time session token verification
     *  - `ext.enabled == true`
     *  - Per-API `grantedPermissions` check
     *  - Strict URL scheme and filename sanitization
     */
    class ExtensionPopupBridge(
        private val runtime: GravityExtensionRuntime,
        private val boundExtId: String,
        private val expectedToken: String
    ) {

        private fun authorize(token: String?, requiredAnyPermission: Set<String>? = null): InstalledExtension? {
            if (token.isNullOrEmpty()) return null
            if (!MessageDigest.isEqual(
                    token.toByteArray(Charsets.UTF_8),
                    expectedToken.toByteArray(Charsets.UTF_8)
                )
            ) {
                return null
            }
            val ext = runtime.extensions.firstOrNull { it.id == boundExtId } ?: return null
            if (!ext.enabled) return null
            if (requiredAnyPermission != null && requiredAnyPermission.isNotEmpty()) {
                val allowed = ext.grantedPermissions.any { g ->
                    requiredAnyPermission.any { req -> g.equals(req, ignoreCase = true) }
                }
                if (!allowed) return null
            }
            return ext
        }

        @JavascriptInterface
        fun getManifestJson(token: String): String {
            val ext = authorize(token) ?: return "{}"
            val file = File(ext.installDirPath, "manifest.json")
            return runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("{}")
        }

        @JavascriptInterface
        fun storageGet(token: String, area: String, keysJson: String): String {
            authorize(token, setOf("storage")) ?: return "{}"
            if (area != "local" && area != "sync") return "{}"
            return runtime.readStorageArea(boundExtId, area, keysJson)
        }

        @JavascriptInterface
        fun storageSet(token: String, area: String, itemsJson: String): Boolean {
            authorize(token, setOf("storage")) ?: return false
            if (area != "local" && area != "sync") return false
            return runCatching {
                val obj = JSONObject(itemsJson)
                val prefs = runtime.context.getSharedPreferences(runtime.storagePrefsName(boundExtId), Context.MODE_PRIVATE)
                val editor = prefs.edit()
                val prefix = "${area}_"
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    editor.putString("$prefix$key", JSONObject().put("v", obj.get(key)).toString())
                }
                editor.apply()
                true
            }.getOrDefault(false)
        }

        @JavascriptInterface
        fun storageRemove(token: String, area: String, keysJson: String): Boolean {
            authorize(token, setOf("storage")) ?: return false
            if (area != "local" && area != "sync") return false
            return runCatching {
                val prefs = runtime.context.getSharedPreferences(runtime.storagePrefsName(boundExtId), Context.MODE_PRIVATE)
                val editor = prefs.edit()
                val prefix = "${area}_"
                if (keysJson.startsWith("[")) {
                    val arr = JSONArray(keysJson)
                    for (i in 0 until arr.length()) editor.remove("$prefix${arr.optString(i)}")
                } else {
                    editor.remove("$prefix${keysJson.trim('"')}")
                }
                editor.apply()
                true
            }.getOrDefault(false)
        }

        @JavascriptInterface
        fun storageClear(token: String, area: String): Boolean {
            authorize(token, setOf("storage")) ?: return false
            if (area != "local" && area != "sync") return false
            return runCatching {
                val prefs = runtime.context.getSharedPreferences(runtime.storagePrefsName(boundExtId), Context.MODE_PRIVATE)
                val editor = prefs.edit()
                val prefix = "${area}_"
                prefs.all.keys.filter { it.startsWith(prefix) }.forEach { editor.remove(it) }
                editor.apply()
                true
            }.getOrDefault(false)
        }

        @JavascriptInterface
        fun tabsQuery(token: String): String {
            authorize(token, setOf("tabs", "activeTab")) ?: return "[]"
            return runtime.browserDelegate?.getTabsJson() ?: "[]"
        }

        @JavascriptInterface
        fun tabsCreate(token: String, url: String, active: Boolean): Int {
            authorize(token, setOf("tabs", "activeTab")) ?: return -1
            if (url.isNotBlank() && !isAllowedWebUrl(url)) return -1
            val createdId = AtomicInteger(-1)
            runtime.runOnMainSync {
                createdId.set(runtime.browserDelegate?.createTab(url, active) ?: -1)
            }
            return createdId.get()
        }

        @JavascriptInterface
        fun tabsUpdate(token: String, tabId: Int, url: String): Boolean {
            authorize(token, setOf("tabs", "activeTab")) ?: return false
            if (!isAllowedWebUrl(url)) return false
            runtime.runOnMainSync {
                runtime.browserDelegate?.updateTabUrl(tabId, url)
            }
            return true
        }

        @JavascriptInterface
        fun tabsRemove(token: String, tabId: Int): Boolean {
            authorize(token, setOf("tabs")) ?: return false
            runtime.runOnMainSync {
                runtime.browserDelegate?.closeTab(tabId)
            }
            return true
        }

        @JavascriptInterface
        fun tabsReload(token: String): Boolean {
            authorize(token, setOf("tabs", "activeTab")) ?: return false
            runtime.runOnMainSync {
                runtime.browserDelegate?.reloadActiveTab()
            }
            return true
        }

        @JavascriptInterface
        fun scriptingExecute(token: String, code: String): Boolean {
            val ext = authorize(token, setOf("scripting")) ?: return false
            val wrapped = runtime.wrapContentScriptIsolated(ext, code)
            runtime.mainHandler.post {
                runtime.browserDelegate?.getActiveWebView()?.evaluateJavascript(wrapped, null)
            }
            return true
        }

        @JavascriptInterface
        fun scriptingInsertCss(token: String, css: String): Boolean {
            val ext = authorize(token, setOf("scripting")) ?: return false
            val js = runtime.buildCssInjectionJs(ext.id, "dynamic_${System.currentTimeMillis()}", css)
            runtime.mainHandler.post {
                runtime.browserDelegate?.getActiveWebView()?.evaluateJavascript(js, null)
            }
            return true
        }

        @JavascriptInterface
        fun downloadsStart(token: String, url: String, filename: String?): Long {
            authorize(token, setOf("downloads")) ?: return -1L
            if (!isAllowedWebUrl(url)) return -1L
            return runCatching {
                val dm = runtime.context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                val rawName = filename?.takeIf { it.isNotBlank() }
                    ?: Uri.parse(url).lastPathSegment?.takeIf { it.isNotBlank() }
                    ?: "download_${System.currentTimeMillis()}"
                val safeName = sanitizeFilename(rawName)
                val req = DownloadManager.Request(Uri.parse(url))
                    .setTitle(safeName)
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalFilesDir(runtime.context, Environment.DIRECTORY_DOWNLOADS, safeName)
                dm.enqueue(req)
            }.getOrDefault(-1L)
        }

        @JavascriptInterface
        fun actionSetBadgeText(token: String, text: String): Boolean {
            authorize(token) ?: return false
            runtime.runOnMainSync {
                val idx = runtime.extensions.indexOfFirst { it.id == boundExtId }
                if (idx >= 0) {
                    runtime.extensions[idx] = runtime.extensions[idx].copy(badgeText = text.take(4))
                }
            }
            return true
        }

        @JavascriptInterface
        fun actionSetBadgeColor(token: String, colorHex: String): Boolean {
            authorize(token) ?: return false
            if (!colorHex.matches(Regex("^#[0-9A-Fa-f]{6,8}$"))) return false
            runtime.runOnMainSync {
                val idx = runtime.extensions.indexOfFirst { it.id == boundExtId }
                if (idx >= 0) {
                    runtime.extensions[idx] = runtime.extensions[idx].copy(badgeColorHex = colorHex)
                }
            }
            return true
        }

        @JavascriptInterface
        fun permissionsGetAll(token: String): String {
            val ext = authorize(token) ?: return "{\"permissions\":[],\"origins\":[]}"
            val perms = ext.grantedPermissions.filter { !it.contains("://") && it != "<all_urls>" }
            val origins = ext.grantedPermissions.filter { it.contains("://") || it == "<all_urls>" }
            return JSONObject()
                .put("permissions", JSONArray(perms))
                .put("origins", JSONArray(origins))
                .toString()
        }

        @JavascriptInterface
        fun dnrGetDynamicRules(token: String): String {
            authorize(token, setOf("declarativeNetRequest", "declarativeNetRequestWithHostAccess")) ?: return "[]"
            val rules = runtime.dynamicRulesByExt[boundExtId]?.toList().orEmpty()
            return runtime.serializeDnrRules(rules).toString()
        }

        @JavascriptInterface
        fun dnrUpdateDynamicRules(token: String, addRulesJson: String, removeIdsJson: String): Boolean {
            authorize(token, setOf("declarativeNetRequest", "declarativeNetRequestWithHostAccess")) ?: return false
            return runCatching {
                val list = runtime.dynamicRulesByExt.computeIfAbsent(boundExtId) { mutableListOf() }
                if (removeIdsJson.startsWith("[")) {
                    val removeArr = JSONArray(removeIdsJson)
                    val removeSet = (0 until removeArr.length()).map { removeArr.optInt(it) }.toSet()
                    list.removeAll { it.id in removeSet }
                }
                if (addRulesJson.startsWith("[")) {
                    val addArr = JSONArray(addRulesJson)
                    for (i in 0 until addArr.length()) {
                        val obj = addArr.optJSONObject(i) ?: continue
                        ExtensionManifestParser.parseDnrRuleObject(obj)?.let { rule ->
                            list.removeAll { it.id == rule.id }
                            list.add(rule)
                        }
                    }
                }
                list.sortByDescending { it.priority }
                runtime.rebuildDnrIndex(boundExtId)
                runtime.persistDynamicRules(boundExtId, list)
                val totalCount = (runtime.staticRulesByExt[boundExtId]?.size ?: 0) + list.size
                runtime.runOnMainSync {
                    val idx = runtime.extensions.indexOfFirst { it.id == boundExtId }
                    if (idx >= 0) {
                        runtime.extensions[idx] = runtime.extensions[idx].copy(loadedDnrRuleCount = totalCount)
                    }
                }
                true
            }.getOrDefault(false)
        }

        @JavascriptInterface
        fun proxyGetSettings(token: String): String {
            authorize(token, setOf("proxy")) ?: return JSONObject()
                .put("levelOfControl", "not_controllable")
                .put("value", JSONObject().put("mode", "system"))
                .toString()
            // Honest status: Android WebView without androidx.webkit.ProxyController does not apply per-extension proxy rules.
            return JSONObject()
                .put("levelOfControl", "not_controllable")
                .put("value", JSONObject().put("mode", "system"))
                .toString()
        }

        @JavascriptInterface
        fun proxySetSettings(token: String, configJson: String): Boolean {
            // Honestly refuse rather than simulating proxy routing when WebView network stack is not proxied.
            authorize(token, setOf("proxy")) ?: return false
            return false
        }
    }

    private fun runOnMainSync(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            val latch = CountDownLatch(1)
            mainHandler.post {
                try {
                    action()
                } finally {
                    latch.countDown()
                }
            }
            latch.await(1500L, TimeUnit.MILLISECONDS)
        }
    }

    internal fun readStorageArea(extId: String, area: String, keysJson: String): String {
        val prefs = context.getSharedPreferences(storagePrefsName(extId), Context.MODE_PRIVATE)
        val prefix = "${area}_"
        val result = JSONObject()
        val all = prefs.all

        if (keysJson.isBlank() || keysJson == "null") {
            for ((k, v) in all) {
                if (k.startsWith(prefix) && v is String) {
                    result.put(k.removePrefix(prefix), parseJsonValue(v))
                }
            }
            return result.toString()
        }

        runCatching {
            when {
                keysJson.startsWith("[") -> {
                    val arr = JSONArray(keysJson)
                    for (i in 0 until arr.length()) {
                        val key = arr.optString(i)
                        val saved = prefs.getString("$prefix$key", null)
                        if (saved != null) result.put(key, parseJsonValue(saved))
                    }
                }
                keysJson.startsWith("{") -> {
                    val defaults = JSONObject(keysJson)
                    val it = defaults.keys()
                    while (it.hasNext()) {
                        val key = it.next()
                        val saved = prefs.getString("$prefix$key", null)
                        result.put(key, if (saved != null) parseJsonValue(saved) else defaults.get(key))
                    }
                }
                else -> {
                    val key = keysJson.trim('"')
                    val saved = prefs.getString("$prefix$key", null)
                    if (saved != null) result.put(key, parseJsonValue(saved))
                }
            }
        }
        return result.toString()
    }

    private fun parseJsonValue(wrapped: String): Any? {
        return runCatching { JSONObject(wrapped).opt("v") }.getOrDefault(wrapped)
    }

    /**
     * Wraps a content script inside a `'use strict'` IIFE with private `const chrome`/`browser`.
     * Never writes to `window.chrome`, `window.browser`, or any `window.__gravity*` property.
     */
    internal fun wrapContentScriptIsolated(ext: InstalledExtension, scriptCode: String): String {
        val shim = buildContentScriptChromeShimJs(ext)
        return """
            (function() {
                'use strict';
                try {
                    $shim
                    $scriptCode
                } catch (e) {
                    console.warn('[GravityExt:${ext.id}]', e && e.message ? e.message : e);
                }
            })();
        """.trimIndent()
    }

    internal fun buildContentScriptChromeShimJs(ext: InstalledExtension): String {
        val safeId = JSONObject.quote(ext.id)
        val manifestRaw = runCatching {
            File(ext.installDirPath, "manifest.json").readText(Charsets.UTF_8)
        }.getOrDefault("{}")
        val localSnapshot = readStorageArea(ext.id, "local", "null")
        val syncSnapshot = readStorageArea(ext.id, "sync", "null")
        val localeMap = ExtensionManifestParser.loadLocaleMessages(File(ext.installDirPath), "en")
        val localeJson = JSONObject(localeMap).toString()

        return """
            const __extId = $safeId;
            const __manifest = JSON.parse(${JSONObject.quote(manifestRaw)});
            const __messages = JSON.parse(${JSONObject.quote(localeJson)});
            const __localStore = JSON.parse(${JSONObject.quote(localSnapshot)});
            const __syncStore = JSON.parse(${JSONObject.quote(syncSnapshot)});
            const __msgListeners = [];
            function __makeScopedStorage(store) {
                return {
                    get: function(keys, cb) {
                        var out = {};
                        if (keys == null) {
                            Object.assign(out, store);
                        } else if (typeof keys === 'string') {
                            if (keys in store) out[keys] = store[keys];
                        } else if (Array.isArray(keys)) {
                            keys.forEach(function(k) { if (k in store) out[k] = store[k]; });
                        } else if (typeof keys === 'object') {
                            Object.keys(keys).forEach(function(k) { out[k] = (k in store) ? store[k] : keys[k]; });
                        }
                        if (typeof cb === 'function') cb(out);
                        return Promise.resolve(out);
                    },
                    set: function(items, cb) {
                        if (items && typeof items === 'object') Object.assign(store, items);
                        if (typeof cb === 'function') cb();
                        return Promise.resolve();
                    },
                    remove: function(keys, cb) {
                        var arr = Array.isArray(keys) ? keys : [keys];
                        arr.forEach(function(k) { delete store[k]; });
                        if (typeof cb === 'function') cb();
                        return Promise.resolve();
                    },
                    clear: function(cb) {
                        Object.keys(store).forEach(function(k) { delete store[k]; });
                        if (typeof cb === 'function') cb();
                        return Promise.resolve();
                    }
                };
            }
            const chrome = {
                runtime: {
                    id: __extId,
                    lastError: null,
                    getURL: function(path) { return 'chrome-extension://' + __extId + '/' + String(path || '').replace(/^\/+/, ''); },
                    getManifest: function() { return __manifest; },
                    sendMessage: function(msg, cb) {
                        chrome.runtime.lastError = { message: 'Could not establish connection. Receiving end does not exist.' };
                        if (typeof cb === 'function') cb(undefined);
                        return Promise.reject(new Error(chrome.runtime.lastError.message));
                    },
                    onMessage: {
                        addListener: function(fn) { if (typeof fn === 'function') __msgListeners.push(fn); },
                        removeListener: function(fn) { var i = __msgListeners.indexOf(fn); if (i >= 0) __msgListeners.splice(i, 1); }
                    }
                },
                i18n: {
                    getMessage: function(key) { return __messages[key] || __messages[String(key || '').toLowerCase()] || ''; }
                },
                storage: {
                    local: __makeScopedStorage(__localStore),
                    sync: __makeScopedStorage(__syncStore),
                    onChanged: { addListener: function() {}, removeListener: function() {} }
                }
            };
            const browser = chrome;
        """.trimIndent()
    }

    /**
     * Builds the privileged `chrome.*` API shim injected ONLY into trusted `chrome-extension://`
     * popup HTML pages. Captures the native bridge & 256-bit token inside a closure and deletes
     * `window.__gravityExtPopupBridge` immediately so no external script can inspect it.
     */
    internal fun buildPopupChromeApiPolyfillJs(ext: InstalledExtension, sessionToken: String): String {
        val safeId = JSONObject.quote(ext.id)
        val safeToken = JSONObject.quote(sessionToken)
        val localeMap = ExtensionManifestParser.loadLocaleMessages(File(ext.installDirPath), "en")
        val localeJson = JSONObject(localeMap).toString()

        return """
            (function() {
                'use strict';
                const __gBridge = window.__gravityExtPopupBridge;
                try { delete window.__gravityExtPopupBridge; } catch(_) { window.__gravityExtPopupBridge = undefined; }
                const __extId = $safeId;
                const __tok = $safeToken;
                const __messages = JSON.parse(${JSONObject.quote(localeJson)});
                const __msgListeners = [];
                function __makeStorageArea(area) {
                    return {
                        get: function(keys, cb) {
                            var raw = __gBridge ? __gBridge.storageGet(__tok, area, keys == null ? 'null' : JSON.stringify(keys)) : '{}';
                            var data = {};
                            try { data = JSON.parse(raw); } catch(_) {}
                            if (typeof cb === 'function') cb(data);
                            return Promise.resolve(data);
                        },
                        set: function(items, cb) {
                            var ok = __gBridge ? __gBridge.storageSet(__tok, area, JSON.stringify(items || {})) : false;
                            if (!ok) {
                                chrome.runtime.lastError = { message: 'Storage permission not granted or extension disabled.' };
                            } else {
                                chrome.runtime.lastError = null;
                            }
                            if (typeof cb === 'function') cb();
                            return ok ? Promise.resolve() : Promise.reject(new Error('storage.set denied'));
                        },
                        remove: function(keys, cb) {
                            var ok = __gBridge ? __gBridge.storageRemove(__tok, area, JSON.stringify(keys)) : false;
                            if (typeof cb === 'function') cb();
                            return ok ? Promise.resolve() : Promise.reject(new Error('storage.remove denied'));
                        },
                        clear: function(cb) {
                            var ok = __gBridge ? __gBridge.storageClear(__tok, area) : false;
                            if (typeof cb === 'function') cb();
                            return ok ? Promise.resolve() : Promise.reject(new Error('storage.clear denied'));
                        }
                    };
                }
                const chrome = {
                    runtime: {
                        id: __extId,
                        lastError: null,
                        getURL: function(path) { return 'chrome-extension://' + __extId + '/' + String(path || '').replace(/^\/+/, ''); },
                        getManifest: function() {
                            try { return JSON.parse(__gBridge ? __gBridge.getManifestJson(__tok) : '{}'); } catch(_) { return {}; }
                        },
                        sendMessage: function(msg, cb) {
                            if (__msgListeners.length === 0) {
                                chrome.runtime.lastError = { message: 'Could not establish connection. Receiving end does not exist.' };
                                if (typeof cb === 'function') cb(undefined);
                                return Promise.reject(new Error(chrome.runtime.lastError.message));
                            }
                            chrome.runtime.lastError = null;
                            return new Promise(function(resolve) {
                                var responded = false;
                                var sendResponse = function(resp) {
                                    if (!responded) {
                                        responded = true;
                                        if (typeof cb === 'function') cb(resp);
                                        resolve(resp);
                                    }
                                };
                                __msgListeners.forEach(function(fn) {
                                    try { fn(msg, { id: __extId }, sendResponse); } catch(_) {}
                                });
                            });
                        },
                        onMessage: {
                            addListener: function(fn) { if (typeof fn === 'function') __msgListeners.push(fn); },
                            removeListener: function(fn) { var i = __msgListeners.indexOf(fn); if (i >= 0) __msgListeners.splice(i, 1); }
                        }
                    },
                    i18n: {
                        getMessage: function(key) { return __messages[key] || __messages[String(key || '').toLowerCase()] || ''; }
                    },
                    storage: {
                        local: __makeStorageArea('local'),
                        sync: __makeStorageArea('sync'),
                        onChanged: { addListener: function() {}, removeListener: function() {} }
                    },
                    tabs: {
                        query: function(q, cb) {
                            var tabs = [];
                            try { tabs = JSON.parse(__gBridge ? __gBridge.tabsQuery(__tok) : '[]'); } catch(_) {}
                            if (q && q.active) tabs = tabs.filter(function(t) { return t.active; });
                            if (typeof cb === 'function') cb(tabs);
                            return Promise.resolve(tabs);
                        },
                        create: function(opts, cb) {
                            var id = __gBridge ? __gBridge.tabsCreate(__tok, (opts && opts.url) || '', opts ? opts.active !== false : true) : -1;
                            if (id < 0) {
                                chrome.runtime.lastError = { message: 'tabs.create denied or invalid URL.' };
                                if (typeof cb === 'function') cb(undefined);
                                return Promise.reject(new Error(chrome.runtime.lastError.message));
                            }
                            chrome.runtime.lastError = null;
                            var tab = { id: id, url: (opts && opts.url) || '' };
                            if (typeof cb === 'function') cb(tab);
                            return Promise.resolve(tab);
                        },
                        update: function(tabId, opts, cb) {
                            var ok = (__gBridge && opts && opts.url) ? __gBridge.tabsUpdate(__tok, tabId || 0, opts.url) : false;
                            if (typeof cb === 'function') cb(ok ? { id: tabId, url: opts.url } : undefined);
                            return ok ? Promise.resolve({ id: tabId, url: opts.url }) : Promise.reject(new Error('tabs.update denied'));
                        },
                        remove: function(tabId, cb) {
                            var ok = __gBridge ? __gBridge.tabsRemove(__tok, Array.isArray(tabId) ? tabId[0] : tabId) : false;
                            if (typeof cb === 'function') cb();
                            return ok ? Promise.resolve() : Promise.reject(new Error('tabs.remove denied'));
                        },
                        reload: function(tabId, opts, cb) {
                            var ok = __gBridge ? __gBridge.tabsReload(__tok) : false;
                            if (typeof cb === 'function') cb();
                            return ok ? Promise.resolve() : Promise.reject(new Error('tabs.reload denied'));
                        },
                        sendMessage: function(tabId, msg, cb) {
                            chrome.runtime.lastError = { message: 'Cross-context tabs.sendMessage is not supported in WebView.' };
                            if (typeof cb === 'function') cb(undefined);
                            return Promise.reject(new Error(chrome.runtime.lastError.message));
                        }
                    },
                    scripting: {
                        executeScript: function(inj, cb) {
                            var ok = (__gBridge && inj && inj.func)
                                ? __gBridge.scriptingExecute(__tok, '(' + inj.func.toString() + ')()')
                                : false;
                            if (typeof cb === 'function') cb(ok ? [{}] : undefined);
                            return ok ? Promise.resolve([{}]) : Promise.reject(new Error('scripting.executeScript denied'));
                        },
                        insertCSS: function(inj, cb) {
                            var ok = (__gBridge && inj && inj.css) ? __gBridge.scriptingInsertCss(__tok, inj.css) : false;
                            if (typeof cb === 'function') cb();
                            return ok ? Promise.resolve() : Promise.reject(new Error('scripting.insertCSS denied'));
                        }
                    },
                    declarativeNetRequest: {
                        getDynamicRules: function(cb) {
                            var rules = [];
                            try { rules = JSON.parse(__gBridge ? __gBridge.dnrGetDynamicRules(__tok) : '[]'); } catch(_) {}
                            if (typeof cb === 'function') cb(rules);
                            return Promise.resolve(rules);
                        },
                        updateDynamicRules: function(opts, cb) {
                            var ok = (__gBridge && opts) ? __gBridge.dnrUpdateDynamicRules(
                                __tok,
                                JSON.stringify(opts.addRules || []),
                                JSON.stringify(opts.removeRuleIds || [])
                            ) : false;
                            if (typeof cb === 'function') cb();
                            return ok ? Promise.resolve() : Promise.reject(new Error('declarativeNetRequest.updateDynamicRules denied'));
                        }
                    },
                    downloads: {
                        download: function(opts, cb) {
                            var id = (__gBridge && opts && opts.url) ? __gBridge.downloadsStart(__tok, opts.url, opts.filename || '') : -1;
                            if (id < 0) {
                                chrome.runtime.lastError = { message: 'downloads.download denied or unsupported URL.' };
                                if (typeof cb === 'function') cb(undefined);
                                return Promise.reject(new Error(chrome.runtime.lastError.message));
                            }
                            chrome.runtime.lastError = null;
                            if (typeof cb === 'function') cb(id);
                            return Promise.resolve(id);
                        }
                    },
                    action: {
                        setBadgeText: function(opts, cb) {
                            if (__gBridge && opts) __gBridge.actionSetBadgeText(__tok, String(opts.text || ''));
                            if (typeof cb === 'function') cb();
                            return Promise.resolve();
                        },
                        setBadgeBackgroundColor: function(opts, cb) {
                            if (__gBridge && opts && typeof opts.color === 'string') __gBridge.actionSetBadgeColor(__tok, opts.color);
                            if (typeof cb === 'function') cb();
                            return Promise.resolve();
                        }
                    },
                    permissions: {
                        getAll: function(cb) {
                            var res = { permissions: [], origins: [] };
                            try { res = JSON.parse(__gBridge ? __gBridge.permissionsGetAll(__tok) : '{}'); } catch(_) {}
                            if (typeof cb === 'function') cb(res);
                            return Promise.resolve(res);
                        },
                        contains: function(req, cb) {
                            var all = { permissions: [], origins: [] };
                            try { all = JSON.parse(__gBridge ? __gBridge.permissionsGetAll(__tok) : '{}'); } catch(_) {}
                            var ok = true;
                            if (req && req.permissions) {
                                ok = req.permissions.every(function(p) { return all.permissions.indexOf(p) >= 0; });
                            }
                            if (ok && req && req.origins) {
                                ok = req.origins.every(function(o) { return all.origins.indexOf(o) >= 0; });
                            }
                            if (typeof cb === 'function') cb(ok);
                            return Promise.resolve(ok);
                        }
                    },
                    proxy: {
                        settings: {
                            get: function(details, cb) {
                                var cfg = { levelOfControl: 'not_controllable', value: { mode: 'system' } };
                                try { cfg = JSON.parse(__gBridge ? __gBridge.proxyGetSettings(__tok) : '{}'); } catch(_) {}
                                if (typeof cb === 'function') cb(cfg);
                                return Promise.resolve(cfg);
                            },
                            set: function(details, cb) {
                                chrome.runtime.lastError = { message: 'chrome.proxy.settings.set is not controllable in Android WebView.' };
                                if (typeof cb === 'function') cb();
                                return Promise.reject(new Error(chrome.runtime.lastError.message));
                            }
                        }
                    }
                };
                chrome.browserAction = chrome.action;
                window.chrome = chrome;
                window.browser = chrome;
            })();
        """.trimIndent()
    }

    private fun buildCssInjectionJs(extId: String, cssId: String, cssText: String): String {
        val quotedCss = JSONObject.quote(cssText)
        val quotedKey = JSONObject.quote("${extId}_$cssId")
        return """
            (function() {
                var key = $quotedKey;
                var existing = document.querySelector('style[data-gravity-ext="' + key + '"]');
                if (!existing) {
                    var s = document.createElement('style');
                    s.setAttribute('data-gravity-ext', key);
                    s.textContent = $quotedCss;
                    (document.head || document.documentElement).appendChild(s);
                }
            })();
        """.trimIndent()
    }

    private fun loadPersistedDynamicRules(extId: String): MutableList<DnrRule> {
        val raw = context.getSharedPreferences(storagePrefsName(extId), Context.MODE_PRIVATE)
            .getString(KEY_DYNAMIC_DNR, null) ?: return mutableListOf()
        val out = mutableListOf<DnrRule>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                ExtensionManifestParser.parseDnrRuleObject(obj)?.let { out.add(it) }
            }
        }
        return out
    }

    private fun persistDynamicRules(extId: String, rules: List<DnrRule>) {
        context.getSharedPreferences(storagePrefsName(extId), Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DYNAMIC_DNR, serializeDnrRules(rules).toString())
            .apply()
    }

    private fun serializeDnrRules(rules: List<DnrRule>): JSONArray {
        val arr = JSONArray()
        for (r in rules) {
            val cond = JSONObject().apply {
                r.urlFilter?.let { put("urlFilter", it) }
                r.regexFilter?.let { put("regexFilter", it) }
                put("isUrlFilterCaseSensitive", r.isCaseSensitive)
                r.domainType?.let { put("domainType", it) }
                if (r.resourceTypes.isNotEmpty()) put("resourceTypes", JSONArray(r.resourceTypes.toList()))
                if (r.excludedResourceTypes.isNotEmpty()) put("excludedResourceTypes", JSONArray(r.excludedResourceTypes.toList()))
                if (r.initiatorDomains.isNotEmpty()) put("initiatorDomains", JSONArray(r.initiatorDomains.toList()))
                if (r.excludedInitiatorDomains.isNotEmpty()) put("excludedInitiatorDomains", JSONArray(r.excludedInitiatorDomains.toList()))
                if (r.requestDomains.isNotEmpty()) put("requestDomains", JSONArray(r.requestDomains.toList()))
                if (r.excludedRequestDomains.isNotEmpty()) put("excludedRequestDomains", JSONArray(r.excludedRequestDomains.toList()))
            }
            val act = JSONObject().put("type", when (r.actionType) {
                DnrActionType.BLOCK -> "block"
                DnrActionType.ALLOW -> "allow"
                DnrActionType.UPGRADE_SCHEME -> "upgradeScheme"
                DnrActionType.REDIRECT -> "redirect"
                DnrActionType.ALLOW_ALL_REQUESTS -> "allowAllRequests"
            })
            if (r.redirectUrl != null) {
                act.put("redirect", JSONObject().put("url", r.redirectUrl))
            }
            arr.put(JSONObject().put("id", r.id).put("priority", r.priority).put("action", act).put("condition", cond))
        }
        return arr
    }

    private fun inferResourceType(url: String, acceptHeader: String?): String {
        val path = url.substringBefore('?').lowercase(Locale.ROOT)
        val accept = acceptHeader?.lowercase(Locale.ROOT).orEmpty()
        return when {
            path.endsWith(".js") || path.endsWith(".mjs") -> "script"
            path.endsWith(".css") -> "stylesheet"
            path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".jpeg") ||
                path.endsWith(".webp") || path.endsWith(".gif") || path.endsWith(".svg") ||
                accept.startsWith("image/") -> "image"
            path.endsWith(".woff") || path.endsWith(".woff2") || path.endsWith(".ttf") -> "font"
            path.endsWith(".mp4") || path.endsWith(".webm") || path.endsWith(".mp3") -> "media"
            accept.contains("application/json") -> "xmlhttprequest"
            else -> "other"
        }
    }

    private fun guessMime(path: String): String {
        val ext = path.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (ext) {
            "html", "htm" -> "text/html"
            "js", "mjs" -> "application/javascript"
            "css" -> "text/css"
            "json" -> "application/json"
            "svg" -> "image/svg+xml"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            "woff2" -> "font/woff2"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun storagePrefsName(extId: String): String = "gravity_ext_store_$extId"

    companion object {
        private const val PREFS_REGISTRY = "gravity_extensions_registry"
        private const val KEY_INSTALLED_JSON = "installed_extensions_v1"
        private const val KEY_DYNAMIC_DNR = "dynamic_dnr_rules_v1"

        internal fun isAllowedWebUrl(url: String): Boolean {
            val parsed = runCatching { Uri.parse(url) }.getOrNull() ?: return false
            val scheme = parsed.scheme?.lowercase(Locale.ROOT) ?: return false
            return (scheme == "http" || scheme == "https") && !parsed.host.isNullOrBlank()
        }

        internal fun sanitizeFilename(raw: String): String {
            val base = raw.replace('\\', '/').substringAfterLast('/').trim()
            val cleaned = base.replace(Regex("[^A-Za-z0-9._-]"), "_")
                .trimStart('.')
                .take(120)
            return cleaned.ifBlank { "download_${System.currentTimeMillis()}" }
        }
    }
}
