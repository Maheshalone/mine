package com.gravity.browser.toolbar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolbarPhoneRulesTest {

    @Test
    fun computeVisualState_coversAllFiveStatesWithPrecedence() {
        assertEquals(
            ToolbarVisualState.NEW_TAB_NORMAL,
            ToolbarPhoneRules.computeVisualState(
                isLocationBarShownInNtp = true,
                isGeneralNtp = true,
                isIncognito = true,
                isUsingBrandColor = true
            )
        )
        assertEquals(
            ToolbarVisualState.NEW_TAB_SEARCH_ENGINE_NO_LOGO,
            ToolbarPhoneRules.computeVisualState(
                isLocationBarShownInNtp = false,
                isGeneralNtp = true,
                isIncognito = false,
                isUsingBrandColor = true
            )
        )
        assertEquals(
            ToolbarVisualState.INCOGNITO,
            ToolbarPhoneRules.computeVisualState(
                isLocationBarShownInNtp = false,
                isGeneralNtp = false,
                isIncognito = true,
                isUsingBrandColor = true
            )
        )
        assertEquals(
            ToolbarVisualState.BRAND_COLOR,
            ToolbarPhoneRules.computeVisualState(
                isLocationBarShownInNtp = false,
                isGeneralNtp = false,
                isIncognito = false,
                isUsingBrandColor = true
            )
        )
        assertEquals(
            ToolbarVisualState.NORMAL,
            ToolbarPhoneRules.computeVisualState(
                isLocationBarShownInNtp = false,
                isGeneralNtp = false,
                isIncognito = false,
                isUsingBrandColor = false
            )
        )
    }

    @Test
    fun ntpAndBrandColorTransitionHelpers_matchChromiumRules() {
        assertTrue(ToolbarPhoneRules.isNtpVisualState(ToolbarVisualState.NEW_TAB_NORMAL))
        assertTrue(ToolbarPhoneRules.isNtpVisualState(ToolbarVisualState.NEW_TAB_SEARCH_ENGINE_NO_LOGO))
        assertFalse(ToolbarPhoneRules.isNtpVisualState(ToolbarVisualState.NORMAL))
        assertFalse(ToolbarPhoneRules.isNtpVisualState(ToolbarVisualState.INCOGNITO))
        assertFalse(ToolbarPhoneRules.isNtpVisualState(ToolbarVisualState.BRAND_COLOR))

        assertTrue(ToolbarPhoneRules.isVisualStateValidForBrandColorTransition(ToolbarVisualState.NORMAL))
        assertTrue(ToolbarPhoneRules.isVisualStateValidForBrandColorTransition(ToolbarVisualState.BRAND_COLOR))
        assertTrue(
            ToolbarPhoneRules.isVisualStateValidForBrandColorTransition(
                ToolbarVisualState.NEW_TAB_SEARCH_ENGINE_NO_LOGO
            )
        )
        assertFalse(ToolbarPhoneRules.isVisualStateValidForBrandColorTransition(ToolbarVisualState.INCOGNITO))
        assertFalse(ToolbarPhoneRules.isVisualStateValidForBrandColorTransition(ToolbarVisualState.NEW_TAB_NORMAL))
    }

    @Test
    fun computeHairlineBehavior_rainbowOnlyWhenFocusedInAiMode() {
        assertEquals(
            HairlineBehavior.RAINBOW,
            ToolbarPhoneRules.computeHairlineBehavior(
                urlHasFocus = true,
                fulfillmentMode = FulfillmentMode.AIM
            )
        )
        assertEquals(
            HairlineBehavior.NONE,
            ToolbarPhoneRules.computeHairlineBehavior(
                urlHasFocus = false,
                fulfillmentMode = FulfillmentMode.AIM
            )
        )
        assertEquals(
            HairlineBehavior.NONE,
            ToolbarPhoneRules.computeHairlineBehavior(
                urlHasFocus = true,
                fulfillmentMode = FulfillmentMode.DEFAULT
            )
        )
        assertEquals(
            HairlineBehavior.NONE,
            ToolbarPhoneRules.computeHairlineBehavior(
                urlHasFocus = false,
                fulfillmentMode = FulfillmentMode.DEFAULT
            )
        )
    }

    @Test
    fun computeUrlExpansionFraction_handlesSentinelAndClamping() {
        assertEquals(
            0f,
            ToolbarPhoneRules.computeUrlExpansionFraction(
                ntpSearchBoxScrollFraction = ToolbarPhoneConstants.UNINITIALIZED_FRACTION,
                urlFocusChangeFraction = 0f
            ),
            0.0001f
        )
        assertEquals(
            0.65f,
            ToolbarPhoneRules.computeUrlExpansionFraction(
                ntpSearchBoxScrollFraction = ToolbarPhoneConstants.UNINITIALIZED_FRACTION,
                urlFocusChangeFraction = 0.65f
            ),
            0.0001f
        )
        assertEquals(
            0.8f,
            ToolbarPhoneRules.computeUrlExpansionFraction(
                ntpSearchBoxScrollFraction = 0.8f,
                urlFocusChangeFraction = 0.3f
            ),
            0.0001f
        )
        assertEquals(
            1f,
            ToolbarPhoneRules.computeUrlExpansionFraction(
                ntpSearchBoxScrollFraction = 1.4f,
                urlFocusChangeFraction = 0.5f
            ),
            0.0001f
        )
        assertEquals(
            0f,
            ToolbarPhoneRules.computeUrlExpansionFraction(
                ntpSearchBoxScrollFraction = -0.4f,
                urlFocusChangeFraction = -0.2f
            ),
            0.0001f
        )
    }

    @Test
    fun computeToolbarBackgroundAlpha_rampsOnlyOnNewTabNormalOutsideLayoutTransition() {
        assertEquals(
            0,
            ToolbarPhoneRules.computeToolbarBackgroundAlpha(
                visualState = ToolbarVisualState.NEW_TAB_NORMAL,
                urlExpansionFraction = 0f,
                inLayoutTransition = false
            )
        )
        assertEquals(
            128,
            ToolbarPhoneRules.computeToolbarBackgroundAlpha(
                visualState = ToolbarVisualState.NEW_TAB_NORMAL,
                urlExpansionFraction = 0.5f,
                inLayoutTransition = false
            )
        )
        assertEquals(
            255,
            ToolbarPhoneRules.computeToolbarBackgroundAlpha(
                visualState = ToolbarVisualState.NEW_TAB_NORMAL,
                urlExpansionFraction = 1f,
                inLayoutTransition = false
            )
        )
        assertEquals(
            255,
            ToolbarPhoneRules.computeToolbarBackgroundAlpha(
                visualState = ToolbarVisualState.NEW_TAB_NORMAL,
                urlExpansionFraction = 0f,
                inLayoutTransition = true
            )
        )
        assertEquals(
            255,
            ToolbarPhoneRules.computeToolbarBackgroundAlpha(
                visualState = ToolbarVisualState.NORMAL,
                urlExpansionFraction = 0f,
                inLayoutTransition = false
            )
        )
    }

    @Test
    fun layoutInterpolations_cornersPaddingAndFocusHeight() {
        assertEquals(
            ToolbarPhoneConstants.NTP_SEARCH_BOX_RADIUS_DP,
            ToolbarPhoneRules.computeLocationBarCornerRadiusDp(
                isLocationBarShownInNtp = true,
                urlFocusChangeFraction = 0f
            ),
            0.001f
        )
        assertEquals(
            ToolbarPhoneConstants.MODERN_TOOLBAR_RADIUS_DP,
            ToolbarPhoneRules.computeLocationBarCornerRadiusDp(
                isLocationBarShownInNtp = false,
                urlFocusChangeFraction = 0f
            ),
            0.001f
        )
        assertEquals(
            ToolbarPhoneConstants.FOCUSED_OMNIBOX_RADIUS_DP,
            ToolbarPhoneRules.computeLocationBarCornerRadiusDp(
                isLocationBarShownInNtp = true,
                urlFocusChangeFraction = 1f
            ),
            0.001f
        )
        assertEquals(
            23f,
            ToolbarPhoneRules.computeLocationBarCornerRadiusDp(
                isLocationBarShownInNtp = false,
                urlFocusChangeFraction = 0.5f
            ),
            0.001f
        )

        assertEquals(16f, ToolbarPhoneRules.computeHorizontalPaddingDp(0f), 0.001f)
        assertEquals(13f, ToolbarPhoneRules.computeHorizontalPaddingDp(0.5f), 0.001f)
        assertEquals(10f, ToolbarPhoneRules.computeHorizontalPaddingDp(1f), 0.001f)

        assertEquals(0f, ToolbarPhoneRules.calculateOnFocusHeightIncreaseDp(0f), 0.001f)
        assertEquals(1f, ToolbarPhoneRules.calculateOnFocusHeightIncreaseDp(0.5f), 0.001f)
        assertEquals(2f, ToolbarPhoneRules.calculateOnFocusHeightIncreaseDp(1f), 0.001f)
    }

    @Test
    fun shouldDrawHairline_enforcesAllVisibilityGuards() {
        // Static web page shows hairline
        assertTrue(
            ToolbarPhoneRules.shouldDrawHairline(
                tabSwitcherState = ToolbarTabSwitcherState.STATIC_TAB,
                isIncognito = false,
                isToolbarBottomAnchored = false,
                isNtpUrl = false,
                isErrorPage = false,
                urlHasFocus = false,
                ntpSearchBoxScrollFraction = 0f
            )
        )
        // Pinned light NTP shows hairline
        assertTrue(
            ToolbarPhoneRules.shouldDrawHairline(
                tabSwitcherState = ToolbarTabSwitcherState.STATIC_TAB,
                isIncognito = false,
                isToolbarBottomAnchored = false,
                isNtpUrl = true,
                isErrorPage = false,
                urlHasFocus = false,
                ntpSearchBoxScrollFraction = 1f
            )
        )
        // Unpinned light NTP hides hairline
        assertFalse(
            ToolbarPhoneRules.shouldDrawHairline(
                tabSwitcherState = ToolbarTabSwitcherState.STATIC_TAB,
                isIncognito = false,
                isToolbarBottomAnchored = false,
                isNtpUrl = true,
                isErrorPage = false,
                urlHasFocus = false,
                ntpSearchBoxScrollFraction = 0.5f
            )
        )
        // Top-anchored Incognito NTP hides hairline
        assertFalse(
            ToolbarPhoneRules.shouldDrawHairline(
                tabSwitcherState = ToolbarTabSwitcherState.STATIC_TAB,
                isIncognito = true,
                isToolbarBottomAnchored = false,
                isNtpUrl = true,
                isErrorPage = false,
                urlHasFocus = false,
                ntpSearchBoxScrollFraction = 1f
            )
        )
        // Bottom-anchored Incognito NTP keeps hairline
        assertTrue(
            ToolbarPhoneRules.shouldDrawHairline(
                tabSwitcherState = ToolbarTabSwitcherState.STATIC_TAB,
                isIncognito = true,
                isToolbarBottomAnchored = true,
                isNtpUrl = true,
                isErrorPage = false,
                urlHasFocus = false,
                ntpSearchBoxScrollFraction = 1f
            )
        )
        // Error page hides hairline
        assertFalse(
            ToolbarPhoneRules.shouldDrawHairline(
                tabSwitcherState = ToolbarTabSwitcherState.STATIC_TAB,
                isIncognito = false,
                isToolbarBottomAnchored = false,
                isNtpUrl = false,
                isErrorPage = true,
                urlHasFocus = false,
                ntpSearchBoxScrollFraction = 0f
            )
        )
        // Focused omnibox hides hairline
        assertFalse(
            ToolbarPhoneRules.shouldDrawHairline(
                tabSwitcherState = ToolbarTabSwitcherState.STATIC_TAB,
                isIncognito = false,
                isToolbarBottomAnchored = false,
                isNtpUrl = false,
                isErrorPage = false,
                urlHasFocus = true,
                ntpSearchBoxScrollFraction = 0f
            )
        )
        // Tab switcher hides hairline
        assertFalse(
            ToolbarPhoneRules.shouldDrawHairline(
                tabSwitcherState = ToolbarTabSwitcherState.TAB_SWITCHER,
                isIncognito = false,
                isToolbarBottomAnchored = false,
                isNtpUrl = false,
                isErrorPage = false,
                urlHasFocus = false,
                ntpSearchBoxScrollFraction = 0f
            )
        )
    }

    @Test
    fun parseCssThemeColor_parsesValidFormatsAndRejectsInvalidOrTransparent() {
        assertEquals(0xFF1A73E8.toInt(), ToolbarPhoneRules.parseCssThemeColor("#1a73e8"))
        assertEquals(0xFF1A73E8.toInt(), ToolbarPhoneRules.parseCssThemeColor("\"#1a73e8\""))
        assertEquals(0xFFFFFFFF.toInt(), ToolbarPhoneRules.parseCssThemeColor("#fff"))
        assertEquals(0xFFAA3300.toInt(), ToolbarPhoneRules.parseCssThemeColor("#a30"))
        assertEquals(0xFF123456.toInt(), ToolbarPhoneRules.parseCssThemeColor("#ff123456"))
        assertEquals(0xFF102030.toInt(), ToolbarPhoneRules.parseCssThemeColor("rgb(16, 32, 48)"))

        assertNull(ToolbarPhoneRules.parseCssThemeColor(null))
        assertNull(ToolbarPhoneRules.parseCssThemeColor(""))
        assertNull(ToolbarPhoneRules.parseCssThemeColor("null"))
        assertNull(ToolbarPhoneRules.parseCssThemeColor("transparent"))
        assertNull(ToolbarPhoneRules.parseCssThemeColor("#00ffffff"))
        assertNull(ToolbarPhoneRules.parseCssThemeColor("#12345"))
        assertNull(ToolbarPhoneRules.parseCssThemeColor("rgb(16, 32)"))
    }

    @Test
    fun colorBlendingAndContrastHelpers_workAccurately() {
        val black = 0xFF000000.toInt()
        val white = 0xFFFFFFFF.toInt()
        assertEquals(black, ToolbarPhoneRules.blendColors(black, white, 0f))
        assertEquals(white, ToolbarPhoneRules.blendColors(black, white, 1f))
        assertEquals(0xFF808080.toInt(), ToolbarPhoneRules.blendColors(black, white, 0.5f))

        assertTrue(ToolbarPhoneRules.shouldUseDarkForeground(white))
        assertFalse(ToolbarPhoneRules.shouldUseDarkForeground(black))
        assertFalse(ToolbarPhoneRules.shouldUseOpaqueTextboxBackground(white))
        assertTrue(ToolbarPhoneRules.shouldUseOpaqueTextboxBackground(0xFF1A73E8.toInt()))

        assertEquals(
            0xFFF1F4F6.toInt(),
            ToolbarPhoneRules.getTextBoxColorForToolbarBackground(white, isIncognito = false)
        )
        assertEquals(
            0xFF31353B.toInt(),
            ToolbarPhoneRules.getTextBoxColorForToolbarBackground(white, isIncognito = true)
        )
        assertEquals(
            ToolbarPhoneRules.blendColors(0xFF1A237E.toInt(), white, 0.16f),
            ToolbarPhoneRules.getTextBoxColorForToolbarBackground(0xFF1A237E.toInt(), isIncognito = false)
        )
    }

    @Test
    fun toolbarPhoneLayoutRules_resolveStartButtonsForCompactAndWideWidths() {
        // Both hidden stays hidden at any width
        assertEquals(
            ToolbarStartButtonVisibility(showHomeButton = false, showBackButton = false),
            ToolbarPhoneLayoutRules.resolveStartButtons(
                availableWidthDp = 360f,
                wantsHomeButton = false,
                wantsBackButton = false
            )
        )
        // Compact phone (< 420dp): Home shown when no back history
        assertEquals(
            ToolbarStartButtonVisibility(showHomeButton = true, showBackButton = false),
            ToolbarPhoneLayoutRules.resolveStartButtons(
                availableWidthDp = 392f,
                wantsHomeButton = true,
                wantsBackButton = false
            )
        )
        // Compact phone (< 420dp): Back takes precedence during history navigation
        assertEquals(
            ToolbarStartButtonVisibility(showHomeButton = false, showBackButton = true),
            ToolbarPhoneLayoutRules.resolveStartButtons(
                availableWidthDp = 392f,
                wantsHomeButton = true,
                wantsBackButton = true
            )
        )
        // Wide phone / tablet (>= 420dp): Both Home and Back remain visible together
        assertEquals(
            ToolbarStartButtonVisibility(showHomeButton = true, showBackButton = true),
            ToolbarPhoneLayoutRules.resolveStartButtons(
                availableWidthDp = 440f,
                wantsHomeButton = true,
                wantsBackButton = true
            )
        )
        // Exact toolbar_phone.xml dimension tokens
        assertEquals(56f, ToolbarPhoneLayoutConstants.ToolbarHeight.value, 0.001f)
        assertEquals(52f, ToolbarPhoneLayoutConstants.OptionalButtonWidth.value, 0.001f)
        assertEquals(48f, ToolbarPhoneLayoutConstants.ToolbarButtonSize.value, 0.001f)
    }
}
