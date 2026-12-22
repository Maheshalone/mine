package com.gravity.browser.omnibox

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gravity.browser.omnibox.status.LocationStatusView
import com.gravity.browser.toolbar.HairlineBehavior
import com.gravity.browser.toolbar.locationBarBackground
import com.gravity.browser.ui.theme.BrowserAccentBlue
import com.gravity.browser.ui.theme.InterFontFamily
import kotlin.math.max
import kotlin.math.min

/**
 * Port of Chromium's `org.chromium.chrome.browser.omnibox.fusebox.Fusebox.FuseboxState`.
 */
enum class FuseboxState {
    DISABLED,
    COLLAPSED,
    EXPANDED
}

/**
 * Dimension tokens mirroring `LocationBarPhone.java`.
 */
object LocationBarPhoneConstants {
    val CenteringEdgeSpace: Dp = 12.dp
    val UrlCenteringSafetyMargin: Dp = 4.dp
    val MinUrlWidth: Dp = 64.dp
    val NonCenteredUrlBarEndPadding: Dp = 4.dp
    val OptionalButtonUrlGap: Dp = 8.dp
    val PillHeight: Dp = 44.dp
    val PillCornerRadius: Dp = 22.dp
    val StatusIconSize: Dp = 16.dp
    val StatusToUrlGap: Dp = 6.dp
}

/** Horizontal alignment matching `LocationBarPhone.updateUrlBarAlignmentAndGravity()`. */
enum class UrlBarHorizontalAlignment {
    CENTER,
    START
}

/** Result of `LocationBarPhone.updateUrlBarWidth()` calculation. */
data class LocationBarCenteringMetrics(
    val isCenteringApplied: Boolean,
    val fitsInCenteringSpace: Boolean,
    val alignment: UrlBarHorizontalAlignment,
    val horizontalScrollingEnabled: Boolean,
    val resetScrollToZero: Boolean,
    val finalUrlWidthPx: Int,
    val urlBarEndPaddingPx: Int,
    val maxUrlWidthPx: Int
)

/** Clip window computed by `LocationBarPhone.drawChild()` when an optional chip overlaps the URL. */
data class OptionalButtonClipWindow(
    val shouldClip: Boolean,
    val leftPx: Int,
    val rightPx: Int
)

/**
 * Pure Kotlin port of Chromium's `LocationBarPhone.java` centering, alignment, scrolling,
 * and optional-button clip calculations.
 */
object LocationBarPhoneRules {

    /**
     * Port of `LocationBarPhone.shouldCenterUrlAndStatus()`.
     */
    fun shouldCenterUrlAndStatus(
        isToolbarUiRefactorEnabled: Boolean,
        urlHasFocus: Boolean,
        isRegularTabContext: Boolean,
        isNtpUrl: Boolean
    ): Boolean {
        if (!isToolbarUiRefactorEnabled) return false
        if (urlHasFocus) return false
        if (!isRegularTabContext) return false
        return !isNtpUrl
    }

    /**
     * Port of `LocationBarPhone.updateUrlBarWidth()` and `updateUrlBarCenteringProperties()`.
     */
    fun computeCenteringMetrics(
        shouldCenter: Boolean,
        totalWidthPx: Int,
        backButtonWidthPx: Int,
        optionalButtonWidthPx: Int,
        statusViewWidthPx: Int,
        centeringSpacePx: Int,
        minUrlWidthPx: Int,
        urlTextWidthPx: Int,
        urlPaddingStartPx: Int,
        urlPaddingEndPx: Int,
        safetyMarginPx: Int,
        nonCenteredUrlBarEndPaddingPx: Int,
        currentScrollX: Int = 0
    ): LocationBarCenteringMetrics {
        if (!shouldCenter) {
            return LocationBarCenteringMetrics(
                isCenteringApplied = false,
                fitsInCenteringSpace = false,
                alignment = UrlBarHorizontalAlignment.START,
                horizontalScrollingEnabled = true,
                resetScrollToZero = false,
                finalUrlWidthPx = 0,
                urlBarEndPaddingPx = nonCenteredUrlBarEndPaddingPx,
                maxUrlWidthPx = max(0, totalWidthPx - backButtonWidthPx - optionalButtonWidthPx - statusViewWidthPx)
            )
        }

        val buttonSpace = max(max(backButtonWidthPx, optionalButtonWidthPx), centeringSpacePx)
        val maxComponentWidth = max(0, totalWidthPx - 2 * buttonSpace)
        val maxUrlWidth = max(minUrlWidthPx, maxComponentWidth - statusViewWidthPx)
        val desiredUrlWidth = max(0, urlTextWidthPx + urlPaddingStartPx + urlPaddingEndPx + safetyMarginPx)
        val fits = desiredUrlWidth <= maxUrlWidth
        val finalUrlWidth = if (fits) {
            desiredUrlWidth
        } else {
            min(maxUrlWidth, max(minUrlWidthPx, desiredUrlWidth))
        }

        return LocationBarCenteringMetrics(
            isCenteringApplied = true,
            fitsInCenteringSpace = fits,
            alignment = if (fits) UrlBarHorizontalAlignment.CENTER else UrlBarHorizontalAlignment.START,
            horizontalScrollingEnabled = !fits,
            resetScrollToZero = fits && currentScrollX != 0,
            finalUrlWidthPx = finalUrlWidth,
            urlBarEndPaddingPx = 0,
            maxUrlWidthPx = maxUrlWidth
        )
    }

