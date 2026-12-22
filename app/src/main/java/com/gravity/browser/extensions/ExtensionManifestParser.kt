package com.gravity.browser.extensions

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

/**
 * Native Kotlin port of Chromium's `extensions/common` manifest parser,
 * `_locales` i18n message resolver, permission classifier, and MV3 DNR ruleset loader.
 */
object ExtensionManifestParser {

    private const val MAX_DNR_RULES_PER_EXTENSION = 50_000

    private val SUPPORTED_API_PERMISSIONS = setOf(
        "storage",
        "tabs",
        "activetab",
        "scripting",
        "declarativenetrequest",
        "declarativenetrequestwithhostaccess",
        "declarativenetrequestfeedback",
        "downloads"
    )

    fun parseManifest(
        installDir: File,
        unpack: CrxUnpackResult
    ): InstalledExtension {
        val manifestFile = File(installDir, "manifest.json")
        if (!manifestFile.isFile) {
            throw IllegalArgumentException("manifest.json is missing from extension root.")
        }

        val json = JSONObject(manifestFile.readText(Charsets.UTF_8))
        val manifestVersion = json.optInt("manifest_version", -1)
        if (manifestVersion !in setOf(2, 3)) {
            throw IllegalArgumentException("Unsupported manifest_version: $manifestVersion (only MV2 and MV3 are supported).")
        }

        val defaultLocale = json.optString("default_locale", "en").ifBlank { "en" }
        val messages = loadLocaleMessages(installDir, defaultLocale)

        fun resolveMsg(raw: String?): String {
            if (raw.isNullOrBlank()) return ""
            return Regex("__MSG_([A-Za-z0-9_@]+)__").replace(raw) { match ->
                val key = match.groupValues[1]
                messages[key] ?: messages[key.lowercase(Locale.ROOT)] ?: match.value
            }
        }

        val name = resolveMsg(json.optString("name")).trim()
        if (name.isEmpty()) {
            throw IllegalArgumentException("manifest.json is missing required 'name' field.")
        }
        val version = json.optString("version", "").trim()
        if (version.isEmpty()) {
            throw IllegalArgumentException("manifest.json is missing required 'version' field.")
        }
        val description = resolveMsg(json.optString("description"))

        // Permissions & host permissions (MV2 combines them in `permissions`; MV3 separates `host_permissions`)
        val apiPerms = mutableListOf<String>()
        val hostPerms = mutableListOf<String>()

        fun classifyPerm(perm: String) {
            val trimmed = perm.trim()
            if (trimmed.isEmpty()) return
            if (trimmed == "<all_urls>" || trimmed.contains("://")) {
                if (trimmed !in hostPerms) hostPerms.add(trimmed)
            } else {
                if (trimmed !in apiPerms) apiPerms.add(trimmed)
            }
        }

        json.optJSONArray("permissions")?.let { arr ->
            for (i in 0 until arr.length()) classifyPerm(arr.optString(i))
        }
        json.optJSONArray("host_permissions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val h = arr.optString(i).trim()
                if (h.isNotEmpty() && h !in hostPerms) hostPerms.add(h)
            }
        }

        // Background scripts / MV3 service worker inspection (explicitly tracked as unsupported in WebView runtime)
        val bgObj = json.optJSONObject("background")
        val bgServiceWorker = bgObj?.optString("service_worker")?.trim()?.takeIf { it.isNotBlank() }
        val bgScripts = jsonArrayToStringList(bgObj?.optJSONArray("scripts"))
        val bgPage = bgObj?.optString("page")?.trim()?.takeIf { it.isNotBlank() }

        val unsupported = mutableListOf<String>()
        if (bgServiceWorker != null) unsupported.add("background.service_worker ($bgServiceWorker)")
        if (bgScripts.isNotEmpty()) unsupported.add("background.scripts (${bgScripts.size} file(s))")
        if (bgPage != null) unsupported.add("background.page ($bgPage)")
        if (json.has("commands")) unsupported.add("commands")
        if (json.has("devtools_page")) unsupported.add("devtools_page")
        if (json.has("side_panel")) unsupported.add("side_panel")
        for (p in apiPerms) {
            val lower = p.lowercase(Locale.ROOT)
            if (lower !in SUPPORTED_API_PERMISSIONS) {
                unsupported.add("api:$p")
            }
        }

