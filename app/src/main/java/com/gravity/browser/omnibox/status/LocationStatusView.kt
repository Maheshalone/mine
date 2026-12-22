package com.gravity.browser.omnibox.status

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.R
import com.gravity.browser.omnibox.ConnectionSecurityLevel
import com.gravity.browser.omnibox.ConnectionSecurityLevelDef
import com.gravity.browser.ui.theme.InterFontFamily

/**
 * Exact dimension tokens mirroring Chromium's `res/layout/location_status.xml`.
 */
object LocationStatusConstants {
    /** `@dimen/location_bar_status_separator_width` */
    val SeparatorWidth: Dp = 1.dp

    /** `location_bar_verbose_status_separator` height (`24dp`). */
    val SeparatorHeight: Dp = 24.dp

    /** `@dimen/location_bar_status_extra_padding` */
    val ExtraSpaceWidth: Dp = 8.dp

    /** `location_bar_verbose_status` end padding (`8dp`). */
    val VerboseStatusEndPadding: Dp = 8.dp

    val StatusIconSize: Dp = 16.dp
}

/** Resolved verbose-status presentation derived from Chromium's `ConnectionSecurityLevel`. */
data class LocationStatusState(
    val showVerboseStatus: Boolean,
    val showSeparatorAndSpace: Boolean,
    val isSecureIcon: Boolean,
    val isDangerIcon: Boolean,
    val verboseLabelRes: Int?
)

/**
 * Pure Kotlin status presentation rules mirroring `location_status.xml`:
 * the verbose label, separator (`1dp x 24dp`), and extra trailing `Space` are always
 * shown or hidden together as a single unit.
 */
object LocationStatusRules {
    fun resolveStatusState(
        @ConnectionSecurityLevelDef securityLevel: Int,
        urlString: String
    ): LocationStatusState {
        val isInternal = urlString.startsWith("chrome://", ignoreCase = true) ||
            urlString.startsWith("about:", ignoreCase = true)
        return when {
            securityLevel == ConnectionSecurityLevel.DANGEROUS -> LocationStatusState(
                showVerboseStatus = true,
                showSeparatorAndSpace = true,
                isSecureIcon = false,
                isDangerIcon = true,
                verboseLabelRes = R.string.location_status_not_secure
            )
            securityLevel == ConnectionSecurityLevel.SECURE -> LocationStatusState(
                showVerboseStatus = false,
                showSeparatorAndSpace = false,
                isSecureIcon = true,
                isDangerIcon = false,
                verboseLabelRes = null
            )
            isInternal -> LocationStatusState(
                showVerboseStatus = true,
                showSeparatorAndSpace = true,
                isSecureIcon = false,
                isDangerIcon = false,
                verboseLabelRes = R.string.location_status_internal
            )
            else -> LocationStatusState(
                showVerboseStatus = false,
                showSeparatorAndSpace = false,
                isSecureIcon = false,
                isDangerIcon = false,
                verboseLabelRes = null
            )
        }
    }
}

/**
 * Jetpack Compose port of Chromium's `res/layout/location_status.xml`
 * (`org.chromium.chrome.browser.omnibox.status.StatusView`):
 *
 * - Merged into a single focusable accessibility group (`semantics(mergeDescendants = true)`)
 * - `@layout/location_status_icon` (lock / warning / globe)
 * - `@+id/location_bar_verbose_status` (shown for `DANGEROUS` / internal URLs)
 * - `@+id/location_bar_verbose_status_separator` (`1.dp x 24.dp`, shown/hidden with verbose status)
 * - `@+id/location_bar_verbose_status_extra_space` (`8.dp`, shown/hidden with verbose status)
 */
@Composable
fun LocationStatusView(
    @ConnectionSecurityLevelDef securityLevel: Int,
    urlString: String,
    iconTint: Color,
    verboseTextColor: Color,
    dangerColor: Color,
    separatorColor: Color,
    modifier: Modifier = Modifier
) {
    val state = LocationStatusRules.resolveStatusState(securityLevel, urlString)
    val iconVector = when {
        state.isDangerIcon -> Icons.Rounded.WarningAmber
        state.isSecureIcon -> Icons.Rounded.Lock
        else -> Icons.Rounded.Public
    }
    val iconDesc = stringResource(
        if (state.isSecureIcon) R.string.location_status_secure_desc
        else R.string.location_status_info_desc
    )
    val effectiveTint = if (state.isDangerIcon) dangerColor else iconTint

    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .testTag("location_bar_status"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = iconVector,
            contentDescription = iconDesc,
            tint = effectiveTint,
            modifier = Modifier
                .size(LocationStatusConstants.StatusIconSize)
                .testTag("location_bar_status_icon")
        )

        if (state.showVerboseStatus && state.verboseLabelRes != null) {
            Text(
                text = stringResource(state.verboseLabelRes),
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                color = if (state.isDangerIcon) dangerColor else verboseTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(
                        start = 6.dp,
                        end = LocationStatusConstants.VerboseStatusEndPadding
                    )
                    .testTag("location_bar_verbose_status")
            )
        }

        // Separator and trailing extra space are shown/hidden together with verbose status
        if (state.showSeparatorAndSpace) {
            Box(
                modifier = Modifier
                    .width(LocationStatusConstants.SeparatorWidth)
                    .height(LocationStatusConstants.SeparatorHeight)
                    .background(separatorColor)
                    .testTag("location_bar_verbose_status_separator")
            )
            Spacer(
                modifier = Modifier
                    .width(LocationStatusConstants.ExtraSpaceWidth)
                    .testTag("location_bar_verbose_status_extra_space")
            )
        }
    }
}
