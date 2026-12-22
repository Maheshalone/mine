package com.gravity.browser.omnibox.fusebox

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.ui.theme.InterFontFamily

/**
 * Exact dimension tokens mirroring Chromium's:
 * - `fusebox_horizontal_attachment_item.xml`
 * - `fusebox_horizontal_attachments.xml`
 * - `fusebox_horizontal_scrollable_attachments.xml`
 */
object FuseboxCarouselConstants {
    /** `@dimen/fusebox_carousel_tile_height` */
    val TileHeight: Dp = 82.dp

    /** `@dimen/fusebox_carousel_item_icon_bg_padding` */
    val IconBgPadding: Dp = 16.dp

    /** `@dimen/fusebox_bottom_sheet_attachment_icon_size` */
    val IconSize: Dp = 26.dp

    /** `@dimen/fusebox_carousel_item_text_margin_top` */
    val TextMarginTop: Dp = 8.dp

    /** `@dimen/fusebox_carousel_container_padding_horizontal` */
    val ContainerPaddingHorizontal: Dp = 18.dp

    /** `@dimen/fusebox_carousel_padding_top` */
    val PaddingTop: Dp = 4.dp

    /** `@dimen/fusebox_carousel_padding_bottom` */
    val PaddingBottom: Dp = 10.dp

    /** Horizontal spacing between carousel items. */
    val ItemSpacing: Dp = 10.dp

    /** Fixed tile width used inside `fusebox_horizontal_scrollable_attachments.xml`. */
    val ScrollableItemWidth: Dp = 88.dp

    /** Corner radius mirroring `@drawable/fusebox_horizontal_attachment_background`. */
    val TileCornerRadius: Dp = 22.dp

    /** Width threshold below which the carousel switches to horizontal scrolling. */
    const val SCROLLABLE_MIN_WIDTH_DP = 320f

    /** Maximum item count fitted evenly inside the non-scrolling weighted row. */
    const val MAX_WEIGHTED_ITEMS = 3
}

/** Stable slot IDs matching Chromium's `fusebox_horizontal_attachments*.xml` order. */
enum class FuseboxCarouselSlot {
    ADD_CURRENT_TAB,
    PICK_PICTURE,
    CAMERA,
    PICK_TABS,
    PICK_FILE,
    PICK_DRIVE
}

/** Presentation data for a single carousel attachment tile. */
data class FuseboxCarouselItem(
    val slot: FuseboxCarouselSlot,
    val label: String,
    val testTag: String,
    val onClick: () -> Unit,
    val icon: @Composable () -> Unit
)

/**
 * Pure Kotlin layout decision rules choosing between `fusebox_horizontal_attachments.xml`
 * (weighted equal-width row) and `fusebox_horizontal_scrollable_attachments.xml`
 * (horizontal scrollable carousel), and enforcing Chromium's canonical slot order.
 */
object FuseboxCarouselRules {
    /** Canonical slot order from Chromium's horizontal attachment XML layouts. */
    val CANONICAL_ORDER: List<FuseboxCarouselSlot> = listOf(
        FuseboxCarouselSlot.ADD_CURRENT_TAB,
        FuseboxCarouselSlot.PICK_PICTURE,
        FuseboxCarouselSlot.CAMERA,
        FuseboxCarouselSlot.PICK_TABS,
        FuseboxCarouselSlot.PICK_FILE,
        FuseboxCarouselSlot.PICK_DRIVE
    )

    /** Returns true when `fusebox_horizontal_scrollable_attachments.xml` should be used. */
    fun shouldUseScrollableCarousel(
        visibleItemCount: Int,
        availableWidthDp: Float
    ): Boolean =
        visibleItemCount > FuseboxCarouselConstants.MAX_WEIGHTED_ITEMS ||
            availableWidthDp < FuseboxCarouselConstants.SCROLLABLE_MIN_WIDTH_DP

    /** Filters visible slots and returns them in Chromium's canonical slot order. */
    fun orderSlots(visibleSlots: Set<FuseboxCarouselSlot>): List<FuseboxCarouselSlot> =
        CANONICAL_ORDER.filter { it in visibleSlots }
}

/**
 * Jetpack Compose port of Chromium's `res/layout/fusebox_horizontal_attachment_item.xml`:
 * - `@+id/start_icon_background` (`82.dp` rounded tile with ripple, `16.dp` padding)
 * - `@+id/start_icon` (centered `26.dp` icon)
 * - `@+id/action_text` (`8.dp` top margin, centered, `maxLines = 2`, ellipsis)
 * - (`@+id/end_icon` omitted as always-gone in Chromium's horizontal layout)
 */
