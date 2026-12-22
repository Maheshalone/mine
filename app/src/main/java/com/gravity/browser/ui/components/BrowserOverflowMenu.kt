package com.gravity.browser.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.ui.theme.BrowserPureWhite
import com.gravity.browser.ui.theme.InterFontFamily

/* ==================== Exact Measured RGB Hex Colors from User PNGs ==================== */

private val MenuCardSurface = Color(0xFFF5FAFD)
private val MenuCardBorder = Color(0xFFE1E5E8)
private val MenuDividerColor = Color(0xFFDEE3E6)
private val MenuInkPrimary = Color(0xFF171C1F)
private val MenuRowIconInk = Color(0xFF3F494B)
private val MenuTopEnabledIconInk = Color(0xFF080C0F)
private val MenuTopEnabledCircleBg = Color(0xFFE9EEF1)
private val MenuTopDisabledCircleBg = Color(0xFFDADFE2)
private val MenuTopDisabledIconTint = Color(0xFF888D90)
private val MenuDefaultAppBg = Color(0xFF17191C)

/**
 * Pixel-exact Chromium 3-dot overflow menu overlay using exact RGB values,
 * circle diameter/gap/padding ratios, and icon geometry extracted directly
 * from `image_b6597f01.png` and `image_178035ef.png`.
 */
