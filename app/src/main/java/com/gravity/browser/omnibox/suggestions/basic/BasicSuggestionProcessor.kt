package com.gravity.browser.omnibox.suggestions.basic

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.gravity.browser.omnibox.styles.OmniboxColorType

/** Mirrors Chromium's `OmniboxSuggestionType` subset handled by `BasicSuggestionProcessor`. */
enum class SuggestionMatchKind {
    SEARCH_WHAT_YOU_TYPED,
    SEARCH_SUGGEST,
    SEARCH_SUGGEST_PERSONALIZED,
    SEARCH_HISTORY,
    VOICE_SUGGEST,
    URL_WHAT_YOU_TYPED,
    NAVSUGGEST,
    DOCUMENT_SUGGESTION,
    STARTER_PACK,
    ENTITY,
    AI_SUGGEST
}

/** Mirrors Chromium's `OmniboxSuggestionKind` (`acc_omnibox_suggestion_type_*`). */
enum class OmniboxSuggestionKind {
    CONVERSATION,
    SEARCH,
    NAVIGATION
}

/** Mirrors Chromium's `SuggestionViewProperties.TextLine2ContentDisplayType`. */
enum class TextLine2ContentDisplayType {
    URL,
    DESCRIPTION
}

/** Mirrors Chromium's `SuggestTemplateInfoProtoIntDef.IconType`. */
enum class SuggestionIconType {
    ICON_TYPE_UNSPECIFIED,
    HISTORY,
    SEARCH_LOOP,
    SEARCH_LOOP_WITH_SPARKLE,
    TRENDING,
    SUB_ARROW_RIGHT,
    CURVED_ARROW_RIGHT,
    GLOBE_WITH_SEARCH_LOOP,
    BANANA,
    FAVICON,
    NOTES_SPARK,
    DRAFT_SPARK,
    LIGHTBULB,
    ATTACH_FILE,
    SCHOOL,
    INK_PEN,
    TAB,
    PHOTO_SPARK,
    BOLT,
    IMAGE_CREATE,
    PROMPT_SUGGESTION,
    SCHEDULE_AUTO
}

/** Mirrors Chromium's `DocumentType` for Drive/document suggestions. */
enum class SuggestionDocumentType {
    NONE,
    DRIVE_DOCS,
    DRIVE_FORMS,
    DRIVE_SHEETS,
    DRIVE_SLIDES,
    DRIVE_IMAGE,
    DRIVE_PDF,
    DRIVE_VIDEO,
    DRIVE_FOLDER,
    DRIVE_OTHER
}

/** Icon slot chosen by `BasicSuggestionProcessor.getFallbackIcon()` / `getSuggestionIcon()`. */
enum class SuggestionIconKind {
    SEARCH,
    HISTORY,
    TRENDING,
    VOICE_MIC,
    STAR_BOOKMARK,
    SUB_ARROW_RIGHT,
    GLOBE,
    SPARKLE,
    LIGHTBULB,
    ATTACH_FILE,
    TAB,
    DOCUMENT_DOCS,
    DOCUMENT_FORMS,
    DOCUMENT_SHEETS,
    DOCUMENT_SLIDES,
    DOCUMENT_IMAGE,
    DOCUMENT_PDF,
    DOCUMENT_VIDEO,
    DOCUMENT_FOLDER,
    DOCUMENT_DRIVE,
    ENTITY_FAVICON
}

/** Contiguous character range with emphasis matching `AutocompleteMatch.MatchClassification`. */
data class MatchSpan(
    val start: Int,
    val end: Int,
    val isBold: Boolean
)

/**
 * Input match mirroring the exact fields inspected by Chromium's `BasicSuggestionProcessor.java`.
 */
data class BasicAutocompleteMatch(
    val displayText: String,
    val description: String? = null,
    val url: String = "",
    val matchKind: SuggestionMatchKind = SuggestionMatchKind.SEARCH_SUGGEST,
    val suggestionKind: OmniboxSuggestionKind = when (matchKind) {
        SuggestionMatchKind.AI_SUGGEST -> OmniboxSuggestionKind.CONVERSATION
        SuggestionMatchKind.URL_WHAT_YOU_TYPED,
        SuggestionMatchKind.NAVSUGGEST,
        SuggestionMatchKind.DOCUMENT_SUGGESTION,
        SuggestionMatchKind.STARTER_PACK -> OmniboxSuggestionKind.NAVIGATION
        else -> OmniboxSuggestionKind.SEARCH
    },
    val iconType: SuggestionIconType = SuggestionIconType.ICON_TYPE_UNSPECIFIED,
    val documentType: SuggestionDocumentType = SuggestionDocumentType.NONE,
    val subtypes: Set<Int> = emptySet(),
    val isBookmarked: Boolean = false,
    val hasTypeIconBadge: Boolean = false,
    val hasEntityImage: Boolean = false,
    val hasTakeoverAction: Boolean = false,
    val shouldSwapContentsAndDescription: Boolean = false,
    val wrapPrimaryText: Boolean = true,
    val wrapSecondaryText: Boolean = false
)

