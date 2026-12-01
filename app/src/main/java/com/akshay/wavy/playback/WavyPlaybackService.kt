package com.akshay.wavy.playback

import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.akshay.wavy.WavyApplication
import com.akshay.wavy.domain.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class WavyPlaybackService : MediaSessionService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var player: ExoPlayer
    private lateinit var stateStore: PlaybackStateStore
    private lateinit var appScope: CoroutineScope
    private var mediaSession: MediaSession? = null
    private var checkpointJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        stateStore = PlaybackStateStore(applicationContext)
        appScope = (application as WavyApplication).applicationScope
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        player.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                persistPlayback()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                mediaItem?.let(::recordHistory)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                checkpointJob?.cancel()
                if (isPlaying) checkpointJob = serviceScope.launch {
                    while (isActive) {
                        delay(5_000)
                        persistPlayback()
                    }
                } else persistPlayback()
            }
        })
        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    private fun persistPlayback() {
        if (!::player.isInitialized) return
        val state = PersistedPlayback(
            queue = (0 until player.mediaItemCount).mapNotNull { player.getMediaItemAt(it).toStoredMediaItem() },
            currentIndex = player.currentMediaItemIndex.coerceAtLeast(0),
            positionMs = player.currentPosition,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
        )
        appScope.launch {
            try { stateStore.save(state) } catch (error: Exception) {
                Log.e("WavyPlaybackService", "Could not persist playback state", error)
            }
        }
    }

    private fun recordHistory(item: MediaItem) {
        val uri = item.localConfiguration?.uri ?: return
        val id = item.mediaId.substringBefore(':').toLongOrNull() ?: return
        val meta = item.mediaMetadata
        val song = Song(
            id = id,
            title = meta.title?.toString().orEmpty().ifBlank { uri.lastPathSegment ?: "Unknown title" },
            artist = meta.artist?.toString().orEmpty().ifBlank { "Unknown artist" },
            album = meta.albumTitle?.toString().orEmpty().ifBlank { "Unknown album" },
            albumArtist = null,
            durationMs = 0,
            trackNumber = 0,
            albumId = 0,
            contentUri = uri.toString(),
            dateAddedSeconds = 0,
            mimeType = null,
            sizeBytes = 0,
            folderPath = "",
            artworkUri = meta.artworkUri?.toString(),
        )
        val repo = (application as WavyApplication).localMusicRepository
        appScope.launch {
            try { repo.recordPlay(song) } catch (error: Exception) {
                Log.e("WavyPlaybackService", "Could not store playback history", error)
            }
        }
    }

    override fun onTaskRemoved(rootIntent: android.content.Intent?) {
        if (!player.isPlaying) stopSelf()
    }

    override fun onDestroy() {
        checkpointJob?.cancel()
        mediaSession?.release()
        player.release()
        serviceScope.cancel()
        super.onDestroy()
    }
}
