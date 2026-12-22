package com.gravity.browser.data

import android.content.Context
import android.content.SharedPreferences
import com.gravity.browser.model.BrowserPrivacySettings
import com.gravity.browser.model.JsSecurityMode
import com.gravity.browser.model.PreloadPagesMode
import com.gravity.browser.model.SafeBrowsingMode
import com.gravity.browser.model.SearchEngineIconKind
import com.gravity.browser.model.SearchEngineItem
import com.gravity.browser.model.SecureDnsMode
import com.gravity.browser.model.ThirdPartyCookiesMode
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local client-side persistence store backed by SharedPreferences for Search Engine selection,
 * custom search engines, and all Privacy & Security preferences.
 */
class BrowserPreferencesStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSelectedSearchEngineId(): String =
        prefs.getString(KEY_SEARCH_ENGINE_ID, "google") ?: "google"

    fun saveSelectedSearchEngineId(id: String) {
        prefs.edit().putString(KEY_SEARCH_ENGINE_ID, id).apply()
    }

    fun loadCustomSearchEngines(): List<SearchEngineItem> {
        val raw = prefs.getString(KEY_CUSTOM_ENGINES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        SearchEngineItem(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            domain = obj.getString("domain"),
                            queryUrlTemplate = obj.getString("queryUrlTemplate"),
                            iconKind = SearchEngineIconKind.CUSTOM,
                            isCustom = true
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomSearchEngines(engines: List<SearchEngineItem>) {
        val arr = JSONArray()
        engines.filter { it.isCustom }.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("domain", item.domain)
                    put("queryUrlTemplate", item.queryUrlTemplate)
                }
            )
        }
        prefs.edit().putString(KEY_CUSTOM_ENGINES, arr.toString()).apply()
    }

    fun loadPrivacySettings(): BrowserPrivacySettings = BrowserPrivacySettings(
        thirdPartyCookiesMode = enumOrDefault(
            prefs.getString(KEY_COOKIES_MODE, null),
            ThirdPartyCookiesMode.ALLOW
        ),
        sendDoNotTrack = prefs.getBoolean(KEY_DNT, false),
        preloadPagesMode = enumOrDefault(
            prefs.getString(KEY_PRELOAD_MODE, null),
            PreloadPagesMode.STANDARD
        ),
        lockIncognitoTabs = prefs.getBoolean(KEY_LOCK_INCOGNITO, false),
        safeBrowsingMode = enumOrDefault(
            prefs.getString(KEY_SAFE_BROWSING, null),
            SafeBrowsingMode.STANDARD
        ),
        warnCompromisedPasswords = prefs.getBoolean(KEY_WARN_PASSWORDS, true),
        alwaysUseSecureConnections = prefs.getBoolean(KEY_SECURE_CONN, true),
        secureDnsMode = enumOrDefault(
            prefs.getString(KEY_SECURE_DNS, null),
            SecureDnsMode.AUTOMATIC
        ),
        jsSecurityMode = enumOrDefault(
            prefs.getString(KEY_JS_SECURITY, null),
            JsSecurityMode.OPTIMIZED
        ),
        accessPaymentMethods = prefs.getBoolean(KEY_ACCESS_PAYMENTS, true)
    )

    fun savePrivacySettings(settings: BrowserPrivacySettings) {
        prefs.edit()
            .putString(KEY_COOKIES_MODE, settings.thirdPartyCookiesMode.name)
            .putBoolean(KEY_DNT, settings.sendDoNotTrack)
            .putString(KEY_PRELOAD_MODE, settings.preloadPagesMode.name)
            .putBoolean(KEY_LOCK_INCOGNITO, settings.lockIncognitoTabs)
            .putString(KEY_SAFE_BROWSING, settings.safeBrowsingMode.name)
            .putBoolean(KEY_WARN_PASSWORDS, settings.warnCompromisedPasswords)
            .putBoolean(KEY_SECURE_CONN, settings.alwaysUseSecureConnections)
            .putString(KEY_SECURE_DNS, settings.secureDnsMode.name)
            .putString(KEY_JS_SECURITY, settings.jsSecurityMode.name)
            .putBoolean(KEY_ACCESS_PAYMENTS, settings.accessPaymentMethods)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }

    companion object {
        private const val PREFS_NAME = "quickbrowse_settings_prefs"
        private const val KEY_SEARCH_ENGINE_ID = "selected_search_engine_id"
        private const val KEY_CUSTOM_ENGINES = "custom_search_engines_json"
        private const val KEY_COOKIES_MODE = "third_party_cookies_mode"
        private const val KEY_DNT = "send_do_not_track"
        private const val KEY_PRELOAD_MODE = "preload_pages_mode"
        private const val KEY_LOCK_INCOGNITO = "lock_incognito_tabs"
        private const val KEY_SAFE_BROWSING = "safe_browsing_mode"
        private const val KEY_WARN_PASSWORDS = "warn_compromised_passwords"
        private const val KEY_SECURE_CONN = "always_use_secure_connections"
        private const val KEY_SECURE_DNS = "secure_dns_mode"
        private const val KEY_JS_SECURITY = "js_security_mode"
        private const val KEY_ACCESS_PAYMENTS = "access_payment_methods"
    }
}