/**
 * Processed suggestion model matching `SuggestionViewProperties` populated by
 * Chromium's `BasicSuggestionProcessor.populateModel()`.
 */
data class ProcessedSuggestionModel(
    val textLine1: AnnotatedString,
    val textLine2: String?,
    val textLine2DisplayType: TextLine2ContentDisplayType,
    val textLine2ColorType: OmniboxColorType,
    val wrapLine1: Boolean,
    val wrapLine2: Boolean,
    val iconKind: SuggestionIconKind,
    val iconAllowTint: Boolean,
    val shouldFetchFavicon: Boolean,
    val showRefineButton: Boolean,
    val offerReviewsChip: Boolean,
    val contentDescriptionSupplier: () -> String
)

/**
 * Pure Kotlin port of Chromium's
 * `org.chromium.chrome.browser.omnibox.suggestions.basic.BasicSuggestionProcessor`.
 *
 * Ports all core logic from Chromium:
 * - Inverted bolding of search suggestions: typed query prefix stays Normal (`400`) while
 *   suggested completion characters are Bold (`600`).
 * - `TAKEOVER_SEPARATOR = " - "` and `shouldSwapContentsAndDescription`.
 * - Full `IconType` -> fallback icon mapping + `SUBTYPE_TRENDS = 143` + `VOICE_SUGGEST` +
 *   `SEARCH_HISTORY` / `SEARCH_SUGGEST_PERSONALIZED` + bookmark star + multi-color `DocumentType`.
 * - `TextLine2ContentDisplayType` (`URL` vs `DESCRIPTION`), desktop single-line em-dash merging,
 *   and lazy `buildContentDescription()` strings matching Chromium's TalkBack announcements.
 * - Favicon fetch suppression rule (`!isSearch && !isBookmarked && !isDocument && !isStarterPack && !hasBadge`).
 */
object BasicSuggestionProcessor {
    /** Exact separator from `BasicSuggestionProcessor.TAKEOVER_SEPARATOR`. */
    const val TAKEOVER_SEPARATOR: String = " - "

    /** Exact server subtype constant from `BasicSuggestionProcessor.getFallbackIconFromMatchTypeAndSubtypes`. */
    const val SUBTYPE_TRENDS: Int = 143

    /** Exact desktop separator mirroring `R.string.autocomplete_match_description_separator`. */
    const val DESKTOP_DESCRIPTION_SEPARATOR: String = " — "

    /**
     * Exact port of `BasicSuggestionProcessor.getFallbackIconFromIconType(@IconType int)`.
     */
    fun getFallbackIconFromIconType(iconType: SuggestionIconType): SuggestionIconKind? =
        when (iconType) {
            SuggestionIconType.ICON_TYPE_UNSPECIFIED -> null
            SuggestionIconType.HISTORY,
            SuggestionIconType.SCHEDULE_AUTO -> SuggestionIconKind.HISTORY
            SuggestionIconType.SEARCH_LOOP -> SuggestionIconKind.SEARCH
            SuggestionIconType.SEARCH_LOOP_WITH_SPARKLE,
            SuggestionIconType.NOTES_SPARK,
            SuggestionIconType.DRAFT_SPARK,
            SuggestionIconType.PHOTO_SPARK,
            SuggestionIconType.BOLT,
            SuggestionIconType.IMAGE_CREATE,
            SuggestionIconType.PROMPT_SUGGESTION,
            SuggestionIconType.BANANA -> SuggestionIconKind.SPARKLE
            SuggestionIconType.TRENDING -> SuggestionIconKind.TRENDING
            SuggestionIconType.SUB_ARROW_RIGHT,
            SuggestionIconType.CURVED_ARROW_RIGHT -> SuggestionIconKind.SUB_ARROW_RIGHT
            SuggestionIconType.GLOBE_WITH_SEARCH_LOOP,
            SuggestionIconType.FAVICON -> SuggestionIconKind.GLOBE
            SuggestionIconType.LIGHTBULB -> SuggestionIconKind.LIGHTBULB
            SuggestionIconType.ATTACH_FILE -> SuggestionIconKind.ATTACH_FILE
            SuggestionIconType.SCHOOL,
            SuggestionIconType.INK_PEN -> SuggestionIconKind.SEARCH
            SuggestionIconType.TAB -> SuggestionIconKind.TAB
        }

