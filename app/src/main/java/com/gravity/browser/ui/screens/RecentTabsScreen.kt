package com.gravity.browser.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.gravity.browser.model.RecentlyClosedIconStyle
import com.gravity.browser.model.RecentlyClosedTab
import com.gravity.browser.ui.components.ExtensionsPuzzleIcon
import com.gravity.browser.ui.theme.InterFontFamily
import com.gravity.browser.ui.theme.PlusJakartaSansFamily

/* ==================== Exact Screenshot Palette Tokens ==================== */

private val RecentBgWhite = Color(0xFFFFFFFF)
private val RecentPillBg = Color(0xFFE9EDF1)
private val RecentDivider = Color(0xFFE1E3E1)
private val RecentInkPrimary = Color(0xFF1F1F1F)
private val RecentInkSecondary = Color(0xFF5F6368)
private val RecentDisabledArrow = Color(0xFF9EA4AA)
private val RecentIconCircleBg = Color(0xFFF1F3F6)

private val YtMusicRed = Color(0xFFFF0033)
private val PlayBlue = Color(0xFF4285F4)
private val PlayGreen = Color(0xFF34A853)
private val PlayYellow = Color(0xFFFBBC04)
private val PlayRed = Color(0xFFEA4335)
private val SoundHelixGreen = Color(0xFF00C853)
private val SoundHelixRed = Color(0xFFD50000)

/**
 * Pixel-exact "Recently closed" / Recent tabs screen matching the reference screenshot:
 * top pill omnibox ("Ask Google or ty..." with info icon & subtle back arrow),
 * collapsible "Recently closed" section with real fetched favicons + crisp exact vector fallbacks,
 * solid black filled clock "Show full history" row, collapsible "Other devices" section,
 * and shared bottom navigation bar.
 */
@Composable
fun RecentTabsScreen(
    items: List<RecentlyClosedTab>,
    tabCount: Int,
    onBack: () -> Unit,
    onSearchClick: () -> Unit,
    onRestoreTab: (RecentlyClosedTab) -> Unit,
    onShowFullHistory: () -> Unit,
    onHomeClick: () -> Unit,
    onNewTabClick: () -> Unit,
    onTabsClick: () -> Unit,
    onMoreClick: () -> Unit,
    onExtensionsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var recentlyClosedExpanded by remember { mutableStateOf(true) }
    var otherDevicesExpanded by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RecentBgWhite)
            .testTag("recent_tabs_screen")
    ) {
        // Exact top bar with pill omnibox, Extensions puzzle icon, and 3-dots menu
        RecentTabsTopBar(
            onBack = onBack,
            onSearchClick = onSearchClick,
            onExtensionsClick = onExtensionsClick,
            onMoreClick = onMoreClick
        )

        HorizontalDivider(thickness = 0.7.dp, color = RecentDivider)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // Section 1: "Recently closed" collapsible header
            item(key = "header_recently_closed") {
                CollapsibleSectionHeader(
                    title = "Recently closed",
                    expanded = recentlyClosedExpanded,
                    onClick = { recentlyClosedExpanded = !recentlyClosedExpanded },
                    testTag = "recent_closed_header"
                )
            }

            if (recentlyClosedExpanded) {
                items(
                    items = items,
                    key = { it.id }
                ) { entry ->
                    RecentlyClosedRow(
                        item = entry,
                        onClick = { onRestoreTab(entry) }
                    )
                }

                // "Show full history" row with exact solid filled black clock icon
                item(key = "show_full_history") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp)
                            .clickable(role = Role.Button, onClick = onShowFullHistory)
                            .padding(horizontal = 18.dp)
                            .testTag("recent_show_full_history"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(RecentIconCircleBg),
                            contentAlignment = Alignment.Center
                        ) {
                            SolidClockIcon(
                                circleColor = RecentInkPrimary,
                                handColor = RecentBgWhite,
                                size = 21.dp
                            )
                        }
                        Spacer(modifier = Modifier.width(18.dp))
                        Text(
                            text = "Show full history",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 16.sp,
                            color = RecentInkPrimary
                        )
                    }
                }
            }

            // Section 2: "Other devices" collapsible header
            item(key = "header_other_devices") {
                Spacer(modifier = Modifier.height(6.dp))
                CollapsibleSectionHeader(
                    title = "Other devices",
                    expanded = otherDevicesExpanded,
                    onClick = { otherDevicesExpanded = !otherDevicesExpanded },
                    testTag = "other_devices_header"
                )
            }

            item(key = "other_devices_content") {
                AnimatedVisibility(visible = otherDevicesExpanded) {
                    Text(
                        text = "No tabs from other devices",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        color = RecentInkSecondary,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                    )
                }
            }
        }

        // Exact shared bottom navigation bar
        BrowserBottomBar(
            tabCount = tabCount,
            isIncognito = false,
            onHomeClick = onHomeClick,
            onNewTabClick = onNewTabClick,
            onTabsClick = onTabsClick
        )
    }
}

