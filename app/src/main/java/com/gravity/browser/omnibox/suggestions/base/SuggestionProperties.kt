package com.gravity.browser.omnibox.suggestions.base

import kotlin.math.min

/**
 * Pure Kotlin ports of Chromium's `SuggestionCommonProperties`, `BaseSuggestionViewProperties`,
 * `SimpleSelectionController`, and `BaseSuggestionViewBinder` decision logic.
 */
enum class PositionalMode {
    TOP,
    MIDDLE,
    BOTTOM,
    SINGLE
}

enum class RoundSides {
    NONE,
    TOP_AND_BOTTOM,
    BOTTOM_ONLY
}

enum class DeviceFormFactor {
    PHONE,
    TABLET
}

enum class SuggestionFuseboxLayoutMode {
    /** Overdraw-free mode where idle suggestion background is transparent. */
    SUGGESTIONS_POPOVER,
    /** Standard card/dropdown mode with painted surface background. */
    COMPACT
}

enum class SuggestionTraversalMode {
    /** Stops at the sentinel (unselected) position after traversing all items. */
    SATURATING_WITH_SENTINEL
}

/**
 * Port of Chromium's `org.chromium.chrome.browser.omnibox.suggestions.SimpleSelectionController`
 * using `TraversalMode.SATURATING_WITH_SENTINEL`.
 *
 * When parked at the sentinel (`selectedPosition == null`), the suggestion container itself
 * is focused. Pressing `Tab` steps into action button `0..itemCount-1`, and pressing past
 * either boundary returns to the sentinel (returning `false` so the caller may chain focus
 * to Action Chips or the next view).
 */
class SimpleSelectionController(
    private val onSelectionChanged: (index: Int, isSelected: Boolean) -> Unit,
    initialItemCount: Int = 0,
    val traversalMode: SuggestionTraversalMode = SuggestionTraversalMode.SATURATING_WITH_SENTINEL
) {
    private var itemCount: Int = initialItemCount.coerceAtLeast(0)
    private var currentPosition: Int? = null

    /** Returns the currently selected index, or `null` when parked at sentinel. */
    fun getPosition(): Int? = currentPosition

    /** Returns true when no child action button is selected. */
    fun isParkedAtSentinel(): Boolean = currentPosition == null

    /** Updates the number of selectable items; clears selection if out of range. */
    fun setItemCount(count: Int) {
        val safeCount = count.coerceAtLeast(0)
        val prev = currentPosition
        itemCount = safeCount
        if (prev != null && prev >= safeCount) {
            onSelectionChanged(prev, false)
            currentPosition = null
        }
    }

    /** Clears selection and parks back at sentinel. */
    fun reset() {
        val prev = currentPosition ?: return
        currentPosition = null
        onSelectionChanged(prev, false)
    }

    /**
     * Advances selection forward (`sentinel -> 0 -> 1 -> ... -> itemCount-1 -> sentinel`).
     * Returns `true` if a valid item is now selected, `false` when exiting at sentinel.
     */
    fun selectNextItem(): Boolean {
        if (itemCount <= 0) return false
        val prev = currentPosition
        val next = if (prev == null) 0 else prev + 1
        if (prev != null) {
            onSelectionChanged(prev, false)
        }
        return if (next < itemCount) {
            currentPosition = next
            onSelectionChanged(next, true)
            true
        } else {
            currentPosition = null
            false
        }
    }

    /**
     * Moves selection backward (`sentinel -> itemCount-1 -> ... -> 0 -> sentinel`).
     * Returns `true` if a valid item is now selected, `false` when exiting at sentinel.
     */
    fun selectPreviousItem(): Boolean {
        if (itemCount <= 0) return false
        val prev = currentPosition
        val next = if (prev == null) itemCount - 1 else prev - 1
        if (prev != null) {
            onSelectionChanged(prev, false)
        }
        return if (next >= 0) {
            currentPosition = next
            onSelectionChanged(next, true)
            true
        } else {
            currentPosition = null
            false
        }
    }
}

/** Rounding edges computed by `BaseSuggestionViewBinder.updateRounding()`. */
data class SuggestionRoundingEdges(
    val roundTopEdge: Boolean,
    val roundBottomEdge: Boolean
)

/** Action outcome returned by `BaseSuggestionViewBinderRules.resolveKeyAction()`. */
sealed class SuggestionKeyAction {
    data object Unhandled : SuggestionKeyAction()
    data object ConsumedByActionChips : SuggestionKeyAction()
    data object ActivateSuggestion : SuggestionKeyAction()
    data class ClickActionButton(val index: Int) : SuggestionKeyAction()
    data object ActionButtonSelectionChanged : SuggestionKeyAction()
}

/** Cached theme fingerprint matching `BaseSuggestionViewBinder.maybeResetCachedFocusableDrawableState()`. */
data class CachedSuggestionThemeState(
    val colorSchemeId: Int,
    val isNightMode: Boolean
)

/**
 * Pure Kotlin parity rules matching `BaseSuggestionView.java` and `BaseSuggestionViewBinder.java`.
 */
object BaseSuggestionViewBinderRules {

    /** Computes `PositionalMode` from list position and total count. */
    fun computePositionalMode(index: Int, totalCount: Int): PositionalMode = when {
        totalCount <= 1 -> PositionalMode.SINGLE
        index <= 0 -> PositionalMode.TOP
        index >= totalCount - 1 -> PositionalMode.BOTTOM
        else -> PositionalMode.MIDDLE
    }

