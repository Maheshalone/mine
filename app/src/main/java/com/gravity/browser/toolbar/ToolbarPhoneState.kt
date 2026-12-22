package com.gravity.browser.toolbar

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Port of Chromium's `org.chromium.chrome.browser.toolbar.top.ToolbarPhone` timing constants,
 * state enums, color blending helpers, and pure layout/hairline computation rules.
 */
object ToolbarPhoneConstants {
    /** The amount of time transitioning from one theme color to another should take in ms. */
    const val THEME_COLOR_TRANSITION_DURATION_MS = 250L

    /** Duration for URL bar focus/unfocus expansion transitions. */
    const val URL_FOCUS_CHANGE_ANIMATION_DURATION_MS = 225

    /** Duration for toolbar buttons fading/sliding during URL focus. */
    const val URL_FOCUS_TOOLBAR_BUTTONS_DURATION_MS = 100

    /** Delay before tab switcher button returns after clearing focus. */
    const val URL_CLEAR_FOCUS_TABSTACK_DELAY_MS = 200

    /** Duration for optional contextual toolbar button transitions. */
    const val BUTTON_TRANSITION_DURATION_MS = 225

    /** Sentinel indicating NTP search box scroll fraction has not yet been initialized. */
    const val UNINITIALIZED_FRACTION = -1f

    /** Corner radii matching Chromium's modern toolbar & NTP fakebox tokens (dp). */
    const val NTP_SEARCH_BOX_RADIUS_DP = 27f
    const val MODERN_TOOLBAR_RADIUS_DP = 22f
    const val FOCUSED_OMNIBOX_RADIUS_DP = 24f

    /** Horizontal side paddings matching `toolbar_edge_padding` / `toolbar_edge_padding_ntp`. */
    const val TOOLBAR_EDGE_PADDING_DP = 10f
    const val TOOLBAR_EDGE_PADDING_NTP_DP = 16f

    /** Subtle vertical height growth when the location bar is focused. */
    const val FOCUS_HEIGHT_INCREASE_DP = 4f
}

/** Used to specify the visual state of the toolbar (`ToolbarPhone.VisualState`). */
enum class ToolbarVisualState {
    NORMAL,
    INCOGNITO,
    BRAND_COLOR,
    NEW_TAB_NORMAL,
    NEW_TAB_SEARCH_ENGINE_NO_LOGO
}

/** States that the toolbar can be in regarding the tab switcher (`ToolbarPhone.mTabSwitcherState`). */
enum class ToolbarTabSwitcherState {
    STATIC_TAB,
    TAB_SWITCHER,
    ENTERING_TAB_SWITCHER,
    EXITING_TAB_SWITCHER
}

/** Fulfillment mode driving the omnibox hairline (`FulfillmentMode` + `HairlineBehavior`). */
enum class FulfillmentMode {
    DEFAULT,
    AIM
}

/** Border/hairline presentation of `LocationBarBackgroundDrawable`. */
enum class HairlineBehavior {
    NONE,
    RAINBOW,
    SOLID
}

/**
 * Pure Kotlin state rules mirroring `ToolbarPhone.java`.
 */
object ToolbarPhoneRules {

    fun computeVisualState(
        isLocationBarShownInNtp: Boolean,
        isGeneralNtp: Boolean,
        isIncognito: Boolean,
        isUsingBrandColor: Boolean
    ): ToolbarVisualState = when {
        isLocationBarShownInNtp -> ToolbarVisualState.NEW_TAB_NORMAL
        isGeneralNtp -> ToolbarVisualState.NEW_TAB_SEARCH_ENGINE_NO_LOGO
        isIncognito -> ToolbarVisualState.INCOGNITO
        isUsingBrandColor -> ToolbarVisualState.BRAND_COLOR
        else -> ToolbarVisualState.NORMAL
    }

    fun isNtpVisualState(state: ToolbarVisualState): Boolean =
        state == ToolbarVisualState.NEW_TAB_NORMAL ||
            state == ToolbarVisualState.NEW_TAB_SEARCH_ENGINE_NO_LOGO

    fun isVisualStateValidForBrandColorTransition(state: ToolbarVisualState): Boolean =
        state == ToolbarVisualState.NORMAL ||
            state == ToolbarVisualState.BRAND_COLOR ||
            state == ToolbarVisualState.NEW_TAB_SEARCH_ENGINE_NO_LOGO

