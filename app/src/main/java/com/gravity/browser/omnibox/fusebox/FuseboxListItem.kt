package com.gravity.browser.omnibox.fusebox

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.ui.theme.InterFontFamily

/**
 * Exact dimension tokens mirroring Chromium's `res/layout/fusebox_list_item.xml`.
 */
object FuseboxListItemConstants {
    /** `@dimen/fusebox_popup_item_icon_size` */
    val IconSize: Dp = 24.dp

    /** `@dimen/fusebox_popup_item_spacing` */
    val ItemSpacing: Dp = 16.dp

    /** Minimum interactive height for `@style/Fusebox.PopupMenu.Item`. */
    val MinHeight: Dp = 56.dp

    val HorizontalPadding: Dp = 22.dp
    val VerticalPadding: Dp = 12.dp
}

/**
 * Jetpack Compose port of Chromium's `res/layout/fusebox_list_item.xml`:
 * - `@+id/start_icon` (`24.dp`, `marginEnd = 16.dp`)
 * - `@+id/action_text` (`maxLines = 2`, `TextOverflow.Ellipsis`, `viewStart`)
 * - `@+id/action_subtext` (hidden when null or blank)
 * - `@+id/end_icon` (optional trailing `24.dp`, `marginStart = 16.dp`)
 */
@Composable
fun FuseboxListItem(
    text: String,
    textColor: Color,
    subtextColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtext: String? = null,
    testTag: String = "fusebox_list_item",
    startIcon: @Composable () -> Unit,
    endIcon: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = FuseboxListItemConstants.MinHeight)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick
            )
            .padding(
                horizontal = FuseboxListItemConstants.HorizontalPadding,
                vertical = FuseboxListItemConstants.VerticalPadding
            )
            .semantics(mergeDescendants = true) {}
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // @+id/start_icon
        Box(
            modifier = Modifier
                .size(FuseboxListItemConstants.IconSize)
                .testTag("start_icon"),
            contentAlignment = Alignment.Center
        ) {
            startIcon()
        }

        Spacer(modifier = Modifier.width(FuseboxListItemConstants.ItemSpacing))

        Column(modifier = Modifier.weight(1f)) {
            // @+id/action_text
            Text(
                text = text,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.5.sp,
                color = textColor,
                textAlign = TextAlign.Start,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("action_text")
            )
            // @+id/action_subtext
            if (!subtext.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtext,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.5.sp,
                    color = subtextColor,
                    textAlign = TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("action_subtext")
                )
            }
        }

        // @+id/end_icon
        if (endIcon != null) {
            Spacer(modifier = Modifier.width(FuseboxListItemConstants.ItemSpacing))
            Box(
                modifier = Modifier
                    .size(FuseboxListItemConstants.IconSize)
                    .testTag("end_icon"),
                contentAlignment = Alignment.Center
            ) {
                endIcon()
            }
        }
    }
}
