package com.gravity.browser.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.gravity.browser.data.MediaAlbumGroup
import com.gravity.browser.data.ScannedWhatsAppFile
import com.gravity.browser.data.ToolsStorageRepository
import com.gravity.browser.ui.components.ToolsColors
import com.gravity.browser.ui.theme.InterFontFamily
import kotlinx.coroutines.launch

private val ImagePdfBannerBg = Color(0xFFFFF6EF)
private val ImagePdfRed = Color(0xFFFA4A3A)
private val ImageAccentBlue = Color(0xFF1A73E8)
private val ImageInkDark = Color(0xFF111111)
private val ImageInkMuted = Color(0xFF8C9199)

/**
 * Exact Image 4: File Manager -> Images Hub screen with "Easily convert images to PDF" banner,
 * "All" (More >) 4-column photo preview grid, and "Albums" list (Download, Camera, Screenshots, etc.).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerImagesHubScreen(
    toolsRepo: ToolsStorageRepository,
    onBack: () -> Unit,
    onOpenAllImages: (albumName: String?) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var images by remember { mutableStateOf<List<ScannedWhatsAppFile>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }

    var viewerImage by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var detailsImage by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var albumMenuGroup by remember { mutableStateOf<MediaAlbumGroup?>(null) }
    var showPdfConverterSheet by remember { mutableStateOf(false) }
    var preselectedPdfUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    fun reloadImages() {
        scope.launch {
            isLoading = true
            images = toolsRepo.scanAllDeviceImages()
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadImages()
    }

    BackHandler {
        when {
            viewerImage != null -> viewerImage = null
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            else -> onBack()
        }
    }

    val imageFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            toolsRepo.persistMediaFolder(uri)
            reloadImages()
            onShowToast("Connected photo folder")
        }
    }

    val photoPickerImages = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            toolsRepo.importMediaUris(uris, isVideo = false)
            reloadImages()
            onShowToast("Added ${uris.size} image(s)")
        }
    }

    val filteredImages = remember(images, searchQuery) {
        if (searchQuery.isBlank()) images
        else images.filter {
            it.name.contains(searchQuery.trim(), ignoreCase = true) ||
                it.relativePath.contains(searchQuery.trim(), ignoreCase = true)
        }
    }
    val previewImages = remember(filteredImages) { filteredImages.take(8) }
    val albums = remember(filteredImages) { ToolsStorageRepository.groupIntoAlbums(filteredImages) }

    fun shareImage(file: ScannedWhatsAppFile) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = file.mimeType.ifBlank { "image/*" }
            putExtra(Intent.EXTRA_STREAM, file.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share image")) }
            .onFailure { onShowToast("No app available to share") }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("file_manager_images_hub")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            MediaTopBar(
                title = "Images",
                searchOpen = searchOpen,
                searchQuery = searchQuery,
                searchPlaceholder = "Search images or albums...",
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
                        text = { Text("Feedback", fontFamily = InterFontFamily, color = ImageInkDark) },
                        onClick = {
                            showOverflowMenu = false
                            showFeedbackDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Connect photo folder", fontFamily = InterFontFamily) },
                        onClick = {
                            showOverflowMenu = false
                            imageFolderPicker.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Pick photos", fontFamily = InterFontFamily) },
                        onClick = {
                            showOverflowMenu = false
                            photoPickerImages.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Refresh", fontFamily = InterFontFamily) },
                        onClick = {
                            showOverflowMenu = false
                            reloadImages()
                        }
                    )
                }
            )

            // Exact Image 4: Peach/cream "Easily convert images to PDF" banner strip
            Surface(
                color = ImagePdfBannerBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clickable(role = Role.Button) {
                        preselectedPdfUris = emptyList()
                        showPdfConverterSheet = true
                    }
                    .testTag("images_convert_to_pdf_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RedPdfBadgeIcon()
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Easily convert images to PDF",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 16.sp,
                        color = ImageInkDark,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Convert images to PDF",
                        tint = Color(0xFFA0A5AE),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ImagePdfRed, strokeWidth = 2.5.dp)
                }
            } else if (filteredImages.isEmpty()) {
                MediaEmptyFolderState(
                    title = "No images scanned yet",
                    subtitle = "Connect your Pictures, DCIM, or Downloads folder—or select photos from your gallery to browse and convert to PDF.",
                    primaryLabel = "Connect photo folder",
                    secondaryLabel = "Pick photos",
                    accentColor = ImagePdfRed,
                    onPrimaryClick = {
                        imageFolderPicker.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                    },
                    onSecondaryClick = {
                        photoPickerImages.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    // Section 1: "All" + "More >"
                    item(key = "images_all_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "All",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                                color = ImageInkDark,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(role = Role.Button) { onOpenAllImages(null) }
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                                    .testTag("images_all_more_button"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "More",
                                    fontFamily = InterFontFamily,
                                    fontSize = 14.5.sp,
                                    color = Color(0xFF6B7079)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "See all images",
                                    tint = Color(0xFF91969E),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // 4-column image preview grid (up to 8 images in 2 rows of 4, exact match to Image 4)
                    val rows = previewImages.chunked(4)
                    items(rows.size, key = { "img_preview_row_$it" }) { rowIdx ->
                        val rowItems = rows[rowIdx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            rowItems.forEach { img ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .background(Color(0xFFF1F2F6))
                                        .clickable(role = Role.Button) { viewerImage = img }
                                        .testTag("image_tile_${img.id}")
                                ) {
                                    AsyncImage(
                                        model = img.uri,
                                        contentDescription = img.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            repeat(4 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // Section 2: "Albums"
                    item(key = "images_albums_header") {
                        Text(
                            text = "Albums",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = ImageInkDark,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 10.dp)
                        )
                    }

                    items(albums, key = { "img_album_${it.name}" }) { album ->
                        ImageAlbumRow(
                            album = album,
                            onClick = { onOpenAllImages(album.name) },
                            onMoreClick = { albumMenuGroup = album }
                        )
                    }
                }
            }
        }

        // Full-screen Image Viewer overlay
        viewerImage?.let { img ->
            NativeImageViewerOverlay(
                file = img,
                onDismiss = { viewerImage = null },
                onShare = { shareImage(img) },
                onConvertToPdf = {
                    viewerImage = null
                    preselectedPdfUris = listOf(img.uri)
                    showPdfConverterSheet = true
                },
                onDetails = { detailsImage = img },
                onDelete = {
                    val target = img
                    viewerImage = null
                    scope.launch {
                        val deleted = toolsRepo.deleteWhatsAppFiles(listOf(target))
                        reloadImages()
                        onShowToast(if (deleted > 0) "Deleted ${target.name}" else "Could not delete image")
                    }
                }
            )
        }
    }

    // Album 3-dot sheet
    albumMenuGroup?.let { album ->
        ModalBottomSheet(
            onDismissRequest = { albumMenuGroup = null },
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 10.dp)
            ) {
                Text(
                    text = album.name,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = ImageInkDark
                )
                Text(
                    text = "${ToolsStorageRepository.formatBytes(album.totalBytes)}  ${album.files.size} ${if (album.files.size == 1) "image" else "images"}",
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    color = ImageInkMuted
                )
                Spacer(modifier = Modifier.height(14.dp))
                TextButton(
                    onClick = {
                        albumMenuGroup = null
                        onOpenAllImages(album.name)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open album", color = ImageInkDark, fontSize = 16.sp, modifier = Modifier.fillMaxWidth())
                }
                TextButton(
                    onClick = {
                        preselectedPdfUris = album.files.take(20).map { it.uri }
                        albumMenuGroup = null
                        showPdfConverterSheet = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Convert album to PDF", color = ImagePdfRed, fontSize = 16.sp, modifier = Modifier.fillMaxWidth())
                }
                TextButton(
                    onClick = {
                        val toDelete = album.files
                        albumMenuGroup = null
                        scope.launch {
                            val deleted = toolsRepo.deleteWhatsAppFiles(toDelete)
                            reloadImages()
                            onShowToast(if (deleted > 0) "Deleted $deleted image(s)" else "Could not delete album files")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Delete all in album", color = ToolsColors.CoralRed, fontSize = 16.sp, modifier = Modifier.fillMaxWidth())
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // Real native Android Images-to-PDF Converter sheet
    if (showPdfConverterSheet) {
        ImagesToPdfBottomSheet(
            availableImages = images,
            initialSelectedUris = preselectedPdfUris,
            toolsRepo = toolsRepo,
            onDismiss = { showPdfConverterSheet = false },
            onShowToast = onShowToast
        )
    }

    detailsImage?.let { file ->
        MediaDetailsDialog(file = file, onDismiss = { detailsImage = null })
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

/**
 * Date-grouped 4-column Images screen opened from "All > More" or an Album row.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerImagesAllScreen(
    toolsRepo: ToolsStorageRepository,
    albumFilter: String?,
    onBack: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var images by remember { mutableStateOf<List<ScannedWhatsAppFile>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }
    var viewerImage by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var detailsImage by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var showPdfConverterSheet by remember { mutableStateOf(false) }
    var preselectedPdfUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    fun reloadImages() {
        scope.launch {
            isLoading = true
            val all = toolsRepo.scanAllDeviceImages()
            images = if (albumFilter.isNullOrBlank()) {
                all
            } else {
                ToolsStorageRepository.groupIntoAlbums(all)
                    .firstOrNull { it.name.equals(albumFilter, ignoreCase = true) }
                    ?.files.orEmpty()
            }
            isLoading = false
        }
    }

    LaunchedEffect(albumFilter) {
        reloadImages()
    }

    BackHandler {
        when {
            viewerImage != null -> viewerImage = null
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            else -> onBack()
        }
    }

    val filteredImages = remember(images, searchQuery) {
        if (searchQuery.isBlank()) images
        else images.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
    }
    val groupedByDate = remember(filteredImages) {
        filteredImages.groupBy { formatMediaDateHeader(it.lastModifiedMs) }.entries.toList()
    }

    fun shareImage(file: ScannedWhatsAppFile) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = file.mimeType.ifBlank { "image/*" }
            putExtra(Intent.EXTRA_STREAM, file.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share image")) }
            .onFailure { onShowToast("No app available to share") }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("file_manager_images_all")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            MediaTopBar(
                title = albumFilter ?: "All",
                searchOpen = searchOpen,
                searchQuery = searchQuery,
                searchPlaceholder = "Search images...",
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
                        text = { Text("Convert to PDF", fontFamily = InterFontFamily, color = ImagePdfRed) },
                        onClick = {
                            showOverflowMenu = false
                            preselectedPdfUris = emptyList()
                            showPdfConverterSheet = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Feedback", fontFamily = InterFontFamily, color = Color(0xFF4B5058)) },
                        onClick = {
                            showOverflowMenu = false
                            showFeedbackDialog = true
                        }
                    )
                }
            )

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ImagePdfRed, strokeWidth = 2.5.dp)
                }
            } else if (filteredImages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No images found", fontFamily = InterFontFamily, fontSize = 15.sp, color = ImageInkMuted)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    groupedByDate.forEach { (dateLabel, dateImages) ->
                        item(key = "img_hdr_$dateLabel") {
                            Text(
                                text = dateLabel,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.5.sp,
                                color = ImageInkDark,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp)
                            )
                        }
                        val rows = dateImages.chunked(4)
                        items(rows.size, key = { "img_${dateLabel}_row_$it" }) { rowIdx ->
                            val rowItems = rows[rowIdx]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                rowItems.forEach { img ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .background(Color(0xFFF1F2F6))
                                            .clickable(role = Role.Button) { viewerImage = img }
                                    ) {
                                        AsyncImage(
                                            model = img.uri,
                                            contentDescription = img.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                repeat(4 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        viewerImage?.let { img ->
            NativeImageViewerOverlay(
                file = img,
                onDismiss = { viewerImage = null },
                onShare = { shareImage(img) },
                onConvertToPdf = {
                    viewerImage = null
                    preselectedPdfUris = listOf(img.uri)
                    showPdfConverterSheet = true
                },
                onDetails = { detailsImage = img },
                onDelete = {
                    val target = img
                    viewerImage = null
                    scope.launch {
                        val deleted = toolsRepo.deleteWhatsAppFiles(listOf(target))
                        reloadImages()
                        onShowToast(if (deleted > 0) "Deleted ${target.name}" else "Could not delete image")
                    }
                }
            )
        }
    }

    if (showPdfConverterSheet) {
        ImagesToPdfBottomSheet(
            availableImages = images,
            initialSelectedUris = preselectedPdfUris,
            toolsRepo = toolsRepo,
            onDismiss = { showPdfConverterSheet = false },
            onShowToast = onShowToast
        )
    }

    detailsImage?.let { file ->
        MediaDetailsDialog(file = file, onDismiss = { detailsImage = null })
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
private fun ImageAlbumRow(
    album: MediaAlbumGroup,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val countWord = if (album.files.size == 1) "image" else "images"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
            .testTag("image_album_row_${album.name}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(74.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFF1F2F6))
                .border(0.6.dp, Color(0xFFE8EAEE), RoundedCornerShape(14.dp))
        ) {
            album.coverFile?.let { cover ->
                AsyncImage(
                    model = cover.uri,
                    contentDescription = album.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = album.name,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 17.sp,
                color = ImageInkDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = "${ToolsStorageRepository.formatBytes(album.totalBytes)}  ${album.files.size} $countWord",
                fontFamily = InterFontFamily,
                fontSize = 13.5.sp,
                color = ImageInkMuted
            )
        }
        IconButton(onClick = onMoreClick) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Album options",
                tint = Color(0xFF333740),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun RedPdfBadgeIcon() {
    Surface(
        color = ImagePdfRed,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.size(30.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "PDF",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 9.sp,
                color = Color.White,
                lineHeight = 10.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .width(14.dp)
                    .height(1.5.dp)
                    .background(Color.White.copy(alpha = 0.85f))
            )
            Spacer(modifier = Modifier.height(1.5.dp))
            Box(
                modifier = Modifier
                    .width(10.dp)
                    .height(1.5.dp)
                    .background(Color.White.copy(alpha = 0.85f))
            )
        }
    }
}

@Composable
private fun NativeImageViewerOverlay(
    file: ScannedWhatsAppFile,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onConvertToPdf: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("native_image_viewer_overlay")
    ) {
        AsyncImage(
            model = file.uri,
            contentDescription = file.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.Center)
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent))
                )
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDismiss) {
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
            IconButton(onClick = onConvertToPdf) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Convert to PDF", tint = Color.White)
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = "Share image", tint = Color.White)
            }
            IconButton(onClick = onDetails) {
                Icon(Icons.Outlined.Info, contentDescription = "Details", tint = Color.White)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete image", tint = Color.White)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImagesToPdfBottomSheet(
    availableImages: List<ScannedWhatsAppFile>,
    initialSelectedUris: List<Uri>,
    toolsRepo: ToolsStorageRepository,
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUris by remember(initialSelectedUris) { mutableStateOf(initialSelectedUris) }
    var pdfName by remember { mutableStateOf("QuickBrowse_Images") }
    var isConverting by remember { mutableStateOf(false) }
    var createdPdf by remember { mutableStateOf<Pair<Uri, String>?>(null) }

    val extraPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris = (selectedUris + uris).distinctBy { it.toString() }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("images_to_pdf_sheet")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RedPdfBadgeIcon()
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Convert images to PDF",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = ImageInkDark,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        extraPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = ImagePdfRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pick", color = ImagePdfRed, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (createdPdf != null) {
                val (pdfUri, fileName) = createdPdf!!
                Surface(
                    color = Color(0xFFECFDF3),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "PDF created successfully",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            color = Color(0xFF0F7A49)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Saved as $fileName in Downloads/QuickBrowse",
                            fontFamily = InterFontFamily,
                            fontSize = 13.5.sp,
                            color = Color(0xFF2D5E46)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    val openIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(pdfUri, "application/pdf")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching { context.startActivity(openIntent) }
                                        .onFailure { onShowToast("Saved to Downloads/QuickBrowse/$fileName") }
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = ImagePdfRed),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open PDF")
                            }
                            OutlinedButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/pdf"
                                        putExtra(Intent.EXTRA_STREAM, pdfUri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share PDF")) }
                                        .onFailure { onShowToast("No app available to share") }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share")
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            } else {
                OutlinedTextField(
                    value = pdfName,
                    onValueChange = { pdfName = it },
                    label = { Text("PDF file name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                val selectablePool = remember(availableImages, selectedUris) {
                    val existingUris = availableImages.map { it.uri }.toSet()
                    availableImages.map { it.uri } + selectedUris.filter { it !in existingUris }
                }

                if (selectablePool.isEmpty()) {
                    Text(
                        text = "Tap \"Pick\" above to choose images from your gallery to combine into a PDF.",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        color = ImageInkMuted,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    Text(
                        text = "${selectedUris.size} photo(s) selected",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = ImageInkMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                    ) {
                        items(selectablePool, key = { it.toString() }) { uri ->
                            val idx = selectedUris.indexOf(uri)
                            val selected = idx >= 0
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedUris = if (selected) selectedUris - uri else selectedUris + uri
                                    }
                            ) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) ImagePdfRed else Color.Black.copy(alpha = 0.35f))
                                        .border(1.2.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Text(
                                            text = "${idx + 1}",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (selectedUris.isEmpty()) {
                            extraPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        } else {
                            scope.launch {
                                isConverting = true
                                val result = toolsRepo.convertImagesToPdf(selectedUris, pdfName)
                                isConverting = false
                                if (result != null) {
                                    createdPdf = result
                                    onShowToast("Created ${result.second}")
                                } else {
                                    onShowToast("Could not create PDF from selected images")
                                }
                            }
                        }
                    },
                    enabled = !isConverting,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = ImagePdfRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("images_convert_pdf_confirm")
                ) {
                    if (isConverting) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Text(
                            text = if (selectedUris.isEmpty()) "Pick images to convert" else "Convert ${selectedUris.size} image(s) to PDF",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
