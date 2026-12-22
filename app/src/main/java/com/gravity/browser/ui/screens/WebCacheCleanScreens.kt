package com.gravity.browser.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gravity.browser.data.ToolsStorageRepository
import com.gravity.browser.data.WebCacheBreakdown
import com.gravity.browser.ui.theme.InterFontFamily
import kotlinx.coroutines.async
import kotlinx.coroutines.delay

private val WebCacheViolet = Color(0xFF4F1CD0)
private val WebCacheCheckboxIndigo = Color(0xFF4348F5)
private val WebCacheUncheckedRing = Color(0xFFC5C7CE)

data class WebCacheCleanSelection(
    val cachedVideos: Boolean = true,
    val cachedImages: Boolean = true,
    val systemData: Boolean = true,
    val siteData: Boolean = false,
    val browsingHistory: Boolean = false,
    val inputRecord: Boolean = false,
    val cookies: Boolean = false,
    val savedPasswords: Boolean = false
) {
    val hasAnySelected: Boolean
        get() = cachedVideos || cachedImages || systemData || siteData ||
            browsingHistory || inputRecord || cookies || savedPasswords

    fun selectedBytes(breakdown: WebCacheBreakdown): Long {
        var total = 0L
        if (cachedVideos) total += breakdown.cachedVideosBytes
        if (cachedImages) total += breakdown.cachedImagesBytes
        if (systemData) total += breakdown.systemDataBytes
        if (siteData) total += breakdown.siteDataBytes
        return total
    }
}

/**
 * Animated radar scanning screen for Clean Web Cache (Image 1).
 * Smoothly animates radar sweep and percentage up to 99% while scanning native browser storage,
 * then automatically transitions into WebCacheResultScreen (Image 2).
 */
@Composable
fun WebCacheScanScreen(
    onPerformScan: suspend () -> WebCacheBreakdown,
    onScanComplete: (WebCacheBreakdown) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var progressPercent by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val scanJob = async { onPerformScan() }
        while (scanJob.isActive) {
            if (progressPercent < 92) {
                progressPercent = (progressPercent + 5).coerceAtMost(92)
            }
            delay(40L)
        }
        val breakdown = scanJob.await()
        progressPercent = 100
        delay(180L)
        onScanComplete(breakdown)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "web_cache_radar")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 180f,
        targetValue = 540f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_sweep_angle"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WebCacheViolet)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("web_cache_scan_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header: Back '<' + Centered "Clean up Gravity"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("web_cache_scan_back")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = "Clean up Gravity",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 20.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.size(48.dp))
        }

        Spacer(modifier = Modifier.weight(0.9f))

        // Animated glowing radar orb with rotating sweep beam + 99% readout
        Box(
            modifier = Modifier.size(276.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerRadius = size.minDimension * 0.48f
                val innerOrbRadius = size.minDimension * 0.34f

                // Rotating translucent sweep wedge + crisp leading white ray
                rotate(degrees = sweepAngle, pivot = center) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            0.00f to Color.Transparent,
                            0.62f to Color.Transparent,
                            0.88f to Color.White.copy(alpha = 0.22f),
                            1.00f to Color.White.copy(alpha = 0.44f),
                            center = center
                        ),
                        startAngle = 225f,
                        sweepAngle = 135f,
                        useCenter = true,
                        topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                        size = Size(outerRadius * 2f, outerRadius * 2f)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.92f),
                        start = Offset(center.x + innerOrbRadius * 0.62f, center.y),
                        end = Offset(center.x + outerRadius, center.y),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Soft luminous glass orb (clear violet core fading out to frosted lavender-white rim)
                drawCircle(
                    brush = Brush.radialGradient(
                        0.00f to WebCacheViolet.copy(alpha = 0.72f),
                        0.48f to WebCacheViolet.copy(alpha = 0.56f),
                        0.82f to Color(0xFFBBA8FA).copy(alpha = 0.42f),
                        1.00f to Color.White.copy(alpha = 0.58f),
                        center = center,
                        radius = innerOrbRadius
                    ),
                    radius = innerOrbRadius,
                    center = center
                )
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = progressPercent.toString(),
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 62.sp,
                    color = Color.White,
                    letterSpacing = (-1.5).sp
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "%",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 26.sp,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Scanning...",
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 18.sp,
            color = Color.White.copy(alpha = 0.92f)
        )

        Spacer(modifier = Modifier.weight(1.1f))
    }
}

/**
 * Clean up Gravity breakdown & cleanup execution screen (Image 2).
 */
