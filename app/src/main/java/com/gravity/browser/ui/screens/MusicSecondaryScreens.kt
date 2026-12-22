package com.gravity.browser.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gravity.browser.R
import com.gravity.browser.data.AudioTrackItem
import com.gravity.browser.data.NativeAudioPlayerController
import com.gravity.browser.ui.components.ToolsColors
import com.gravity.browser.ui.theme.InterFontFamily
import kotlinx.coroutines.launch

private val MusicAccentCoral = Color(0xFFFF3B57)
private val MusicNoteBlueBg = Color(0xFF027AD6)
private val MusicNoteGold = Color(0xFFF5C419)
private val MusicSettingsBg = Color(0xFFF5F6F8)
private val MusicActionBarBg = Color(0xFFF7F8FA)

/**
 * Exact Image 2: Floating circular vinyl disc + attached white pill with Pause/Play and Close (X)
 * displayed above the bottom bar while audio is active outside the Music Player screens.
 */
@Composable
fun FloatingAudioPlayerPill(
    track: AudioTrackItem,
    isPlaying: Boolean,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStopAndClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "floating_vinyl_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinyl_angle"
    )
    val rotation = if (isPlaying) spinAngle else 0f

    val artworkBitmap = remember(track.artworkBytes) {
        track.artworkBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
        }
    }

    Box(
        modifier = modifier
            .height(54.dp)
            .testTag("floating_audio_player_pill"),
        contentAlignment = Alignment.CenterStart
    ) {
        // Attached white pill body extending right from the vinyl disc
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(50),
            shadowElevation = 6.dp,
            border = BorderStroke(0.6.dp, Color(0xFFE6E8EC)),
            modifier = Modifier
                .padding(start = 10.dp)
                .height(48.dp)
        ) {
            Row(
                modifier = Modifier.padding(start = 48.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("floating_audio_play_pause")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause audio" else "Resume audio",
                        tint = Color(0xFF737882),
                        modifier = Modifier.size(25.dp)
                    )
                }
                IconButton(
                    onClick = onStopAndClose,
                    modifier = Modifier.testTag("floating_audio_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Stop and close audio",
                        tint = Color(0xFFB5BAC2),
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        // Overlapping rotating circular black vinyl disc framing album art / blue-gold note
        Surface(
            color = Color(0xFF0A0A0C),
            shape = CircleShape,
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onOpenPlayer)
                .testTag("floating_audio_disc")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .rotate(rotation),
                contentAlignment = Alignment.Center
            ) {
                // Subtle vinyl groove ring
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .border(0.8.dp, Color(0xFF24262B), CircleShape)
                )
                if (artworkBitmap != null) {
                    Image(
                        bitmap = artworkBitmap,
                        contentDescription = "Open Now Playing: ${track.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MusicNoteBlueBg),
                        contentAlignment = Alignment.Center
                    ) {
                        StylizedMusicNoteIcon(
                            color = MusicNoteGold,
                            size = 18.dp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Exact Image 4: Multi-select Songs management screen (`0 selected`, `Select all`, circular checkboxes,
 * inline rename icon, and rounded 5-action bottom toolbar: Add to, Play next, Share, Hide, Delete).
 */
@Composable
fun MusicSelectSongsScreen(
    controller: NativeAudioPlayerController,
    onBack: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by controller.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val tracks = state.visibleTracks
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var renameTrack by remember { mutableStateOf<AudioTrackItem?>(null) }
    var renameText by remember { mutableStateOf("") }
    var showAddToPlaylistDialog by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    val validSelectedIds = remember(selectedIds, tracks) {
        val existing = tracks.map { it.id }.toSet()
        selectedIds.intersect(existing)
    }
    val selectedTracks = remember(validSelectedIds, tracks) {
        tracks.filter { it.id in validSelectedIds }
    }
    val allSelected = tracks.isNotEmpty() && validSelectedIds.size == tracks.size
    val hasSelection = validSelectedIds.isNotEmpty()

    fun shareSelected(items: List<AudioTrackItem>) {
        if (items.isEmpty()) return
        val intent = if (items.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = items.first().mimeType.ifBlank { "audio/*" }
                putExtra(Intent.EXTRA_STREAM, items.first().uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "audio/*"
                putParcelableArrayListExtra(
                    Intent.EXTRA_STREAM,
                    ArrayList(items.map { it.uri })
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share audio"))
        }.onFailure {
            onShowToast("No app available to share")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("music_select_songs_screen")
    ) {
        // Top bar: Back < | "0 selected" | "Select all"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(58.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("music_select_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                    contentDescription = "Back",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = MusicAccentCoral,
                            fontWeight = FontWeight.SemiBold
                        )
                    ) {
                        append("${validSelectedIds.size}")
                    }
                    withStyle(
                        SpanStyle(
                            color = Color(0xFF111111),
                            fontWeight = FontWeight.SemiBold
                        )
                    ) {
                        append(" selected")
                    }
                },
                fontFamily = InterFontFamily,
                fontSize = 21.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = {
                    selectedIds = if (allSelected) {
                        emptySet()
                    } else {
                        tracks.map { it.id }.toSet()
                    }
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("music_select_all_button")
            ) {
                Text(
                    text = if (allSelected) "Deselect all" else "Select all",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    color = MusicAccentCoral
                )
            }
        }

        // Song list
        if (tracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No songs available",
                    fontFamily = InterFontFamily,
                    fontSize = 15.sp,
                    color = Color(0xFF8C9199)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 6.dp)
            ) {
                items(tracks, key = { it.id }) { track ->
                    val isChecked = track.id in validSelectedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Checkbox) {
                                selectedIds = if (isChecked) {
                                    validSelectedIds - track.id
                                } else {
                                    validSelectedIds + track.id
                                }
                            }
                            .padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
                            .testTag("music_select_row_${track.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Circular checkbox matching Image 4
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (isChecked) MusicAccentCoral else Color.Transparent)
                                .border(
                                    width = 1.5.dp,
                                    color = if (isChecked) MusicAccentCoral else Color(0xFFD4D7DD),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChecked) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(16.dp))
                        LibraryTrackArtBadge(artworkBytes = track.artworkBytes, size = 48.dp)
                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.5.sp,
                                color = Color(0xFF111111),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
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

                        // Inline rename square-with-pencil icon matching Image 4
                        IconButton(
                            onClick = {
                                renameTrack = track
                                renameText = track.title
                            },
                            modifier = Modifier.testTag("music_rename_button_${track.id}")
                        ) {
                            EditSquarePencilIcon(
                                size = 20.dp,
                                tint = Color(0xFF6B7079)
                            )
                        }
                    }
                }
            }
        }

        // Bottom rounded soft-grey 5-action toolbar (exact match to Image 4)
        val activeTint = Color(0xFF333740)
        val disabledTint = Color(0xFF9EA4AE)
        val actionTint = if (hasSelection) activeTint else disabledTint

        Surface(
            color = MusicActionBarBg,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SelectBottomActionItem(
                    label = "Add to",
                    enabled = hasSelection,
                    tint = actionTint,
                    testTag = "music_select_action_add_to",
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = "Add to playlist",
                            tint = actionTint,
                            modifier = Modifier.size(23.dp)
                        )
                    },
                    onClick = { showAddToPlaylistDialog = true }
                )
                SelectBottomActionItem(
                    label = "Play next",
                    enabled = hasSelection,
                    tint = actionTint,
                    testTag = "music_select_action_play_next",
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                            contentDescription = "Play next",
                            tint = actionTint,
                            modifier = Modifier.size(23.dp)
                        )
                    },
                    onClick = {
                        controller.playNext(selectedTracks)
                        onShowToast("Queued ${selectedTracks.size} song(s) to play next")
                        selectedIds = emptySet()
                    }
                )
                SelectBottomActionItem(
                    label = "Share",
                    enabled = hasSelection,
                    tint = actionTint,
                    testTag = "music_select_action_share",
                    icon = {
                        ForwardShareArrowIcon(size = 22.dp, tint = actionTint)
                    },
                    onClick = { shareSelected(selectedTracks) }
                )
                SelectBottomActionItem(
                    label = "Hide",
                    enabled = hasSelection,
                    tint = actionTint,
                    testTag = "music_select_action_hide",
                    icon = {
                        ClosedEyeLashesIcon(size = 22.dp, tint = actionTint)
                    },
                    onClick = {
                        val count = validSelectedIds.size
                        controller.hideTracks(validSelectedIds)
                        selectedIds = emptySet()
                        onShowToast("Hid $count song(s)")
                    }
                )
                SelectBottomActionItem(
                    label = "Delete",
                    enabled = hasSelection,
                    tint = actionTint,
                    testTag = "music_select_action_delete",
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete selected songs",
                            tint = actionTint,
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    onClick = { showDeleteConfirm = true }
                )
            }
        }
    }

    // Rename dialog
    renameTrack?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTrack = null },
            title = { Text("Rename song", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Song title") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val updatedTitle = renameText.trim()
                    renameTrack = null
                    if (updatedTitle.isNotEmpty()) {
                        scope.launch {
                            val ok = controller.renameTrackTitle(target, updatedTitle)
                            onShowToast(if (ok) "Renamed to $updatedTitle" else "Could not rename")
                        }
                    }
                }) {
                    Text("Save", color = MusicAccentCoral, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTrack = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add to playlist dialog
    if (showAddToPlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showAddToPlaylistDialog = false },
            title = { Text("Add ${selectedTracks.size} song(s) to playlist") },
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
                                        selectedTracks.forEach { controller.addTrackToPlaylist(name, it.id) }
                                        onShowToast("Added ${selectedTracks.size} song(s) to $name")
                                        showAddToPlaylistDialog = false
                                        selectedIds = emptySet()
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
                    showAddToPlaylistDialog = false
                    showCreatePlaylistDialog = true
                }) {
                    Text("New playlist", color = MusicAccentCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddToPlaylistDialog = false }) { Text("Close") }
            }
        )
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
                    val created = controller.createPlaylist(newPlaylistName)
                    if (created) {
                        val cleanName = newPlaylistName.trim()
                        selectedTracks.forEach { controller.addTrackToPlaylist(cleanName, it.id) }
                        onShowToast("Created $cleanName & added ${selectedTracks.size} song(s)")
                        selectedIds = emptySet()
                    }
                    newPlaylistName = ""
                    showCreatePlaylistDialog = false
                }) {
                    Text("Create", color = MusicAccentCoral, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    newPlaylistName = ""
                    showCreatePlaylistDialog = false
                }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Move to trash?") },
            text = {
                Text("Move ${selectedTracks.size} selected audio file(s) to trash? You can restore or permanently delete them in Settings > Manage trash.")
            },
            confirmButton = {
                TextButton(onClick = {
                    val count = validSelectedIds.size
                    controller.moveToTrash(validSelectedIds)
                    selectedIds = emptySet()
                    showDeleteConfirm = false
                    onShowToast("Moved $count song(s) to trash")
                }) {
                    Text("Move to trash", color = MusicAccentCoral, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SelectBottomActionItem(
    label: String,
    enabled: Boolean,
    tint: Color,
    testTag: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        icon()
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
            color = tint
        )
    }
}

/**
 * Exact Image 5: Audio Player Settings Screen with Hidden files & Sleep timer top cards,
 * Manage trash / Ringtone / Add widget card, playback toggles card, and Feedback card.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicSettingsScreen(
    controller: NativeAudioPlayerController,
    onBack: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by controller.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showHiddenSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showTrashSheet by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }

    BackHandler(onBack = onBack)

    val audioFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            controller.addMusicFolder(uri)
            onShowToast("Scanning audio folder...")
        }
    }

    fun openBatteryOptimizationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
        }
        runCatching { context.startActivity(intent) }.onFailure {
            onShowToast("Open Android Settings > Battery to allow background playback")
        }
    }

    fun openSoundSettings() {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS))
        }.onFailure {
            onShowToast("Open Android Settings > Sound & vibration")
        }
    }

    fun pinMusicWidgetShortcut() {
        val pinned = runCatching {
            if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                    ?: Intent(Intent.ACTION_MAIN)
                val info = ShortcutInfoCompat.Builder(context, "gravity_music_player_shortcut")
                    .setShortLabel("Music")
                    .setLongLabel("Music Player")
                    .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                    .setIntent(launchIntent)
                    .build()
                ShortcutManagerCompat.requestPinShortcut(context, info, null)
            } else {
                false
            }
        }.getOrDefault(false)
        onShowToast(
            if (pinned) "Music widget shortcut dialog opened"
            else "Pin widget from your home screen launcher"
        )
    }

    val sleepSubtitle = state.sleepTimerRemainingSec?.let { secs ->
        val m = secs / 60
        val s = secs % 60
        String.format(java.util.Locale.US, "%02d:%02d", m, s)
    } ?: "Off"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MusicSettingsBg)
            .testTag("music_settings_screen")
    ) {
        // Top bar: Back < | Centered "Settings"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .testTag("music_settings_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                    contentDescription = "Back",
                    tint = Color(0xFF111111),
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = "Settings",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 21.sp,
                color = Color(0xFF111111),
                modifier = Modifier.align(Alignment.Center)
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 8.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top 2-column cards: Hidden files | Sleep timer
            item(key = "top_grid_cards") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Hidden files card
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button) { showHiddenSheet = true }
                            .testTag("music_settings_hidden_files")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            CoralHiddenFolderIcon(size = 28.dp)
                            Column {
                                Text(
                                    text = "Hidden files",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 17.sp,
                                    color = Color(0xFF1F2329)
                                )
                                if (state.hiddenTracks.isNotEmpty()) {
                                    Text(
                                        text = "${state.hiddenTracks.size} hidden",
                                        fontFamily = InterFontFamily,
                                        fontSize = 13.sp,
                                        color = MusicAccentCoral
                                    )
                                }
                            }
                        }
                    }

                    // Sleep timer card
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button) { showSleepTimerSheet = true }
                            .testTag("music_settings_sleep_timer")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            CoralSleepMoonClockIcon(size = 28.dp)
                            Column {
                                Text(
                                    text = "Sleep timer",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 17.sp,
                                    color = Color(0xFF1F2329)
                                )
                                Text(
                                    text = sleepSubtitle,
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.5.sp,
                                    color = if (state.sleepTimerRemainingSec != null) MusicAccentCoral else Color(0xFF8C9199)
                                )
                            }
                        }
                    }
                }
            }

            // Card 1: Manage trash | Ringtone | Add widget
            item(key = "card_tools") {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        MusicSettingsNavRow(
                            title = "Manage trash",
                            subtitle = if (state.trashedTracks.isEmpty()) {
                                "Restore or permanently delete your audio files."
                            } else {
                                "${state.trashedTracks.size} file(s) in trash · Restore or delete"
                            },
                            testTag = "music_settings_manage_trash",
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = Color(0xFF1F2329),
                                    modifier = Modifier.size(23.dp)
                                )
                            },
                            onClick = { showTrashSheet = true }
                        )
                        MusicSettingsNavRow(
                            title = "Ringtone",
                            subtitle = null,
                            testTag = "music_settings_ringtone",
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsNone,
                                    contentDescription = null,
                                    tint = Color(0xFF1F2329),
                                    modifier = Modifier.size(23.dp)
                                )
                            },
                            onClick = { openSoundSettings() }
                        )
                        MusicSettingsNavRow(
                            title = "Add widget",
                            subtitle = null,
                            testTag = "music_settings_add_widget",
                            icon = {
                                SquareNoteWidgetIcon(size = 21.dp, tint = Color(0xFF1F2329))
                            },
                            onClick = { pinMusicWidgetShortcut() }
                        )
                    }
                }
            }

            // Card 2: Lock screen playback | Play together with other apps | Background playback | Cross fade
            item(key = "card_playback") {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        MusicSettingsToggleRow(
                            title = "Lock screen playback",
                            subtitle = "See and control now playing on the lock screen.",
                            checked = state.lockScreenPlaybackEnabled,
                            testTag = "music_settings_lock_screen_toggle",
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFF1F2329),
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            onCheckedChange = { enabled ->
                                controller.setLockScreenPlayback(enabled)
                                onShowToast(if (enabled) "Lock screen controls enabled" else "Lock screen controls off")
                            }
                        )
                        MusicSettingsToggleRow(
                            title = "Play together with other apps",
                            subtitle = "Avoid playing stop when other apps are using speaker",
                            checked = state.playTogetherWithOtherApps,
                            testTag = "music_settings_play_together_toggle",
                            icon = {
                                AppGridMusicIcon(size = 22.dp, tint = Color(0xFF1F2329))
                            },
                            onCheckedChange = { enabled ->
                                controller.setPlayTogetherWithOtherApps(enabled)
                                onShowToast(if (enabled) "Audio mixing enabled" else "Standard audio focus restored")
                            }
                        )
                        MusicSettingsNavRow(
                            title = "Background playback",
                            subtitle = "Keep background play on by turning off battery optimization.",
                            testTag = "music_settings_background_playback",
                            icon = {
                                PhoneNoteIcon(size = 22.dp, tint = Color(0xFF1F2329))
                            },
                            onClick = { openBatteryOptimizationSettings() }
                        )
                        MusicSettingsToggleRow(
                            title = "Cross fade",
                            subtitle = "Smoothly fade between songs for gapless playback",
                            checked = state.crossFadeEnabled,
                            testTag = "music_settings_cross_fade_toggle",
                            icon = {
                                CrossFadeBarsIcon(size = 22.dp, tint = Color(0xFF1F2329))
                            },
                            onCheckedChange = { enabled ->
                                controller.setCrossFadeEnabled(enabled)
                                onShowToast(if (enabled) "Cross fade enabled" else "Cross fade off")
                            }
                        )
                    }
                }
            }

            // Bottom Card: Feedback
            item(key = "card_feedback") {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MusicSettingsNavRow(
                        title = "Feedback",
                        subtitle = null,
                        testTag = "music_settings_feedback",
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = Color(0xFF1F2329),
                                modifier = Modifier.size(21.dp)
                            )
                        },
                        onClick = { showFeedbackDialog = true }
                    )
                }
            }
        }
    }

    // Hidden files bottom sheet
    if (showHiddenSheet) {
        ModalBottomSheet(
            onDismissRequest = { showHiddenSheet = false },
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Hidden files",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 19.sp,
                        color = Color(0xFF111111)
                    )
                    if (state.hiddenTracks.isNotEmpty()) {
                        TextButton(onClick = {
                            controller.unhideAllTracks()
                            onShowToast("Restored all hidden files")
                        }) {
                            Text("Unhide all", color = MusicAccentCoral, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (state.hiddenTracks.isEmpty()) {
                    Text(
                        text = "No hidden audio files. You can hide songs from the Select screen or scan another folder to find missing songs.",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        color = ToolsColors.InkSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            showHiddenSheet = false
                            audioFolderPicker.launch(NativeAudioPlayerController.suggestedMusicInitialUri())
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = MusicAccentCoral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Scan audio folder", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    state.hiddenTracks.forEach { track ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LibraryTrackArtBadge(artworkBytes = track.artworkBytes, size = 40.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.folderName,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    color = ToolsColors.InkSecondary
                                )
                            }
                            TextButton(onClick = {
                                controller.unhideTrack(track.id)
                                onShowToast("Restored ${track.title}")
                            }) {
                                Text("Unhide", color = MusicAccentCoral)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    // Sleep timer bottom sheet
    if (showSleepTimerSheet) {
        val options = listOf(null to "Off", 10 to "10 minutes", 15 to "15 minutes", 30 to "30 minutes", 45 to "45 minutes", 60 to "60 minutes")
        ModalBottomSheet(
            onDismissRequest = { showSleepTimerSheet = false },
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Sleep timer",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color(0xFF111111)
                )
                Spacer(modifier = Modifier.height(10.dp))
                options.forEach { (mins, label) ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clickable(role = Role.Button) {
                                controller.setSleepTimerMinutes(mins)
                                showSleepTimerSheet = false
                                onShowToast(if (mins == null) "Sleep timer off" else "Sleep timer set for $mins min")
                            },
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = label,
                            fontFamily = InterFontFamily,
                            fontSize = 16.sp,
                            color = if ((mins == null && state.sleepTimerRemainingSec == null)) MusicAccentCoral else Color(0xFF22262C)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // Manage trash bottom sheet
    if (showTrashSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTrashSheet = false },
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Manage trash",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 19.sp,
                        color = Color(0xFF111111)
                    )
                    if (state.trashedTracks.isNotEmpty()) {
                        TextButton(onClick = {
                            controller.restoreAllTrash()
                            onShowToast("Restored all audio files")
                        }) {
                            Text("Restore all", color = MusicAccentCoral, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (state.trashedTracks.isEmpty()) {
                    Text(
                        text = "Trash is empty. Deleted audio files appear here so you can restore or permanently remove them.",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        color = ToolsColors.InkSecondary
                    )
                } else {
                    state.trashedTracks.forEach { track ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LibraryTrackArtBadge(artworkBytes = track.artworkBytes, size = 40.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = track.title,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                controller.restoreFromTrash(track.id)
                                onShowToast("Restored ${track.title}")
                            }) {
                                Text("Restore", color = Color(0xFF1A73E8))
                            }
                            TextButton(onClick = {
                                scope.launch {
                                    controller.deleteTrack(track)
                                    onShowToast("Permanently deleted ${track.title}")
                                }
                            }) {
                                Text("Delete", color = MusicAccentCoral)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showFeedbackDialog) {
        MediaFeedbackDialog(
            text = feedbackText,
            onTextChange = { feedbackText = it },
            onDismiss = { showFeedbackDialog = false },
            onSubmit = {
                feedbackText = ""
                showFeedbackDialog = false
                onShowToast("Feedback saved")
            }
        )
    }
}

@Composable
private fun MusicSettingsNavRow(
    title: String,
    subtitle: String?,
    testTag: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(30.dp), contentAlignment = Alignment.CenterStart) {
            icon()
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 16.5.sp,
                color = Color(0xFF1F2329)
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 18.sp,
                    color = Color(0xFF91969E)
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = Color(0xFF9EA4AE),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun MusicSettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    icon: @Composable () -> Unit,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 15.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(30.dp), contentAlignment = Alignment.CenterStart) {
            icon()
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 16.5.sp,
                color = Color(0xFF1F2329)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = InterFontFamily,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                color = Color(0xFF91969E)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        MusicPillToggleSwitch(checked = checked)
    }
}

@Composable
private fun MusicPillToggleSwitch(checked: Boolean) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) MusicAccentCoral else Color(0xFFD2D5DC),
        label = "switch_track"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) Color.White else Color(0xFFA0A5AE),
        label = "switch_thumb"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        label = "switch_offset"
    )
    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 24.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

// --- Custom Crisp Vector Icons matching Images 4 & 5 ---

@Composable
internal fun EditSquarePencilIcon(size: Dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        val boxPath = Path().apply {
            moveTo(w * 0.56f, h * 0.14f)
            lineTo(w * 0.22f, h * 0.14f)
            quadraticTo(w * 0.12f, h * 0.14f, w * 0.12f, h * 0.24f)
            lineTo(w * 0.12f, h * 0.78f)
            quadraticTo(w * 0.12f, h * 0.88f, w * 0.22f, h * 0.88f)
            lineTo(w * 0.76f, h * 0.88f)
            quadraticTo(w * 0.86f, h * 0.88f, w * 0.86f, h * 0.78f)
            lineTo(w * 0.86f, h * 0.44f)
        }
        drawPath(boxPath, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(
            color = tint,
            start = Offset(w * 0.44f, h * 0.56f),
            end = Offset(w * 0.88f, h * 0.12f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
internal fun ForwardShareArrowIcon(size: Dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.80f)
            quadraticTo(w * 0.18f, h * 0.40f, w * 0.56f, h * 0.40f)
            lineTo(w * 0.56f, h * 0.20f)
            lineTo(w * 0.88f, h * 0.48f)
            lineTo(w * 0.56f, h * 0.76f)
            lineTo(w * 0.56f, h * 0.58f)
            quadraticTo(w * 0.30f, h * 0.58f, w * 0.14f, h * 0.80f)
        }
        drawPath(path, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
internal fun ClosedEyeLashesIcon(size: Dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        val lid = Path().apply {
            moveTo(w * 0.10f, h * 0.42f)
            quadraticTo(w * 0.50f, h * 0.76f, w * 0.90f, h * 0.42f)
        }
        drawPath(lid, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
        // 3 eyelashes below curve
        drawLine(tint, Offset(w * 0.26f, h * 0.58f), Offset(w * 0.18f, h * 0.76f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, h * 0.62f), Offset(w * 0.50f, h * 0.82f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.74f, h * 0.58f), Offset(w * 0.82f, h * 0.76f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
private fun CoralHiddenFolderIcon(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val folderPath = Path().apply {
            moveTo(w * 0.08f, h * 0.22f)
            quadraticTo(w * 0.08f, h * 0.12f, w * 0.18f, h * 0.12f)
            lineTo(w * 0.38f, h * 0.12f)
            lineTo(w * 0.48f, h * 0.24f)
            lineTo(w * 0.82f, h * 0.24f)
            quadraticTo(w * 0.92f, h * 0.24f, w * 0.92f, h * 0.34f)
            lineTo(w * 0.92f, h * 0.76f)
            quadraticTo(w * 0.92f, h * 0.86f, w * 0.82f, h * 0.86f)
            lineTo(w * 0.18f, h * 0.86f)
            quadraticTo(w * 0.08f, h * 0.86f, w * 0.08f, h * 0.76f)
            close()
        }
        drawPath(folderPath, color = MusicAccentCoral)
        // Small circular badge at bottom-right with closed-eye arc
        val badgeCenter = Offset(w * 0.78f, h * 0.76f)
        drawCircle(color = Color.White, radius = w * 0.24f, center = badgeCenter)
        drawCircle(color = MusicAccentCoral, radius = w * 0.19f, center = badgeCenter)
        val eye = Path().apply {
            moveTo(badgeCenter.x - w * 0.10f, badgeCenter.y - w * 0.02f)
            quadraticTo(badgeCenter.x, badgeCenter.y + w * 0.08f, badgeCenter.x + w * 0.10f, badgeCenter.y - w * 0.02f)
        }
        drawPath(eye, color = Color.White, style = Stroke(width = w * 0.055f, cap = StrokeCap.Round))
    }
}

@Composable
private fun CoralSleepMoonClockIcon(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Crescent moon
        drawCircle(color = MusicAccentCoral, radius = w * 0.38f, center = Offset(w * 0.42f, h * 0.48f))
        drawCircle(color = Color.White, radius = w * 0.30f, center = Offset(w * 0.28f, h * 0.34f))
        // Small clock badge at bottom-right
        val clockCenter = Offset(w * 0.74f, h * 0.74f)
        drawCircle(color = Color.White, radius = w * 0.25f, center = clockCenter)
        drawCircle(color = MusicAccentCoral, radius = w * 0.20f, center = clockCenter)
        drawLine(
            color = Color.White,
            start = clockCenter,
            end = Offset(clockCenter.x, clockCenter.y - w * 0.10f),
            strokeWidth = w * 0.055f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White,
            start = clockCenter,
            end = Offset(clockCenter.x + w * 0.08f, clockCenter.y + w * 0.03f),
            strokeWidth = w * 0.055f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun SquareNoteWidgetIcon(size: Dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.09f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.08f, h * 0.08f),
            size = Size(w * 0.84f, h * 0.84f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
            style = Stroke(width = stroke)
        )
        drawCircle(color = tint, radius = w * 0.10f, center = Offset(w * 0.44f, h * 0.64f))
        drawLine(tint, Offset(w * 0.52f, h * 0.62f), Offset(w * 0.52f, h * 0.32f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.52f, h * 0.32f), Offset(w * 0.66f, h * 0.38f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
private fun AppGridMusicIcon(size: Dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        val r = w * 0.14f
        drawRoundRect(tint, Offset(w * 0.10f, h * 0.12f), Size(w * 0.32f, h * 0.32f), CornerRadius(r, r), style = Stroke(stroke))
        drawRoundRect(tint, Offset(w * 0.52f, h * 0.12f), Size(w * 0.32f, h * 0.32f), CornerRadius(r, r), style = Stroke(stroke))
        drawRoundRect(tint, Offset(w * 0.10f, h * 0.54f), Size(w * 0.32f, h * 0.32f), CornerRadius(r, r), style = Stroke(stroke))
        // Music note in bottom-right quadrant
        drawCircle(tint, w * 0.08f, Offset(w * 0.62f, h * 0.80f))
        drawLine(tint, Offset(w * 0.69f, h * 0.78f), Offset(w * 0.69f, h * 0.54f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.69f, h * 0.54f), Offset(w * 0.84f, h * 0.58f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
private fun PhoneNoteIcon(size: Dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.12f, h * 0.08f),
            size = Size(w * 0.54f, h * 0.84f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = Stroke(width = stroke)
        )
        drawCircle(tint, w * 0.08f, Offset(w * 0.72f, h * 0.78f))
        drawLine(tint, Offset(w * 0.79f, h * 0.76f), Offset(w * 0.79f, h * 0.46f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.79f, h * 0.46f), Offset(w * 0.92f, h * 0.52f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
private fun CrossFadeBarsIcon(size: Dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.08f
        val barHeights = listOf(0.55f, 0.30f, 0.75f, 0.25f, 0.45f, 0.70f)
        val step = (w * 0.84f) / (barHeights.size - 1)
        barHeights.forEachIndexed { idx, frac ->
            val x = w * 0.08f + idx * step
            val bh = h * frac
            val top = (h - bh) / 2f
            drawLine(tint, Offset(x, top), Offset(x, top + bh), strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}
