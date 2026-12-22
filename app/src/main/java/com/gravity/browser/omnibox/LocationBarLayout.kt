package com.gravity.browser.omnibox

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * Port of Chromium's `Fusebox.FuseboxLayoutMode`.
 */
enum class FuseboxLayoutMode {
    COMPACT,
    EXPANDED,
    POPOVER
}

/**
 * Dimension tokens mirroring `LocationBarLayout.java` and its XML dimens.
 */
object LocationBarLayoutConstants {
    /** `@dimen/location_bar_minimalistic_ui_threshold` */
    val MinimalisticUiThreshold: Dp = 200.dp

    /** `@dimen/location_bar_icon_starting_padding` */
    val IconStartingPadding: Dp = 14.dp

    /** `@dimen/location_bar_url_action_offset` */
    val UrlActionEndOffsetDefault: Dp = 4.dp

    /** `@dimen/location_bar_url_action_offset_ntp` */
    val UrlActionEndOffsetNtp: Dp = 8.dp

    /** `@dimen/fusebox_compact_activation_chip_min_width_required` */
    val MinWidthForExpandedActivationChip: Dp = 240.dp

    /** `@dimen/location_bar_status_icon_holding_space_size` */
    val StatusIconHoldingSpaceSize: Dp = 24.dp

    /** `@dimen/fake_search_box_start_padding` */
    val FakeSearchBoxStartPadding: Dp = 16.dp

    /** `@dimen/fake_search_box_start_padding_legacy` */
    val FakeSearchBoxStartPaddingLegacy: Dp = 12.dp
}

/**
 * Requested visibility flags for URL action container buttons (`LocationBarLayout.java`).
 */
data class LocationBarActionVisibilityRequest(
    val showUrlButtons: Boolean = true,
    val showDeleteButton: Boolean = false,
    val showMicButton: Boolean = false,
    val showLensButton: Boolean = false,
    val showZoomButton: Boolean = false,
    val showInstallButton: Boolean = false,
    val showNavigateButton: Boolean = false,
    @AiModeButtonStateDef val aiModeButtonState: Int = AiModeButtonState.HIDDEN
)

/**
 * Resolved visibility flags after narrow-window gating (`checkUrlContainerWidth` + `setButtonVisibility`).
 */
data class ResolvedLocationBarActions(
    val hidingForNarrowWindow: Boolean,
    val deleteVisible: Boolean,
    val micVisible: Boolean,
    val lensVisible: Boolean,
    val zoomVisible: Boolean,
    val installVisible: Boolean,
    val navigateVisible: Boolean,
    val activationChipVisible: Boolean,
    val activationChipActivated: Boolean
)

/**
 * Derived visual state for `mActivationChip` matching `ACTIVATION_CHIP_STATES` and
 * `ACTIVATION_CHIP_CONTENT_STATES` in `LocationBarLayout.java`.
 */
data class ActivationChipVisualState(
    val isVisible: Boolean,
    val isActivated: Boolean,
    val isHovered: Boolean,
    val isCompact: Boolean,
    val containerColorArgb: Int,
    val contentColorArgb: Int
)

/**
 * Pure Kotlin port of Chromium's `org.chromium.chrome.browser.omnibox.LocationBarLayout`.
 */
object LocationBarLayoutRules {

    /** Port of `LocationBarLayout.checkUrlContainerWidth()`. */
    fun shouldHideActionContainerForNarrowWindow(
        locationBarWidthPx: Int,
        minimalisticUiThresholdPx: Int
    ): Boolean = locationBarWidthPx in 1 until minimalisticUiThresholdPx

    /** Port of `LocationBarLayout.setButtonVisibility()` and `setAiModeButtonState()`. */
    fun resolveActionVisibility(
        request: LocationBarActionVisibilityRequest,
        locationBarWidthPx: Int,
        minimalisticUiThresholdPx: Int
    ): ResolvedLocationBarActions {
        val hidingForNarrow = shouldHideActionContainerForNarrowWindow(
            locationBarWidthPx = locationBarWidthPx,
            minimalisticUiThresholdPx = minimalisticUiThresholdPx
        )
        val allowButtons = request.showUrlButtons && !hidingForNarrow
        val state = request.aiModeButtonState
        return ResolvedLocationBarActions(
            hidingForNarrowWindow = hidingForNarrow,
            deleteVisible = allowButtons && request.showDeleteButton,
            micVisible = allowButtons && request.showMicButton,
            lensVisible = allowButtons && request.showLensButton,
            zoomVisible = allowButtons && request.showZoomButton,
            installVisible = allowButtons && request.showInstallButton,
            navigateVisible = allowButtons && request.showNavigateButton,
            activationChipVisible = allowButtons && state != AiModeButtonState.HIDDEN,
            activationChipActivated = state == AiModeButtonState.VISIBLE_ACTIVE ||
                state == AiModeButtonState.VISIBLE_ACTIVE_SEND
        )
    }

    /**
     * Port of `LocationBarLayout.updateStartPadding()`.
     */
    fun computeStartPaddingDp(
        isStatusVisible: Boolean,
        isBackButtonVisible: Boolean,
        iconStartingPaddingDp: Float = LocationBarLayoutConstants.IconStartingPadding.value
    ): Float = if (isStatusVisible || isBackButtonVisible) 0f else iconStartingPaddingDp

