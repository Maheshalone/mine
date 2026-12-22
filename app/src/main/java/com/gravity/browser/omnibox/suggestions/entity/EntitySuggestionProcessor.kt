package com.gravity.browser.omnibox.suggestions.entity

import com.gravity.browser.omnibox.styles.OmniboxColorType
import com.gravity.browser.omnibox.suggestions.basic.BasicAutocompleteMatch
import com.gravity.browser.omnibox.suggestions.basic.BasicSuggestionProcessor
import com.gravity.browser.omnibox.suggestions.basic.OmniboxSuggestionKind
import com.gravity.browser.omnibox.suggestions.basic.ProcessedSuggestionModel
import com.gravity.browser.omnibox.suggestions.basic.SuggestionIconKind
import com.gravity.browser.omnibox.suggestions.basic.SuggestionMatchKind
import com.gravity.browser.omnibox.suggestions.basic.TextLine2ContentDisplayType

/** Subset of Chromium's `OmniboxSuggestionUiType`. */
enum class OmniboxSuggestionUiType {
    DEFAULT,
    ENTITY_SUGGESTION
}

/**
 * Fallback icon descriptor returned by [EntitySuggestionProcessor.getFallbackIcon],
 * mirroring `OmniboxDrawableState.forColor(...)` vs `super.getFallbackIcon(match)`.
 */
sealed class EntityFallbackIcon {
    data class ColorSwatch(val argb: Int) : EntityFallbackIcon()
    data class BaseIcon(val iconKind: SuggestionIconKind, val allowTint: Boolean) : EntityFallbackIcon()
}

/**
 * Processed rich entity suggestion descriptor produced by [EntitySuggestionProcessor].
 */
data class ProcessedEntitySuggestion(
    val model: ProcessedSuggestionModel,
    val thumbnailUrl: String?,
    val dominantColorArgb: Int?,
    val fallbackIcon: EntityFallbackIcon,
    val useLargeDecorationIcon: Boolean = true,
    val useRoundedDecorationCorners: Boolean = true
)

/**
 * Pure-Kotlin port of Chromium's
 * `org.chromium.chrome.browser.omnibox.suggestions.entity.EntitySuggestionProcessor`.
 *
 * Mirrors every method from Chromium:
 * - `doesProcessSuggestion()`: matches `OmniboxSuggestionType.SEARCH_SUGGEST_ENTITY`
 * - `getViewTypeId()`: returns `OmniboxSuggestionUiType.ENTITY_SUGGESTION`
 * - `getFallbackIcon()`: returns dominant color swatch unless low-memory or desktop,
 *   or when `imageDominantColor` is empty/invalid (falls back to `BasicSuggestionProcessor`)
 * - `getSuggestionDescription()`: returns `match.description` verbatim from the search engine
 *   Knowledge Graph / autocomplete payload (e.g., `"2026 film"`, `"Corporation"`, `"Company"`)
 * - `populateModel()`: populates Line 1 with inverted bolding, Line 2 with description,
 *   enables the `36.dp` rounded thumbnail slot, keeps `↖` refine button visible, and sets
 *   action-chip eligibility.
 */
object EntitySuggestionProcessor {

    /** Exact port of `EntitySuggestionProcessor.doesProcessSuggestion()`. */
    fun doesProcessSuggestion(matchKind: SuggestionMatchKind): Boolean =
        matchKind == SuggestionMatchKind.ENTITY

    /** Exact port of `EntitySuggestionProcessor.getViewTypeId()`. */
    fun getViewTypeId(): OmniboxSuggestionUiType =
        OmniboxSuggestionUiType.ENTITY_SUGGESTION

    /** Exact port of `EntitySuggestionProcessor.getSuggestionDescription()`. */
    fun getSuggestionDescription(match: BasicAutocompleteMatch): String? =
        match.description?.trim()?.takeIf { it.isNotEmpty() }

    /**
     * Exact port of `EntitySuggestionProcessor.getFallbackIcon(AutocompleteMatch)`.
     */
    fun getFallbackIcon(
        match: BasicAutocompleteMatch,
        dominantColorHex: String?,
        isLowMemoryDevice: Boolean = false,
        isDesktopPlatform: Boolean = false
    ): EntityFallbackIcon {
        if (isLowMemoryDevice || isDesktopPlatform) {
            val (kind, allowTint) = BasicSuggestionProcessor.resolveIcon(match)
            return EntityFallbackIcon.BaseIcon(kind, allowTint)
        }
        val colorArgb = parseDominantColorArgb(dominantColorHex)
            ?: run {
                val (kind, allowTint) = BasicSuggestionProcessor.resolveIcon(match)
                return EntityFallbackIcon.BaseIcon(kind, allowTint)
            }
        return EntityFallbackIcon.ColorSwatch(colorArgb)
    }

