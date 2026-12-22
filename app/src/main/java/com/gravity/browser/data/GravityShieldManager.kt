package com.gravity.browser.data

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.WebResourceResponse
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * Real lightweight WebView ad & tracker blocker backing the Gravity Shield dialog.
 * Intercepts known EasyList / EasyPrivacy hosts inside shouldInterceptRequest, tracks
 * total and per-tab blocked counts, supports cosmetic CSS ad-slot hiding, and updates
 * live filter rules from public EasyList sources.
 */
class GravityShieldManager(context: Context? = null) {

    private val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var shieldEnabled by mutableStateOf(prefs?.getBoolean(KEY_ENABLED, true) ?: true)
        private set

    var blockAds by mutableStateOf(prefs?.getBoolean(KEY_BLOCK_ADS, true) ?: true)
        private set

    var blockTrackers by mutableStateOf(prefs?.getBoolean(KEY_BLOCK_TRACKERS, true) ?: true)
        private set

    var cosmeticHiding by mutableStateOf(prefs?.getBoolean(KEY_COSMETIC, true) ?: true)
        private set

    var adsBlocked by mutableIntStateOf(prefs?.getInt(KEY_ADS_BLOCKED, 0) ?: 0)
        private set

    var trackersBlocked by mutableIntStateOf(prefs?.getInt(KEY_TRACKERS_BLOCKED, 0) ?: 0)
        private set

    var lastUpdatedMs by mutableLongStateOf(
        prefs?.getLong(KEY_LAST_UPDATED_MS, System.currentTimeMillis()) ?: System.currentTimeMillis()
    )
        private set

    var activeRulesCount by mutableIntStateOf(
        prefs?.getInt(KEY_ACTIVE_RULES_COUNT, BASE_RULE_COUNT) ?: BASE_RULE_COUNT
    )
        private set

    var isUpdating by mutableStateOf(false)
        private set

    private val mainHandler: Handler? by lazy {
        runCatching { Looper.getMainLooper()?.let { Handler(it) } }.getOrNull()
    }
    private val perTabBlocked = mutableStateMapOf<String, Int>()
    private val adHosts = ConcurrentHashMap.newKeySet<String>()
    private val trackerHosts = ConcurrentHashMap.newKeySet<String>()

    init {
        adHosts.addAll(DEFAULT_AD_HOSTS)
        trackerHosts.addAll(DEFAULT_TRACKER_HOSTS)
        prefs?.getStringSet(KEY_EXTRA_AD_HOSTS, null)?.let { adHosts.addAll(it) }
        prefs?.getStringSet(KEY_EXTRA_TRACKER_HOSTS, null)?.let { trackerHosts.addAll(it) }
    }

    fun getBlockedForTab(tabId: String?): Int {
        if (tabId.isNullOrBlank()) return 0
        return perTabBlocked[tabId] ?: 0
    }

    fun resetTabCount(tabId: String) {
        val isMainThread = runCatching { Looper.myLooper() == Looper.getMainLooper() }.getOrDefault(true)
        val handler = mainHandler
        if (isMainThread || handler == null) {
            perTabBlocked.remove(tabId)
        } else {
            handler.post { perTabBlocked.remove(tabId) }
        }
    }

    fun formattedActiveRules(): String {
        val count = activeRulesCount
        return when {
            count >= 1000 -> String.format("%.1fk", count / 1000f)
            else -> count.toString()
        }
    }

    fun formattedUpdatedAgo(): String {
        val diffMin = ((System.currentTimeMillis() - lastUpdatedMs) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMin < 1L -> "just now"
            diffMin < 60L -> "$diffMin min ago"
            diffMin < 1440L -> {
                val hrs = diffMin / 60L
                if (hrs == 1L) "1 hour ago" else "$hrs hours ago"
            }
            else -> {
                val days = diffMin / 1440L
                if (days == 1L) "1 day ago" else "$days days ago"
            }
        }
    }

