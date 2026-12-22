package com.gravity.browser.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.gravity.browser.data.MediaAlbumGroup
import com.gravity.browser.data.ScannedWhatsAppFile
import com.gravity.browser.data.ToolsStorageRepository
import com.gravity.browser.ui.components.ToolsColors
import com.gravity.browser.ui.theme.InterFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val VideoAccentPurple = Color(0xFF7B61FF)
private val VideoTextDark = Color(0xFF111111)
private val VideoTextSecondary = Color(0xFF8C9199)

private data class VideoPreviewMeta(
    val thumbnail: Bitmap?,
    val durationMs: Long
)

private object VideoPreviewCache {
    private val cache = LruCache<String, VideoPreviewMeta>(64)
    fun get(key: String): VideoPreviewMeta? = cache.get(key)
    fun put(key: String, value: VideoPreviewMeta) {
        cache.put(key, value)
    }
}

@Composable
private fun rememberVideoPreview(uri: Uri): VideoPreviewMeta {
    val context = LocalContext.current
    val key = uri.toString()
    val cached = VideoPreviewCache.get(key)
    val state by produceState(initialValue = cached ?: VideoPreviewMeta(null, 0L), key1 = key) {
        if (cached == null) {
            val loaded = withContext(Dispatchers.IO) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                    val rawFrame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.frameAtTime
                    val scaled = rawFrame?.let { bmp ->
                        val maxSide = 360
                        val ratio = minOf(maxSide.toFloat() / bmp.width, maxSide.toFloat() / bmp.height, 1f)
                        if (ratio < 1f) {
                            val out = Bitmap.createScaledBitmap(
                                bmp,
                                (bmp.width * ratio).toInt().coerceAtLeast(1),
                                (bmp.height * ratio).toInt().coerceAtLeast(1),
                                true
                            )
                            if (out != bmp) bmp.recycle()
                            out
                        } else {
                            bmp
                        }
                    }
                    VideoPreviewMeta(scaled, duration)
                } catch (_: Throwable) {
                    VideoPreviewMeta(null, 0L)
                } finally {
                    runCatching { retriever.release() }
                }
            }
            VideoPreviewCache.put(key, loaded)
            value = loaded
        }
    }
    return state
}

internal fun formatMediaDateHeader(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Earlier"
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = timestampMs }
    val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
    val dayDiff = now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> "Today"
        sameYear && dayDiff == 1 -> "Yesterday"
        else -> SimpleDateFormat("d MMM yyyy", Locale.US).format(Date(timestampMs))
    }
}

