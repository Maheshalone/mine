package com.gravity.browser.model

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import com.gravity.browser.R
import com.gravity.browser.ui.components.PublisherBadgeStyle
import com.gravity.browser.ui.components.ShortcutBrand

data class ShortcutItem(
    val id: String,
    val title: String,
    val url: String,
    val brand: ShortcutBrand,
    val iconUrl: String? = null,
    val isPinned: Boolean = false
)

enum class CardOverlayStyle {
    NONE,
    AUTOCAR_OLD_NEW_SCOOP
}

data class DiscoverArticle(
    val id: String,
    val headline: String,
    val publisherName: String,
    val timeAgo: String,
    val publisherBadge: PublisherBadgeStyle,
    val publisherIconUrl: String? = null,
    @DrawableRes val imageRes: Int? = null,
    val showImageInFeed: Boolean = true,
    val isLeadCompactHeadline: Boolean = false,
    val overlayStyle: CardOverlayStyle = CardOverlayStyle.NONE
)

data class OpenTab(
    val id: String,
    val title: String = "New tab",
    val url: String = "",
    val isIncognito: Boolean = false,
    val groupId: String? = null,
    val lastVisitedMs: Long = System.currentTimeMillis(),
    val previewBitmap: Bitmap? = null,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopSite: Boolean = false
) {
    val isNewTab: Boolean get() = url.isBlank()
    val domain: String
        get() = url
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .substringBefore("/")
            .substringBefore("?")
}

data class TabGroup(
    val id: String,
    val title: String,
    val colorHex: Long
)

data class HistoryVisit(
    val id: String,
    val title: String,
    val url: String,
    val domain: String,
    val timestampMs: Long = System.currentTimeMillis()
)

enum class RecentlyClosedIconStyle {
    YOUTUBE_MUSIC,
    GOOGLE_PLAY,
    SOUNDHELIX,
    GENERIC
}

data class RecentlyClosedTab(
    val id: String,
    val title: String,
    val url: String,
    val domain: String,
    val iconUrl: String? = null,
    val fallbackStyle: RecentlyClosedIconStyle = RecentlyClosedIconStyle.GENERIC,
    val closedAtMs: Long = System.currentTimeMillis()
)

enum class ActiveScreen {
    HOME_OR_WEB,
    TABS,
    RECENT_TABS,
    SETTINGS,
    SEARCH_ENGINE,
    MANAGE_SEARCH_ENGINES,
    PRIVACY_SECURITY,
    HISTORY,
    DOWNLOADS,
    TOOLS,
    STATUS_SAVER,
    STATUS_RECENT,
    STATUS_SAVED,
    WHATSAPP_CLEAN_SCAN,
    WHATSAPP_CLEAN_RESULT,
    WHATSAPP_FILES,
    FILE_MANAGER_RECENT,
    WEB_CACHE_SCAN,
    WEB_CACHE_RESULT,
    LARGE_FILES_SCAN,
    LARGE_FILES_RESULT,
    LARGE_MEDIA_FILES,
    VIDEOS_CLEAN_SCAN,
    VIDEOS_CLEAN_RESULT,
    VIDEOS_CLEAN_CATEGORY_GRID,
    MUSIC_LIBRARY,
    MUSIC_NOW_PLAYING,
    MUSIC_SELECT_SONGS,
    MUSIC_SETTINGS,
    FILE_MANAGER_VIDEOS,
    FILE_MANAGER_VIDEOS_ALL,
    FILE_MANAGER_IMAGES,
    FILE_MANAGER_IMAGES_ALL,
    FILE_MANAGER_APPS,
    FILE_MANAGER_ZIPPED,
    FILE_MANAGER_PAGES,
    FILE_MANAGER_INSTAGRAM,
    FILE_MANAGER_OTHERS,
    FILE_MANAGER_STORAGE,
    EXTENSIONS
}

/* ==================== Search Engine & Privacy Settings Models ==================== */

enum class SearchEngineIconKind {
    GOOGLE,
    DUCKDUCKGO,
    BRAVE,
    BING,
    ECOSIA,
    CUSTOM
}

data class SearchEngineItem(
    val id: String,
    val name: String,
    val domain: String,
    val queryUrlTemplate: String,
    val iconKind: SearchEngineIconKind = SearchEngineIconKind.CUSTOM,
    val isCustom: Boolean = false
)