    /**
     * Port of `LocationBarPhone.drawChild()` clip rect preventing URL text from colliding with
     * an overlapping optional action button/chip in both LTR and RTL.
     */
    fun computeOptionalButtonClipWindow(
        parentWidthPx: Int,
        urlBarLeftPx: Int,
        urlBarRightPx: Int,
        optionalButtonLeftPx: Int,
        optionalButtonRightPx: Int,
        optionalButtonVisible: Boolean,
        gapPx: Int,
        isRtl: Boolean
    ): OptionalButtonClipWindow {
        if (!optionalButtonVisible) {
            return OptionalButtonClipWindow(shouldClip = false, leftPx = 0, rightPx = parentWidthPx)
        }
        val chipEdge = if (isRtl) optionalButtonRightPx else optionalButtonLeftPx
        val coversUrl = if (isRtl) chipEdge > urlBarLeftPx else chipEdge < urlBarRightPx
        if (!coversUrl) {
            return OptionalButtonClipWindow(shouldClip = false, leftPx = 0, rightPx = parentWidthPx)
        }
        return if (isRtl) {
            OptionalButtonClipWindow(
                shouldClip = true,
                leftPx = (chipEdge + gapPx).coerceIn(0, parentWidthPx),
                rightPx = parentWidthPx
            )
        } else {
            OptionalButtonClipWindow(
                shouldClip = true,
                leftPx = 0,
                rightPx = (chipEdge - gapPx).coerceIn(0, parentWidthPx)
            )
        }
    }

    /**
     * Returns whether an optional button/URL bar click should delegate directly to the URL bar
     * (`LocationBarPhone.performClick` / `performLongClick`).
     */
    fun shouldDelegateClickToUrlBar(isCenteringApplied: Boolean): Boolean = isCenteringApplied

    /** Returns the end-constraint target matching `LocationBarPhone.setCenteringUrlAndStatusConstraints`. */
    fun endConstraintTargetForFusebox(state: FuseboxState): String =
        if (state == FuseboxState.EXPANDED) "delete_button" else "action_buttons_segment"
}

