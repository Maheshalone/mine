package com.gravity.browser.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.gravity.browser.R
import com.gravity.browser.data.ToolsFileCategory
import com.gravity.browser.data.ToolsStorageRepository
import com.gravity.browser.data.ToolsStorageSnapshot
import com.gravity.browser.ui.components.MusicDiscArtTile
import com.gravity.browser.ui.components.ToolsAppsAndroidIcon
import com.gravity.browser.ui.components.ToolsColors
import com.gravity.browser.ui.components.ToolsDocumentsIcon
import com.gravity.browser.ui.components.ToolsDownloadsIcon
import com.gravity.browser.ui.components.ToolsImagesIcon
import com.gravity.browser.ui.components.ToolsInstagramIcon
import com.gravity.browser.ui.components.ToolsLargeFilesFolderOutlineIcon
import com.gravity.browser.ui.components.ToolsMusicIcon
import com.gravity.browser.ui.components.ToolsOthersDocIcon
import com.gravity.browser.ui.components.ToolsPagesIcon
import com.gravity.browser.ui.components.ToolsStoragePhoneIcon
import com.gravity.browser.ui.components.ToolsVideosIcon
import com.gravity.browser.ui.components.ToolsVideosOutlineIcon
import com.gravity.browser.ui.components.ToolsWebCachePlanetIcon
import com.gravity.browser.ui.components.ToolsWhatsAppOutlineIcon
import com.gravity.browser.ui.components.ToolsWhatsAppSquareIcon
import com.gravity.browser.ui.components.ToolsZipsIcon
import com.gravity.browser.ui.theme.InterFontFamily

/**
 * Tools / Files hub screen matching image_d7189461.png (collapsed) & image_1fee19e8.png (expanded)
 * while keeping QuickBrowse's own BrowserBottomBar at the bottom.
 */