@Composable
private fun RecentTabsTopBar(
    onBack: () -> Unit,
    onSearchClick: () -> Unit,
    onExtensionsClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(58.dp)
            .padding(start = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .clip(RoundedCornerShape(22.dp))
                .clickable(role = Role.Button, onClick = onSearchClick)
                .testTag("recent_tabs_omnibox"),
            shape = RoundedCornerShape(22.dp),
            color = RecentPillBg
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 4.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onBack)
                        .semantics { contentDescription = "Back" }
                        .testTag("recent_tabs_back"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = RecentDisabledArrow,
                        modifier = Modifier.size(21.dp)
                    )
                }

                OutlinedInfoCircleIcon(
                    tint = RecentInkPrimary,
                    size = 21.dp
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "Ask Google or ty...",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.sp,
                    color = RecentInkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        IconButton(
            onClick = onExtensionsClick,
            modifier = Modifier
                .testTag("recent_tabs_extensions")
                .semantics { contentDescription = "Extensions" }
        ) {
            ExtensionsPuzzleIcon(
                tint = RecentInkPrimary,
                size = 23.dp
            )
        }

        IconButton(
            onClick = onMoreClick,
            modifier = Modifier
                .testTag("recent_tabs_more")
                .semantics { contentDescription = "More options" }
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = null,
                tint = RecentInkPrimary,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}

@Composable
private fun CollapsibleSectionHeader(
    title: String,
    expanded: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            color = RecentInkPrimary
        )
        Icon(
            imageVector = if (expanded) {
                Icons.Rounded.KeyboardArrowUp
            } else {
                Icons.Rounded.KeyboardArrowDown
            },
            contentDescription = if (expanded) "Collapse $title" else "Expand $title",
            tint = RecentInkPrimary,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun RecentlyClosedRow(
    item: RecentlyClosedTab,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp)
            .testTag("recent_item_${item.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(RecentIconCircleBg),
            contentAlignment = Alignment.Center
        ) {
            RecentlyClosedFavicon(item = item)
        }

        Spacer(modifier = Modifier.width(18.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = item.title,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 21.sp,
                color = RecentInkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.domain,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                color = RecentInkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentlyClosedFavicon(item: RecentlyClosedTab) {
    // Use exact brand vector marks for the 3 featured screenshot entries (and real fetched favicons for any closed site)
    when (item.fallbackStyle) {
        RecentlyClosedIconStyle.YOUTUBE_MUSIC -> {
            YouTubeMusicFetchedIcon(iconUrl = item.iconUrl)
        }
        RecentlyClosedIconStyle.GOOGLE_PLAY -> {
            GooglePlayFetchedIcon(iconUrl = item.iconUrl)
        }
        RecentlyClosedIconStyle.SOUNDHELIX -> {
            SoundHelixFetchedIcon(iconUrl = item.iconUrl)
        }
        RecentlyClosedIconStyle.GENERIC -> {
            val context = LocalContext.current
            if (!item.iconUrl.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(item.iconUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape),
                    error = {
                        Text(
                            text = item.domain.firstOrNull()?.uppercase() ?: "W",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = RecentInkPrimary
                        )
                    }
                )
            } else {
                Text(
                    text = item.domain.firstOrNull()?.uppercase() ?: "W",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = RecentInkPrimary
                )
            }
        }
    }
}

@Composable
private fun YouTubeMusicFetchedIcon(iconUrl: String?) {
    val context = LocalContext.current
    if (!iconUrl.isNullOrBlank()) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context).data(iconUrl).crossfade(true).build(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape),
            loading = { YouTubeMusicDiscFallback(22.dp) },
            error = { YouTubeMusicDiscFallback(22.dp) }
        )
    } else {
        YouTubeMusicDiscFallback(22.dp)
    }
}