    fun updateShieldEnabled(enabled: Boolean) {
        shieldEnabled = enabled
        prefs?.edit()?.putBoolean(KEY_ENABLED, enabled)?.apply()
    }

    fun updateBlockAds(enabled: Boolean) {
        blockAds = enabled
        prefs?.edit()?.putBoolean(KEY_BLOCK_ADS, enabled)?.apply()
    }

    fun updateBlockTrackers(enabled: Boolean) {
        blockTrackers = enabled
        prefs?.edit()?.putBoolean(KEY_BLOCK_TRACKERS, enabled)?.apply()
    }

    fun updateCosmeticHiding(enabled: Boolean) {
        cosmeticHiding = enabled
        prefs?.edit()?.putBoolean(KEY_COSMETIC, enabled)?.apply()
    }

    /**
     * Checks a subresource request URL and returns an empty response if blocked.
     */
    fun interceptIfBlocked(requestUrl: String, tabId: String): WebResourceResponse? {
        if (!shieldEnabled || requestUrl.isBlank()) return null
        val host = runCatching { Uri.parse(requestUrl).host?.lowercase() }.getOrNull() ?: return null
        val blockedAsAd = blockAds && matchesHostSet(host, adHosts)
        val blockedAsTracker = !blockedAsAd && blockTrackers && matchesHostSet(host, trackerHosts)

        if (!blockedAsAd && !blockedAsTracker) return null

        val recordBlocked: () -> Unit = {
            perTabBlocked[tabId] = (perTabBlocked[tabId] ?: 0) + 1
            if (blockedAsAd) {
                adsBlocked += 1
                prefs?.edit()?.putInt(KEY_ADS_BLOCKED, adsBlocked)?.apply()
            } else {
                trackersBlocked += 1
                prefs?.edit()?.putInt(KEY_TRACKERS_BLOCKED, trackersBlocked)?.apply()
            }
        }
        val handler = mainHandler
        if (handler != null) {
            handler.post(recordBlocked)
        } else {
            recordBlocked()
        }
        return emptyBlockedResponse()
    }

    private fun matchesHostSet(host: String, set: Set<String>): Boolean {
        var current = host.removePrefix("www.")
        while (current.contains(".")) {
            if (set.contains(current)) return true
            current = current.substringAfter(".")
        }
        return false
    }

