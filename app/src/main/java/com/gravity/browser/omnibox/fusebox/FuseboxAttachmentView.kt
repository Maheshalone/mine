package com.gravity.browser.omnibox.fusebox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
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
 * Exact dimension tokens from Chromium's `res/layout/fusebox_attachment_layout.xml`.
 */
object FuseboxAttachmentConstants {
    /** `@dimen/fusebox_attachment_item_height` (meets 48.dp touch target). */
    val ItemHeight: Dp = 48.dp

    /** `@dimen/fusebox_attachment_visible_height` */
    val VisibleHeight: Dp = 40.dp

    /** `@dimen/fusebox_attachment_close_overhang` */
    val CloseOverhang: Dp = 10.dp

    /** `@dimen/fusebox_attachment_spinner_size` */
    val SpinnerSize: Dp = 20.dp

    /** `@dimen/omnibox_suggestion_24dp_icon_size` */
    val ThumbnailSize: Dp = 24.dp

    /** `@dimen/fusebox_attachment_thumbnail_padding` */
    val ThumbnailPadding: Dp = 8.dp

    /** `@dimen/fusebox_attachment_title_min_width` */
    val TitleMinWidth: Dp = 48.dp

    /** `@dimen/fusebox_attachment_title_max_width` */
    val TitleMaxWidth: Dp = 148.dp

    /** `android:layout_marginEnd="41dp"` on `@+id/attachment_title`. */
    val TitleEndMargin: Dp = 41.dp

    /** `@dimen/fusebox_attachment_remove_width` (meets 48.dp touch target). */
    val RemoveButtonWidth: Dp = 48.dp

    /** `@dimen/fusebox_attachment_close_padding` */
    val ClosePadding: Dp = 12.dp

    /** `@dimen/fusebox_attachment_image_width` (for `fusebox_image_attachment_layout.xml`). */
    val ImageWidth: Dp = 64.dp

    /** Corner radius mirroring `@drawable/inset_navattach_item_background`. */
    val CornerRadius: Dp = 12.dp

    /** Translucent oval backdrop mirroring `@drawable/oval_baseline_translucent_70`. */
    val RemoveBadgeSize: Dp = 24.dp
}

/**
 * Jetpack Compose port of Chromium's `res/layout/fusebox_attachment_layout.xml`
 * (`org.chromium.chrome.browser.omnibox.fusebox.FuseboxAttachmentView`):
 *
 * - `@+id/attachment_background` (`40.dp` visible pill inside `48.dp` item height, `10.dp` end overhang)
 * - `@+id/attachment_spinner` (centered `20.dp` indeterminate progress ring when [isLoading] is true)
 * - `@+id/attachment_thumbnail` (`24.dp` rounded `centerCrop` thumbnail / icon)
 * - `@+id/attachment_title` (`minWidth = 48.dp`, `maxWidth = 148.dp`, `marginEnd = 41.dp`, single-line ellipsis)
 * - `@+id/attachment_remove_button` (`48.dp x 48.dp` end-aligned close button with focus ring)
 */
