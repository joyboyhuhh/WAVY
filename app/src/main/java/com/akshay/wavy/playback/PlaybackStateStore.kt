package com.akshay.wavy.playback

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.akshay.wavy.domain.Song
import java.util.Base64
import kotlinx.coroutines.flow.first

internal val Context.playbackDataStore by preferencesDataStore(name = "wavy_playback")

data class StoredMediaItem(
    val mediaId: String,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUri: String?,
) {
    fun toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(mediaId)
        .setUri(uri)
        .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(artist)
            .setAlbumTitle(album).setArtworkUri(artworkUri?.let(android.net.Uri::parse)).build())
        .build()
}

data class PersistedPlayback(
    val queue: List<StoredMediaItem> = emptyList(),
    val currentIndex: Int = 0,
    val positionMs: Long = 0,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = androidx.media3.common.Player.REPEAT_MODE_OFF,
)

class PlaybackStateStore(private val context: Context) {
    suspend fun load(): PersistedPlayback {
        val prefs = context.playbackDataStore.data.first()
        return PersistedPlayback(
            queue = decodeQueue(prefs[Keys.queue].orEmpty()),
            currentIndex = prefs[Keys.index] ?: 0,
            positionMs = prefs[Keys.position] ?: 0L,
            shuffleEnabled = prefs[Keys.shuffle] ?: false,
            repeatMode = prefs[Keys.repeat] ?: androidx.media3.common.Player.REPEAT_MODE_OFF,
        )
    }

    suspend fun save(state: PersistedPlayback) {
        context.playbackDataStore.edit { prefs ->
            prefs[Keys.queue] = encodeQueue(state.queue)
            prefs[Keys.index] = state.currentIndex
            prefs[Keys.position] = state.positionMs.coerceAtLeast(0)
            prefs[Keys.shuffle] = state.shuffleEnabled
            prefs[Keys.repeat] = state.repeatMode
        }
    }

    private fun encodeQueue(queue: List<StoredMediaItem>): String = queue.joinToString("\n") { item ->
        listOf(item.mediaId, item.uri, item.title, item.artist, item.album, item.artworkUri.orEmpty())
            .joinToString("|") { Base64.getUrlEncoder().withoutPadding().encodeToString(it.toByteArray(Charsets.UTF_8)) }
    }

    private fun decodeQueue(value: String): List<StoredMediaItem> = value.lineSequence().filter(String::isNotBlank).mapNotNull { row ->
        runCatching {
            val fields = row.split('|').map { String(Base64.getUrlDecoder().decode(it), Charsets.UTF_8) }
            require(fields.size == 6)
            StoredMediaItem(fields[0], fields[1], fields[2], fields[3], fields[4], fields[5].ifBlank { null })
        }.getOrNull()
    }.toList()

    private object Keys {
        val queue = stringPreferencesKey("queue_items")
        val index = intPreferencesKey("current_index")
        val position = longPreferencesKey("position_ms")
        val shuffle = booleanPreferencesKey("shuffle")
        val repeat = intPreferencesKey("repeat_mode")
    }
}

fun Song.toStoredMediaItem() = StoredMediaItem(
    mediaId = id.toString(), uri = contentUri, title = title, artist = artist,
    album = album, artworkUri = artworkUri,
)

fun MediaItem.toStoredMediaItem(): StoredMediaItem? {
    val contentUri = localConfiguration?.uri ?: return null
    return StoredMediaItem(
        mediaId = mediaId,
        uri = contentUri.toString(),
        title = mediaMetadata.title?.toString().orEmpty(),
        artist = mediaMetadata.artist?.toString().orEmpty(),
        album = mediaMetadata.albumTitle?.toString().orEmpty(),
        artworkUri = mediaMetadata.artworkUri?.toString(),
    )
}