    /**
     * Exact port of `BasicSuggestionProcessor.getFallbackIconFromMatchTypeAndSubtypes()`.
     */
    fun getFallbackIconFromMatchTypeAndSubtypes(
        matchKind: SuggestionMatchKind,
        subtypes: Set<Int>
    ): SuggestionIconKind? = when (matchKind) {
        SuggestionMatchKind.VOICE_SUGGEST -> SuggestionIconKind.VOICE_MIC
        SuggestionMatchKind.SEARCH_SUGGEST_PERSONALIZED,
        SuggestionMatchKind.SEARCH_HISTORY -> SuggestionIconKind.HISTORY
        else -> if (subtypes.contains(SUBTYPE_TRENDS)) SuggestionIconKind.TRENDING else null
    }

    /**
     * Exact port of `BasicSuggestionProcessor.getDocumentIcon(@DocumentType int)`.
     * Document icons are multi-color (`allowTint = false`).
     */
    fun getDocumentIcon(documentType: SuggestionDocumentType): SuggestionIconKind =
        when (documentType) {
            SuggestionDocumentType.DRIVE_DOCS -> SuggestionIconKind.DOCUMENT_DOCS
            SuggestionDocumentType.DRIVE_FORMS -> SuggestionIconKind.DOCUMENT_FORMS
            SuggestionDocumentType.DRIVE_SHEETS -> SuggestionIconKind.DOCUMENT_SHEETS
            SuggestionDocumentType.DRIVE_SLIDES -> SuggestionIconKind.DOCUMENT_SLIDES
            SuggestionDocumentType.DRIVE_IMAGE -> SuggestionIconKind.DOCUMENT_IMAGE
            SuggestionDocumentType.DRIVE_PDF -> SuggestionIconKind.DOCUMENT_PDF
            SuggestionDocumentType.DRIVE_VIDEO -> SuggestionIconKind.DOCUMENT_VIDEO
            SuggestionDocumentType.DRIVE_FOLDER -> SuggestionIconKind.DOCUMENT_FOLDER
            SuggestionDocumentType.DRIVE_OTHER,
            SuggestionDocumentType.NONE -> SuggestionIconKind.DOCUMENT_DRIVE
        }

    /**
     * Exact port of `BasicSuggestionProcessor.getTakeoverActionSuggestedQuery()`.
     */
    fun getTakeoverActionSuggestedQuery(
        displayText: String,
        description: String?,
        shouldSwapContentsAndDescription: Boolean
    ): String {
        if (description.isNullOrEmpty()) return displayText
        return if (shouldSwapContentsAndDescription) {
            "$description$TAKEOVER_SEPARATOR$displayText"
        } else {
            "$displayText$TAKEOVER_SEPARATOR$description"
        }
    }

    /**
     * Returns whether a suggestion is a search suggestion matching Chromium's
     * `AutocompleteMatch.isSearchSuggestion()`.
     */
    fun isSearchSuggestion(matchKind: SuggestionMatchKind): Boolean = when (matchKind) {
        SuggestionMatchKind.SEARCH_WHAT_YOU_TYPED,
        SuggestionMatchKind.SEARCH_SUGGEST,
        SuggestionMatchKind.SEARCH_SUGGEST_PERSONALIZED,
        SuggestionMatchKind.SEARCH_HISTORY,
        SuggestionMatchKind.VOICE_SUGGEST,
        SuggestionMatchKind.ENTITY,
        SuggestionMatchKind.AI_SUGGEST -> true
        else -> false
    }

    /**
     * Exact port of Chromium's favicon fetch gating in `BasicSuggestionProcessor.populateModel()`:
     * skips favicon fetch for search, bookmarked, document, starter-pack, or badged matches.
     */
    fun shouldFetchFavicon(match: BasicAutocompleteMatch): Boolean {
        val isSearch = isSearchSuggestion(match.matchKind)
        val isDocument = match.matchKind == SuggestionMatchKind.DOCUMENT_SUGGESTION
        val isStarterPack = match.matchKind == SuggestionMatchKind.STARTER_PACK
        return !isSearch && !match.isBookmarked && !isDocument && !isStarterPack && !match.hasTypeIconBadge
    }