    /**
     * Helper checking whether a candidate carries entity metadata from the autocomplete payload.
     */
    fun isEntityMatch(
        matchKind: SuggestionMatchKind,
        thumbnailUrl: String?,
        subtitle: String?
    ): Boolean = doesProcessSuggestion(matchKind) ||
        !thumbnailUrl.isNullOrBlank() ||
        (!subtitle.isNullOrBlank() && matchKind != SuggestionMatchKind.URL_WHAT_YOU_TYPED)

    /**
     * Normalizes protocol-relative thumbnail URLs (`//...`) to `https://...` and rejects
     * non-HTTP(S) schemes so entity images load safely.
     */
    fun normalizeThumbnailUrl(rawUrl: String?): String? {
        val clean = rawUrl?.trim().orEmpty()
        if (clean.isEmpty()) return null
        return when {
            clean.startsWith("//") -> "https:$clean"
            clean.startsWith("https://", ignoreCase = true) ||
                clean.startsWith("http://", ignoreCase = true) -> clean
            else -> null
        }
    }

    /**
     * Parses a `#RGB`, `#RRGGBB`, or `#AARRGGBB` hex string returned by Google Suggest's
     * `dc` (dominant color) field into an ARGB integer, returning `null` if malformed.
     */
    fun parseDominantColorArgb(hex: String?): Int? {
        val raw = hex?.trim()?.removePrefix("#").orEmpty()
        return when (raw.length) {
            3 -> {
                val r = raw[0].toString().repeat(2)
                val g = raw[1].toString().repeat(2)
                val b = raw[2].toString().repeat(2)
                "FF$r$g$b".toLongOrNull(16)?.toInt()
            }
            6 -> "FF$raw".toLongOrNull(16)?.toInt()
            8 -> raw.toLongOrNull(16)?.toInt()
            else -> null
        }
    }

    /**
     * Port of `EntitySuggestionProcessor.populateModel()`.
     */
    fun populateModel(
        match: BasicAutocompleteMatch,
        typedQuery: String,
        thumbnailUrl: String? = null,
        dominantColorHex: String? = null,
        isLowMemoryDevice: Boolean = false,
        isDesktopPlatform: Boolean = false,
        indexInGroup0Based: Int = 0,
        totalInGroup: Int = 0,
        headerTitle: String? = null
    ): ProcessedEntitySuggestion {
        val normalizedThumb = normalizeThumbnailUrl(thumbnailUrl)
        val dominantColor = parseDominantColorArgb(dominantColorHex)
        val fallback = getFallbackIcon(
            match = match,
            dominantColorHex = dominantColorHex,
            isLowMemoryDevice = isLowMemoryDevice,
            isDesktopPlatform = isDesktopPlatform
        )
        val line1 = BasicSuggestionProcessor.toAnnotatedString(
            suggestionText = match.displayText,
            typedQuery = typedQuery,
            matchKind = SuggestionMatchKind.ENTITY
        )
        val line2 = getSuggestionDescription(match)
        val index1Based = indexInGroup0Based + 1

        val cdSupplier: () -> String = {
            if (totalInGroup > 0) {
                BasicSuggestionProcessor.buildContentDescription(
                    textLine1 = line1.text,
                    textLine2 = line2,
                    suggestionKind = OmniboxSuggestionKind.SEARCH,
                    indexInGroup1Based = index1Based,
                    totalInGroup = totalInGroup,
                    header = headerTitle
                )
            } else {
                if (line2 != null) "${line1.text}, $line2" else line1.text
            }
        }

        val model = ProcessedSuggestionModel(
            textLine1 = line1,
            textLine2 = line2,
            textLine2DisplayType = TextLine2ContentDisplayType.DESCRIPTION,
            textLine2ColorType = OmniboxColorType.COLOR_SUGGEST_HINT_TEXT,
            wrapLine1 = false,
            wrapLine2 = false,
            iconKind = SuggestionIconKind.ENTITY_FAVICON,
            iconAllowTint = false,
            shouldFetchFavicon = false,
            showRefineButton = true,
            offerReviewsChip = BasicSuggestionProcessor.shouldOfferReviewsChip(
                title = match.displayText,
                subtitle = line2,
                matchKind = SuggestionMatchKind.ENTITY
            ),
            contentDescriptionSupplier = cdSupplier
        )

        return ProcessedEntitySuggestion(
            model = model,
            thumbnailUrl = normalizedThumb,
            dominantColorArgb = dominantColor,
            fallbackIcon = fallback,
            useLargeDecorationIcon = true,
            useRoundedDecorationCorners = true
        )
    }
}
