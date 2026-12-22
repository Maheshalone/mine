package com.gravity.browser.omnibox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationBarPhoneRulesTest {

    @Test
    fun shouldCenterUrlAndStatus_matchesAllChromiumGuards() {
        // Happy path: refactor enabled, unfocused, regular tab, non-NTP URL
        assertTrue(
            LocationBarPhoneRules.shouldCenterUrlAndStatus(
                isToolbarUiRefactorEnabled = true,
                urlHasFocus = false,
                isRegularTabContext = true,
                isNtpUrl = false
            )
        )
        // Flag disabled
        assertFalse(
            LocationBarPhoneRules.shouldCenterUrlAndStatus(
                isToolbarUiRefactorEnabled = false,
                urlHasFocus = false,
                isRegularTabContext = true,
                isNtpUrl = false
            )
        )
        // Focused URL bar
        assertFalse(
            LocationBarPhoneRules.shouldCenterUrlAndStatus(
                isToolbarUiRefactorEnabled = true,
                urlHasFocus = true,
                isRegularTabContext = true,
                isNtpUrl = false
            )
        )
        // Hub / Custom Tab context
        assertFalse(
            LocationBarPhoneRules.shouldCenterUrlAndStatus(
                isToolbarUiRefactorEnabled = true,
                urlHasFocus = false,
                isRegularTabContext = false,
                isNtpUrl = false
            )
        )
        // New Tab Page
        assertFalse(
            LocationBarPhoneRules.shouldCenterUrlAndStatus(
                isToolbarUiRefactorEnabled = true,
                urlHasFocus = false,
                isRegularTabContext = true,
                isNtpUrl = true
            )
        )
    }

    @Test
    fun computeCenteringMetrics_shortUrlCentersAndResetsScroll() {
        val result = LocationBarPhoneRules.computeCenteringMetrics(
            shouldCenter = true,
            totalWidthPx = 600,
            backButtonWidthPx = 0,
            optionalButtonWidthPx = 96,
            statusViewWidthPx = 36,
            centeringSpacePx = 24,
            minUrlWidthPx = 120,
            urlTextWidthPx = 180,
            urlPaddingStartPx = 0,
            urlPaddingEndPx = 0,
            safetyMarginPx = 8,
            nonCenteredUrlBarEndPaddingPx = 12,
            currentScrollX = 42
        )

        // buttonSpace = max(96, 24) = 96 -> maxComponentWidth = 408 -> maxUrlWidth = 372
        assertTrue(result.isCenteringApplied)
        assertTrue(result.fitsInCenteringSpace)
        assertEquals(UrlBarHorizontalAlignment.CENTER, result.alignment)
        assertFalse(result.horizontalScrollingEnabled)
        assertTrue(result.resetScrollToZero)
        assertEquals(188, result.finalUrlWidthPx)
        assertEquals(0, result.urlBarEndPaddingPx)
        assertEquals(372, result.maxUrlWidthPx)
    }

    @Test
    fun computeCenteringMetrics_longUrlFallsBackToStartAlignedScrolling() {
        val result = LocationBarPhoneRules.computeCenteringMetrics(
            shouldCenter = true,
            totalWidthPx = 600,
            backButtonWidthPx = 48,
            optionalButtonWidthPx = 96,
            statusViewWidthPx = 36,
            centeringSpacePx = 24,
            minUrlWidthPx = 120,
            urlTextWidthPx = 500,
            urlPaddingStartPx = 0,
            urlPaddingEndPx = 0,
            safetyMarginPx = 8,
            nonCenteredUrlBarEndPaddingPx = 12,
            currentScrollX = 42
        )

        assertTrue(result.isCenteringApplied)
        assertFalse(result.fitsInCenteringSpace)
        assertEquals(UrlBarHorizontalAlignment.START, result.alignment)
        assertTrue(result.horizontalScrollingEnabled)
        assertFalse(result.resetScrollToZero)
        assertEquals(372, result.finalUrlWidthPx)
        assertEquals(0, result.urlBarEndPaddingPx)
    }

    @Test
    fun computeCenteringMetrics_notCenteredRestoresEndPaddingAndScrolling() {
        val result = LocationBarPhoneRules.computeCenteringMetrics(
            shouldCenter = false,
            totalWidthPx = 600,
            backButtonWidthPx = 48,
            optionalButtonWidthPx = 96,
            statusViewWidthPx = 36,
            centeringSpacePx = 24,
            minUrlWidthPx = 120,
            urlTextWidthPx = 180,
            urlPaddingStartPx = 0,
            urlPaddingEndPx = 0,
            safetyMarginPx = 8,
            nonCenteredUrlBarEndPaddingPx = 12,
            currentScrollX = 0
        )

        assertFalse(result.isCenteringApplied)
        assertFalse(result.fitsInCenteringSpace)
        assertEquals(UrlBarHorizontalAlignment.START, result.alignment)
        assertTrue(result.horizontalScrollingEnabled)
        assertFalse(result.resetScrollToZero)
        assertEquals(0, result.finalUrlWidthPx)
        assertEquals(12, result.urlBarEndPaddingPx)
    }

    @Test
    fun computeOptionalButtonClipWindow_clipsCleanlyInLtrAndRtl() {
        // LTR overlap
        val ltr = LocationBarPhoneRules.computeOptionalButtonClipWindow(
            parentWidthPx = 500,
            urlBarLeftPx = 0,
            urlBarRightPx = 460,
            optionalButtonLeftPx = 390,
            optionalButtonRightPx = 500,
            optionalButtonVisible = true,
            gapPx = 16,
            isRtl = false
        )
        assertTrue(ltr.shouldClip)
        assertEquals(0, ltr.leftPx)
        assertEquals(374, ltr.rightPx)

        // RTL overlap
        val rtl = LocationBarPhoneRules.computeOptionalButtonClipWindow(
            parentWidthPx = 500,
            urlBarLeftPx = 40,
            urlBarRightPx = 500,
            optionalButtonLeftPx = 0,
            optionalButtonRightPx = 110,
            optionalButtonVisible = true,
            gapPx = 16,
            isRtl = true
        )
        assertTrue(rtl.shouldClip)
        assertEquals(126, rtl.leftPx)
        assertEquals(500, rtl.rightPx)

        // Hidden optional button -> no clip
        val hidden = LocationBarPhoneRules.computeOptionalButtonClipWindow(
            parentWidthPx = 500,
            urlBarLeftPx = 0,
            urlBarRightPx = 460,
            optionalButtonLeftPx = 390,
            optionalButtonRightPx = 500,
            optionalButtonVisible = false,
            gapPx = 16,
            isRtl = false
        )
        assertFalse(hidden.shouldClip)

        // Non-overlapping chip -> no clip
        val disjoint = LocationBarPhoneRules.computeOptionalButtonClipWindow(
            parentWidthPx = 500,
            urlBarLeftPx = 0,
            urlBarRightPx = 350,
            optionalButtonLeftPx = 390,
            optionalButtonRightPx = 500,
            optionalButtonVisible = true,
            gapPx = 16,
            isRtl = false
        )
        assertFalse(disjoint.shouldClip)
    }

    @Test
    fun fuseboxAndClickDelegation_matchLocationBarPhone() {
        assertEquals("delete_button", LocationBarPhoneRules.endConstraintTargetForFusebox(FuseboxState.EXPANDED))
        assertEquals("action_buttons_segment", LocationBarPhoneRules.endConstraintTargetForFusebox(FuseboxState.COLLAPSED))
        assertEquals("action_buttons_segment", LocationBarPhoneRules.endConstraintTargetForFusebox(FuseboxState.DISABLED))
        assertTrue(LocationBarPhoneRules.shouldDelegateClickToUrlBar(isCenteringApplied = true))
        assertFalse(LocationBarPhoneRules.shouldDelegateClickToUrlBar(isCenteringApplied = false))
    }
}