    /**
     * Computes `mUrlExpansionFraction = max(mNtpSearchBoxScrollFraction, mUrlFocusChangeFraction)`,
     * clamped to `[0f, 1f]`.
     */
    fun computeUrlExpansionFraction(
        ntpSearchBoxScrollFraction: Float,
        urlFocusChangeFraction: Float
    ): Float {
        val safeNtp = if (ntpSearchBoxScrollFraction == ToolbarPhoneConstants.UNINITIALIZED_FRACTION) {
            0f
        } else {
            ntpSearchBoxScrollFraction.coerceIn(0f, 1f)
        }
        val safeFocus = urlFocusChangeFraction.coerceIn(0f, 1f)
        return max(safeNtp, safeFocus).coerceIn(0f, 1f)
    }

    /**
     * Port of `ToolbarPhone.updateBackgroundHairline(urlHasFocus, fulfillmentMode)`.
     */
    fun computeHairlineBehavior(
        urlHasFocus: Boolean,
        fulfillmentMode: FulfillmentMode
    ): HairlineBehavior =
        if (urlHasFocus && fulfillmentMode == FulfillmentMode.AIM) {
            HairlineBehavior.RAINBOW
        } else {
            HairlineBehavior.NONE
        }

    /**
     * Computes the toolbar background alpha (`0..255`) for `NEW_TAB_NORMAL` scroll transitions.
     */
    fun computeToolbarBackgroundAlpha(
        visualState: ToolbarVisualState,
        urlExpansionFraction: Float,
        inLayoutTransition: Boolean
    ): Int {
        if (visualState != ToolbarVisualState.NEW_TAB_NORMAL) return 255
        if (inLayoutTransition) return 255
        return (urlExpansionFraction.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
    }

    /**
     * Linearly interpolates the location bar corner radius between unfocused and focused states
     * matching `ToolbarPhone.updateModernLocationBarCorners()`.
     */
    fun computeLocationBarCornerRadiusDp(
        isLocationBarShownInNtp: Boolean,
        urlFocusChangeFraction: Float
    ): Float {
        val nonFocused = if (isLocationBarShownInNtp) {
            ToolbarPhoneConstants.NTP_SEARCH_BOX_RADIUS_DP
        } else {
            ToolbarPhoneConstants.MODERN_TOOLBAR_RADIUS_DP
        }
        val focused = ToolbarPhoneConstants.FOCUSED_OMNIBOX_RADIUS_DP
        return lerp(nonFocused, focused, urlFocusChangeFraction.coerceIn(0f, 1f))
    }

    /**
     * Interpolates horizontal toolbar side padding between NTP (16dp) and pinned/focused (10dp).
     */
    fun computeHorizontalPaddingDp(urlExpansionFraction: Float): Float = lerp(
        ToolbarPhoneConstants.TOOLBAR_EDGE_PADDING_NTP_DP,
        ToolbarPhoneConstants.TOOLBAR_EDGE_PADDING_DP,
        urlExpansionFraction.coerceIn(0f, 1f)
    )

    /**
     * Port of `ToolbarPhone.calculateOnFocusHeightIncrease()`.
     */
    fun calculateOnFocusHeightIncreaseDp(
        urlFocusChangeFraction: Float,
        maxIncreaseDp: Float = ToolbarPhoneConstants.FOCUS_HEIGHT_INCREASE_DP
    ): Float = (maxIncreaseDp * urlFocusChangeFraction.coerceIn(0f, 1f)) / 2f

    /**
     * Port of `ToolbarPhone.shouldDrawHairline()` combined with `hideHairlineForIncognitoNtp()`
     * and `hideHairlineForInterstitial()`.
     */
    fun shouldDrawHairline(
        tabSwitcherState: ToolbarTabSwitcherState,
        isIncognito: Boolean,
        isToolbarBottomAnchored: Boolean,
        isNtpUrl: Boolean,
        isErrorPage: Boolean,
        urlHasFocus: Boolean,
        ntpSearchBoxScrollFraction: Float
    ): Boolean {
        if (tabSwitcherState != ToolbarTabSwitcherState.STATIC_TAB) return false
        if (urlHasFocus) return false
        if (isErrorPage) return false
        // Hide on top-anchored Incognito NTP so it blends seamlessly with the page.
        if (isIncognito && !isToolbarBottomAnchored && isNtpUrl) return false
        // On light NTP, show hairline only once the search box pins to the top.
        if (!isIncognito && isNtpUrl && ntpSearchBoxScrollFraction < 0.98f) return false
        return true
    }

    /**
     * Port of `ColorUtils.blendColorsMultiply(from, to, fraction)` used across ToolbarPhone
     * theme-color and URL-focus transitions.
     */
    fun blendColors(colorFrom: Int, colorTo: Int, fraction: Float): Int {
        val t = fraction.coerceIn(0f, 1f)
        val inv = 1f - t
        val a = (((colorFrom ushr 24) and 0xFF) * inv + ((colorTo ushr 24) and 0xFF) * t).roundToInt()
        val r = (((colorFrom ushr 16) and 0xFF) * inv + ((colorTo ushr 16) and 0xFF) * t).roundToInt()
        val g = (((colorFrom ushr 8) and 0xFF) * inv + ((colorTo ushr 8) and 0xFF) * t).roundToInt()
        val b = ((colorFrom and 0xFF) * inv + (colorTo and 0xFF) * t).roundToInt()
        return (a.coerceIn(0, 255) shl 24) or
            (r.coerceIn(0, 255) shl 16) or
            (g.coerceIn(0, 255) shl 8) or
            b.coerceIn(0, 255)
    }

    /** Computes perceived relative luminance in `[0f, 1f]`. */
    fun relativeLuminance(argb: Int): Float {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    /** Returns whether an opaque light textbox background should be used on [toolbarColor]. */
    fun shouldUseOpaqueTextboxBackground(toolbarColor: Int): Boolean =
        relativeLuminance(toolbarColor) < 0.72f

    /** Returns true when dark icons/text give better contrast on [backgroundColor]. */
    fun shouldUseDarkForeground(backgroundColor: Int): Boolean =
        relativeLuminance(backgroundColor) > 0.56f

    /**
     * Port of `ThemeUtils.getTextBoxColorForToolbarBackgroundInNonNativePage`.
     */
    fun getTextBoxColorForToolbarBackground(toolbarColor: Int, isIncognito: Boolean): Int {
        if (isIncognito) return 0xFF31353B.toInt()
        val lum = relativeLuminance(toolbarColor)
        return when {
            lum > 0.88f -> 0xFFF1F4F6.toInt() // Standard light Chrome pill
            lum > 0.56f -> blendColors(toolbarColor, 0xFF000000.toInt(), 0.08f) // Subtle darkened tint
            else -> blendColors(toolbarColor, 0xFFFFFFFF.toInt(), 0.16f) // Subtle translucent light pill
        }
    }

    /**
     * Safely parses a CSS `<meta name="theme-color">` value (`#RGB`, `#RRGGBB`, `#AARRGGBB`,
     * or `rgb(r, g, b)`). Returns opaque ARGB int or `null` if invalid.
     */
    fun parseCssThemeColor(raw: String?): Int? {
        val s = raw?.trim()?.trim('"', '\'')?.lowercase() ?: return null
        if (s.isEmpty() || s == "null" || s == "transparent") return null

        if (s.startsWith("#")) {
            val hex = s.removePrefix("#")
            return when (hex.length) {
                3 -> {
                    val r = hex[0].digitToIntOrNull(16)?.let { it * 17 } ?: return null
                    val g = hex[1].digitToIntOrNull(16)?.let { it * 17 } ?: return null
                    val b = hex[2].digitToIntOrNull(16)?.let { it * 17 } ?: return null
                    (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
                6 -> {
                    val rgb = hex.toIntOrNull(16) ?: return null
                    (0xFF shl 24) or rgb
                }
                8 -> {
                    val parsed = hex.toLongOrNull(16)?.toInt() ?: return null
                    // Reject near-transparent colors for toolbar backgrounds.
                    if (((parsed ushr 24) and 0xFF) < 200) null else parsed
                }
                else -> null
            }
        }

        if (s.startsWith("rgb(") && s.endsWith(")")) {
            val parts = s.removePrefix("rgb(").removeSuffix(")").split(',')
            if (parts.size != 3) return null
            val r = parts[0].trim().toIntOrNull()?.coerceIn(0, 255) ?: return null
            val g = parts[1].trim().toIntOrNull()?.coerceIn(0, 255) ?: return null
            val b = parts[2].trim().toIntOrNull()?.coerceIn(0, 255) ?: return null
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }

        return null
    }

    private fun lerp(start: Float, end: Float, fraction: Float): Float =
        start + (end - start) * fraction
}