    /**
     * Exact port of `BaseSuggestionViewBinder.updateRounding(model, view)`.
     */
    fun computeRoundingEdges(
        positionalMode: PositionalMode,
        roundSides: RoundSides
    ): SuggestionRoundingEdges {
        val roundTopEdge = (roundSides == RoundSides.TOP_AND_BOTTOM) &&
            (positionalMode == PositionalMode.TOP || positionalMode == PositionalMode.SINGLE)
        val roundBottomEdge = (roundSides == RoundSides.TOP_AND_BOTTOM || roundSides == RoundSides.BOTTOM_ONLY) &&
            (positionalMode == PositionalMode.BOTTOM || positionalMode == PositionalMode.SINGLE)
        return SuggestionRoundingEdges(
            roundTopEdge = roundTopEdge,
            roundBottomEdge = roundBottomEdge
        )
    }

    /**
     * Exact port of `BaseSuggestionView.setHovered()`: keeps the parent suggestion row
     * rendered as hovered while any child action button is hovered or pressed.
     */
    fun computeEffectiveHoverState(
        selfMotionHovered: Boolean,
        anyActionButtonHovered: Boolean,
        anyActionButtonPressed: Boolean
    ): Boolean = selfMotionHovered || anyActionButtonHovered || anyActionButtonPressed

    /**
     * Exact port of `BaseSuggestionView.onHoverEvent()` + `ActionButtonView` hover-exit reset:
     * clears parent hovered visual only when neither any action button nor the row itself is hovered.
     */
    fun shouldForceClearHoverOnButtonExit(
        anyActionButtonHovered: Boolean,
        selfMotionHovered: Boolean
    ): Boolean = !anyActionButtonHovered && !selfMotionHovered

    /**
     * Exact port of `ActionButtonView.enableShowOnlyOnFocus()` + `BaseSuggestionView.dispatchTouchEvent()`
     * mouse-down temporary visibility rule.
     */
    fun shouldShowActionButton(
        showOnlyOnFocus: Boolean,
        isParentSelected: Boolean,
        isParentHovered: Boolean,
        isMouseDownTempVisible: Boolean
    ): Boolean {
        if (!showOnlyOnFocus) return true
        return isParentSelected || isParentHovered || isMouseDownTempVisible
    }

    /**
     * Exact port of `BaseSuggestionViewBinder.applySelectableBackground()`:
     * skips painting idle suggestion background in `SUGGESTIONS_POPOVER` mode to avoid overdraw.
     */
    fun shouldPaintIdleBackground(layoutMode: SuggestionFuseboxLayoutMode): Boolean =
        layoutMode != SuggestionFuseboxLayoutMode.SUGGESTIONS_POPOVER

    /**
     * Exact port of `BaseSuggestionViewBinder.bind()` device form-factor rule:
     * horizontal fading edges are enabled on `TABLET` form factors.
     */
    fun isActionChipsHorizontalFadingEdgeEnabled(formFactor: DeviceFormFactor): Boolean =
        formFactor == DeviceFormFactor.TABLET

    /**
     * Exact port of `BaseSuggestionViewBinder.maybeResetCachedFocusableDrawableState()`.
     */
    fun shouldResetCachedDrawableState(
        cached: CachedSuggestionThemeState?,
        currentColorSchemeId: Int,
        currentNightMode: Boolean
    ): Boolean = cached == null ||
        cached.colorSchemeId != currentColorSchemeId ||
        cached.isNightMode != currentNightMode

    /**
     * Exact port of `BaseSuggestionViewBinder.updateSuggestionIcon()` aspect-ratio sizing:
     * tall icons constrain height to `edgeSize`, wide/square icons constrain width to `edgeSize`.
     */
    fun computeScaledIconBounds(
        intrinsicWidth: Int,
        intrinsicHeight: Int,
        edgeSizePx: Int
    ): Pair<Int, Int> {
        val safeEdge = edgeSizePx.coerceAtLeast(0)
        if (intrinsicWidth <= 0 || intrinsicHeight <= 0) return safeEdge to safeEdge
        return if (intrinsicHeight > intrinsicWidth) {
            val scaledW = min(safeEdge, (intrinsicWidth.toFloat() / intrinsicHeight * safeEdge).toInt())
            scaledW.coerceAtLeast(1) to safeEdge
        } else {
            val scaledH = min(safeEdge, (intrinsicHeight.toFloat() / intrinsicWidth * safeEdge).toInt())
            safeEdge to scaledH.coerceAtLeast(1)
        }
    }

    /**
     * Exact port of `BaseSuggestionView.onKeyDown()`:
     * 1. Action chips get first chance to consume navigation keys.
     * 2. Enter clicks the selected action button (if not at sentinel) or activates the suggestion.
     * 3. Tab / Shift+Tab traverses action buttons via [selectionController].
     */
    fun resolveKeyAction(
        isEnter: Boolean,
        isTab: Boolean,
        isShiftPressed: Boolean,
        consumedByActionChips: Boolean,
        selectionController: SimpleSelectionController
    ): SuggestionKeyAction {
        if (consumedByActionChips) return SuggestionKeyAction.ConsumedByActionChips
        if (isEnter) {
            val selectedPos = selectionController.getPosition()
            return if (selectedPos != null) {
                SuggestionKeyAction.ClickActionButton(selectedPos)
            } else {
                SuggestionKeyAction.ActivateSuggestion
            }
        }
        if (isTab) {
            val handled = if (!isShiftPressed) {
                selectionController.selectNextItem()
            } else {
                selectionController.selectPreviousItem()
            }
            if (handled) return SuggestionKeyAction.ActionButtonSelectionChanged
        }
        return SuggestionKeyAction.Unhandled
    }
}
