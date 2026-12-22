package com.gravity.browser.omnibox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationBarLayoutRulesTest {

    @Test
    fun resolveActionVisibility_hidesAllButtonsWhenNarrowOrDisabled() {
        val request = LocationBarActionVisibilityRequest(
            showUrlButtons = true,
            showDeleteButton = true,
            showMicButton = true,
            showLensButton = true,
            showZoomButton = true,
            showInstallButton = true,
            showNavigateButton = true,
            aiModeButtonState = AiModeButtonState.VISIBLE_ACTIVE_SEND
        )

        val wide = LocationBarLayoutRules.resolveActionVisibility(
            request = request,
            locationBarWidthPx = 400,
            minimalisticUiThresholdPx = 200
        )
        assertFalse(wide.hidingForNarrowWindow)
        assertTrue(wide.deleteVisible)
        assertTrue(wide.micVisible)
        assertTrue(wide.lensVisible)
        assertTrue(wide.zoomVisible)
        assertTrue(wide.installVisible)
        assertTrue(wide.navigateVisible)
        assertTrue(wide.activationChipVisible)
        assertTrue(wide.activationChipActivated)

        val narrow = LocationBarLayoutRules.resolveActionVisibility(
            request = request,
            locationBarWidthPx = 180,
            minimalisticUiThresholdPx = 200
        )
        assertTrue(narrow.hidingForNarrowWindow)
        assertFalse(narrow.deleteVisible)
        assertFalse(narrow.micVisible)
        assertFalse(narrow.lensVisible)
        assertFalse(narrow.zoomVisible)
        assertFalse(narrow.installVisible)
        assertFalse(narrow.navigateVisible)
        assertFalse(narrow.activationChipVisible)
        assertTrue(narrow.activationChipActivated)

        val hidden = LocationBarLayoutRules.resolveActionVisibility(
            request = request.copy(showUrlButtons = false),
            locationBarWidthPx = 400,
            minimalisticUiThresholdPx = 200
        )
        assertFalse(hidden.hidingForNarrowWindow)
        assertFalse(hidden.deleteVisible)
        assertFalse(hidden.activationChipVisible)
    }

    @Test
    fun startPaddingAndEndMargin_matchLocationBarLayout() {
        assertEquals(0f, LocationBarLayoutRules.computeStartPaddingDp(isStatusVisible = true, isBackButtonVisible = false), 0.001f)
        assertEquals(0f, LocationBarLayoutRules.computeStartPaddingDp(isStatusVisible = false, isBackButtonVisible = true), 0.001f)
        assertEquals(14f, LocationBarLayoutRules.computeStartPaddingDp(isStatusVisible = false, isBackButtonVisible = false), 0.001f)

        assertEquals(4f, LocationBarLayoutRules.computeUrlActionEndMarginDp(useDefaultMargin = true), 0.001f)
        assertEquals(8f, LocationBarLayoutRules.computeUrlActionEndMarginDp(useDefaultMargin = false), 0.001f)
    }

    @Test
    fun compactActivationChipAndOverflow_preventQueryTruncation() {
        // Expanded chip overflowing text
        assertTrue(
            LocationBarLayoutRules.isUrlBarTextOverflowing(
                urlBarWidthPx = 180,
                urlBarTextWidthPx = 190,
                chipCompactWidthDeltaPx = 60,
                isChipCompact = false
            )
        )
        // Compact chip accounts for width reclaimed if expanded
        assertTrue(
            LocationBarLayoutRules.isUrlBarTextOverflowing(
                urlBarWidthPx = 200,
                urlBarTextWidthPx = 150,
                chipCompactWidthDeltaPx = 60,
                isChipCompact = true
            )
        )
        // Fits comfortably even if expanded
        assertFalse(
            LocationBarLayoutRules.isUrlBarTextOverflowing(
                urlBarWidthPx = 240,
                urlBarTextWidthPx = 120,
                chipCompactWidthDeltaPx = 60,
                isChipCompact = true
            )
        )
        // Narrow container forces compact mode even for empty text
        assertTrue(
            LocationBarLayoutRules.shouldCompactActivationChip(
                locationBarWidthPx = 210,
                minWidthForExpandedPx = 240,
                urlBarWidthPx = 150,
                urlBarTextWidthPx = 0,
                chipCompactWidthDeltaPx = 60,
                currentlyCompact = false
            )
        )
    }

    @Test
    fun activationChipVisualStateMatrix_coversActivatedHoveredAndIncognito() {
        val lightInactive = LocationBarLayoutRules.resolveActivationChipVisualState(
            state = AiModeButtonState.VISIBLE_INACTIVE,
            isIncognito = false,
            isHovered = false,
            isCompact = false
        )
        assertTrue(lightInactive.isVisible)
        assertFalse(lightInactive.isActivated)
        assertEquals(0xFFE6ECF0.toInt(), lightInactive.containerColorArgb)
        assertEquals(0xFF1F1F1F.toInt(), lightInactive.contentColorArgb)

        val lightActiveHovered = LocationBarLayoutRules.resolveActivationChipVisualState(
            state = AiModeButtonState.VISIBLE_ACTIVE_SEND,
            isIncognito = false,
            isHovered = true,
            isCompact = true
        )
        assertTrue(lightActiveHovered.isVisible)
        assertTrue(lightActiveHovered.isActivated)
        assertTrue(lightActiveHovered.isCompact)
        assertEquals(0xFF1765CC.toInt(), lightActiveHovered.containerColorArgb)
        assertEquals(0xFFFFFFFF.toInt(), lightActiveHovered.contentColorArgb)

        val darkHidden = LocationBarLayoutRules.resolveActivationChipVisualState(
            state = AiModeButtonState.HIDDEN,
            isIncognito = true,
            isHovered = false,
            isCompact = false
        )
        assertFalse(darkHidden.isVisible)
        assertFalse(darkHidden.isActivated)
    }

    @Test
    fun computeNtpUrlBarTranslationXPx_handlesFocusScrollLogoAndRtl() {
        // Unfocused NTP phone with logo at 0% scroll
        val ltrStart = LocationBarLayoutRules.computeNtpUrlBarTranslationXPx(
            isSearchEngineStatusIconVisible = true,
            isNtpUrl = true,
            isOnTablet = false,
            urlHasFocus = false,
            statusIconWidthPx = 40,
            holdingSpaceSizePx = 24,
            doesDefaultSearchEngineHaveLogo = true,
            fakeSearchBoxStartPaddingPx = 30,
            ntpSearchBoxScrollFraction = 0f,
            urlFocusChangeFraction = 0f,
            isRtl = false
        )
        // -(40 - 24) + (30 - 24) = -16 + 6 = -10f
        assertEquals(-10f, ltrStart, 0.001f)

        // RTL flips sign
        val rtlStart = LocationBarLayoutRules.computeNtpUrlBarTranslationXPx(
            isSearchEngineStatusIconVisible = true,
            isNtpUrl = true,
            isOnTablet = false,
            urlHasFocus = false,
            statusIconWidthPx = 40,
            holdingSpaceSizePx = 24,
            doesDefaultSearchEngineHaveLogo = true,
            fakeSearchBoxStartPaddingPx = 30,
            ntpSearchBoxScrollFraction = 0f,
            urlFocusChangeFraction = 0f,
            isRtl = true
        )
        assertEquals(10f, rtlStart, 0.001f)

        // Halfway focused -> half offset
        val half = LocationBarLayoutRules.computeNtpUrlBarTranslationXPx(
            isSearchEngineStatusIconVisible = true,
            isNtpUrl = true,
            isOnTablet = false,
            urlHasFocus = false,
            statusIconWidthPx = 40,
            holdingSpaceSizePx = 24,
            doesDefaultSearchEngineHaveLogo = true,
            fakeSearchBoxStartPaddingPx = 30,
            ntpSearchBoxScrollFraction = 0.5f,
            urlFocusChangeFraction = 0f,
            isRtl = false
        )
        assertEquals(-5f, half, 0.001f)

        // Fully focused -> 0 offset
        val focused = LocationBarLayoutRules.computeNtpUrlBarTranslationXPx(
            isSearchEngineStatusIconVisible = true,
            isNtpUrl = true,
            isOnTablet = false,
            urlHasFocus = false,
            statusIconWidthPx = 40,
            holdingSpaceSizePx = 24,
            doesDefaultSearchEngineHaveLogo = true,
            fakeSearchBoxStartPaddingPx = 30,
            ntpSearchBoxScrollFraction = 0f,
            urlFocusChangeFraction = 1f,
            isRtl = false
        )
        assertEquals(0f, focused, 0.001f)
    }
}