        // Icons: pick highest resolution PNG/JPG/WEBP icon available
        val iconPath = pickBestIconPath(json.optJSONObject("icons"), installDir)

        // Action / browser_action / page_action
        val actionObj = json.optJSONObject("action")
            ?: json.optJSONObject("browser_action")
            ?: json.optJSONObject("page_action")
        val actionIcon = actionObj?.let { obj ->
            val iconVal = obj.opt("default_icon")
            when (iconVal) {
                is String -> iconVal.trimStart('/')
                is JSONObject -> pickBestIconPath(iconVal, installDir)
                else -> null
            }
        } ?: iconPath
        val actionMeta = ExtensionActionMeta(
            defaultPopup = actionObj?.optString("default_popup")?.trimStart('/')?.takeIf { it.isNotBlank() },
            defaultTitle = resolveMsg(actionObj?.optString("default_title")).ifBlank { name },
            defaultIconPath = actionIcon
        )

        // Content scripts
        val contentScripts = mutableListOf<ExtensionContentScript>()
        json.optJSONArray("content_scripts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val csObj = arr.optJSONObject(i) ?: continue
                val matches = jsonArrayToStringList(csObj.optJSONArray("matches"))
                if (matches.isEmpty()) continue
                contentScripts.add(
                    ExtensionContentScript(
                        matches = matches,
                        excludeMatches = jsonArrayToStringList(csObj.optJSONArray("exclude_matches")),
                        jsFiles = jsonArrayToStringList(csObj.optJSONArray("js")).map { it.trimStart('/') },
                        cssFiles = jsonArrayToStringList(csObj.optJSONArray("css")).map { it.trimStart('/') },
                        runAt = ContentScriptRunAt.fromRaw(csObj.optString("run_at")),
                        allFrames = csObj.optBoolean("all_frames", false)
                    )
                )
            }
        }

        // Declarative Net Request static rule resources (MV3)
        val dnrResources = mutableListOf<DnrRuleResource>()
        json.optJSONObject("declarative_net_request")
            ?.optJSONArray("rule_resources")
            ?.let { arr ->
                for (i in 0 until arr.length()) {
                    val r = arr.optJSONObject(i) ?: continue
                    val rid = r.optString("id").trim()
                    val rpath = r.optString("path").trim().trimStart('/')
                    if (rid.isNotEmpty() && rpath.isNotEmpty()) {
                        dnrResources.add(
                            DnrRuleResource(
                                id = rid,
                                enabled = r.optBoolean("enabled", true),
                                path = rpath
                            )
                        )
                    }
                }
            }

        val initialGranted = (apiPerms + hostPerms).toSet()

        return InstalledExtension(
            id = unpack.extensionId,
            name = name,
            version = version,
            description = description,
            manifestVersion = manifestVersion,
            installDirPath = installDir.absolutePath,
            iconRelativePath = iconPath ?: actionIcon,
            packageFormat = unpack.format,
            signatureVerified = unpack.signatureVerified,
            verificationNote = unpack.verificationNote,
            enabled = true,
            permissions = apiPerms,
            hostPermissions = hostPerms,
            grantedPermissions = initialGranted,
            contentScripts = contentScripts,
            action = actionMeta,
            dnrRuleResources = dnrResources,
            backgroundServiceWorker = bgServiceWorker,
            backgroundScripts = bgScripts,
            backgroundPage = bgPage,
            unsupportedFeatures = unsupported.distinct(),
            loadedDnrRuleCount = 0,
            blockedRequestCount = 0L,
            installedAtMs = System.currentTimeMillis()
        )
    }

    /**
     * Parses real MV3 `declarative_net_request` JSON rulesets bundled inside the extension.
     */
    fun loadDnrRules(extension: InstalledExtension): List<DnrRule> {
        val installDir = File(extension.installDirPath)
        if (!installDir.isDirectory) return emptyList()
        val canonicalRoot = installDir.canonicalPath + File.separator
        val rules = mutableListOf<DnrRule>()

        for (res in extension.dnrRuleResources) {
            if (!res.enabled) continue
            if (rules.size >= MAX_DNR_RULES_PER_EXTENSION) break
            val ruleFile = File(installDir, res.path)
            if (!ruleFile.isFile || !ruleFile.canonicalPath.startsWith(canonicalRoot)) continue
            runCatching {
                val arr = JSONArray(ruleFile.readText(Charsets.UTF_8))
                for (i in 0 until arr.length()) {
                    if (rules.size >= MAX_DNR_RULES_PER_EXTENSION) break
                    val obj = arr.optJSONObject(i) ?: continue
                    parseDnrRuleObject(obj)?.let { rules.add(it) }
                }
            }
        }
        return rules.sortedByDescending { it.priority }
    }

    fun parseDnrRuleObject(obj: JSONObject): DnrRule? {
        val id = obj.optInt("id", -1)
        if (id < 0) return null
        val priority = obj.optInt("priority", 1)
        val actionObj = obj.optJSONObject("action") ?: return null
        val actionType = when (actionObj.optString("type").lowercase(Locale.ROOT)) {
            "block" -> DnrActionType.BLOCK
            "allow" -> DnrActionType.ALLOW
            "upgradescheme" -> DnrActionType.UPGRADE_SCHEME
            "redirect" -> DnrActionType.REDIRECT
            "allowallrequests" -> DnrActionType.ALLOW_ALL_REQUESTS
            else -> return null
        }
        val redirectUrl = actionObj.optJSONObject("redirect")?.optString("url")?.takeIf { it.isNotBlank() }

        val cond = obj.optJSONObject("condition") ?: JSONObject()
        val domainType = cond.optString("domainType").trim().takeIf {
            it.equals("firstParty", ignoreCase = true) || it.equals("thirdParty", ignoreCase = true)
        }?.let {
            if (it.equals("firstParty", ignoreCase = true)) "firstParty" else "thirdParty"
        }

        return DnrRule(
            id = id,
            priority = priority,
            actionType = actionType,
            redirectUrl = redirectUrl,
            urlFilter = cond.optString("urlFilter").takeIf { it.isNotBlank() },
            regexFilter = cond.optString("regexFilter").takeIf { it.isNotBlank() },
            isCaseSensitive = cond.optBoolean("isUrlFilterCaseSensitive", false),
            domainType = domainType,
            resourceTypes = jsonArrayToStringList(cond.optJSONArray("resourceTypes"))
                .map { it.lowercase(Locale.ROOT) }.toSet(),
            excludedResourceTypes = jsonArrayToStringList(cond.optJSONArray("excludedResourceTypes"))
                .map { it.lowercase(Locale.ROOT) }.toSet(),
            initiatorDomains = jsonArrayToStringList(cond.optJSONArray("initiatorDomains"))
                .ifEmpty { jsonArrayToStringList(cond.optJSONArray("domains")) }
                .map { it.lowercase(Locale.ROOT) }.toSet(),
            excludedInitiatorDomains = jsonArrayToStringList(cond.optJSONArray("excludedInitiatorDomains"))
                .ifEmpty { jsonArrayToStringList(cond.optJSONArray("excludedDomains")) }
                .map { it.lowercase(Locale.ROOT) }.toSet(),
            requestDomains = jsonArrayToStringList(cond.optJSONArray("requestDomains"))
                .map { it.lowercase(Locale.ROOT) }.toSet(),
            excludedRequestDomains = jsonArrayToStringList(cond.optJSONArray("excludedRequestDomains"))
                .map { it.lowercase(Locale.ROOT) }.toSet()
        )
    }

    fun describePermission(permission: String): ExtensionPermissionInfo {
        val isHost = permission == "<all_urls>" || permission.contains("://")
        if (isHost) {
            return ExtensionPermissionInfo(
                name = permission,
                label = if (permission == "<all_urls>" || permission == "*://*/*") {
                    "Read & change data on all websites"
                } else {
                    "Site access: $permission"
                },
                description = "Allows content scripts and rules to run on matching web pages.",
                isHostPermission = true,
                isHighPrivilege = permission == "<all_urls>" || permission == "*://*/*"
            )
        }
        return when (permission.lowercase(Locale.ROOT)) {
            "storage" -> ExtensionPermissionInfo(
                name = permission,
                label = "Local extension storage",
                description = "Store settings and state in Gravity Browser's isolated extension store."
            )
            "tabs" -> ExtensionPermissionInfo(
                name = permission,
                label = "Browser tabs",
                description = "Read tab titles/URLs and open, update, or close tabs.",
                isHighPrivilege = true
            )
            "activetab" -> ExtensionPermissionInfo(
                name = permission,
                label = "Active tab access",
                description = "Access the currently active tab when you invoke the extension."
            )
            "scripting" -> ExtensionPermissionInfo(
                name = permission,
                label = "WebView script injection",
                description = "Inject JavaScript and CSS into permitted web pages.",
                isHighPrivilege = true
            )
            "declarativenetrequest", "declarativenetrequestwithhostaccess" -> ExtensionPermissionInfo(
                name = permission,
                label = "Network request filtering",
                description = "Block or filter subresource requests using declarative rulesets."
            )
            "webrequest", "webrequestblocking" -> ExtensionPermissionInfo(
                name = permission,
                label = "Web request interception (unsupported in WebView)",
                description = "MV2 blocking webRequest listeners are not supported on Android WebView; use declarativeNetRequest.",
                isHighPrivilege = true
            )
            "downloads" -> ExtensionPermissionInfo(
                name = permission,
                label = "Manage downloads",
                description = "Start downloads via Android's native DownloadManager."
            )
            "proxy" -> ExtensionPermissionInfo(
                name = permission,
                label = "Proxy configuration (read-only metadata)",
                description = "Per-extension WebView proxy routing is not controllable on Android WebView.",
                isHighPrivilege = true
            )
            "cookies" -> ExtensionPermissionInfo(
                name = permission,
                label = "Cookies access (unsupported)",
                description = "chrome.cookies API is not implemented in this runtime.",
                isHighPrivilege = true
            )
            else -> ExtensionPermissionInfo(
                name = permission,
                label = permission,
                description = "Chrome extension API permission."
            )
        }
    }

    fun loadLocaleMessages(installDir: File, defaultLocale: String): Map<String, String> {
        val localesDir = File(installDir, "_locales")
        if (!localesDir.isDirectory) return emptyMap()
        val candidates = listOf(
            File(localesDir, "$defaultLocale/messages.json"),
            File(localesDir, "en/messages.json"),
            File(localesDir, "en_US/messages.json")
        )
        val msgFile = candidates.firstOrNull { it.isFile }
            ?: localesDir.listFiles()?.firstOrNull { File(it, "messages.json").isFile }?.let { File(it, "messages.json") }
            ?: return emptyMap()

        val map = mutableMapOf<String, String>()
        runCatching {
            val root = JSONObject(msgFile.readText(Charsets.UTF_8))
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val msg = root.optJSONObject(key)?.optString("message")
                if (!msg.isNullOrEmpty()) {
                    map[key] = msg
                    map[key.lowercase(Locale.ROOT)] = msg
                }
            }
        }
        return map
    }

    private fun pickBestIconPath(iconsObj: JSONObject?, installDir: File): String? {
        if (iconsObj == null) return null
        val keys = iconsObj.keys().asSequence().toList()
            .sortedByDescending { it.toIntOrNull() ?: 0 }
        for (k in keys) {
            val rel = iconsObj.optString(k).trim().trimStart('/')
            if (rel.isNotEmpty() && File(installDir, rel).isFile) {
                return rel
            }
        }
        return null
    }

    private fun jsonArrayToStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val out = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val s = arr.optString(i).trim()
            if (s.isNotEmpty()) out.add(s)
        }
        return out
    }
}
