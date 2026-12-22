package com.gravity.browser.omnibox.suggestions.action

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.omnibox.suggestions.base.BaseSuggestionActionChip
import com.gravity.browser.omnibox.suggestions.base.BaseSuggestionViewConstants
import com.gravity.browser.ui.theme.InterFontFamily

/**
 * Exact Material 3 outlined action chip tokens mirroring Chromium's
 * `ActionChipsBinder.java` and `omnibox_action_chip.xml` (seen on the "Reviews" button in Screenshot 2).
 */
object ActionChipsTokens {
    /** Rounded rectangle corner radius (`@dimen/omnibox_action_chip_corner_radius`). */
    val CornerRadius: Dp = 8.dp

    /** 1dp `colorOutline` border (`#747775` light / `#8E918F` dark). */
    val BorderWidth: Dp = 1.dp

    /** Visual height of the outlined chip box. */
    val ChipVisualHeight: Dp = 36.dp

    /** Horizontal padding inside the chip. */
    val HorizontalPadding: Dp = 12.dp

    /** Leading icon size (`18dp`). */
    val IconSize: Dp = 18.dp

    /** Gap between leading icon and chip label. */
    val IconToLabelGap: Dp = 8.dp

    /** Gap between consecutive action chips. */
    val ChipSpacing: Dp = 8.dp
}

/**
 * Jetpack Compose port of Chromium's `org.chromium.chrome.browser.omnibox.suggestions.action.ActionChipsBinder`.
 *
 * Renders the horizontal scrollable row of Material 3 outlined action chips below a suggestion row
 * (e.g., `[💬 Reviews]`), with `colorOutline` (`#747775`) border, `8dp` corners, `48dp` accessible
 * touch targets, and tablet horizontal fading edges.
 */
@Composable
fun ActionChipsBinderRow(
    actionChips: List<BaseSuggestionActionChip>,
    chipBackgroundColor: Color,
    chipTextColor: Color,
    chipBorderColor: Color?,
    leadInSpacing: Dp,
    fadingEdgesEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (actionChips.isEmpty()) return

    val chipScroll = rememberScrollState()
    val chipShape = RoundedCornerShape(ActionChipsTokens.CornerRadius)
    val chipBorder = chipBorderColor?.let { BorderStroke(ActionChipsTokens.BorderWidth, it) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .graphicsLayer(
                compositingStrategy = if (fadingEdgesEnabled) {
                    CompositingStrategy.Offscreen
                } else {
                    CompositingStrategy.Auto
                }
            )
            .drawWithContent {
                drawContent()
                if (fadingEdgesEnabled) {
                    val fadePx = BaseSuggestionViewConstants.ActionChipFadingEdgeLength.toPx()
                    if (chipScroll.value > 0 && fadePx > 0f) {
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
                    if (chipScroll.value < chipScroll.maxValue && fadePx > 0f) {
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
            }
            .horizontalScroll(chipScroll)
            .padding(start = leadInSpacing, end = 16.dp)
            .testTag("suggestion_action_chips_view"),
        horizontalArrangement = Arrangement.spacedBy(ActionChipsTokens.ChipSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        actionChips.forEach { chip ->
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(chipShape)
                    .clickable(
                        role = Role.Button,
                        onClick = chip.onClick
                    )
                    .testTag("suggestion_action_chip_${chip.id}"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = chipBackgroundColor,
                    shape = chipShape,
                    border = chipBorder,
                    modifier = Modifier.height(ActionChipsTokens.ChipVisualHeight)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = ActionChipsTokens.HorizontalPadding),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (chip.leadingIcon != null) {
                            chip.leadingIcon.invoke()
                            Spacer(modifier = Modifier.width(ActionChipsTokens.IconToLabelGap))
                        }
                        Text(
                            text = chip.label,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = chipTextColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/** Standard Chromium "Reviews" action chip icon matching Screenshot 2. */
@Composable
fun ReviewsActionChipIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = Icons.Rounded.RateReview,
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(ActionChipsTokens.IconSize)
    )
}
