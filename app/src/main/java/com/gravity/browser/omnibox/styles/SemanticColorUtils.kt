package com.gravity.browser.omnibox.styles

/**
 * Kotlin port of Chromium's Material 3 GM3
 * `org.chromium.components.browser_ui.styles.SemanticColorUtils` paired with the baseline palette
 * from `themes.xml` (`Theme.BrowserUI.Light` / `Theme.BrowserUI.Dark` / Incognito) and `colors.xml`.
 *
 * Light-mode GM3 tokens:
 * - Outer screen / dropdown backdrop & 1dp card gap (`colorSurfaceContainer`): `#F0F4F9`
 * - Top search pill & suggestion cards (`colorSurface`): `#FFFFFF` (surface-bright: `#F8FAFD`)
 * - Unfocused search pill (`colorSurfaceContainerHigh`): `#E9EEF6`
 * - Primary text (`colorOnSurface`): `#1F1F1F`
 * - Secondary text & icons (`colorOnSurfaceVariant`): `#444746`
 */
object SemanticColorUtils {
    // ==================== Light Theme Tokens (Theme.BrowserUI.Light) ====================
    /** `colorSurfaceContainer` (`gm3_baseline_surface_container_light`) — backdrop & 1dp card gap. */
    const val LIGHT_SURFACE_CONTAINER: Int = 0xFFF0F4F9.toInt()

    /** `colorSurface` (`gm3_baseline_surface_light`) — pure white suggestion cards & focused pill. */
    const val LIGHT_SURFACE: Int = 0xFFFFFFFF.toInt()

    /** `colorSurfaceBright` (`gm3_baseline_surface_bright_light`) — `#F8FAFD`. */
    const val LIGHT_SURFACE_BRIGHT: Int = 0xFFF8FAFD.toInt()

    /** `colorSurfaceDim` (`gm3_baseline_surface_dim_light`). */
    const val LIGHT_SURFACE_DIM: Int = 0xFFD8DCE2.toInt()

    /** `colorSurfaceContainerLowest` (`gm3_baseline_surface_container_lowest_light`). */
    const val LIGHT_SURFACE_CONTAINER_LOWEST: Int = 0xFFFFFFFF.toInt()

    /** `colorSurfaceContainerLow` (`gm3_baseline_surface_container_low_light`). */
    const val LIGHT_SURFACE_CONTAINER_LOW: Int = 0xFFF8FAFD.toInt()

    /** `colorSurfaceContainerHigh` (`gm3_baseline_surface_container_high_light`) — `#E9EEF6`. */
    const val LIGHT_SURFACE_CONTAINER_HIGH: Int = 0xFFE9EEF6.toInt()

    /** `colorSurfaceContainerHighest` (`gm3_baseline_surface_container_highest_light`). */
    const val LIGHT_SURFACE_CONTAINER_HIGHEST: Int = 0xFFDDE3EA.toInt()

    /** `colorSurfaceInverse` / `colorOnSurfaceInverse`. */
    const val LIGHT_SURFACE_INVERSE: Int = 0xFF303030.toInt()
    const val LIGHT_ON_SURFACE_INVERSE: Int = 0xFFF2F2F2.toInt()

    /** `colorOnSurface` (`baseline_neutral_10`) — primary query text & completions. */
    const val LIGHT_ON_SURFACE: Int = 0xFF1F1F1F.toInt()

    /** `colorOnSurfaceVariant` (`baseline_neutral_variant_30`) — secondary text & icons (+, X, 🔍, ↖). */
    const val LIGHT_ON_SURFACE_VARIANT: Int = 0xFF444746.toInt()

    /** `colorOutline` (`baseline_neutral_variant_50`) & `colorOutlineVariant`. */
    const val LIGHT_OUTLINE: Int = 0xFF747775.toInt()
    const val LIGHT_OUTLINE_VARIANT: Int = 0xFFC4C7C5.toInt()

    /** `divider_color_light` — scroll hairline divider. */
    const val LIGHT_DIVIDER: Int = 0xFFDADCE0.toInt()

