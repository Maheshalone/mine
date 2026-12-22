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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import com.gravity.browser.data.ScannedWhatsAppFile
import com.gravity.browser.data.ToolsFileCategory
import com.gravity.browser.data.ToolsStorageRepository
import com.gravity.browser.data.ToolsStorageSnapshot
import com.gravity.browser.ui.components.ToolsColors
import com.gravity.browser.ui.components.ToolsDatabaseIcon
import com.gravity.browser.ui.components.ToolsDocumentsIcon
import com.gravity.browser.ui.components.ToolsImagesIcon
import com.gravity.browser.ui.components.ToolsMusicIcon
import com.gravity.browser.ui.components.ToolsStickersIcon
import com.gravity.browser.ui.components.ToolsVideosIcon
import com.gravity.browser.ui.components.ToolsVoiceNotesIcon
import com.gravity.browser.ui.theme.InterFontFamily
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

private val WhatsAppEmerald = Color(0xFF02AC66)
private val WhatsAppLinkBlue = Color(0xFF2D5BFF)

/**
 * Clean up WhatsApp animated radar scanning screen.
 * Smoothly animates radar sweep and percentage from 0% up to 99% while running
 * the native WhatsApp SAF/storage scan, then transitions into WhatsAppCleanResultScreen.
 */
