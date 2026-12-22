package com.gravity.browser.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.omnibox.OmniboxRequestType
import com.gravity.browser.omnibox.QueryFulfillmentTarget
import com.gravity.browser.omnibox.computeAiModeButtonState
import com.gravity.browser.toolbar.ToolbarPhoneLayout
import com.gravity.browser.ui.components.AiModeActivationChip
import com.gravity.browser.ui.components.ExtensionsPuzzleIcon
import com.gravity.browser.ui.components.GoogleGIcon
import com.gravity.browser.ui.theme.InterFontFamily
import com.gravity.browser.ui.theme.PlusJakartaSansFamily

/* ==================== Exact Screenshot Palette Tokens ==================== */

val IncognitoPageBg = Color(0xFF131415)
val IncognitoBottomBarBg = Color(0xFF202225)
val IncognitoBottomBarBorder = Color(0xFF2E3033)
private val IncognitoSearchPillBg = Color(0xFF35373A)
private val IncognitoSearchText = Color(0xFFC8CACD)
private val IncognitoIconLight = Color(0xFFECEEF0)
private val IncognitoBadgeCircle = Color(0xFFE8EAED)
private val IncognitoTitleInk = Color(0xFFECEEF0)
private val IncognitoBodyInk = Color(0xFFC8CACD)
private val IncognitoLinkBlue = Color(0xFF8AB4F8)
private val IncognitoCardBg = Color(0xFF1E2023)

/**
 * Pixel-exact Chromium Incognito top bar + scrollable new tab page
 * matching Screenshot 1 (`image_9fa79f2c.png`) and Screenshot 2 (`image_a7a58e92.png`).
 */
@Composable
fun IncognitoTopOmniboxBar(
    onSearchClick: () -> Unit,
    onMoreClick: () -> Unit,
    tabCount: Int = 1,
    onAiModeClick: () -> Unit = onSearchClick,
    onOpenTabsClick: () -> Unit = {},
    onNewTabClick: (() -> Unit)? = null,
    onExtensionsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    ToolbarPhoneLayout(
        backgroundColor = IncognitoPageBg,
        iconTint = IncognitoIconLight,
        tabCount = tabCount,
        showHomeButton = false,
        showBackButton = false,
        showTabSwitcherButton = true,
        onOpenTabsClick = onOpenTabsClick,
        onNewTabClick = onNewTabClick,
        onMenuClick = onMoreClick,
        tabSwitcherTestTag = "incognito_tab_switcher_button",
        menuButtonTestTag = "incognito_more_button",
        modifier = modifier,
        optionalButton = {
            IconButton(
                onClick = onExtensionsClick,
                modifier = Modifier
                    .testTag("incognito_extensions_button")
                    .semantics { contentDescription = "Extensions" }
            ) {
                ExtensionsPuzzleIcon(
                    tint = IncognitoIconLight,
                    size = 23.dp
                )
            }
        },
        locationBarContent = {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(role = Role.Button, onClick = onSearchClick)
                    .testTag("incognito_search_pill"),
                shape = RoundedCornerShape(22.dp),
                color = IncognitoSearchPillBg
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GoogleGIcon(size = 24.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Ask Google or type URL",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.5.sp,
                        color = IncognitoSearchText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    AiModeActivationChip(
                        state = computeAiModeButtonState(
                            fulfillmentTarget = QueryFulfillmentTarget.SRP,
                            requestType = OmniboxRequestType.SEARCH,
                            hasText = false,
                            hasAttachments = false,
                            isAiModeEnabled = true
                        ),
                        isIncognito = true,
                        onClick = onAiModeClick
                    )
                }
            }
        }
    )
}