@Composable
fun BrowserOverflowMenuOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    isOnWebPage: Boolean = false,
    isDesktopSite: Boolean = false,
    canGoBack: Boolean = false,
    canGoForward: Boolean = false,
    canDownload: Boolean = false,
    onBackClick: () -> Unit = onDismiss,
    onForwardClick: () -> Unit = onDismiss,
    onReloadClick: () -> Unit = onDismiss,
    onNewTabClick: () -> Unit = onDismiss,
    onNewIncognitoTabClick: () -> Unit = onDismiss,
    onAddTabToGroupClick: () -> Unit = onDismiss,
    onSiteControlsClick: () -> Unit = onDismiss,
    onGravityShieldClick: () -> Unit = onDismiss,
    onFindInPageClick: () -> Unit = onDismiss,
    onRecentTabsClick: () -> Unit = onDismiss,
    onDeleteBrowsingDataClick: () -> Unit = onDismiss,
    onHistoryClick: () -> Unit = onDismiss,
    onDownloadsClick: () -> Unit = onDismiss,
    onShareClick: () -> Unit = onDismiss,
    onAskGeminiClick: () -> Unit = onDismiss,
    onReadingModeClick: () -> Unit = onDismiss,
    onInstallShortcutClick: () -> Unit = onDismiss,
    onToggleDesktopSite: () -> Unit = onDismiss,
    onSettingsClick: () -> Unit = onDismiss,
    onExtensionsClick: () -> Unit = onDismiss,
    hasOtherWindow: Boolean = false,
    onMoveToOtherWindowClick: () -> Unit = onDismiss,
    modifier: Modifier = Modifier
) {
    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (visible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .testTag("overflow_menu_scrim")
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(140)) + scaleIn(
                initialScale = 0.94f,
                transformOrigin = TransformOrigin(0.92f, 0.04f),
                animationSpec = tween(170)
            ),
            exit = fadeOut(animationSpec = tween(110)) + scaleOut(
                targetScale = 0.95f,
                transformOrigin = TransformOrigin(0.92f, 0.04f),
                animationSpec = tween(110)
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 6.dp, end = 6.dp, bottom = 14.dp)
        ) {
            val scrollState = rememberScrollState()

            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .widthIn(min = 278.dp, max = 308.dp)
                    .testTag("overflow_menu_card"),
                shape = RoundedCornerShape(28.dp),
                color = MenuCardSurface,
                shadowElevation = 10.dp,
                border = BorderStroke(0.8.dp, MenuCardBorder)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    var viewportHeightPx by remember { mutableIntStateOf(0) }
                    val density = LocalDensity.current

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { viewportHeightPx = it.height }
                            .verticalScroll(scrollState)
                            .padding(top = 10.dp, bottom = 10.dp)
                    ) {
                        // Top 5 circles scaled mathematically to exact PNG ratios (diam 15.53%, gap 2.75%, sidePad 5.87%)
                        MenuTopActionsRow(
                            canGoBack = canGoBack,
                            canGoForward = canGoForward,
                            canDownload = canDownload,
                            onBackClick = { onDismiss(); onBackClick() },
                            onForwardClick = { onDismiss(); onForwardClick() },
                            onReloadClick = { onDismiss(); onReloadClick() }
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Group 1 (3 items)
                        OverflowMenuItem(
                            label = "New tab",
                            onClick = { onDismiss(); onNewTabClick() },
                            icon = { MenuNewTabIcon() }
                        )
                        OverflowMenuItem(
                            label = "New Incognito tab",
                            onClick = { onDismiss(); onNewIncognitoTabClick() },
                            icon = { MenuIncognitoIcon() }
                        )
                        OverflowMenuItem(
                            label = "Add tab to new group",
                            onClick = { onDismiss(); onAddTabToGroupClick() },
                            icon = { MenuTabGroupAddIcon() }
                        )
                        OverflowMenuItem(
                            label = if (hasOtherWindow) "Move to other window" else "Move to new window",
                            testTag = "overflow_move_to_other_window_item",
                            onClick = { onDismiss(); onMoveToOtherWindowClick() },
                            icon = { MenuNewTabIcon() }
                        )

                        MenuHairlineDivider()

                        // Group 2 (3 items including Site controls)
                        OverflowMenuItem(
                            label = "History",
                            onClick = { onDismiss(); onHistoryClick() },
                            icon = { MenuHistoryIcon() }
                        )
                        OverflowMenuItem(
                            label = "Delete browsing data",
                            onClick = { onDismiss(); onDeleteBrowsingDataClick() },
                            icon = { MenuTrashIcon() }
                        )
                        OverflowMenuItem(
                            label = "Site controls",
                            onClick = { onDismiss(); onSiteControlsClick() },
                            icon = { MenuSiteControlsIcon() }
                        )

                        MenuHairlineDivider()

                        // Group 3 (5 items)
                        OverflowMenuItem(
                            label = "Gravity Shield",
                            testTag = "overflow_gravity_shield_item",
                            onClick = { onDismiss(); onGravityShieldClick() },
                            icon = { MenuShieldIcon() }
                        )
                        OverflowMenuItem(
                            label = "Downloads",
                            onClick = { onDismiss(); onDownloadsClick() },
                            icon = { MenuDownloadsDoneIcon() }
                        )
                        OverflowMenuItem(
                            label = "Bookmarks",
                            onClick = onDismiss,
                            icon = { MenuStarIcon(filled = true, tint = MenuRowIconInk, size = 21.dp) }
                        )
                        OverflowMenuItem(
                            label = "Recent tabs",
                            onClick = { onDismiss(); onRecentTabsClick() },
                            icon = { MenuRecentTabsIcon() }
                        )
                        if (!isOnWebPage) {
                            OverflowMenuItem(
                                label = "Find in page",
                                onClick = { onDismiss(); onFindInPageClick() },
                                icon = { MenuFindInPageIcon() }
                            )
                        }
                        OverflowMenuItem(
                            label = "Open extensions menu",
                            testTag = "overflow_extensions_item",
                            onClick = { onDismiss(); onExtensionsClick() },
                            icon = { MenuExtensionsPuzzleIcon() }
                        )

                        MenuHairlineDivider()

                        // Group 4: exact search/web page extra items (images 0b79665a, 94740473, 789d5112)
                        if (isOnWebPage) {
                            OverflowMenuItem(
                                label = "Share...",
                                testTag = "overflow_share_item",
                                onClick = { onDismiss(); onShareClick() },
                                icon = { MenuShareNodesIcon() }
                            )
                            OverflowMenuItem(
                                label = "Ask Gemini",
                                testTag = "overflow_ask_gemini_item",
                                onClick = { onDismiss(); onAskGeminiClick() },
                                icon = { MenuSparkleIcon() }
                            )
                            OverflowMenuItem(
                                label = "Find in page",
                                testTag = "overflow_find_in_page_item",
                                onClick = { onDismiss(); onFindInPageClick() },
                                icon = { MenuFindDocIcon() }
                            )
                            OverflowMenuItem(
                                label = "Show Reading mode",
                                testTag = "overflow_reading_mode_item",
                                onClick = { onDismiss(); onReadingModeClick() },
                                icon = { MenuReadingModeIcon() }
                            )
                            OverflowMenuItem(
                                label = "Install and create shortcut",
                                testTag = "overflow_install_shortcut_item",
                                onClick = { onDismiss(); onInstallShortcutClick() },
                                icon = { MenuInstallShortcutIcon() }
                            )
                            OverflowMenuItem(
                                label = "Desktop site",
                                testTag = "overflow_desktop_site_item",
                                onClick = { onDismiss(); onToggleDesktopSite() },
                                icon = { MenuDesktopMonitorIcon() },
                                trailing = { MenuDesktopCheckbox(checked = isDesktopSite) }
                            )
                        } else {
                            OverflowMenuItem(
                                label = "Ask Gemini",
                                onClick = { onDismiss(); onAskGeminiClick() },
                                icon = { MenuSparkleIcon() }
                            )
                        }

                        MenuHairlineDivider()

                        // Group 5 (scrolls into view; Settings peeks at bottom behind fade)
                        OverflowMenuItem(
                            label = "Settings",
                            onClick = { onDismiss(); onSettingsClick() },
                            icon = { MenuSettingsGearIcon() }
                        )
                        if (!isOnWebPage) {
                            OverflowMenuItem(
                                label = "Customise new tab page",
                                onClick = onDismiss,
                                icon = { MenuEditPencilIcon() }
                            )
                        }
                        OverflowMenuItem(
                            label = "Help and feedback",
                            onClick = onDismiss,
                            icon = { MenuHelpCircleIcon() }
                        )
                        OverflowMenuItem(
                            label = "Make Chrome default",
                            onClick = onDismiss,
                            icon = { MenuDefaultBrowserBadgeIcon() }
                        )
                    }

                    // Soft top fade when scrolled down
                    if (scrollState.canScrollBackward) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(18.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(MenuCardSurface, Color.Transparent)
                                    )
                                )
                        )
                    }

                    // Soft bottom fade over peeking rows
                    if (scrollState.canScrollForward) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(20.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, MenuCardSurface)
                                    )
                                )
                        )
                    }

                    // Visible slim vertical scrollbar indicator so extra web-page items are obvious
                    val maxScrollPx = scrollState.maxValue
                    if (maxScrollPx > 0 && viewportHeightPx > 0) {
                        val trackPadPx = with(density) { 18.dp.roundToPx() }
                        val usableTrackPx = (viewportHeightPx - trackPadPx * 2).coerceAtLeast(1)
                        val totalContentPx = viewportHeightPx + maxScrollPx
                        val thumbHeightPx = ((viewportHeightPx.toFloat() / totalContentPx.toFloat()) * usableTrackPx)
                            .toInt()
                            .coerceIn(with(density) { 36.dp.roundToPx() }, usableTrackPx)
                        val maxThumbOffsetPx = (usableTrackPx - thumbHeightPx).coerceAtLeast(0)
                        val thumbOffsetPx = trackPadPx +
                            ((scrollState.value.toFloat() / maxScrollPx.toFloat()) * maxThumbOffsetPx).toInt()
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 5.dp)
                                .offset { IntOffset(0, thumbOffsetPx) }
                                .width(3.5.dp)
                                .height(with(density) { thumbHeightPx.toDp() })
                                .clip(RoundedCornerShape(50))
                                .background(MenuRowIconInk.copy(alpha = 0.35f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuTopActionsRow(
    canGoBack: Boolean,
    canGoForward: Boolean,
    canDownload: Boolean,
    onBackClick: () -> Unit,
    onForwardClick: () -> Unit,
    onReloadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // Exact ratios measured from image_b6597f01.png & image_178035ef.png (513px card width):
        // diam = 80/513 = 0.1559f, gap = 16/513 = 0.0312f, sidePad = 24.5/513 = 0.0478f
        val circleDiam = maxWidth * 0.1559f
        val gap = maxWidth * 0.0312f
        val sidePad = ((maxWidth - circleDiam * 5f - gap * 4f) / 2f).coerceAtLeast(8.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = sidePad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)
        ) {
            TopCircleActionButton(
                contentDesc = "Back",
                enabled = canGoBack,
                circleDiameter = circleDiam,
                onClick = onBackClick
            ) { tint ->
                MenuArrowIcon(
                    directionLeft = true,
                    tint = tint,
                    size = circleDiam * 0.40f
                )
            }

            TopCircleActionButton(
                contentDesc = "Forward",
                enabled = canGoForward,
                circleDiameter = circleDiam,
                onClick = onForwardClick
            ) { tint ->
                MenuArrowIcon(
                    directionLeft = false,
                    tint = tint,
                    size = circleDiam * 0.40f
                )
            }

            TopCircleActionButton(
                contentDesc = "Bookmark",
                enabled = true,
                circleDiameter = circleDiam,
                onClick = {}
            ) { tint ->
                MenuStarIcon(
                    filled = false,
                    tint = tint,
                    width = circleDiam * 0.50f,
                    height = circleDiam * 0.475f
                )
            }

            TopCircleActionButton(
                contentDesc = "Download page",
                enabled = canDownload,
                circleDiameter = circleDiam,
                onClick = {}
            ) { tint ->
                MenuDownloadTrayIcon(
                    tint = tint,
                    width = circleDiam * 0.35f,
                    height = circleDiam * 0.425f
                )
            }

            TopCircleActionButton(
                contentDesc = "Reload",
                enabled = true,
                circleDiameter = circleDiam,
                onClick = onReloadClick
            ) { tint ->
                MenuRefreshIcon(
                    tint = tint,
                    width = circleDiam * 0.425f,
                    height = circleDiam * 0.40f
                )
            }
        }
    }
}

