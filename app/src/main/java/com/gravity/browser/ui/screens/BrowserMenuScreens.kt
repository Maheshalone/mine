package com.gravity.browser.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import coil.compose.SubcomposeAsyncImage
import com.gravity.browser.model.BrowserStaticContent
import com.gravity.browser.model.HistoryVisit
import com.gravity.browser.ui.components.GoogleGIcon
import com.gravity.browser.ui.theme.InterFontFamily
import com.gravity.browser.ui.theme.PlusJakartaSansFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/* ==================== Shared Exact Palette Tokens ==================== */

private val SettingsScreenBg = Color(0xFFEAECEF)
private val SettingsCardSurface = Color(0xFFFCFCFD)
private val SettingsSearchSurface = Color(0xFFF6F7F9)
private val SettingsInkPrimary = Color(0xFF1A1C1E)
private val SettingsInkSubtitle = Color(0xFF474A4E)
private val SettingsSectionLabel = Color(0xFF3C4043)

private val PagePureWhite = Color(0xFFFFFFFF)
private val PageHairline = Color(0xFFE2E5E9)
private val PageIconInk = Color(0xFF232528)
private val PageTealLink = Color(0xFF006D77)
private val HistoryCircleBg = Color(0xFFF1F3F6)
private val HistoryRemoveCircle = Color(0xFF34373B)
private val MeetBlueBadge = Color(0xFF1A73E8)
private val MeetYellowCamera = Color(0xFFFFCA18)

private val DownloadHexBg = Color(0xFF9DF0FF)
private val DownloadHexArrow = Color(0xFF397E8E)

/* ==================== 1. Settings Screen (Exact Match) ==================== */

private data class SettingsRowItem(
    val title: String,
    val subtitle: String? = null
)

private val BasicsSettings = listOf(
    SettingsRowItem(title = "Search engine", subtitle = "Google"),
    SettingsRowItem(title = "Privacy and security"),
    SettingsRowItem(title = "Safety check"),
    SettingsRowItem(title = "Default browser"),
    SettingsRowItem(
        title = "Gravity Password Manager",
        subtitle = "AES-256 encrypted local vault on this device"
    )
)

private val AdvancedSettings = listOf(
    SettingsRowItem(title = "Tabs and tab groups"),
    SettingsRowItem(title = "Notifications"),
    SettingsRowItem(title = "Appearance"),
    SettingsRowItem(title = "Accessibility"),
    SettingsRowItem(title = "Site settings"),
    SettingsRowItem(title = "Languages"),
    SettingsRowItem(title = "Downloads"),
    SettingsRowItem(title = "Developer options"),
    SettingsRowItem(title = "About Gravity")
)

@Composable
fun SettingsScreen(
    selectedSearchEngineName: String = "Google",
    onOpenSearchEngine: () -> Unit = {},
    onOpenPrivacySecurity: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val basicsItems = remember(selectedSearchEngineName) {
        listOf(
            SettingsRowItem(title = "Search engine", subtitle = selectedSearchEngineName),
            SettingsRowItem(title = "Privacy and security"),
            SettingsRowItem(title = "Safety check"),
            SettingsRowItem(title = "Default browser"),
            SettingsRowItem(
                title = "Gravity Password Manager",
                subtitle = "AES-256 encrypted local vault on this device"
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SettingsScreenBg)
            .navigationBarsPadding()
            .testTag("settings_screen")
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(58.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .semantics { contentDescription = "Back" }
                    .testTag("settings_back_button")
            ) {
                PageBackArrowIcon(tint = SettingsInkPrimary)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Settings",
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 22.sp,
                color = SettingsInkPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {},
                modifier = Modifier.semantics { contentDescription = "Help" }
            ) {
                PageHelpCircleIcon(tint = SettingsInkPrimary)
            }
        }

        // Scrollable Settings Body
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp)
        ) {
            // Pill Search Bar
            item(key = "settings_search") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .clickable(role = Role.Button, onClick = {})
                        .testTag("settings_search_pill"),
                    shape = RoundedCornerShape(26.dp),
                    color = SettingsSearchSurface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PageSearchLensIcon(tint = SettingsInkPrimary, size = 21.dp)
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "Search settings",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 16.5.sp,
                            color = SettingsInkPrimary
                        )
                    }
                }
            }

            // Basics Section
            item(key = "header_basics") {
                SettingsSectionHeader(
                    title = "Basics",
                    modifier = Modifier.padding(top = 24.dp, bottom = 12.dp)
                )
            }

            item(key = "group_basics") {
                SettingsSegmentedGroup(
                    items = basicsItems,
                    onItemClick = { item ->
                        when (item.title) {
                            "Search engine" -> onOpenSearchEngine()
                            "Privacy and security" -> onOpenPrivacySecurity()
                        }
                    }
                )
            }

            // Advanced Section
            item(key = "header_advanced") {
                SettingsSectionHeader(
                    title = "Advanced",
                    modifier = Modifier.padding(top = 26.dp, bottom = 12.dp)
                )
            }

            item(key = "group_advanced") {
                SettingsSegmentedGroup(items = AdvancedSettings)
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        color = SettingsSectionLabel,
        modifier = modifier.padding(start = 16.dp)
    )
}

