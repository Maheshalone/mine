package com.gravity.browser.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gravity.browser.data.MusicRepeatMode
import com.gravity.browser.data.NativeAudioPlayerController
import com.gravity.browser.data.ToolsStorageRepository
import com.gravity.browser.ui.theme.InterFontFamily

private val PlayerAccentCoral = Color(0xFFFF3B57)
private val PlayerSheetBg = Color(0xFF0A1B2E)

/**
 * Full-screen dark charcoal-to-midnight-navy native Android Audio Player screen (Screenshot 3).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicNowPlayingScreen(
    controller: NativeAudioPlayerController,
    onCollapse: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onCollapse)

    val state by controller.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val track = state.currentTrack

    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }

    val isFavorite = track != null && track.id in state.favoriteIds

    val backgroundBrush = remember {
        Brush.verticalGradient(
            0.00f to Color(0xFF000000),
            0.48f to Color(0xFF02070E),
            0.78f to Color(0xFF041C34),
            1.00f to Color(0xFF072644)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("music_now_playing_screen")
    ) {
        // Top Bar: Down Chevron + Right Curved Share Arrow
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onCollapse,
                modifier = Modifier.testTag("music_player_collapse_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Back to library",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = {
                    if (track != null) {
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
                },
                modifier = Modifier.testTag("music_player_share_button")
            ) {
                CurvedShareArrowIcon(size = 24.dp, tint = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Large Centerpiece Rounded Square Artwork Card (exact match to Screenshot 3)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF2D2D2D))
                .border(0.8.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            val bitmap = remember(track?.artworkBytes) {
                track?.artworkBytes?.let { bytes ->
                    runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
                }
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = track?.title ?: "Album cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                MetallicSilverMusicNote(size = 112.dp)
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Track Title & Artist
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Text(
                text = track?.title ?: "No track selected",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 23.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = track?.artist ?: "Unknown",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                color = Color(0xFF8C949E),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Secondary Actions Row: Left Heart + Right 3-dot menu with coral notification dot
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    track?.let {
                        controller.toggleFavorite(it.id)
                        onShowToast(if (isFavorite) "Removed from Favorites" else "Added to Favorites")
                    }
                },
                modifier = Modifier.testTag("music_player_favorite_button")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove favorite" else "Favorite",
                    tint = if (isFavorite) PlayerAccentCoral else Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            IconButton(
                onClick = { showOptionsSheet = true },
                modifier = Modifier.testTag("music_player_more_button")
            ) {
                Box {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More options",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(PlayerAccentCoral)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Scrubbable Slim Progress Bar + 00:04 / 00:47 Timestamps
        SlimAudioSeekBar(
            positionMs = state.positionMs,
            durationMs = state.durationMs,
            onSeek = { controller.seekTo(it) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = NativeAudioPlayerController.formatDuration(state.positionMs),
                fontFamily = InterFontFamily,
                fontSize = 12.5.sp,
                color = Color(0xFF909AA6)
            )
            Text(
                text = NativeAudioPlayerController.formatDuration(state.durationMs),
                fontFamily = InterFontFamily,
                fontSize = 12.5.sp,
                color = Color(0xFF909AA6)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Primary 5-Control Transport Bar: EQ | Rewind | Play/Pause | FastForward | Queue
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { showEqualizerSheet = true },
                modifier = Modifier.testTag("music_player_eq_button")
            ) {
                EqualizerBadgeIcon(
                    enabled = state.equalizerEnabled,
                    tint = Color.White,
                    size = 26.dp
                )
            }

            IconButton(
                onClick = { controller.skipPrevious() },
                modifier = Modifier
                    .size(56.dp)
                    .testTag("music_player_prev_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FastRewind,
                    contentDescription = "Previous track",
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }

            IconButton(
                onClick = { controller.togglePlayPause() },
                modifier = Modifier
                    .size(64.dp)
                    .testTag("music_player_play_pause_button")
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(50.dp)
                )
            }

            IconButton(
                onClick = { controller.skipNext() },
                modifier = Modifier
                    .size(56.dp)
                    .testTag("music_player_next_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FastForward,
                    contentDescription = "Next track",
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }

            IconButton(
                onClick = { showQueueSheet = true },
                modifier = Modifier.testTag("music_player_queue_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = "Play queue",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }

    // Native Android Equalizer Bottom Sheet
    if (showEqualizerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showEqualizerSheet = false },
            containerColor = PlayerSheetBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Equalizer",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 19.sp,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = state.equalizerEnabled,
                        onCheckedChange = { controller.toggleEqualizer() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = PlayerAccentCoral
                        )
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                state.equalizerPresets.forEachIndexed { idx, presetName ->
                    val active = state.equalizerEnabled && idx == state.equalizerPresetIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) PlayerAccentCoral.copy(alpha = 0.22f) else Color.Transparent)
                            .clickable(role = Role.RadioButton) {
                                controller.selectEqualizerPreset(idx)
                                onShowToast("Equalizer: $presetName")
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = presetName,
                            fontFamily = InterFontFamily,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 15.5.sp,
                            color = if (active) Color.White else Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.weight(1f)
                        )
                        if (active) {
                            Text(
                                text = "ON",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = PlayerAccentCoral
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Up Next Queue Bottom Sheet
    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = PlayerSheetBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Playing Queue (${state.queue.size})",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { controller.toggleShuffle() }) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Toggle shuffle",
                            tint = if (state.shuffleEnabled) PlayerAccentCoral else Color.White.copy(alpha = 0.65f)
                        )
                    }
                    IconButton(onClick = { controller.cycleRepeatMode() }) {
                        Icon(
                            imageVector = if (state.repeatMode == MusicRepeatMode.ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            },
                            contentDescription = "Cycle repeat mode",
                            tint = if (state.repeatMode != MusicRepeatMode.OFF) {
                                PlayerAccentCoral
                            } else {
                                Color.White.copy(alpha = 0.65f)
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                ) {
                    itemsIndexed(state.queue, key = { idx, item -> "${item.id}_$idx" }) { idx, item ->
                        val active = idx == state.currentTrackIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    controller.playTrack(item, state.queue)
                                    showQueueSheet = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LibraryTrackArtBadge(artworkBytes = item.artworkBytes, size = 40.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontFamily = InterFontFamily,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 15.sp,
                                    color = if (active) PlayerAccentCoral else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artist,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    color = Color.White.copy(alpha = 0.62f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = NativeAudioPlayerController.formatDuration(item.durationMs),
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.62f)
                            )
                        }
                    }
                }
            }
        }
    }

    // Player Options Bottom Sheet (Speed, Sleep Timer, Repeat, Track Info)
    if (showOptionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOptionsSheet = false },
            containerColor = PlayerSheetBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Playback options",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Playback speed (${state.playbackSpeed}x)",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.72f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                        val selected = state.playbackSpeed == speed
                        Surface(
                            color = if (selected) PlayerAccentCoral else Color.White.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clickable {
                                    controller.setPlaybackSpeed(speed)
                                    onShowToast("Playback speed ${speed}x")
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${speed}x",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = if (state.sleepTimerRemainingSec != null) {
                        "Sleep timer (${state.sleepTimerRemainingSec!! / 60}m ${state.sleepTimerRemainingSec!! % 60}s left)"
                    } else {
                        "Sleep timer"
                    },
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.72f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(null to "Off", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (mins, label) ->
                        val active = (mins == null && state.sleepTimerRemainingSec == null)
                        Surface(
                            color = if (active) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clickable {
                                    controller.setSleepTimerMinutes(mins)
                                    onShowToast(if (mins == null) "Sleep timer off" else "Sleep timer set for $mins min")
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                track?.let { current ->
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "${current.rawFileName} · ${ToolsStorageRepository.formatBytesExact(current.sizeBytes)}",
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SlimAudioSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var barWidthPx by remember { mutableFloatStateOf(1f) }
    val safeDuration = durationMs.coerceAtLeast(1L)
    val fraction = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .height(28.dp)
            .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(safeDuration) {
                detectTapGestures { offset ->
                    val targetFraction = (offset.x / barWidthPx).coerceIn(0f, 1f)
                    onSeek((targetFraction * safeDuration).toLong())
                }
            }
            .pointerInput(safeDuration) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val targetFraction = (change.position.x / barWidthPx).coerceIn(0f, 1f)
                    onSeek((targetFraction * safeDuration).toLong())
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.5.dp)
        ) {
            val h = size.height
            drawRoundRect(
                color = Color.White.copy(alpha = 0.24f),
                topLeft = Offset.Zero,
                size = Size(size.width, h),
                cornerRadius = CornerRadius(h / 2f, h / 2f)
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset.Zero,
                size = Size(size.width * fraction, h),
                cornerRadius = CornerRadius(h / 2f, h / 2f)
            )
        }
    }
}

@Composable
private fun MetallicSilverMusicNote(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.16f
        val silverBrush = Brush.verticalGradient(
            listOf(Color(0xFFE5E7EB), Color(0xFFB8BDC4), Color(0xFF7D838B))
        )
        drawCircle(
            brush = silverBrush,
            radius = w * 0.23f,
            center = Offset(w * 0.44f, h * 0.68f),
            style = Stroke(width = stroke)
        )
        val stem = Path().apply {
            moveTo(w * 0.63f, h * 0.64f)
            lineTo(w * 0.63f, h * 0.20f)
            quadraticTo(w * 0.78f, h * 0.20f, w * 0.84f, h * 0.34f)
        }
        drawPath(
            path = stem,
            brush = silverBrush,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun CurvedShareArrowIcon(size: Dp, tint: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.09f
        val path = Path().apply {
            moveTo(w * 0.56f, h * 0.16f)
            lineTo(w * 0.90f, h * 0.46f)
            lineTo(w * 0.56f, h * 0.76f)
            lineTo(w * 0.56f, h * 0.58f)
            cubicTo(w * 0.34f, h * 0.58f, w * 0.20f, h * 0.68f, w * 0.12f, h * 0.84f)
            cubicTo(w * 0.16f, h * 0.54f, w * 0.30f, h * 0.36f, w * 0.56f, h * 0.34f)
            close()
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun EqualizerBadgeIcon(
    enabled: Boolean,
    tint: Color,
    size: Dp
) {
    Box(
        modifier = Modifier.size(size + 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val sw = w * 0.085f
            val alphaTint = if (enabled) tint else tint.copy(alpha = 0.55f)
            // Left slider line + knob
            drawLine(alphaTint, Offset(w * 0.18f, h * 0.14f), Offset(w * 0.18f, h * 0.86f), sw, StrokeCap.Round)
            drawCircle(alphaTint, w * 0.09f, Offset(w * 0.18f, h * 0.72f))
            // Middle slider line + knob
            drawLine(alphaTint, Offset(w * 0.50f, h * 0.14f), Offset(w * 0.50f, h * 0.52f), sw, StrokeCap.Round)
            drawCircle(alphaTint, w * 0.09f, Offset(w * 0.50f, h * 0.34f))
            // Right slider line + knob
            drawLine(alphaTint, Offset(w * 0.82f, h * 0.14f), Offset(w * 0.82f, h * 0.52f), sw, StrokeCap.Round)
            drawCircle(alphaTint, w * 0.09f, Offset(w * 0.82f, h * 0.24f))
        }
        if (enabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF072644))
                    .border(1.dp, tint, RoundedCornerShape(4.dp))
                    .padding(horizontal = 3.dp, vertical = 0.5.dp)
            ) {
                Text(
                    text = "ON",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.sp,
                    color = tint,
                    lineHeight = 8.sp
                )
            }
        }
    }
}
