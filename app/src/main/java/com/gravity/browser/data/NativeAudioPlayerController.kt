package com.gravity.browser.data

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Immutable
data class AudioTrackItem(
    val id: String,
    val uri: Uri,
    val title: String,
    val rawFileName: String,
    val artist: String = "Unknown",
    val album: String = "Unknown",
    val folderName: String = "Unknown",
    val mimeType: String = "audio/*",
    val sizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val lastModifiedMs: Long = 0L,
    val artworkBytes: ByteArray? = null,
    val isLocalFile: Boolean = false
)

enum class MusicRepeatMode {
    OFF,
    ALL,
    ONE
}

@Immutable
data class MusicPlayerUiState(
    val allTracks: List<AudioTrackItem> = emptyList(),
    val queue: List<AudioTrackItem> = emptyList(),
    val currentTrackIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isPreparing: Boolean = false,
    val isScanning: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: MusicRepeatMode = MusicRepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val equalizerEnabled: Boolean = true,
    val equalizerPresetIndex: Int = 0,
    val equalizerPresets: List<String> = listOf("Normal", "Bass Boost", "Pop", "Rock", "Jazz", "Vocal"),
    val sleepTimerRemainingSec: Int? = null,
    val favoriteIds: Set<String> = emptySet(),
    val recentlyPlayedIds: List<String> = emptyList(),
    val playlists: Map<String, List<String>> = emptyMap(),
    val hiddenTrackIds: Set<String> = emptySet(),
    val trashedTrackIds: Set<String> = emptySet(),
    val lockScreenPlaybackEnabled: Boolean = false,
    val playTogetherWithOtherApps: Boolean = false,
    val crossFadeEnabled: Boolean = false,
    val hasDismissedBatteryPrompt: Boolean = false,
    val errorMessage: String? = null
) {
    val currentTrack: AudioTrackItem?
        get() = queue.getOrNull(currentTrackIndex)

    val visibleTracks: List<AudioTrackItem>
        get() = allTracks.filter { it.id !in hiddenTrackIds && it.id !in trashedTrackIds }

    val hiddenTracks: List<AudioTrackItem>
        get() = allTracks.filter { it.id in hiddenTrackIds && it.id !in trashedTrackIds }

    val trashedTracks: List<AudioTrackItem>
        get() = allTracks.filter { it.id in trashedTrackIds }
}

/**
 * Native Android audio player engine backed by android.media.MediaPlayer,
 * AudioManager audio focus, MediaMetadataRetriever, and android.media.audiofx.Equalizer.
 * Uses Play-policy-compliant Storage Access Framework URIs + app-owned audio files.
 */
