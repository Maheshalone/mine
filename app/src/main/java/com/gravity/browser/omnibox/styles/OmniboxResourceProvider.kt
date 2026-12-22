package com.gravity.browser.omnibox.styles

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gravity.browser.omnibox.suggestions.base.BaseSuggestionColorScheme
import com.gravity.browser.omnibox.suggestions.base.SuggestionFuseboxLayoutMode
import java.util.Locale
import kotlin.math.roundToInt

/** Port of Chromium's `org.chromium.chrome.browser.ui.theme.BrandedColorScheme`. */
enum class BrandedColorScheme {
    APP_DEFAULT,
    LIGHT_BRANDED_THEME,
    DARK_BRANDED_THEME,
    INCOGNITO
}

/** Port of Chromium's `OmniboxDrawableState.IconSize`. */
enum class OmniboxIconSize {
    SMALL,
    MEDIUM,
    LARGE
}

/** Port of Chromium's `FormattedStringProtoIntDef.ColorType`. */
enum class OmniboxColorType {
    QUERY_TEXT,
    COLOR_SUGGEST_HINT_TEXT,
    COLOR_SUGGEST_ACTION_HIGH
}

/**
 * Exact dimension & spacing tokens mirroring Chromium's `OmniboxResourceProvider.java`
 * and `dimens.xml` controlling the rounded "box-by-box" suggestion card look.
 */
object OmniboxResourceTokens {
    /** `@dimen/location_bar_height` */
    val LocationBarHeight: Dp = 56.dp

    /** `@dimen/location_bar_vertical_margin` */
    val LocationBarVerticalMargin: Dp = 8.dp

    /** `@dimen/omnibox_min_space_above_window_bottom` */
    val MinSpaceAboveWindowBottom: Dp = 0.dp

    /** `@dimen/omnibox_suggestion_side_spacing_smallest` */
    val SideSpacingSmallest: Dp = 8.dp

    /** `@dimen/omnibox_suggestion_dropdown_side_spacing` */
    val DropdownSideSpacing: Dp = 0.dp

    /** `@dimen/omnibox_suggestion_list_padding_top` */
    val DropdownPaddingTop: Dp = 0.dp

    /** `@dimen/omnibox_suggestion_list_padding_bottom` */
    val DropdownPaddingBottom: Dp = 8.dp

    /** `@dimen/omnibox_suggestion_list_elevation` */
    val DropdownElevation: Dp = 6.dp

    /** `@dimen/omnibox_suggestion_list_toolbar_overlap` */
    val DropdownToolbarOverlap: Dp = 0.dp

    /** `@dimen/omnibox_suggestion_list_divider_line_horizontal_padding` */
    val DividerHorizontalPadding: Dp = 22.dp

    /** `@dimen/omnibox_suggestion_list_divider_line_vertical_padding` */
    val DividerVerticalPadding: Dp = 12.dp

    /** Micro-level gap between consecutive suggestion cards letting #F0F4F9 show through. */
    val SuggestionCardGap: Dp = 1.dp

    /** Smooth outer curve for grouped suggestion cards matching the pill / flat 0dp inner edges. */
    val SuggestionOuterCornerRadius: Dp = 24.dp
    val SuggestionInnerCornerRadius: Dp = 0.dp

    /** `@dimen/omnibox_suggestion_header_padding_start` / desktop variant. */
    val HeaderPaddingStart: Dp = 24.dp
    val HeaderPaddingStartDesktop: Dp = 20.dp

    /** `@dimen/omnibox_suggestion_header_height` */
    val HeaderHeight: Dp = 40.dp

    /** Icon edge sizes (`@dimen/omnibox_suggestion_*dp_icon_size`). */
    val SmallIconSize: Dp = 24.dp
    val MediumIconSize: Dp = 26.dp
    val LargeIconSize: Dp = 36.dp

    /** Desktop icon edge sizes (`@dimen/omnibox_desktop_*_decoration_icon_size`). */
    val DesktopSmallIconSize: Dp = 20.dp
    val DesktopMediumIconSize: Dp = 22.dp
    val DesktopLargeIconSize: Dp = 32.dp

    /** Icon rounding radii (`@dimen/omnibox_*_icon_rounding_radius`). */
    val LargeIconRoundingRadius: Dp = 8.dp
    val SmallIconRoundingRadius: Dp = 4.dp

    /** `@dimen/omnibox_suggestion_*` content heights & padding. */
    val SuggestionContentHeight: Dp = 56.dp
    val SuggestionCompactContentHeight: Dp = 48.dp
    val SuggestionMinHeightSingleLine: Dp = 48.dp
    val SuggestionMinHeightMultiLine: Dp = 52.dp
    val SuggestionDesktopHeightSingleLine: Dp = 48.dp
    val SuggestionDesktopHeightMultiLine: Dp = 56.dp
    val SuggestionContentVerticalPadding: Dp = 8.dp

