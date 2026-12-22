package com.gravity.browser.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.gravity.browser.data.LargeFilesScanResult
import com.gravity.browser.data.ScannedWhatsAppFile
import com.gravity.browser.data.ToolsFileCategory
import com.gravity.browser.data.ToolsStorageRepository
import com.gravity.browser.ui.components.ToolsAppsAndroidIcon
import com.gravity.browser.ui.components.ToolsColors
import com.gravity.browser.ui.components.ToolsDocumentsIcon
import com.gravity.browser.ui.components.ToolsImagesIcon
import com.gravity.browser.ui.components.ToolsMusicIcon
import com.gravity.browser.ui.components.ToolsOthersDocIcon
import com.gravity.browser.ui.components.ToolsVideosIcon
import com.gravity.browser.ui.components.ToolsZipsIcon
import com.gravity.browser.ui.theme.InterFontFamily
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val LargeFilesViolet = Color(0xFF4F1CD0)
private val LargeFilesActiveBlue = Color(0xFF3F46F3)
private val LargeFilesDisabledBlue = Color(0xFF9BA1F7)
private val LargeFilesSizeBlue = Color(0xFF3355EE)
private val LargeFilesWarningBg = Color(0xFFEEF6FD)
private val LargeFilesWarningAmber = Color(0xFFF58220)
private val LargeFilesFolderAmber = Color(0xFFF5A623)
private val LargeFilesDownloadBlue = Color(0xFF2D7CF6)
private val LargeFilesCheckboxRing = Color(0xFFBDC0C7)
private val LargeFilesPdfCoral = Color(0xFFFF5A4E)

/**
 * Clean up large files animated 10-second radar scanning screen.
 */
@Composable
fun LargeFilesScanScreen(
    onPerformScan: suspend () -> LargeFilesScanResult,
    onScanComplete: (LargeFilesScanResult) -> Unit,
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

    val infiniteTransition = rememberInfiniteTransition(label = "large_files_radar")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 160f,
        targetValue = 520f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "large_files_sweep_angle"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LargeFilesViolet)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("large_files_scan_screen"),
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
                modifier = Modifier.testTag("large_files_scan_back")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = "Clean up large files",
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
                        0.00f to LargeFilesViolet.copy(alpha = 0.72f),
                        0.48f to LargeFilesViolet.copy(alpha = 0.56f),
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
 * Clean up large files checklist screen:
 * - White top bar + permanent-delete warning strip
 * - "Clean large media files (Camera videos/photos)" navigation row
 * - Selectable list of large files with thumbnails/PDF icon, folder badge, date, blue size, circular checkboxes
 * - Pinned bottom pill CTA ("Clean up 0 byte" disabled periwinkle -> "Clean up 108 MB" vibrant royal blue)
 */
