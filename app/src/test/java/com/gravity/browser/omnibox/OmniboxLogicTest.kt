package com.gravity.browser.omnibox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests verifying Gravity Browser's Kotlin port of Chromium's
 * [AiModeButtonState] state derivation and [OmniboxViewUtil] helpers used by
 * [AutocompleteEditText].
 */
class OmniboxLogicTest {

    @Test
    fun computeAiModeButtonState_coversAllFiveChromiumStates() {
        // 0. HIDDEN when AI Mode is disabled or target is DISABLED
        assertEquals(
            AiModeButtonState.HIDDEN,
            computeAiModeButtonState(
                fulfillmentTarget = QueryFulfillmentTarget.SRP,
                requestType = OmniboxRequestType.SEARCH,
                hasText = false,
                hasAttachments = false,
                isAiModeEnabled = false
            )
        )
        assertEquals(
            AiModeButtonState.HIDDEN,
            computeAiModeButtonState(
                fulfillmentTarget = QueryFulfillmentTarget.DISABLED,
                requestType = OmniboxRequestType.SEARCH,
                hasText = true,
                hasAttachments = false
            )
        )
        // 0. HIDDEN on direct URL input in standard search mode
        assertEquals(
            AiModeButtonState.HIDDEN,
            computeAiModeButtonState(
                fulfillmentTarget = QueryFulfillmentTarget.DIRECT_URL,
                requestType = OmniboxRequestType.SEARCH,
                hasText = true,
                hasAttachments = false
            )
        )
        // 0. HIDDEN when a Site Search chip is active
        assertEquals(
            AiModeButtonState.HIDDEN,
            computeAiModeButtonState(
                fulfillmentTarget = QueryFulfillmentTarget.SRP,
                requestType = OmniboxRequestType.SEARCH,
                hasText = true,
                hasAttachments = false,
                hasSiteSearchChip = true
            )
        )

        // 1. VISIBLE_INACTIVE: conventional search, empty input
        assertEquals(
            AiModeButtonState.VISIBLE_INACTIVE,
            computeAiModeButtonState(
                fulfillmentTarget = QueryFulfillmentTarget.SRP,
                requestType = OmniboxRequestType.SEARCH,
                hasText = false,
                hasAttachments = false
            )
        )

        // 2. VISIBLE_ACTIVE: AI Mode with nothing to submit
        assertEquals(
            AiModeButtonState.VISIBLE_ACTIVE,
            computeAiModeButtonState(
                fulfillmentTarget = QueryFulfillmentTarget.AI_MODE,
                requestType = OmniboxRequestType.AI_MODE,
                hasText = false,
                hasAttachments = false
            )
        )

        // 3. VISIBLE_ACTIVE_SEND: AI Mode with text or attachments
        assertEquals(
            AiModeButtonState.VISIBLE_ACTIVE_SEND,
            computeAiModeButtonState(
                fulfillmentTarget = QueryFulfillmentTarget.AI_MODE,
                requestType = OmniboxRequestType.AI_MODE,
                hasText = true,
                hasAttachments = false
            )
        )
        assertEquals(
            AiModeButtonState.VISIBLE_ACTIVE_SEND,
            computeAiModeButtonState(
                fulfillmentTarget = QueryFulfillmentTarget.AI_MODE,
                requestType = OmniboxRequestType.IMAGE_GENERATION,
                hasText = false,
                hasAttachments = true
            )
        )

        // 4. VISIBLE_INACTIVE_SEND: SRP query with entered text or attachments
        assertEquals(
            AiModeButtonState.VISIBLE_INACTIVE_SEND,
            computeAiModeButtonState(
                fulfillmentTarget = QueryFulfillmentTarget.SRP,
                requestType = OmniboxRequestType.SEARCH,
                hasText = true,
                hasAttachments = false
            )
        )
        assertEquals(
            AiModeButtonState.VISIBLE_INACTIVE_SEND,
            computeAiModeButtonState(
                fulfillmentTarget = QueryFulfillmentTarget.SRP,
                requestType = OmniboxRequestType.SEARCH,
                hasText = false,
                hasAttachments = true
            )
        )
    }

    @Test
    fun resolveAiModeButtonAction_mapsEachStateAccurately() {
        assertEquals(AiModeButtonAction.None, resolveAiModeButtonAction(AiModeButtonState.HIDDEN))
        assertEquals(AiModeButtonAction.EnterAiMode, resolveAiModeButtonAction(AiModeButtonState.VISIBLE_INACTIVE))
        assertEquals(AiModeButtonAction.ExitAiMode, resolveAiModeButtonAction(AiModeButtonState.VISIBLE_ACTIVE))
        assertEquals(AiModeButtonAction.SubmitAiMode, resolveAiModeButtonAction(AiModeButtonState.VISIBLE_ACTIVE_SEND))
        assertEquals(AiModeButtonAction.EnterAiModeAndSubmit, resolveAiModeButtonAction(AiModeButtonState.VISIBLE_INACTIVE_SEND))
    }

    @Test
    fun sanitizeTextForPaste_stripsControlsAndCollapsesWhitespace() {
        assertEquals("hello world", OmniboxViewUtil.sanitizeTextForPaste("  hello\n\t  world\r\n "))
        assertEquals("clean", OmniboxViewUtil.sanitizeTextForPaste("\u0000\u0007clean\u007F"))
        assertEquals(
            "https://chromium.org/omnibox",
            OmniboxViewUtil.sanitizeTextForPaste("https://chromium.org/omnibox\nignored trailer")
        )
        assertEquals("", OmniboxViewUtil.sanitizeTextForPaste("   \n\t  "))
    }

    @Test
    fun computeInlineAutocomplete_matchesCaseInsensitivePrefix() {
        assertEquals("hromium.org", OmniboxViewUtil.computeInlineAutocomplete("C", "chromium.org"))
        assertEquals("ub.com", OmniboxViewUtil.computeInlineAutocomplete("gith", "github.com"))
        assertNull(OmniboxViewUtil.computeInlineAutocomplete("", "github.com"))
        assertNull(OmniboxViewUtil.computeInlineAutocomplete("github.com", "github.com"))
        assertNull(OmniboxViewUtil.computeInlineAutocomplete("reddit", "github.com"))
    }

    @Test
    fun looksLikeDirectUrl_distinguishesUrlsFromQueries() {
        assertTrue(OmniboxViewUtil.looksLikeDirectUrl("https://developer.android.com"))
        assertTrue(OmniboxViewUtil.looksLikeDirectUrl("github.com/chromium"))
        assertTrue(OmniboxViewUtil.looksLikeDirectUrl("about:blank"))
        assertFalse(OmniboxViewUtil.looksLikeDirectUrl("best android browser"))
        assertFalse(OmniboxViewUtil.looksLikeDirectUrl("weather today"))
        assertFalse(OmniboxViewUtil.looksLikeDirectUrl("v1.0"))
    }

    @Test
    fun detectSiteSearchTrigger_recognizesChromiumStyleKeywords() {
        val youtube = OmniboxViewUtil.detectSiteSearchTrigger("@youtube ")
        assertNotNull(youtube)
        assertEquals("YouTube", youtube?.displayLabel)
        assertNull(OmniboxViewUtil.detectSiteSearchTrigger("@youtube"))
        assertNull(OmniboxViewUtil.detectSiteSearchTrigger("youtube "))
        assertNull(OmniboxViewUtil.detectSiteSearchTrigger("@unknown "))
    }
}
