package com.gravity.browser.omnibox.fusebox

import com.gravity.browser.R
import com.gravity.browser.omnibox.ConnectionSecurityLevel
import com.gravity.browser.omnibox.status.LocationStatusConstants
import com.gravity.browser.omnibox.status.LocationStatusRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuseboxAndStatusRulesTest {

    @Test
    fun fuseboxListItemAndLayoutConstants_matchChromiumAndTouchTargets() {
        assertEquals(24f, FuseboxListItemConstants.IconSize.value, 0.001f)
        assertEquals(16f, FuseboxListItemConstants.ItemSpacing.value, 0.001f)
        assertTrue(FuseboxListItemConstants.MinHeight.value >= 48f)

        assertEquals(8f, FuseboxLayoutConstants.AttachmentsFadingEdgeLength.value, 0.001f)
        assertTrue(FuseboxLayoutConstants.ButtonSize.value >= 48f)
        assertEquals(8f, FuseboxLayoutConstants.RequestTypeEndMargin.value, 0.001f)
        assertEquals(36f, FuseboxLayoutConstants.RequestTypeRippleRadius.value, 0.001f)
        assertEquals(10f, FuseboxLayoutConstants.NavigateButtonEndMargin.value, 0.001f)
        assertEquals(52f, FuseboxLayoutConstants.OptionalButtonStubWidth.value, 0.001f)
        assertEquals(4f, FuseboxLayoutConstants.OptionalButtonStubEndMargin.value, 0.001f)
    }

    @Test
    fun verticalAttachmentsRules_filterAndOrderCanonicalSlots() {
        assertTrue(FuseboxVerticalAttachmentsRules.shouldUseVerticalLayout(isCompactHeight = true, preferVerticalList = false))
        assertTrue(FuseboxVerticalAttachmentsRules.shouldUseVerticalLayout(isCompactHeight = false, preferVerticalList = true))
        assertFalse(FuseboxVerticalAttachmentsRules.shouldUseVerticalLayout(isCompactHeight = false, preferVerticalList = false))

        val ordered = FuseboxVerticalAttachmentsRules.orderSlots(
            setOf(
                FuseboxCarouselSlot.PICK_DRIVE, // Excluded in vertical layout XML
                FuseboxCarouselSlot.PICK_FILE,  // Excluded in vertical layout XML
                FuseboxCarouselSlot.PICK_TABS,
                FuseboxCarouselSlot.CAMERA,
                FuseboxCarouselSlot.ADD_CURRENT_TAB,
                FuseboxCarouselSlot.PICK_PICTURE
            )
        )
        assertEquals(
            listOf(
                FuseboxCarouselSlot.ADD_CURRENT_TAB,
                FuseboxCarouselSlot.PICK_PICTURE,
                FuseboxCarouselSlot.CAMERA,
                FuseboxCarouselSlot.PICK_TABS
            ),
            ordered
        )
    }

    @Test
    fun fuseboxLayoutRules_visibilityAndBackButtonBarrier() {
        assertFalse(FuseboxLayoutRules.shouldShowAttachmentsRow(0))
        assertTrue(FuseboxLayoutRules.shouldShowAttachmentsRow(2))
        assertFalse(FuseboxLayoutRules.shouldShowRequestTypeChip(false))
        assertTrue(FuseboxLayoutRules.shouldShowRequestTypeChip(true))
        assertFalse(FuseboxLayoutRules.shouldShowNavigateButton(hasQueryOrAttachments = false, useNavigateButton = true))
        assertTrue(FuseboxLayoutRules.shouldShowNavigateButton(hasQueryOrAttachments = true, useNavigateButton = true))
        assertEquals("omnibox_back_button", FuseboxLayoutRules.resolveBackButtonBarrierTarget(true))
        assertEquals("parent_start", FuseboxLayoutRules.resolveBackButtonBarrierTarget(false))
    }

    @Test
    fun locationStatusRules_handleSecureDangerInternalAndNeutralStates() {
        assertEquals(1f, LocationStatusConstants.SeparatorWidth.value, 0.001f)
        assertEquals(24f, LocationStatusConstants.SeparatorHeight.value, 0.001f)
        assertEquals(8f, LocationStatusConstants.ExtraSpaceWidth.value, 0.001f)

        val secure = LocationStatusRules.resolveStatusState(
            securityLevel = ConnectionSecurityLevel.SECURE,
            urlString = "https://example.com"
        )
        assertTrue(secure.isSecureIcon)
        assertFalse(secure.isDangerIcon)
        assertFalse(secure.showVerboseStatus)
        assertFalse(secure.showSeparatorAndSpace)
        assertNull(secure.verboseLabelRes)

        val danger = LocationStatusRules.resolveStatusState(
            securityLevel = ConnectionSecurityLevel.DANGEROUS,
            urlString = "http://insecure.example.com"
        )
        assertFalse(danger.isSecureIcon)
        assertTrue(danger.isDangerIcon)
        assertTrue(danger.showVerboseStatus)
        assertTrue(danger.showSeparatorAndSpace)
        assertEquals(R.string.location_status_not_secure, danger.verboseLabelRes)

        val internalChrome = LocationStatusRules.resolveStatusState(
            securityLevel = ConnectionSecurityLevel.NONE,
            urlString = "chrome://version"
        )
        assertFalse(internalChrome.isDangerIcon)
        assertTrue(internalChrome.showVerboseStatus)
        assertTrue(internalChrome.showSeparatorAndSpace)
        assertEquals(R.string.location_status_internal, internalChrome.verboseLabelRes)

        val plain = LocationStatusRules.resolveStatusState(
            securityLevel = ConnectionSecurityLevel.NONE,
            urlString = "http://example.com"
        )
        assertFalse(plain.isSecureIcon)
        assertFalse(plain.isDangerIcon)
        assertFalse(plain.showVerboseStatus)
        assertFalse(plain.showSeparatorAndSpace)
    }
}