/**
 * Jetpack Compose implementation of Chromium's `LocationBarPhone`:
 * - Centers the `StatusView` (HTTPS lock / HTTP globe) + `UrlBar` clump symmetrically when
 *   unfocused on regular web pages (`LocationBarPhoneRules.shouldCenterUrlAndStatus()`).
 * - Automatically falls back to start-aligned elided text when the URL exceeds the centering budget.
 * - Clips URL rendering short of the trailing optional button (Share) by `OptionalButtonUrlGap`
 *   in both LTR and RTL layouts (`LocationBarPhone.drawChild()`).
 * - Delegates tap (open omnibox) and long-press (inline URL edit) across the entire pill when centered.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LocationBarPhone(
    displayUrl: String,
    fullUrl: String,
    isEditingAddress: Boolean,
    addressInput: String,
    backgroundColor: Color,
    primaryInk: Color,
    subtleInk: Color,
    addressFocusRequester: FocusRequester,
    onPillClick: () -> Unit,
    onPillLongClick: () -> Unit,
    onAddressInputChange: (String) -> Unit,
    onSubmitAddress: (String) -> Unit,
    onClearOrCancelEdit: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
    isToolbarUiRefactorEnabled: Boolean = true,
    isNtpUrl: Boolean = false,
    isRegularTabContext: Boolean = true,
    fuseboxState: FuseboxState = FuseboxState.COLLAPSED,
    hairlineBehavior: HairlineBehavior = HairlineBehavior.NONE,
    standbyBorderColor: Color = Color.Transparent
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val textMeasurer = rememberTextMeasurer()

    val urlStyle = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        letterSpacing = (-0.1).sp,
        color = primaryInk
    )

    val securityLevel = remember(fullUrl) {
        OmniboxUrlEmphasizer.resolveSecurityLevelForUrl(fullUrl)
    }
    val isSecureHttps = securityLevel == ConnectionSecurityLevel.SECURE
    val useDarkFg = (0.2126f * primaryInk.red + 0.7152f * primaryInk.green + 0.0722f * primaryInk.blue) < 0.5f
    val emphasizedUrl = remember(displayUrl, securityLevel, primaryInk, subtleInk, useDarkFg) {
        val dangerColor = if (useDarkFg) Color(0xFFD93025) else Color(0xFFF28B82)
        val secureColor = if (useDarkFg) Color(0xFF188038) else Color(0xFF81C995)
        OmniboxUrlEmphasizer.buildEmphasizedAnnotatedString(
            urlString = displayUrl,
            securityLevel = securityLevel,
            emphasizeScheme = true,
            nonEmphasizedColor = subtleInk,
            emphasizedColor = primaryInk,
            dangerColor = dangerColor,
            secureColor = secureColor
        )
    }
    val shouldCenter = LocationBarPhoneRules.shouldCenterUrlAndStatus(
        isToolbarUiRefactorEnabled = isToolbarUiRefactorEnabled,
        urlHasFocus = isEditingAddress,
        isRegularTabContext = isRegularTabContext,
        isNtpUrl = isNtpUrl
    )

    var optionalButtonWidthPx by remember { mutableIntStateOf(0) }
    var statusViewWidthPx by remember { mutableIntStateOf(0) }

    val measuredUrlTextWidthPx = remember(displayUrl, urlStyle) {
        textMeasurer.measure(text = displayUrl, style = urlStyle, maxLines = 1).size.width
    }

    val shape = RoundedCornerShape(LocationBarPhoneConstants.PillCornerRadius)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(LocationBarPhoneConstants.PillHeight)
            .clip(shape)
            .locationBarBackground(
                backgroundColor = backgroundColor,
                cornerRadius = LocationBarPhoneConstants.PillCornerRadius,
                hairlineBehavior = hairlineBehavior,
                standbyColor = standbyBorderColor
            )
            .combinedClickable(
                onClick = {
                    if (LocationBarPhoneRules.shouldDelegateClickToUrlBar(shouldCenter) || !isEditingAddress) {
                        onPillClick()
                    }
                },
                onLongClick = {
                    if (LocationBarPhoneRules.shouldDelegateClickToUrlBar(shouldCenter) || !isEditingAddress) {
                        onPillLongClick()
                    }
                }
            )
            .testTag("web_address_bar"),
        shape = shape,
        color = Color.Transparent
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val totalWidthPx = with(density) { maxWidth.roundToPx() }
            val centeringSpacePx = with(density) { LocationBarPhoneConstants.CenteringEdgeSpace.roundToPx() }
            val minUrlWidthPx = with(density) { LocationBarPhoneConstants.MinUrlWidth.roundToPx() }
            val safetyMarginPx = with(density) { LocationBarPhoneConstants.UrlCenteringSafetyMargin.roundToPx() }
            val nonCenteredEndPadPx = with(density) { LocationBarPhoneConstants.NonCenteredUrlBarEndPadding.roundToPx() }
            val gapPx = with(density) { LocationBarPhoneConstants.OptionalButtonUrlGap.roundToPx() }
            val fallbackOptionalWidthPx = with(density) { 48.dp.roundToPx() }
            val effectiveOptionalWidthPx = optionalButtonWidthPx.takeIf { it > 0 } ?: fallbackOptionalWidthPx

            val metrics = LocationBarPhoneRules.computeCenteringMetrics(
                shouldCenter = shouldCenter,
                totalWidthPx = totalWidthPx,
                backButtonWidthPx = 0,
                optionalButtonWidthPx = effectiveOptionalWidthPx,
                statusViewWidthPx = statusViewWidthPx,
                centeringSpacePx = centeringSpacePx,
                minUrlWidthPx = minUrlWidthPx,
                urlTextWidthPx = measuredUrlTextWidthPx,
                urlPaddingStartPx = 0,
                urlPaddingEndPx = 0,
                safetyMarginPx = safetyMarginPx,
                nonCenteredUrlBarEndPaddingPx = nonCenteredEndPadPx
            )

            if (!isEditingAddress) {
                val clipWindow = LocationBarPhoneRules.computeOptionalButtonClipWindow(
                    parentWidthPx = totalWidthPx,
                    urlBarLeftPx = 0,
                    urlBarRightPx = totalWidthPx,
                    optionalButtonLeftPx = if (isRtl) 0 else (totalWidthPx - effectiveOptionalWidthPx),
                    optionalButtonRightPx = if (isRtl) effectiveOptionalWidthPx else totalWidthPx,
                    optionalButtonVisible = true,
                    gapPx = gapPx,
                    isRtl = isRtl
                )

                // Status + URL clump (clipped cleanly short of the trailing optional Share button)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            if (clipWindow.shouldClip) {
                                clipRect(
                                    left = clipWindow.leftPx.toFloat(),
                                    top = 0f,
                                    right = clipWindow.rightPx.toFloat(),
                                    bottom = size.height
                                ) {
                                    this@drawWithContent.drawContent()
                                }
                            } else {
                                drawContent()
                            }
                        },
                    contentAlignment = if (metrics.isCenteringApplied && metrics.fitsInCenteringSpace) {
                        Alignment.Center
                    } else {
                        Alignment.CenterStart
                    }
                ) {
                    val startPad = if (metrics.isCenteringApplied && metrics.fitsInCenteringSpace) {
                        0.dp
                    } else {
                        14.dp
                    }
                    val endPad = if (metrics.isCenteringApplied && metrics.fitsInCenteringSpace) {
                        0.dp
                    } else {
                        with(density) { (effectiveOptionalWidthPx + gapPx).toDp() }
                    }
                    Row(
                        modifier = Modifier
                            .padding(start = startPad, end = endPad),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        // StatusView indicator (HTTPS lock / warning / globe + optional verbose status & separator)
                        val statusDangerColor = if (useDarkFg) Color(0xFFD93025) else Color(0xFFF28B82)
                        val statusSeparatorColor = if (useDarkFg) Color(0x1F000000) else Color(0x2EFFFFFF)
                        LocationStatusView(
                            securityLevel = securityLevel,
                            urlString = fullUrl,
                            iconTint = subtleInk,
                            verboseTextColor = primaryInk,
                            dangerColor = statusDangerColor,
                            separatorColor = statusSeparatorColor,
                            modifier = Modifier.onSizeChanged { statusViewWidthPx = it.width }
                        )
                        Spacer(modifier = Modifier.width(LocationBarPhoneConstants.StatusToUrlGap))
                        Text(
                            text = emphasizedUrl,
                            style = urlStyle,
                            textAlign = if (metrics.alignment == UrlBarHorizontalAlignment.CENTER) {
                                TextAlign.Center
                            } else {
                                TextAlign.Start
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .widthIn(max = with(density) { metrics.maxUrlWidthPx.coerceAtLeast(1).toDp() })
                                .testTag("location_bar_url_text")
                        )
                    }
                }

                // Trailing optional action button inside the pill (Share)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .onSizeChanged { optionalButtonWidthPx = it.width },
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = onShareClick,
                        modifier = Modifier
                            .testTag("web_share_button")
                            .semantics { contentDescription = "Share page" }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = primaryInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                // Expanded editing state (matches FuseboxState.EXPANDED -> delete_button target)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = addressInput,
                        onValueChange = onAddressInputChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            color = primaryInk
                        ),
                        cursorBrush = SolidColor(BrowserAccentBlue),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                            onGo = { onSubmitAddress(addressInput) }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(addressFocusRequester)
                            .testTag("web_address_input")
                    )
                    IconButton(
                        onClick = onClearOrCancelEdit,
                        modifier = Modifier
                            .semantics { contentDescription = "Clear address" }
                            .testTag("location_bar_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = subtleInk,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
