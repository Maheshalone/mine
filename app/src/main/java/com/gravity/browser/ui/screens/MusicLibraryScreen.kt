package com.gravity.browser.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gravity.browser.data.AudioTrackItem
import com.gravity.browser.data.NativeAudioPlayerController
import com.gravity.browser.data.ToolsStorageRepository
import com.gravity.browser.ui.components.ToolsColors
import com.gravity.browser.ui.theme.InterFontFamily
import kotlinx.coroutines.launch
import java.util.Locale

private val LibraryCoral = Color(0xFFFF3B57)
private val LibraryNoteBlue = Color(0xFF027AD6)
private val LibraryNoteGold = Color(0xFFF5C419)
private val LibraryBannerGray = Color(0xFFF2F3F5)
private val LibraryCapsuleBorder = Color(0xFFE5E7EB)

private enum class MusicLibraryTab(val label: String) {
    SONGS("Songs"),
    PLAYLISTS("Playlists"),
    FOLDERS("Folders"),
    ALBUMS("Albums"),
    ARTISTS("Artists")
}

private enum class MusicSortMode(val label: String) {
    NEWEST_FIRST("Newest first"),
    LONGEST_DURATION("Longest duration"),
    SONG_NAME_AZ("A-Z (song name)"),
    ARTIST_NAME_AZ("A-Z (artist name)")
}