@Composable
private fun TopCircleActionButton(
    contentDesc: String,
    enabled: Boolean,
    circleDiameter: Dp,
    onClick: () -> Unit,
    icon: @Composable (tint: Color) -> Unit
) {
    val bgColor = if (enabled) MenuTopEnabledCircleBg else MenuTopDisabledCircleBg
    val tint = if (enabled) MenuTopEnabledIconInk else MenuTopDisabledIconTint
    val touchHeight = circleDiameter.coerceAtLeast(48.dp)

    Box(
        modifier = Modifier
            .width(circleDiameter)
            .height(touchHeight)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(circleDiameter)
                .clip(CircleShape)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            icon(tint)
        }
    }
}

@Composable
private fun OverflowMenuItem(
    label: String,
    testTag: String? = null,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.8.sp,
            lineHeight = 21.sp,
            letterSpacing = (-0.1).sp,
            color = MenuInkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(10.dp))
            trailing()
        }
    }
}

@Composable
private fun MenuHairlineDivider() {
    HorizontalDivider(
        thickness = 0.8.dp,
        color = MenuDividerColor,
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
    )
}

/* ==================== Exact Pixel-Measured Top Action Icons ==================== */

@Composable
private fun MenuArrowIcon(
    directionLeft: Boolean,
    tint: Color,
    size: Dp
) {
    // Exact 32x32 ratio from image_b6597f01.png: shaft eff. width 3.35/32 = 0.105f, crisp Butt/Miter
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.105f
        val stroke = Stroke(width = sw, cap = StrokeCap.Butt, join = StrokeJoin.Miter)

        drawLine(
            color = tint,
            start = Offset(if (directionLeft) w * 0.15f else w * 0.08f, h * 0.50f),
            end = Offset(if (directionLeft) w * 0.92f else w * 0.85f, h * 0.50f),
            strokeWidth = sw,
            cap = StrokeCap.Butt
        )
        val head = Path().apply {
            if (directionLeft) {
                moveTo(w * 0.52f, h * 0.10f)
                lineTo(w * 0.12f, h * 0.50f)
                lineTo(w * 0.52f, h * 0.90f)
            } else {
                moveTo(w * 0.48f, h * 0.10f)
                lineTo(w * 0.88f, h * 0.50f)
                lineTo(w * 0.48f, h * 0.90f)
            }
        }
        drawPath(head, color = tint, style = stroke)
    }
}

