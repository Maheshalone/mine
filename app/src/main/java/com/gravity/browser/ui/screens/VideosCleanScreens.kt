package com.gravity.browser.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.gravity.browser.data.ScannedWhatsAppFile
import com.gravity.browser.data.ToolsStorageRepository
import com.gravity.browser.data.VideoCleanBucket
import com.gravity.browser.data.VideoCleanScanResult
import com.gravity.browser.ui.components.ToolsColors
import com.gravity.browser.ui.components.ToolsInstagramIcon
import com.gravity.browser.ui.components.ToolsVideosIcon
import com.gravity.browser.ui.components.ToolsWhatsAppSquareIcon
import com.gravity.browser.ui.theme.InterFontFamily
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val VideosHeroViolet = Color(0xFF745EFF)
private val VideosActiveBlue = Color(0xFF3F46F3)
private val VideosDisabledBlue = Color(0xFF9BA1F7)
private val VideosLinkBlue = Color(0xFF3355EE)
private val VideosCheckboxRing = Color(0xFFB5B8BE)

/**
 * Clean up videos animated 10-second lavender-violet radar scanning screen.
 */
@Composable
fun VideosScanScreen(
    onPerformScan: suspend () -> VideoCleanScanResult,
    onScanComplete: (VideoCleanScanResult) -> Unit,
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
        val result = scanJob.await()
        progressPercent = 100
        delay(180L)
        onScanComplete(result)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "videos_clean_radar")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 270f,
        targetValue = 630f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "videos_sweep_angle"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VideosHeroViolet)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("videos_scan_screen"),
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
                modifier = Modifier.testTag("videos_scan_back")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = "Clean up videos",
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

        Box(
            modifier = Modifier.size(276.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerRadius = size.minDimension * 0.48f
                val innerOrbRadius = size.minDimension * 0.34f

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
                        color = Color.White.copy(alpha = 0.94f),
                        start = Offset(center.x + innerOrbRadius * 0.62f, center.y),
                        end = Offset(center.x + outerRadius, center.y),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                drawCircle(
                    brush = Brush.radialGradient(
                        0.00f to VideosHeroViolet.copy(alpha = 0.72f),
                        0.48f to VideosHeroViolet.copy(alpha = 0.56f),
                        0.82f to Color(0xFFD5CEFF).copy(alpha = 0.44f),
                        1.00f to Color.White.copy(alpha = 0.62f),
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
                    text = progressPercent.coerceIn(0, 99).toString(),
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
            color = Color.White.copy(alpha = 0.94f)
        )

        Spacer(modifier = Modifier.weight(1.1f))
    }
}

/**
 * Clean up videos 6-category summary hub screen.
 */
@Composable
fun VideosResultScreen(
    scanResult: VideoCleanScanResult,
    selectedVideoIds: Set<String>,
    onBack: () -> Unit,
    onOpenBucket: (VideoCleanBucket) -> Unit,
    onConnectStorageFolder: (Uri) -> Unit,
    onDeleteSelected: suspend (List<ScannedWhatsAppFile>) -> VideoCleanScanResult,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var activeResult by remember(scanResult) { mutableStateOf(scanResult) }
    var confirmDelete by remember { mutableStateOf(false) }
    var isCleaning by remember { mutableStateOf(false) }
    var pendingDeleteBatch by remember { mutableStateOf<List<ScannedWhatsAppFile>?>(null) }

    LaunchedEffect(pendingDeleteBatch) {
        val batch = pendingDeleteBatch ?: return@LaunchedEffect
        isCleaning = true
        activeResult = onDeleteSelected(batch)
        isCleaning = false
        pendingDeleteBatch = null
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onConnectStorageFolder(uri)
    }

    val (heroValue, heroUnit) = ToolsStorageRepository.formatSpaceUsedSplit(activeResult.totalBytes)
    val selectedVideos = remember(activeResult, selectedVideoIds) {
        activeResult.allVideos.filter { it.id in selectedVideoIds }
    }
    val selectedBytes = remember(selectedVideos) {
        selectedVideos.sumOf { it.sizeBytes }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("videos_result_screen")
    ) {
        // Lavender-Violet Hero Header with left total + right glossy cyan-to-violet play squircle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(VideosHeroViolet)
                .statusBarsPadding()
                .clipToBounds()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("videos_result_back")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Text(
                        text = "Clean up videos",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 20.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 26.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = heroValue,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 56.sp,
                                color = Color.White,
                                letterSpacing = (-1).sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = heroUnit,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 19.sp,
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Found",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 16.sp,
                            color = Color.White.copy(alpha = 0.84f)
                        )
                    }

                    // Glossy gradient play squircle anchored near the bottom-right edge
                    VideoHeroPlayEmblem(
                        modifier = Modifier
                            .offset(y = 32.dp)
                            .size(134.dp)
                    )
                }
            }
        }

        // White 6-category list + bottom pill CTA
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.White)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp)
            ) {
                items(VideoCleanBucket.entries, key = { it.name }) { bucket ->
                    val bucketFiles = activeResult.filesFor(bucket)
                    val bucketBytes = activeResult.bytesFor(bucket)
                    val selectedInBucket = bucketFiles.count { it.id in selectedVideoIds }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .clickable(role = Role.Button, onClick = { onOpenBucket(bucket) })
                            .padding(horizontal = 20.dp)
                            .testTag("video_bucket_${bucket.name.lowercase(Locale.ROOT)}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VideoBucketIcon(bucket = bucket, size = 44.dp)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bucket.label,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 17.sp,
                                color = Color(0xFF1A1C1E)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (selectedInBucket > 0) {
                                    "${ToolsStorageRepository.formatBytesExact(bucketBytes)} · $selectedInBucket selected"
                                } else {
                                    ToolsStorageRepository.formatBytesExact(bucketBytes)
                                },
                                fontFamily = InterFontFamily,
                                fontSize = 13.5.sp,
                                color = if (selectedInBucket > 0) VideosLinkBlue else Color(0xFF93979E)
                            )
                        }
                        Text(
                            text = "View",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 14.5.sp,
                            color = VideosLinkBlue
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = VideosLinkBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                item(key = "videos_folder_footer") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(
                            onClick = {
                                folderPicker.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                            },
                            modifier = Modifier.testTag("videos_select_folder_button")
                        ) {
                            Text(
                                text = if (activeResult.hasConnectedFolder) {
                                    "Scan another videos folder"
                                } else {
                                    "Select storage folder to scan videos"
                                },
                                fontFamily = InterFontFamily,
                                fontSize = 13.5.sp,
                                color = ToolsColors.InkSecondary
                            )
                        }
                    }
                }
            }

            // Bottom pinned pill CTA ("Clean up 0 byte" -> "Clean up <size>")
            VideosBottomCleanBar(
                selectedBytes = selectedBytes,
                hasSelection = selectedVideos.isNotEmpty(),
                isCleaning = isCleaning,
                onClick = { if (selectedVideos.isNotEmpty() && !isCleaning) confirmDelete = true },
                testTag = "videos_result_clean_button",
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (confirmDelete && selectedVideos.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Clean up selected videos?") },
            text = {
                Text(
                    "Permanently delete ${selectedVideos.size} video(s) (${ToolsStorageRepository.formatBytesExact(selectedBytes)})?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteBatch = selectedVideos.toList()
                    confirmDelete = false
                }) {
                    Text("Delete", color = ToolsColors.CoralRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Date-grouped 3-column video selection grid screen ("0 selected" + top-right Select-All circle).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoCategoryGridScreen(
    bucket: VideoCleanBucket,
    videos: List<ScannedWhatsAppFile>,
    selectedVideoIds: Set<String>,
    onToggleSelect: (String) -> Unit,
    onToggleSelectAll: (List<String>) -> Unit,
    onBack: () -> Unit,
    onOpenVideo: (ScannedWhatsAppFile) -> Unit,
    onConnectStorageFolder: (Uri) -> Unit,
    onDeleteSelected: suspend (List<ScannedWhatsAppFile>) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var confirmDelete by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var pendingDeleteBatch by remember { mutableStateOf<List<ScannedWhatsAppFile>?>(null) }

    LaunchedEffect(pendingDeleteBatch) {
        val batch = pendingDeleteBatch ?: return@LaunchedEffect
        isDeleting = true
        onDeleteSelected(batch)
        isDeleting = false
        pendingDeleteBatch = null
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onConnectStorageFolder(uri)
    }

    val selectedInBucket = remember(videos, selectedVideoIds) {
        videos.filter { it.id in selectedVideoIds }
    }
    val selectedBytes = remember(selectedInBucket) {
        selectedInBucket.sumOf { it.sizeBytes }
    }
    val allSelected = videos.isNotEmpty() && selectedInBucket.size == videos.size

    val groupedByDate = remember(videos) {
        videos.groupBy { formatVideoSectionDate(it.lastModifiedMs) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("video_category_grid_screen")
    ) {
        // White top bar: Back '<' + "0 selected" + right Select-All circular checkbox
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("video_grid_back")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = "${selectedInBucket.size} selected",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 20.sp,
                color = Color(0xFF111111),
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (videos.isNotEmpty()) {
                        onToggleSelectAll(videos.map { it.id })
                    }
                },
                modifier = Modifier.testTag("video_grid_select_all")
            ) {
                Box(
                    modifier = Modifier
                        .size(23.dp)
                        .clip(CircleShape)
                        .then(
                            if (allSelected) {
                                Modifier.background(VideosActiveBlue)
                            } else {
                                Modifier
                                    .background(Color.Transparent)
                                    .border(1.6.dp, VideosCheckboxRing, CircleShape)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (allSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Deselect all",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.White)
        ) {
            if (videos.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VideoBucketIcon(bucket = bucket, size = 56.dp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "No ${bucket.label.lowercase(Locale.ROOT)} found",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        color = ToolsColors.InkPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Select a folder on your phone (such as DCIM, Movies, or Downloads) to view and clean videos.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = ToolsColors.InkSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            folderPicker.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = VideosActiveBlue),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            text = "Select videos folder",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        bottom = if (selectedInBucket.isNotEmpty()) 104.dp else 20.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    groupedByDate.forEach { (dateHeader, dayVideos) ->
                        item(
                            span = { GridItemSpan(maxLineSpan) },
                            key = "date_hdr_$dateHeader"
                        ) {
                            Text(
                                text = dateHeader,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.5.sp,
                                color = Color(0xFF111111),
                                modifier = Modifier.padding(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = 14.dp,
                                    bottom = 10.dp
                                )
                            )
                        }

                        items(dayVideos, key = { it.id }) { video ->
                            val isSelected = video.id in selectedVideoIds
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .background(Color(0xFFE9EBEF))
                                    .combinedClickable(
                                        onClick = { onToggleSelect(video.id) },
                                        onLongClick = { onOpenVideo(video) }
                                    )
                                    .testTag("video_grid_tile_${video.id}")
                            ) {
                                AsyncImage(
                                    model = video.uri,
                                    contentDescription = video.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Bottom gradient scrim so white file size is crisp on light or dark frames
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.52f))
                                            )
                                        )
                                )

                                Text(
                                    text = ToolsStorageRepository.formatBytesExact(video.sizeBytes),
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.5.sp,
                                    color = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(start = 8.dp, bottom = 6.dp)
                                )

                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .size(23.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (isSelected) {
                                                Modifier.background(VideosActiveBlue)
                                            } else {
                                                Modifier
                                                    .background(Color.White.copy(alpha = 0.25f))
                                                    .border(1.6.dp, Color(0xFFA8ABB2), CircleShape)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Clean up pill appears smoothly when 1+ videos are selected
            androidx.compose.animation.AnimatedVisibility(
                visible = selectedInBucket.isNotEmpty(),
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                VideosBottomCleanBar(
                    selectedBytes = selectedBytes,
                    hasSelection = selectedInBucket.isNotEmpty(),
                    isCleaning = isDeleting,
                    onClick = { if (!isDeleting && selectedInBucket.isNotEmpty()) confirmDelete = true },
                    testTag = "video_grid_clean_button"
                )
            }
        }
    }

    if (confirmDelete && selectedInBucket.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete selected videos?") },
            text = {
                Text(
                    "Permanently delete ${selectedInBucket.size} video(s) (${ToolsStorageRepository.formatBytesExact(selectedBytes)})?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteBatch = selectedInBucket.toList()
                    confirmDelete = false
                }) {
                    Text("Delete", color = ToolsColors.CoralRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun VideoHeroPlayEmblem(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(34.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF70D8FF), Color(0xFF7C83FF))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(48.dp)) {
            val w = size.width
            val h = size.height
            val playPath = Path().apply {
                moveTo(w * 0.24f, h * 0.14f)
                lineTo(w * 0.86f, h * 0.50f)
                lineTo(w * 0.24f, h * 0.86f)
                close()
            }
            drawPath(playPath, Color.White)
            drawPath(
                path = playPath,
                color = Color.White,
                style = Stroke(
                    width = w * 0.12f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

@Composable
private fun VideoBucketIcon(bucket: VideoCleanBucket, size: Dp) {
    when (bucket) {
        VideoCleanBucket.CAMERA -> ToolsVideosIcon(size = size)
        VideoCleanBucket.WHATSAPP -> ToolsWhatsAppSquareIcon(size = size)
        VideoCleanBucket.INSTAGRAM -> ToolsInstagramIcon(size = size)
        VideoCleanBucket.GRAVITY -> ToolsVideosIcon(size = size)
        VideoCleanBucket.SCREEN_RECORDINGS -> ScreenRecordingsBadgeIcon(size = size)
        VideoCleanBucket.OTHER -> ToolsVideosIcon(size = size)
    }
}

@Composable
private fun ScreenRecordingsBadgeIcon(size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFFF6D3B), Color(0xFFF04A24))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.56f)) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(
                color = Color.White,
                radius = this.size.minDimension * 0.42f,
                center = center,
                style = Stroke(width = this.size.minDimension * 0.12f)
            )
            drawCircle(
                color = Color.White,
                radius = this.size.minDimension * 0.20f,
                center = center
            )
        }
    }
}

@Composable
private fun VideosBottomCleanBar(
    selectedBytes: Long,
    hasSelection: Boolean,
    isCleaning: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val label = when {
        isCleaning -> "Cleaning..."
        hasSelection -> "Clean up ${ToolsStorageRepository.formatBytesExact(selectedBytes)}"
        else -> "Clean up 0 byte"
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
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
                onClick = onClick,
                enabled = hasSelection && !isCleaning,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VideosActiveBlue,
                    contentColor = Color.White,
                    disabledContainerColor = VideosDisabledBlue,
                    disabledContentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag(testTag)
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
                    text = label,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp
                )
            }
        }
    }
}

private fun formatVideoSectionDate(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Earlier"
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = timestampMs }
    val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
    val dayDiff = now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> "Today"
        sameYear && dayDiff == 1 -> "Yesterday"
        else -> runCatching {
            SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).format(Date(timestampMs))
        }.getOrDefault("Earlier")
    }
}
