package com.gravity.browser.omnibox.suggestions.base

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BaseSuggestionViewRulesTest {

    @Test
    fun simpleSelectionController_traversesWithSentinelAndResetsCleanly() {
        val events = mutableListOf<Pair<Int, Boolean>>()
        val controller = SimpleSelectionController(
            onSelectionChanged = { idx, selected -> events.add(idx to selected) },
            initialItemCount = 2
        )

        assertTrue(controller.isParkedAtSentinel())
        assertNull(controller.getPosition())

        // Forward: sentinel -> 0 -> 1 -> sentinel
        assertTrue(controller.selectNextItem())
        assertEquals(0, controller.getPosition())
        assertTrue(controller.selectNextItem())
        assertEquals(1, controller.getPosition())
        assertFalse(controller.selectNextItem())
        assertTrue(controller.isParkedAtSentinel())

        // Backward: sentinel -> 1 -> 0 -> sentinel
        assertTrue(controller.selectPreviousItem())
        assertEquals(1, controller.getPosition())
        assertTrue(controller.selectPreviousItem())
        assertEquals(0, controller.getPosition())
        assertFalse(controller.selectPreviousItem())
        assertTrue(controller.isParkedAtSentinel())

        // Shrink item count while selected -> clears selection
        assertTrue(controller.selectNextItem())
        assertEquals(0, controller.getPosition())
        assertTrue(controller.selectNextItem())
        assertEquals(1, controller.getPosition())
        controller.setItemCount(1)
        assertTrue(controller.isParkedAtSentinel())

        // Reset parks cleanly
        assertTrue(controller.selectNextItem())
        assertEquals(0, controller.getPosition())
        controller.reset()
        assertTrue(controller.isParkedAtSentinel())
        assertTrue(events.contains(0 to true))
        assertTrue(events.contains(1 to false))
    }

    @Test
    fun positionalModeAndRoundingEdges_matchBaseSuggestionViewBinder() {
        assertEquals(PositionalMode.SINGLE, BaseSuggestionViewBinderRules.computePositionalMode(0, 1))
        assertEquals(PositionalMode.TOP, BaseSuggestionViewBinderRules.computePositionalMode(0, 3))
        assertEquals(PositionalMode.MIDDLE, BaseSuggestionViewBinderRules.computePositionalMode(1, 3))
        assertEquals(PositionalMode.BOTTOM, BaseSuggestionViewBinderRules.computePositionalMode(2, 3))

        assertEquals(
            SuggestionRoundingEdges(roundTopEdge = true, roundBottomEdge = true),
            BaseSuggestionViewBinderRules.computeRoundingEdges(PositionalMode.SINGLE, RoundSides.TOP_AND_BOTTOM)
        )
        assertEquals(
            SuggestionRoundingEdges(roundTopEdge = true, roundBottomEdge = false),
            BaseSuggestionViewBinderRules.computeRoundingEdges(PositionalMode.TOP, RoundSides.TOP_AND_BOTTOM)
        )
        assertEquals(
            SuggestionRoundingEdges(roundTopEdge = false, roundBottomEdge = false),
            BaseSuggestionViewBinderRules.computeRoundingEdges(PositionalMode.MIDDLE, RoundSides.TOP_AND_BOTTOM)
        )
        assertEquals(
            SuggestionRoundingEdges(roundTopEdge = false, roundBottomEdge = true),
            BaseSuggestionViewBinderRules.computeRoundingEdges(PositionalMode.BOTTOM, RoundSides.TOP_AND_BOTTOM)
        )
        assertEquals(
            SuggestionRoundingEdges(roundTopEdge = false, roundBottomEdge = true),
            BaseSuggestionViewBinderRules.computeRoundingEdges(PositionalMode.SINGLE, RoundSides.BOTTOM_ONLY)
        )
        assertEquals(
            SuggestionRoundingEdges(roundTopEdge = false, roundBottomEdge = false),
            BaseSuggestionViewBinderRules.computeRoundingEdges(PositionalMode.TOP, RoundSides.BOTTOM_ONLY)
        )
        assertEquals(
            SuggestionRoundingEdges(roundTopEdge = false, roundBottomEdge = false),
            BaseSuggestionViewBinderRules.computeRoundingEdges(PositionalMode.SINGLE, RoundSides.NONE)
        )
    }

    @Test
    fun hoverAndActionButtonVisibility_keepParentHoveredAndAllowMouseFallback() {
        assertFalse(BaseSuggestionViewBinderRules.computeEffectiveHoverState(false, false, false))
        assertTrue(BaseSuggestionViewBinderRules.computeEffectiveHoverState(true, false, false))
        assertTrue(BaseSuggestionViewBinderRules.computeEffectiveHoverState(false, true, false))
        assertTrue(BaseSuggestionViewBinderRules.computeEffectiveHoverState(false, false, true))

        assertTrue(BaseSuggestionViewBinderRules.shouldForceClearHoverOnButtonExit(false, false))
        assertFalse(BaseSuggestionViewBinderRules.shouldForceClearHoverOnButtonExit(true, false))
        assertFalse(BaseSuggestionViewBinderRules.shouldForceClearHoverOnButtonExit(false, true))

        assertTrue(BaseSuggestionViewBinderRules.shouldShowActionButton(false, false, false, false))
        assertFalse(BaseSuggestionViewBinderRules.shouldShowActionButton(true, false, false, false))
        assertTrue(BaseSuggestionViewBinderRules.shouldShowActionButton(true, true, false, false))
        assertTrue(BaseSuggestionViewBinderRules.shouldShowActionButton(true, false, true, false))
        assertTrue(BaseSuggestionViewBinderRules.shouldShowActionButton(true, false, false, true))
    }

    @Test
    fun binderThemePopoverFadingAndIconScalingRules_matchChromium() {
        assertFalse(BaseSuggestionViewBinderRules.shouldPaintIdleBackground(SuggestionFuseboxLayoutMode.SUGGESTIONS_POPOVER))
        assertTrue(BaseSuggestionViewBinderRules.shouldPaintIdleBackground(SuggestionFuseboxLayoutMode.COMPACT))

        assertTrue(BaseSuggestionViewBinderRules.isActionChipsHorizontalFadingEdgeEnabled(DeviceFormFactor.TABLET))
        assertFalse(BaseSuggestionViewBinderRules.isActionChipsHorizontalFadingEdgeEnabled(DeviceFormFactor.PHONE))

        val cached = CachedSuggestionThemeState(colorSchemeId = 1, isNightMode = false)
        assertTrue(BaseSuggestionViewBinderRules.shouldResetCachedDrawableState(null, 1, false))
        assertFalse(BaseSuggestionViewBinderRules.shouldResetCachedDrawableState(cached, 1, false))
        assertTrue(BaseSuggestionViewBinderRules.shouldResetCachedDrawableState(cached, 2, false))
        assertTrue(BaseSuggestionViewBinderRules.shouldResetCachedDrawableState(cached, 1, true))

        assertEquals(20 to 40, BaseSuggestionViewBinderRules.computeScaledIconBounds(50, 100, 40))
        assertEquals(40 to 20, BaseSuggestionViewBinderRules.computeScaledIconBounds(100, 50, 40))
        assertEquals(40 to 40, BaseSuggestionViewBinderRules.computeScaledIconBounds(64, 64, 40))
        assertEquals(40 to 40, BaseSuggestionViewBinderRules.computeScaledIconBounds(0, 0, 40))
    }

    @Test
    fun resolveKeyAction_prioritizesChipsThenActionButtonsThenActivate() {
        val controller = SimpleSelectionController(onSelectionChanged = { _, _ -> }, initialItemCount = 2)

        assertEquals(
            SuggestionKeyAction.ConsumedByActionChips,
            BaseSuggestionViewBinderRules.resolveKeyAction(
                isEnter = true,
                isTab = false,
                isShiftPressed = false,
                consumedByActionChips = true,
                selectionController = controller
            )
        )
        assertEquals(
            SuggestionKeyAction.ActivateSuggestion,
            BaseSuggestionViewBinderRules.resolveKeyAction(
                isEnter = true,
                isTab = false,
                isShiftPressed = false,
                consumedByActionChips = false,
                selectionController = controller
            )
        )
        assertEquals(
            SuggestionKeyAction.ActionButtonSelectionChanged,
            BaseSuggestionViewBinderRules.resolveKeyAction(
                isEnter = false,
                isTab = true,
                isShiftPressed = false,
                consumedByActionChips = false,
                selectionController = controller
            )
        )
        assertEquals(
            SuggestionKeyAction.ClickActionButton(0),
            BaseSuggestionViewBinderRules.resolveKeyAction(
                isEnter = true,
                isTab = false,
                isShiftPressed = false,
                consumedByActionChips = false,
                selectionController = controller
            )
        )
        // Advance to button 1, then Shift+Tab back to 0
        assertEquals(
            SuggestionKeyAction.ActionButtonSelectionChanged,
            BaseSuggestionViewBinderRules.resolveKeyAction(false, true, false, false, controller)
        )
        assertEquals(1, controller.getPosition())
        assertEquals(
            SuggestionKeyAction.ActionButtonSelectionChanged,
            BaseSuggestionViewBinderRules.resolveKeyAction(false, true, true, false, controller)
        )
        assertEquals(0, controller.getPosition())
        // Shift+Tab past button 0 exits to sentinel (Unhandled)
        assertEquals(
            SuggestionKeyAction.Unhandled,
            BaseSuggestionViewBinderRules.resolveKeyAction(false, true, true, false, controller)
        )
    }
}
