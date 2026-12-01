package com.akshay.wavy.playback

import android.content.ComponentName
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.akshay.wavy.data.LocalMusicRepository
import com.akshay.wavy.domain.Song
import com.akshay.wavy.domain.WavyPreferences
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class QueueEntry(val mediaId: String, val title: String, val artist: String, val album: String, val artworkUri: String?)

data class PlaybackUiState(
    val connected: Boolean = false,
    val current: QueueEntry? = null,
    val queue: List<QueueEntry> = emptyList(),
    val currentIndex: Int = -1,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val isPlaying: Boolean = false,
    val isReady: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val error: String? = null,
    val sleepTimerRemainingSeconds: Int? = null,
)

class PlaybackViewModel(
    context: Context,
    private val local: LocalMusicRepository,
    private val stateStore: PlaybackStateStore,
) : ViewModel() {
    private val appContext = context.applicationContext
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var restored = false
    private var pendingRestore: Pair<List<Song>, WavyPreferences>? = null
    private val _state = kotlinx.coroutines.flow.MutableStateFlow(PlaybackUiState())
    val state = _state
    private val _events = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = publish()
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            progressJob?.cancel()
            if (isPlaying) progressJob = viewModelScope.launch {
                while (true) {
                    publish()
                    delay(500)
                }
            }
            publish()
        }
        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            _state.value = _state.value.copy(error = "This audio file could not be played. It may be damaged or unsupported.")
            viewModelScope.launch { _events.emit("Could not play this audio file.") }
        }
    }

    private val connectionFuture: ListenableFuture<MediaController> = MediaController.Builder(
        appContext,
        SessionToken(appContext, ComponentName(appContext, WavyPlaybackService::class.java)),
    ).buildAsync()

    init {
        connectionFuture.addListener({
            runCatching { connectionFuture.get() }
                .onSuccess { player ->
                    controller = player
                    player.addListener(listener)
                    publish()
                    pendingRestore?.let { (songs, preferences) -> restoreWhenReady(songs, preferences) }
                }
                .onFailure { _events.tryEmit("WAVY could not connect to its playback service.") }
        }, appContext.mainExecutor)
    }

    fun restoreWhenReady(songs: List<Song>, preferences: WavyPreferences) {
        if (restored || songs.isEmpty()) return
        if (controller == null) {
            pendingRestore = songs to preferences
            return
        }
        pendingRestore = null
        restored = true
        viewModelScope.launch {
            val saved = try {
                withContext(Dispatchers.IO) { stateStore.load() }
            } catch (error: Exception) {
                _events.emit("WAVY could not restore the saved queue.")
                return@launch
            }
            if (saved.queue.isEmpty()) return@launch
            val mapped = saved.queue.mapNotNull { item ->
                val savedSongId = item.mediaId.substringBefore(':').toLongOrNull()
                songs.firstOrNull { it.id == savedSongId || it.contentUri == item.uri }?.let { song -> song to item.mediaId }
            }
            if (mapped.isEmpty()) {
                _events.emit("The saved queue is no longer available on this device.")
                return@launch
            }
            val selectedId = saved.queue.getOrNull(saved.currentIndex)?.mediaId
            val selectedIndex = mapped.indexOfFirst { it.second == selectedId }.coerceAtLeast(0)
            val mediaItems = mapped.map { (song, mediaId) -> song.toMediaItem(mediaId) }
            val player = controller ?: return@launch
            player.setMediaItems(mediaItems, selectedIndex, saved.positionMs.coerceAtMost(mapped[selectedIndex].first.durationMs))
            player.shuffleModeEnabled = preferences.rememberShuffle && saved.shuffleEnabled
            player.repeatMode = saved.repeatMode.coerceIn(Player.REPEAT_MODE_OFF, Player.REPEAT_MODE_ALL)
            player.prepare()
            if (preferences.resumeLastPosition) player.play()
            publish()
        }
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0) {
        val player = controller ?: return
        if (songs.isEmpty()) return
        val index = startIndex.coerceIn(songs.indices)
        player.setMediaItems(songs.map(Song::toMediaItem), index, 0L)
        player.prepare()
        player.play()
    }

    fun playSong(song: Song) = playSongs(listOf(song))
    fun play() { controller?.play() }
    fun pause() { controller?.pause() }
    fun togglePlayPause() { controller?.let { if (it.isPlaying) it.pause() else it.play() } }
    fun stop() { controller?.stop() }
    fun next() { controller?.seekToNextMediaItem() }
    fun previous() { controller?.seekToPreviousMediaItem() }
    fun seek(positionMs: Long) { controller?.seekTo(positionMs.coerceAtLeast(0L)) }
    fun toggleShuffle() { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } }
    fun cycleRepeat() {
        controller?.let { it.repeatMode = cycleRepeatMode(it.repeatMode) }
    }
    fun addToQueue(song: Song) { controller?.addMediaItem(song.toMediaItem()) }
    fun playNext(song: Song) {
        val player = controller ?: return
        val insertion = if (player.currentMediaItemIndex < 0) 0 else player.currentMediaItemIndex + 1
        player.addMediaItem(insertion.coerceAtMost(player.mediaItemCount), song.toMediaItem())
    }
    fun removeFromQueue(index: Int) {
        controller?.let { if (index in 0 until it.mediaItemCount) it.removeMediaItem(index) }
    }
    fun moveQueueItem(from: Int, to: Int) {
        controller?.let { if (from in 0 until it.mediaItemCount && to in 0 until it.mediaItemCount) it.moveMediaItem(from, to) }
    }
    fun playQueueItem(index: Int) { controller?.let { if (index in 0 until it.mediaItemCount) it.seekToDefaultPosition(index) } }
    fun clearQueue() { controller?.clearMediaItems() }

    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _state.value = _state.value.copy(sleepTimerRemainingSeconds = null)
            return
        }
        sleepTimerJob = viewModelScope.launch {
            var remaining = minutes * 60
            while (remaining > 0) {
                _state.value = _state.value.copy(sleepTimerRemainingSeconds = remaining)
                delay(1_000)
                remaining--
            }
            controller?.pause()
            _state.value = _state.value.copy(sleepTimerRemainingSeconds = null)
            _events.emit("Sleep timer paused playback.")
        }
    }

    private fun publish() {
        val player = controller ?: return
        val items = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).toQueueEntry() }
        _state.value = PlaybackUiState(
            connected = true,
            current = player.currentMediaItem?.toQueueEntry(),
            queue = items,
            currentIndex = player.currentMediaItemIndex,
            positionMs = player.currentPosition.coerceAtLeast(0),
            durationMs = player.duration.takeIf { it > 0 } ?: 0,
            isPlaying = player.isPlaying,
            isReady = player.playbackState == Player.STATE_READY,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            error = _state.value.error,
            sleepTimerRemainingSeconds = _state.value.sleepTimerRemainingSeconds,
        )
    }

    override fun onCleared() {
        progressJob?.cancel()
        sleepTimerJob?.cancel()
        controller?.removeListener(listener)
        MediaController.releaseFuture(connectionFuture)
        super.onCleared()
    }

    class Factory(context: Context, private val local: LocalMusicRepository) : ViewModelProvider.Factory {
        private val appContext = context.applicationContext
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(PlaybackViewModel::class.java))
            return PlaybackViewModel(appContext, local, PlaybackStateStore(appContext)) as T
        }
    }
}

fun cycleRepeatMode(mode: Int): Int = when (mode) {
    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
    Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
    else -> Player.REPEAT_MODE_OFF
}

private fun Song.toMediaItem(mediaId: String = "${id}:${UUID.randomUUID()}"): MediaItem = MediaItem.Builder()
    .setMediaId(mediaId)
    .setUri(contentUri)
    .setMediaMetadata(
        MediaMetadata.Builder().setTitle(title).setArtist(artist).setAlbumTitle(album)
            .setArtworkUri(artworkUri?.let(android.net.Uri::parse)).build(),
    )
    .build()

private fun MediaItem.toQueueEntry(): QueueEntry = QueueEntry(
    mediaId = mediaId,
    title = mediaMetadata.title?.toString().orEmpty().ifBlank { "Unknown title" },
    artist = mediaMetadata.artist?.toString().orEmpty().ifBlank { "Unknown artist" },
    album = mediaMetadata.albumTitle?.toString().orEmpty().ifBlank { "Unknown album" },
    artworkUri = mediaMetadata.artworkUri?.toString(),
)