@Composable
fun FuseboxAttachmentView(
    title: String,
    backgroundColor: Color,
    primaryInk: Color,
    subtleInk: Color,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    spinnerColor: Color = BrowserAccentBlue,
    thumbnail: @Composable () -> Unit
) {
    val removeDesc = stringResource(R.string.acc_remove_attachment)
    var isRemoveFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .height(FuseboxAttachmentConstants.ItemHeight)
            .testTag("fusebox_attachment_view"),
        contentAlignment = Alignment.CenterStart
    ) {
        // @+id/attachment_background (visible height centered inside 48.dp touch target)
        Surface(
            color = backgroundColor,
            shape = RoundedCornerShape(FuseboxAttachmentConstants.CornerRadius),
            modifier = Modifier
                .padding(end = FuseboxAttachmentConstants.CloseOverhang)
                .height(FuseboxAttachmentConstants.VisibleHeight)
                .clip(RoundedCornerShape(FuseboxAttachmentConstants.CornerRadius))
                .testTag("attachment_background")
        ) {
            Box(contentAlignment = Alignment.Center) {
                // Content row (dimmed softly while loading spinner is shown)
                Row(
                    modifier = Modifier
                        .height(FuseboxAttachmentConstants.VisibleHeight)
                        .alpha(if (isLoading) 0.28f else 1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // @+id/attachment_thumbnail
                    Box(
                        modifier = Modifier
                            .padding(
                                start = FuseboxAttachmentConstants.ThumbnailPadding,
                                end = FuseboxAttachmentConstants.ThumbnailPadding
                            )
                            .size(FuseboxAttachmentConstants.ThumbnailSize)
                            .clip(RoundedCornerShape(6.dp))
                            .testTag("attachment_thumbnail"),
                        contentAlignment = Alignment.Center
                    ) {
                        thumbnail()
                    }

                    // @+id/attachment_title
                    Text(
                        text = title,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = primaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(end = FuseboxAttachmentConstants.TitleEndMargin)
                            .widthIn(
                                min = FuseboxAttachmentConstants.TitleMinWidth,
                                max = FuseboxAttachmentConstants.TitleMaxWidth
                            )
                            .testTag("attachment_title")
                    )
                }

                // @+id/attachment_spinner
                if (isLoading) {
                    CircularProgressIndicator(
                        color = spinnerColor,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .size(FuseboxAttachmentConstants.SpinnerSize)
                            .testTag("attachment_spinner")
                    )
                }
            }
        }

        // @+id/attachment_remove_button (48.dp x 48.dp end-aligned close overhang with focus ring)
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(
                    width = FuseboxAttachmentConstants.RemoveButtonWidth,
                    height = FuseboxAttachmentConstants.ItemHeight
                )
                .clip(CircleShape)
                .onFocusChanged { isRemoveFocused = it.isFocused }
                .then(
                    if (isRemoveFocused) {
                        Modifier
                            .padding(6.dp)
                            .border(BorderStroke(2.dp, BrowserAccentBlue), CircleShape)
                    } else {
                        Modifier
                    }
                )
                .background(Color.Transparent)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = false, radius = 18.dp),
                    role = Role.Button,
                    onClick = onRemove
                )
                .semantics { contentDescription = removeDesc }
                .testTag("attachment_remove_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                tint = subtleInk,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Jetpack Compose port of Chromium's `res/layout/fusebox_image_attachment_layout.xml`
 * (`org.chromium.chrome.browser.omnibox.fusebox.FuseboxAttachmentView` for image thumbnails):
 *
 * - `@+id/attachment_background` (`64.dp` wide x `48.dp` item height, `10.dp` end overhang, rounded clip)
 * - `@+id/attachment_spinner` (centered `20.dp` indeterminate progress ring when [isLoading] is true)
 * - `@+id/attachment_thumbnail` (full-bleed `0.dp` width x `40.dp` visible height, `centerCrop`)
 * - `@+id/attachment_remove_button` (`48.dp x 48.dp` end-aligned close button with translucent
 *   oval backdrop mirroring `@drawable/oval_baseline_translucent_70`, focus ring, and
 *   `@string/acc_remove_image_attachment`).
 */
@Composable
fun FuseboxImageAttachmentView(
    backgroundColor: Color,
    removeIconTint: Color,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    spinnerColor: Color = BrowserAccentBlue,
    removeBackdropColor: Color = Color(0xB3FFFFFF),
    thumbnail: @Composable () -> Unit
) {
    val removeDesc = stringResource(R.string.acc_remove_image_attachment)
    var isRemoveFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .height(FuseboxAttachmentConstants.ItemHeight)
            .testTag("fusebox_image_attachment_view"),
        contentAlignment = Alignment.CenterStart
    ) {
        // @+id/attachment_background (64.dp wide x 40.dp visible height inside 48.dp item height)
        Surface(
            color = backgroundColor,
            shape = RoundedCornerShape(FuseboxAttachmentConstants.CornerRadius),
            modifier = Modifier
                .padding(end = FuseboxAttachmentConstants.CloseOverhang)
                .size(
                    width = FuseboxAttachmentConstants.ImageWidth,
                    height = FuseboxAttachmentConstants.VisibleHeight
                )
                .clip(RoundedCornerShape(FuseboxAttachmentConstants.CornerRadius))
                .testTag("attachment_background")
        ) {
            Box(contentAlignment = Alignment.Center) {
                // @+id/attachment_thumbnail (full-bleed centerCrop preview)
                Box(
                    modifier = Modifier
                        .size(
                            width = FuseboxAttachmentConstants.ImageWidth,
                            height = FuseboxAttachmentConstants.VisibleHeight
                        )
                        .alpha(if (isLoading) 0.32f else 1f)
                        .testTag("attachment_thumbnail"),
                    contentAlignment = Alignment.Center
                ) {
                    thumbnail()
                }

                // @+id/attachment_spinner
                if (isLoading) {
                    CircularProgressIndicator(
                        color = spinnerColor,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .size(FuseboxAttachmentConstants.SpinnerSize)
                            .testTag("attachment_spinner")
                    )
                }
            }
        }

        // @+id/attachment_remove_button (48.dp touch target + translucent oval pill badge)
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(
                    width = FuseboxAttachmentConstants.RemoveButtonWidth,
                    height = FuseboxAttachmentConstants.ItemHeight
                )
                .clip(CircleShape)
                .onFocusChanged { isRemoveFocused = it.isFocused }
                .then(
                    if (isRemoveFocused) {
                        Modifier
                            .padding(6.dp)
                            .border(BorderStroke(2.dp, BrowserAccentBlue), CircleShape)
                    } else {
                        Modifier
                    }
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = false, radius = 18.dp),
                    role = Role.Button,
                    onClick = onRemove
                )
                .semantics { contentDescription = removeDesc }
                .testTag("attachment_remove_button"),
            contentAlignment = Alignment.Center
        ) {
            // @drawable/oval_baseline_translucent_70
            Box(
                modifier = Modifier
                    .size(FuseboxAttachmentConstants.RemoveBadgeSize)
                    .clip(CircleShape)
                    .background(removeBackdropColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = removeIconTint,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