@Composable
private fun MenuStarIcon(
    filled: Boolean,
    tint: Color,
    size: Dp = 21.dp,
    width: Dp = size,
    height: Dp = size
) {
    // Exact 40x38 ratio from image_b6597f01.png: edge thickness 3.28/40 = 0.082f, sharp Miter tips
    Canvas(modifier = Modifier.size(width = width, height = height)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.50f
        val cy = h * 0.54f
        val outerR = w * 0.42f
        val innerR = w * 0.185f
        val path = Path().apply {
            for (i in 0 until 10) {
                val angleDeg = -90.0 + i * 36.0
                val rad = Math.toRadians(angleDeg)
                val r = if (i % 2 == 0) outerR else innerR
                val x = cx + (r * Math.cos(rad)).toFloat()
                val y = cy + (r * Math.sin(rad)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        if (filled) {
            drawPath(path, color = tint)
        } else {
            drawPath(
                path,
                color = tint,
                style = Stroke(width = w * 0.082f, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
            )
        }
    }
}

@Composable
private fun MenuDownloadTrayIcon(
    tint: Color,
    width: Dp,
    height: Dp
) {
    // Exact 28x34 pixel profile from image_b6597f01.png:
    // shaft width 0.347w (y=0..0.35), triangular head (y=0.35..0.74), gap (0.74..0.89), flat bar (h=0.095)
    Canvas(modifier = Modifier.size(width = width, height = height)) {
        val w = this.size.width
        val h = this.size.height
        val arrow = Path().apply {
            moveTo(w * 0.326f, 0f)
            lineTo(w * 0.674f, 0f)
            lineTo(w * 0.674f, h * 0.353f)
            lineTo(w, h * 0.353f)
            lineTo(w * 0.50f, h * 0.735f)
            lineTo(0f, h * 0.353f)
            lineTo(w * 0.326f, h * 0.353f)
            close()
        }
        drawPath(arrow, color = tint)
        drawRect(
            color = tint,
            topLeft = Offset(0f, h * 0.905f),
            size = Size(w, h * 0.095f)
        )
    }
}

@Composable
private fun MenuRefreshIcon(
    tint: Color,
    width: Dp,
    height: Dp
) {
    // Verified 1:1 ASCII from image_b6597f01.png (34x32px):
    // Open circular ring (stroke = 3.64px / 32px = 0.114h) + crisp hollow 90-degree '┘' hook at upper-right
    Canvas(modifier = Modifier.size(width = width, height = height)) {
        val w = this.size.width
        val h = this.size.height
        val sw = h * 0.114f
        val halfSw = sw * 0.5f
        val diameter = h - sw
        val left = w * 0.03f + halfSw

        drawArc(
            color = tint,
            startAngle = 22f,
            sweepAngle = 316f,
            useCenter = false,
            topLeft = Offset(left, halfSw),
            size = Size(diameter, diameter),
            style = Stroke(width = sw, cap = StrokeCap.Butt)
        )

        // Exact hollow right-angle '┘' hook matching rows 0..13 of 1:1 ASCII
        val hookX = w * 0.955f - halfSw
        val hookBottomY = h * 0.42f - halfSw
        val hook = Path().apply {
            moveTo(hookX, 0f)
            lineTo(hookX, hookBottomY)
            lineTo(w * 0.575f, hookBottomY)
        }
        drawPath(
            path = hook,
            color = tint,
            style = Stroke(width = sw, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
        )
    }
}

/* ==================== Exact Slate-Charcoal (#3F494B) Row Icons ==================== */

@Composable
private fun MenuNewTabIcon(size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.10f
        val pad = w * 0.09f
        drawRoundRect(
            color = MenuRowIconInk,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2f, h - pad * 2f),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
            style = Stroke(width = sw)
        )
        drawLine(
            color = MenuRowIconInk,
            start = Offset(w * 0.50f, h * 0.28f),
            end = Offset(w * 0.50f, h * 0.72f),
            strokeWidth = sw,
            cap = StrokeCap.Butt
        )
        drawLine(
            color = MenuRowIconInk,
            start = Offset(w * 0.28f, h * 0.50f),
            end = Offset(w * 0.72f, h * 0.50f),
            strokeWidth = sw,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
private fun MenuIncognitoIcon(size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.088f
        val stroke = Stroke(width = sw, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
        val hat = Path().apply {
            moveTo(w * 0.24f, h * 0.50f)
            lineTo(w * 0.35f, h * 0.18f)
            lineTo(w * 0.50f, h * 0.24f)
            lineTo(w * 0.65f, h * 0.18f)
            lineTo(w * 0.76f, h * 0.50f)
            close()
        }
        drawPath(hat, color = MenuRowIconInk, style = stroke)
        drawLine(
            color = MenuRowIconInk,
            start = Offset(w * 0.08f, h * 0.52f),
            end = Offset(w * 0.92f, h * 0.52f),
            strokeWidth = sw * 1.05f,
            cap = StrokeCap.Butt
        )
        drawCircle(MenuRowIconInk, w * 0.13f, Offset(w * 0.31f, h * 0.75f), style = stroke)
        drawCircle(MenuRowIconInk, w * 0.13f, Offset(w * 0.69f, h * 0.75f), style = stroke)
    }
}

@Composable
private fun MenuTabGroupAddIcon(size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.095f
        val stroke = Stroke(width = sw, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
        val sq = w * 0.32f
        val cr = CornerRadius(w * 0.04f, w * 0.04f)

        drawRoundRect(MenuRowIconInk, Offset(w * 0.10f, h * 0.12f), Size(sq, sq), cr, stroke)
        drawRoundRect(MenuRowIconInk, Offset(w * 0.10f, h * 0.56f), Size(sq, sq), cr, stroke)
        drawRoundRect(MenuRowIconInk, Offset(w * 0.56f, h * 0.56f), Size(sq, sq), cr, stroke)
        rotate(degrees = 45f, pivot = Offset(w * 0.72f, h * 0.28f)) {
            drawRoundRect(
                MenuRowIconInk,
                Offset(w * 0.72f - sq * 0.44f, h * 0.28f - sq * 0.44f),
                Size(sq * 0.88f, sq * 0.88f),
                cr,
                stroke
            )
        }
    }
}

@Composable
private fun MenuHistoryIcon(size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.098f
        val stroke = Stroke(width = sw, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
        val inset = w * 0.13f
        drawArc(MenuRowIconInk, -138f, 294f, false, Offset(inset, inset), Size(w - inset * 2f, h - inset * 2f), style = stroke)
        val head = Path().apply {
            moveTo(w * 0.13f, h * 0.22f)
            lineTo(w * 0.13f, h * 0.43f)
            lineTo(w * 0.33f, h * 0.43f)
        }
        drawPath(head, color = MenuRowIconInk, style = stroke)
        drawLine(MenuRowIconInk, Offset(w * 0.50f, h * 0.28f), Offset(w * 0.50f, h * 0.53f), sw, StrokeCap.Butt)
        drawLine(MenuRowIconInk, Offset(w * 0.49f, h * 0.52f), Offset(w * 0.68f, h * 0.64f), sw, StrokeCap.Butt)
    }
}

@Composable
private fun MenuTrashIcon(size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.095f
        val stroke = Stroke(width = sw, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
        drawLine(MenuRowIconInk, Offset(w * 0.36f, h * 0.14f), Offset(w * 0.64f, h * 0.14f), sw, StrokeCap.Butt)
        drawLine(MenuRowIconInk, Offset(w * 0.15f, h * 0.25f), Offset(w * 0.85f, h * 0.25f), sw, StrokeCap.Butt)
        drawRoundRect(MenuRowIconInk, Offset(w * 0.23f, h * 0.25f), Size(w * 0.54f, h * 0.62f), CornerRadius(w * 0.07f), stroke)
        drawLine(MenuRowIconInk, Offset(w * 0.42f, h * 0.41f), Offset(w * 0.42f, h * 0.72f), sw * 0.90f, StrokeCap.Butt)
        drawLine(MenuRowIconInk, Offset(w * 0.58f, h * 0.41f), Offset(w * 0.58f, h * 0.72f), sw * 0.90f, StrokeCap.Butt)
    }
}

@Composable
private fun MenuSiteControlsIcon(size: Dp = 21.dp) {
    // Verified 1:1 ASCII from image_178035ef.png:
    // Top row: CIRCLE on LEFT, LINE on RIGHT. Bottom row: LINE on LEFT, CIRCLE on RIGHT.
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.092f
        val stroke = Stroke(width = sw, cap = StrokeCap.Butt)
        drawCircle(MenuRowIconInk, w * 0.135f, Offset(w * 0.24f, h * 0.31f), style = stroke)
        drawLine(MenuRowIconInk, Offset(w * 0.48f, h * 0.31f), Offset(w * 0.90f, h * 0.31f), sw, StrokeCap.Butt)
        drawLine(MenuRowIconInk, Offset(w * 0.10f, h * 0.69f), Offset(w * 0.52f, h * 0.69f), sw, StrokeCap.Butt)
        drawCircle(MenuRowIconInk, w * 0.135f, Offset(w * 0.76f, h * 0.69f), style = stroke)
    }
}

@Composable
private fun MenuShieldIcon(size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.095f
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.10f)
            lineTo(w * 0.83f, h * 0.24f)
            lineTo(w * 0.83f, h * 0.48f)
            cubicTo(w * 0.83f, h * 0.71f, w * 0.69f, h * 0.85f, w * 0.50f, h * 0.91f)
            cubicTo(w * 0.31f, h * 0.85f, w * 0.17f, h * 0.71f, w * 0.17f, h * 0.48f)
            lineTo(w * 0.17f, h * 0.24f)
            close()
        }
        drawPath(path, color = MenuRowIconInk, style = Stroke(width = sw, cap = StrokeCap.Butt, join = StrokeJoin.Miter))
    }
}

@Composable
private fun MenuDownloadsDoneIcon(size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.096f
        val stroke = Stroke(width = sw, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
        val check = Path().apply {
            moveTo(w * 0.18f, h * 0.45f)
            lineTo(w * 0.40f, h * 0.67f)
            lineTo(w * 0.82f, h * 0.22f)
        }
        drawPath(check, color = MenuRowIconInk, style = stroke)
        drawLine(MenuRowIconInk, Offset(w * 0.18f, h * 0.82f), Offset(w * 0.82f, h * 0.82f), sw, StrokeCap.Butt)
    }
}

@Composable
private fun MenuRecentTabsIcon(size: Dp = 23.dp) {
    // Verified 1:1 ASCII from image_178035ef.png: thick solid bottom bezel bars on laptop & phone
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.082f
        val stroke = Stroke(width = sw, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
        val laptop = Path().apply {
            moveTo(w * 0.56f, h * 0.76f)
            lineTo(w * 0.13f, h * 0.76f)
            lineTo(w * 0.13f, h * 0.22f)
            lineTo(w * 0.84f, h * 0.22f)
            lineTo(w * 0.84f, h * 0.34f)
        }
        drawPath(laptop, color = MenuRowIconInk, style = stroke)
        // Thick laptop base bar
        drawRect(MenuRowIconInk, Offset(w * 0.04f, h * 0.72f), Size(w * 0.53f, h * 0.11f))
        // Phone frame with thicker bottom chin
        drawRect(MenuRowIconInk, Offset(w * 0.64f, h * 0.38f), Size(w * 0.28f, h * 0.41f), style = stroke)
        drawRect(MenuRowIconInk, Offset(w * 0.60f, h * 0.72f), Size(w * 0.36f, h * 0.11f))
    }
}

@Composable
private fun MenuExtensionsPuzzleIcon(size: Dp = 21.dp) {
    // Verified 1:1 ASCII from image_178035ef.png: top outward knob, right outward knob, left inward notch
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.088f
        val path = Path().apply {
            moveTo(w * 0.12f, h * 0.24f)
            lineTo(w * 0.38f, h * 0.24f)
            cubicTo(w * 0.38f, h * 0.08f, w * 0.60f, h * 0.08f, w * 0.60f, h * 0.24f)
            lineTo(w * 0.78f, h * 0.24f)
            lineTo(w * 0.78f, h * 0.47f)
            cubicTo(w * 0.94f, h * 0.47f, w * 0.94f, h * 0.69f, w * 0.78f, h * 0.69f)
            lineTo(w * 0.78f, h * 0.88f)
            lineTo(w * 0.12f, h * 0.88f)
            lineTo(w * 0.12f, h * 0.69f)
            cubicTo(w * 0.29f, h * 0.69f, w * 0.29f, h * 0.46f, w * 0.12f, h * 0.46f)
            close()
        }
        drawPath(path, color = MenuRowIconInk, style = Stroke(width = sw, cap = StrokeCap.Butt, join = StrokeJoin.Round))
    }
}

@Composable
private fun MenuFindInPageIcon(size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.095f
        drawCircle(
            color = MenuRowIconInk,
            radius = w * 0.28f,
            center = Offset(w * 0.43f, h * 0.43f),
            style = Stroke(width = sw)
        )
        drawLine(
            color = MenuRowIconInk,
            start = Offset(w * 0.64f, h * 0.64f),
            end = Offset(w * 0.87f, h * 0.87f),
            strokeWidth = sw,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
private fun MenuShareNodesIcon(size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.088f
        val left = Offset(w * 0.24f, h * 0.50f)
        val topRight = Offset(w * 0.74f, h * 0.22f)
        val bottomRight = Offset(w * 0.74f, h * 0.78f)
        drawLine(MenuRowIconInk, left, topRight, sw, StrokeCap.Round)
        drawLine(MenuRowIconInk, left, bottomRight, sw, StrokeCap.Round)
        val r = w * 0.12f
        drawCircle(MenuRowIconInk, r, left)
        drawCircle(MenuRowIconInk, r, topRight)
        drawCircle(MenuRowIconInk, r, bottomRight)
    }
}

@Composable
private fun MenuFindDocIcon(size: Dp = 21.dp) {
    // Exact folded document with magnifying glass from image_94740473.png
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.085f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val doc = Path().apply {
            moveTo(w * 0.20f, h * 0.16f)
            lineTo(w * 0.58f, h * 0.16f)
            lineTo(w * 0.78f, h * 0.36f)
            lineTo(w * 0.78f, h * 0.82f)
            quadraticTo(w * 0.78f, h * 0.88f, w * 0.71f, h * 0.88f)
            lineTo(w * 0.26f, h * 0.88f)
            quadraticTo(w * 0.20f, h * 0.88f, w * 0.20f, h * 0.82f)
            close()
        }
        drawPath(doc, MenuRowIconInk, style = stroke)
        // Small magnifying glass centered in lower portion
        drawCircle(MenuRowIconInk, w * 0.16f, Offset(w * 0.46f, h * 0.57f), style = stroke)
        drawLine(MenuRowIconInk, Offset(w * 0.58f, h * 0.69f), Offset(w * 0.74f, h * 0.85f), sw * 1.15f, StrokeCap.Round)
    }
}

@Composable
private fun MenuReadingModeIcon(size: Dp = 21.dp) {
    // Exact filled rounded article phone/card with white text lines from image_94740473.png
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = MenuRowIconInk,
            topLeft = Offset(w * 0.22f, h * 0.10f),
            size = Size(w * 0.56f, h * 0.80f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )
        val lineSw = w * 0.085f
        drawLine(MenuCardSurface, Offset(w * 0.34f, h * 0.30f), Offset(w * 0.66f, h * 0.30f), lineSw, StrokeCap.Butt)
        drawLine(MenuCardSurface, Offset(w * 0.34f, h * 0.47f), Offset(w * 0.66f, h * 0.47f), lineSw, StrokeCap.Butt)
        drawLine(MenuCardSurface, Offset(w * 0.34f, h * 0.64f), Offset(w * 0.54f, h * 0.64f), lineSw, StrokeCap.Butt)
    }
}