@Composable
fun FuseboxHorizontalAttachmentItem(
    label: String,
    tileBackgroundColor: Color,
    textColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(FuseboxCarouselConstants.TileCornerRadius))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick
            )
            .semantics(mergeDescendants = true) {
                contentDescription = label
            }
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // @+id/start_icon_background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(FuseboxCarouselConstants.TileHeight)
                .clip(RoundedCornerShape(FuseboxCarouselConstants.TileCornerRadius))
                .background(tileBackgroundColor)
                .padding(FuseboxCarouselConstants.IconBgPadding)
                .testTag("start_icon_background"),
            contentAlignment = Alignment.Center
        ) {
            // @+id/start_icon
            Box(
                modifier = Modifier
                    .size(FuseboxCarouselConstants.IconSize)
                    .testTag("start_icon"),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
        }

        Spacer(modifier = Modifier.height(FuseboxCarouselConstants.TextMarginTop))

        // @+id/action_text
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("action_text")
        )
        Spacer(modifier = Modifier.height(2.dp))
    }
}

/**
 * Jetpack Compose port of Chromium's `res/layout/fusebox_horizontal_attachments.xml`
 * (weighted non-scrolling horizontal row).
 */
@Composable
fun FuseboxHorizontalAttachments(
    items: List<FuseboxCarouselItem>,
    tileBackgroundColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = FuseboxCarouselConstants.ContainerPaddingHorizontal,
                end = FuseboxCarouselConstants.ContainerPaddingHorizontal,
                top = FuseboxCarouselConstants.PaddingTop,
                bottom = FuseboxCarouselConstants.PaddingBottom
            )
            .testTag("fusebox_horizontal_attachments"),
        horizontalArrangement = Arrangement.spacedBy(FuseboxCarouselConstants.ItemSpacing),
        verticalAlignment = Alignment.Top
    ) {
        items.forEach { item ->
            FuseboxHorizontalAttachmentItem(
                label = item.label,
                tileBackgroundColor = tileBackgroundColor,
                textColor = textColor,
                testTag = item.testTag,
                onClick = item.onClick,
                modifier = Modifier.weight(1f),
                icon = item.icon
            )
        }
    }
}

/**
 * Jetpack Compose port of Chromium's `res/layout/fusebox_horizontal_scrollable_attachments.xml`
 * (horizontally scrollable carousel when > 3 items or narrow viewport width).
 */
@Composable
fun FuseboxHorizontalScrollableAttachments(
    items: List<FuseboxCarouselItem>,
    tileBackgroundColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(
                start = FuseboxCarouselConstants.ContainerPaddingHorizontal,
                end = FuseboxCarouselConstants.ContainerPaddingHorizontal,
                top = FuseboxCarouselConstants.PaddingTop,
                bottom = FuseboxCarouselConstants.PaddingBottom
            )
            .testTag("fusebox_horizontal_scrollable_attachments"),
        horizontalArrangement = Arrangement.spacedBy(FuseboxCarouselConstants.ItemSpacing),
        verticalAlignment = Alignment.Top
    ) {
        items.forEach { item ->
            FuseboxHorizontalAttachmentItem(
                label = item.label,
                tileBackgroundColor = tileBackgroundColor,
                textColor = textColor,
                testTag = item.testTag,
                onClick = item.onClick,
                modifier = Modifier.width(FuseboxCarouselConstants.ScrollableItemWidth),
                icon = item.icon
            )
        }
    }
}

/**
 * Adaptive container that sorts [items] in Chromium's canonical slot order and selects
 * between [FuseboxHorizontalAttachments] (weighted) and [FuseboxHorizontalScrollableAttachments]
 * (scrollable) based on visible count and available width.
 */
@Composable
fun FuseboxHorizontalAttachmentsContainer(
    items: List<FuseboxCarouselItem>,
    tileBackgroundColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val ordered = items.sortedBy { FuseboxCarouselRules.CANONICAL_ORDER.indexOf(it.slot) }
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val useScrollable = FuseboxCarouselRules.shouldUseScrollableCarousel(
            visibleItemCount = ordered.size,
            availableWidthDp = maxWidth.value
        )
        if (useScrollable) {
            FuseboxHorizontalScrollableAttachments(
                items = ordered,
                tileBackgroundColor = tileBackgroundColor,
                textColor = textColor
            )
        } else {
            FuseboxHorizontalAttachments(
                items = ordered,
                tileBackgroundColor = tileBackgroundColor,
                textColor = textColor
            )
        }
    }
}