    /** Primary, secondary, tertiary, error baseline palettes. */
    const val LIGHT_PRIMARY: Int = 0xFF0B57D0.toInt()
    const val LIGHT_ON_PRIMARY: Int = 0xFFFFFFFF.toInt()
    const val LIGHT_PRIMARY_CONTAINER: Int = 0xFFD3E3FD.toInt()
    const val LIGHT_ON_PRIMARY_CONTAINER: Int = 0xFF041E49.toInt()
    const val LIGHT_SECONDARY_CONTAINER: Int = 0xFFC2E7FF.toInt()
    const val LIGHT_ON_SECONDARY_CONTAINER: Int = 0xFF001D35.toInt()
    const val LIGHT_TERTIARY_CONTAINER: Int = 0xFFD6E3FF.toInt()
    const val LIGHT_ON_TERTIARY_CONTAINER: Int = 0xFF001B3F.toInt()
    const val LIGHT_ERROR: Int = 0xFFB3261E.toInt()
    const val LIGHT_DANGER: Int = 0xFFD93025.toInt()
    const val LIGHT_SECURE: Int = 0xFF188038.toInt()

    /** Highlight / misc tokens from `colors.xml`. */
    const val DEFAULT_PRIMARY_TEXT_LIGHT: Int = 0xFFF2F2F2.toInt()
    const val INPUT_UNDERLINE_ERROR_COLOR: Int = 0xFFD32F2F.toInt()
    const val EXPLANATION_TEXT_COLOR: Int = 0xFF909090.toInt()
    const val LIGHT_IPH_HIGHLIGHT_COLOR: Int = 0x1A0B57D0

    // ==================== Dark / Incognito Theme Tokens (Theme.BrowserUI.Dark) ====================
    const val DARK_SURFACE_CONTAINER: Int = 0xFF1F1F1F.toInt()
    const val DARK_SURFACE: Int = 0xFF28292A.toInt()
    const val DARK_SURFACE_BRIGHT: Int = 0xFF39393B.toInt()
    const val DARK_SURFACE_DIM: Int = 0xFF131314.toInt()
    const val DARK_SURFACE_CONTAINER_LOWEST: Int = 0xFF0E0E0F.toInt()
    const val DARK_SURFACE_CONTAINER_LOW: Int = 0xFF1B1B1D.toInt()
    const val DARK_SURFACE_CONTAINER_HIGH: Int = 0xFF28292A.toInt()
    const val DARK_SURFACE_CONTAINER_HIGHEST: Int = 0xFF333537.toInt()
    const val DARK_SURFACE_INVERSE: Int = 0xFFE3E3E3.toInt()
    const val DARK_ON_SURFACE_INVERSE: Int = 0xFF303030.toInt()
    const val DARK_ON_SURFACE: Int = 0xFFE3E3E3.toInt()
    const val DARK_ON_SURFACE_VARIANT: Int = 0xFFC4C7C5.toInt()
    const val DARK_OUTLINE: Int = 0xFF8E918F.toInt()
    const val DARK_OUTLINE_VARIANT: Int = 0xFF444746.toInt()
    const val DARK_DIVIDER: Int = 0xFF3C4043.toInt()
    const val DARK_PRIMARY: Int = 0xFFA8C7FA.toInt()
    const val DARK_ON_PRIMARY: Int = 0xFF062E6F.toInt()
    const val DARK_PRIMARY_CONTAINER: Int = 0xFF0842A0.toInt()
    const val DARK_ON_PRIMARY_CONTAINER: Int = 0xFFD3E3FD.toInt()
    const val DARK_SECONDARY_CONTAINER: Int = 0xFF004A77.toInt()
    const val DARK_ON_SECONDARY_CONTAINER: Int = 0xFFC2E7FF.toInt()
    const val DARK_TERTIARY_CONTAINER: Int = 0xFF1B3561.toInt()
    const val DARK_ON_TERTIARY_CONTAINER: Int = 0xFFD6E3FF.toInt()
    const val DARK_ERROR: Int = 0xFFF2B8B5.toInt()
    const val DARK_DANGER: Int = 0xFFF28B82.toInt()
    const val DARK_SECURE: Int = 0xFF81C995.toInt()
    const val DARK_IPH_HIGHLIGHT_COLOR: Int = 0x1AA8C7FA

    // ==================== Direct M3 Role Accessors ====================
    fun getSurfaceContainer(isDark: Boolean): Int =
        if (isDark) DARK_SURFACE_CONTAINER else LIGHT_SURFACE_CONTAINER

