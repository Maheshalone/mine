package com.gravity.browser.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.gravity.browser.omnibox.styles.SemanticColorUtils

private val ExactLightColorScheme = lightColorScheme(
    primary = BrowserAccentBlue,
    onPrimary = BrowserPureWhite,
    primaryContainer = BrowserAccentBlueSoft,
    onPrimaryContainer = BrowserAccentBlueOnSoft,
    secondary = BrowserInkSecondary,
    onSecondary = BrowserPureWhite,
    secondaryContainer = Color(SemanticColorUtils.LIGHT_SECONDARY_CONTAINER),
    onSecondaryContainer = Color(SemanticColorUtils.LIGHT_ON_SECONDARY_CONTAINER),
    tertiary = GoogleGreen,
    onTertiary = BrowserPureWhite,
    background = BrowserPureWhite,
    onBackground = BrowserInkPrimary,
    surface = BrowserPureWhite,
    onSurface = BrowserInkPrimary,
    surfaceVariant = Color(0xFFE1E3E1),
    onSurfaceVariant = BrowserInkSecondary,
    surfaceBright = BrowserChromiumBg,
    surfaceDim = Color(SemanticColorUtils.LIGHT_SURFACE_DIM),
    surfaceContainerLowest = BrowserPureWhite,
    surfaceContainerLow = BrowserChromiumBg,
    surfaceContainer = BrowserSurfaceSubtle,
    surfaceContainerHigh = BrowserSearchPillBg,
    surfaceContainerHighest = Color(SemanticColorUtils.LIGHT_SURFACE_CONTAINER_HIGHEST),
    outline = Color(SemanticColorUtils.LIGHT_OUTLINE),
    outlineVariant = Color(SemanticColorUtils.LIGHT_OUTLINE_VARIANT),
    error = Color(SemanticColorUtils.LIGHT_ERROR)
)

private val BrowserShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun QuickBrowseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ExactLightColorScheme,
        typography = BrowserTypography,
        shapes = BrowserShapes,
        content = content
    )
}
