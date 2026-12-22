package com.gravity.browser.omnibox.suggestions.base

import android.view.SoundEffectConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.omnibox.suggestions.action.ActionChipsBinderRow
import com.gravity.browser.ui.theme.BrowserAccentBlue
import com.gravity.browser.ui.theme.InterFontFamily

/** Exact layout tokens mirroring Chromium's `SuggestionLayout` and `BaseSuggestionView`. */
object BaseSuggestionViewConstants {
    val OuterCornerRadius: Dp = 24.dp
    val InnerCornerRadius: Dp = 0.dp
    val MinContentHeight: Dp = 56.dp
    val LargeDecorationSize: Dp = 36.dp
    val StandardDecorationSize: Dp = 28.dp
    val LargeDecorationCornerRadius: Dp = 8.dp
    val ActionButtonSize: Dp = 48.dp
    val EndIconSize: Dp = 24.dp
    val StartPadding: Dp = 14.dp
    val EndPadding: Dp = 4.dp
    val VerticalPadding: Dp = 8.dp
    val DecorationToContentGap: Dp = 10.dp
    val DefaultActionChipLeadIn: Dp = 52.dp
    val ActionChipFadingEdgeLength: Dp = 16.dp
}

/** Action button descriptor mirroring `BaseSuggestionViewProperties.Action`. */
data class BaseSuggestionAction(
    val id: String,
    val accessibilityDescription: String,
    val showOnlyOnFocus: Boolean = false,
    val allowTint: Boolean = true,
    val onClick: () -> Unit,
    val icon: @Composable () -> Unit
)

/** Footer action chip descriptor mirroring `ActionChipProperties`. */
data class BaseSuggestionActionChip(
    val id: String,
    val label: String,
    val onClick: () -> Unit,
    val leadingIcon: (@Composable () -> Unit)? = null
)

/** Theme tokens bound by `BaseSuggestionViewBinder.updateColorScheme()`. */
data class BaseSuggestionColorScheme(
    val backgroundColor: Color,
    val hoverOverlayColor: Color,
    val selectedOverlayColor: Color,
    val primaryIconTint: Color,
    val secondaryIconTint: Color,
    val chipBackgroundColor: Color,
    val chipTextColor: Color,
    val chipBorderColor: Color? = null,
    val focusRingColor: Color = BrowserAccentBlue
)