enum class ThirdPartyCookiesMode(val label: String, val summary: String) {
    ALLOW("Allow third-party cookies", "Third-party cookies are allowed"),
    BLOCK_IN_INCOGNITO(
        "Block third-party cookies in Incognito",
        "Third-party cookies are blocked in Incognito"
    ),
    BLOCK("Block third-party cookies", "Third-party cookies are blocked")
}

enum class PreloadPagesMode(val label: String, val summary: String) {
    STANDARD("Standard preloading", "Standard preloading"),
    EXTENDED("Extended preloading", "Extended preloading"),
    NONE("No preloading", "No preloading")
}

enum class SafeBrowsingMode(val label: String, val summary: String) {
    ENHANCED("Enhanced protection", "Enhanced protection is on"),
    STANDARD("Standard protection", "Standard protection is on"),
    NONE("No protection", "Safe Browsing is turned off")
}

enum class SecureDnsMode(val label: String, val summary: String, val dohHost: String?) {
    AUTOMATIC("Automatic", "Automatic", null),
    CLOUDFLARE("Cloudflare (1.1.1.1)", "Cloudflare (1.1.1.1)", "https://cloudflare-dns.com/dns-query"),
    GOOGLE("Google (Public DNS)", "Google (Public DNS)", "https://dns.google/dns-query"),
    QUAD9("Quad9 (9.9.9.9)", "Quad9 (9.9.9.9)", "https://dns.quad9.net/dns-query"),
    OFF("Off", "Off", null)
}

enum class JsSecurityMode(val label: String, val summary: String) {
    OPTIMIZED("Standard (JavaScript on)", "Sites are faster but less secure"),
    STRICT("Restricted (JavaScript off)", "Stronger security, some sites may break")
}

data class BrowserPrivacySettings(
    val thirdPartyCookiesMode: ThirdPartyCookiesMode = ThirdPartyCookiesMode.ALLOW,
    val sendDoNotTrack: Boolean = false,
    val preloadPagesMode: PreloadPagesMode = PreloadPagesMode.STANDARD,
    val lockIncognitoTabs: Boolean = false,
    val safeBrowsingMode: SafeBrowsingMode = SafeBrowsingMode.STANDARD,
    val warnCompromisedPasswords: Boolean = true,
    val alwaysUseSecureConnections: Boolean = true,
    val secureDnsMode: SecureDnsMode = SecureDnsMode.AUTOMATIC,
    val jsSecurityMode: JsSecurityMode = JsSecurityMode.OPTIMIZED,
    val accessPaymentMethods: Boolean = true
)

object BrowserStaticContent {

    fun faviconUrl(domain: String, sizePx: Int = 128): String =
        "https://www.google.com/s2/favicons?domain=$domain&sz=$sizePx"

    val defaultSearchEngines: List<SearchEngineItem> = listOf(
        SearchEngineItem(
            id = "google",
            name = "Google",
            domain = "google.com",
            queryUrlTemplate = "https://www.google.com/search?q=%s",
            iconKind = SearchEngineIconKind.GOOGLE
        ),
        SearchEngineItem(
            id = "duckduckgo",
            name = "DuckDuckGo",
            domain = "duckduckgo.com",
            queryUrlTemplate = "https://duckduckgo.com/?q=%s",
            iconKind = SearchEngineIconKind.DUCKDUCKGO
        ),
        SearchEngineItem(
            id = "brave",
            name = "Brave",
            domain = "search.brave.com",
            queryUrlTemplate = "https://search.brave.com/search?q=%s",
            iconKind = SearchEngineIconKind.BRAVE
        ),
        SearchEngineItem(
            id = "bing",
            name = "Microsoft Bing",
            domain = "bing.com",
            queryUrlTemplate = "https://www.bing.com/search?q=%s",
            iconKind = SearchEngineIconKind.BING
        ),
        SearchEngineItem(
            id = "ecosia",
            name = "Ecosia",
            domain = "ecosia.org",
            queryUrlTemplate = "https://www.ecosia.org/search?q=%s",
            iconKind = SearchEngineIconKind.ECOSIA
        )
    )