@Composable
fun WebCacheResultScreen(
    breakdown: WebCacheBreakdown,
    historyCount: Int,
    onBack: () -> Unit,
    onExecuteCleanup: suspend (WebCacheCleanSelection) -> WebCacheBreakdown,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selection by remember { mutableStateOf(WebCacheCleanSelection()) }
    var isCleaning by remember { mutableStateOf(false) }
    var activeBreakdown by remember(breakdown) { mutableStateOf(breakdown) }
    var triggerClean by remember { mutableStateOf(false) }

    LaunchedEffect(triggerClean) {
        if (!triggerClean) return@LaunchedEffect
        isCleaning = true
        val currentSelection = selection
        delay(280L)
        activeBreakdown = onExecuteCleanup(currentSelection)
        isCleaning = false
        triggerClean = false
    }

    val (heroValue, heroUnit) = ToolsStorageRepository.formatSpaceUsedSplit(activeBreakdown.totalBytes)
    val selectedBytes = selection.selectedBytes(activeBreakdown)
    val selectedFormatted = ToolsStorageRepository.formatBytesExact(selectedBytes)
    val buttonLabel = when {
        isCleaning -> "Cleaning..."
        selectedBytes > 0L -> "Clean up $selectedFormatted"
        selection.hasAnySelected -> "Clean up selected data"
        else -> "Clean up 0 byte"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("web_cache_result_screen")
    ) {
        // Vibrant Violet Hero Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(WebCacheViolet)
                .statusBarsPadding()
                .padding(bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("web_cache_result_back")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = "Clean up Gravity",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 20.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.size(48.dp))
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = heroValue,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 56.sp,
                    color = Color.White,
                    letterSpacing = (-1).sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = heroUnit,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 22.sp,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 9.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Space used",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 15.5.sp,
                color = Color.White.copy(alpha = 0.85f)
            )
        }

        // White Scrollable Checklist + Soft Bottom Fade + Pinned Pill Button
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.White)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 18.dp, bottom = 104.dp)
            ) {
                item(key = "cache_section_header") {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        Text(
                            text = "Cache",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = Color(0xFF111111)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "It won't affect the normal use of Gravity.",
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            color = Color(0xFF93979E)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                item(key = "row_cached_videos") {
                    CleanChecklistRow(
                        label = "Cached videos",
                        trailingText = ToolsStorageRepository.formatBytesExact(activeBreakdown.cachedVideosBytes),
                        checked = selection.cachedVideos,
                        onToggle = { selection = selection.copy(cachedVideos = !selection.cachedVideos) },
                        testTag = "clean_row_cached_videos"
                    )
                }

                item(key = "row_cached_images") {
                    CleanChecklistRow(
                        label = "Cached images",
                        trailingText = ToolsStorageRepository.formatBytesExact(activeBreakdown.cachedImagesBytes),
                        checked = selection.cachedImages,
                        onToggle = { selection = selection.copy(cachedImages = !selection.cachedImages) },
                        testTag = "clean_row_cached_images"
                    )
                }

                item(key = "row_system_data") {
                    CleanChecklistRow(
                        label = "System data",
                        trailingText = ToolsStorageRepository.formatBytesExact(activeBreakdown.systemDataBytes),
                        checked = selection.systemData,
                        onToggle = { selection = selection.copy(systemData = !selection.systemData) },
                        testTag = "clean_row_system_data"
                    )
                }

                item(key = "row_site_data") {
                    CleanChecklistRow(
                        label = "Site data",
                        trailingText = ToolsStorageRepository.formatBytesExact(activeBreakdown.siteDataBytes),
                        checked = selection.siteData,
                        onToggle = { selection = selection.copy(siteData = !selection.siteData) },
                        testTag = "clean_row_site_data"
                    )
                }

                item(key = "section_divider") {
                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = Color(0xFFEEEEEE),
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }

                item(key = "private_section_header") {
                    Text(
                        text = "Private data records",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = Color(0xFF111111),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                item(key = "row_browsing_history") {
                    CleanChecklistRow(
                        label = "Browsing history",
                        trailingText = if (historyCount > 0) "$historyCount items" else "",
                        checked = selection.browsingHistory,
                        onToggle = { selection = selection.copy(browsingHistory = !selection.browsingHistory) },
                        testTag = "clean_row_browsing_history"
                    )
                }

                item(key = "row_input_record") {
                    CleanChecklistRow(
                        label = "Input record",
                        trailingText = "",
                        checked = selection.inputRecord,
                        onToggle = { selection = selection.copy(inputRecord = !selection.inputRecord) },
                        testTag = "clean_row_input_record"
                    )
                }

                item(key = "row_cookies") {
                    CleanChecklistRow(
                        label = "Cookies",
                        trailingText = "",
                        checked = selection.cookies,
                        onToggle = { selection = selection.copy(cookies = !selection.cookies) },
                        testTag = "clean_row_cookies"
                    )
                }

                item(key = "row_saved_passwords") {
                    CleanChecklistRow(
                        label = "Saved accounts and passwords",
                        trailingText = "",
                        checked = selection.savedPasswords,
                        onToggle = { selection = selection.copy(savedPasswords = !selection.savedPasswords) },
                        testTag = "clean_row_saved_passwords"
                    )
                }
            }

            // Bottom pinned violet pill CTA with subtle white fade above it (matching Image 2)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0f), Color.White)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = {
                            if (!isCleaning && selection.hasAnySelected) {
                                triggerClean = true
                            }
                        },
                        enabled = !isCleaning && selection.hasAnySelected,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WebCacheViolet,
                            contentColor = Color.White,
                            disabledContainerColor = WebCacheViolet.copy(alpha = 0.4f),
                            disabledContentColor = Color.White.copy(alpha = 0.85f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("web_cache_clean_button")
                    ) {
                        if (isCleaning) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Text(
                            text = buttonLabel,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CleanChecklistRow(
    label: String,
    trailingText: String,
    checked: Boolean,
    onToggle: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .padding(horizontal = 20.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .then(
                    if (checked) {
                        Modifier.background(WebCacheCheckboxIndigo)
                    } else {
                        Modifier
                            .background(Color.Transparent)
                            .border(1.5.dp, WebCacheUncheckedRing, CircleShape)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.5.sp,
            color = Color(0xFF1A1C1E),
            modifier = Modifier.weight(1f)
        )

        if (trailingText.isNotEmpty()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailingText,
                fontFamily = InterFontFamily,
                fontSize = 14.5.sp,
                color = Color(0xFF93979E)
            )
        }
    }
}
