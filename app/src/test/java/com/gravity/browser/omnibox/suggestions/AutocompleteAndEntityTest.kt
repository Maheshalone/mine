package com.gravity.browser.omnibox.suggestions

import com.gravity.browser.omnibox.AiModeButtonState
import com.gravity.browser.omnibox.LocationBarActionVisibilityRequest
import com.gravity.browser.omnibox.LocationBarLayoutRules
import com.gravity.browser.omnibox.suggestions.basic.BasicAutocompleteMatch
import com.gravity.browser.omnibox.suggestions.basic.SuggestionIconKind
import com.gravity.browser.omnibox.suggestions.basic.SuggestionMatchKind
import com.gravity.browser.omnibox.suggestions.entity.EntitySuggestionProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutocompleteAndEntityTest {

    @Test
    fun startZeroSuggest_returnsDedupedHistoryOrStarterSites() {
        val history = listOf(
            ZeroSuggestHistoryItem("Punjab national bank capital raise calculator", "Punjab national bank capital raise calculator"),
            ZeroSuggestHistoryItem("realme 17 ultra", "realme 17 ultra"),
            ZeroSuggestHistoryItem("REALME 17 ULTRA", "realme 17 ultra")
        )
        val results = AutocompleteMediator.startZeroSuggest(history)
        assertEquals(2, results.size)
        assertEquals(SuggestionMatchKind.SEARCH_HISTORY, results[0].matchKind)
        assertTrue(results[0].isHistory)
        assertEquals("Punjab national bank capital raise calculator", results[0].title)
        assertEquals("realme 17 ultra", results[1].title)

        // Fresh empty history returns no fake starter sites
        val emptyResults = AutocompleteMediator.startZeroSuggest(emptyList())
        assertTrue(emptyResults.isEmpty())
    }

    @Test
    fun onTextChanged_replacesZeroSuggestWithEchoLiveHistoryAndEntities() {
        val live = listOf(
            AutocompleteCandidate(title = "hi", matchKind = SuggestionMatchKind.SEARCH_SUGGEST),
            AutocompleteCandidate(title = "hindi", matchKind = SuggestionMatchKind.SEARCH_SUGGEST),
            AutocompleteCandidate(
                title = "Higgsfield Inc.",
                subtitle = "Company",
                thumbnailUrl = "//example.com/logo.png",
                dominantColorHex = "#c7f20e",
                isEntity = true,
                matchKind = SuggestionMatchKind.ENTITY
            ),
            AutocompleteCandidate(title = "high court", matchKind = SuggestionMatchKind.SEARCH_SUGGEST)
        )
        val results = AutocompleteMediator.onTextChanged(
            rawQuery = "hi",
            liveCandidates = live,
            historyTermsLower = setOf("high court"),
            looksLikeUrl = false
        )
        assertEquals(4, results.size)
        assertEquals(SuggestionMatchKind.SEARCH_WHAT_YOU_TYPED, results[0].matchKind)
        assertEquals("hi", results[0].title)
        assertEquals(SuggestionMatchKind.SEARCH_SUGGEST, results[1].matchKind)
        assertEquals("hindi", results[1].title)
        assertEquals(SuggestionMatchKind.ENTITY, results[2].matchKind)
        assertEquals("Higgsfield Inc.", results[2].title)
        assertEquals(SuggestionMatchKind.SEARCH_HISTORY, results[3].matchKind)
        assertEquals("high court", results[3].title)
    }

    @Test
    fun entitySuggestionProcessor_parsesThumbnailColorAndPopulatesModel() {
        assertEquals(
            "https://encrypted-tbn0.gstatic.com/images?q=1",
            EntitySuggestionProcessor.normalizeThumbnailUrl("//encrypted-tbn0.gstatic.com/images?q=1")
        )
        assertNull(EntitySuggestionProcessor.normalizeThumbnailUrl("javascript:alert(1)"))
        assertEquals(0xFFC7F20E.toInt(), EntitySuggestionProcessor.parseDominantColorArgb("#c7f20e"))
        assertEquals(0xFFFF00AA.toInt(), EntitySuggestionProcessor.parseDominantColorArgb("#F0A"))
        assertNull(EntitySuggestionProcessor.parseDominantColorArgb("not-a-color"))

        val processed = EntitySuggestionProcessor.populateModel(
            match = BasicAutocompleteMatch(
                displayText = "Higgsfield Inc.",
                description = "Company",
                matchKind = SuggestionMatchKind.ENTITY
            ),
            typedQuery = "hi",
            thumbnailUrl = "//example.com/higgsfield.png",
            dominantColorHex = "#c7f20e",
            indexInGroup0Based = 2,
            totalInGroup = 6
        )
        assertEquals("Higgsfield Inc.", processed.model.textLine1.text)
        assertEquals("Company", processed.model.textLine2)
        assertEquals(SuggestionIconKind.ENTITY_FAVICON, processed.model.iconKind)
        assertFalse(processed.model.iconAllowTint)
        assertTrue(processed.model.showRefineButton)
        assertTrue(processed.model.offerReviewsChip)
        assertTrue(processed.useLargeDecorationIcon)
        assertEquals("https://example.com/higgsfield.png", processed.thumbnailUrl)
        assertEquals(0xFFC7F20E.toInt(), processed.dominantColorArgb)
        assertTrue(EntitySuggestionProcessor.doesProcessSuggestion(SuggestionMatchKind.ENTITY))
        assertFalse(EntitySuggestionProcessor.doesProcessSuggestion(SuggestionMatchKind.SEARCH_SUGGEST))
        assertEquals(
            com.gravity.browser.omnibox.suggestions.entity.OmniboxSuggestionUiType.ENTITY_SUGGESTION,
            EntitySuggestionProcessor.getViewTypeId()
        )
        assertEquals(
            com.gravity.browser.omnibox.suggestions.entity.EntityFallbackIcon.ColorSwatch(0xFFC7F20E.toInt()),
            processed.fallbackIcon
        )
        val filmMatch = BasicAutocompleteMatch(
            displayText = "Heart of the Beast",
            description = "2026 film",
            matchKind = SuggestionMatchKind.ENTITY
        )
        assertEquals("2026 film", EntitySuggestionProcessor.getSuggestionDescription(filmMatch))
        assertTrue(
            EntitySuggestionProcessor.getFallbackIcon(filmMatch, "#334455", isLowMemoryDevice = true) is
                com.gravity.browser.omnibox.suggestions.entity.EntityFallbackIcon.BaseIcon
        )
        assertTrue(
            EntitySuggestionProcessor.getFallbackIcon(filmMatch, "#334455", isDesktopPlatform = true) is
                com.gravity.browser.omnibox.suggestions.entity.EntityFallbackIcon.BaseIcon
        )
        assertTrue(
            EntitySuggestionProcessor.getFallbackIcon(filmMatch, "invalid") is
                com.gravity.browser.omnibox.suggestions.entity.EntityFallbackIcon.BaseIcon
        )
    }

    @Test
    fun collapsedPillVisibility_switchesBetweenMicAndClearButton() {
        val emptyState = LocationBarLayoutRules.resolveActionVisibility(
            request = LocationBarActionVisibilityRequest(
                showUrlButtons = true,
                showDeleteButton = false,
                showMicButton = true,
                aiModeButtonState = AiModeButtonState.HIDDEN
            ),
            locationBarWidthPx = 1080,
            minimalisticUiThresholdPx = 300
        )
        assertTrue(emptyState.micVisible)
        assertFalse(emptyState.deleteVisible)
        assertFalse(emptyState.activationChipVisible)

        val typedState = LocationBarLayoutRules.resolveActionVisibility(
            request = LocationBarActionVisibilityRequest(
                showUrlButtons = true,
                showDeleteButton = true,
                showMicButton = false,
                aiModeButtonState = AiModeButtonState.HIDDEN
            ),
            locationBarWidthPx = 1080,
            minimalisticUiThresholdPx = 300
        )
        assertFalse(typedState.micVisible)
        assertTrue(typedState.deleteVisible)
        assertFalse(typedState.activationChipVisible)
    }
}