@Composable
fun ToolsScreen(
    snapshot: ToolsStorageSnapshot,
    tabCount: Int = 1,
    isIncognito: Boolean = false,
    isPlayingAudio: Boolean,
    playingAudioName: String?,
    onBackHome: () -> Unit,
    onNewTab: () -> Unit = {},
    onOpenTabs: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenStatusSaver: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenFileManagerRecent: () -> Unit = onOpenDownloads,
    onOpenHistory: () -> Unit = {},
    onOpenWhatsAppScan: () -> Unit,
    onOpenLargeFilesScan: () -> Unit = onOpenWhatsAppScan,
    onOpenVideosCleanScan: () -> Unit = onOpenWhatsAppScan,
    onOpenMusicLibrary: () -> Unit = {},
    onOpenFileManagerVideos: () -> Unit = {},
    onOpenFileManagerImages: () -> Unit = {},
    onOpenFileManagerApps: () -> Unit = {},
    onOpenFileManagerZips: () -> Unit = {},
    onOpenFileManagerPages: () -> Unit = {},
    onOpenFileManagerInstagram: () -> Unit = {},
    onOpenFileManagerOthers: () -> Unit = {},
    onOpenFileManagerStorage: () -> Unit = {},
    onOpenWhatsAppFilesCategory: (ToolsFileCategory) -> Unit,
    onToggleAudio: (Uri?, String?) -> Unit,
    onCleanJunk: () -> Unit,
    onCleanWebCache: () -> Unit,
    onRefresh: () -> Unit,
    onConnectStatusFolder: (Uri) -> Unit,
    onConnectWhatsAppFolder: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackHome)

    val context = LocalContext.current
    var showMoreMenu by remember { mutableStateOf(false) }
    var expandCategories by remember { mutableStateOf(false) }
    var lastPickedDocUri by remember { mutableStateOf<Uri?>(null) }
    var lastPickedDocName by remember { mutableStateOf<String?>(null) }

    val openDocumentUri: (Uri, String?) -> Unit = { uri, mimeType ->
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType ?: context.contentResolver.getType(uri) ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Open document"))
        }.onFailure {
            Toast.makeText(context, "No app available to open this document", Toast.LENGTH_SHORT).show()
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            lastPickedDocUri = uri
            lastPickedDocName = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
                ?: "Selected document"
            openDocumentUri(uri, context.contentResolver.getType(uri))
        }
    }

    val statusTreePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onConnectStatusFolder(uri)
    }

    val whatsAppTreePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onConnectWhatsAppFolder(uri)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ToolsColors.PageBg)
            .testTag("tools_screen")
    ) {
        // Top Header: "Tools" + Search + More
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ToolsColors.PageBg)
                .statusBarsPadding()
                .height(58.dp)
                .padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tools",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 27.sp,
                color = ToolsColors.InkPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("tools_search_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = ToolsColors.InkPrimary,
                    modifier = Modifier.size(25.dp)
                )
            }
            Box {
                IconButton(
                    onClick = { showMoreMenu = true },
                    modifier = Modifier.testTag("tools_more_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More options",
                        tint = ToolsColors.InkPrimary,
                        modifier = Modifier.size(25.dp)
                    )
                }
                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Refresh storage") },
                        onClick = {
                            showMoreMenu = false
                            onRefresh()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Connect Status folder") },
                        onClick = {
                            showMoreMenu = false
                            statusTreePicker.launch(ToolsStorageRepository.suggestedStatusesInitialUri())
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Connect WhatsApp folder") },
                        onClick = {
                            showMoreMenu = false
                            whatsAppTreePicker.launch(ToolsStorageRepository.suggestedWhatsAppMediaInitialUri())
                        }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(ToolsColors.PageBg),
            contentPadding = PaddingValues(start = 11.dp, end = 11.dp, top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            // Card 1: Status saver
            item(key = "status_saver_card") {
                ToolsWhiteCard {
                    CardHeaderRow(
                        title = "Status saver",
                        actionText = "Manage",
                        onActionClick = onOpenStatusSaver,
                        testTag = "tools_status_manage"
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        onClick = onOpenStatusSaver,
                        color = ToolsColors.InnerStripBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ToolsColors.InnerStripBorder),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 76.dp)
                            .testTag("tools_status_strip")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 13.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val firstStatus = snapshot.unsavedStatuses.firstOrNull()
                                ?: snapshot.recentStatuses.firstOrNull()
                            if (firstStatus != null) {
                                AsyncImage(
                                    model = firstStatus.uri,
                                    contentDescription = "Latest status preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(55.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_status_preview),
                                    contentDescription = "Latest status preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(55.dp)
                                        .clip(CircleShape)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            val unsavedCount = if (snapshot.statusFolderUri == null) 1 else snapshot.unsavedStatuses.size
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(
                                        SpanStyle(
                                            color = if (unsavedCount > 0) ToolsColors.CoralRed else ToolsColors.Emerald,
                                            fontWeight = FontWeight.Normal
                                        )
                                    ) {
                                        append("$unsavedCount")
                                    }
                                    withStyle(SpanStyle(color = ToolsColors.InkPrimary)) {
                                        append(" unsaved")
                                    }
                                },
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                modifier = Modifier.weight(1f)
                            )
                            ToolsOutlinedPillButton(
                                label = "View",
                                onClick = onOpenStatusSaver,
                                testTag = "tools_status_view_button"
                            )
                        }
                    }
                }
            }

            // Card 2: Documents
            item(key = "documents_card") {
                val scannedDocs = remember(snapshot.whatsAppFiles) {
                    snapshot.filesForCategory(ToolsFileCategory.DOCUMENTS)
                }
                val latestDoc = scannedDocs.firstOrNull()
                val secondDoc = scannedDocs.getOrNull(1)
                val activeDocUri = lastPickedDocUri ?: latestDoc?.uri
                val activeDocName = lastPickedDocName ?: latestDoc?.name
                val activeDocMime = if (lastPickedDocUri != null) null else latestDoc?.mimeType
                val documentMimeTypes = arrayOf(
                    "application/pdf",
                    "application/msword",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "application/vnd.ms-excel",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "application/vnd.ms-powerpoint",
                    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                    "text/*"
                )

                ToolsWhiteCard {
                    CardHeaderRow(
                        title = "Documents",
                        actionText = "All docs",
                        onActionClick = {
                            if (scannedDocs.isNotEmpty() || snapshot.whatsAppFolderUri != null) {
                                onOpenWhatsAppFilesCategory(ToolsFileCategory.DOCUMENTS)
                            } else {
                                documentPicker.launch(documentMimeTypes)
                            }
                        },
                        testTag = "tools_documents_all"
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        onClick = {
                            if (activeDocUri != null) {
                                openDocumentUri(activeDocUri, activeDocMime)
                            } else {
                                documentPicker.launch(documentMimeTypes)
                            }
                        },
                        color = ToolsColors.InnerStripBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ToolsColors.InnerStripBorder),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 76.dp)
                            .testTag("tools_documents_strip")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 13.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ToolsDocumentsIcon(size = 46.dp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeDocName ?: "Open documents",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.5.sp,
                                    color = ToolsColors.InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = when {
                                        latestDoc != null && lastPickedDocUri == null -> {
                                            val ext = latestDoc.name.substringAfterLast('.', "DOC").uppercase()
                                            "$ext • ${ToolsStorageRepository.formatBytes(latestDoc.sizeBytes)}"
                                        }
                                        snapshot.documentsCount > 0 -> {
                                            "${snapshot.documentsCount} documents available"
                                        }
                                        else -> "PDF, Word, Excel & text files"
                                    },
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    color = ToolsColors.InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            ToolsOutlinedPillButton(
                                label = if (activeDocUri != null) "Open" else "Browse",
                                onClick = {
                                    if (activeDocUri != null) {
                                        openDocumentUri(activeDocUri, activeDocMime)
                                    } else {
                                        documentPicker.launch(documentMimeTypes)
                                    }
                                },
                                testTag = "tools_documents_action_button"
                            )
                        }
                    }

                    if (secondDoc != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(role = Role.Button) {
                                    openDocumentUri(secondDoc.uri, secondDoc.mimeType)
                                }
                                .padding(horizontal = 4.dp)
                                .testTag("tools_documents_second_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = secondDoc.name,
                                fontFamily = InterFontFamily,
                                fontSize = 14.5.sp,
                                color = ToolsColors.InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = ToolsStorageRepository.formatBytes(secondDoc.sizeBytes),
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                color = ToolsColors.InkSecondary
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = ToolsColors.InkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Card 3: File manager
            item(key = "file_manager_card") {
                ToolsWhiteCard {
                    CardHeaderRow(
                        title = "File manager",
                        actionText = "Recent",
                        onActionClick = onOpenFileManagerRecent,
                        testTag = "tools_file_manager_recent"
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    // 4-column category grid (35dp icons, proportional 9dp radius)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CategoryTile(
                            label = "Downloads",
                            count = snapshot.downloadsCount,
                            onClick = onOpenDownloads,
                            modifier = Modifier.weight(1f),
                            icon = { ToolsDownloadsIcon(size = 35.dp) }
                        )
                        CategoryTile(
                            label = "Music",
                            count = snapshot.musicCount,
                            onClick = onOpenMusicLibrary,
                            modifier = Modifier.weight(1f),
                            icon = { ToolsMusicIcon(size = 35.dp) }
                        )
                        CategoryTile(
                            label = "Videos",
                            count = snapshot.videosCount,
                            onClick = onOpenFileManagerVideos,
                            modifier = Modifier.weight(1f),
                            icon = { ToolsVideosIcon(size = 35.dp) }
                        )
                        CategoryTile(
                            label = "Documents",
                            count = snapshot.documentsCount,
                            onClick = { onOpenWhatsAppFilesCategory(ToolsFileCategory.DOCUMENTS) },
                            modifier = Modifier.weight(1f),
                            icon = { ToolsDocumentsIcon(size = 35.dp) }
                        )
                    }

                    AnimatedVisibility(visible = expandCategories) {
                        Column {
                            Spacer(modifier = Modifier.height(14.dp))
                            // Row 2 matching image_1fee19e8.png: WhatsApp, Images, Apps, Zips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                CategoryTile(
                                    label = "WhatsApp",
                                    count = snapshot.whatsAppFiles.size,
                                    onClick = { onOpenWhatsAppFilesCategory(ToolsFileCategory.IMAGES) },
                                    modifier = Modifier.weight(1f),
                                    icon = { ToolsWhatsAppSquareIcon(size = 35.dp) }
                                )
                                CategoryTile(
                                    label = "Images",
                                    count = snapshot.imagesCount,
                                    onClick = onOpenFileManagerImages,
                                    modifier = Modifier.weight(1f),
                                    icon = { ToolsImagesIcon(size = 35.dp) }
                                )
                                CategoryTile(
                                    label = "Apps",
                                    count = snapshot.appsCount,
                                    onClick = onOpenFileManagerApps,
                                    modifier = Modifier.weight(1f),
                                    icon = { ToolsAppsAndroidIcon(size = 35.dp) }
                                )
                                CategoryTile(
                                    label = "Zips",
                                    count = snapshot.zipsCount,
                                    onClick = onOpenFileManagerZips,
                                    modifier = Modifier.weight(1f),
                                    icon = { ToolsZipsIcon(size = 35.dp) }
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            // Row 3 matching image_1fee19e8.png: Pages, Instagram, Others, Storage
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                CategoryTile(
                                    label = "Pages",
                                    count = snapshot.pagesCount,
                                    onClick = onOpenFileManagerPages,
                                    modifier = Modifier.weight(1f),
                                    icon = { ToolsPagesIcon(size = 35.dp) }
                                )
                                CategoryTile(
                                    label = "Instagram",
                                    count = snapshot.instagramCount,
                                    onClick = onOpenFileManagerInstagram,
                                    modifier = Modifier.weight(1f),
                                    icon = { ToolsInstagramIcon(size = 35.dp) }
                                )
                                CategoryTile(
                                    label = "Others",
                                    count = snapshot.othersCount,
                                    onClick = onOpenFileManagerOthers,
                                    modifier = Modifier.weight(1f),
                                    icon = { ToolsOthersDocIcon(size = 35.dp) }
                                )
                                CategoryTile(
                                    label = "Storage",
                                    count = snapshot.storageCount,
                                    onClick = onOpenFileManagerStorage,
                                    modifier = Modifier.weight(1f),
                                    icon = { ToolsStoragePhoneIcon(size = 35.dp) }
                                )
                            }
                        }
                    }

                    // Expand chevron centered
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable(
                                role = Role.Button,
                                onClick = { expandCategories = !expandCategories }
                            )
                            .semantics {
                                contentDescription = if (expandCategories) "Show fewer categories" else "Show more categories"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (expandCategories) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color(0xFF9CA3AF),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Junk files inner card (exact 74dp height, 12dp radius, crisp visible grey box)
                    val junkFormatted = ToolsStorageRepository.formatBytes(snapshot.junkBytes)
                    Surface(
                        color = ToolsColors.InnerStripBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ToolsColors.InnerStripBorder),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 76.dp)
                            .testTag("tools_junk_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(
                                            SpanStyle(
                                                color = ToolsColors.CoralOrange,
                                                fontWeight = FontWeight.Medium
                                            )
                                        ) {
                                            append(junkFormatted)
                                        }
                                        withStyle(
                                            SpanStyle(
                                                color = ToolsColors.InkPrimary,
                                                fontWeight = FontWeight.Medium
                                            )
                                        ) {
                                            append(" junk files")
                                        }
                                    },
                                    fontFamily = InterFontFamily,
                                    fontSize = 18.sp
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = if (snapshot.junkBytes > 0L) {
                                        "App cache ready to clean"
                                    } else {
                                        "Storage is clean"
                                    },
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    color = ToolsColors.InkSecondary
                                )
                            }
                            ToolsOutlinedPillButton(
                                label = "Clean",
                                onClick = onCleanJunk,
                                testTag = "tools_clean_junk_button"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Clean web cache row
                    CleanupActionRow(
                        label = "Clean web cache",
                        trailingSize = ToolsStorageRepository.formatBytes(snapshot.webCacheBytes),
                        icon = { ToolsWebCachePlanetIcon(size = 24.dp) },
                        onClick = onCleanWebCache,
                        testTag = "tools_clean_web_cache_row"
                    )

                    // Clean WhatsApp files row
                    CleanupActionRow(
                        label = "Clean WhatsApp files",
                        trailingSize = if (snapshot.totalWhatsAppBytes > 0L) {
                            ToolsStorageRepository.formatBytes(snapshot.totalWhatsAppBytes)
                        } else {
                            "Scan"
                        },
                        icon = { ToolsWhatsAppOutlineIcon(size = 24.dp) },
                        onClick = onOpenWhatsAppScan,
                        testTag = "tools_clean_whatsapp_row"
                    )

                    // Clean large files row
                    CleanupActionRow(
                        label = "Clean large files",
                        trailingSize = ToolsStorageRepository.formatBytes(snapshot.largeFilesBytes),
                        icon = { ToolsLargeFilesFolderOutlineIcon(size = 24.dp) },
                        onClick = onOpenLargeFilesScan,
                        testTag = "tools_clean_large_files_row"
                    )

                    // Clean videos row
                    CleanupActionRow(
                        label = "Clean videos",
                        trailingSize = ToolsStorageRepository.formatBytes(snapshot.videosBytes),
                        icon = { ToolsVideosOutlineIcon(size = 24.dp) },
                        onClick = onOpenVideosCleanScan,
                        testTag = "tools_clean_videos_row"
                    )
                }
            }
        }

        // Keep our own app's persistent BrowserBottomBar
        BrowserBottomBar(
            tabCount = tabCount,
            isIncognito = isIncognito,
            onHomeClick = onBackHome,
            onFilesClick = onRefresh,
            onNewTabClick = onNewTab,
            onTabsClick = onOpenTabs
        )
    }
}

@Composable
private fun ToolsWhiteCard(
    content: @Composable () -> Unit
) {
    Surface(
        color = ToolsColors.CardBg,
        shape = RoundedCornerShape(17.dp),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 15.dp, bottom = 14.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun CardHeaderRow(
    title: String,
    actionText: String,
    onActionClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            color = ToolsColors.InkPrimary,
            modifier = Modifier.weight(1f)
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onActionClick)
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = actionText,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.5.sp,
                color = ToolsColors.InkSecondary
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = ToolsColors.InkSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ToolsOutlinedPillButton(
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .height(48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.2.dp, ToolsColors.PillBorder)
        ) {
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = ToolsColors.InkPrimary
                )
            }
        }
    }
}

@Composable
private fun CategoryTile(
    label: String,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        icon()
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.5.sp,
            color = ToolsColors.InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = count.toString(),
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
            color = ToolsColors.InkMuted
        )
    }
}

@Composable
private fun CleanupActionRow(
    label: String,
    trailingSize: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 4.dp, end = 2.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.5.sp,
            color = ToolsColors.InkPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = trailingSize,
            fontFamily = InterFontFamily,
            fontSize = 14.sp,
            color = ToolsColors.InkSecondary
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = ToolsColors.InkMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}