    /** Returns card surface (`#FFFFFF` light, `#28292A` dark). */
    fun getSurfaceBright(isDark: Boolean): Int =
        if (isDark) DARK_SURFACE else LIGHT_SURFACE

    fun getSurfaceContainerHigh(isDark: Boolean): Int =
        if (isDark) DARK_SURFACE_CONTAINER_HIGH else LIGHT_SURFACE_CONTAINER_HIGH

    fun getOnSurface(isDark: Boolean): Int =
        if (isDark) DARK_ON_SURFACE else LIGHT_ON_SURFACE

    fun getOnSurfaceVariant(isDark: Boolean): Int =
        if (isDark) DARK_ON_SURFACE_VARIANT else LIGHT_ON_SURFACE_VARIANT

    fun getOutline(isDark: Boolean): Int =
        if (isDark) DARK_OUTLINE else LIGHT_OUTLINE

    fun getDividerColor(isDark: Boolean): Int =
        if (isDark) DARK_DIVIDER else LIGHT_DIVIDER

    fun getPrimary(isDark: Boolean): Int =
        if (isDark) DARK_PRIMARY else LIGHT_PRIMARY

    fun getOnPrimary(isDark: Boolean): Int =
        if (isDark) DARK_ON_PRIMARY else LIGHT_ON_PRIMARY

    fun getDanger(isDark: Boolean): Int =
        if (isDark) DARK_DANGER else LIGHT_DANGER

    fun getSecure(isDark: Boolean): Int =
        if (isDark) DARK_SECURE else LIGHT_SECURE

    // ==================== Full SemanticColorUtils.java Parity Methods ====================
    fun getDefaultBgColor(isDark: Boolean): Int = getColorSurface(isDark)
    fun getDefaultTextColor(isDark: Boolean): Int = getColorOnSurface(isDark)
    fun getDefaultTextColorAccent1(isDark: Boolean): Int = getColorPrimary(isDark)
    fun getDefaultIconColorOnAccent1(isDark: Boolean): Int = getColorOnPrimary(isDark)
    fun getDefaultIconColorOnAccent1Container(isDark: Boolean): Int = getColorOnPrimaryContainer(isDark)
    fun getDefaultTextColorOnAccent1(isDark: Boolean): Int = getColorOnPrimary(isDark)
    fun getDefaultTextColorSecondary(isDark: Boolean): Int = getOnSurfaceVariant(isDark)
    fun getFilledButtonBgColor(isDark: Boolean): Int = getColorPrimary(isDark)
    fun getDefaultIconColor(isDark: Boolean): Int = getColorOnSurface(isDark)
    fun getDefaultIconColorInverse(isDark: Boolean): Int = getColorOnSurfaceInverse(isDark)
    fun getDefaultIconColorAccent1(isDark: Boolean): Int = getColorPrimary(isDark)
    fun getDefaultIconColorSecondary(isDark: Boolean): Int = getOnSurfaceVariant(isDark)
    fun getBottomSystemNavColor(isDark: Boolean): Int = getDefaultBgColor(isDark)
    fun getBottomSystemNavDividerColor(isDark: Boolean): Int = getDividerColor(isDark)
    fun getOverlayPanelSeparatorLineColor(isDark: Boolean): Int = getDividerColor(isDark)
    fun getDefaultControlColorActive(isDark: Boolean): Int = getColorPrimary(isDark)
    fun getProgressBarForeground(isDark: Boolean): Int = getDefaultControlColorActive(isDark)
    fun getProgressBarTrackColor(isDark: Boolean): Int = getColorSecondaryContainer(isDark)
    fun getSettingsBackgroundColor(isDark: Boolean): Int = getColorSurfaceContainerHigh(isDark)
    fun getSettingsContainerBackgroundColor(isDark: Boolean): Int = getColorSurfaceBright(isDark)
    fun getToolbarBackgroundPrimary(isDark: Boolean): Int = getDefaultBgColor(isDark)
    fun getNavigationBubbleBackgroundColor(isDark: Boolean): Int = getColorSurfaceContainer(isDark)
    fun getDragHandleColor(isDark: Boolean): Int = getDividerColor(isDark)
    fun getMenuBgColor(isDark: Boolean): Int = getColorSurfaceBright(isDark)
    fun getCardBackgroundColor(isDark: Boolean): Int = getColorSurfaceContainer(isDark)
    fun getChipBgSelectedColor(isDark: Boolean): Int = getColorSecondaryContainer(isDark)
    fun getFloatingSnackbarBackgroundColor(isDark: Boolean): Int = getColorSurfaceContainerHigh(isDark)
    fun getSettingsMainMenuSelectedBackgroundColor(isDark: Boolean): Int = getColorSecondaryContainer(isDark)
    fun getMenuHighlightColor(isDark: Boolean): Int = getColorSurfaceContainerHighest(isDark)
    fun getIphHighlightColor(isDark: Boolean): Int =
        if (isDark) DARK_IPH_HIGHLIGHT_COLOR else LIGHT_IPH_HIGHLIGHT_COLOR

