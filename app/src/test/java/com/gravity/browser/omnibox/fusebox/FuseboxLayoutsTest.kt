package com.gravity.browser.omnibox.fusebox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FuseboxLayoutsTest {

    @Test
    fun attachmentAndConsentDimensionTokens_preserveChromiumAndTouchTargetConstraints() {
        assertTrue(FuseboxAttachmentConstants.ItemHeight.value >= 48f)
        assertTrue(FuseboxAttachmentConstants.RemoveButtonWidth.value >= 48f)
        assertEquals(41f, FuseboxAttachmentConstants.TitleEndMargin.value, 0.001f)
        assertEquals(24f, FuseboxAttachmentConstants.ThumbnailSize.value, 0.001f)
        assertEquals(40f, FuseboxAttachmentConstants.VisibleHeight.value, 0.001f)
        assertEquals(10f, FuseboxAttachmentConstants.CloseOverhang.value, 0.001f)
        assertEquals(24f, DriveConsentDialogConstants.ContentInset.value, 0.001f)
    }

    @Test
    fun contextPopupRules_collapsedWithRecentTabsAndPinnedCurrentTab() {
        val v = FuseboxContextPopupRules.computeSectionVisibility(
            showDragHandle = true,
            hasCurrentTabOption = true,
            pinCurrentTabToTop = false,
            showAttachmentsHeader = true,
            recentTabCount = 2,
            hasAttachmentsSection = true,
            hasPinnedTools = true,
            hasAccordionFileOption = true,
            hasAccordionDriveOption = false,
            hasAccordionTools = true,
            hasAccordionModels = false,
            isAccordionExpanded = false
        )

        assertTrue(v.showDragHandle)
        assertFalse(v.showAddCurrentTabTop)
        assertFalse(v.showCurrentTabTopDivider)
        assertTrue(v.showAttachmentsHeader)
        assertTrue(v.showRecentTabsHeader)
        assertTrue(v.showRecentTabsContainer)
        assertTrue(v.showRecentTabsDivider)
        assertTrue(v.showPinnedSectionTopDivider)
        assertTrue(v.showAddCurrentTabPinned)
        assertTrue(v.showPinnedToolsContainer)
        assertTrue(v.showPinnedSectionBottomDivider)
        assertTrue(v.showMoreOptionsButton)
        assertFalse(v.showAccordionContainer)
        assertFalse(v.showPickDriveAccordion)
    }

    @Test
    fun contextPopupRules_expandedWithTopCurrentTabAndNoRecentTabs() {
        val v = FuseboxContextPopupRules.computeSectionVisibility(
            showDragHandle = false,
            hasCurrentTabOption = true,
            pinCurrentTabToTop = true,
            showAttachmentsHeader = true,
            recentTabCount = 0,
            hasAttachmentsSection = true,
            hasPinnedTools = true,
            hasAccordionFileOption = true,
            hasAccordionDriveOption = true,
            hasAccordionTools = true,
            hasAccordionModels = true,
            isAccordionExpanded = true
        )

        assertFalse(v.showDragHandle)
        assertTrue(v.showAddCurrentTabTop)
        assertTrue(v.showCurrentTabTopDivider)
        assertFalse(v.showAddCurrentTabPinned)
        assertFalse(v.showRecentTabsHeader)
        assertFalse(v.showRecentTabsContainer)
        assertFalse(v.showRecentTabsDivider)
        assertTrue(v.showAccordionContainer)
        assertTrue(v.showPickFileAccordion)
        assertTrue(v.showPickDriveAccordion)
        assertTrue(v.showToolsDivider)
        assertTrue(v.showToolsHeader)
        assertTrue(v.showModelsDivider)
        assertTrue(v.showModelsHeader)
    }

    @Test
    fun contextPopupRules_hidesMoreOptionsWhenNoAccordionContentExists() {
        val v = FuseboxContextPopupRules.computeSectionVisibility(
            showDragHandle = true,
            hasCurrentTabOption = false,
            pinCurrentTabToTop = false,
            showAttachmentsHeader = true,
            recentTabCount = 0,
            hasAttachmentsSection = true,
            hasPinnedTools = false,
            hasAccordionFileOption = false,
            hasAccordionDriveOption = false,
            hasAccordionTools = false,
            hasAccordionModels = false,
            isAccordionExpanded = true
        )

        assertFalse(v.showMoreOptionsButton)
        assertFalse(v.showAccordionContainer)
        assertFalse(v.showPinnedSectionTopDivider)
        assertFalse(v.showPinnedSectionBottomDivider)
        assertFalse(v.showToolsDivider)
        assertFalse(v.showModelsDivider)
    }

    @Test
    fun imageAttachmentAndCarouselRules_matchChromiumLayouts() {
        assertEquals(64f, FuseboxAttachmentConstants.ImageWidth.value, 0.001f)
        assertEquals(24f, FuseboxAttachmentConstants.RemoveBadgeSize.value, 0.001f)
        assertEquals(82f, FuseboxCarouselConstants.TileHeight.value, 0.001f)
        assertEquals(26f, FuseboxCarouselConstants.IconSize.value, 0.001f)

        // Weighted row for <= 3 items on normal phone width
        assertFalse(FuseboxCarouselRules.shouldUseScrollableCarousel(visibleItemCount = 3, availableWidthDp = 392f))
        // Scrollable carousel when > 3 items
        assertTrue(FuseboxCarouselRules.shouldUseScrollableCarousel(visibleItemCount = 4, availableWidthDp = 392f))
        // Scrollable carousel on narrow widths (< 320dp)
        assertTrue(FuseboxCarouselRules.shouldUseScrollableCarousel(visibleItemCount = 3, availableWidthDp = 280f))

        // Canonical slot ordering matches Chromium's XML order
        val ordered = FuseboxCarouselRules.orderSlots(
            setOf(
                FuseboxCarouselSlot.PICK_FILE,
                FuseboxCarouselSlot.CAMERA,
                FuseboxCarouselSlot.ADD_CURRENT_TAB,
                FuseboxCarouselSlot.PICK_PICTURE,
                FuseboxCarouselSlot.PICK_TABS
            )
        )
        assertEquals(
            listOf(
                FuseboxCarouselSlot.ADD_CURRENT_TAB,
                FuseboxCarouselSlot.PICK_PICTURE,
                FuseboxCarouselSlot.CAMERA,
                FuseboxCarouselSlot.PICK_TABS,
                FuseboxCarouselSlot.PICK_FILE
            ),
            ordered
        )
    }
}
