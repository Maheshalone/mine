package com.gravity.browser.omnibox

import androidx.annotation.IntDef

/**
 * Port of Chromium's `org.chromium.chrome.browser.omnibox.AiModeButtonState`.
 *
 * How the AI Mode button (the activation chip) is presented. The state is never stored as a
 * source of truth; it is derived from where the query will be fulfilled, the autocomplete request
 * type, and whether there is content to submit. See [computeAiModeButtonState].
 */
@IntDef(
    AiModeButtonState.HIDDEN,
    AiModeButtonState.VISIBLE_INACTIVE,
    AiModeButtonState.VISIBLE_ACTIVE,
    AiModeButtonState.VISIBLE_ACTIVE_SEND,
    AiModeButtonState.VISIBLE_INACTIVE_SEND
)
@Retention(AnnotationRetention.SOURCE)
annotation class AiModeButtonStateDef

object AiModeButtonState {
    /** The button is not shown. */
    const val HIDDEN = 0

    /** Conventional search; clicking the button enters AI Mode. */
    const val VISIBLE_INACTIVE = 1

    /** AI Mode with nothing to submit; clicking the button returns to conventional search. */
    const val VISIBLE_ACTIVE = 2

    /** AI Mode with text or attachments; clicking the button submits the query. */
    const val VISIBLE_ACTIVE_SEND = 3

    /**
     * Query fulfilled on the SRP with entered text or attachments; shown unpressed with a send
     * arrow. Clicking the button enters AI Mode and submits the query.
     */
    const val VISIBLE_INACTIVE_SEND = 4
}

/**
 * Where the current omnibox query will be fulfilled when submitted.
 */
enum class QueryFulfillmentTarget {
    /** Standard Search Results Page (e.g. conventional Google search). */
    SRP,

    /** AI Mode fulfillment (e.g. `udm=50`). */
    AI_MODE,

    /** Direct URL navigation to a website (hides the AI Mode chip). */
    DIRECT_URL,

    /** AI Mode is unavailable or disabled for this context. */
    DISABLED
}

/**
 * Autocomplete request type matching Chromium's active compose / request state.
 */
enum class OmniboxRequestType {
    SEARCH,
    AI_MODE,
    ASK_PAGE,
    IMAGE_GENERATION,
    CANVAS
}

/**
 * Exact click action corresponding to each [AiModeButtonState] value.
 */
sealed class AiModeButtonAction {
    data object None : AiModeButtonAction()
    data object EnterAiMode : AiModeButtonAction()
    data object ExitAiMode : AiModeButtonAction()
    data object SubmitAiMode : AiModeButtonAction()
    data object EnterAiModeAndSubmit : AiModeButtonAction()
}

/**
 * Pure derivation matching Chromium's `LocationBarMediator#computeAiModeButtonState()`.
 *
 * The AI Mode button state is intentionally never stored as mutable state — it is recomputed
 * whenever the fulfillment target, request type, text, or attachments change.
 */
@AiModeButtonStateDef
fun computeAiModeButtonState(
    fulfillmentTarget: QueryFulfillmentTarget,
    requestType: OmniboxRequestType,
    hasText: Boolean,
    hasAttachments: Boolean,
    isAiModeEnabled: Boolean = true,
    hasSiteSearchChip: Boolean = false
): Int {
    if (!isAiModeEnabled || fulfillmentTarget == QueryFulfillmentTarget.DISABLED) {
        return AiModeButtonState.HIDDEN
    }
    if (hasSiteSearchChip) {
        return AiModeButtonState.HIDDEN
    }

    val hasContentToSubmit = hasText || hasAttachments
    val isAiRequest = requestType == OmniboxRequestType.AI_MODE ||
        requestType == OmniboxRequestType.ASK_PAGE ||
        requestType == OmniboxRequestType.IMAGE_GENERATION ||
        requestType == OmniboxRequestType.CANVAS

    if (fulfillmentTarget == QueryFulfillmentTarget.DIRECT_URL && !isAiRequest) {
        return AiModeButtonState.HIDDEN
    }

    return when {
        isAiRequest || fulfillmentTarget == QueryFulfillmentTarget.AI_MODE -> {
            if (hasContentToSubmit) {
                AiModeButtonState.VISIBLE_ACTIVE_SEND
            } else {
                AiModeButtonState.VISIBLE_ACTIVE
            }
        }
        fulfillmentTarget == QueryFulfillmentTarget.SRP -> {
            if (hasContentToSubmit) {
                AiModeButtonState.VISIBLE_INACTIVE_SEND
            } else {
                AiModeButtonState.VISIBLE_INACTIVE
            }
        }
        else -> AiModeButtonState.HIDDEN
    }
}

/**
 * Maps a derived [AiModeButtonState] to the exact action invoked when the user taps the chip.
 */
fun resolveAiModeButtonAction(@AiModeButtonStateDef state: Int): AiModeButtonAction = when (state) {
    AiModeButtonState.VISIBLE_INACTIVE -> AiModeButtonAction.EnterAiMode
    AiModeButtonState.VISIBLE_ACTIVE -> AiModeButtonAction.ExitAiMode
    AiModeButtonState.VISIBLE_ACTIVE_SEND -> AiModeButtonAction.SubmitAiMode
    AiModeButtonState.VISIBLE_INACTIVE_SEND -> AiModeButtonAction.EnterAiModeAndSubmit
    else -> AiModeButtonAction.None
}