@Composable
fun IncognitoNewTabContent(
    onLearnMoreClick: () -> Unit,
    onCookieHelpClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(IncognitoPageBg)
            .verticalScroll(scrollState)
            .padding(horizontal = 32.dp)
            .testTag("incognito_new_tab_content"),
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(modifier = Modifier.height(34.dp))

        // Circular white badge with crisp black hat & glasses glyph
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(IncognitoBadgeCircle),
            contentAlignment = Alignment.Center
        ) {
            IncognitoHatGlassesIcon(
                tint = IncognitoPageBg,
                size = 46.dp
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "You\u2019ve gone Incognito",
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 23.sp,
            lineHeight = 29.sp,
            letterSpacing = (-0.2).sp,
            color = IncognitoTitleInk
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Others who use this device won\u2019t see your activity, so you can browse more privately. This won\u2019t change how data is collected by websites that you visit and the services that they use, including Google. Downloads, bookmarks and reading list items will be saved.",
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.5.sp,
            color = IncognitoBodyInk
        )

        Spacer(modifier = Modifier.height(26.dp))

        // "Chromium won't save:" section
        Text(
            text = buildAnnotatedString {
                append("Chromium ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = IncognitoTitleInk)) {
                    append("won\u2019t save")
                }
                append(":")
            },
            fontFamily = InterFontFamily,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = IncognitoBodyInk
        )
        Spacer(modifier = Modifier.height(4.dp))
        IncognitoBulletItem("Your browsing history")
        IncognitoBulletItem("Cookies and site data")
        IncognitoBulletItem("Information entered in forms")

        Spacer(modifier = Modifier.height(24.dp))

        // "Your activity might still be visible to:" section
        Text(
            text = buildAnnotatedString {
                append("Your activity ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = IncognitoTitleInk)) {
                    append("might still be visible")
                }
                append(" to:")
            },
            fontFamily = InterFontFamily,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = IncognitoBodyInk
        )
        Spacer(modifier = Modifier.height(4.dp))
        IncognitoBulletItem("Websites that you visit")
        IncognitoBulletItem("Your employer or school")
        IncognitoBulletItem("Your Internet service provider")

        Spacer(modifier = Modifier.height(24.dp))

        // Underlined "Learn more" link
        Text(
            text = "Learn more",
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            color = IncognitoLinkBlue,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .clickable(role = Role.Button, onClick = onLearnMoreClick)
                .padding(vertical = 2.dp)
                .testTag("incognito_learn_more_link")
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Bottom rounded card: "Third-party cookies are blocked" (matches Screenshot 2)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = IncognitoCardBg,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("incognito_cookies_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Text(
                    text = "Third-party cookies are blocked",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 17.5.sp,
                    lineHeight = 23.sp,
                    color = IncognitoTitleInk
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = buildAnnotatedString {
                        append("When you\u2019re in Incognito mode, sites can\u2019t use third-party cookies. If a site that relies on these cookies isn\u2019t working, you can ")
                        withStyle(
                            SpanStyle(
                                color = IncognitoLinkBlue,
                                textDecoration = TextDecoration.Underline
                            )
                        ) {
                            append("try giving that site temporary access to third-party cookies")
                        }
                        append(".")
                    },
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.5.sp,
                    lineHeight = 21.5.sp,
                    color = IncognitoBodyInk,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(role = Role.Button, onClick = onCookieHelpClick)
                        .testTag("incognito_cookie_help_link")
                )
            }
        }

        Spacer(modifier = Modifier.height(26.dp))
    }
}

@Composable
private fun IncognitoBulletItem(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "\u2022",
            fontFamily = InterFontFamily,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = IncognitoBodyInk,
            modifier = Modifier.padding(end = 10.dp)
        )
        Text(
            text = text,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = IncognitoBodyInk,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Crisp outlined hat-and-glasses Incognito glyph matching Screenshot 1's circular badge.
 */
@Composable
fun IncognitoHatGlassesIcon(
    tint: Color,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.068f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Hat crown trapezoid with slight dip in the center
        val hat = Path().apply {
            moveTo(w * 0.24f, h * 0.50f)
            lineTo(w * 0.36f, h * 0.16f)
            lineTo(w * 0.50f, h * 0.22f)
            lineTo(w * 0.64f, h * 0.16f)
            lineTo(w * 0.76f, h * 0.50f)
            close()
        }
        drawPath(hat, color = tint, style = stroke)

        // Hat brim line
        drawLine(
            color = tint,
            start = Offset(w * 0.11f, h * 0.50f),
            end = Offset(w * 0.89f, h * 0.50f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )

        // Left & right glasses lenses
        drawCircle(
            color = tint,
            radius = w * 0.135f,
            center = Offset(w * 0.31f, h * 0.72f),
            style = stroke
        )
        drawCircle(
            color = tint,
            radius = w * 0.135f,
            center = Offset(w * 0.69f, h * 0.72f),
            style = stroke
        )

        // Curved nose bridge
        drawArc(
            color = tint,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.43f, h * 0.66f),
            size = Size(w * 0.14f, h * 0.11f),
            style = stroke
        )
    }
}