    /**
     * Resolves the icon and tint policy following `BasicSuggestionProcessor.getFallbackIcon()`.
     */
    fun resolveIcon(match: BasicAutocompleteMatch): Pair<SuggestionIconKind, Boolean> {
        if (match.hasEntityImage || match.matchKind == SuggestionMatchKind.ENTITY) {
            return SuggestionIconKind.ENTITY_FAVICON to false
        }
        val isSearch = isSearchSuggestion(match.matchKind)
        if (match.matchKind == SuggestionMatchKind.DOCUMENT_SUGGESTION) {
            return getDocumentIcon(match.documentType) to false
        }
        if (isSearch || match.hasTakeoverAction) {
            getFallbackIconFromIconType(match.iconType)?.let { return it to true }
        }
        if (isSearch) {
            getFallbackIconFromMatchTypeAndSubtypes(match.matchKind, match.subtypes)?.let {
                return it to true
            }
        }
        if (match.isBookmarked) {
            return SuggestionIconKind.STAR_BOOKMARK to true
        }
        return classifySuggestionIcon(match.matchKind, match.hasEntityImage) to true
    }

    /**
     * Exact port of `BasicSuggestionProcessor.buildContentDescription()`.
     */
    fun buildContentDescription(
        textLine1: String,
        textLine2: String?,
        suggestionKind: OmniboxSuggestionKind,
        indexInGroup1Based: Int,
        totalInGroup: Int,
        header: String?
    ): String {
        val kindLabel = when (suggestionKind) {
            OmniboxSuggestionKind.CONVERSATION -> "conversation"
            OmniboxSuggestionKind.SEARCH -> "search"
            OmniboxSuggestionKind.NAVIGATION -> "navigation"
        }
        val groupSuffix = if (!header.isNullOrBlank()) " in $header" else ""
        return if (!textLine2.isNullOrBlank()) {
            "$textLine1, $textLine2, $kindLabel, $indexInGroup1Based of $totalInGroup$groupSuffix"
        } else {
            "$textLine1, $kindLabel, $indexInGroup1Based of $totalInGroup$groupSuffix"
        }
    }

    /**
     * Full Kotlin port of `BasicSuggestionProcessor.populateModel()`.
     */
    fun populateModel(
        match: BasicAutocompleteMatch,
        typedQuery: String,
        isDesktopPlatform: Boolean = false,
        isTabSearch: Boolean = false,
        indexInGroup0Based: Int = 0,
        totalInGroup: Int = 0,
        headerTitle: String? = null
    ): ProcessedSuggestionModel {
        val isSearch = isSearchSuggestion(match.matchKind)
        val isDocument = match.matchKind == SuggestionMatchKind.DOCUMENT_SUGGESTION
        val isStarterPack = match.matchKind == SuggestionMatchKind.STARTER_PACK
        val showDescriptionIfPresent = !isSearch && !isDocument

        var rawLine2: String? = null
        val line2Type: TextLine2ContentDisplayType
        val line2ColorType: OmniboxColorType

        if (showDescriptionIfPresent) {
            if (match.url.isNotBlank() && !isStarterPack) {
                rawLine2 = match.displayText
                line2Type = TextLine2ContentDisplayType.URL
                line2ColorType = OmniboxColorType.COLOR_SUGGEST_ACTION_HIGH
            } else {
                line2Type = TextLine2ContentDisplayType.URL
                line2ColorType = OmniboxColorType.COLOR_SUGGEST_ACTION_HIGH
            }
        } else {
            rawLine2 = match.description?.takeIf { it.isNotBlank() }
            line2Type = TextLine2ContentDisplayType.DESCRIPTION
            line2ColorType = OmniboxColorType.COLOR_SUGGEST_HINT_TEXT
        }

        val rawLine1: String = when {
            showDescriptionIfPresent && match.hasTakeoverAction ->
                getTakeoverActionSuggestedQuery(
                    match.displayText,
                    match.description,
                    match.shouldSwapContentsAndDescription
                )
            showDescriptionIfPresent && match.url.isNotBlank() && !match.description.isNullOrBlank() ->
                match.description
            else -> match.displayText
        }

        var line1Annotated = toAnnotatedString(rawLine1, typedQuery, match.matchKind)
        if (!isTabSearch && isDesktopPlatform && !rawLine2.isNullOrBlank()) {
            line1Annotated = buildAnnotatedString {
                append(line1Annotated)
                append(DESKTOP_DESCRIPTION_SEPARATOR)
                append(rawLine2)
            }
            rawLine2 = null
        }

        val finalLine1Text = line1Annotated.text
        val finalLine2Text = rawLine2
        val (iconKind, allowTint) = resolveIcon(match)
        val index1Based = indexInGroup0Based + 1

        val cdSupplier: () -> String = {
            if (totalInGroup > 0) {
                buildContentDescription(
                    textLine1 = finalLine1Text,
                    textLine2 = finalLine2Text,
                    suggestionKind = match.suggestionKind,
                    indexInGroup1Based = index1Based,
                    totalInGroup = totalInGroup,
                    header = headerTitle
                )
            } else {
                finalLine1Text
            }
        }

        return ProcessedSuggestionModel(
            textLine1 = line1Annotated,
            textLine2 = finalLine2Text,
            textLine2DisplayType = line2Type,
            textLine2ColorType = line2ColorType,
            wrapLine1 = match.wrapPrimaryText,
            wrapLine2 = match.wrapSecondaryText,
            iconKind = iconKind,
            iconAllowTint = allowTint,
            shouldFetchFavicon = shouldFetchFavicon(match),
            showRefineButton = shouldShowRefineButton(match.matchKind, typedQuery, match.displayText),
            offerReviewsChip = shouldOfferReviewsChip(match.displayText, match.description, match.matchKind),
            contentDescriptionSupplier = cdSupplier
        )
    }