@Composable
private fun SettingsSegmentedGroup(
    items: List<SettingsRowItem>,
    onItemClick: (SettingsRowItem) -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items.forEachIndexed { index, item ->
            val isFirst = index == 0
            val isLast = index == items.lastIndex
            val shape = RoundedCornerShape(
                topStart = if (isFirst) 24.dp else 6.dp,
                topEnd = if (isFirst) 24.dp else 6.dp,
                bottomStart = if (isLast) 24.dp else 6.dp,
                bottomEnd = if (isLast) 24.dp else 6.dp
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .clickable(role = Role.Button) { onItemClick(item) },
                shape = shape,
                color = SettingsCardSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = 18.dp,
                            vertical = if (item.subtitle != null) 18.dp else 19.dp
                        ),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = item.title,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 16.5.sp,
                        lineHeight = 22.sp,
                        color = SettingsInkPrimary
                    )
                    if (item.subtitle != null) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = item.subtitle,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                            color = SettingsInkSubtitle
                        )
                    }
                }
            }
        }
    }
}

/* ==================== 2. History Screen (Live Working) ==================== */

@Composable
fun HistoryScreen(
    historyItems: List<HistoryVisit>,
    onClose: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onDeleteBrowsingData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    BackHandler {
        if (showSearch) {
            showSearch = false
            searchQuery = ""
        } else {
            onClose()
        }
    }

    val filtered = remember(historyItems, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) historyItems else historyItems.filter {
            it.title.contains(q, ignoreCase = true) || it.url.contains(q, ignoreCase = true)
        }
    }

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val todayKey = remember { dateFormatter.format(Date()) }
    val grouped = remember(filtered, todayKey) {
        filtered.groupBy { visit ->
            val day = dateFormatter.format(Date(visit.timestampMs))
            if (day == todayKey) "Today - $day" else day
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PagePureWhite)
            .navigationBarsPadding()
            .testTag("history_screen")
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(60.dp)
                .padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showSearch) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search history...",
                            fontFamily = InterFontFamily,
                            fontSize = 17.sp,
                            color = SettingsInkSubtitle
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 17.sp,
                            color = SettingsInkPrimary
                        ),
                        cursorBrush = SolidColor(PageTealLink),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Text(
                    text = "History",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 22.sp,
                    color = SettingsInkPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
            IconButton(
                onClick = {
                    showSearch = !showSearch
                    if (!showSearch) searchQuery = ""
                },
                modifier = Modifier.semantics { contentDescription = "Search history" }
            ) {
                PageSearchLensIcon(tint = PageIconInk, size = 22.dp)
            }
            IconButton(
                onClick = {
                    if (showSearch) {
                        showSearch = false
                        searchQuery = ""
                    } else {
                        onClose()
                    }
                },
                modifier = Modifier
                    .semantics { contentDescription = "Close history" }
                    .testTag("history_close_button")
            ) {
                PageCloseXIcon(tint = PageIconInk, size = 20.dp)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item(key = "history_intro") {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "You may see the history from other apps that open\nlinks in Gravity.",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = SettingsSectionLabel,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = "Delete browsing data...",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    color = PageTealLink,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button, onClick = onDeleteBrowsingData)
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .testTag("history_delete_data_button")
                )
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(thickness = 0.8.dp, color = PageHairline)
            }

            if (grouped.isEmpty()) {
                item(key = "history_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp, horizontal = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (searchQuery.isBlank()) {
                                "Pages you visit will appear here."
                            } else {
                                "No matching history entries."
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            color = SettingsInkSubtitle,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                grouped.forEach { (dateLabel, entries) ->
                    item(key = "header_$dateLabel") {
                        HistoryDateHeader(dateLabel)
                    }
                    items(entries, key = { it.id }) { entry ->
                        HistoryListItem(
                            entry = entry,
                            onClick = { onOpenUrl(entry.url) },
                            onRemove = { onRemoveItem(entry.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryDateHeader(label: String) {
    Text(
        text = label,
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.5.sp,
        color = SettingsSectionLabel,
        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 10.dp)
    )
}

@Composable
private fun HistoryListItem(
    entry: HistoryVisit,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(HistoryCircleBg),
            contentAlignment = Alignment.Center
        ) {
            when {
                entry.domain.contains("google.com") -> GoogleGIcon(size = 20.dp)
                else -> SubcomposeAsyncImage(
                    model = BrowserStaticContent.faviconUrl(entry.domain, 64),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape),
                    error = {
                        BlueGoogleCircleIcon(size = 22.dp)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.width(18.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = SettingsInkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = entry.domain,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                color = SettingsInkSubtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = onRemove,
            modifier = Modifier.semantics { contentDescription = "Remove from history" }
        ) {
            Box(
                modifier = Modifier
                    .size(21.dp)
                    .clip(CircleShape)
                    .background(HistoryRemoveCircle),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(9.dp)) {
                    val sw = size.width * 0.19f
                    drawLine(
                        color = PagePureWhite,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height),
                        strokeWidth = sw,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = PagePureWhite,
                        start = Offset(size.width, 0f),
                        end = Offset(0f, size.height),
                        strokeWidth = sw,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

/* ==================== 3. Downloads Screen (Exact Match) ==================== */

@Composable
fun DownloadsScreen(
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PagePureWhite)
            .navigationBarsPadding()
            .testTag("downloads_screen")
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(60.dp)
                .padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Downloads",
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 22.sp,
                color = SettingsInkPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.semantics { contentDescription = "Downloads settings" }
            ) {
                PageFilledGearIcon(tint = PageIconInk, size = 22.dp)
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .semantics { contentDescription = "Close downloads" }
                    .testTag("downloads_close_button")
            ) {
                PageCloseXIcon(tint = PageIconInk, size = 20.dp)
            }
        }

        // Storage usage line
        Text(
            text = "Using 0.00 KB of 50.97 GB",
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.5.sp,
            color = SettingsSectionLabel,
            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 12.dp)
        )
        HorizontalDivider(thickness = 0.8.dp, color = PageHairline)

        // Centered empty state illustration & copy
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 52.dp)
            ) {
                DownloadsHexagonBadge(size = 112.dp)
                Spacer(modifier = Modifier.height(34.dp))
                Text(
                    text = "You'll find your downloads here",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 20.5.sp,
                    color = SettingsInkPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "You can save images and files to view offline or share in other apps",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.5.sp,
                    lineHeight = 20.5.sp,
                    color = SettingsSectionLabel,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/* ==================== Vector / Canvas Icons ==================== */

@Composable
private fun DownloadsHexagonBadge(size: Dp) {
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.50f
            val cy = h * 0.50f
            val r = w * 0.46f

            // Smooth rounded hexagon shape matching screenshot 4
            val vertices = (0 until 6).map { i ->
                val rad = Math.toRadians(-90.0 + i * 60.0)
                Offset(
                    cx + (r * Math.cos(rad)).toFloat(),
                    cy + (r * Math.sin(rad)).toFloat()
                )
            }
            val hexPath = Path().apply {
                for (i in 0 until 6) {
                    val prev = vertices[(i + 5) % 6]
                    val curr = vertices[i]
                    val next = vertices[(i + 1) % 6]
                    val startX = curr.x + (prev.x - curr.x) * 0.30f
                    val startY = curr.y + (prev.y - curr.y) * 0.30f
                    val endX = curr.x + (next.x - curr.x) * 0.30f
                    val endY = curr.y + (next.y - curr.y) * 0.30f
                    if (i == 0) moveTo(startX, startY) else lineTo(startX, startY)
                    quadraticTo(curr.x, curr.y, endX, endY)
                }
                close()
            }
            rotate(degrees = 2f, pivot = Offset(cx, cy)) {
                drawPath(hexPath, color = DownloadHexBg)
            }

            // Deep teal download arrow + open tray centered inside
            val sw = w * 0.056f
            val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawLine(
                color = DownloadHexArrow,
                start = Offset(w * 0.50f, h * 0.25f),
                end = Offset(w * 0.50f, h * 0.60f),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
            val chevron = Path().apply {
                moveTo(w * 0.37f, h * 0.48f)
                lineTo(w * 0.50f, h * 0.61f)
                lineTo(w * 0.63f, h * 0.48f)
            }
            drawPath(chevron, color = DownloadHexArrow, style = stroke)

            val tray = Path().apply {
                moveTo(w * 0.27f, h * 0.61f)
                lineTo(w * 0.27f, h * 0.70f)
                quadraticTo(w * 0.27f, h * 0.75f, w * 0.32f, h * 0.75f)
                lineTo(w * 0.68f, h * 0.75f)
                quadraticTo(w * 0.73f, h * 0.75f, w * 0.73f, h * 0.70f)
                lineTo(w * 0.73f, h * 0.61f)
            }
            drawPath(tray, color = DownloadHexArrow, style = stroke)
        }
    }
}

@Composable
private fun BlueGoogleCircleIcon(size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MeetBlueBadge),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "G",
            color = PagePureWhite,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 13.sp
        )
    }
}

@Composable
private fun MeetYellowCameraIcon(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = MeetYellowCamera,
            topLeft = Offset(w * 0.12f, h * 0.25f),
            size = Size(w * 0.54f, h * 0.50f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )
        val lens = Path().apply {
            moveTo(w * 0.66f, h * 0.42f)
            lineTo(w * 0.88f, h * 0.29f)
            lineTo(w * 0.88f, h * 0.71f)
            lineTo(w * 0.66f, h * 0.58f)
            close()
        }
        drawPath(lens, color = MeetYellowCamera)
    }
}

@Composable
private fun PageBackArrowIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.095f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(
            color = tint,
            start = Offset(w * 0.18f, h * 0.50f),
            end = Offset(w * 0.82f, h * 0.50f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        val head = Path().apply {
            moveTo(w * 0.45f, h * 0.23f)
            lineTo(w * 0.18f, h * 0.50f)
            lineTo(w * 0.45f, h * 0.77f)
        }
        drawPath(head, color = tint, style = stroke)
    }
}

@Composable
private fun PageHelpCircleIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.088f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(
            color = tint,
            radius = w * 0.41f,
            center = Offset(w * 0.50f, h * 0.50f),
            style = stroke
        )
        val qPath = Path().apply {
            moveTo(w * 0.38f, h * 0.39f)
            cubicTo(w * 0.38f, h * 0.26f, w * 0.62f, h * 0.26f, w * 0.62f, h * 0.39f)
            cubicTo(w * 0.62f, h * 0.48f, w * 0.50f, h * 0.48f, w * 0.50f, h * 0.57f)
        }
        drawPath(qPath, color = tint, style = stroke)
        drawCircle(color = tint, radius = w * 0.05f, center = Offset(w * 0.50f, h * 0.69f))
    }
}

@Composable
private fun PageSearchLensIcon(tint: Color, size: Dp = 21.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.098f
        drawCircle(
            color = tint,
            radius = w * 0.27f,
            center = Offset(w * 0.42f, h * 0.42f),
            style = Stroke(width = sw)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.62f, h * 0.62f),
            end = Offset(w * 0.85f, h * 0.85f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun PageCloseXIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.095f
        val pad = w * 0.16f
        drawLine(
            color = tint,
            start = Offset(pad, pad),
            end = Offset(w - pad, h - pad),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w - pad, pad),
            end = Offset(pad, h - pad),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun PageFilledGearIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val outerR = w * 0.42f
        val midR = w * 0.31f

        for (i in 0 until 8) {
            rotate(degrees = i * 45f, pivot = Offset(cx, cy)) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(cx - w * 0.088f, cy - outerR),
                    size = Size(w * 0.176f, h * 0.22f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
            }
        }
        drawCircle(color = tint, radius = midR, center = Offset(cx, cy))
        drawCircle(color = PagePureWhite, radius = w * 0.145f, center = Offset(cx, cy))
    }
}
