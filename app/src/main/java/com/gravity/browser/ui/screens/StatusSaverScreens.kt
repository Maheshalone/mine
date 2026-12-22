package com.gravity.browser.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.gravity.browser.data.StatusMediaItem
import com.gravity.browser.data.StatusMediaType
import com.gravity.browser.data.ToolsStorageRepository
import com.gravity.browser.data.ToolsStorageSnapshot
import com.gravity.browser.ui.components.ToolsColors
import com.gravity.browser.ui.components.ToolsWhatsAppOutlineIcon
import com.gravity.browser.ui.theme.InterFontFamily

/**
 * Status saver hub matching Images 2 and 9.
 */
@Composable
fun StatusSaverHubScreen(
    snapshot: ToolsStorageSnapshot,
    onBack: () -> Unit,
    onConnectStatusFolder: (android.net.Uri) -> Unit,
    onSaveAll: () -> Unit,
    onOpenRecentStatuses: () -> Unit,
    onOpenSavedStatuses: () -> Unit,
    onOpenCleanWhatsApp: () -> Unit,
    onOpenWhatsAppFiles: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showMoreMenu by remember { mutableStateOf(false) }

    val statusTreePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onConnectStatusFolder(uri)
    }

    val unsavedCount = snapshot.unsavedStatuses.size
    val heroPreview = snapshot.unsavedStatuses.firstOrNull() ?: snapshot.recentStatuses.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ToolsColors.PageBg)
            .testTag("status_saver_hub_screen")
    ) {
        // Full-bleed emerald green header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(ToolsColors.Emerald)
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
                IconButton(onClick = onBack, modifier = Modifier.testTag("status_hub_back")) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = "Status saver",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 20.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    IconButton(onClick = { showMoreMenu = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Choose Status folder") },
                            onClick = {
                                showMoreMenu = false
                                statusTreePicker.launch(ToolsStorageRepository.suggestedStatusesInitialUri())
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Refresh") },
                            onClick = {
                                showMoreMenu = false
                                onRefresh()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = when {
                    snapshot.statusFolderUri == null -> "Connect WhatsApp Status folder"
                    unsavedCount == 1 -> "You have 1 unsaved Status"
                    else -> "You have $unsavedCount unsaved Statuses"
                },
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "If not saved, the status will automatically disappear\nafter 24 hours and cannot be viewed again.",
                fontFamily = InterFontFamily,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                color = Color.White.copy(alpha = 0.92f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 28.dp)
            )

            Spacer(modifier = Modifier.height(22.dp))

            if (heroPreview != null) {
                AsyncImage(
                    model = heroPreview.uri,
                    contentDescription = "Status preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.2f))
                        .clickable(onClick = onOpenRecentStatuses)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    ToolsWhatsAppOutlineIcon(size = 42.dp, tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = {
                    if (snapshot.statusFolderUri == null) {
                        statusTreePicker.launch(ToolsStorageRepository.suggestedStatusesInitialUri())
                    } else {
                        onSaveAll()
                    }
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = ToolsColors.Emerald
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
                    .height(52.dp)
                    .testTag("status_save_all_button")
            ) {
                Text(
                    text = if (snapshot.statusFolderUri == null) "Connect Status folder" else "Save all",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp
                )
            }
        }

        // Top white row group: Statuses within 24 hours & Saved statuses
        Surface(color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .clickable(role = Role.Button, onClick = onOpenRecentStatuses)
                        .padding(horizontal = 18.dp)
                        .testTag("status_row_recent"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Statuses within 24 hours",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.5.sp,
                        color = ToolsColors.InkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (heroPreview != null) {
                        AsyncImage(
                            model = heroPreview.uri,
                            contentDescription = "Recent status thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    } else {
                        Text(
                            text = snapshot.recentStatuses.size.toString(),
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            color = ToolsColors.InkSecondary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = ToolsColors.InkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = ToolsColors.Divider,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clickable(role = Role.Button, onClick = onOpenSavedStatuses)
                        .padding(horizontal = 18.dp)
                        .testTag("status_row_saved"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Saved statuses",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.5.sp,
                        color = ToolsColors.InkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = snapshot.savedStatuses.size.toString(),
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        color = ToolsColors.InkSecondary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = ToolsColors.InkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Bottom white row group: Clean up WhatsApp & WhatsApp files
        Surface(color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clickable(role = Role.Button, onClick = onOpenCleanWhatsApp)
                        .padding(horizontal = 18.dp)
                        .testTag("status_row_clean_whatsapp"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Clean up WhatsApp",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.5.sp,
                        color = ToolsColors.InkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (snapshot.totalWhatsAppBytes > 0L) {
                            "Clean ${ToolsStorageRepository.formatBytes(snapshot.totalWhatsAppBytes)}"
                        } else {
                            "Scan"
                        },
                        fontFamily = InterFontFamily,
                        fontSize = 14.5.sp,
                        color = ToolsColors.CoralRed
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = ToolsColors.InkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = ToolsColors.Divider,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clickable(role = Role.Button, onClick = onOpenWhatsAppFiles)
                        .padding(horizontal = 18.dp)
                        .testTag("status_row_whatsapp_files"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WhatsApp files",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.5.sp,
                        color = ToolsColors.InkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (snapshot.whatsAppFiles.isNotEmpty()) {
                        Text(
                            text = ToolsStorageRepository.formatCount(snapshot.whatsAppFiles.size),
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            color = ToolsColors.InkSecondary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = ToolsColors.InkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        // Pure white fill below WhatsApp files row matching Images 2 and 9
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.White)
                .navigationBarsPadding()
        )
    }
}

/**
 * Statuses within 24 hours (Image 3) & Saved statuses (Image 4).
 */
@Composable
fun StatusMediaListScreen(
    title: String,
    items: List<StatusMediaItem>,
    isSavedScreen: Boolean,
    whatsAppTotalBytes: Long,
    onBack: () -> Unit,
    onSaveItem: (StatusMediaItem) -> Unit,
    onDeleteSavedItem: (StatusMediaItem) -> Unit,
    onShareItem: (StatusMediaItem) -> Unit,
    onCleanClick: () -> Unit,
    onSelectStatusFolder: (android.net.Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var previewItem by remember { mutableStateOf<StatusMediaItem?>(null) }
    val tabs = listOf("All", "Images", "Videos", "Audio")

    val statusTreePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onSelectStatusFolder(uri)
    }

    val filtered = remember(items, selectedTab) {
        when (selectedTab) {
            1 -> items.filter { it.mediaType == StatusMediaType.IMAGE }
            2 -> items.filter { it.mediaType == StatusMediaType.VIDEO }
            3 -> items.filter { it.mediaType == StatusMediaType.AUDIO }
            else -> items
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag(if (isSavedScreen) "saved_statuses_screen" else "recent_statuses_screen")
    ) {
        // White top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Back",
                    tint = ToolsColors.InkPrimary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.5.sp,
                color = ToolsColors.InkPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { statusTreePicker.launch(ToolsStorageRepository.suggestedStatusesInitialUri()) }) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Choose folder",
                    tint = ToolsColors.InkPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            IconButton(onClick = {}) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More options",
                    tint = ToolsColors.InkPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Exact 4-tab bar with crisp black centered underline
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, label ->
                val active = selectedTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clickable(role = Role.Tab, onClick = { selectedTab = index }),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = InterFontFamily,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 15.sp,
                        color = if (active) ToolsColors.InkPrimary else ToolsColors.InkSecondary
                    )
                    if (active) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .width(38.dp)
                                .height(3.dp)
                                .background(ToolsColors.InkPrimary)
                        )
                    }
                }
            }
        }
        HorizontalDivider(thickness = 0.6.dp, color = ToolsColors.Divider)

        // Content grid or Image 4 empty state
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = "No files",
                        tint = Color(0xFF374151),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "No files",
                        fontFamily = InterFontFamily,
                        fontSize = 16.sp,
                        color = Color(0xFF374151)
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .background(ToolsColors.InnerStripBg)
                                .clickable { previewItem = item }
                        ) {
                            if (item.mediaType == StatusMediaType.AUDIO) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0xFFEDE9FE)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Audiotrack,
                                        contentDescription = item.name,
                                        tint = Color(0xFF7C3AED),
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            } else {
                                AsyncImage(
                                    model = item.uri,
                                    contentDescription = item.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (item.mediaType == StatusMediaType.VIDEO) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x88000000)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Video",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom pinned bar matching Image 3 (blue pill Clean) and Image 4 (orange number + orange pill Clean)
        HorizontalDivider(thickness = 0.6.dp, color = ToolsColors.Divider)
        val (sizeVal, sizeUnit) = ToolsStorageRepository.formatBytesSplit(whatsAppTotalBytes)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .navigationBarsPadding()
                .height(68.dp)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSavedScreen) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = sizeVal,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 34.sp,
                        lineHeight = 34.sp,
                        color = ToolsColors.OrangeClean
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.padding(bottom = 3.dp)) {
                        Text(
                            text = sizeUnit,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            color = ToolsColors.OrangeClean
                        )
                        Text(
                            text = "WhatsApp files",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            color = Color(0xFF4B5563)
                        )
                    }
                }
            } else {
                Text(
                    text = "WhatsApp files",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    color = Color(0xFF4B5563),
                    modifier = Modifier.weight(1f)
                )
            }

            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clickable(role = Role.Button, onClick = onCleanClick)
                    .testTag("status_list_clean_button"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = if (isSavedScreen) ToolsColors.OrangeClean else ToolsColors.CleanBlue,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Clean",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }

    previewItem?.let { item ->
        Dialog(
            onDismissRequest = { previewItem = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AsyncImage(
                    model = item.uri,
                    contentDescription = item.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 64.dp)
                )
                IconButton(
                    onClick = { previewItem = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close preview",
                        tint = Color.White
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    if (!isSavedScreen && !item.isSaved) {
                        Button(
                            onClick = {
                                onSaveItem(item)
                                previewItem = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ToolsColors.Emerald)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save")
                        }
                    }
                    Button(
                        onClick = { onShareItem(item) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF374151))
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share")
                    }
                    if (isSavedScreen) {
                        Button(
                            onClick = {
                                onDeleteSavedItem(item)
                                previewItem = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ToolsColors.CoralRed)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }
}