@Composable
private fun MenuInstallShortcutIcon(size: Dp = 21.dp) {
    // Exact monitor with download arrow from image_94740473.png
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.088f
        val stroke = Stroke(width = sw, cap = StrokeCap.Butt, join = StrokeJoin.Round)
        val monitor = Path().apply {
            moveTo(w * 0.48f, h * 0.18f)
            lineTo(w * 0.14f, h * 0.18f)
            lineTo(w * 0.14f, h * 0.71f)
            lineTo(w * 0.86f, h * 0.71f)
            lineTo(w * 0.86f, h * 0.56f)
        }
        drawPath(monitor, MenuRowIconInk, style = stroke)
        // Monitor stand + base
        drawLine(MenuRowIconInk, Offset(w * 0.50f, h * 0.71f), Offset(w * 0.50f, h * 0.84f), sw * 1.6f, StrokeCap.Butt)
        drawLine(MenuRowIconInk, Offset(w * 0.30f, h * 0.84f), Offset(w * 0.70f, h * 0.84f), sw * 1.15f, StrokeCap.Butt)
        // Down arrow entering top-right
        drawLine(MenuRowIconInk, Offset(w * 0.70f, h * 0.12f), Offset(w * 0.70f, h * 0.49f), sw, StrokeCap.Butt)
        val head = Path().apply {
            moveTo(w * 0.55f, h * 0.36f)
            lineTo(w * 0.70f, h * 0.51f)
            lineTo(w * 0.85f, h * 0.36f)
        }
        drawPath(head, MenuRowIconInk, style = stroke)
    }
}

