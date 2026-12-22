package com.gravity.browser.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.gravity.browser.data.ScannedWhatsAppFile
import com.gravity.browser.data.StorageBrowseEntry
import com.gravity.browser.data.StorageVolumeInfo
import com.gravity.browser.data.ToolsFileCategory
import com.gravity.browser.data.ToolsStorageRepository
import com.gravity.browser.ui.theme.InterFontFamily
import kotlinx.coroutines.launch

private val InstaPinkAccent = Color(0xFFE1306C)
private val StorageBreadcrumbBlue = Color(0xFF4252E8)
private val StorageTextPrimary = Color(0xFF111111)
private val StorageTextSecondary = Color(0xFF989DA6)
private val StorageFolderAmber = Color(0xFFF6A71B)
private val StorageDeleteRed = Color(0xFFD93025)

// =========================================================================
// 1. FILE MANAGER -> INSTAGRAM SCREEN (Matches Image 3)
// =========================================================================

@Composable
fun FileManagerInstagramScreen(
    toolsRepo: ToolsStorageRepository,
    onBack: () -> Unit,
    onRefreshStorage: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Images, 1 = Videos
    var instaImages by remember { mutableStateOf<List<ScannedWhatsAppFile>>(emptyList()) }
    var instaVideos by remember { mutableStateOf<List<ScannedWhatsAppFile>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }

    var activeImageViewer by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var activeVideoPlayer by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var detailsTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var deleteTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }

    fun reloadInstagram() {
        scope.launch {
            isLoading = true
            val (imgs, vids) = toolsRepo.scanInstagramMedia()
            instaImages = imgs
            instaVideos = vids
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadInstagram()
    }

    val connectInstagramFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            toolsRepo.persistMediaFolder(treeUri)
            reloadInstagram()
            onRefreshStorage()
            onShowToast("Connected Instagram folder")
        }
    }

    val pickImagesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30)
    ) { uris ->
        if (uris.isNotEmpty()) {
            toolsRepo.importInstagramUris(uris, isVideo = false)
            reloadInstagram()
            onRefreshStorage()
            onShowToast("Added ${uris.size} Instagram image${if (uris.size == 1) "" else "s"}")
        }
    }

    val pickVideosLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            toolsRepo.importInstagramUris(uris, isVideo = true)
            reloadInstagram()
            onRefreshStorage()
            onShowToast("Added ${uris.size} Instagram video${if (uris.size == 1) "" else "s"}")
        }
    }

    BackHandler {
        when {
            activeImageViewer != null -> activeImageViewer = null
            activeVideoPlayer != null -> activeVideoPlayer = null
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            else -> onBack()
        }
    }

    val currentList = if (selectedTab == 0) instaImages else instaVideos
    val filteredList = remember(currentList, searchQuery) {
        if (searchQuery.isBlank()) currentList
        else currentList.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
    }
    val groupedByDate = remember(filteredList) {
        filteredList.groupBy { formatMediaDateHeader(it.lastModifiedMs) }.entries.toList()
    }

    fun suggestedInstagramInitialUri(): Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Uri.parse("content://com.android.externalstorage.documents/document/primary%3APictures%2FInstagram")
    } else {
        null
    }

    fun shareMedia(file: ScannedWhatsAppFile) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = file.mimeType.ifBlank { if (selectedTab == 0) "image/*" else "video/*" }
            putExtra(Intent.EXTRA_STREAM, file.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share media")) }
            .onFailure { onShowToast("No app available to share") }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .navigationBarsPadding()
            .testTag("file_manager_instagram_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            MediaTopBar(
                title = "Instagram",
                searchOpen = searchOpen,
                searchQuery = searchQuery,
                searchPlaceholder = if (selectedTab == 0) "Search Instagram images..." else "Search Instagram videos...",
                onBack = onBack,
                onSearchOpen = { searchOpen = true },
                onSearchQueryChange = { searchQuery = it },
                onSearchClose = {
                    searchOpen = false
                    searchQuery = ""
                },
                showOverflowMenu = showOverflowMenu,
                onOverflowToggle = { showOverflowMenu = it },
                overflowContent = {
                    DropdownMenuItem(
                        text = { Text("Connect Instagram folder", fontFamily = InterFontFamily, fontSize = 15.5.sp, color = StorageTextPrimary) },
                        onClick = {
                            showOverflowMenu = false
                            connectInstagramFolderLauncher.launch(suggestedInstagramInitialUri())
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Pick Instagram images", fontFamily = InterFontFamily, fontSize = 15.5.sp, color = StorageTextPrimary) },
                        onClick = {
                            showOverflowMenu = false
                            pickImagesLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Pick Instagram videos", fontFamily = InterFontFamily, fontSize = 15.5.sp, color = StorageTextPrimary) },
                        onClick = {
                            showOverflowMenu = false
                            pickVideosLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Refresh", fontFamily = InterFontFamily, fontSize = 15.5.sp, color = StorageTextPrimary) },
                        onClick = {
                            showOverflowMenu = false
                            reloadInstagram()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Feedback", fontFamily = InterFontFamily, fontSize = 15.5.sp, color = Color(0xFF4B5058)) },
                        onClick = {
                            showOverflowMenu = false
                            showFeedbackDialog = true
                        }
                    )
                }
            )

            // Exact 2-tab bar matching Image 3: "Images" (active bold black underline) | "Videos"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                InstagramTabButton(
                    label = "Images",
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("instagram_tab_images")
                )
                InstagramTabButton(
                    label = "Videos",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("instagram_tab_videos")
                )
            }
            HorizontalDivider(color = Color(0xFFF0F1F4), thickness = 1.dp)

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = InstaPinkAccent, strokeWidth = 2.5.dp)
                    }
                }

                filteredList.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        MediaEmptyFolderState(
                            title = if (searchQuery.isNotBlank()) {
                                "No matching Instagram media"
                            } else if (selectedTab == 0) {
                                "No Instagram images yet"
                            } else {
                                "No Instagram videos yet"
                            },
                            subtitle = "Connect your Pictures/Instagram folder or pick media from your gallery to organize it here.",
                            primaryLabel = "Connect Instagram folder",
                            secondaryLabel = if (selectedTab == 0) "Pick Instagram images" else "Pick Instagram videos",
                            accentColor = InstaPinkAccent,
                            onPrimaryClick = {
                                connectInstagramFolderLauncher.launch(suggestedInstagramInitialUri())
                            },
                            onSecondaryClick = {
                                if (selectedTab == 0) {
                                    pickImagesLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                } else {
                                    pickVideosLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                }
                            }
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("instagram_media_grid"),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        groupedByDate.forEach { (dateLabel, dateFiles) ->
                            item(key = "insta_hdr_${selectedTab}_$dateLabel") {
                                Text(
                                    text = dateLabel,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 17.5.sp,
                                    color = StorageTextPrimary,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 10.dp)
                                )
                            }
                            val rows = dateFiles.chunked(3)
                            items(rows.size, key = { "insta_row_${selectedTab}_${dateLabel}_$it" }) { rowIdx ->
                                val rowItems = rows[rowIdx]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    rowItems.forEach { media ->
                                        if (selectedTab == 0) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .background(Color(0xFFF6F7FA))
                                                    .border(0.5.dp, Color(0xFFE6E8EC))
                                                    .clickable(role = Role.Image) { activeImageViewer = media }
                                                    .testTag("insta_img_${media.id}")
                                            ) {
                                                AsyncImage(
                                                    model = media.uri,
                                                    contentDescription = media.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        } else {
                                            VideoGridTile(
                                                file = media,
                                                onClick = { activeVideoPlayer = media },
                                                onMoreClick = { detailsTarget = media },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Full-screen native Instagram image viewer
        activeImageViewer?.let { image ->
            InstagramImageViewerOverlay(
                file = image,
                onClose = { activeImageViewer = null },
                onShare = { shareMedia(image) },
                onDetails = { detailsTarget = image },
                onDelete = { deleteTarget = image }
            )
        }

        // Full-screen native Instagram video player
        activeVideoPlayer?.let { video ->
            NativeVideoPlayerOverlay(
                file = video,
                onDismiss = { activeVideoPlayer = null },
                onShare = { shareMedia(video) },
                onOpenExternal = {
                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(video.uri, video.mimeType.ifBlank { "video/*" })
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(viewIntent) }
                        .onFailure { onShowToast("No external video player found") }
                }
            )
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = Color.White,
            title = { Text("Delete media?", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    text = "Remove \"${target.name}\" from Instagram files?",
                    fontFamily = InterFontFamily,
                    fontSize = 14.5.sp,
                    color = StorageTextPrimary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget = null
                    activeImageViewer = null
                    scope.launch {
                        val deleted = toolsRepo.deleteWhatsAppFiles(listOf(target))
                        toolsRepo.removeImportedDocumentUri(target.uri)
                        reloadInstagram()
                        onRefreshStorage()
                        onShowToast(if (deleted > 0) "Deleted ${target.name}" else "Removed ${target.name}")
                    }
                }) {
                    Text("Delete", color = StorageDeleteRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }

    detailsTarget?.let { target ->
        MediaDetailsDialog(file = target, onDismiss = { detailsTarget = null })
    }

    if (showFeedbackDialog) {
        MediaFeedbackDialog(
            text = feedbackText,
            onTextChange = { feedbackText = it },
            onDismiss = { showFeedbackDialog = false },
            onSubmit = {
                feedbackText = ""
                showFeedbackDialog = false
                onShowToast("Thank you for your feedback!")
            }
        )
    }
}

@Composable
private fun InstagramTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 16.5.sp,
            color = if (selected) StorageTextPrimary else Color(0xFF6E737B)
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(56.dp)
                    .height(3.dp)
                    .background(StorageTextPrimary, RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
            )
        }
    }
}

@Composable
private fun InstagramImageViewerOverlay(
    file: ScannedWhatsAppFile,
    onClose: () -> Unit,
    onShare: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("instagram_image_viewer")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                    contentDescription = "Close viewer",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = file.name,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.5.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = "Share image", tint = Color.White)
            }
            IconButton(onClick = onDetails) {
                Icon(Icons.Outlined.Info, contentDescription = "Image details", tint = Color.White)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete image", tint = Color.White)
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = file.uri,
                contentDescription = file.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

// =========================================================================
// 2. FILE MANAGER -> STORAGE SCREEN (Matches Image 4)
// =========================================================================

private sealed class StorageBrowseNode(val title: String) {
    class LocalDir(title: String, val path: String) : StorageBrowseNode(title)
    class SafDir(title: String, val treeUri: Uri, val documentId: String?) : StorageBrowseNode(title)
}

@Composable
fun FileManagerStorageScreen(
    toolsRepo: ToolsStorageRepository,
    onBack: () -> Unit,
    onRefreshStorage: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var volumes by remember { mutableStateOf<List<StorageVolumeInfo>>(emptyList()) }
    var navStack by remember { mutableStateOf<List<StorageBrowseNode>>(emptyList()) }
    var currentEntries by remember { mutableStateOf<List<StorageBrowseEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }

    var menuExpandedEntryId by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var moveTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var deleteTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var detailsTarget by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }

    fun reloadCurrentView() {
        scope.launch {
            isLoading = true
            val top = navStack.lastOrNull()
            if (top == null) {
                volumes = toolsRepo.loadStorageVolumes()
            } else {
                currentEntries = when (top) {
                    is StorageBrowseNode.LocalDir -> toolsRepo.listLocalDirectory(top.path)
                    is StorageBrowseNode.SafDir -> toolsRepo.listSafDirectory(top.treeUri, top.documentId)
                }
            }
            isLoading = false
        }
    }

    LaunchedEffect(navStack) {
        reloadCurrentView()
    }

    val connectStorageFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            toolsRepo.persistMediaFolder(treeUri)
            onRefreshStorage()
            val label = runCatching {
                val docId = android.provider.DocumentsContract.getTreeDocumentId(treeUri)
                docId.substringAfter(':').substringAfterLast('/').ifBlank { "Device folder" }
            }.getOrDefault("Device folder")
            navStack = listOf(StorageBrowseNode.SafDir(label, treeUri, null))
            onShowToast("Connected $label")
        }
    }

    val moveDestinationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { destTreeUri ->
        val fileToMove = moveTarget
        moveTarget = null
        if (destTreeUri != null && fileToMove != null) {
            scope.launch {
                val moved = toolsRepo.moveFileToTreeFolder(fileToMove, destTreeUri)
                reloadCurrentView()
                onRefreshStorage()
                onShowToast(if (moved) "Moved ${fileToMove.name}" else "Could not move ${fileToMove.name}")
            }
        }
    }

    BackHandler {
        when {
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            navStack.isNotEmpty() -> {
                navStack = navStack.dropLast(1)
            }
            else -> onBack()
        }
    }

    fun toScannedFile(entry: StorageBrowseEntry): ScannedWhatsAppFile = ScannedWhatsAppFile(
        id = entry.id,
        uri = entry.uri,
        name = entry.name,
        relativePath = navStack.lastOrNull()?.title ?: "Storage",
        mimeType = entry.mimeType,
        sizeBytes = entry.sizeBytes,
        lastModifiedMs = entry.lastModifiedMs,
        category = ToolsFileCategory.DOCUMENTS,
        isLocalFile = entry.isLocalFile
    )

    fun shareEntry(file: ScannedWhatsAppFile) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = file.mimeType.ifBlank { "*/*" }
            putExtra(Intent.EXTRA_STREAM, file.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share file")) }
            .onFailure { onShowToast("No app available to share") }
    }

    fun openEntryFile(entry: StorageBrowseEntry) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(entry.uri, entry.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { onShowToast("No app available to open ${entry.name}") }
    }

    val filteredVolumes = remember(volumes, searchQuery) {
        if (searchQuery.isBlank()) volumes
        else volumes.filter { it.label.contains(searchQuery.trim(), ignoreCase = true) }
    }

    val filteredEntries = remember(currentEntries, searchQuery) {
        if (searchQuery.isBlank()) currentEntries
        else currentEntries.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .navigationBarsPadding()
            .testTag("file_manager_storage_screen")
    ) {
        MediaTopBar(
            title = "Storage",
            searchOpen = searchOpen,
            searchQuery = searchQuery,
            searchPlaceholder = if (navStack.isEmpty()) "Search storage..." else "Search this folder...",
            onBack = {
                if (navStack.isNotEmpty()) {
                    navStack = navStack.dropLast(1)
                } else {
                    onBack()
                }
            },
            onSearchOpen = { searchOpen = true },
            onSearchQueryChange = { searchQuery = it },
            onSearchClose = {
                searchOpen = false
                searchQuery = ""
            },
            showOverflowMenu = showOverflowMenu,
            onOverflowToggle = { showOverflowMenu = it },
            overflowContent = {
                DropdownMenuItem(
                    text = { Text("Connect device folder", fontFamily = InterFontFamily, fontSize = 15.5.sp, color = StorageTextPrimary) },
                    onClick = {
                        showOverflowMenu = false
                        connectStorageFolderLauncher.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                    }
                )
                DropdownMenuItem(
                    text = { Text("Refresh", fontFamily = InterFontFamily, fontSize = 15.5.sp, color = StorageTextPrimary) },
                    onClick = {
                        showOverflowMenu = false
                        reloadCurrentView()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Feedback", fontFamily = InterFontFamily, fontSize = 15.5.sp, color = Color(0xFF4B5058)) },
                    onClick = {
                        showOverflowMenu = false
                        showFeedbackDialog = true
                    }
                )
            }
        )

        // Exact breadcrumb bar matching Image 4 ("Storage" in indigo-blue #4252E8, clickable trail when drilling in)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isAtRoot = navStack.isEmpty()
            Text(
                text = "Storage",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                color = if (isAtRoot) StorageBreadcrumbBlue else Color(0xFF7D838E),
                modifier = Modifier
                    .clickable(enabled = !isAtRoot, role = Role.Button) { navStack = emptyList() }
                    .padding(vertical = 4.dp)
                    .testTag("storage_breadcrumb_root")
            )
            navStack.forEachIndexed { idx, node ->
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = Color(0xFFA0A5AE),
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(18.dp)
                )
                val isLast = idx == navStack.lastIndex
                Text(
                    text = node.title,
                    fontFamily = InterFontFamily,
                    fontWeight = if (isLast) FontWeight.Medium else FontWeight.Normal,
                    fontSize = 15.sp,
                    color = if (isLast) StorageBreadcrumbBlue else Color(0xFF7D838E),
                    modifier = Modifier
                        .clickable(enabled = !isLast, role = Role.Button) {
                            navStack = navStack.take(idx + 1)
                        }
                        .padding(vertical = 4.dp)
                )
            }
        }

        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = StorageBreadcrumbBlue, strokeWidth = 2.5.dp)
                }
            }

            navStack.isEmpty() -> {
                // Root Storage volumes screen matching Image 4 ("Internal storage", "SD card", etc.)
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("storage_volumes_list"),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
                ) {
                    items(filteredVolumes, key = { it.id }) { volume ->
                        val subtitle = if (volume.connectedTreeUri != null) {
                            "Connected folder • Tap to browse"
                        } else if (volume.totalBytes > 0L) {
                            val avail = ToolsStorageRepository.formatStorageGb(volume.availableBytes)
                            val total = ToolsStorageRepository.formatStorageGb(volume.totalBytes)
                            "$avail Available, total $total"
                        } else {
                            "Tap to browse storage"
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) {
                                    when {
                                        volume.connectedTreeUri != null -> {
                                            navStack = listOf(
                                                StorageBrowseNode.SafDir(volume.label, volume.connectedTreeUri, null)
                                            )
                                        }
                                        !volume.rootDirectoryPath.isNullOrBlank() -> {
                                            navStack = listOf(
                                                StorageBrowseNode.LocalDir(volume.label, volume.rootDirectoryPath)
                                            )
                                        }
                                        else -> {
                                            connectStorageFolderLauncher.launch(
                                                ToolsStorageRepository.suggestedLargeFilesInitialUri()
                                            )
                                        }
                                    }
                                }
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                                .testTag("storage_volume_${volume.id}")
                        ) {
                            Text(
                                text = volume.label,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 18.sp,
                                color = StorageTextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = subtitle,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 14.sp,
                                color = StorageTextSecondary
                            )
                        }
                    }
                }
            }

            filteredEntries.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = Color(0xFFC5CAD3),
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) "No matching items" else "This folder is empty",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        color = StorageTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Connect any shared device folder (like Download, DCIM, or Documents) to browse all files natively.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = StorageTextSecondary
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    OutlinedButton(
                        onClick = {
                            connectStorageFolderLauncher.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            text = "Connect device folder",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Medium,
                            color = StorageBreadcrumbBlue
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("storage_directory_list"),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
                ) {
                    items(filteredEntries, key = { it.id }) { entry ->
                        if (entry.isDirectory) {
                            StorageDirectoryRow(
                                entry = entry,
                                onClick = {
                                    val nextNode = if (entry.isLocalFile && !entry.localPath.isNullOrBlank()) {
                                        StorageBrowseNode.LocalDir(entry.name, entry.localPath)
                                    } else if (entry.treeUri != null) {
                                        StorageBrowseNode.SafDir(entry.name, entry.treeUri, entry.documentId)
                                    } else {
                                        null
                                    }
                                    if (nextNode != null) {
                                        searchQuery = ""
                                        navStack = navStack + nextNode
                                    }
                                }
                            )
                        } else {
                            val file = toScannedFile(entry)
                            FileManagerItemRow(
                                file = file,
                                menuExpanded = menuExpandedEntryId == entry.id,
                                onRowClick = { openEntryFile(entry) },
                                onMoreClick = { menuExpandedEntryId = entry.id },
                                onDismissMenu = { menuExpandedEntryId = null },
                                onShare = {
                                    menuExpandedEntryId = null
                                    shareEntry(file)
                                },
                                onRename = {
                                    menuExpandedEntryId = null
                                    renameTarget = file
                                    renameInput = file.name.substringBeforeLast('.')
                                },
                                onMoveTo = {
                                    menuExpandedEntryId = null
                                    moveTarget = file
                                    moveDestinationLauncher.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                                },
                                onDelete = {
                                    menuExpandedEntryId = null
                                    deleteTarget = file
                                },
                                onDetails = {
                                    menuExpandedEntryId = null
                                    detailsTarget = file
                                },
                                leadingIcon = { StorageFileTileIcon(entry = entry) }
                            )
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = Color.White,
            title = { Text("Rename file", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    label = { Text("File name") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = renameInput.trim()
                    renameTarget = null
                    if (clean.isNotEmpty()) {
                        val ext = target.name.substringAfterLast('.', "")
                        val fullName = if (ext.isBlank() || clean.endsWith(".$ext", ignoreCase = true)) clean else "$clean.$ext"
                        scope.launch {
                            val renamed = toolsRepo.renameFile(target.uri, target.isLocalFile, fullName)
                            reloadCurrentView()
                            onRefreshStorage()
                            onShowToast(if (renamed != null) "Renamed to $fullName" else "Could not rename file")
                        }
                    }
                }) {
                    Text("Save", color = StorageBreadcrumbBlue, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = Color.White,
            title = { Text("Delete file?", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    text = "Permanently remove \"${target.name}\" (${ToolsStorageRepository.formatBytesExact(target.sizeBytes)})?",
                    fontFamily = InterFontFamily,
                    fontSize = 14.5.sp,
                    color = StorageTextPrimary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget = null
                    scope.launch {
                        val deleted = toolsRepo.deleteWhatsAppFiles(listOf(target))
                        reloadCurrentView()
                        onRefreshStorage()
                        onShowToast(if (deleted > 0) "Deleted ${target.name}" else "Could not delete file")
                    }
                }) {
                    Text("Delete", color = StorageDeleteRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }

    detailsTarget?.let { target ->
        MediaDetailsDialog(file = target, onDismiss = { detailsTarget = null })
    }

    if (showFeedbackDialog) {
        MediaFeedbackDialog(
            text = feedbackText,
            onTextChange = { feedbackText = it },
            onDismiss = { showFeedbackDialog = false },
            onSubmit = {
                feedbackText = ""
                showFeedbackDialog = false
                onShowToast("Thank you for your feedback!")
            }
        )
    }
}

@Composable
private fun StorageDirectoryRow(
    entry: StorageBrowseEntry,
    onClick: () -> Unit
) {
    val dateText = formatFileListDate(entry.lastModifiedMs)
    val subtitle = buildString {
        if (entry.childCount != null) {
            append("${entry.childCount} item${if (entry.childCount == 1) "" else "s"}")
            if (dateText.isNotEmpty()) append("  ")
        }
        append(dateText)
    }.ifBlank { "Folder" }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFFFF4DC)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = StorageFolderAmber,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.name,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 17.sp,
                color = StorageTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                fontFamily = InterFontFamily,
                fontSize = 13.5.sp,
                color = StorageTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = Color(0xFFB4B9C2),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun StorageFileTileIcon(entry: StorageBrowseEntry) {
    val ext = entry.name.substringAfterLast('.', "").lowercase()
    when {
        ext in setOf("html", "htm", "mht", "mhtml") -> PagePlanetTileIcon(size = 46.dp)
        ext in setOf("jpg", "jpeg", "png", "webp", "gif") -> {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFE8F5E9)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = Color(0xFF34A853), modifier = Modifier.size(24.dp))
            }
        }
        ext in setOf("mp4", "mkv", "mov", "avi", "webm") -> {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFEDE7F6)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Videocam, contentDescription = null, tint = Color(0xFF7B61FF), modifier = Modifier.size(24.dp))
            }
        }
        ext in setOf("mp3", "m4a", "wav", "ogg", "flac", "aac") -> {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFCE4EC)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color(0xFFE91E63), modifier = Modifier.size(24.dp))
            }
        }
        else -> OtherDocumentTileIcon(size = 46.dp)
    }
}