    fun getColorPrimary(isDark: Boolean): Int = getPrimary(isDark)
    fun getColorOnPrimary(isDark: Boolean): Int = getOnPrimary(isDark)
    fun getColorPrimaryContainer(isDark: Boolean): Int =
        if (isDark) DARK_PRIMARY_CONTAINER else LIGHT_PRIMARY_CONTAINER
    fun getColorOnPrimaryContainer(isDark: Boolean): Int =
        if (isDark) DARK_ON_PRIMARY_CONTAINER else LIGHT_ON_PRIMARY_CONTAINER
    fun getColorSecondaryContainer(isDark: Boolean): Int =
        if (isDark) DARK_SECONDARY_CONTAINER else LIGHT_SECONDARY_CONTAINER
    fun getColorOnSecondaryContainer(isDark: Boolean): Int =
        if (isDark) DARK_ON_SECONDARY_CONTAINER else LIGHT_ON_SECONDARY_CONTAINER
    fun getColorTertiaryContainer(isDark: Boolean): Int =
        if (isDark) DARK_TERTIARY_CONTAINER else LIGHT_TERTIARY_CONTAINER
    fun getColorOnTertiaryContainer(isDark: Boolean): Int =
        if (isDark) DARK_ON_TERTIARY_CONTAINER else LIGHT_ON_TERTIARY_CONTAINER
    fun getColorError(isDark: Boolean): Int =
        if (isDark) DARK_ERROR else LIGHT_ERROR
    fun getColorSurface(isDark: Boolean): Int =
        if (isDark) DARK_SURFACE else LIGHT_SURFACE
    fun getColorSurfaceBright(isDark: Boolean): Int =
        if (isDark) DARK_SURFACE_BRIGHT else LIGHT_SURFACE_BRIGHT
    fun getColorSurfaceDim(isDark: Boolean): Int =
        if (isDark) DARK_SURFACE_DIM else LIGHT_SURFACE_DIM
    fun getColorSurfaceContainerLowest(isDark: Boolean): Int =
        if (isDark) DARK_SURFACE_CONTAINER_LOWEST else LIGHT_SURFACE_CONTAINER_LOWEST
    fun getColorSurfaceContainerLow(isDark: Boolean): Int =
        if (isDark) DARK_SURFACE_CONTAINER_LOW else LIGHT_SURFACE_CONTAINER_LOW
    fun getColorSurfaceContainer(isDark: Boolean): Int = getSurfaceContainer(isDark)
    fun getColorSurfaceContainerHigh(isDark: Boolean): Int = getSurfaceContainerHigh(isDark)
    fun getColorSurfaceContainerHighest(isDark: Boolean): Int =
        if (isDark) DARK_SURFACE_CONTAINER_HIGHEST else LIGHT_SURFACE_CONTAINER_HIGHEST
    fun getColorSurfaceInverse(isDark: Boolean): Int =
        if (isDark) DARK_SURFACE_INVERSE else LIGHT_SURFACE_INVERSE
    fun getColorOnSurface(isDark: Boolean): Int = getOnSurface(isDark)
    fun getColorOnSurfaceInverse(isDark: Boolean): Int =
        if (isDark) DARK_ON_SURFACE_INVERSE else LIGHT_ON_SURFACE_INVERSE
    fun getColorOutline(isDark: Boolean): Int = getOutline(isDark)
    fun getColorOutlineVariant(isDark: Boolean): Int =
        if (isDark) DARK_OUTLINE_VARIANT else LIGHT_OUTLINE_VARIANT
}
