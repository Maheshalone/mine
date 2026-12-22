package com.gravity.browser.omnibox.fusebox

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gravity.browser.R

/** Dimension tokens mirroring Chromium's `drive_consent_dialog.xml`. */
object DriveConsentDialogConstants {
    /** `@dimen/drive_consent_dialog_content_inset` */
    val ContentInset: Dp = 24.dp
    val SpinnerSize: Dp = 36.dp
    val SpinnerStrokeWidth: Dp = 3.dp
}

/**
 * Jetpack Compose port of Chromium's `res/layout/drive_consent_dialog.xml`:
 * - Root `FrameLayout` padded by `@dimen/drive_consent_dialog_content_inset`
 * - `@+id/drive_consent_loading_overlay` (clickable full-bounds scrim blocking interaction)
 * - `@+id/drive_consent_spinner` (centered `LoadingView` spinner)
 */
@Composable
fun DriveConsentDialogOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier,
    scrimColor: Color = Color(0x66FFFFFF),
    spinnerColor: Color = MaterialTheme.colorScheme.primary
) {
    if (!visible) return

    val loadingDesc = stringResource(R.string.drive_consent_loading_desc)

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("drive_consent_dialog")
    ) {
        // @+id/drive_consent_loading_overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(DriveConsentDialogConstants.ContentInset)
                .testTag("drive_consent_loading_overlay")
        ) {
            // @+id/drive_consent_spinner
            CircularProgressIndicator(
                color = spinnerColor,
                strokeWidth = DriveConsentDialogConstants.SpinnerStrokeWidth,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(DriveConsentDialogConstants.SpinnerSize)
                    .semantics {
                        contentDescription = loadingDesc
                        liveRegion = LiveRegionMode.Polite
                    }
                    .testTag("drive_consent_spinner")
            )
        }
    }
}
