package com.gravity.browser.omnibox.suggestions

import com.gravity.browser.omnibox.suggestions.basic.SuggestionMatchKind

/**
 * Pure-Kotlin representation of an autocomplete suggestion item produced by
 * Google's live Chrome Suggest endpoint or local history zero-suggest.
 */
data class AutocompleteCandidate(
    val title: String,
    val subtitle: String? = null,
    val targetInput: String = title,
    val faviconDomain: String? = null,
    val thumbnailUrl: String? = null,
    val dominantColorHex: String? = null,
    val isEntity: Boolean = false,
    val isDirectUrl: Boolean = false,
    val isHistory: Boolean = false,
    val isAiSparkle: Boolean = false,
    val matchKind: SuggestionMatchKind = SuggestionMatchKind.SEARCH_SUGGEST
)

/**
 * History entry snapshot passed into [AutocompleteMediator.startZeroSuggest].
 */
data class ZeroSuggestHistoryItem(
    val label: String,
    val targetInput: String
)

/**
 * Pure-Kotlin port of Chromium's
 * `org.chromium.chrome.browser.omnibox.suggestions.AutocompleteMediator`
 * governing both the empty Zero-Suggest state and the live typed-query state.
 */
object AutocompleteMediator {
    const val MAX_ZERO_SUGGEST_ITEMS = 10
    const val MAX_LIVE_SUGGESTIONS = 7

    /**
     * Port of `AutocompleteMediator.startZeroSuggest()`.
     *
     * Invoked when the search bar receives focus with empty text. Returns deduplicated recent
     * search history items rendered with the history clock icon and 2-line wrapping.
     * Returns an empty list when no history exists (no fake starter sites).
     */
    fun startZeroSuggest(
        historyItems: List<ZeroSuggestHistoryItem>,
        maxItems: Int = MAX_ZERO_SUGGEST_ITEMS
    ): List<AutocompleteCandidate> {
        val seen = mutableSetOf<String>()
        val results = mutableListOf<AutocompleteCandidate>()
        for (item in historyItems) {
            val cleanLabel = item.label.trim()
            if (cleanLabel.isNotEmpty() && seen.add(cleanLabel.lowercase())) {
                results.add(
                    AutocompleteCandidate(
                        title = cleanLabel,
                        targetInput = item.targetInput.ifBlank { cleanLabel },
                        isHistory = true,
                        matchKind = SuggestionMatchKind.SEARCH_HISTORY
                    )
                )
            }
            if (results.size >= maxItems) break
        }
        return results
    }

    /**
     * Port of `AutocompleteMediator.onTextChanged()`.
     *
     * Replaces zero-suggest history with the row-0 direct echo (`SEARCH_WHAT_YOU_TYPED` or
     * `URL_WHAT_YOU_TYPED`) followed by live autocomplete search suggestions, history matches,
     * and rich entity suggestions.
     */
    fun onTextChanged(
        rawQuery: String,
        liveCandidates: List<AutocompleteCandidate>,
        historyTermsLower: Set<String>,
        looksLikeUrl: Boolean,
        maxLiveItems: Int = MAX_LIVE_SUGGESTIONS
    ): List<AutocompleteCandidate> {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return emptyList()

        val items = mutableListOf<AutocompleteCandidate>()
        items.add(
            AutocompleteCandidate(
                title = trimmed,
                subtitle = if (looksLikeUrl) "Go to website" else null,
                targetInput = trimmed,
                isDirectUrl = looksLikeUrl,
                matchKind = if (looksLikeUrl) {
                    SuggestionMatchKind.URL_WHAT_YOU_TYPED
                } else {
                    SuggestionMatchKind.SEARCH_WHAT_YOU_TYPED
                }
            )
        )

        val seenKeys = mutableSetOf(trimmed.lowercase())
        for (candidate in liveCandidates) {
            if (items.size - 1 >= maxLiveItems) break
            val cleanTitle = candidate.title.trim()
            if (cleanTitle.isEmpty()) continue
            val key = "${cleanTitle.lowercase()}|${candidate.subtitle.orEmpty().lowercase()}"
            // Suppress exact duplicate of row 0 unless it carries rich entity metadata.
            if (cleanTitle.equals(trimmed, ignoreCase = true) && !candidate.isEntity) continue
            if (!seenKeys.add(key)) continue

            val isHistoryMatch = !candidate.isEntity && historyTermsLower.contains(cleanTitle.lowercase())
            val resolvedKind = when {
                candidate.isEntity -> SuggestionMatchKind.ENTITY
                isHistoryMatch -> SuggestionMatchKind.SEARCH_HISTORY
                else -> candidate.matchKind
            }
            items.add(
                candidate.copy(
                    title = cleanTitle,
                    isHistory = isHistoryMatch || candidate.isHistory,
                    matchKind = resolvedKind
                )
            )
        }
        return items
    }
}
