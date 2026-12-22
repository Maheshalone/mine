package com.gravity.browser.omnibox

import android.view.accessibility.AccessibilityEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutocompleteEditTextRulesTest {

    @Test
    fun isKeystrokePaste_matchesChromiumHeuristic() {
        assertTrue(
            AutocompleteEditTextRules.isKeystrokePaste(
                start = 0,
                lengthBefore = 0,
                lengthAfter = 12,
                onSanitizing = false,
                ignoreTextChangesForAutocomplete = false
            )
        )
        // Single character typing is not paste
        assertFalse(
            AutocompleteEditTextRules.isKeystrokePaste(
                start = 0,
                lengthBefore = 0,
                lengthAfter = 1,
                onSanitizing = false,
                ignoreTextChangesForAutocomplete = false
            )
        )
        // Non-zero insertion start is not treated as whole-buffer IME paste
        assertFalse(
            AutocompleteEditTextRules.isKeystrokePaste(
                start = 3,
                lengthBefore = 0,
                lengthAfter = 10,
                onSanitizing = false,
                ignoreTextChangesForAutocomplete = false
            )
        )
        // Suppressed during sanitization or ignored autocomplete changes
        assertFalse(
            AutocompleteEditTextRules.isKeystrokePaste(
                start = 0,
                lengthBefore = 0,
                lengthAfter = 10,
                onSanitizing = true,
                ignoreTextChangesForAutocomplete = false
            )
        )
        assertFalse(
            AutocompleteEditTextRules.isKeystrokePaste(
                start = 0,
                lengthBefore = 0,
                lengthAfter = 10,
                onSanitizing = false,
                ignoreTextChangesForAutocomplete = true
            )
        )
    }

    @Test
    fun shouldIgnoreAccessibilityEvent_suppressesSelectionAndTextEventsWhenIgnoring() {
        assertTrue(
            AutocompleteEditTextRules.shouldIgnoreAccessibilityEvent(
                ignoreTextChangesForAutocomplete = true,
                modelShouldIgnore = false,
                eventType = AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED
            )
        )
        assertTrue(
            AutocompleteEditTextRules.shouldIgnoreAccessibilityEvent(
                ignoreTextChangesForAutocomplete = false,
                modelShouldIgnore = true,
                eventType = AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED
            )
        )
        // Non-text events still pass through
        assertFalse(
            AutocompleteEditTextRules.shouldIgnoreAccessibilityEvent(
                ignoreTextChangesForAutocomplete = true,
                modelShouldIgnore = true,
                eventType = AccessibilityEvent.TYPE_VIEW_FOCUSED
            )
        )
        // Normal active typing emits accessibility events
        assertFalse(
            AutocompleteEditTextRules.shouldIgnoreAccessibilityEvent(
                ignoreTextChangesForAutocomplete = false,
                modelShouldIgnore = false,
                eventType = AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED
            )
        )
    }

    @Test
    fun computeSiteSearchChipWidthPx_clampsToHalfViewWidth() {
        assertEquals(180, AutocompleteEditTextRules.computeSiteSearchChipWidthPx(intrinsicWidthPx = 180, viewWidthPx = 500))
        assertEquals(150, AutocompleteEditTextRules.computeSiteSearchChipWidthPx(intrinsicWidthPx = 240, viewWidthPx = 300))
        assertEquals(240, AutocompleteEditTextRules.computeSiteSearchChipWidthPx(intrinsicWidthPx = 240, viewWidthPx = 0))
    }
}
