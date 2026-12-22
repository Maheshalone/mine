package com.gravity.browser.omnibox.fusebox

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag

/**
 * Pure Kotlin layout rules matching Chromium's `res/layout/fusebox_vertical_attachments.xml`.
 */
object FuseboxVerticalAttachmentsRules {
    /** Canonical slot order in `fusebox_vertical_attachments.xml`. */
    val CANONICAL_ORDER: List<FuseboxCarouselSlot> = listOf(
        FuseboxCarouselSlot.ADD_CURRENT_TAB,
        FuseboxCarouselSlot.PICK_PICTURE,
        FuseboxCarouselSlot.CAMERA,
        FuseboxCarouselSlot.PICK_TABS
    )

    /** Returns true when vertical attachment rows should be preferred over the horizontal carousel. */
    fun shouldUseVerticalLayout(
        isCompactHeight: Boolean,
        preferVerticalList: Boolean
    ): Boolean = preferVerticalList || isCompactHeight

    /** Filters visible slots and preserves `fusebox_vertical_attachments.xml` ordering. */
    fun orderSlots(visibleSlots: Set<FuseboxCarouselSlot>): List<FuseboxCarouselSlot> =
        CANONICAL_ORDER.filter { it in visibleSlots }
}

/**
 * Jetpack Compose port of Chromium's `res/layout/fusebox_vertical_attachments.xml`:
 * Renders attachment actions vertically as `FuseboxListItem` rows in Chromium's canonical order:
 * 1. `fusebox_add_current_tab`
 * 2. `fusebox_pick_picture_button`
 * 3. `fusebox_camera_button`
 * 4. `fusebox_pick_tabs_button`
 */
@Composable
fun FuseboxVerticalAttachments(
    items: List<FuseboxCarouselItem>,
    textColor: Color,
    subtextColor: Color,
    modifier: Modifier = Modifier
) {
    val ordered = items
        .filter { it.slot in FuseboxVerticalAttachmentsRules.CANONICAL_ORDER }
        .sortedBy { FuseboxVerticalAttachmentsRules.CANONICAL_ORDER.indexOf(it.slot) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("fusebox_vertical_attachments")
    ) {
        ordered.forEach { item ->
            FuseboxListItem(
                text = item.label,
                textColor = textColor,
                subtextColor = subtextColor,
                onClick = item.onClick,
                testTag = item.testTag,
                startIcon = item.icon
            )
        }
    }
}