/**
 * Exact Image 1: File Manager -> Videos Hub screen with "All" (More >) 3-column preview grid
 * and "Albums" folder list (Download, Camera, Screenshots, SendFile, etc.).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerVideosHubScreen(
    toolsRepo: ToolsStorageRepository,
    onBack: () -> Unit,
    onOpenAllVideos: (albumName: String?) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var videos by remember { mutableStateOf<List<ScannedWhatsAppFile>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }

    var activePlayVideo by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var optionsVideo by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var renameVideo by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var detailsVideo by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var albumMenuGroup by remember { mutableStateOf<MediaAlbumGroup?>(null) }

    fun reloadVideos() {
        scope.launch {
            isLoading = true
            videos = toolsRepo.scanAllDeviceVideos()
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        reloadVideos()
    }

    BackHandler {
        when {
            activePlayVideo != null -> activePlayVideo = null
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            else -> onBack()
        }
    }

    val videoFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            toolsRepo.persistMediaFolder(uri)
            reloadVideos()
            onShowToast("Connected video folder")
        }
    }

    val photoPickerVideos = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            toolsRepo.importMediaUris(uris, isVideo = true)
            reloadVideos()
            onShowToast("Added ${uris.size} video(s)")
        }
    }

    val filteredVideos = remember(videos, searchQuery) {
        if (searchQuery.isBlank()) videos
        else videos.filter {
            it.name.contains(searchQuery.trim(), ignoreCase = true) ||
                it.relativePath.contains(searchQuery.trim(), ignoreCase = true)
        }
    }
    val previewVideos = remember(filteredVideos) { filteredVideos.take(6) }
    val albums = remember(filteredVideos) { ToolsStorageRepository.groupIntoAlbums(filteredVideos) }

    fun shareVideo(file: ScannedWhatsAppFile) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = file.mimeType.ifBlank { "video/*" }
            putExtra(Intent.EXTRA_STREAM, file.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share video"))
        }.onFailure {
            onShowToast("No app available to share")
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("file_manager_videos_hub")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header: Back < | Centered "Videos" | Search + 3-dot menu
            MediaTopBar(
                title = "Videos",
                searchOpen = searchOpen,
                searchQuery = searchQuery,
                searchPlaceholder = "Search videos or albums...",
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
                        text = { Text("Feedback", fontFamily = InterFontFamily, color = VideoTextDark) },
                        onClick = {
                            showOverflowMenu = false
                            showFeedbackDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Connect video folder", fontFamily = InterFontFamily) },
                        onClick = {
                            showOverflowMenu = false
                            videoFolderPicker.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Pick videos", fontFamily = InterFontFamily) },
                        onClick = {
                            showOverflowMenu = false
                            photoPickerVideos.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Refresh", fontFamily = InterFontFamily) },
                        onClick = {
                            showOverflowMenu = false
                            reloadVideos()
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
                    CircularProgressIndicator(color = VideoAccentPurple, strokeWidth = 2.5.dp)
                }
            } else if (filteredVideos.isEmpty()) {
                MediaEmptyFolderState(
                    title = "No videos scanned yet",
                    subtitle = "Connect your Downloads, DCIM, or Movies folder—or pick videos from your gallery with zero storage permissions.",
                    primaryLabel = "Connect video folder",
                    secondaryLabel = "Pick videos",
                    accentColor = VideoAccentPurple,
                    onPrimaryClick = {
                        videoFolderPicker.launch(ToolsStorageRepository.suggestedLargeFilesInitialUri())
                    },
                    onSecondaryClick = {
                        photoPickerVideos.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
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
                    item(key = "videos_all_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "All",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                                color = VideoTextDark,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(role = Role.Button) { onOpenAllVideos(null) }
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                                    .testTag("videos_all_more_button"),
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
                                    contentDescription = "See all videos",
                                    tint = Color(0xFF91969E),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // 3-column preview grid (up to 6 videos in 2 rows of 3)
                    val rows = previewVideos.chunked(3)
                    items(rows.size, key = { "preview_row_$it" }) { rowIdx ->
                        val rowItems = rows[rowIdx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            rowItems.forEach { video ->
                                VideoGridTile(
                                    file = video,
                                    onClick = { activePlayVideo = video },
                                    onMoreClick = { optionsVideo = video },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // Section 2: "Albums"
                    item(key = "videos_albums_header") {
                        Text(
                            text = "Albums",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = VideoTextDark,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 10.dp)
                        )
                    }

                    items(albums, key = { "vid_album_${it.name}" }) { album ->
                        VideoAlbumRow(
                            album = album,
                            onClick = { onOpenAllVideos(album.name) },
                            onMoreClick = { albumMenuGroup = album }
                        )
                    }
                }
            }
        }

        // Built-in native Android VideoView full-screen player
        activePlayVideo?.let { video ->
            NativeVideoPlayerOverlay(
                file = video,
                onDismiss = { activePlayVideo = null },
                onShare = { shareVideo(video) },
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

    // Video 3-dot Options Sheet
    optionsVideo?.let { video ->
        VideoItemOptionsSheet(
            file = video,
            onDismiss = { optionsVideo = null },
            onPlay = {
                optionsVideo = null
                activePlayVideo = video
            },
            onShare = {
                optionsVideo = null
                shareVideo(video)
            },
            onRename = {
                optionsVideo = null
                renameVideo = video
                renameInput = video.name.substringBeforeLast('.')
            },
            onDetails = {
                optionsVideo = null
                detailsVideo = video
            },
            onDelete = {
                optionsVideo = null
                scope.launch {
                    val count = toolsRepo.deleteWhatsAppFiles(listOf(video))
                    reloadVideos()
                    onShowToast(if (count > 0) "Deleted ${video.name}" else "Could not delete video")
                }
            }
        )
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
                    color = VideoTextDark
                )
                Text(
                    text = "${ToolsStorageRepository.formatBytes(album.totalBytes)}  ${album.files.size} ${if (album.files.size == 1) "video" else "videos"}",
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    color = VideoTextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))
                TextButton(
                    onClick = {
                        albumMenuGroup = null
                        onOpenAllVideos(album.name)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open album", color = VideoTextDark, fontSize = 16.sp, modifier = Modifier.fillMaxWidth())
                }
                TextButton(
                    onClick = {
                        val toDelete = album.files
                        albumMenuGroup = null
                        scope.launch {
                            val deleted = toolsRepo.deleteWhatsAppFiles(toDelete)
                            reloadVideos()
                            onShowToast(if (deleted > 0) "Deleted $deleted video(s)" else "Could not delete album files")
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

    renameVideo?.let { target ->
        AlertDialog(
            onDismissRequest = { renameVideo = null },
            title = { Text("Rename video") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    label = { Text("File name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = renameInput.trim()
                    renameVideo = null
                    if (clean.isNotEmpty()) {
                        val ext = target.name.substringAfterLast('.', "mp4")
                        val fullName = if (clean.endsWith(".$ext", true)) clean else "$clean.$ext"
                        scope.launch {
                            val renamed = toolsRepo.renameFile(target.uri, target.isLocalFile, fullName)
                            reloadVideos()
                            onShowToast(if (renamed != null) "Renamed to $fullName" else "Could not rename file")
                        }
                    }
                }) { Text("Save", color = VideoAccentPurple, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { renameVideo = null }) { Text("Cancel") }
            }
        )
    }

    detailsVideo?.let { file ->
        MediaDetailsDialog(file = file, onDismiss = { detailsVideo = null })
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
 * Exact Image 2: File Manager -> All Videos (or Album Videos) date-grouped 3-column grid
 * with "Yesterday" / "16 Dec 2026" headers, duration + 3-dot icons, and Feedback menu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerVideosAllScreen(
    toolsRepo: ToolsStorageRepository,
    albumFilter: String?,
    onBack: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var videos by remember { mutableStateOf<List<ScannedWhatsAppFile>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }

    var activePlayVideo by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var optionsVideo by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var renameVideo by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var detailsVideo by remember { mutableStateOf<ScannedWhatsAppFile?>(null) }

    fun reloadVideos() {
        scope.launch {
            isLoading = true
            val all = toolsRepo.scanAllDeviceVideos()
            videos = if (albumFilter.isNullOrBlank()) {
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
        reloadVideos()
    }

    BackHandler {
        when {
            activePlayVideo != null -> activePlayVideo = null
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            else -> onBack()
        }
    }

    val filteredVideos = remember(videos, searchQuery) {
        if (searchQuery.isBlank()) videos
        else videos.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
    }

    val groupedByDate = remember(filteredVideos) {
        filteredVideos.groupBy { formatMediaDateHeader(it.lastModifiedMs) }.entries.toList()
    }

    fun shareVideo(file: ScannedWhatsAppFile) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = file.mimeType.ifBlank { "video/*" }
            putExtra(Intent.EXTRA_STREAM, file.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share video")) }
            .onFailure { onShowToast("No app available to share") }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("file_manager_videos_all")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            MediaTopBar(
                title = albumFilter ?: "All",
                searchOpen = searchOpen,
                searchQuery = searchQuery,
                searchPlaceholder = "Search videos...",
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
                        text = {
                            Text(
                                text = "Feedback",
                                fontFamily = InterFontFamily,
                                fontSize = 15.5.sp,
                                color = Color(0xFF4B5058)
                            )
                        },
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
                    CircularProgressIndicator(color = VideoAccentPurple, strokeWidth = 2.5.dp)
                }
            } else if (filteredVideos.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No videos found",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        color = VideoTextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    groupedByDate.forEach { (dateLabel, dateVideos) ->
                        item(key = "hdr_$dateLabel") {
                            Text(
                                text = dateLabel,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.5.sp,
                                color = VideoTextDark,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp)
                            )
                        }
                        val rows = dateVideos.chunked(3)
                        items(rows.size, key = { "${dateLabel}_row_$it" }) { rowIdx ->
                            val rowItems = rows[rowIdx]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                rowItems.forEach { video ->
                                    VideoGridTile(
                                        file = video,
                                        onClick = { activePlayVideo = video },
                                        onMoreClick = { optionsVideo = video },
                                        modifier = Modifier.weight(1f)
                                    )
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

        activePlayVideo?.let { video ->
            NativeVideoPlayerOverlay(
                file = video,
                onDismiss = { activePlayVideo = null },
                onShare = { shareVideo(video) },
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

    optionsVideo?.let { video ->
        VideoItemOptionsSheet(
            file = video,
            onDismiss = { optionsVideo = null },
            onPlay = {
                optionsVideo = null
                activePlayVideo = video
            },
            onShare = {
                optionsVideo = null
                shareVideo(video)
            },
            onRename = {
                optionsVideo = null
                renameVideo = video
                renameInput = video.name.substringBeforeLast('.')
            },
            onDetails = {
                optionsVideo = null
                detailsVideo = video
            },
            onDelete = {
                optionsVideo = null
                scope.launch {
                    val count = toolsRepo.deleteWhatsAppFiles(listOf(video))
                    reloadVideos()
                    onShowToast(if (count > 0) "Deleted ${video.name}" else "Could not delete video")
                }
            }
        )
    }

    renameVideo?.let { target ->
        AlertDialog(
            onDismissRequest = { renameVideo = null },
            title = { Text("Rename video") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    label = { Text("File name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = renameInput.trim()
                    renameVideo = null
                    if (clean.isNotEmpty()) {
                        val ext = target.name.substringAfterLast('.', "mp4")
                        val fullName = if (clean.endsWith(".$ext", true)) clean else "$clean.$ext"
                        scope.launch {
                            val renamed = toolsRepo.renameFile(target.uri, target.isLocalFile, fullName)
                            reloadVideos()
                            onShowToast(if (renamed != null) "Renamed to $fullName" else "Could not rename file")
                        }
                    }
                }) { Text("Save", color = VideoAccentPurple, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { renameVideo = null }) { Text("Cancel") }
            }
        )
    }

    detailsVideo?.let { file ->
        MediaDetailsDialog(file = file, onDismiss = { detailsVideo = null })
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
internal fun VideoGridTile(
    file: ScannedWhatsAppFile,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = rememberVideoPreview(file.uri)
    val durationLabel = ToolsStorageRepository.formatVideoDuration(preview.durationMs)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .background(Color(0xFFECEEF2))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("video_tile_${file.id}")
    ) {
        if (preview.thumbnail != null) {
            Image(
                bitmap = preview.thumbnail.asImageBitmap(),
                contentDescription = file.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF1F2229)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        // Bottom subtle dark gradient scrim matching Images 1 & 2
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(44.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.52f))
                    )
                )
        )

        // Duration bottom-left
        Text(
            text = durationLabel,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.5.sp,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, bottom = 7.dp)
        )

        // White 3-dot icon bottom-right (48dp touch target)
        IconButton(
            onClick = onMoreClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .testTag("video_tile_more_${file.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Video options",
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun VideoAlbumRow(
    album: MediaAlbumGroup,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val coverUri = album.coverFile?.uri
    val preview = if (coverUri != null) rememberVideoPreview(coverUri) else VideoPreviewMeta(null, 0L)
    val countWord = if (album.files.size == 1) "video" else "videos"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
            .testTag("video_album_row_${album.name}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(74.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFF1F2F6))
                .border(0.6.dp, Color(0xFFE8EAEE), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (preview.thumbnail != null) {
                Image(
                    bitmap = preview.thumbnail.asImageBitmap(),
                    contentDescription = album.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = Color(0xFF9AA0A6),
                    modifier = Modifier.size(28.dp)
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
                color = VideoTextDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = "${ToolsStorageRepository.formatBytes(album.totalBytes)}  ${album.files.size} $countWord",
                fontFamily = InterFontFamily,
                fontSize = 13.5.sp,
                color = VideoTextSecondary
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
internal fun NativeVideoPlayerOverlay(
    file: ScannedWhatsAppFile,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onOpenExternal: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("native_video_player_overlay")
    ) {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    val controller = MediaController(ctx)
                    controller.setAnchorView(this)
                    setMediaController(controller)
                    setVideoURI(file.uri)
                    setOnPreparedListener { mp ->
                        mp.isLooping = false
                        start()
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.Center)
        )

        // Top overlay bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                    contentDescription = "Close player",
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
                Icon(Icons.Rounded.Share, contentDescription = "Share video", tint = Color.White)
            }
            IconButton(onClick = onOpenExternal) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = "Open in external player", tint = Color.White)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoItemOptionsSheet(
    file: ScannedWhatsAppFile,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                Text(
                    text = file.name,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = VideoTextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${ToolsStorageRepository.formatBytesExact(file.sizeBytes)} · ${file.relativePath.ifBlank { "Videos" }}",
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    color = VideoTextSecondary
                )
            }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 22.dp), color = Color(0xFFECEEF2))
            Spacer(modifier = Modifier.height(4.dp))
            MediaOptionRow("Play video", onClick = onPlay) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF333740), modifier = Modifier.size(22.dp))
            }
            MediaOptionRow("Share", onClick = onShare) {
                ForwardShareArrowIcon(size = 20.dp, tint = Color(0xFF333740))
            }
            MediaOptionRow("Rename", onClick = onRename) {
                EditSquarePencilIcon(size = 20.dp, tint = Color(0xFF333740))
            }
            MediaOptionRow("Details", onClick = onDetails) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = Color(0xFF333740), modifier = Modifier.size(21.dp))
            }
            MediaOptionRow("Delete", labelColor = ToolsColors.CoralRed, onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = null, tint = ToolsColors.CoralRed, modifier = Modifier.size(21.dp))
            }
        }
    }
}

// --- Shared File Manager Media UI Components (reused by FileManagerImagesScreens.kt) ---

@Composable
internal fun MediaTopBar(
    title: String,
    searchOpen: Boolean,
    searchQuery: String,
    searchPlaceholder: String,
    onBack: () -> Unit,
    onSearchOpen: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchClose: () -> Unit,
    showOverflowMenu: Boolean,
    onOverflowToggle: (Boolean) -> Unit,
    overflowContent: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = 6.dp)
    ) {
        if (searchOpen) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xFFF3F4F6),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = VideoTextSecondary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp,
                                color = VideoTextDark
                            ),
                            cursorBrush = SolidColor(VideoAccentPurple),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (searchQuery.isEmpty()) {
                                    Text(searchPlaceholder, fontFamily = InterFontFamily, fontSize = 15.sp, color = VideoTextSecondary)
                                }
                                inner()
                            }
                        )
                        IconButton(onClick = onSearchClose) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close search", tint = VideoTextDark, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        } else {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .testTag("media_topbar_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                    contentDescription = "Back",
                    tint = VideoTextDark,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                color = VideoTextDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center)
            )
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onSearchOpen,
                    modifier = Modifier.testTag("media_topbar_search")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = VideoTextDark,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Box {
                    IconButton(
                        onClick = { onOverflowToggle(true) },
                        modifier = Modifier.testTag("media_topbar_more")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = VideoTextDark,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { onOverflowToggle(false) },
                        containerColor = Color.White,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        overflowContent()
                    }
                }
            }
        }
    }
}

@Composable
internal fun MediaOptionRow(
    label: String,
    labelColor: Color = Color(0xFF22262C),
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(28.dp), contentAlignment = Alignment.CenterStart) {
            icon()
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = 16.5.sp,
            color = labelColor
        )
    }
}

@Composable
internal fun MediaEmptyFolderState(
    title: String,
    subtitle: String,
    primaryLabel: String,
    secondaryLabel: String,
    accentColor: Color,
    onPrimaryClick: () -> Unit,
    onSecondaryClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            color = VideoTextDark,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            fontFamily = InterFontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = VideoTextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        Button(
            onClick = onPrimaryClick,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(primaryLabel, fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onSecondaryClick,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(secondaryLabel, fontFamily = InterFontFamily, fontWeight = FontWeight.Medium, color = VideoTextDark)
        }
    }
}

@Composable
internal fun MediaDetailsDialog(
    file: ScannedWhatsAppFile,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("File details", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Name: ${file.name}", fontFamily = InterFontFamily, fontSize = 14.sp)
                Text("Album: ${file.relativePath.ifBlank { "Download" }}", fontFamily = InterFontFamily, fontSize = 14.sp)
                Text("Size: ${ToolsStorageRepository.formatBytesExact(file.sizeBytes)}", fontFamily = InterFontFamily, fontSize = 14.sp)
                Text("Type: ${file.mimeType}", fontFamily = InterFontFamily, fontSize = 14.sp)
                Text("Modified: ${formatMediaDateHeader(file.lastModifiedMs)}", fontFamily = InterFontFamily, fontSize = 14.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("OK") }
        }
    )
}

@Composable
internal fun MediaFeedbackDialog(
    text: String,
    onTextChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit
) {
    val context = LocalContext.current
    val trimmed = text.trim()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Feedback", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                placeholder = { Text("Share your feedback or suggestions") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                enabled = trimmed.isNotEmpty(),
                onClick = {
                    val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                    val body = "$trimmed\n\nDevice: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} (Android ${android.os.Build.VERSION.RELEASE})"
                    runCatching {
                        java.io.File(context.filesDir, "feedback_log.txt")
                            .appendText("[$timestamp] $trimmed\n")
                    }
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "QuickBrowse File Manager Feedback")
                        putExtra(Intent.EXTRA_TEXT, body)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(sendIntent, "Send feedback"))
                    }
                    onSubmit()
                }
            ) {
                Text(
                    "Send",
                    color = if (trimmed.isNotEmpty()) VideoAccentPurple else Color(0xFFB0B5BD),
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