@Composable
private fun MenuDesktopMonitorIcon(size: Dp = 21.dp) {
    // Exact desktop monitor outline from image_94740473.png & image_789d5112.png
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.088f
        drawRoundRect(
            color = MenuRowIconInk,
            topLeft = Offset(w * 0.10f, h * 0.17f),
            size = Size(w * 0.80f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            style = Stroke(width = sw)
        )
        drawLine(MenuRowIconInk, Offset(w * 0.50f, h * 0.71f), Offset(w * 0.50f, h * 0.85f), sw * 2.0f, StrokeCap.Butt)
        drawLine(MenuRowIconInk, Offset(w * 0.28f, h * 0.85f), Offset(w * 0.72f, h * 0.85f), sw * 1.15f, StrokeCap.Butt)
    }
}

@Composable
private fun MenuDesktopCheckbox(checked: Boolean) {
    val teal = Color(0xFF016877)
    Canvas(modifier = Modifier.size(20.dp)) {
        val w = this.size.width
        val h = this.size.height
        val cr = CornerRadius(w * 0.14f, w * 0.14f)
        if (checked) {
            drawRoundRect(
                color = teal,
                topLeft = Offset(w * 0.06f, h * 0.06f),
                size = Size(w * 0.88f, h * 0.88f),
                cornerRadius = cr
            )
            val check = Path().apply {
                moveTo(w * 0.26f, h * 0.52f)
                lineTo(w * 0.43f, h * 0.69f)
                lineTo(w * 0.75f, h * 0.34f)
            }
            drawPath(
                path = check,
                color = Color.White,
                style = Stroke(width = w * 0.12f, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
            )
        } else {
            drawRoundRect(
                color = MenuRowIconInk,
                topLeft = Offset(w * 0.08f, h * 0.08f),
                size = Size(w * 0.84f, h * 0.84f),
                cornerRadius = cr,
                style = Stroke(width = w * 0.095f)
            )
        }
    }
}

@Composable
private fun MenuSparkleIcon(size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.50f
        val cy = h * 0.50f
        val r = w * 0.42f
        val path = Path().apply {
            moveTo(cx, cy - r)
            quadraticTo(cx, cy, cx + r, cy)
            quadraticTo(cx, cy, cx, cy + r)
            quadraticTo(cx, cy, cx - r, cy)
            quadraticTo(cx, cy, cx, cy - r)
            close()
        }
        drawPath(path, color = MenuRowIconInk)
    }
}

