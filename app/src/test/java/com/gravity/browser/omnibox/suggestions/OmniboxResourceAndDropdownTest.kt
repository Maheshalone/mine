package com.gravity.browser.omnibox.suggestions

import androidx.compose.ui.unit.dp
import com.gravity.browser.omnibox.styles.BrandedColorScheme
import com.gravity.browser.omnibox.styles.OmniboxColorType
import com.gravity.browser.omnibox.styles.OmniboxIconSize
import com.gravity.browser.omnibox.styles.OmniboxResourceProvider
import com.gravity.browser.omnibox.styles.OmniboxResourceTokens
import com.gravity.browser.omnibox.suggestions.base.SuggestionFuseboxLayoutMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OmniboxResourceAndDropdownTest {

    // ==================== OmniboxResourceProvider ====================

    @Test
    fun resourceProvider_lightVsIncognitoColors_matchTheme() {
        val light = OmniboxResourceProvider(BrandedColorScheme.APP_DEFAULT)
        val incognito = OmniboxResourceProvider(BrandedColorScheme.INCOGNITO)

        assertFalse(light.isIncognito())
        assertTrue(incognito.isIncognito())

        assertNotEquals(light.getSuggestionPrimaryTextColor(), incognito.getSuggestionPrimaryTextColor())
        assertNotEquals(light.getSuggestionSecondaryTextColor(), incognito.getSuggestionSecondaryTextColor())
        assertNotEquals(light.getSuggestionUrlTextColor(), incognito.getSuggestionUrlTextColor())
        assertNotEquals(light.getStandardSuggestionBackgroundColor(), incognito.getStandardSuggestionBackgroundColor())
        assertNotEquals(light.getSuggestionsDropdownBackgroundColor(), incognito.getSuggestionsDropdownBackgroundColor())
        assertNotEquals(light.getScrolledOmniboxBackgroundColor(), incognito.getScrolledOmniboxBackgroundColor())
        assertNotEquals(light.getPopupDividerLineColor(), incognito.getPopupDividerLineColor())
        assertNotEquals(light.getActionChipBackgroundColor(), incognito.getActionChipBackgroundColor())
        assertNotEquals(light.getStarterPackIconBackgroundColor(), incognito.getStarterPackIconBackgroundColor())
        assertNotEquals(light.getStarterPackIconTintColor(), incognito.getStarterPackIconTintColor())
        assertNotEquals(light.getColorPrimary(), incognito.getColorPrimary())
        assertNotEquals(light.getColorOnPrimary(), incognito.getColorOnPrimary())
    }

    @Test
    fun resourceProvider_colorTypesAndBrandedStatusColors() {
        val defaultProvider = OmniboxResourceProvider(BrandedColorScheme.APP_DEFAULT)
        val lightBranded = OmniboxResourceProvider(BrandedColorScheme.LIGHT_BRANDED_THEME)
        val darkBranded = OmniboxResourceProvider(BrandedColorScheme.DARK_BRANDED_THEME)
        val incognito = OmniboxResourceProvider(BrandedColorScheme.INCOGNITO)

        assertEquals(
            defaultProvider.getSuggestionSecondaryTextColor(),
            defaultProvider.colorTypeToSuggestionTextColor(OmniboxColorType.COLOR_SUGGEST_HINT_TEXT)
        )
        assertEquals(
            defaultProvider.getSuggestionUrlTextColor(),
            defaultProvider.colorTypeToSuggestionTextColor(OmniboxColorType.COLOR_SUGGEST_ACTION_HIGH)
        )
        assertEquals(
            defaultProvider.getSuggestionPrimaryTextColor(),
            defaultProvider.colorTypeToSuggestionTextColor(OmniboxColorType.QUERY_TEXT)
        )

        assertEquals(darkBranded.getUrlBarDangerColor(), incognito.getUrlBarDangerColor())
        assertEquals(darkBranded.getUrlBarSecureColor(), incognito.getUrlBarSecureColor())
        assertNotEquals(lightBranded.getUrlBarDangerColor(), darkBranded.getUrlBarDangerColor())
        assertNotEquals(lightBranded.getStatusSeparatorColor(), darkBranded.getStatusSeparatorColor())
    }

    @Test
    fun resourceProvider_overlayColor_blendsEndpointsAndMidpoint() {
        val black = 0xFF000000.toInt()
        val white = 0xFFFFFFFF.toInt()
        assertEquals(black, OmniboxResourceProvider.overlayColor(black, white, 0f))
        assertEquals(white, OmniboxResourceProvider.overlayColor(black, white, 1f))
        assertEquals(0xFF808080.toInt(), OmniboxResourceProvider.overlayColor(black, white, 0.5f))
        assertEquals(black, OmniboxResourceProvider.overlayColor(black, white, -2f))
        assertEquals(white, OmniboxResourceProvider.overlayColor(black, white, 3f))

        val light = OmniboxResourceProvider(BrandedColorScheme.APP_DEFAULT)
        assertNotEquals(
            light.getStandardSuggestionBackgroundColor(),
            light.getHoverSuggestionBackgroundColor()
        )
        assertNotEquals(light.getColorPrimary(), light.getColorPrimaryHovered())
    }

    @Test
    fun resourceProvider_dimensionsAndDesktopVariants() {
        val phone = OmniboxResourceProvider(BrandedColorScheme.APP_DEFAULT, isDesktopPlatform = false)
        val desktop = OmniboxResourceProvider(BrandedColorScheme.APP_DEFAULT, isDesktopPlatform = true)

        assertEquals(8.dp, phone.getDropdownSideSpacing())
        assertEquals(OmniboxResourceTokens.DropdownPaddingTop, phone.getDropdownTopPadding())
        assertEquals(OmniboxResourceTokens.DropdownPaddingBottom, phone.getDropdownBottomPadding())

        assertEquals(24.dp, phone.getHeaderStartPadding())
        assertEquals(20.dp, desktop.getHeaderStartPadding())

        assertEquals(24.dp, phone.getEdgeSize(OmniboxIconSize.SMALL))
        assertEquals(26.dp, phone.getEdgeSize(OmniboxIconSize.MEDIUM))
        assertEquals(36.dp, phone.getEdgeSize(OmniboxIconSize.LARGE))
        assertEquals(20.dp, desktop.getEdgeSize(OmniboxIconSize.SMALL))
        assertEquals(22.dp, desktop.getEdgeSize(OmniboxIconSize.MEDIUM))
        assertEquals(32.dp, desktop.getEdgeSize(OmniboxIconSize.LARGE))

        assertEquals(8.dp, phone.getIconRoundingRadius(OmniboxIconSize.LARGE))
        assertEquals(4.dp, phone.getIconRoundingRadius(OmniboxIconSize.MEDIUM))
        assertEquals(4.dp, phone.getIconRoundingRadius(OmniboxIconSize.SMALL))

        assertEquals(48.dp, phone.getSuggestionMinHeight(1))
        assertEquals(52.dp, phone.getSuggestionMinHeight(2))
        assertEquals(48.dp, desktop.getSuggestionMinHeight(1))
        assertEquals(56.dp, desktop.getSuggestionMinHeight(2))

        val scheme = phone.toBaseSuggestionColorScheme(SuggestionFuseboxLayoutMode.COMPACT)
        assertEquals(
            phone.getSuggestionBackgroundColor(SuggestionFuseboxLayoutMode.COMPACT, false),
            scheme.backgroundColor.value.let {
                ((scheme.backgroundColor.alpha * 255).toInt() shl 24) or
                    ((scheme.backgroundColor.red * 255).toInt() shl 16) or
                    ((scheme.backgroundColor.green * 255).toInt() shl 8) or
                    (scheme.backgroundColor.blue * 255).toInt()
            }
        )
    }

    @Test
    fun resourceProvider_gritPlaceholdersAndSchemeResolution() {
        assertEquals("Search %1\$s in %2\$s", OmniboxResourceProvider.convertGritPlaceholders("Search $1 in $2"))
        assertEquals("Search Kotlin in Chrome", OmniboxResourceProvider.expandString("Search $1 in $2", "Kotlin", "Chrome"))
        assertEquals("No args", OmniboxResourceProvider.expandString("No args"))

        assertEquals(
            BrandedColorScheme.INCOGNITO,
            OmniboxResourceProvider.resolveBrandedColorScheme(
                isIncognitoBranded = true,
                isUsingDefaultToolbarColor = true,
                shouldUseLightForeground = false
            )
        )
        assertEquals(
            BrandedColorScheme.APP_DEFAULT,
            OmniboxResourceProvider.resolveBrandedColorScheme(
                isIncognitoBranded = false,
                isUsingDefaultToolbarColor = true,
                shouldUseLightForeground = true
            )
        )
        assertEquals(
            BrandedColorScheme.DARK_BRANDED_THEME,
            OmniboxResourceProvider.resolveBrandedColorScheme(
                isIncognitoBranded = false,
                isUsingDefaultToolbarColor = false,
                shouldUseLightForeground = true
            )
        )
        assertEquals(
            BrandedColorScheme.LIGHT_BRANDED_THEME,
            OmniboxResourceProvider.resolveBrandedColorScheme(
                isIncognitoBranded = false,
                isUsingDefaultToolbarColor = false,
                shouldUseLightForeground = false
            )
        )
    }

    // ==================== SuggestionScrollRules ====================

    @Test
    fun suggestionScrollRules_hideOnceOnScrollDown_suppressScroll_showOnceOnOverscrollTop() {
        var hideCount = 0
        var showCount = 0
        var resetCount = 0

        val rules = SuggestionScrollRules(
            onScrollDownHideKeyboard = { hideCount++ },
            onOverscrolledToTopShowKeyboard = { showCount++ },
            onResetScrollToTop = { resetCount++ }
        )

        // First scroll down from top: hides keyboard and suppresses frame by returning 0.
        assertEquals(0, rules.updateKeyboardVisibilityAndScroll(resultingDeltaY = 40, requestedDeltaY = 40))
        assertEquals(1, hideCount)
        assertEquals(0, showCount)
        assertFalse(rules.isScrolledToTop)
        assertTrue(rules.hasCurrentGestureAffectedKeyboardState)

        // Subsequent events in the same gesture do not toggle keyboard again.
        assertEquals(-40, rules.updateKeyboardVisibilityAndScroll(resultingDeltaY = -40, requestedDeltaY = -80))
        assertEquals(1, hideCount)
        assertEquals(0, showCount)

        // New gesture unlocks transition.
        rules.onNewGesture()
        assertFalse(rules.hasCurrentGestureAffectedKeyboardState)

        // Clamped scroll down at bottom keeps keyboard hidden and returns resultingDeltaY.
        assertEquals(10, rules.updateKeyboardVisibilityAndScroll(resultingDeltaY = 10, requestedDeltaY = 40))
        assertEquals(1, hideCount)
        assertEquals(0, showCount)

        // Overscroll up at top shows keyboard once and returns resultingDeltaY.
        assertEquals(0, rules.updateKeyboardVisibilityAndScroll(resultingDeltaY = 0, requestedDeltaY = -30))
        assertEquals(1, hideCount)
        assertEquals(1, showCount)
        assertTrue(rules.isScrolledToTop)
        assertTrue(rules.hasCurrentGestureAffectedKeyboardState)

        // Reset restores initial state and notifies listener.
        rules.resetScrollState()
        assertTrue(rules.isScrolledToTop)
        assertFalse(rules.hasCurrentGestureAffectedKeyboardState)
        assertEquals(1, resetCount)
    }

    // ==================== DropdownSelectionController ====================

    @Test
    fun dropdownSelectionController_wrappingWithSentinel_andTabNonWrapping() {
        val controller = DropdownSelectionController(DropdownTraversalMode.WRAPPING_WITH_SENTINEL)
        controller.setItemCount(3)

        assertTrue(controller.isParkedAtSentinel())
        assertNull(controller.getSelectedIndex())

        // ArrowDown wraps: null -> 0 -> 1 -> 2 -> null
        assertTrue(controller.selectNextItem())
        assertEquals(0, controller.getSelectedIndex())
        assertTrue(controller.isFirstItemSelected())

        assertTrue(controller.selectNextItem())
        assertEquals(1, controller.getSelectedIndex())

        assertTrue(controller.selectNextItem())
        assertEquals(2, controller.getSelectedIndex())
        assertTrue(controller.isLastItemSelected())

        assertTrue(controller.selectNextItem())
        assertTrue(controller.isParkedAtSentinel())

        // ArrowUp wraps: null -> 2 -> 1 -> 0 -> null
        assertTrue(controller.selectPreviousItem())
        assertEquals(2, controller.getSelectedIndex())

        assertTrue(controller.selectPreviousItem())
        assertEquals(1, controller.getSelectedIndex())

        assertTrue(controller.selectPreviousItem())
        assertEquals(0, controller.getSelectedIndex())

        assertTrue(controller.selectPreviousItem())
        assertTrue(controller.isParkedAtSentinel())

        // Tab forward does not wrap past last item.
        assertTrue(controller.selectNextItemWithoutWrapping()) // 0
        assertTrue(controller.selectNextItemWithoutWrapping()) // 1
        assertTrue(controller.selectNextItemWithoutWrapping()) // 2
        assertFalse(controller.selectNextItemWithoutWrapping()) // boundary
        assertEquals(2, controller.getSelectedIndex())

        // Shift+Tab backward returns to sentinel, then false at sentinel boundary.
        assertTrue(controller.selectPreviousItemWithoutWrapping()) // 1
        assertTrue(controller.selectPreviousItemWithoutWrapping()) // 0
        assertTrue(controller.selectPreviousItemWithoutWrapping()) // null
        assertTrue(controller.isParkedAtSentinel())
        assertFalse(controller.selectPreviousItemWithoutWrapping()) // boundary

        // Direct helpers and shrink protection.
        assertTrue(controller.selectLastItem())
        assertEquals(2, controller.getSelectedIndex())
        controller.setItemCount(2)
        assertTrue(controller.isParkedAtSentinel())

        assertTrue(controller.selectFirstItem())
        assertEquals(0, controller.getSelectedIndex())
        controller.resetSelection()
        assertTrue(controller.isParkedAtSentinel())
    }

    @Test
    fun accessibilityAnnouncementDelay_matchesChromiumConstant() {
        assertEquals(
            1500L,
            OmniboxSuggestionsDropdownConstants.LIST_COMPOSITION_ACCESSIBILITY_ANNOUNCEMENT_DELAY_MS
        )
    }
}