/**
 * Jetpack Compose port of Chromium's `BaseSuggestionView<T>` + `BaseSuggestionViewBinder<T>`:
 *
 * Implements:
 * - Positional rounding (`TOP`, `MIDDLE`, `BOTTOM`, `SINGLE`) + `RoundSides`
 * - `SUGGESTIONS_POPOVER` overdraw-free transparent idle background mode
 * - `decorationIcon` with `showDecorationIcon`, `useLargeDecorationIcon`, and rounded corner clip
 * - Arbitrary `contentView` slot
 * - Multiple `actionButtons` (`48.dp x 48.dp`), `showOnlyOnFocus`, hover/press keeping parent row hovered,
 *   mouse-down temporary visibility fallback, and `Tab` / `Shift+Tab` selection hairline ring
 * - Optional non-interactive `endIcon` positioned after `actionButtons`
 * - Optional lazy `actionChipsView` footer carousel with `leadInSpacing` and tablet horizontal fading edges
 * - Keyboard navigation via `SimpleSelectionController` (`TraversalMode.SATURATING_WITH_SENTINEL`)
 * - `onActivate(metaState)` (with click sound effect), `onLongClick`, `onTouchDownEvent(eventTimeMs)`,
 *   and `onFocusViaSelection`
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BaseSuggestionView(
    positionalMode: PositionalMode,
    colorScheme: BaseSuggestionColorScheme,
    onActivate: (modifiers: Int) -> Unit,
    modifier: Modifier = Modifier,
    roundSides: RoundSides = RoundSides.TOP_AND_BOTTOM,
    layoutMode: SuggestionFuseboxLayoutMode = SuggestionFuseboxLayoutMode.COMPACT,
    formFactor: DeviceFormFactor = DeviceFormFactor.PHONE,
    showDecorationIcon: Boolean = true,
    useLargeDecorationIcon: Boolean = false,
    useRoundedDecorationCorners: Boolean = false,
    decorationBackgroundColor: Color = Color.Transparent,
    topPadding: Dp = BaseSuggestionViewConstants.VerticalPadding,
    applySideSpacing: Boolean = false,
    sideSpacing: Dp = 0.dp,
    actionChipLeadInSpacing: Dp = BaseSuggestionViewConstants.DefaultActionChipLeadIn,
    actionButtons: List<BaseSuggestionAction> = emptyList(),
    actionChips: List<BaseSuggestionActionChip> = emptyList(),
    endIcon: (@Composable () -> Unit)? = null,
    onFocusViaSelection: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onTouchDownEvent: ((eventTimeMs: Long) -> Unit)? = null,
    testTag: String = "base_suggestion_view",
    decorationIcon: @Composable () -> Unit,
    contentView: @Composable () -> Unit
) {
    val hostView = LocalView.current

    // Hover & focus state mirroring BaseSuggestionView.java
    var isSelected by remember { mutableStateOf(false) }
    var selfMotionHovered by remember { mutableStateOf(false) }
    var anyActionButtonHovered by remember { mutableStateOf(false) }
    var anyActionButtonPressed by remember { mutableStateOf(false) }
    var isMouseDownTempVisible by remember { mutableStateOf(false) }
    var selectedActionButtonIndex by remember { mutableIntStateOf(-1) }
    var lastTouchMetaState by remember { mutableIntStateOf(0) }
    val buttonHoverStates = remember { mutableStateMapOf<String, Boolean>() }
    val buttonPressStates = remember { mutableStateMapOf<String, Boolean>() }

    // SimpleSelectionController with TraversalMode.SATURATING_WITH_SENTINEL
    val selectionController = remember {
        SimpleSelectionController(
            onSelectionChanged = { index, selected ->
                selectedActionButtonIndex = if (selected) index else -1
            },
            initialItemCount = actionButtons.size,
            traversalMode = SuggestionTraversalMode.SATURATING_WITH_SENTINEL
        )
    }
    LaunchedEffect(actionButtons.size) {
        selectionController.setItemCount(actionButtons.size)
    }
    DisposableEffect(Unit) {
        onDispose { selectionController.reset() }
    }

    val effectiveHovered = BaseSuggestionViewBinderRules.computeEffectiveHoverState(
        selfMotionHovered = selfMotionHovered,
        anyActionButtonHovered = anyActionButtonHovered,
        anyActionButtonPressed = anyActionButtonPressed
    )

    val rounding = BaseSuggestionViewBinderRules.computeRoundingEdges(positionalMode, roundSides)
    val shape = RoundedCornerShape(
        topStart = if (rounding.roundTopEdge) BaseSuggestionViewConstants.OuterCornerRadius else BaseSuggestionViewConstants.InnerCornerRadius,
        topEnd = if (rounding.roundTopEdge) BaseSuggestionViewConstants.OuterCornerRadius else BaseSuggestionViewConstants.InnerCornerRadius,
        bottomStart = if (rounding.roundBottomEdge) BaseSuggestionViewConstants.OuterCornerRadius else BaseSuggestionViewConstants.InnerCornerRadius,
        bottomEnd = if (rounding.roundBottomEdge) BaseSuggestionViewConstants.OuterCornerRadius else BaseSuggestionViewConstants.InnerCornerRadius
    )

    val idleBackground = if (BaseSuggestionViewBinderRules.shouldPaintIdleBackground(layoutMode)) {
        colorScheme.backgroundColor
    } else {
        Color.Transparent
    }
    val stateOverlay = when {
        isSelected -> colorScheme.selectedOverlayColor
        effectiveHovered -> colorScheme.hoverOverlayColor
        else -> Color.Transparent
    }

    val fadingEdgesEnabled = BaseSuggestionViewBinderRules.isActionChipsHorizontalFadingEdgeEnabled(formFactor)

    Surface(
        color = idleBackground,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (applySideSpacing) sideSpacing else 0.dp)
            .clip(shape)
            .onFocusChanged { focusState ->
                val wasSelected = isSelected
                isSelected = focusState.isFocused
                if (!isSelected) {
                    selectionController.reset()
                }
                if (!wasSelected && isSelected) {
                    onFocusViaSelection?.invoke()
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> selfMotionHovered = true
                            PointerEventType.Exit -> {
                                selfMotionHovered = false
                                if (BaseSuggestionViewBinderRules.shouldForceClearHoverOnButtonExit(
                                        anyActionButtonHovered = anyActionButtonHovered,
                                        selfMotionHovered = false
                                    )
                                ) {
                                    anyActionButtonHovered = false
                                }
                            }
                            PointerEventType.Press -> {
                                val firstChange = event.changes.firstOrNull()
                                if (firstChange != null) {
                                    onTouchDownEvent?.invoke(firstChange.uptimeMillis)
                                    if (firstChange.type == PointerType.Mouse) {
                                        isMouseDownTempVisible = true
                                    }
                                }
                            }
                            PointerEventType.Release -> {
                                isMouseDownTempVisible = false
                            }
                        }
                    }
                }
            }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val isEnter = keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter
                val isTab = keyEvent.key == Key.Tab
                if (!isEnter && !isTab) return@onPreviewKeyEvent false

                when (
                    val action = BaseSuggestionViewBinderRules.resolveKeyAction(
                        isEnter = isEnter,
                        isTab = isTab,
                        isShiftPressed = keyEvent.isShiftPressed,
                        consumedByActionChips = false,
                        selectionController = selectionController
                    )
                ) {
                    is SuggestionKeyAction.ClickActionButton -> {
                        actionButtons.getOrNull(action.index)?.onClick?.invoke()
                        hostView.playSoundEffect(SoundEffectConstants.CLICK)
                        true
                    }
                    SuggestionKeyAction.ActivateSuggestion -> {
                        onActivate(0)
                        hostView.playSoundEffect(SoundEffectConstants.CLICK)
                        true
                    }
                    SuggestionKeyAction.ActionButtonSelectionChanged,
                    SuggestionKeyAction.ConsumedByActionChips -> true
                    SuggestionKeyAction.Unhandled -> false
                }
            }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = {
                    val modifiers = lastTouchMetaState
                    lastTouchMetaState = 0
                    hostView.playSoundEffect(SoundEffectConstants.CLICK)
                    onActivate(modifiers)
                },
                onLongClick = onLongClick
            )
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(stateOverlay)
        ) {
            val rowStartPadding = if (showDecorationIcon && useLargeDecorationIcon) {
                10.dp
            } else {
                BaseSuggestionViewConstants.StartPadding
            }
            val decorationGap = if (useLargeDecorationIcon) {
                6.dp
            } else {
                BaseSuggestionViewConstants.DecorationToContentGap
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BaseSuggestionViewConstants.MinContentHeight)
                    .padding(
                        start = rowStartPadding,
                        end = BaseSuggestionViewConstants.EndPadding,
                        top = topPadding,
                        bottom = BaseSuggestionViewConstants.VerticalPadding
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // decorationIcon (SuggestionViewType.DECORATION)
                if (showDecorationIcon) {
                    val boxSize = if (useLargeDecorationIcon) {
                        BaseSuggestionViewConstants.LargeDecorationSize
                    } else {
                        BaseSuggestionViewConstants.StandardDecorationSize
                    }
                    val iconShape = if (useRoundedDecorationCorners) {
                        RoundedCornerShape(BaseSuggestionViewConstants.LargeDecorationCornerRadius)
                    } else {
                        RoundedCornerShape(0.dp)
                    }
                    Box(
                        modifier = Modifier
                            .size(boxSize)
                            .clip(iconShape)
                            .background(decorationBackgroundColor)
                            .testTag("suggestion_decoration_icon"),
                        contentAlignment = Alignment.Center
                    ) {
                        decorationIcon()
                    }
                    Spacer(modifier = Modifier.width(decorationGap))
                }

                // contentView (SuggestionViewType.CONTENT)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("suggestion_content_view")
                ) {
                    contentView()
                }

                // actionButtons (SuggestionViewType.ACTION_BUTTON)
                actionButtons.forEachIndexed { index, action ->
                    val buttonInteraction = remember(action.id) { MutableInteractionSource() }
                    val isButtonHovered by buttonInteraction.collectIsHoveredAsState()
                    val isButtonPressed by buttonInteraction.collectIsPressedAsState()

                    LaunchedEffect(isButtonHovered) {
                        buttonHoverStates[action.id] = isButtonHovered
                        anyActionButtonHovered = buttonHoverStates.values.any { it }
                    }
                    LaunchedEffect(isButtonPressed) {
                        buttonPressStates[action.id] = isButtonPressed
                        anyActionButtonPressed = buttonPressStates.values.any { it }
                    }

                    val visible = BaseSuggestionViewBinderRules.shouldShowActionButton(
                        showOnlyOnFocus = action.showOnlyOnFocus,
                        isParentSelected = isSelected,
                        isParentHovered = effectiveHovered,
                        isMouseDownTempVisible = isMouseDownTempVisible
                    )
                    if (visible) {
                        val isActionSelected = selectedActionButtonIndex == index
                        Box(
                            modifier = Modifier
                                .size(BaseSuggestionViewConstants.ActionButtonSize)
                                .clip(CircleShape)
                                .hoverable(buttonInteraction)
                                .then(
                                    if (isActionSelected) {
                                        Modifier
                                            .padding(4.dp)
                                            .border(BorderStroke(2.dp, colorScheme.focusRingColor), CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(
                                    interactionSource = buttonInteraction,
                                    indication = ripple(bounded = false, radius = 20.dp),
                                    role = Role.Button,
                                    onClick = {
                                        hostView.playSoundEffect(SoundEffectConstants.CLICK)
                                        action.onClick()
                                    }
                                )
                                .semantics {
                                    contentDescription = action.accessibilityDescription
                                }
                                .testTag("suggestion_action_button_$index"),
                            contentAlignment = Alignment.Center
                        ) {
                            action.icon()
                        }
                    }
                }

                // Optional non-interactive endIcon placed after actionButtons
                if (endIcon != null) {
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(BaseSuggestionViewConstants.EndIconSize)
                            .testTag("suggestion_end_icon"),
                        contentAlignment = Alignment.Center
                    ) {
                        endIcon()
                    }
                }
            }

            // ActionChipsBinder outlined Material 3 action chips footer row
            if (actionChips.isNotEmpty()) {
                ActionChipsBinderRow(
                    actionChips = actionChips,
                    chipBackgroundColor = colorScheme.chipBackgroundColor,
                    chipTextColor = colorScheme.chipTextColor,
                    chipBorderColor = colorScheme.chipBorderColor,
                    leadInSpacing = actionChipLeadInSpacing,
                    fadingEdgesEnabled = fadingEdgesEnabled
                )
            }
        }
    }
}