@Composable
private fun MenuSettingsGearIcon(size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        for (i in 0 until 8) {
            rotate(degrees = i * 45f, pivot = Offset(cx, cy)) {
                drawRoundRect(
                    color = MenuRowIconInk,
                    topLeft = Offset(cx - w * 0.085f, cy - w * 0.41f),
                    size = Size(w * 0.17f, h * 0.22f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
            }
        }
        drawCircle(MenuRowIconInk, w * 0.31f, Offset(cx, cy))
        drawCircle(MenuCardSurface, w * 0.145f, Offset(cx, cy))
    }
}

@Composable
private fun MenuEditPencilIcon(size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.082f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val pencil = Path().apply {
            moveTo(w * 0.17f, h * 0.83f)
            lineTo(w * 0.21f, h * 0.63f)
            lineTo(w * 0.69f, h * 0.15f)
            lineTo(w * 0.85f, h * 0.31f)
            lineTo(w * 0.37f, h * 0.79f)
            close()
        }
        drawPath(pencil, color = MenuRowIconInk, style = stroke)
        drawLine(MenuRowIconInk, Offset(w * 0.60f, h * 0.24f), Offset(w * 0.76f, h * 0.40f), sw, StrokeCap.Round)
    }
}

@Composable
private fun MenuHelpCircleIcon(size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.085f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(MenuRowIconInk, w * 0.40f, Offset(w * 0.50f, h * 0.50f), style = stroke)
        val qPath = Path().apply {
            moveTo(w * 0.39f, h * 0.39f)
            cubicTo(w * 0.39f, h * 0.26f, w * 0.61f, h * 0.26f, w * 0.61f, h * 0.39f)
            cubicTo(w * 0.61f, h * 0.48f, w * 0.50f, h * 0.48f, w * 0.50f, h * 0.57f)
        }
        drawPath(qPath, color = MenuRowIconInk, style = stroke)
        drawCircle(MenuRowIconInk, w * 0.048f, Offset(w * 0.50f, h * 0.69f))
    }
}