@Composable
private fun GooglePlayFetchedIcon(iconUrl: String?) {
    val context = LocalContext.current
    if (!iconUrl.isNullOrBlank()) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context).data(iconUrl).crossfade(true).build(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(21.dp),
            loading = { GooglePlayTriangleFallback(20.dp) },
            error = { GooglePlayTriangleFallback(20.dp) }
        )
    } else {
        GooglePlayTriangleFallback(20.dp)
    }
}

@Composable
private fun SoundHelixFetchedIcon(iconUrl: String?) {
    val context = LocalContext.current
    if (!iconUrl.isNullOrBlank()) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context).data(iconUrl).crossfade(true).build(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(22.dp),
            loading = { SoundHelixDiamondFallback(22.dp) },
            error = { SoundHelixDiamondFallback(22.dp) }
        )
    } else {
        SoundHelixDiamondFallback(22.dp)
    }
}

/* ==================== Exact Canvas Icons ==================== */

@Composable
private fun OutlinedInfoCircleIcon(tint: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.088f
        drawCircle(
            color = tint,
            radius = w * 0.43f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = Stroke(width = sw)
        )
        // Dot of 'i'
        drawCircle(
            color = tint,
            radius = w * 0.055f,
            center = Offset(w * 0.5f, h * 0.31f)
        )
        // Stem of 'i'
        drawLine(
            color = tint,
            start = Offset(w * 0.5f, h * 0.45f),
            end = Offset(w * 0.5f, h * 0.72f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun SolidClockIcon(circleColor: Color, handColor: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        drawCircle(color = circleColor, radius = w * 0.46f, center = Offset(cx, cy))
        val sw = w * 0.095f
        drawLine(
            color = handColor,
            start = Offset(cx, cy - h * 0.24f),
            end = Offset(cx, cy + h * 0.02f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        drawLine(
            color = handColor,
            start = Offset(cx, cy + h * 0.02f),
            end = Offset(cx + w * 0.16f, cy + h * 0.14f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun YouTubeMusicDiscFallback(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        drawCircle(color = YtMusicRed, radius = w * 0.48f, center = Offset(cx, cy))
        drawCircle(
            color = RecentBgWhite,
            radius = w * 0.27f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.065f)
        )
        val play = Path().apply {
            moveTo(cx - w * 0.08f, cy - h * 0.14f)
            lineTo(cx + w * 0.14f, cy)
            lineTo(cx - w * 0.08f, cy + h * 0.14f)
            close()
        }
        drawPath(play, color = RecentBgWhite)
    }
}

@Composable
private fun GooglePlayTriangleFallback(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Blue left facet
        val left = Path().apply {
            moveTo(w * 0.12f, h * 0.08f)
            lineTo(w * 0.58f, h * 0.50f)
            lineTo(w * 0.12f, h * 0.92f)
            close()
        }
        // Green top facet
        val top = Path().apply {
            moveTo(w * 0.12f, h * 0.08f)
            lineTo(w * 0.72f, h * 0.36f)
            lineTo(w * 0.58f, h * 0.50f)
            close()
        }
        // Red bottom facet
        val bottom = Path().apply {
            moveTo(w * 0.12f, h * 0.92f)
            lineTo(w * 0.58f, h * 0.50f)
            lineTo(w * 0.72f, h * 0.64f)
            close()
        }
        // Yellow right tip
        val right = Path().apply {
            moveTo(w * 0.72f, h * 0.36f)
            lineTo(w * 0.94f, h * 0.50f)
            lineTo(w * 0.72f, h * 0.64f)
            lineTo(w * 0.58f, h * 0.50f)
            close()
        }
        drawPath(left, color = PlayBlue)
        drawPath(top, color = PlayGreen)
        drawPath(bottom, color = PlayRed)
        drawPath(right, color = PlayYellow)
    }
}

@Composable
private fun SoundHelixDiamondFallback(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        // Left red triangle half
        val leftTri = Path().apply {
            moveTo(cx, h * 0.08f)
            lineTo(w * 0.08f, cy)
            lineTo(cx, h * 0.92f)
            close()
        }
        // Right green triangle half
        val rightTri = Path().apply {
            moveTo(cx, h * 0.08f)
            lineTo(w * 0.92f, cy)
            lineTo(cx, h * 0.92f)
            close()
        }
        drawPath(leftTri, color = SoundHelixRed)
        drawPath(rightTri, color = SoundHelixGreen)
    }
}