@Composable
fun WhatsAppScanScreen(
    onPerformScan: suspend ((Int) -> Unit) -> List<ScannedWhatsAppFile>,
    onScanComplete: (List<ScannedWhatsAppFile>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var progressPercent by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val scanJob = async {
            onPerformScan { pct ->
                if (pct > progressPercent) progressPercent = pct.coerceIn(0, 99)
            }
        }
        while (scanJob.isActive) {
            if (progressPercent < 92) {
                progressPercent = (progressPercent + 4).coerceAtMost(92)
            }
            delay(45L)
        }
        val scannedFiles = scanJob.await()
        progressPercent = 100
        delay(180L)
        onScanComplete(scannedFiles)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "wa_radar_scan")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_sweep"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WhatsAppEmerald)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("whatsapp_scan_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header: Back '<' + Centered "Clean up WhatsApp"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("whatsapp_scan_back")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = "Clean up WhatsApp",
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

        // Animated glowing radar orb with rotating sweep wedge + crisp leading white ray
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

                // Soft luminous frosted emerald-to-white glass orb
                drawCircle(
                    brush = Brush.radialGradient(
                        0.00f to WhatsAppEmerald.copy(alpha = 0.72f),
                        0.46f to WhatsAppEmerald.copy(alpha = 0.56f),
                        0.82f to Color(0xFF9DE8C6).copy(alpha = 0.44f),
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
 * Clean up WhatsApp results screen:
 * - Pinned Emerald hero header showing Space used
 * - Flat transition into crisp white scrollable sheet
 * - Images more than 1 month ago (4-thumbnail preview strip + emerald pill CTA)
 * - Documents more than 1 month ago (file list with icons & sizes + emerald pill CTA)
 * - WhatsApp files 8-category list (Videos, Audio, Images, Gifs, Documents, Stickers, Database, Voice notes)
 */
@Composable
fun WhatsAppCleanResultScreen(
    snapshot: ToolsStorageSnapshot,
    onBack: () -> Unit,
    onConnectWhatsAppFolder: (Uri) -> Unit,
    onOpenCategory: (ToolsFileCategory) -> Unit,
    onDeleteFiles: suspend (List<ScannedWhatsAppFile>) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var pendingDeleteFiles by remember { mutableStateOf<List<ScannedWhatsAppFile>?>(null) }
    var pendingDeleteLabel by remember { mutableStateOf("") }
    var cleaningTag by remember { mutableStateOf<String?>(null) }
    var confirmedDeleteBatch by remember { mutableStateOf<Pair<String, List<ScannedWhatsAppFile>>?>(null) }

    LaunchedEffect(confirmedDeleteBatch) {
        val batch = confirmedDeleteBatch ?: return@LaunchedEffect
        cleaningTag = batch.first
        onDeleteFiles(batch.second)
        cleaningTag = null
        confirmedDeleteBatch = null
    }

    val waTreePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onConnectWhatsAppFolder(uri)
    }

    val (totalVal, totalUnit) = ToolsStorageRepository.formatSpaceUsedSplit(snapshot.totalWhatsAppBytes)
    val oldImages = snapshot.oldImages
    val oldImagesBytes = oldImages.sumOf { it.sizeBytes }
    val oldDocs = snapshot.oldDocuments
    val oldDocsBytes = oldDocs.sumOf { it.sizeBytes }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("whatsapp_clean_result_screen")
    ) {
        // Pinned Emerald Hero Header with flat edge into white list
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(WhatsAppEmerald)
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
                    modifier = Modifier.testTag("whatsapp_result_back")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = "Clean up WhatsApp",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 20.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.size(48.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = totalVal,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 58.sp,
                    color = Color.White,
                    letterSpacing = (-1).sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = totalUnit,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                    color = Color.White,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Space used",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 15.5.sp,
                color = Color.White.copy(alpha = 0.88f)
            )
        }

        // Scrollable white body
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.White),
            contentPadding = PaddingValues(top = 18.dp, bottom = 28.dp)
        ) {
            if (snapshot.whatsAppFolderUri == null) {
                item(key = "connect_banner") {
                    Surface(
                        color = WhatsAppEmerald.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Grant access to your WhatsApp folder to scan images, documents, videos, stickers, and backups",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = ToolsColors.InkPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    waTreePicker.launch(ToolsStorageRepository.suggestedWhatsAppMediaInitialUri())
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppEmerald),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("whatsapp_connect_folder_button")
                            ) {
                                Text(
                                    text = "Select WhatsApp folder",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Section 1: Images more than 1 month ago
            if (oldImages.isNotEmpty()) {
                item(key = "old_images_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                    ) {
                        Text(
                            text = "Images more than 1 month ago (${ToolsStorageRepository.formatCount(oldImages.size)})",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.5.sp,
                            color = ToolsColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            oldImages.take(4).forEach { file ->
                                AsyncImage(
                                    model = file.uri,
                                    contentDescription = file.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ToolsColors.InnerStripBg)
                                        .clickable { onOpenCategory(ToolsFileCategory.IMAGES) }
                                )
                            }
                            repeat((4 - oldImages.size).coerceAtLeast(0)) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        val isCleaningImages = cleaningTag == "images"
                        Button(
                            onClick = {
                                if (cleaningTag == null) {
                                    pendingDeleteFiles = oldImages
                                    pendingDeleteLabel =
                                        "${ToolsStorageRepository.formatCount(oldImages.size)} old images (${ToolsStorageRepository.formatBytesExact(oldImagesBytes)})"
                                }
                            },
                            enabled = cleaningTag == null,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppEmerald,
                                contentColor = Color.White,
                                disabledContainerColor = WhatsAppEmerald.copy(alpha = 0.5f),
                                disabledContentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("clean_old_images_button")
                        ) {
                            if (isCleaningImages) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = if (isCleaningImages) {
                                    "Cleaning..."
                                } else {
                                    "Clean up ${ToolsStorageRepository.formatBytesExact(oldImagesBytes)}"
                                },
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.5.sp
                            )
                        }
                    }
                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = Color(0xFFEEEEEE),
                        modifier = Modifier.padding(top = 20.dp, bottom = 18.dp)
                    )
                }
            }

            // Section 2: Documents more than 1 month ago
            if (oldDocs.isNotEmpty()) {
                item(key = "old_docs_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                    ) {
                        Text(
                            text = "Documents more than 1 month ago (${ToolsStorageRepository.formatCount(oldDocs.size)})",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.5.sp,
                            color = ToolsColors.InkPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        oldDocs.take(2).forEach { doc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenCategory(ToolsFileCategory.DOCUMENTS) }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ToolsDocumentsIcon(size = 44.dp)
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.name,
                                        fontFamily = InterFontFamily,
                                        fontSize = 16.sp,
                                        color = Color(0xFF1A1C1E),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = ToolsStorageRepository.formatBytesExact(doc.sizeBytes),
                                        fontFamily = InterFontFamily,
                                        fontSize = 13.5.sp,
                                        color = Color(0xFF93979E)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        val isCleaningDocs = cleaningTag == "docs"
                        Button(
                            onClick = {
                                if (cleaningTag == null) {
                                    pendingDeleteFiles = oldDocs
                                    pendingDeleteLabel =
                                        "${ToolsStorageRepository.formatCount(oldDocs.size)} old documents (${ToolsStorageRepository.formatBytesExact(oldDocsBytes)})"
                                }
                            },
                            enabled = cleaningTag == null,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppEmerald,
                                contentColor = Color.White,
                                disabledContainerColor = WhatsAppEmerald.copy(alpha = 0.5f),
                                disabledContentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("clean_old_docs_button")
                        ) {
                            if (isCleaningDocs) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = if (isCleaningDocs) {
                                    "Cleaning..."
                                } else {
                                    "Clean up ${ToolsStorageRepository.formatBytesExact(oldDocsBytes)}"
                                },
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.5.sp
                            )
                        }
                    }
                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = Color(0xFFEEEEEE),
                        modifier = Modifier.padding(top = 20.dp, bottom = 14.dp)
                    )
                }
            }

            // Section 3: WhatsApp files 8-category list
            item(key = "wa_files_header") {
                Text(
                    text = "WhatsApp files",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.5.sp,
                    color = ToolsColors.InkPrimary,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }

            val rows = listOf(
                ToolsFileCategory.VIDEOS,
                ToolsFileCategory.AUDIO,
                ToolsFileCategory.IMAGES,
                ToolsFileCategory.GIFS,
                ToolsFileCategory.DOCUMENTS,
                ToolsFileCategory.STICKERS,
                ToolsFileCategory.DATABASE,
                ToolsFileCategory.VOICE_NOTES
            )

            items(rows, key = { it.name }) { category ->
                val categoryBytes = snapshot.bytesForCategory(category)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clickable(role = Role.Button, onClick = { onOpenCategory(category) })
                        .padding(horizontal = 18.dp)
                        .testTag("whatsapp_category_${category.name.lowercase(Locale.ROOT)}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WhatsAppCategoryIcon(category = category, size = 44.dp)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = category.label,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 16.5.sp,
                        color = Color(0xFF1A1C1E),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = ToolsStorageRepository.formatBytesExact(categoryBytes),
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                        color = WhatsAppLinkBlue
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = WhatsAppLinkBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (snapshot.whatsAppFolderUri != null) {
                item(key = "change_folder_footer") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(
                            onClick = {
                                waTreePicker.launch(ToolsStorageRepository.suggestedWhatsAppMediaInitialUri())
                            },
                            modifier = Modifier.testTag("whatsapp_change_folder_button")
                        ) {
                            Text(
                                text = "Change WhatsApp folder",
                                fontFamily = InterFontFamily,
                                fontSize = 13.5.sp,
                                color = ToolsColors.InkSecondary
                            )
                        }
                    }
                }
            }

            item(key = "nav_pad") {
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }

    pendingDeleteFiles?.let { filesToDelete ->
        val tag = if (filesToDelete === oldImages) "images" else "docs"
        AlertDialog(
            onDismissRequest = { pendingDeleteFiles = null },
            title = { Text("Clean up WhatsApp files?") },
            text = { Text("Permanently delete $pendingDeleteLabel from your connected WhatsApp folder?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmedDeleteBatch = tag to filesToDelete
                    pendingDeleteFiles = null
                }) {
                    Text("Clean up", color = ToolsColors.CoralRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteFiles = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Tabbed WhatsApp Files browser with search, date grouping, multi-select, and native delete.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WhatsAppFilesScreen(
    snapshot: ToolsStorageSnapshot,
    initialCategory: ToolsFileCategory,
    onBack: () -> Unit,
    onConnectWhatsAppFolder: (Uri) -> Unit,
    onOpenFile: (ScannedWhatsAppFile) -> Unit,
    onDeleteFiles: suspend (List<ScannedWhatsAppFile>) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showMoreMenu by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var confirmDeleteSelected by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var pendingDeleteBatch by remember { mutableStateOf<List<ScannedWhatsAppFile>?>(null) }

    BackHandler {
        when {
            selectionMode -> {
                selectionMode = false
                selectedIds = emptySet()
            }
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            else -> onBack()
        }
    }

    LaunchedEffect(pendingDeleteBatch) {
        val batch = pendingDeleteBatch ?: return@LaunchedEffect
        isDeleting = true
        onDeleteFiles(batch)
        selectedIds = emptySet()
        selectionMode = false
        isDeleting = false
        pendingDeleteBatch = null
    }

    val waTreePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onConnectWhatsAppFolder(uri)
    }

    val tabs = listOf(
        ToolsFileCategory.IMAGES,
        ToolsFileCategory.VIDEOS,
        ToolsFileCategory.STICKERS,
        ToolsFileCategory.DOCUMENTS,
        ToolsFileCategory.AUDIO,
        ToolsFileCategory.GIFS,
        ToolsFileCategory.VOICE_NOTES,
        ToolsFileCategory.DATABASE
    )

    val filtered = remember(snapshot.whatsAppFiles, selectedCategory, searchQuery) {
        snapshot.filesForCategory(selectedCategory).filter {
            searchQuery.isBlank() || it.name.contains(searchQuery.trim(), ignoreCase = true)
        }
    }

    val selectedFiles = remember(filtered, selectedIds) {
        filtered.filter { it.id in selectedIds }
    }
    val selectedBytes = remember(selectedFiles) {
        selectedFiles.sumOf { it.sizeBytes }
    }

    val isVisualGrid = selectedCategory in setOf(
        ToolsFileCategory.IMAGES,
        ToolsFileCategory.VIDEOS,
        ToolsFileCategory.STICKERS,
        ToolsFileCategory.GIFS
    )

    val groupedByDay = remember(filtered) {
        filtered.groupBy { bucketDateLabel(it.lastModifiedMs) }
    }

    fun toggleSelect(file: ScannedWhatsAppFile) {
        selectedIds = if (file.id in selectedIds) {
            selectedIds - file.id
        } else {
            selectedIds + file.id
        }
        if (selectedIds.isEmpty()) {
            selectionMode = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("whatsapp_files_screen")
    ) {
        // White top bar with search & multi-select controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (selectionMode) {
                        selectionMode = false
                        selectedIds = emptySet()
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier.testTag("whatsapp_files_back")
            ) {
                Icon(
                    imageVector = if (selectionMode) Icons.Rounded.Close else Icons.Rounded.ChevronLeft,
                    contentDescription = if (selectionMode) "Cancel selection" else "Back",
                    tint = ToolsColors.InkPrimary,
                    modifier = Modifier.size(if (selectionMode) 24.dp else 30.dp)
                )
            }
            if (selectionMode) {
                Text(
                    text = "${selectedFiles.size} selected",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = ToolsColors.InkPrimary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        selectedIds = if (selectedIds.size == filtered.size) {
                            emptySet()
                        } else {
                            filtered.map { it.id }.toSet()
                        }
                    },
                    modifier = Modifier.testTag("whatsapp_files_select_all")
                ) {
                    Text(
                        text = if (selectedIds.size == filtered.size && filtered.isNotEmpty()) "Clear" else "Select all",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        color = WhatsAppEmerald
                    )
                }
            } else if (searchOpen) {
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search ${selectedCategory.label.lowercase(Locale.ROOT)}...") },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    searchQuery = ""
                    searchOpen = false
                }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close search", tint = ToolsColors.InkPrimary)
                }
            } else {
                Text(
                    text = "WhatsApp",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 19.sp,
                    color = ToolsColors.InkPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { searchOpen = true }) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search files", tint = ToolsColors.InkPrimary)
                }
                Box {
                    IconButton(onClick = { showMoreMenu = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = ToolsColors.InkPrimary)
                    }
                    DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                        if (filtered.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Select files to clean") },
                                onClick = {
                                    showMoreMenu = false
                                    selectionMode = true
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Choose WhatsApp folder") },
                            onClick = {
                                showMoreMenu = false
                                waTreePicker.launch(ToolsStorageRepository.suggestedWhatsAppMediaInitialUri())
                            }
                        )
                    }
                }
            }
        }

        // Scrollable horizontal category tab strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .height(44.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { cat ->
                val active = cat == selectedCategory
                Box(
                    modifier = Modifier
                        .height(44.dp)
                        .clickable(
                            role = Role.Tab,
                            onClick = {
                                selectedCategory = cat
                                selectionMode = false
                                selectedIds = emptySet()
                            }
                        )
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cat.label,
                        fontFamily = InterFontFamily,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 15.5.sp,
                        color = if (active) ToolsColors.InkPrimary else ToolsColors.InkSecondary
                    )
                    if (active) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .width(52.dp)
                                .height(3.dp)
                                .background(ToolsColors.InkPrimary)
                        )
                    }
                }
            }
        }
        HorizontalDivider(thickness = 0.6.dp, color = ToolsColors.Divider)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = "No files",
                            tint = Color(0xFF374151),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (snapshot.whatsAppFolderUri == null) {
                                "Connect your WhatsApp folder to browse files"
                            } else {
                                "No ${selectedCategory.label.lowercase(Locale.ROOT)} found"
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            color = ToolsColors.InkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                        if (snapshot.whatsAppFolderUri == null) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    waTreePicker.launch(ToolsStorageRepository.suggestedWhatsAppMediaInitialUri())
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppEmerald)
                            ) {
                                Text("Select WhatsApp folder")
                            }
                        }
                    }
                }
            } else if (isVisualGrid) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = if (selectionMode) 96.dp else 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                    verticalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                    groupedByDay.forEach { (dayLabel, dayFiles) ->
                        item(span = { GridItemSpan(maxLineSpan) }, key = "hdr_$dayLabel") {
                            Text(
                                text = dayLabel,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.5.sp,
                                color = ToolsColors.InkPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                        items(dayFiles, key = { it.id }) { file ->
                            val isSelected = file.id in selectedIds
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .background(ToolsColors.InnerStripBg)
                                    .combinedClickable(
                                        onClick = {
                                            if (selectionMode) toggleSelect(file) else onOpenFile(file)
                                        },
                                        onLongClick = {
                                            selectionMode = true
                                            toggleSelect(file)
                                        }
                                    )
                            ) {
                                AsyncImage(
                                    model = file.uri,
                                    contentDescription = file.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (selectionMode) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) WhatsAppEmerald else Color.Black.copy(alpha = 0.35f)
                                            )
                                            .border(1.5.dp, Color.White, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = if (selectionMode) 96.dp else 18.dp)
                ) {
                    groupedByDay.forEach { (dayLabel, dayFiles) ->
                        item(key = "hdr_$dayLabel") {
                            Text(
                                text = dayLabel,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                color = ToolsColors.InkSecondary,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                            )
                        }
                        items(dayFiles, key = { it.id }) { file ->
                            val isSelected = file.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {
                                            if (selectionMode) toggleSelect(file) else onOpenFile(file)
                                        },
                                        onLongClick = {
                                            selectionMode = true
                                            toggleSelect(file)
                                        }
                                    )
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selectionMode) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) WhatsAppEmerald else Color.Transparent)
                                            .border(
                                                1.5.dp,
                                                if (isSelected) WhatsAppEmerald else Color(0xFFC5C7CE),
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                }
                                WhatsAppCategoryIcon(category = file.category, size = 42.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = file.name,
                                        fontFamily = InterFontFamily,
                                        fontSize = 15.sp,
                                        color = ToolsColors.InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = ToolsStorageRepository.formatBytesExact(file.sizeBytes),
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.5.sp,
                                        color = ToolsColors.InkSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom selection delete bar
            if (selectionMode && selectedFiles.isNotEmpty()) {
                Surface(
                    color = Color.White,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Button(
                            onClick = { if (!isDeleting) confirmDeleteSelected = true },
                            enabled = !isDeleting,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppEmerald,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("whatsapp_files_delete_selected_button")
                        ) {
                            if (isDeleting) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = if (isDeleting) {
                                    "Cleaning..."
                                } else {
                                    "Clean up ${ToolsStorageRepository.formatBytesExact(selectedBytes)} (${selectedFiles.size})"
                                },
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmDeleteSelected && selectedFiles.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { confirmDeleteSelected = false },
            title = { Text("Delete selected files?") },
            text = {
                Text(
                    "Permanently delete ${selectedFiles.size} files (${ToolsStorageRepository.formatBytesExact(selectedBytes)})?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteBatch = selectedFiles.toList()
                    confirmDeleteSelected = false
                }) {
                    Text("Delete", color = ToolsColors.CoralRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteSelected = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun WhatsAppCategoryIcon(category: ToolsFileCategory, size: Dp) {
    when (category) {
        ToolsFileCategory.VIDEOS -> ToolsVideosIcon(size = size)
        ToolsFileCategory.AUDIO -> ToolsMusicIcon(size = size)
        ToolsFileCategory.IMAGES -> ToolsImagesIcon(size = size, cyanVariant = false)
        ToolsFileCategory.GIFS -> ToolsImagesIcon(size = size, cyanVariant = true)
        ToolsFileCategory.DOCUMENTS -> ToolsDocumentsIcon(size = size)
        ToolsFileCategory.STICKERS -> ToolsStickersIcon(size = size)
        ToolsFileCategory.DATABASE -> ToolsDatabaseIcon(size = size)
        ToolsFileCategory.VOICE_NOTES -> ToolsVoiceNotesIcon(size = size)
    }
}

private fun bucketDateLabel(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Earlier"
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = timestampMs }
    return when {
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) -> "Today"
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR) == 1 -> "Yesterday"
        else -> "Earlier"
    }
}