    /**
     * Computes `MatchSpan` runs matching Chromium's `OmniboxMatchHighlight` rule:
     * - For empty typed query or exact-echo rows (`SEARCH_WHAT_YOU_TYPED`, `URL_WHAT_YOU_TYPED`),
     *   nothing is bolded.
     * - For search suggestions, history matches, and entities, the substring matching
     *   `typedQuery` is Normal weight and all remaining completion characters are Bold.
     */
    fun computeMatchSpans(
        suggestionText: String,
        typedQuery: String,
        matchKind: SuggestionMatchKind
    ): List<MatchSpan> {
        if (suggestionText.isEmpty()) return emptyList()

        val cleanQuery = typedQuery.trim()
        if (
            cleanQuery.isEmpty() ||
            matchKind == SuggestionMatchKind.SEARCH_WHAT_YOU_TYPED ||
            matchKind == SuggestionMatchKind.URL_WHAT_YOU_TYPED ||
            matchKind == SuggestionMatchKind.AI_SUGGEST ||
            suggestionText.equals(cleanQuery, ignoreCase = true)
        ) {
            return listOf(MatchSpan(0, suggestionText.length, isBold = false))
        }

        val matchIndex = suggestionText.indexOf(cleanQuery, ignoreCase = true)
        if (matchIndex < 0) {
            val queryTokens = cleanQuery
                .lowercase()
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .toSet()
            if (queryTokens.isEmpty()) {
                return listOf(MatchSpan(0, suggestionText.length, isBold = true))
            }
            val spans = mutableListOf<MatchSpan>()
            var cursor = 0
            for (wordMatch in Regex("\\S+").findAll(suggestionText)) {
                if (wordMatch.range.first > cursor) {
                    spans.add(MatchSpan(cursor, wordMatch.range.first, isBold = true))
                }
                val isTypedWord = queryTokens.any { token ->
                    wordMatch.value.lowercase().startsWith(token)
                }
                spans.add(
                    MatchSpan(
                        start = wordMatch.range.first,
                        end = wordMatch.range.last + 1,
                        isBold = !isTypedWord
                    )
                )
                cursor = wordMatch.range.last + 1
            }
            if (cursor < suggestionText.length) {
                spans.add(MatchSpan(cursor, suggestionText.length, isBold = true))
            }
            return mergeAdjacentSpans(spans)
        }

        val spans = mutableListOf<MatchSpan>()
        val matchEnd = (matchIndex + cleanQuery.length).coerceAtMost(suggestionText.length)
        if (matchIndex > 0) {
            spans.add(MatchSpan(0, matchIndex, isBold = true))
        }
        spans.add(MatchSpan(matchIndex, matchEnd, isBold = false))
        if (matchEnd < suggestionText.length) {
            spans.add(MatchSpan(matchEnd, suggestionText.length, isBold = true))
        }
        return spans
    }

