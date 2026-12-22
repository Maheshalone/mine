package com.gravity.browser.omnibox.suggestions

import androidx.compose.ui.unit.dp
import com.gravity.browser.omnibox.styles.BrandedColorScheme
import com.gravity.browser.omnibox.styles.OmniboxResourceProvider
import com.gravity.browser.omnibox.styles.SemanticColorUtils
import com.gravity.browser.omnibox.suggestions.action.ActionChipsTokens
import com.gravity.browser.omnibox.suggestions.basic.BasicSuggestionProcessor
import com.gravity.browser.omnibox.suggestions.basic.MatchSpan
import com.gravity.browser.omnibox.suggestions.basic.SuggestionIconKind
import com.gravity.browser.omnibox.suggestions.basic.SuggestionMatchKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Material3OmniboxParityTest {

    @Test
    fun semanticColorUtils_matchesExactMaterial3HexTokens() {
        // Light mode GM3 tokens
        assertEquals(0xFFF0F4F9.toInt(), SemanticColorUtils.getSurfaceContainer(isDark = false))
        assertEquals(0xFFFFFFFF.toInt(), SemanticColorUtils.getSurfaceBright(isDark = false))
        assertEquals(0xFFE9EEF6.toInt(), SemanticColorUtils.getSurfaceContainerHigh(isDark = false))
        assertEquals(0xFF1F1F1F.toInt(), SemanticColorUtils.getOnSurface(isDark = false))
        assertEquals(0xFF444746.toInt(), SemanticColorUtils.getOnSurfaceVariant(isDark = false))
        assertEquals(0xFF747775.toInt(), SemanticColorUtils.getOutline(isDark = false))

        // Dark mode M3 tokens
        assertEquals(0xFF1F1F1F.toInt(), SemanticColorUtils.getSurfaceContainer(isDark = true))
        assertEquals(0xFF28292A.toInt(), SemanticColorUtils.getSurfaceBright(isDark = true))
        assertEquals(0xFF28292A.toInt(), SemanticColorUtils.getSurfaceContainerHigh(isDark = true))
        assertEquals(0xFFE3E3E3.toInt(), SemanticColorUtils.getOnSurface(isDark = true))
        assertEquals(0xFFC4C7C5.toInt(), SemanticColorUtils.getOnSurfaceVariant(isDark = true))
        assertEquals(0xFF8E918F.toInt(), SemanticColorUtils.getOutline(isDark = true))
    }

    @Test
    fun semanticColorUtils_fullChromiumMethods_matchThemeBrowserUi() {
        // Light mode Theme.BrowserUI.Light semantic getters
        assertEquals(0xFFFFFFFF.toInt(), SemanticColorUtils.getDefaultBgColor(isDark = false))
        assertEquals(0xFFF8FAFD.toInt(), SemanticColorUtils.getColorSurfaceBright(isDark = false))
        assertEquals(0xFFF0F4F9.toInt(), SemanticColorUtils.getColorSurfaceContainer(isDark = false))
        assertEquals(0xFFE9EEF6.toInt(), SemanticColorUtils.getColorSurfaceContainerHigh(isDark = false))
        assertEquals(0xFFDDE3EA.toInt(), SemanticColorUtils.getColorSurfaceContainerHighest(isDark = false))
        assertEquals(0xFF1F1F1F.toInt(), SemanticColorUtils.getDefaultTextColor(isDark = false))
        assertEquals(0xFF444746.toInt(), SemanticColorUtils.getDefaultTextColorSecondary(isDark = false))
        assertEquals(0xFF1F1F1F.toInt(), SemanticColorUtils.getDefaultIconColor(isDark = false))
        assertEquals(0xFF444746.toInt(), SemanticColorUtils.getDefaultIconColorSecondary(isDark = false))
        assertEquals(0xFFFFFFFF.toInt(), SemanticColorUtils.getToolbarBackgroundPrimary(isDark = false))
        assertEquals(0xFFF0F4F9.toInt(), SemanticColorUtils.getCardBackgroundColor(isDark = false))
        assertEquals(0xFFF0F4F9.toInt(), SemanticColorUtils.getNavigationBubbleBackgroundColor(isDark = false))
        assertEquals(0xFFE9EEF6.toInt(), SemanticColorUtils.getSettingsBackgroundColor(isDark = false))
        assertEquals(0xFFF8FAFD.toInt(), SemanticColorUtils.getSettingsContainerBackgroundColor(isDark = false))
        assertEquals(0xFFF8FAFD.toInt(), SemanticColorUtils.getMenuBgColor(isDark = false))
        assertEquals(0xFFE9EEF6.toInt(), SemanticColorUtils.getFloatingSnackbarBackgroundColor(isDark = false))
        assertEquals(0xFFDDE3EA.toInt(), SemanticColorUtils.getMenuHighlightColor(isDark = false))
        assertEquals(0xFFC2E7FF.toInt(), SemanticColorUtils.getChipBgSelectedColor(isDark = false))
        assertEquals(0xFFC4C7C5.toInt(), SemanticColorUtils.getColorOutlineVariant(isDark = false))
        assertEquals(0xFFD3E3FD.toInt(), SemanticColorUtils.getColorPrimaryContainer(isDark = false))
        assertEquals(0xFF041E49.toInt(), SemanticColorUtils.getColorOnPrimaryContainer(isDark = false))

        // Dark mode Theme.BrowserUI.Dark semantic getters
        assertEquals(0xFF1F1F1F.toInt(), SemanticColorUtils.getCardBackgroundColor(isDark = true))
        assertEquals(0xFF28292A.toInt(), SemanticColorUtils.getDefaultBgColor(isDark = true))
        assertEquals(0xFFE3E3E3.toInt(), SemanticColorUtils.getDefaultTextColor(isDark = true))
        assertEquals(0xFFC4C7C5.toInt(), SemanticColorUtils.getDefaultIconColorSecondary(isDark = true))
    }

    @Test
    fun omniboxResourceProvider_delegatesToSemanticColorUtils() {
        val light = OmniboxResourceProvider(BrandedColorScheme.APP_DEFAULT)
        assertEquals(SemanticColorUtils.LIGHT_SURFACE_CONTAINER, light.getSuggestionsDropdownBackgroundColor())
        assertEquals(SemanticColorUtils.LIGHT_SURFACE, light.getStandardSuggestionBackgroundColor())
        assertEquals(SemanticColorUtils.LIGHT_SURFACE_CONTAINER_HIGH, light.getSearchBarBackgroundColor(isFocused = false))
        assertEquals(SemanticColorUtils.LIGHT_SURFACE, light.getSearchBarBackgroundColor(isFocused = true))
        assertEquals(SemanticColorUtils.LIGHT_ON_SURFACE, light.getSuggestionPrimaryTextColor())
        assertEquals(SemanticColorUtils.LIGHT_ON_SURFACE_VARIANT, light.getSuggestionSecondaryTextColor())
        assertEquals(SemanticColorUtils.LIGHT_ON_SURFACE_VARIANT, light.getPrimaryIconTintColor())
        assertEquals(SemanticColorUtils.LIGHT_OUTLINE, light.getActionChipBorderColor())
        assertNotNull(light.toBaseSuggestionColorScheme().chipBorderColor)

        val dark = OmniboxResourceProvider(BrandedColorScheme.INCOGNITO)
        assertEquals(SemanticColorUtils.DARK_SURFACE_CONTAINER, dark.getSuggestionsDropdownBackgroundColor())
        assertEquals(SemanticColorUtils.DARK_SURFACE, dark.getStandardSuggestionBackgroundColor())
        assertEquals(SemanticColorUtils.DARK_SURFACE_CONTAINER_HIGH, dark.getSearchBarBackgroundColor())
        assertEquals(SemanticColorUtils.DARK_ON_SURFACE, dark.getSuggestionPrimaryTextColor())
        assertEquals(SemanticColorUtils.DARK_ON_SURFACE_VARIANT, dark.getSuggestionSecondaryTextColor())
        assertEquals(SemanticColorUtils.DARK_OUTLINE, dark.getActionChipBorderColor())
    }

    @Test
    fun basicSuggestionProcessor_boldsCompletionAndKeepsTypedPrefixNormal() {
        // Screenshot 1: "doomsday clock" with query "Doomsday"
        assertEquals(
            listOf(
                MatchSpan(0, 8, isBold = false),
                MatchSpan(8, 14, isBold = true)
            ),
            BasicSuggestionProcessor.computeMatchSpans(
                suggestionText = "doomsday clock",
                typedQuery = "Doomsday",
                matchKind = SuggestionMatchKind.SEARCH_SUGGEST
            )
        )

        // Screenshot 2: "hindi" with query "hi"
        assertEquals(
            listOf(
                MatchSpan(0, 2, isBold = false),
                MatchSpan(2, 5, isBold = true)
            ),
            BasicSuggestionProcessor.computeMatchSpans(
                suggestionText = "hindi",
                typedQuery = "hi",
                matchKind = SuggestionMatchKind.SEARCH_SUGGEST
            )
        )

        // Screenshot 3: history match "realme 17 ultra" with query "realme"
        assertEquals(
            listOf(
                MatchSpan(0, 6, isBold = false),
                MatchSpan(6, 15, isBold = true)
            ),
            BasicSuggestionProcessor.computeMatchSpans(
                suggestionText = "realme 17 ultra",
                typedQuery = "realme",
                matchKind = SuggestionMatchKind.SEARCH_HISTORY
            )
        )

        // Exact typed echo is never bolded
        assertEquals(
            listOf(MatchSpan(0, 8, isBold = false)),
            BasicSuggestionProcessor.computeMatchSpans(
                suggestionText = "Doomsday",
                typedQuery = "Doomsday",
                matchKind = SuggestionMatchKind.SEARCH_WHAT_YOU_TYPED
            )
        )
    }

    @Test
    fun basicSuggestionProcessor_iconRefineAndReviewChipRules() {
        assertEquals(
            SuggestionIconKind.HISTORY,
            BasicSuggestionProcessor.classifySuggestionIcon(SuggestionMatchKind.SEARCH_HISTORY)
        )
        assertEquals(
            SuggestionIconKind.SEARCH,
            BasicSuggestionProcessor.classifySuggestionIcon(SuggestionMatchKind.SEARCH_SUGGEST)
        )
        assertEquals(
            SuggestionIconKind.GLOBE,
            BasicSuggestionProcessor.classifySuggestionIcon(SuggestionMatchKind.URL_WHAT_YOU_TYPED)
        )
        assertEquals(
            SuggestionIconKind.ENTITY_FAVICON,
            BasicSuggestionProcessor.classifySuggestionIcon(
                SuggestionMatchKind.SEARCH_SUGGEST,
                hasEntityImage = true
            )
        )

        // Row 0 exact echo hides refine arrow (Screenshot 1 "Doomsday")
        assertFalse(
            BasicSuggestionProcessor.shouldShowRefineButton(
                matchKind = SuggestionMatchKind.SEARCH_WHAT_YOU_TYPED,
                typedQuery = "Doomsday",
                suggestionText = "Doomsday"
            )
        )
        assertTrue(
            BasicSuggestionProcessor.shouldShowRefineButton(
                matchKind = SuggestionMatchKind.SEARCH_SUGGEST,
                typedQuery = "Doomsday",
                suggestionText = "doomsday clock"
            )
        )
        assertTrue(
            BasicSuggestionProcessor.shouldShowRefineButton(
                matchKind = SuggestionMatchKind.SEARCH_HISTORY,
                typedQuery = "realme",
                suggestionText = "realme 17 ultra"
            )
        )

        // Reviews action chip eligibility (Screenshot 2)
        assertTrue(
            BasicSuggestionProcessor.shouldOfferReviewsChip(
                title = "high court of telangana",
                subtitle = "High Court for the State of Telangana",
                matchKind = SuggestionMatchKind.SEARCH_SUGGEST
            )
        )
        assertTrue(
            BasicSuggestionProcessor.shouldOfferReviewsChip(
                title = "Higgsfield Inc.",
                subtitle = "Company",
                matchKind = SuggestionMatchKind.ENTITY
            )
        )
        assertFalse(
            BasicSuggestionProcessor.shouldOfferReviewsChip(
                title = "hi",
                subtitle = null,
                matchKind = SuggestionMatchKind.SEARCH_WHAT_YOU_TYPED
            )
        )
    }

    @Test
    fun actionChipsTokens_matchChromiumOutlinedSpecs() {
        assertEquals(8.dp, ActionChipsTokens.CornerRadius)
        assertEquals(1.dp, ActionChipsTokens.BorderWidth)
        assertEquals(36.dp, ActionChipsTokens.ChipVisualHeight)
    }

    @Test
    fun groupedCardCornersAndGap_matchChromiumDimensXmlSpecs() {
        assertEquals(56.dp, com.gravity.browser.omnibox.styles.OmniboxResourceTokens.LocationBarHeight)
        assertEquals(8.dp, com.gravity.browser.omnibox.styles.OmniboxResourceTokens.LocationBarVerticalMargin)
        assertEquals(0.dp, com.gravity.browser.omnibox.styles.OmniboxResourceTokens.MinSpaceAboveWindowBottom)
        assertEquals(0.dp, com.gravity.browser.omnibox.styles.OmniboxResourceTokens.DropdownPaddingTop)
        assertEquals(8.dp, com.gravity.browser.omnibox.styles.OmniboxResourceTokens.DropdownPaddingBottom)
        assertEquals(6.dp, com.gravity.browser.omnibox.styles.OmniboxResourceTokens.DropdownElevation)
        assertEquals(0.dp, com.gravity.browser.omnibox.styles.OmniboxResourceTokens.DropdownToolbarOverlap)
        assertEquals(8.dp, com.gravity.browser.omnibox.styles.OmniboxResourceTokens.SuggestionContentVerticalPadding)
        assertEquals(8.dp, com.gravity.browser.omnibox.styles.OmniboxResourceTokens.SideSpacingSmallest)
        assertEquals(22.dp, com.gravity.browser.omnibox.styles.OmniboxResourceTokens.DividerHorizontalPadding)
        assertEquals(12.dp, com.gravity.browser.omnibox.styles.OmniboxResourceTokens.DividerVerticalPadding)
        assertEquals(24.dp, com.gravity.browser.omnibox.styles.OmniboxResourceTokens.SuggestionOuterCornerRadius)
        assertEquals(0.dp, com.gravity.browser.omnibox.styles.OmniboxResourceTokens.SuggestionInnerCornerRadius)
        assertEquals(1.dp, com.gravity.browser.omnibox.styles.OmniboxResourceTokens.SuggestionCardGap)
        assertEquals(24.dp, com.gravity.browser.omnibox.suggestions.base.BaseSuggestionViewConstants.OuterCornerRadius)
        assertEquals(0.dp, com.gravity.browser.omnibox.suggestions.base.BaseSuggestionViewConstants.InnerCornerRadius)
        assertEquals(8.dp, com.gravity.browser.omnibox.suggestions.base.BaseSuggestionViewConstants.VerticalPadding)
        assertEquals(14.dp, com.gravity.browser.omnibox.suggestions.base.BaseSuggestionViewConstants.StartPadding)
        assertEquals(10.dp, com.gravity.browser.omnibox.suggestions.base.BaseSuggestionViewConstants.DecorationToContentGap)
        assertEquals(4.dp, com.gravity.browser.omnibox.suggestions.base.BaseSuggestionViewConstants.EndPadding)
        assertEquals(48.dp, com.gravity.browser.omnibox.suggestions.base.BaseSuggestionViewConstants.ActionButtonSize)
        assertEquals(52.dp, com.gravity.browser.omnibox.suggestions.base.BaseSuggestionViewConstants.DefaultActionChipLeadIn)
    }

    @Test
    fun basicSuggestionProcessor_fullChromiumIconAndMatchRules() {
        // IconType mapping parity
        assertEquals(
            SuggestionIconKind.HISTORY,
            BasicSuggestionProcessor.getFallbackIconFromIconType(
                com.gravity.browser.omnibox.suggestions.basic.SuggestionIconType.HISTORY
            )
        )
        assertEquals(
            SuggestionIconKind.TRENDING,
            BasicSuggestionProcessor.getFallbackIconFromIconType(
                com.gravity.browser.omnibox.suggestions.basic.SuggestionIconType.TRENDING
            )
        )
        assertEquals(
            SuggestionIconKind.SPARKLE,
            BasicSuggestionProcessor.getFallbackIconFromIconType(
                com.gravity.browser.omnibox.suggestions.basic.SuggestionIconType.SEARCH_LOOP_WITH_SPARKLE
            )
        )
        assertEquals(
            SuggestionIconKind.TAB,
            BasicSuggestionProcessor.getFallbackIconFromIconType(
                com.gravity.browser.omnibox.suggestions.basic.SuggestionIconType.TAB
            )
        )

        // Subtype 143 -> TRENDING, VOICE_SUGGEST -> VOICE_MIC, PERSONALIZED -> HISTORY
        assertEquals(
            SuggestionIconKind.TRENDING,
            BasicSuggestionProcessor.getFallbackIconFromMatchTypeAndSubtypes(
                SuggestionMatchKind.SEARCH_SUGGEST,
                setOf(BasicSuggestionProcessor.SUBTYPE_TRENDS)
            )
        )
        assertEquals(
            SuggestionIconKind.VOICE_MIC,
            BasicSuggestionProcessor.getFallbackIconFromMatchTypeAndSubtypes(
                SuggestionMatchKind.VOICE_SUGGEST,
                emptySet()
            )
        )
        assertEquals(
            SuggestionIconKind.HISTORY,
            BasicSuggestionProcessor.getFallbackIconFromMatchTypeAndSubtypes(
                SuggestionMatchKind.SEARCH_SUGGEST_PERSONALIZED,
                emptySet()
            )
        )

        // Document suggestions keep untinted multi-color icon and suppress favicon fetch
        val docMatch = com.gravity.browser.omnibox.suggestions.basic.BasicAutocompleteMatch(
            displayText = "Project Spec",
            url = "https://docs.google.com/1",
            matchKind = SuggestionMatchKind.DOCUMENT_SUGGESTION,
            documentType = com.gravity.browser.omnibox.suggestions.basic.SuggestionDocumentType.DRIVE_DOCS
        )
        val (docIcon, docAllowTint) = BasicSuggestionProcessor.resolveIcon(docMatch)
        assertEquals(SuggestionIconKind.DOCUMENT_DOCS, docIcon)
        assertFalse(docAllowTint)
        assertFalse(BasicSuggestionProcessor.shouldFetchFavicon(docMatch))

        // Bookmarked navigation shows star icon and suppresses favicon fetch
        val bookmarkMatch = com.gravity.browser.omnibox.suggestions.basic.BasicAutocompleteMatch(
            displayText = "example.com",
            url = "https://example.com",
            matchKind = SuggestionMatchKind.NAVSUGGEST,
            isBookmarked = true
        )
        val (bmIcon, _) = BasicSuggestionProcessor.resolveIcon(bookmarkMatch)
        assertEquals(SuggestionIconKind.STAR_BOOKMARK, bmIcon)
        assertFalse(BasicSuggestionProcessor.shouldFetchFavicon(bookmarkMatch))

        // Plain non-bookmarked nav suggestion DOES fetch favicon and puts description on line 1, URL on line 2
        val navMatch = com.gravity.browser.omnibox.suggestions.basic.BasicAutocompleteMatch(
            displayText = "example.com",
            description = "Example Domain",
            url = "https://example.com",
            matchKind = SuggestionMatchKind.NAVSUGGEST
        )
        assertTrue(BasicSuggestionProcessor.shouldFetchFavicon(navMatch))
        val navModel = BasicSuggestionProcessor.populateModel(
            match = navMatch,
            typedQuery = "ex",
            isDesktopPlatform = false,
            indexInGroup0Based = 0,
            totalInGroup = 3,
            headerTitle = "Recent"
        )
        assertEquals("Example Domain", navModel.textLine1.text)
        assertEquals("example.com", navModel.textLine2)
        assertEquals(
            com.gravity.browser.omnibox.suggestions.basic.TextLine2ContentDisplayType.URL,
            navModel.textLine2DisplayType
        )
        assertEquals(
            "Example Domain, example.com, navigation, 1 of 3 in Recent",
            navModel.contentDescriptionSupplier()
        )

        // Entity suggestion keeps title on line 1 and subtitle on line 2
        val entityMatch = com.gravity.browser.omnibox.suggestions.basic.BasicAutocompleteMatch(
            displayText = "Google",
            description = "google.com",
            url = "https://www.google.com",
            matchKind = SuggestionMatchKind.ENTITY,
            hasEntityImage = true
        )
        val entityModel = BasicSuggestionProcessor.populateModel(entityMatch, typedQuery = "")
        assertEquals("Google", entityModel.textLine1.text)
        assertEquals("google.com", entityModel.textLine2)
        assertEquals(
            com.gravity.browser.omnibox.suggestions.basic.TextLine2ContentDisplayType.DESCRIPTION,
            entityModel.textLine2DisplayType
        )

        // Desktop merges line 1 and line 2 with em-dash separator
        val desktopModel = BasicSuggestionProcessor.populateModel(
            match = navMatch,
            typedQuery = "",
            isDesktopPlatform = true
        )
        assertEquals("Example Domain — example.com", desktopModel.textLine1.text)
        assertEquals(null, desktopModel.textLine2)

        // Takeover action separator and swap
        assertEquals(
            "Title - Subtitle",
            BasicSuggestionProcessor.getTakeoverActionSuggestedQuery("Title", "Subtitle", false)
        )
        assertEquals(
            "Subtitle - Title",
            BasicSuggestionProcessor.getTakeoverActionSuggestedQuery("Title", "Subtitle", true)
        )
    }
}