    /** `@dimen/fusebox_bottom_sheet_attachment_icon_size` / popup item sizes. */
    val FuseboxBottomSheetIconSize: Dp = 24.dp
    val FuseboxPopupLargeIconSize: Dp = 24.dp
    val FuseboxPopupIconSize: Dp = 20.dp
    val FuseboxCarouselLargeIconSize: Dp = 30.dp

    /** `@dimen/location_bar_background_on_focus_height_increase` */
    val FocusHeightIncrease: Dp = 8.dp

    /** `@fraction/omnibox_suggestion_bg_hover_overlay_fraction` */
    const val HOVER_OVERLAY_FRACTION = 0.08f

    /** `@dimen/activation_chip_activated_hover_alpha` */
    const val ACTIVATION_CHIP_HOVER_ALPHA = 0.10f
}

/**
 * Kotlin port of Chromium's `org.chromium.chrome.browser.omnibox.styles.OmniboxResourceProvider`.
 *
 * Centralizes all omnibox suggestion card colors, hover overlay blending, semantic status colors,
 * corner radii, icon edge sizes, dropdown margins/paddings, and grit placeholder expansion.
 */
class OmniboxResourceProvider(
    initialColorScheme: BrandedColorScheme = BrandedColorScheme.APP_DEFAULT,
    val isDesktopPlatform: Boolean = false
) {
    private var brandedColorScheme: BrandedColorScheme = initialColorScheme

    fun getBrandedColorScheme(): BrandedColorScheme = brandedColorScheme

    fun setBrandedColorScheme(scheme: BrandedColorScheme) {
        brandedColorScheme = scheme
    }

    fun isIncognito(): Boolean = brandedColorScheme == BrandedColorScheme.INCOGNITO

    // ==================== Text Colors (SemanticColorUtils M3) ====================

    fun getSuggestionPrimaryTextColor(): Int =
        SemanticColorUtils.getOnSurface(isIncognito())

    fun getSuggestionSecondaryTextColor(): Int =
        SemanticColorUtils.getOnSurfaceVariant(isIncognito())

    fun getSuggestionUrlTextColor(): Int =
        if (isIncognito()) 0xFF8AB4F8.toInt() else SemanticColorUtils.LIGHT_PRIMARY

    fun colorTypeToSuggestionTextColor(colorType: OmniboxColorType): Int = when (colorType) {
        OmniboxColorType.COLOR_SUGGEST_HINT_TEXT -> getSuggestionSecondaryTextColor()
        OmniboxColorType.COLOR_SUGGEST_ACTION_HIGH -> getSuggestionUrlTextColor()
        OmniboxColorType.QUERY_TEXT -> getSuggestionPrimaryTextColor()
    }

    fun getUrlBarDangerColor(): Int = when (brandedColorScheme) {
        BrandedColorScheme.DARK_BRANDED_THEME,
        BrandedColorScheme.INCOGNITO -> SemanticColorUtils.DARK_DANGER
        BrandedColorScheme.LIGHT_BRANDED_THEME -> 0xFFB3261E.toInt()
        BrandedColorScheme.APP_DEFAULT -> SemanticColorUtils.LIGHT_DANGER
    }

    fun getUrlBarSecureColor(): Int = when (brandedColorScheme) {
        BrandedColorScheme.DARK_BRANDED_THEME,
        BrandedColorScheme.INCOGNITO -> SemanticColorUtils.DARK_SECURE
        BrandedColorScheme.LIGHT_BRANDED_THEME -> 0xFF137333.toInt()
        BrandedColorScheme.APP_DEFAULT -> SemanticColorUtils.LIGHT_SECURE
    }

    // ==================== Card, Pill & Dropdown Backgrounds (SemanticColorUtils M3) ====================

    /** `colorSurface` / `colorSurfaceBright` (`#FFFFFF` light, `#28292A` dark). */
    fun getStandardSuggestionBackgroundColor(): Int =
        SemanticColorUtils.getSurfaceBright(isIncognito())

    fun getHoverSuggestionBackgroundColor(): Int {
        val base = getStandardSuggestionBackgroundColor()
        val hoverOverlay = SemanticColorUtils.getOnSurface(isIncognito())
        return overlayColor(base, hoverOverlay, OmniboxResourceTokens.HOVER_OVERLAY_FRACTION)
    }

    /** `colorSurfaceContainer` (`#F0F4F9` light, `#1F1F1F` dark) behind suggestion cards and gaps. */
    fun getSuggestionsDropdownBackgroundColor(): Int =
        SemanticColorUtils.getSurfaceContainer(isIncognito())

    /** `colorSurfaceContainerHigh` (`#E9EEF6` light unfocused, `#FFFFFF` when focused/elevated). */
    fun getSearchBarBackgroundColor(isFocused: Boolean = false): Int =
        if (isFocused) SemanticColorUtils.getSurfaceBright(isIncognito())
        else SemanticColorUtils.getSurfaceContainerHigh(isIncognito())

    fun getSuggestionBackgroundColor(
        layoutMode: SuggestionFuseboxLayoutMode,
        isDropdownContainer: Boolean
    ): Int {
        if (layoutMode == SuggestionFuseboxLayoutMode.SUGGESTIONS_POPOVER) {
            return SemanticColorUtils.getSurfaceBright(isIncognito())
        }
        return if (isDropdownContainer) {
            getSuggestionsDropdownBackgroundColor()
        } else {
            getStandardSuggestionBackgroundColor()
        }
    }

    fun getScrolledOmniboxBackgroundColor(): Int =
        SemanticColorUtils.getSurfaceContainer(isIncognito())

    fun getStatusSeparatorColor(): Int = when (brandedColorScheme) {
        BrandedColorScheme.LIGHT_BRANDED_THEME -> 0x1F000000
        BrandedColorScheme.DARK_BRANDED_THEME,
        BrandedColorScheme.INCOGNITO -> 0x2EFFFFFF
        BrandedColorScheme.APP_DEFAULT -> 0x1F000000
    }

    fun getPopupDividerLineColor(): Int =
        SemanticColorUtils.getDividerColor(isIncognito())

    /** Transparent/surface fill for M3 outlined action chips (`ActionChipsBinder`). */
    fun getActionChipBackgroundColor(): Int =
        SemanticColorUtils.getSurfaceBright(isIncognito())

    /** `colorOutline` (`#747775` light, `#8E918F` dark) for outlined action chip borders. */
    fun getActionChipBorderColor(): Int =
        SemanticColorUtils.getOutline(isIncognito())

    fun getPrimaryIconTintColor(): Int =
        SemanticColorUtils.getOnSurfaceVariant(isIncognito())

    fun getSecondaryIconTintColor(): Int =
        SemanticColorUtils.getOnSurfaceVariant(isIncognito())

    fun getStarterPackIconBackgroundColor(): Int =
        if (isIncognito()) 0xFF283A52.toInt() else 0xFFD3E3FD.toInt()

    fun getStarterPackIconTintColor(): Int =
        if (isIncognito()) 0xFFA8C7FA.toInt() else 0xFF041E49.toInt()

    fun getColorPrimary(): Int =
        SemanticColorUtils.getPrimary(isIncognito())

    fun getColorOnPrimary(): Int =
        SemanticColorUtils.getOnPrimary(isIncognito())

    fun getColorPrimaryHovered(): Int = overlayColor(
        baseArgb = getColorPrimary(),
        overlayArgb = getColorOnPrimary(),
        fraction = OmniboxResourceTokens.ACTIVATION_CHIP_HOVER_ALPHA
    )

    // ==================== Dimensions & Spacing ====================

    fun getSideSpacing(): Dp = OmniboxResourceTokens.SideSpacingSmallest

    fun getDropdownSideSpacing(): Dp =
        getSideSpacing() + OmniboxResourceTokens.DropdownSideSpacing

    fun getDropdownTopPadding(): Dp = OmniboxResourceTokens.DropdownPaddingTop

    fun getDropdownBottomPadding(): Dp = OmniboxResourceTokens.DropdownPaddingBottom

    fun getHeaderStartPadding(): Dp =
        if (isDesktopPlatform) OmniboxResourceTokens.HeaderPaddingStartDesktop
        else OmniboxResourceTokens.HeaderPaddingStart

    fun getEdgeSize(size: OmniboxIconSize): Dp = when (size) {
        OmniboxIconSize.LARGE ->
            if (isDesktopPlatform) OmniboxResourceTokens.DesktopLargeIconSize
            else OmniboxResourceTokens.LargeIconSize
        OmniboxIconSize.MEDIUM ->
            if (isDesktopPlatform) OmniboxResourceTokens.DesktopMediumIconSize
            else OmniboxResourceTokens.MediumIconSize
        OmniboxIconSize.SMALL ->
            if (isDesktopPlatform) OmniboxResourceTokens.DesktopSmallIconSize
            else OmniboxResourceTokens.SmallIconSize
    }

    fun getIconRoundingRadius(size: OmniboxIconSize): Dp =
        if (size == OmniboxIconSize.LARGE) OmniboxResourceTokens.LargeIconRoundingRadius
        else OmniboxResourceTokens.SmallIconRoundingRadius

    fun getSuggestionMinHeight(lineCount: Int): Dp = if (isDesktopPlatform) {
        if (lineCount > 1) OmniboxResourceTokens.SuggestionDesktopHeightMultiLine
        else OmniboxResourceTokens.SuggestionDesktopHeightSingleLine
    } else {
        if (lineCount > 1) OmniboxResourceTokens.SuggestionMinHeightMultiLine
        else OmniboxResourceTokens.SuggestionMinHeightSingleLine
    }

    fun getFuseboxPopupIconSize(isBottomSheet: Boolean, popupVariationsEnabled: Boolean): Dp = when {
        isBottomSheet -> OmniboxResourceTokens.FuseboxBottomSheetIconSize
        popupVariationsEnabled -> OmniboxResourceTokens.FuseboxPopupLargeIconSize
        else -> OmniboxResourceTokens.FuseboxPopupIconSize
    }

    fun getFuseboxCarouselIconSize(popupVariationsEnabled: Boolean): Dp =
        if (popupVariationsEnabled) OmniboxResourceTokens.FuseboxCarouselLargeIconSize
        else OmniboxResourceTokens.FuseboxBottomSheetIconSize

    /** Builds the Compose color scheme directly consumed by `BaseSuggestionView` & `ActionChipsBinder`. */
    fun toBaseSuggestionColorScheme(
        layoutMode: SuggestionFuseboxLayoutMode = SuggestionFuseboxLayoutMode.COMPACT
    ): BaseSuggestionColorScheme {
        val bg = Color(getSuggestionBackgroundColor(layoutMode, isDropdownContainer = false))
        val hoverOverlay = if (isIncognito()) Color(0x1AFFFFFF) else Color(0x0D000000)
        val selectedOverlay = if (isIncognito()) Color(0x28FFFFFF) else Color(0x14000000)
        return BaseSuggestionColorScheme(
            backgroundColor = bg,
            hoverOverlayColor = hoverOverlay,
            selectedOverlayColor = selectedOverlay,
            primaryIconTint = Color(getPrimaryIconTintColor()),
            secondaryIconTint = Color(getSecondaryIconTintColor()),
            chipBackgroundColor = Color(getActionChipBackgroundColor()),
            chipTextColor = Color(getSuggestionPrimaryTextColor()),
            chipBorderColor = Color(getActionChipBorderColor()),
            focusRingColor = Color(getColorPrimary())
        )
    }

    companion object {
        private val GRIT_PLACEHOLDER = Regex("\\$(\\d+)")

        /** Exact port of `OmniboxResourceProvider.convertGritPlaceholders()`. */
        fun convertGritPlaceholders(template: String): String =
            GRIT_PLACEHOLDER.replace(template) { match -> "%${match.groupValues[1]}\$s" }

        /** Exact port of `OmniboxResourceProvider.expandString()` using `Locale.ROOT`. */
        fun expandString(template: String, vararg args: CharSequence): String {
            val javaTemplate = convertGritPlaceholders(template)
            if (args.isEmpty()) return javaTemplate
            return String.format(Locale.ROOT, javaTemplate, *args)
        }

        /**
         * Exact port of `OmniboxResourceProvider.getBrandedColorScheme(...)`.
         */
        fun resolveBrandedColorScheme(
            isIncognitoBranded: Boolean,
            isUsingDefaultToolbarColor: Boolean,
            shouldUseLightForeground: Boolean
        ): BrandedColorScheme = when {
            isIncognitoBranded -> BrandedColorScheme.INCOGNITO
            isUsingDefaultToolbarColor -> BrandedColorScheme.APP_DEFAULT
            shouldUseLightForeground -> BrandedColorScheme.DARK_BRANDED_THEME
            else -> BrandedColorScheme.LIGHT_BRANDED_THEME
        }

        /**
         * Exact port of `ColorUtils.overlayColor(baseColor, overlayColor, fraction)`.
         */
        fun overlayColor(baseArgb: Int, overlayArgb: Int, fraction: Float): Int {
            val t = fraction.coerceIn(0f, 1f)
            val inv = 1f - t
            val a = (baseArgb ushr 24) and 0xFF
            val r = (((baseArgb ushr 16) and 0xFF) * inv + ((overlayArgb ushr 16) and 0xFF) * t).roundToInt()
            val g = (((baseArgb ushr 8) and 0xFF) * inv + ((overlayArgb ushr 8) and 0xFF) * t).roundToInt()
            val b = ((baseArgb and 0xFF) * inv + (overlayArgb and 0xFF) * t).roundToInt()
            return (a.coerceIn(0, 255) shl 24) or
                (r.coerceIn(0, 255) shl 16) or
                (g.coerceIn(0, 255) shl 8) or
                b.coerceIn(0, 255)
        }
    }
}