class NativeAudioPlayerController(
    private val context: Context,
    private val toolsRepo: ToolsStorageRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _uiState = MutableStateFlow(
        MusicPlayerUiState(
            favoriteIds = prefs.getStringSet(KEY_FAVORITES, emptySet()).orEmpty().toSet(),
            recentlyPlayedIds = loadOrderedList(KEY_RECENTLY_PLAYED),
            playlists = loadPlaylists(),
            hiddenTrackIds = prefs.getStringSet(KEY_HIDDEN_TRACKS, emptySet()).orEmpty().toSet(),
            trashedTrackIds = prefs.getStringSet(KEY_TRASHED_TRACKS, emptySet()).orEmpty().toSet(),
            lockScreenPlaybackEnabled = prefs.getBoolean(KEY_LOCK_SCREEN_PLAYBACK, false),
            playTogetherWithOtherApps = prefs.getBoolean(KEY_PLAY_TOGETHER, false),
            crossFadeEnabled = prefs.getBoolean(KEY_CROSS_FADE, false),
            hasDismissedBatteryPrompt = prefs.getBoolean(KEY_BATTERY_PROMPT_DISMISSED, false),
            equalizerEnabled = prefs.getBoolean(KEY_EQ_ENABLED, true),
            equalizerPresetIndex = prefs.getInt(KEY_EQ_PRESET, 0)
        )
    )
    val uiState: StateFlow<MusicPlayerUiState> = _uiState.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var positionTickerJob: Job? = null
    private var crossFadeJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (_uiState.value.playTogetherWithOtherApps) return@OnAudioFocusChangeListener
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                pause()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                runCatching { mediaPlayer?.setVolume(0.3f, 0.3f) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                runCatching { mediaPlayer?.setVolume(1.0f, 1.0f) }
            }
        }
    }

    fun refreshLibrary() {
        scope.launch {
            _uiState.update { it.copy(isScanning = true, errorMessage = null) }
            val tracks = scanAllAudioTracks()
            _uiState.update { state ->
                val updatedQueue = if (state.queue.isEmpty()) {
                    tracks
                } else {
                    val byId = tracks.associateBy { it.id }
                    state.queue.mapNotNull { old -> byId[old.id] ?: old }
                }
                val currentId = state.currentTrack?.id
                val newIdx = if (currentId != null) {
                    updatedQueue.indexOfFirst { it.id == currentId }
                } else {
                    state.currentTrackIndex
                }
                state.copy(
                    allTracks = tracks,
                    queue = updatedQueue,
                    currentTrackIndex = newIdx,
                    isScanning = false
                )
            }
        }
    }

    fun addMusicFolder(treeUri: Uri) {
        persistReadWritePermission(treeUri)
        val existing = prefs.getStringSet(KEY_MUSIC_FOLDER_URIS, emptySet()).orEmpty().toMutableSet()
        existing.add(treeUri.toString())
        prefs.edit().putStringSet(KEY_MUSIC_FOLDER_URIS, existing).apply()
        refreshLibrary()
    }

    fun importAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val existing = prefs.getStringSet(KEY_IMPORTED_AUDIO_URIS, emptySet()).orEmpty().toMutableSet()
        for (uri in uris) {
            persistReadWritePermission(uri)
            existing.add(uri.toString())
        }
        prefs.edit().putStringSet(KEY_IMPORTED_AUDIO_URIS, existing).apply()
        refreshLibrary()
    }

    fun dismissBatteryPrompt() {
        prefs.edit().putBoolean(KEY_BATTERY_PROMPT_DISMISSED, true).apply()
        _uiState.update { it.copy(hasDismissedBatteryPrompt = true) }
    }

    fun playTrack(track: AudioTrackItem, customQueue: List<AudioTrackItem>? = null) {
        val targetQueue = (customQueue ?: _uiState.value.allTracks).ifEmpty { listOf(track) }
        val index = targetQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        startPlaybackAt(targetQueue, index)
    }

    fun shuffleAll(sourceTracks: List<AudioTrackItem> = _uiState.value.allTracks) {
        if (sourceTracks.isEmpty()) return
        val shuffled = sourceTracks.shuffled()
        _uiState.update { it.copy(shuffleEnabled = true) }
        startPlaybackAt(shuffled, 0)
    }

    private fun startPlaybackAt(queue: List<AudioTrackItem>, index: Int) {
        val track = queue.getOrNull(index) ?: return
        stopInternalPlayer()
        requestAudioFocus()
        recordRecentlyPlayed(track.id)

        _uiState.update {
            it.copy(
                queue = queue,
                currentTrackIndex = index,
                isPlaying = false,
                isPreparing = true,
                positionMs = 0L,
                durationMs = track.durationMs,
                errorMessage = null
            )
        }

        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, track.uri)
                setOnPreparedListener { mp ->
                    val actualDuration = mp.duration.toLong().coerceAtLeast(track.durationMs)
                    applyPlaybackSpeedToPlayer(mp, _uiState.value.playbackSpeed)
                    attachEqualizer(mp.audioSessionId)
                    if (_uiState.value.crossFadeEnabled) {
                        runCatching { mp.setVolume(0.15f, 0.15f) }
                        mp.start()
                        crossFadeJob?.cancel()
                        crossFadeJob = scope.launch {
                            val steps = 12
                            for (s in 1..steps) {
                                val vol = 0.15f + (0.85f * s / steps)
                                runCatching { mp.setVolume(vol, vol) }
                                delay(65L)
                            }
                        }
                    } else {
                        runCatching { mp.setVolume(1.0f, 1.0f) }
                        mp.start()
                    }
                    _uiState.update { state ->
                        val updatedTracks = state.allTracks.map { item ->
                            if (item.id == track.id && item.durationMs <= 0L) item.copy(durationMs = actualDuration) else item
                        }
                        val updatedQueue = state.queue.map { item ->
                            if (item.id == track.id && item.durationMs <= 0L) item.copy(durationMs = actualDuration) else item
                        }
                        state.copy(
                            allTracks = updatedTracks,
                            queue = updatedQueue,
                            isPlaying = true,
                            isPreparing = false,
                            durationMs = actualDuration,
                            positionMs = 0L
                        )
                    }
                    startPositionTicker()
                }
                setOnCompletionListener {
                    handleTrackCompleted()
                }
                setOnErrorListener { _, _, _ ->
                    _uiState.update {
                        it.copy(
                            isPlaying = false,
                            isPreparing = false,
                            errorMessage = "Unable to play ${track.title}"
                        )
                    }
                    stopPositionTicker()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        }.onFailure {
            _uiState.update {
                it.copy(
                    isPlaying = false,
                    isPreparing = false,
                    errorMessage = "Could not open audio file"
                )
            }
        }
    }

    fun togglePlayPause() {
        val state = _uiState.value
        val mp = mediaPlayer
        if (mp == null) {
            val track = state.currentTrack ?: state.allTracks.firstOrNull() ?: return
            playTrack(track)
            return
        }
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                stopPositionTicker()
                _uiState.update { it.copy(isPlaying = false) }
            } else {
                requestAudioFocus()
                mp.start()
                startPositionTicker()
                _uiState.update { it.copy(isPlaying = true) }
            }
        }
    }

    fun pause() {
        runCatching {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        }
        stopPositionTicker()
        _uiState.update { it.copy(isPlaying = false) }
    }

    fun stopAndClear() {
        crossFadeJob?.cancel()
        stopInternalPlayer()
        abandonAudioFocus()
        _uiState.update {
            it.copy(
                currentTrackIndex = -1,
                isPlaying = false,
                isPreparing = false,
                positionMs = 0L,
                durationMs = 0L
            )
        }
    }

    fun playNext(tracks: List<AudioTrackItem>) {
        if (tracks.isEmpty()) return
        _uiState.update { state ->
            val currentIdx = state.currentTrackIndex
            if (currentIdx < 0 || state.queue.isEmpty()) {
                state.copy(queue = tracks)
            } else {
                val mutable = state.queue.toMutableList()
                val insertAt = (currentIdx + 1).coerceAtMost(mutable.size)
                val toInsertIds = tracks.map { it.id }.toSet()
                // Remove duplicates that appear after currentIdx
                for (i in mutable.lastIndex downTo insertAt) {
                    if (mutable[i].id in toInsertIds) {
                        mutable.removeAt(i)
                    }
                }
                mutable.addAll(insertAt.coerceAtMost(mutable.size), tracks)
                state.copy(queue = mutable)
            }
        }
    }

    fun hideTracks(trackIds: Set<String>) {
        if (trackIds.isEmpty()) return
        val updated = _uiState.value.hiddenTrackIds + trackIds
        prefs.edit().putStringSet(KEY_HIDDEN_TRACKS, updated).apply()
        if (_uiState.value.currentTrack?.id in trackIds) {
            stopAndClear()
        }
        _uiState.update { it.copy(hiddenTrackIds = updated) }
    }

    fun unhideTrack(trackId: String) {
        val updated = _uiState.value.hiddenTrackIds - trackId
        prefs.edit().putStringSet(KEY_HIDDEN_TRACKS, updated).apply()
        _uiState.update { it.copy(hiddenTrackIds = updated) }
    }

    fun unhideAllTracks() {
        prefs.edit().putStringSet(KEY_HIDDEN_TRACKS, emptySet()).apply()
        _uiState.update { it.copy(hiddenTrackIds = emptySet()) }
    }

    fun moveToTrash(trackIds: Set<String>) {
        if (trackIds.isEmpty()) return
        val updated = _uiState.value.trashedTrackIds + trackIds
        prefs.edit().putStringSet(KEY_TRASHED_TRACKS, updated).apply()
        if (_uiState.value.currentTrack?.id in trackIds) {
            stopAndClear()
        }
        _uiState.update { it.copy(trashedTrackIds = updated) }
    }

    fun restoreFromTrash(trackId: String) {
        val updated = _uiState.value.trashedTrackIds - trackId
        prefs.edit().putStringSet(KEY_TRASHED_TRACKS, updated).apply()
        _uiState.update { it.copy(trashedTrackIds = updated) }
    }

    fun restoreAllTrash() {
        prefs.edit().putStringSet(KEY_TRASHED_TRACKS, emptySet()).apply()
        _uiState.update { it.copy(trashedTrackIds = emptySet()) }
    }

    fun setLockScreenPlayback(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOCK_SCREEN_PLAYBACK, enabled).apply()
        _uiState.update { it.copy(lockScreenPlaybackEnabled = enabled) }
    }

    fun setPlayTogetherWithOtherApps(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PLAY_TOGETHER, enabled).apply()
        _uiState.update { it.copy(playTogetherWithOtherApps = enabled) }
    }

    fun setCrossFadeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CROSS_FADE, enabled).apply()
        _uiState.update { it.copy(crossFadeEnabled = enabled) }
    }

    suspend fun renameTrackTitle(track: AudioTrackItem, newTitle: String): Boolean {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return false
        prefs.edit().putString("custom_title_${track.id}", clean).apply()
        val ext = track.rawFileName.substringAfterLast('.', "")
        val newFileName = if (ext.isNotEmpty() && !clean.endsWith(".$ext", ignoreCase = true)) {
            "$clean.$ext"
        } else {
            clean
        }
        toolsRepo.renameFile(track.uri, track.isLocalFile, newFileName)
        _uiState.update { state ->
            state.copy(
                allTracks = state.allTracks.map { if (it.id == track.id) it.copy(title = clean, rawFileName = newFileName) else it },
                queue = state.queue.map { if (it.id == track.id) it.copy(title = clean, rawFileName = newFileName) else it }
            )
        }
        return true
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        val clamped = positionMs.coerceIn(0L, _uiState.value.durationMs.coerceAtLeast(0L))
        runCatching {
            mp.seekTo(clamped.toInt())
            _uiState.update { it.copy(positionMs = clamped) }
        }
    }

    fun skipNext() {
        val state = _uiState.value
        if (state.queue.isEmpty()) return
        val nextIndex = if (state.shuffleEnabled && state.queue.size > 1) {
            val candidates = state.queue.indices.filter { it != state.currentTrackIndex }
            candidates.random()
        } else {
            (state.currentTrackIndex + 1) % state.queue.size
        }
        startPlaybackAt(state.queue, nextIndex)
    }

    fun skipPrevious() {
        val state = _uiState.value
        if (state.queue.isEmpty()) return
        if (state.positionMs > 3_000L) {
            seekTo(0L)
            return
        }
        val prevIndex = if (state.currentTrackIndex <= 0) {
            state.queue.lastIndex
        } else {
            state.currentTrackIndex - 1
        }
        startPlaybackAt(state.queue, prevIndex)
    }

    fun toggleShuffle() {
        _uiState.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _uiState.update { state ->
            val next = when (state.repeatMode) {
                MusicRepeatMode.OFF -> MusicRepeatMode.ALL
                MusicRepeatMode.ALL -> MusicRepeatMode.ONE
                MusicRepeatMode.ONE -> MusicRepeatMode.OFF
            }
            state.copy(repeatMode = next)
        }
    }

    fun toggleFavorite(trackId: String) {
        val updated = _uiState.value.favoriteIds.toMutableSet()
        if (!updated.add(trackId)) {
            updated.remove(trackId)
        }
        prefs.edit().putStringSet(KEY_FAVORITES, updated).apply()
        _uiState.update { it.copy(favoriteIds = updated.toSet()) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _uiState.update { it.copy(playbackSpeed = clamped) }
        mediaPlayer?.let { applyPlaybackSpeedToPlayer(it, clamped) }
    }

    fun toggleEqualizer() {
        val nextEnabled = !_uiState.value.equalizerEnabled
        prefs.edit().putBoolean(KEY_EQ_ENABLED, nextEnabled).apply()
        _uiState.update { it.copy(equalizerEnabled = nextEnabled) }
        runCatching { equalizer?.enabled = nextEnabled }
    }

    fun selectEqualizerPreset(index: Int) {
        prefs.edit().putInt(KEY_EQ_PRESET, index).apply()
        _uiState.update { it.copy(equalizerPresetIndex = index, equalizerEnabled = true) }
        prefs.edit().putBoolean(KEY_EQ_ENABLED, true).apply()
        runCatching {
            val eq = equalizer ?: return@runCatching
            eq.enabled = true
            val count = eq.numberOfPresets.toInt()
            if (index in 0 until count) {
                eq.usePreset(index.toShort())
            }
        }
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _uiState.update { it.copy(sleepTimerRemainingSec = null) }
            return
        }
        var remainingSec = minutes * 60
        _uiState.update { it.copy(sleepTimerRemainingSec = remainingSec) }
        sleepTimerJob = scope.launch {
            while (remainingSec > 0 && isActive) {
                delay(1_000L)
                remainingSec--
                _uiState.update { it.copy(sleepTimerRemainingSec = remainingSec) }
            }
            if (remainingSec <= 0) {
                pause()
                _uiState.update { it.copy(sleepTimerRemainingSec = null) }
            }
        }
    }

    fun createPlaylist(name: String): Boolean {
        val clean = name.trim()
        if (clean.isEmpty()) return false
        val current = _uiState.value.playlists.toMutableMap()
        if (current.containsKey(clean)) return false
        current[clean] = emptyList()
        savePlaylists(current)
        _uiState.update { it.copy(playlists = current.toMap()) }
        return true
    }

    fun addTrackToPlaylist(playlistName: String, trackId: String) {
        val current = _uiState.value.playlists.toMutableMap()
        val existing = current[playlistName].orEmpty().toMutableList()
        if (trackId !in existing) {
            existing.add(trackId)
        }
        current[playlistName] = existing
        savePlaylists(current)
        _uiState.update { it.copy(playlists = current.toMap()) }
    }

    suspend fun deleteTrack(track: AudioTrackItem): Boolean {
        if (_uiState.value.currentTrack?.id == track.id) {
            stopInternalPlayer()
            _uiState.update {
                it.copy(isPlaying = false, positionMs = 0L, currentTrackIndex = -1)
            }
        }
        val deleted = withContext(Dispatchers.IO) {
            runCatching {
                if (track.isLocalFile) {
                    val path = track.uri.path
                    if (path != null) File(path).delete() else false
                } else {
                    DocumentsContract.deleteDocument(context.contentResolver, track.uri)
                }
            }.getOrDefault(false)
        }
        // Also remove from imported URIs if present
        val imported = prefs.getStringSet(KEY_IMPORTED_AUDIO_URIS, emptySet()).orEmpty().toMutableSet()
        if (imported.remove(track.uri.toString())) {
            prefs.edit().putStringSet(KEY_IMPORTED_AUDIO_URIS, imported).apply()
        }
        val trashed = _uiState.value.trashedTrackIds - track.id
        prefs.edit().putStringSet(KEY_TRASHED_TRACKS, trashed).apply()
        _uiState.update { it.copy(trashedTrackIds = trashed) }
        refreshLibrary()
        return deleted
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun release() {
        sleepTimerJob?.cancel()
        stopInternalPlayer()
        abandonAudioFocus()
        scope.cancel()
    }

    private fun handleTrackCompleted() {
        val state = _uiState.value
        when (state.repeatMode) {
            MusicRepeatMode.ONE -> {
                seekTo(0L)
                runCatching { mediaPlayer?.start() }
            }
            MusicRepeatMode.ALL -> {
                skipNext()
            }
            MusicRepeatMode.OFF -> {
                if (state.currentTrackIndex + 1 < state.queue.size) {
                    startPlaybackAt(state.queue, state.currentTrackIndex + 1)
                } else {
                    stopPositionTicker()
                    _uiState.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                }
            }
        }
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null) {
                    val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                    if (playing) {
                        val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(_uiState.value.positionMs)
                        val dur = runCatching { mp.duration.toLong() }.getOrDefault(_uiState.value.durationMs)
                        _uiState.update {
                            it.copy(
                                positionMs = pos.coerceAtLeast(0L),
                                durationMs = dur.coerceAtLeast(it.durationMs)
                            )
                        }
                    }
                }
                delay(250L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private fun stopInternalPlayer() {
        crossFadeJob?.cancel()
        crossFadeJob = null
        stopPositionTicker()
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.reset() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }

    private fun attachEqualizer(audioSessionId: Int) {
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching {
            val eq = Equalizer(0, audioSessionId)
            val devicePresets = (0 until eq.numberOfPresets.toInt()).map { idx ->
                eq.getPresetName(idx.toShort()).ifBlank { "Preset ${idx + 1}" }
            }
            val presetList = if (devicePresets.isNotEmpty()) devicePresets else _uiState.value.equalizerPresets
            val savedPreset = _uiState.value.equalizerPresetIndex.coerceIn(0, (presetList.size - 1).coerceAtLeast(0))
            eq.enabled = _uiState.value.equalizerEnabled
            if (devicePresets.isNotEmpty() && savedPreset in devicePresets.indices) {
                eq.usePreset(savedPreset.toShort())
            }
            equalizer = eq
            _uiState.update {
                it.copy(
                    equalizerPresets = presetList,
                    equalizerPresetIndex = savedPreset
                )
            }
        }
    }

    private fun applyPlaybackSpeedToPlayer(mp: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val params = mp.playbackParams ?: PlaybackParams()
                params.speed = speed
                mp.playbackParams = params
            }
        }
    }

    private fun requestAudioFocus() {
        if (_uiState.value.playTogetherWithOtherApps) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            audioFocusRequest = req
            runCatching { audioManager.requestAudioFocus(req) }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                audioManager.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
        }
    }

    private fun abandonAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { runCatching { audioManager.abandonAudioFocusRequest(it) } }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            runCatching { audioManager.abandonAudioFocus(focusChangeListener) }
        }
    }

    private fun persistReadWritePermission(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }.onFailure {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
    }

    private suspend fun scanAllAudioTracks(): List<AudioTrackItem> = withContext(Dispatchers.IO) {
        val audioExts = setOf("mp3", "m4a", "aac", "wav", "ogg", "opus", "flac", "amr", "wma")
        val rawFiles = mutableListOf<ScannedWhatsAppFile>()

        // 1. Connected Music SAF folders
        val folderUris = buildSet {
            addAll(prefs.getStringSet(KEY_MUSIC_FOLDER_URIS, emptySet()).orEmpty())
            toolsRepo.getWhatsAppFolderUri()?.let { add(it) }
            toolsRepo.getLargeFilesFolderUri()?.let { add(it) }
        }
        for (uriStr in folderUris) {
            rawFiles.addAll(scanTreeForAudio(Uri.parse(uriStr), audioExts))
        }

        // 2. Local app-owned audio files (Music, Downloads, Documents, Saved statuses)
        val localDirs = listOfNotNull(
            context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) to "Music",
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) to "Downloads",
            context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) to "Documents",
            File(context.filesDir, "saved_statuses") to "Saved statuses"
        )
        for ((dir, label) in localDirs) {
            if (dir == null || !dir.exists()) continue
            dir.walkTopDown().filter { it.isFile && !it.name.startsWith(".") }.forEach { file ->
                val ext = file.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                if (ext in audioExts) {
                    rawFiles.add(
                        ScannedWhatsAppFile(
                            id = "local_audio_${file.absolutePath}",
                            uri = Uri.fromFile(file),
                            name = file.name,
                            relativePath = label,
                            mimeType = "audio/$ext",
                            sizeBytes = file.length(),
                            lastModifiedMs = file.lastModified(),
                            category = ToolsFileCategory.AUDIO,
                            isLocalFile = true
                        )
                    )
                }
            }
        }

        // 3. Individually imported audio document URIs via SAF OpenMultipleDocuments
        val importedUris = prefs.getStringSet(KEY_IMPORTED_AUDIO_URIS, emptySet()).orEmpty()
        for (uriStr in importedUris) {
            val uri = Uri.parse(uriStr)
            querySingleDocumentAudio(uri)?.let { rawFiles.add(it) }
        }

        val deduped = rawFiles.distinctBy { it.uri.toString() }
        deduped.map { file ->
            extractAudioTrackMetadata(file)
        }.sortedByDescending { it.lastModifiedMs }
    }

    private fun scanTreeForAudio(treeUri: Uri, audioExts: Set<String>): List<ScannedWhatsAppFile> {
        val out = mutableListOf<ScannedWhatsAppFile>()
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return out
        val queue = ArrayDeque<Pair<String, String>>()
        queue.add(rootDocId to "")

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        var visitedDirs = 0
        while (queue.isNotEmpty() && visitedDirs < 120 && out.size < 1500) {
            val (dirId, relPath) = queue.removeFirst()
            visitedDirs++
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, dirId)
            runCatching {
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                    while (cursor.moveToNext() && out.size < 1500) {
                        val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                        val name = (if (nameIdx >= 0) cursor.getString(nameIdx) else null) ?: continue
                        val mime = (if (mimeIdx >= 0) cursor.getString(mimeIdx) else null) ?: ""
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (!name.startsWith(".")) {
                                queue.add(docId to if (relPath.isEmpty()) name else "$relPath/$name")
                            }
                            continue
                        }
                        if (name.startsWith(".")) continue
                        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                        if (!mime.startsWith("audio/") && ext !in audioExts) continue

                        val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                        val modified = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        out.add(
                            ScannedWhatsAppFile(
                                id = docId,
                                uri = docUri,
                                name = name,
                                relativePath = relPath.ifBlank { "Music" },
                                mimeType = mime.ifBlank { "audio/$ext" },
                                sizeBytes = size,
                                lastModifiedMs = modified,
                                category = ToolsFileCategory.AUDIO,
                                isLocalFile = false
                            )
                        )
                    }
                }
            }
        }
        return out
    }

    private fun querySingleDocumentAudio(uri: Uri): ScannedWhatsAppFile? {
        return runCatching {
            val projection = arrayOf(
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                val name = (if (nameIdx >= 0) cursor.getString(nameIdx) else null) ?: "Audio file"
                val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                val mime = context.contentResolver.getType(uri) ?: "audio/*"
                ScannedWhatsAppFile(
                    id = "doc_${uri}",
                    uri = uri,
                    name = name,
                    relativePath = "Imported",
                    mimeType = mime,
                    sizeBytes = size,
                    lastModifiedMs = System.currentTimeMillis(),
                    category = ToolsFileCategory.AUDIO,
                    isLocalFile = false
                )
            }
        }.getOrNull()
    }

    private fun extractAudioTrackMetadata(file: ScannedWhatsAppFile): AudioTrackItem {
        val baseName = file.name.substringBeforeLast('.').ifBlank { file.name }
        val folderName = file.relativePath.substringAfterLast('/').ifBlank { "Unknown" }
        var title = baseName
        var artist = "Unknown"
        var album = "Unknown"
        var durationMs = 0L
        var artwork: ByteArray? = null

        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, file.uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.trim()?.takeIf { it.isNotEmpty() }?.let { title = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.trim()?.takeIf { it.isNotEmpty() }?.let { artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.trim()?.takeIf { it.isNotEmpty() }?.let { album = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.let { durationMs = it.coerceAtLeast(0L) }
            artwork = retriever.embeddedPicture
        }
        runCatching { retriever.release() }

        val customTitle = prefs.getString("custom_title_${file.id}", null)
        val resolvedTitle = customTitle?.takeIf { it.isNotBlank() } ?: title

        return AudioTrackItem(
            id = file.id,
            uri = file.uri,
            title = resolvedTitle,
            rawFileName = file.name,
            artist = artist,
            album = album,
            folderName = folderName,
            mimeType = file.mimeType,
            sizeBytes = file.sizeBytes,
            durationMs = durationMs,
            lastModifiedMs = file.lastModifiedMs,
            artworkBytes = artwork,
            isLocalFile = file.isLocalFile
        )
    }

    private fun recordRecentlyPlayed(trackId: String) {
        val updated = _uiState.value.recentlyPlayedIds.toMutableList()
        updated.remove(trackId)
        updated.add(0, trackId)
        val trimmed = updated.take(30)
        prefs.edit().putString(KEY_RECENTLY_PLAYED, trimmed.joinToString("\n")).apply()
        _uiState.update { it.copy(recentlyPlayedIds = trimmed) }
    }

    private fun loadOrderedList(key: String): List<String> {
        val raw = prefs.getString(key, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split("\n").filter { it.isNotBlank() }
    }

    private fun loadPlaylists(): Map<String, List<String>> {
        val names = prefs.getStringSet(KEY_PLAYLIST_NAMES, emptySet()).orEmpty()
        return names.associateWith { name ->
            loadOrderedList("playlist_tracks_$name")
        }
    }

    private fun savePlaylists(map: Map<String, List<String>>) {
        val editor = prefs.edit()
        editor.putStringSet(KEY_PLAYLIST_NAMES, map.keys)
        for ((name, ids) in map) {
            editor.putString("playlist_tracks_$name", ids.joinToString("\n"))
        }
        editor.apply()
    }

    companion object {
        private const val PREFS_NAME = "gravity_music_player_prefs"
        private const val KEY_FAVORITES = "favorite_track_ids"
        private const val KEY_RECENTLY_PLAYED = "recently_played_ids"
        private const val KEY_PLAYLIST_NAMES = "playlist_names"
        private const val KEY_MUSIC_FOLDER_URIS = "music_folder_uris"
        private const val KEY_IMPORTED_AUDIO_URIS = "imported_audio_uris"
        private const val KEY_BATTERY_PROMPT_DISMISSED = "battery_prompt_dismissed"
        private const val KEY_EQ_ENABLED = "eq_enabled"
        private const val KEY_EQ_PRESET = "eq_preset_index"
        private const val KEY_HIDDEN_TRACKS = "hidden_track_ids"
        private const val KEY_TRASHED_TRACKS = "trashed_track_ids"
        private const val KEY_LOCK_SCREEN_PLAYBACK = "lock_screen_playback"
        private const val KEY_PLAY_TOGETHER = "play_together_other_apps"
        private const val KEY_CROSS_FADE = "cross_fade_enabled"

        fun formatDuration(durationMs: Long): String {
            val totalSeconds = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }

        fun suggestedMusicInitialUri(): Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Uri.parse("content://com.android.externalstorage.documents/document/primary%3AMusic")
        } else {
            null
        }
    }
}
