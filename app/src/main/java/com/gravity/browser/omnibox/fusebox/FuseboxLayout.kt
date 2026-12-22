package com.gravity.browser.omnibox.fusebox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.R
import com.gravity.browser.ui.theme.BrowserAccentBlue
import com.gravity.browser.ui.theme.InterFontFamily

/**
 * Exact dimension tokens mirroring Chromium's `res/layout/fusebox_layout.xml`
 * and `res/layout/location_bar.xml`.
 */
object FuseboxLayoutConstants {
    /** `location_bar_attachments` horizontal fading edge length (`8dp`). */
    val AttachmentsFadingEdgeLength: Dp = 8.dp
    val AttachmentsPaddingStart: Dp = 16.dp
    val AttachmentsPaddingEnd: Dp = 12.dp
    val AttachmentsPaddingTop: Dp = 8.dp
    val AttachmentsPaddingBottom: Dp = 4.dp
    val AttachmentsItemSpacing: Dp = 8.dp

    /** `@dimen/fusebox_button_size` / `@dimen/min_touch_target_size` */
    val ButtonSize: Dp = 48.dp

    /** `fusebox_request_type` end margin and vertical inset. */
    val RequestTypeEndMargin: Dp = 8.dp
    val RequestTypeVerticalInset: Dp = 6.dp
    val RequestTypeRippleRadius: Dp = 36.dp
    val RequestTypeDrawablePadding: Dp = 8.dp

    /** `navigate_button` end margin (`10dp`). */
    val NavigateButtonEndMargin: Dp = 10.dp

    /** `fusebox_activation_chip` insets (`verticalInset="8dp"`, `horizontalInset="5dp"`). */
    val ActivationChipVerticalInset: Dp = 8.dp
    val ActivationChipHorizontalInset: Dp = 5.dp

    /** `location_bar.xml` `optional_button_location_bar_stub` (`width="52dp"`, `marginEnd="4dp"`). */
    val OptionalButtonStubWidth: Dp = 52.dp
    val OptionalButtonStubEndMargin: Dp = 4.dp
}

/**
 * Pure Kotlin layout visibility rules mirroring `fusebox_layout.xml` and `location_bar.xml`.
 */
object FuseboxLayoutRules {
    /**
     * Resolves whether `location_bar_attachments`, `fusebox_request_type`, and `navigate_button`
     * should be rendered in the active Fusebox row.
     */
    fun shouldShowAttachmentsRow(attachmentCount: Int): Boolean = attachmentCount > 0

    fun shouldShowRequestTypeChip(isModeActive: Boolean): Boolean = isModeActive

    fun shouldShowNavigateButton(hasQueryOrAttachments: Boolean, useNavigateButton: Boolean): Boolean =
        useNavigateButton && hasQueryOrAttachments

    /**
     * Mirrors `location_status.xml`'s `@+id/back_button_barrier`: returns `"omnibox_back_button"`
     * when inflated (phones) or `"parent_start"` when absent (tablets).
     */
    fun resolveBackButtonBarrierTarget(isBackButtonInflated: Boolean): String =
        if (isBackButtonInflated) "omnibox_back_button" else "parent_start"
}

/**
 * Jetpack Compose port of `@+id/location_bar_attachments` (`FuseboxAttachmentRecyclerView`)
 * with real 8.dp horizontal fading edges (`requiresFadingEdge="horizontal"`).
 */
@Composable
fun FuseboxAttachmentsRow(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    if (!visible) return

    val scrollState = rememberScrollState()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val fadePx = FuseboxLayoutConstants.AttachmentsFadingEdgeLength.toPx()
                if (scrollState.value > 0 && fadePx > 0f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.Black),
                            startX = 0f,
                            endX = fadePx
                        ),
                        topLeft = Offset.Zero,
                        size = Size(fadePx, size.height),
                        blendMode = BlendMode.DstIn
                    )
                }
                if (scrollState.value < scrollState.maxValue && fadePx > 0f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Black, Color.Transparent),
                            startX = size.width - fadePx,
                            endX = size.width
                        ),
                        topLeft = Offset(size.width - fadePx, 0f),
                        size = Size(fadePx, size.height),
                        blendMode = BlendMode.DstIn
                    )
                }
            }
            .horizontalScroll(scrollState)
            .padding(
                start = FuseboxLayoutConstants.AttachmentsPaddingStart,
                end = FuseboxLayoutConstants.AttachmentsPaddingEnd,
                top = FuseboxLayoutConstants.AttachmentsPaddingTop,
                bottom = FuseboxLayoutConstants.AttachmentsPaddingBottom
            )
            .testTag("location_bar_attachments"),
        horizontalArrangement = Arrangement.spacedBy(FuseboxLayoutConstants.AttachmentsItemSpacing),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * Jetpack Compose port of `@+id/fusebox_plus_button` (`48.dp` circle, focus ring).
 */
@Composable
fun FuseboxPlusButton(
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "omnibox_add_button"
) {
    val desc = stringResource(R.string.accessibility_omnibox_open_context_popup)
    var isFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(FuseboxLayoutConstants.ButtonSize)
            .clip(CircleShape)
            .onFocusChanged { isFocused = it.isFocused }
            .then(
                if (isFocused) Modifier.border(BorderStroke(2.dp, BrowserAccentBlue), CircleShape)
                else Modifier
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, radius = 20.dp),
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = desc }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * Jetpack Compose port of `@+id/fusebox_request_type` active mode pill (`minHeight = 48.dp`
 * touch target around the visible inset chip, `rippleCornerRadius = 36.dp`, single-line ellipsis).
 */
@Composable
fun FuseboxRequestTypeChip(
    label: String,
    chipBackgroundColor: Color,
    contentColor: Color,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    startIcon: @Composable () -> Unit
) {
    val resetDesc = stringResource(R.string.accessibility_omnibox_reset_mode)

    Box(
        modifier = modifier
            .height(FuseboxLayoutConstants.ButtonSize)
            .padding(end = FuseboxLayoutConstants.RequestTypeEndMargin)
            .clip(RoundedCornerShape(FuseboxLayoutConstants.RequestTypeRippleRadius))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClear
            )
            .semantics(mergeDescendants = true) {
                contentDescription = "$label, $resetDesc"
            }
            .testTag("omnibox_mode_chip"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = chipBackgroundColor,
            shape = RoundedCornerShape(FuseboxLayoutConstants.RequestTypeRippleRadius),
            modifier = Modifier.padding(vertical = FuseboxLayoutConstants.RequestTypeVerticalInset)
        ) {
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                startIcon()
                Spacer(modifier = Modifier.width(FuseboxLayoutConstants.RequestTypeDrawablePadding))
                Text(
                    text = label,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.5.sp,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(FuseboxLayoutConstants.RequestTypeDrawablePadding))
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Jetpack Compose port of `@+id/navigate_button` (`48.dp` accent submit button, focus ring).
 */
@Composable
fun FuseboxNavigateButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = BrowserAccentBlue,
    iconTint: Color = Color.White,
    testTag: String = "fusebox_navigate_button"
) {
    val submitDesc = stringResource(R.string.ntp_compose_submit_button_a11y_label)
    var isFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .padding(end = FuseboxLayoutConstants.NavigateButtonEndMargin)
            .size(FuseboxLayoutConstants.ButtonSize)
            .clip(CircleShape)
            .background(containerColor)
            .onFocusChanged { isFocused = it.isFocused }
            .then(
                if (isFocused) Modifier.border(BorderStroke(2.dp, Color.White), CircleShape)
                else Modifier
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, radius = 24.dp),
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = submitDesc }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
    }
}