@Composable
fun LargeFilesResultScreen(
    scanResult: LargeFilesScanResult,
    onBack: () -> Unit,
    onOpenLargeMedia: () -> Unit,
    onConnectStorageFolder: (Uri) -> Unit,
    onOpenFile: (ScannedWhatsAppFile) -> Unit,
    onDeleteFiles: suspend (List<ScannedWhatsAppFile>) -> LargeFilesScanResult,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var activeResult by remember(scanResult) { mutableStateOf(scanResult) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var isCleaning by remember { mutableStateOf(false) }
    var triggerDeleteBatch by remember { mutableStateOf<List<ScannedWhatsAppFile>?>(null) }

    LaunchedEffect(triggerDeleteBatch) {
        val batch = triggerDeleteBatch ?: return@LaunchedEffect
        isCleaning = true
        activeResult = onDeleteFiles(batch)
        selectedIds = emptySet()
        isCleaning = false
        triggerDeleteBatch = null
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onConnectStorageFolder(uri)
    }

    val selectedFiles = remember(activeResult.allLargeFiles, selectedIds) {
        activeResult.allLargeFiles.filter { it.id in selectedIds }
    }
    val selectedBytes = remember(selectedFiles) {
        selectedFiles.sumOf { it.sizeBytes }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("large_files_result_screen")
    ) {
        LargeFilesTopHeader(
            title = "Clean up large files",
            onBack = onBack,
            backTestTag = "large_files_result_back"
        )

        PermanentDeleteWarningBanner()

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.White)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 104.dp)
            ) {
                // Clean large media files row
                item(key = "large_media_entry_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button, onClick = onOpenLargeMedia)
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                            .testTag("clean_large_media_files_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ToolsImagesIcon(size = 44.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Clean large media files",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 17.sp,
                                color = Color(0xFF1A1C1E)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Camera videos/photos",
                                fontFamily = InterFontFamily,
                                fontSize = 13.5.sp,
                                color = Color(0xFF93979E)
                            )
                        }
                        Text(
                            text = ToolsStorageRepository.formatBytesExact(activeResult.totalLargeMediaBytes),
                            fontFamily = InterFontFamily,
                            fontSize = 14.5.sp,
                            color = LargeFilesSizeBlue
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = LargeFilesSizeBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    HorizontalDivider(thickness = 0.8.dp, color = Color(0xFFEEEEEE))
                }

                if (activeResult.allLargeFiles.isEmpty()) {
                    item(key = "empty_large_files_state") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = LargeFilesActiveBlue.copy(alpha = 0.72f),
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (activeResult.hasConnectedStorageFolder) {
                                    "No large files found"
                                } else {
                                    "Select a storage folder to scan large files"
                                },
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.sp,
                                color = ToolsColors.InkPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Choose Downloads, DCIM, Movies, or another folder on your phone to review and clean large files.",
                                fontFamily = InterFontFamily,
                                fontSize = 13.5.sp,
                                color = ToolsColors.InkSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = {
                                    folderPicker.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = LargeFilesActiveBlue),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("large_files_select_folder_button")
                            ) {
                                Text(
                                    text = "Select storage folder",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                } else {
                    items(activeResult.allLargeFiles, key = { it.id }) { file ->
                        val isChecked = file.id in selectedIds
                        LargeFileChecklistRow(
                            file = file,
                            checked = isChecked,
                            onToggle = {
                                selectedIds = if (isChecked) selectedIds - file.id else selectedIds + file.id
                            },
                            onOpenThumbnail = { onOpenFile(file) }
                        )
                    }

                    item(key = "scan_another_folder_footer") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(
                                onClick = {
                                    folderPicker.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                                },
                                modifier = Modifier.testTag("large_files_change_folder_button")
                            ) {
                                Text(
                                    text = "Scan another storage folder",
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.5.sp,
                                    color = ToolsColors.InkSecondary
                                )
                            }
                        }
                    }
                }
            }

            LargeFilesBottomCleanBar(
                selectedBytes = selectedBytes,
                hasSelection = selectedFiles.isNotEmpty(),
                isCleaning = isCleaning,
                onClick = { if (selectedFiles.isNotEmpty() && !isCleaning) confirmDelete = true },
                testTag = "large_files_clean_button",
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (confirmDelete && selectedFiles.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Permanently delete files?") },
            text = {
                Text(
                    "Delete ${selectedFiles.size} selected file(s) (${ToolsStorageRepository.formatBytesExact(selectedBytes)})? These files cannot be recovered."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    triggerDeleteBatch = selectedFiles.toList()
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
 * Clean large media files (Camera videos/photos) 3-column grid screen.
 */
@Composable
fun LargeMediaFilesScreen(
    scanResult: LargeFilesScanResult,
    onBack: () -> Unit,
    onConnectStorageFolder: (Uri) -> Unit,
    onDeleteFiles: suspend (List<ScannedWhatsAppFile>) -> LargeFilesScanResult,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var activeResult by remember(scanResult) { mutableStateOf(scanResult) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var isCleaning by remember { mutableStateOf(false) }
    var triggerDeleteBatch by remember { mutableStateOf<List<ScannedWhatsAppFile>?>(null) }

    LaunchedEffect(triggerDeleteBatch) {
        val batch = triggerDeleteBatch ?: return@LaunchedEffect
        isCleaning = true
        activeResult = onDeleteFiles(batch)
        selectedIds = emptySet()
        isCleaning = false
        triggerDeleteBatch = null
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onConnectStorageFolder(uri)
    }

    val mediaFiles = activeResult.largeMediaFiles
    val selectedFiles = remember(mediaFiles, selectedIds) {
        mediaFiles.filter { it.id in selectedIds }
    }
    val selectedBytes = remember(selectedFiles) {
        selectedFiles.sumOf { it.sizeBytes }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("large_media_files_screen")
    ) {
        LargeFilesTopHeader(
            title = "Clean up large files",
            onBack = onBack,
            backTestTag = "large_media_back"
        )

        PermanentDeleteWarningBanner()

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.White)
        ) {
            if (mediaFiles.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ToolsImagesIcon(size = 56.dp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "No large camera photos or videos found",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        color = ToolsColors.InkPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Select your DCIM, Pictures, or Movies folder to scan large media files.",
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
                        colors = ButtonDefaults.buttonColors(containerColor = LargeFilesActiveBlue),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            text = "Select media folder",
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
                    contentPadding = PaddingValues(top = 2.dp, bottom = 104.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(mediaFiles, key = { it.id }) { file ->
                        val isSelected = file.id in selectedIds
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .background(Color(0xFF1F2227))
                                .clickable(role = Role.Checkbox) {
                                    selectedIds = if (isSelected) selectedIds - file.id else selectedIds + file.id
                                }
                                .testTag("large_media_tile_${file.id}")
                        ) {
                            AsyncImage(
                                model = file.uri,
                                contentDescription = file.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Bottom dark gradient scrim for crisp white size text
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.56f))
                                        )
                                    )
                            )

                            // Bottom-left file size label (e.g., "18 MB")
                            Text(
                                text = ToolsStorageRepository.formatBytesExact(file.sizeBytes),
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 8.dp, bottom = 6.dp)
                            )

                            // Top-right circular selection checkbox
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(23.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (isSelected) {
                                            Modifier.background(LargeFilesActiveBlue)
                                        } else {
                                            Modifier
                                                .background(Color.Black.copy(alpha = 0.12f))
                                                .border(1.6.dp, Color(0xFFB5B8BE), CircleShape)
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

            LargeFilesBottomCleanBar(
                selectedBytes = selectedBytes,
                hasSelection = selectedFiles.isNotEmpty(),
                isCleaning = isCleaning,
                onClick = { if (selectedFiles.isNotEmpty() && !isCleaning) confirmDelete = true },
                testTag = "large_media_clean_button",
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (confirmDelete && selectedFiles.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Permanently delete media?") },
            text = {
                Text(
                    "Delete ${selectedFiles.size} selected media file(s) (${ToolsStorageRepository.formatBytesExact(selectedBytes)})? These files cannot be recovered."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    triggerDeleteBatch = selectedFiles.toList()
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
private fun LargeFilesTopHeader(
    title: String,
    onBack: () -> Unit,
    backTestTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag(backTestTag)
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = "Back",
                tint = Color(0xFF111111),
                modifier = Modifier.size(30.dp)
            )
        }
        Text(
            text = title,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 20.sp,
            color = Color(0xFF111111),
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.size(48.dp))
    }
}

@Composable
private fun PermanentDeleteWarningBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(LargeFilesWarningBg)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Warning,
            contentDescription = "Warning",
            tint = LargeFilesWarningAmber,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "These files will be permanently deleted from your phone and cannot be recovered.",
            fontFamily = InterFontFamily,
            fontSize = 13.5.sp,
            lineHeight = 18.sp,
            color = Color(0xFF666D77)
        )
    }
}

@Composable
private fun LargeFileChecklistRow(
    file: ScannedWhatsAppFile,
    checked: Boolean,
    onToggle: () -> Unit,
    onOpenThumbnail: () -> Unit
) {
    val folderDisplay = remember(file.relativePath) {
        file.relativePath
            .substringAfterLast('/')
            .ifBlank { "Storage" }
    }
    val isDownloadFolder = folderDisplay.equals("Download", ignoreCase = true) ||
        folderDisplay.equals("Downloads", ignoreCase = true)
    val dateLabel = remember(file.lastModifiedMs) {
        formatLargeFileDate(file.lastModifiedMs)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .testTag("large_file_row_${file.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenThumbnail),
            contentAlignment = Alignment.Center
        ) {
            LargeFileThumbnail(file = file, size = 46.dp)
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = file.name,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                color = Color(0xFF1A1C1E),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isDownloadFolder) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(LargeFilesDownloadBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = LargeFilesFolderAmber,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = folderDisplay,
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    color = Color(0xFF6B7280),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (dateLabel.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = dateLabel,
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        color = Color(0xFFA0A5AD),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = ToolsStorageRepository.formatBytesExact(file.sizeBytes),
            fontFamily = InterFontFamily,
            fontSize = 14.sp,
            color = LargeFilesSizeBlue
        )

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .size(23.dp)
                .clip(CircleShape)
                .then(
                    if (checked) {
                        Modifier.background(LargeFilesActiveBlue)
                    } else {
                        Modifier
                            .background(Color.Transparent)
                            .border(1.5.dp, LargeFilesCheckboxRing, CircleShape)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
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

@Composable
private fun LargeFileThumbnail(file: ScannedWhatsAppFile, size: Dp) {
    val lower = file.name.lowercase(Locale.ROOT)
    val isVisual = file.mimeType.startsWith("image/") ||
        file.mimeType.startsWith("video/") ||
        lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".3gp") ||
        lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp")

    when {
        isVisual -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ToolsColors.InnerStripBg),
                contentAlignment = Alignment.Center
            ) {
                if (file.mimeType.startsWith("video/") || lower.endsWith(".mp4") || lower.endsWith(".mkv")) {
                    ToolsVideosIcon(size = size)
                } else {
                    ToolsImagesIcon(size = size)
                }
                AsyncImage(
                    model = file.uri,
                    contentDescription = file.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        lower.endsWith(".pdf") -> LargeFilePdfBadgeIcon(size = size)
        lower.endsWith(".apk") -> ToolsAppsAndroidIcon(size = size)
        lower.endsWith(".zip") || lower.endsWith(".rar") || lower.endsWith(".7z") -> ToolsZipsIcon(size = size)
        file.category == ToolsFileCategory.AUDIO || file.category == ToolsFileCategory.VOICE_NOTES -> ToolsMusicIcon(size = size)
        file.category == ToolsFileCategory.DOCUMENTS -> ToolsDocumentsIcon(size = size)
        else -> ToolsOthersDocIcon(size = size)
    }
}

@Composable
private fun LargeFilePdfBadgeIcon(size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(LargeFilesPdfCoral),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "PDF",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = Color.White,
                letterSpacing = 0.2.sp
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(11.dp)
            ) {
                val h = this.size.height
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(0f, 0f),
                    size = Size(this.size.width * 0.92f, h * 0.34f),
                    cornerRadius = CornerRadius(h * 0.17f, h * 0.17f)
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(0f, h * 0.62f),
                    size = Size(this.size.width * 0.56f, h * 0.34f),
                    cornerRadius = CornerRadius(h * 0.17f, h * 0.17f)
                )
            }
        }
    }
}

@Composable
private fun LargeFilesBottomCleanBar(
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
                onClick = onClick,
                enabled = hasSelection && !isCleaning,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LargeFilesActiveBlue,
                    contentColor = Color.White,
                    disabledContainerColor = LargeFilesDisabledBlue,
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

private fun formatLargeFileDate(timestampMs: Long): String {
    if (timestampMs <= 0L) return ""
    return runCatching {
        SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).format(Date(timestampMs))
    }.getOrDefault("")
}