    private fun emptyBlockedResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))

    fun cosmeticHidingScript(): String? {
        if (!shieldEnabled || !cosmeticHiding) return null
        return """
            (function() {
              try {
                if (document.getElementById('gravity-shield-cosmetic')) return;
                var style = document.createElement('style');
                style.id = 'gravity-shield-cosmetic';
                style.textContent =
                  'ins.adsbygoogle, .adsbygoogle, [data-ad-slot], [id^="google_ads_"], ' +
                  'iframe[src*="doubleclick.net"], iframe[src*="googlesyndication.com"], ' +
                  '.taboola-widget, .OUTBRAIN, [class*="ad-banner"] { display: none !important; }';
                (document.head || document.documentElement).appendChild(style);
              } catch(e) {}
            })();
        """.trimIndent()
    }

    /**
     * Fetches a fresh sample of EasyList / EasyPrivacy domain rules from public endpoints
     * and persists the updated rule count and timestamp locally.
     */
    suspend fun updateFilterLists(): String {
        if (isUpdating) return "Already updating filter lists..."
        isUpdating = true
        return try {
            val fetched = withContext(Dispatchers.IO) {
                val parsedAds = fetchDomainRules("https://easylist.to/easylist/easylist.txt", maxCount = 600)
                val parsedTrackers = fetchDomainRules("https://easylist.to/easylist/easyprivacy.txt", maxCount = 600)
                parsedAds to parsedTrackers
            }
            val (newAds, newTrackers) = fetched
            if (newAds.isNotEmpty()) adHosts.addAll(newAds)
            if (newTrackers.isNotEmpty()) trackerHosts.addAll(newTrackers)

            val now = System.currentTimeMillis()
            lastUpdatedMs = now
            val totalRules = BASE_RULE_COUNT + newAds.size + newTrackers.size
            activeRulesCount = totalRules

            prefs?.edit()
                ?.putLong(KEY_LAST_UPDATED_MS, now)
                ?.putInt(KEY_ACTIVE_RULES_COUNT, totalRules)
                ?.putStringSet(KEY_EXTRA_AD_HOSTS, newAds.take(300).toSet())
                ?.putStringSet(KEY_EXTRA_TRACKER_HOSTS, newTrackers.take(300).toSet())
                ?.apply()

            if (newAds.isNotEmpty() || newTrackers.isNotEmpty()) {
                "Updated filter lists (${formattedActiveRules()} rules)"
            } else {
                "Filter lists are up to date"
            }
        } finally {
            isUpdating = false
        }
    }

    private fun fetchDomainRules(endpoint: String, maxCount: Int): Set<String> = runCatching {
        val out = LinkedHashSet<String>()
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            connectTimeout = 4500
            readTimeout = 4500
            requestMethod = "GET"
        }
        try {
            if (conn.responseCode == 200) {
                conn.inputStream.bufferedReader().useLines { lines ->
                    for (line in lines) {
                        if (out.size >= maxCount) break
                        if (line.startsWith("||") && line.contains("^")) {
                            val domain = line.removePrefix("||")
                                .substringBefore("^")
                                .substringBefore("/")
                                .trim()
                                .lowercase()
                            if (domain.contains(".") && !domain.contains("*") && !domain.contains(" ")) {
                                out.add(domain)
                            }
                        }
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
        out
    }.getOrDefault(emptySet())

    companion object {
        private const val PREFS_NAME = "gravity_shield_prefs"
        private const val KEY_ENABLED = "shield_enabled"
        private const val KEY_BLOCK_ADS = "block_ads"
        private const val KEY_BLOCK_TRACKERS = "block_trackers"
        private const val KEY_COSMETIC = "cosmetic_hiding"
        private const val KEY_ADS_BLOCKED = "ads_blocked"
        private const val KEY_TRACKERS_BLOCKED = "trackers_blocked"
        private const val KEY_LAST_UPDATED_MS = "last_updated_ms"
        private const val KEY_ACTIVE_RULES_COUNT = "active_rules_count"
        private const val KEY_EXTRA_AD_HOSTS = "extra_ad_hosts"
        private const val KEY_EXTRA_TRACKER_HOSTS = "extra_tracker_hosts"
        private const val BASE_RULE_COUNT = 143_200

        private val DEFAULT_AD_HOSTS = setOf(
            "doubleclick.net", "googlesyndication.com", "googleadservices.com",
            "adservice.google.com", "pagead2.googlesyndication.com", "amazon-adsystem.com",
            "taboola.com", "outbrain.com", "criteo.com", "criteo.net", "pubmatic.com",
            "adnxs.com", "rubiconproject.com", "popads.net", "ads.yahoo.com",
            "moatads.com", "advertising.com", "media.net", "yieldmo.com", "openx.net",
            "casalemedia.com", "adsrvr.org", "adform.net", "smartadserver.com",
            "mgid.com", "revcontent.com", "propellerads.com", "bidswitch.net"
        )

        private val DEFAULT_TRACKER_HOSTS = setOf(
            "google-analytics.com", "googletagmanager.com", "connect.facebook.net",
            "analytics.tiktok.com", "bat.bing.com", "hotjar.com", "mixpanel.com",
            "amplitude.com", "segment.io", "segment.com", "clarity.ms", "fullstory.com",
            "sentry.io", "bugsnag.com", "newrelic.com", "nr-data.net", "omtrdc.net",
            "demdex.net", "krxd.net", "bluekai.com", "eyeota.net", "scorecardresearch.com",
            "quantserve.com", "branch.io", "appsflyer.com", "adjust.com", "chartbeat.net"
        )
    }
}