@Composable
private fun MenuDefaultBrowserBadgeIcon(size: Dp = 23.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(6.dp))
            .background(MenuDefaultAppBg),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.72f)) {
            val w = this.size.width
            val h = this.size.height
            val tri = Path().apply {
                moveTo(w * 0.14f, h * 0.24f)
                quadraticTo(w * 0.50f, h * 0.12f, w * 0.86f, h * 0.24f)
                quadraticTo(w * 0.90f, h * 0.34f, w * 0.56f, h * 0.84f)
                quadraticTo(w * 0.50f, h * 0.92f, w * 0.44f, h * 0.84f)
                quadraticTo(w * 0.10f, h * 0.34f, w * 0.14f, h * 0.24f)
                close()
            }
            drawPath(
                path = tri,
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFF4285F4),
                        Color(0xFF34A853),
                        Color(0xFFFBBC05),
                        Color(0xFFEA4335),
                        Color(0xFF4285F4)
                    ),
                    center = Offset(w * 0.5f, h * 0.46f)
                )
            )
            val inner = Path().apply {
                moveTo(w * 0.32f, h * 0.36f)
                quadraticTo(w * 0.50f, h * 0.31f, w * 0.68f, h * 0.36f)
                lineTo(w * 0.50f, h * 0.65f)
                close()
            }
            drawPath(path = inner, color = BrowserPureWhite.copy(alpha = 0.22f))
        }
    }
}