    val defaultRecentlyClosed: List<RecentlyClosedTab> = listOf(
        RecentlyClosedTab(
            id = "rc_yt_music",
            title = "YouTube Music",
            url = "https://music.youtube.com",
            domain = "youtube.com",
            iconUrl = faviconUrl("music.youtube.com", 128),
            fallbackStyle = RecentlyClosedIconStyle.YOUTUBE_MUSIC
        ),
        RecentlyClosedTab(
            id = "rc_google_meet_play",
            title = "Google Meet - Apps on Google Play",
            url = "https://play.google.com/store/apps/details?id=com.google.android.apps.tachyon",
            domain = "google.com",
            iconUrl = faviconUrl("play.google.com", 128),
            fallbackStyle = RecentlyClosedIconStyle.GOOGLE_PLAY
        ),
        RecentlyClosedTab(
            id = "rc_soundhelix",
            title = "www.soundhelix.com/examples/mp...",
            url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
            domain = "soundhelix.com",
            iconUrl = faviconUrl("soundhelix.com", 128),
            fallbackStyle = RecentlyClosedIconStyle.SOUNDHELIX
        )
    )

    val shortcuts: List<ShortcutItem> = listOf(
        ShortcutItem("yt", "YouTube", "https://m.youtube.com", ShortcutBrand.YOUTUBE, faviconUrl("youtube.com", 128)),
        ShortcutItem("fb", "Facebook", "https://m.facebook.com", ShortcutBrand.FACEBOOK, faviconUrl("facebook.com", 128)),
        ShortcutItem("amz", "Amazon", "https://www.amazon.in", ShortcutBrand.AMAZON, faviconUrl("amazon.com", 128)),
        ShortcutItem("wiki", "Wikipedia", "https://en.m.wikipedia.org", ShortcutBrand.WIKIPEDIA, faviconUrl("wikipedia.org", 128)),
        ShortcutItem("ig", "Instagram", "https://www.instagram.com", ShortcutBrand.INSTAGRAM, faviconUrl("instagram.com", 128)),
        ShortcutItem("rdt", "Reddit", "https://www.reddit.com", ShortcutBrand.REDDIT, faviconUrl("reddit.com", 128)),
        ShortcutItem("li", "LinkedIn", "https://www.linkedin.com", ShortcutBrand.LINKEDIN, faviconUrl("linkedin.com", 128)),
        ShortcutItem("add", "+ Add", "", ShortcutBrand.ADD_ACTION, null)
    )

    val discoverArticles: List<DiscoverArticle> = listOf(
        DiscoverArticle(
            id = "art_pixel_warning",
            headline = "Google Readies 24-Hour Warning For Pixel 11 Photos",
            publisherName = "9to5Android",
            timeAgo = "6h",
            publisherBadge = PublisherBadgeStyle.ANDROID_INSIDER,
            publisherIconUrl = faviconUrl("9to5google.com", 64),
            imageRes = null,
            showImageInFeed = false,
            isLeadCompactHeadline = true
        ),
        DiscoverArticle(
            id = "art_jio_telangana",
            headline = "Jio Launches Smart School Programme in Telangana",
            publisherName = "The Hans India",
            timeAgo = "1d",
            publisherBadge = PublisherBadgeStyle.HANS_INDIA,
            publisherIconUrl = faviconUrl("thehansindia.com", 64),
            imageRes = R.drawable.img_feed_telangana_school_1797451297990,
            showImageInFeed = true
        ),
        DiscoverArticle(
            id = "art_autocar_scoop",
            headline = "2026 Naked Streetfighter Facelift Spotted: Old vs New Design Compared",
            publisherName = "Autocar India",
            timeAgo = "4h",
            publisherBadge = PublisherBadgeStyle.AUTOCAR,
            publisherIconUrl = faviconUrl("autocarindia.com", 64),
            imageRes = R.drawable.img_feed_bike_comparison_1797451295721,
            showImageInFeed = true,
            overlayStyle = CardOverlayStyle.AUTOCAR_OLD_NEW_SCOOP
        ),
        DiscoverArticle(
            id = "art_pixel_gallery",
            headline = "Hands-On With Smarter On-Device Photo Sorting on Android",
            publisherName = "9to5Android",
            timeAgo = "8h",
            publisherBadge = PublisherBadgeStyle.ANDROID_INSIDER,
            publisherIconUrl = faviconUrl("9to5google.com", 64),
            imageRes = R.drawable.img_feed_pixel_photos_1797451299407,
            showImageInFeed = true
        ),
        DiscoverArticle(
            id = "art_hyderabad_metro",
            headline = "Hyderabad Metro Phase 2 Airport Link Clears Detailed Viaduct Review",
            publisherName = "Deccan Chronicle",
            timeAgo = "9h",
            publisherBadge = PublisherBadgeStyle.DECCAN_CHRONICLE,
            publisherIconUrl = faviconUrl("deccanchronicle.com", 64),
            imageRes = R.drawable.img_feed_metro_transit_1797451297247,
            showImageInFeed = true
        )
    )
}