    /**
     * Port of `LocationBarLayout.updateUrlActionContainerEndMargin()`.
     */
    fun computeUrlActionEndMarginDp(useDefaultMargin: Boolean): Float =
        if (useDefaultMargin) {
            LocationBarLayoutConstants.UrlActionEndOffsetDefault.value
        } else {
            LocationBarLayoutConstants.UrlActionEndOffsetNtp.value
        }

    /**
     * Port of `LocationBarLayout.isUrlBarTextOverflowing()`.
     */
    fun isUrlBarTextOverflowing(
        urlBarWidthPx: Int,
        urlBarTextWidthPx: Int,
        chipCompactWidthDeltaPx: Int,
        isChipCompact: Boolean
    ): Boolean {
        val expandedUrlBarWidth = if (isChipCompact) {
            urlBarWidthPx - chipCompactWidthDeltaPx
        } else {
            urlBarWidthPx
        }
        return urlBarTextWidthPx > expandedUrlBarWidth
    }

    /**
     * Determines whether `mActivationChip` should collapse into compact icon-only mode based on
     * available container width or URL text overflow.
     */
    fun shouldCompactActivationChip(
        locationBarWidthPx: Int,
        minWidthForExpandedPx: Int,
        urlBarWidthPx: Int,
        urlBarTextWidthPx: Int,
        chipCompactWidthDeltaPx: Int,
        currentlyCompact: Boolean
    ): Boolean {
        if (locationBarWidthPx in 1 until minWidthForExpandedPx) return true
        return isUrlBarTextOverflowing(
            urlBarWidthPx = urlBarWidthPx,
            urlBarTextWidthPx = urlBarTextWidthPx,
            chipCompactWidthDeltaPx = chipCompactWidthDeltaPx,
            isChipCompact = currentlyCompact
        )
    }

    /**
     * Port of `LocationBarLayout.updateActivationChipVisuals()` state matrix
     * (`ACTIVATION_CHIP_STATES` & `ACTIVATION_CHIP_CONTENT_STATES`).
     */
    fun resolveActivationChipVisualState(
        @AiModeButtonStateDef state: Int,
        isIncognito: Boolean,
        isHovered: Boolean,
        isCompact: Boolean
    ): ActivationChipVisualState {
        val isVisible = state != AiModeButtonState.HIDDEN
        val isActivated = state == AiModeButtonState.VISIBLE_ACTIVE ||
            state == AiModeButtonState.VISIBLE_ACTIVE_SEND

        val containerColor = if (isIncognito) {
            when {
                isActivated && isHovered -> 0xFF9AC0FA.toInt()
                isActivated -> 0xFF8AB4F8.toInt()
                isHovered -> 0xFF42474F.toInt()
                else -> 0xFF353940.toInt()
            }
        } else {
            when {
                isActivated && isHovered -> 0xFF1765CC.toInt()
                isActivated -> 0xFF1A73E8.toInt()
                isHovered -> 0xFFDCE4EC.toInt()
                else -> 0xFFE6ECF0.toInt()
            }
        }

        val contentColor = if (isIncognito) {
            if (isActivated) 0xFF102A43.toInt() else 0xFFE8EAED.toInt()
        } else {
            if (isActivated) 0xFFFFFFFF.toInt() else 0xFF1F1F1F.toInt()
        }

        return ActivationChipVisualState(
            isVisible = isVisible,
            isActivated = isActivated,
            isHovered = isHovered,
            isCompact = isCompact,
            containerColorArgb = containerColor,
            contentColorArgb = contentColor
        )
    }

    /**
     * Port of `LocationBarLayout.getUrlBarTranslationXForFocusAndScrollAnimationOnNtp()`.
     */
    fun computeNtpUrlBarTranslationXPx(
        isSearchEngineStatusIconVisible: Boolean,
        isNtpUrl: Boolean,
        isOnTablet: Boolean,
        urlHasFocus: Boolean,
        statusIconWidthPx: Int,
        holdingSpaceSizePx: Int,
        doesDefaultSearchEngineHaveLogo: Boolean,
        fakeSearchBoxStartPaddingPx: Int,
        ntpSearchBoxScrollFraction: Float,
        urlFocusChangeFraction: Float,
        isRtl: Boolean
    ): Float {
        val isNtpOnPhone = isSearchEngineStatusIconVisible && isNtpUrl && !isOnTablet
        val isScrollingOnNtpOnPhone = !urlHasFocus && isNtpOnPhone
        var translationX = 0f

        if (isScrollingOnNtpOnPhone) {
            translationX -= (statusIconWidthPx - holdingSpaceSizePx).toFloat()
        }
        if (isNtpOnPhone && doesDefaultSearchEngineHaveLogo) {
            translationX += (fakeSearchBoxStartPaddingPx - holdingSpaceSizePx).toFloat()
        }

        val percent = max(ntpSearchBoxScrollFraction, urlFocusChangeFraction).coerceIn(0f, 1f)
        val result = translationX * (1f - percent)
        return if (isRtl) -result else result
    }
}