    /** Formats a suggestion into a Compose `AnnotatedString` with Chromium's bold completion style. */
    fun toAnnotatedString(
        suggestionText: String,
        typedQuery: String,
        matchKind: SuggestionMatchKind,
        normalWeight: FontWeight = FontWeight.Normal,
        completionWeight: FontWeight = FontWeight.SemiBold
    ): AnnotatedString {
        val spans = computeMatchSpans(suggestionText, typedQuery, matchKind)
        return buildAnnotatedString {
            append(suggestionText)
            for (span in spans) {
                addStyle(
                    style = SpanStyle(
                        fontWeight = if (span.isBold) completionWeight else normalWeight
                    ),
                    start = span.start,
                    end = span.end
                )
            }
        }
    }

    /**
     * Exact parity with Chromium's `BasicSuggestionProcessor.getSuggestionIcon()`.
     */
    fun classifySuggestionIcon(
        matchKind: SuggestionMatchKind,
        hasEntityImage: Boolean = false
    ): SuggestionIconKind = when {
        hasEntityImage || matchKind == SuggestionMatchKind.ENTITY -> SuggestionIconKind.ENTITY_FAVICON
        matchKind == SuggestionMatchKind.AI_SUGGEST -> SuggestionIconKind.SPARKLE
        matchKind == SuggestionMatchKind.VOICE_SUGGEST -> SuggestionIconKind.VOICE_MIC
        matchKind == SuggestionMatchKind.SEARCH_HISTORY ||
            matchKind == SuggestionMatchKind.SEARCH_SUGGEST_PERSONALIZED -> SuggestionIconKind.HISTORY
        matchKind == SuggestionMatchKind.DOCUMENT_SUGGESTION -> SuggestionIconKind.DOCUMENT_DRIVE
        matchKind == SuggestionMatchKind.URL_WHAT_YOU_TYPED ||
            matchKind == SuggestionMatchKind.NAVSUGGEST -> SuggestionIconKind.GLOBE
        else -> SuggestionIconKind.SEARCH
    }

    /**
     * Hides the `↖` refine arrow on exact `SEARCH_WHAT_YOU_TYPED` echo rows while keeping it
     * visible for completions, history, and entities.
     */
    fun shouldShowRefineButton(
        matchKind: SuggestionMatchKind,
        typedQuery: String,
        suggestionText: String
    ): Boolean {
        if (matchKind == SuggestionMatchKind.SEARCH_WHAT_YOU_TYPED) return false
        if (matchKind == SuggestionMatchKind.URL_WHAT_YOU_TYPED) return false
        if (matchKind == SuggestionMatchKind.AI_SUGGEST) return true
        return !suggestionText.equals(typedQuery.trim(), ignoreCase = true) ||
            matchKind == SuggestionMatchKind.SEARCH_HISTORY ||
            matchKind == SuggestionMatchKind.SEARCH_SUGGEST_PERSONALIZED ||
            matchKind == SuggestionMatchKind.ENTITY
    }

    /**
     * Determines whether a suggestion is a place, venue, company, or product where Chromium shows
     * a real `"Reviews"` action chip (`ActionChipsBinder`).
     */
    fun shouldOfferReviewsChip(title: String, subtitle: String?, matchKind: SuggestionMatchKind): Boolean {
        if (matchKind == SuggestionMatchKind.SEARCH_WHAT_YOU_TYPED ||
            matchKind == SuggestionMatchKind.URL_WHAT_YOU_TYPED ||
            matchKind == SuggestionMatchKind.AI_SUGGEST
        ) {
            return false
        }
        val combined = "$title ${subtitle.orEmpty()}".lowercase()
        val keywords = listOf(
            "court", "hotel", "restaurant", "cafe", "hospital", "mall", "cinema",
            "theatre", "museum", "park", "temple", "airport", "university", "college",
            "company", "inc.", "ltd", "store", "showroom"
        )
        return keywords.any { combined.contains(it) }
    }

    private fun mergeAdjacentSpans(spans: List<MatchSpan>): List<MatchSpan> {
        if (spans.isEmpty()) return spans
        val merged = mutableListOf(spans.first())
        for (i in 1 until spans.size) {
            val prev = merged.last()
            val cur = spans[i]
            if (prev.isBold == cur.isBold && prev.end == cur.start) {
                merged[merged.lastIndex] = prev.copy(end = cur.end)
            } else {
                merged.add(cur)
            }
        }
        return merged
    }
}