/**
 * Native Android Music Library screen matching Library screenshots (Songs / Playlists / Folders / Albums / Artists)
 * with the floating "Keep your music playing" battery optimization prompt and live mini-player.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicLibraryScreen(
    controller: NativeAudioPlayerController,
    onBack: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenSelectSongs: () -> Unit,
    onOpenMusicSettings: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by controller.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(MusicLibraryTab.SONGS) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(MusicSortMode.NEWEST_FIRST) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showHiddenFilesSheet by remember { mutableStateOf(false) }
    var showBatteryDialog by remember { mutableStateOf(!state.hasDismissedBatteryPrompt) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var addToPlaylistTrack by remember { mutableStateOf<AudioTrackItem?>(null) }
    var optionsSheetTrack by remember { mutableStateOf<AudioTrackItem?>(null) }
    var renameTrack by remember { mutableStateOf<AudioTrackItem?>(null) }
    var renameText by remember { mutableStateOf("") }
    var activeFilterLabel by remember { mutableStateOf<String?>(null) }
    var activeFilterTracks by remember { mutableStateOf<List<AudioTrackItem>?>(null) }

    BackHandler {
        when {
            showBatteryDialog -> {
                controller.dismissBatteryPrompt()
                showBatteryDialog = false
            }
            activeFilterLabel != null -> {
                activeFilterLabel = null
                activeFilterTracks = null
            }
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            else -> onBack()
        }
    }

    LaunchedEffect(Unit) {
        controller.refreshLibrary()
    }

    val audioFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            controller.addMusicFolder(uri)
            onShowToast("Scanning audio folder...")
        }
    }

    val audioFilesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            controller.importAudioFiles(uris)
            onShowToast("Added ${uris.size} audio file(s)")
        }
    }

    fun openBatteryOptimizationSettings() {
        val batteryIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
        }
        runCatching {
            context.startActivity(batteryIntent)
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            }.onFailure {
                onShowToast("Open Settings > Battery to allow background playback")
            }
        }
    }

    fun shareTrack(track: AudioTrackItem) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = track.mimeType.ifBlank { "audio/*" }
            putExtra(Intent.EXTRA_STREAM, track.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Share audio"))
        }.onFailure {
            onShowToast("No app available to share")
        }
    }

    val baseTracks = activeFilterTracks ?: state.visibleTracks
    val visibleSongs = remember(baseTracks, searchQuery, sortMode) {
        val filtered = if (searchQuery.isBlank()) {
            baseTracks
        } else {
            val q = searchQuery.trim()
            baseTracks.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.artist.contains(q, ignoreCase = true) ||
                    it.folderName.contains(q, ignoreCase = true)
            }
        }
        when (sortMode) {
            MusicSortMode.NEWEST_FIRST -> filtered.sortedByDescending { it.lastModifiedMs }
            MusicSortMode.LONGEST_DURATION -> filtered.sortedByDescending { it.durationMs }
            MusicSortMode.SONG_NAME_AZ -> filtered.sortedBy { it.title.lowercase(Locale.ROOT) }
            MusicSortMode.ARTIST_NAME_AZ -> filtered.sortedBy { it.artist.lowercase(Locale.ROOT) }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("music_library_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar: Bold "Library" + Circular Search Button + Bordered Pill (Hexagon Settings | Close X)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(60.dp)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (searchOpen) {
                    Surface(
                        color = LibraryBannerGray,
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
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = ToolsColors.InkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.5.sp,
                                    color = ToolsColors.InkPrimary
                                ),
                                cursorBrush = SolidColor(LibraryCoral),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search songs, folders, artists...",
                                            fontFamily = InterFontFamily,
                                            fontSize = 15.sp,
                                            color = ToolsColors.InkSecondary
                                        )
                                    }
                                    inner()
                                }
                            )
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                    searchOpen = false
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close search",
                                    tint = ToolsColors.InkPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = activeFilterLabel ?: "Library",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        color = Color(0xFF111111),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    // Circular bordered Search button
                    IconButton(
                        onClick = { searchOpen = true },
                        modifier = Modifier.testTag("music_library_search_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(1.dp, LibraryCapsuleBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search music",
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    // Bordered pill capsule with Hexagon Settings | Close X (matching screenshots 1 & 2)
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, LibraryCapsuleBorder),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(width = 44.dp, height = 38.dp)
                                    .clickable(role = Role.Button) { onOpenMusicSettings() }
                                    .testTag("music_library_settings_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                HexagonNutIcon(size = 20.dp, tint = Color(0xFF111111))
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(18.dp)
                                    .background(LibraryCapsuleBorder)
                            )
                            Box(
                                modifier = Modifier
                                    .size(width = 44.dp, height = 38.dp)
                                    .clickable(role = Role.Button) {
                                        if (activeFilterLabel != null) {
                                            activeFilterLabel = null
                                            activeFilterTracks = null
                                        } else {
                                            onBack()
                                        }
                                    }
                                    .testTag("music_library_close_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close Library",
                                    tint = Color(0xFF111111),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 5-Tab Bar: Songs | Playlists | Folders | Albums | Artists
            if (activeFilterLabel == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MusicLibraryTab.entries.forEach { tab ->
                        val active = tab == selectedTab
                        Column(
                            modifier = Modifier
                                .clickable(role = Role.Tab) { selectedTab = tab }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("music_tab_${tab.name.lowercase(Locale.ROOT)}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tab.label,
                                fontFamily = InterFontFamily,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 16.sp,
                                color = if (active) Color(0xFF111111) else Color(0xFF555961)
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Box(
                                modifier = Modifier
                                    .width(28.dp)
                                    .height(3.5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (active) LibraryCoral else Color.Transparent)
                            )
                        }
                    }
                }
            }

            // Tab Body
            when {
                activeFilterLabel != null || selectedTab == MusicLibraryTab.SONGS -> {
                    // Action Row: Shuffle all + Sort + Pick/Import Audio
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(role = Role.Button) {
                                    if (visibleSongs.isNotEmpty()) {
                                        controller.shuffleAll(visibleSongs)
                                        onOpenNowPlaying()
                                    } else {
                                        showHiddenFilesSheet = true
                                    }
                                }
                                .padding(vertical = 8.dp, horizontal = 2.dp)
                                .testTag("music_shuffle_all_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = null,
                                tint = Color(0xFF333740),
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Shuffle all",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 16.sp,
                                color = Color(0xFF333740)
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        IconButton(
                            onClick = { showSortSheet = true },
                            modifier = Modifier.testTag("music_sort_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Sort songs",
                                tint = Color(0xFF333740),
                                modifier = Modifier.size(23.dp)
                            )
                        }

                        IconButton(
                            onClick = onOpenSelectSongs,
                            modifier = Modifier.testTag("music_select_songs_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.PlaylistAddCheck,
                                contentDescription = "Select and manage songs",
                                tint = Color(0xFF333740),
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            bottom = if (state.currentTrack != null) 92.dp else 24.dp
                        )
                    ) {
                        items(visibleSongs, key = { it.id }) { track ->
                            val isCurrent = state.currentTrack?.id == track.id
                            MusicTrackRow(
                                track = track,
                                isCurrent = isCurrent,
                                isPlaying = isCurrent && state.isPlaying,
                                onClick = {
                                    if (isCurrent) {
                                        onOpenNowPlaying()
                                    } else {
                                        controller.playTrack(track, visibleSongs)
                                    }
                                },
                                onOpenOptions = { optionsSheetTrack = track }
                            )
                        }

                        // "Songs not found? View hidden files >" rounded grey bar (exact match to Screenshots 1 & 2)
                        item(key = "songs_not_found_banner") {
                            Surface(
                                color = LibraryBannerGray,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp)
                                    .height(46.dp)
                                    .clickable(role = Role.Button) { showHiddenFilesSheet = true }
                                    .testTag("music_view_hidden_files_banner")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Songs not found? View hidden files",
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 14.5.sp,
                                        color = Color(0xFF5A5E66)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFD9DCE0)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            tint = Color(0xFF4A4E57),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                selectedTab == MusicLibraryTab.PLAYLISTS -> {
                    val favoriteTracks = state.visibleTracks.filter { it.id in state.favoriteIds }
                    val recentTracks = state.recentlyPlayedIds.mapNotNull { id ->
                        state.visibleTracks.firstOrNull { it.id == id }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        item(key = "pl_favorites") {
                            LibraryGroupRow(
                                title = "Favorites",
                                subtitle = "${favoriteTracks.size} song(s)",
                                icon = {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(LibraryCoral.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = LibraryCoral)
                                    }
                                },
                                onClick = {
                                    activeFilterLabel = "Favorites"
                                    activeFilterTracks = favoriteTracks
                                }
                            )
                        }
                        item(key = "pl_recent") {
                            LibraryGroupRow(
                                title = "Recently played",
                                subtitle = "${recentTracks.size} song(s)",
                                icon = {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(LibraryNoteBlue.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.History, contentDescription = null, tint = LibraryNoteBlue)
                                    }
                                },
                                onClick = {
                                    activeFilterLabel = "Recently played"
                                    activeFilterTracks = recentTracks
                                }
                            )
                        }
                        items(state.playlists.entries.toList(), key = { "pl_${it.key}" }) { (name, ids) ->
                            val tracks = ids.mapNotNull { id -> state.visibleTracks.firstOrNull { it.id == id } }
                            LibraryGroupRow(
                                title = name,
                                subtitle = "${tracks.size} song(s)",
                                icon = {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFFF3F4F6)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = Color(0xFF333740))
                                    }
                                },
                                onClick = {
                                    activeFilterLabel = name
                                    activeFilterTracks = tracks
                                }
                            )
                        }
                        item(key = "pl_create") {
                            LibraryGroupRow(
                                title = "Create new playlist",
                                subtitle = "Organize your audio tracks",
                                icon = {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(LibraryBannerGray),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF111111))
                                    }
                                },
                                onClick = { showCreatePlaylistDialog = true }
                            )
                        }
                    }
                }

                selectedTab == MusicLibraryTab.FOLDERS -> {
                    val folders = remember(state.visibleTracks) {
                        state.visibleTracks.groupBy { it.folderName }.entries.sortedByDescending { it.value.size }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        items(folders, key = { "fld_${it.key}" }) { (folder, tracks) ->
                            LibraryGroupRow(
                                title = folder,
                                subtitle = "${tracks.size} audio file(s)",
                                icon = {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFFFFF4E0)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color(0xFFF5A623))
                                    }
                                },
                                onClick = {
                                    activeFilterLabel = folder
                                    activeFilterTracks = tracks
                                }
                            )
                        }
                        item(key = "add_folder_btn") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                TextButton(onClick = {
                                    audioFolderPicker.launch(NativeAudioPlayerController.suggestedMusicInitialUri())
                                }) {
                                    Text("Scan another music folder", fontFamily = InterFontFamily, color = LibraryCoral)
                                }
                            }
                        }
                    }
                }

                selectedTab == MusicLibraryTab.ALBUMS -> {
                    val albums = remember(state.visibleTracks) {
                        state.visibleTracks.groupBy { it.album }.entries.sortedBy { it.key }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        items(albums, key = { "alb_${it.key}" }) { (album, tracks) ->
                            LibraryGroupRow(
                                title = album,
                                subtitle = "${tracks.size} song(s)",
                                icon = {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(LibraryNoteBlue.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Album, contentDescription = null, tint = LibraryNoteBlue)
                                    }
                                },
                                onClick = {
                                    activeFilterLabel = album
                                    activeFilterTracks = tracks
                                }
                            )
                        }
                    }
                }

                selectedTab == MusicLibraryTab.ARTISTS -> {
                    val artists = remember(state.visibleTracks) {
                        state.visibleTracks.groupBy { it.artist }.entries.sortedBy { it.key }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        items(artists, key = { "art_${it.key}" }) { (artist, tracks) ->
                            LibraryGroupRow(
                                title = artist,
                                subtitle = "${tracks.size} song(s)",
                                icon = {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(LibraryBannerGray),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, tint = Color(0xFF4B5563))
                                    }
                                },
                                onClick = {
                                    activeFilterLabel = artist
                                    activeFilterTracks = tracks
                                }
                            )
                        }
                    }
                }
            }
        }

        // Floating soft ice-blue rounded mini-player card with bottom progress hairline (exact match to Image 1)
        state.currentTrack?.let { current ->
            val progressFraction = if (state.durationMs > 0L) {
                (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            val displayArtist = if (current.artist.isNotBlank()) current.artist else current.folderName
            Surface(
                color = Color(0xFFE3ECF7),
                shape = RoundedCornerShape(12.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onOpenNowPlaying)
                    .testTag("music_mini_player_bar")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LibraryTrackArtBadge(artworkBytes = current.artworkBytes, size = 44.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        color = Color(0xFF111111),
                                        fontWeight = FontWeight.Medium
                                    )
                                ) {
                                    append(current.title)
                                }
                                withStyle(
                                    SpanStyle(
                                        color = Color(0xFF6B7280),
                                        fontWeight = FontWeight.Normal
                                    )
                                ) {
                                    append("  —  ")
                                    append(displayArtist)
                                }
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { controller.togglePlayPause() },
                            modifier = Modifier.testTag("music_mini_play_pause")
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = Color(0xFF111111),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    // Slim progress hairline along bottom edge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(Color(0xFFD0D9E6))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .height(2.5.dp)
                                .background(Color(0xFF6D7480))
                        )
                    }
                }
            }
        }

        // Floating "Keep your music playing" bottom modal (exact match to Screenshot 1)
        if (showBatteryDialog) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
                    .clickable(onClick = {
                        controller.dismissBatteryPrompt()
                        showBatteryDialog = false
                    })
                    .testTag("music_battery_prompt_overlay"),
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(26.dp),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                        .clickable(enabled = false, onClick = {})
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Keep your music playing",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 21.sp,
                            color = Color(0xFF111111),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Keep background play on by turning off\nbattery optimization.",
                            fontFamily = InterFontFamily,
                            fontSize = 15.sp,
                            lineHeight = 21.sp,
                            color = Color(0xFF4B5058),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        Button(
                            onClick = {
                                controller.dismissBatteryPrompt()
                                showBatteryDialog = false
                                openBatteryOptimizationSettings()
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LibraryCoral,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("music_battery_go_to_settings")
                        ) {
                            Text(
                                text = "Go to Settings",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                controller.dismissBatteryPrompt()
                                showBatteryDialog = false
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("music_battery_cancel")
                        ) {
                            Text(
                                text = "Cancel",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 16.5.sp,
                                color = Color(0xFF70757D)
                            )
                        }
                    }
                }
            }
        }
    }

    // "Songs not found? View hidden files" Bottom Sheet -> unhide hidden tracks + zero-permission SAF picker
    if (showHiddenFilesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showHiddenFilesSheet = false },
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Hidden files & audio scan",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = Color(0xFF111111)
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (state.hiddenTracks.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${state.hiddenTracks.size} hidden song(s)",
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            color = ToolsColors.InkSecondary
                        )
                        TextButton(onClick = {
                            controller.unhideAllTracks()
                            onShowToast("All hidden songs restored")
                        }) {
                            Text("Unhide all", color = LibraryCoral, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    state.hiddenTracks.take(6).forEach { hidden ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LibraryTrackArtBadge(artworkBytes = hidden.artworkBytes, size = 38.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = hidden.title,
                                fontFamily = InterFontFamily,
                                fontSize = 14.5.sp,
                                color = Color(0xFF111111),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                controller.unhideTrack(hidden.id)
                                onShowToast("Restored ${hidden.title}")
                            }) {
                                Text("Unhide", color = LibraryCoral)
                            }
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = Color(0xFFEEEEEE)
                    )
                } else {
                    Text(
                        text = "Scan a folder on your device (such as Music, Download, or WhatsApp Audio) or pick individual audio files to play.",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        color = ToolsColors.InkSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }
                Button(
                    onClick = {
                        showHiddenFilesSheet = false
                        audioFolderPicker.launch(NativeAudioPlayerController.suggestedMusicInitialUri())
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = LibraryCoral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Scan an audio folder", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        showHiddenFilesSheet = false
                        audioFilesPicker.launch(arrayOf("audio/*"))
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LibraryBannerGray,
                        contentColor = Color(0xFF111111)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Pick audio files", fontFamily = InterFontFamily, fontWeight = FontWeight.Medium)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Exact Image 3: "Song sort" Bottom Sheet
    if (showSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SheetDownChevronHandle()
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 10.dp)
                    .testTag("music_song_sort_sheet")
            ) {
                Text(
                    text = "Song sort",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    color = Color(0xFF111111)
                )
                Spacer(modifier = Modifier.height(14.dp))
                MusicSortMode.entries.forEach { mode ->
                    val isSelected = mode == sortMode
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clickable(role = Role.RadioButton) {
                                sortMode = mode
                                showSortSheet = false
                            }
                            .testTag("music_sort_option_${mode.name.lowercase(Locale.ROOT)}"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = mode.label,
                            fontFamily = InterFontFamily,
                            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                            fontSize = 17.sp,
                            color = if (isSelected) LibraryCoral else Color(0xFF333740)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text("New playlist") },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("Playlist name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (controller.createPlaylist(newPlaylistName)) {
                        onShowToast("Created playlist")
                    }
                    newPlaylistName = ""
                    showCreatePlaylistDialog = false
                }) {
                    Text("Create", color = LibraryCoral, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    newPlaylistName = ""
                    showCreatePlaylistDialog = false
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    addToPlaylistTrack?.let { track ->
        AlertDialog(
            onDismissRequest = { addToPlaylistTrack = null },
            title = { Text("Add to playlist") },
            text = {
                Column {
                    if (state.playlists.isEmpty()) {
                        Text("No playlists yet. Create one first.")
                    } else {
                        state.playlists.keys.forEach { name ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        controller.addTrackToPlaylist(name, track.id)
                                        onShowToast("Added to $name")
                                        addToPlaylistTrack = null
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = Color(0xFF333740))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(name, fontFamily = InterFontFamily, fontSize = 15.5.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    addToPlaylistTrack = null
                    showCreatePlaylistDialog = true
                }) {
                    Text("New playlist", color = LibraryCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { addToPlaylistTrack = null }) {
                    Text("Close")
                }
            }
        )
    }

    // Exact 3-dot Track Options ModalBottomSheet matching user screenshot
    optionsSheetTrack?.let { track ->
        val isFavorite = track.id in state.favoriteIds
        val subtitleText = if (track.artist != "Unknown" && track.artist.isNotBlank()) {
            track.artist
        } else {
            track.folderName.ifBlank { "Unknown" }
        }
        ModalBottomSheet(
            onDismissRequest = { optionsSheetTrack = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SheetDownChevronHandle()
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
                    .testTag("music_track_options_sheet")
            ) {
                // Track Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LibraryTrackArtBadge(artworkBytes = track.artworkBytes, size = 48.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.5.sp,
                            color = Color(0xFF111111),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = subtitleText,
                            fontFamily = InterFontFamily,
                            fontSize = 13.5.sp,
                            color = Color(0xFF8C9199),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 22.dp),
                    thickness = 0.6.dp,
                    color = Color(0xFFECEEF2)
                )

                Spacer(modifier = Modifier.height(4.dp))

                TrackOptionSheetRow(
                    label = "Play next",
                    testTag = "music_option_play_next",
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                            contentDescription = null,
                            tint = Color(0xFF333740),
                            modifier = Modifier.size(23.dp)
                        )
                    },
                    onClick = {
                        optionsSheetTrack = null
                        controller.playNext(listOf(track))
                        onShowToast("Queued ${track.title} to play next")
                    }
                )

                TrackOptionSheetRow(
                    label = "Add to playlist",
                    testTag = "music_option_add_to_playlist",
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = null,
                            tint = Color(0xFF333740),
                            modifier = Modifier.size(23.dp)
                        )
                    },
                    onClick = {
                        optionsSheetTrack = null
                        addToPlaylistTrack = track
                    }
                )

                TrackOptionSheetRow(
                    label = if (isFavorite) "Remove from favourite" else "Add to favourite",
                    testTag = "music_option_favourite",
                    icon = {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            tint = if (isFavorite) LibraryCoral else Color(0xFF333740),
                            modifier = Modifier.size(21.dp)
                        )
                    },
                    onClick = {
                        optionsSheetTrack = null
                        controller.toggleFavorite(track.id)
                        onShowToast(if (isFavorite) "Removed from favourites" else "Added to favourites")
                    }
                )

                TrackOptionSheetRow(
                    label = "Share",
                    testTag = "music_option_share",
                    icon = {
                        ForwardShareArrowIcon(size = 21.dp, tint = Color(0xFF333740))
                    },
                    onClick = {
                        optionsSheetTrack = null
                        shareTrack(track)
                    }
                )

                TrackOptionSheetRow(
                    label = "Edit",
                    testTag = "music_option_edit",
                    icon = {
                        EditSquarePencilIcon(size = 20.dp, tint = Color(0xFF333740))
                    },
                    onClick = {
                        optionsSheetTrack = null
                        renameTrack = track
                        renameText = track.title
                    }
                )

                TrackOptionSheetRow(
                    label = "Hide",
                    testTag = "music_option_hide",
                    icon = {
                        ClosedEyeLashesIcon(size = 21.dp, tint = Color(0xFF333740))
                    },
                    onClick = {
                        optionsSheetTrack = null
                        controller.hideTracks(setOf(track.id))
                        onShowToast("Hid ${track.title} · View in Hidden files")
                    }
                )

                TrackOptionSheetRow(
                    label = "Delete",
                    testTag = "music_option_delete",
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = Color(0xFF333740),
                            modifier = Modifier.size(21.dp)
                        )
                    },
                    trailingBadge = {
                        CanBeRestoredBadge()
                    },
                    onClick = {
                        optionsSheetTrack = null
                        controller.moveToTrash(setOf(track.id))
                        onShowToast("Moved ${track.title} to trash · Restore in Settings")
                    }
                )
            }
        }
    }

    // Rename dialog launched from "Edit" in the 3-dot sheet
    renameTrack?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTrack = null },
            title = { Text("Edit song title", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Song name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val updated = renameText.trim()
                    renameTrack = null
                    if (updated.isNotEmpty()) {
                        scope.launch {
                            val ok = controller.renameTrackTitle(target, updated)
                            onShowToast(if (ok) "Renamed to $updated" else "Could not rename")
                        }
                    }
                }) {
                    Text("Save", color = LibraryCoral, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTrack = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TrackOptionSheetRow(
    label: String,
    testTag: String,
    icon: @Composable () -> Unit,
    trailingBadge: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.width(28.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            icon()
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            color = Color(0xFF333740)
        )
        if (trailingBadge != null) {
            Spacer(modifier = Modifier.width(10.dp))
            trailingBadge()
        }
    }
}

@Composable
private fun CanBeRestoredBadge() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Tiny left-pointing speech triangle
        Canvas(modifier = Modifier.size(width = 5.dp, height = 8.dp)) {
            val triangle = Path().apply {
                moveTo(size.width, 0f)
                lineTo(0f, size.height / 2f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(triangle, color = Color(0xFFECEEF1))
        }
        Surface(
            color = Color(0xFFECEEF1),
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                text = "Can be restored",
                fontFamily = InterFontFamily,
                fontSize = 13.sp,
                color = Color(0xFF6B7079),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun MusicTrackRow(
    track: AudioTrackItem,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onOpenOptions: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 18.dp, end = 6.dp, top = 9.dp, bottom = 9.dp)
            .testTag("music_track_row_${track.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LibraryTrackArtBadge(artworkBytes = track.artworkBytes, size = 48.dp)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCurrent) {
                    AnimatedCoralEqualizerBars(
                        isPlaying = isPlaying,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
                Text(
                    text = track.title,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.5.sp,
                    color = if (isCurrent) Color(0xFFE5284A) else Color(0xFF111111),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = Color(0xFF8C9199),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (track.artist != "Unknown") track.artist else track.folderName,
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    color = Color(0xFF8C9199),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(
            onClick = onOpenOptions,
            modifier = Modifier.testTag("music_track_more_${track.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Track options",
                tint = Color(0xFF5A5E66),
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun LibraryGroupRow(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                color = Color(0xFF111111)
            )
            Text(
                text = subtitle,
                fontFamily = InterFontFamily,
                fontSize = 13.5.sp,
                color = Color(0xFF8C9199)
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = Color(0xFFB5B8BE),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun AnimatedCoralEqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "eq_bars")
    val bar1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar3"
    )
    val bar4 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 390, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar4"
    )
    val heights = if (isPlaying) {
        listOf(bar1, bar2, bar3, bar4)
    } else {
        listOf(0.45f, 0.72f, 0.55f, 0.65f)
    }
    Canvas(modifier = modifier.size(width = 16.dp, height = 13.dp)) {
        val strokeW = 2.dp.toPx()
        val gap = (size.width - strokeW * 4f) / 3f
        heights.forEachIndexed { idx, frac ->
            val x = strokeW / 2f + idx * (strokeW + gap)
            val barH = size.height * frac
            val topY = (size.height - barH) / 2f
            drawLine(
                color = Color(0xFFE5284A),
                start = Offset(x, topY),
                end = Offset(x, topY + barH),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun SheetDownChevronHandle() {
    Canvas(modifier = Modifier.size(width = 34.dp, height = 10.dp)) {
        val path = Path().apply {
            moveTo(2f, 2f)
            lineTo(size.width / 2f, size.height - 2f)
            lineTo(size.width - 2f, 2f)
        }
        drawPath(
            path = path,
            color = Color(0xFFE5E7EB),
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
internal fun LibraryTrackArtBadge(artworkBytes: ByteArray?, size: Dp) {
    val bitmap = remember(artworkBytes) {
        artworkBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "Album art",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .background(LibraryNoteBlue),
            contentAlignment = Alignment.Center
        ) {
            StylizedMusicNoteIcon(
                color = LibraryNoteGold,
                size = size * 0.56f
            )
        }
    }
}

@Composable
internal fun StylizedMusicNoteIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.16f
        // Ring head at bottom-left
        drawCircle(
            color = color,
            radius = w * 0.24f,
            center = Offset(w * 0.44f, h * 0.70f),
            style = Stroke(width = stroke)
        )
        // Stem rising up and curving into flag
        val stem = Path().apply {
            moveTo(w * 0.64f, h * 0.66f)
            lineTo(w * 0.64f, h * 0.18f)
            quadraticTo(w * 0.80f, h * 0.18f, w * 0.84f, h * 0.34f)
        }
        drawPath(
            path = stem,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun HexagonNutIcon(size: Dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = w * 0.42f
        val hex = Path().apply {
            for (i in 0 until 6) {
                val angle = Math.toRadians((60 * i).toDouble())
                val x = cx + (r * kotlin.math.cos(angle)).toFloat()
                val y = cy + (r * kotlin.math.sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(
            path = hex,
            color = tint,
            style = Stroke(width = w * 0.095f, join = StrokeJoin.Round)
        )
        drawCircle(
            color = tint,
            radius = w * 0.14f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.095f)
        )
    }
}
