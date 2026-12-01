package com.akshay.wavy.data

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import com.akshay.wavy.domain.MusicAlbum
import com.akshay.wavy.domain.MusicArtist
import com.akshay.wavy.domain.MusicFolder
import com.akshay.wavy.domain.Song
import com.akshay.wavy.domain.fallbackSongTitle
import java.io.File
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.flowOn

interface MusicLibraryRepository {
    fun observeSongs(): Flow<List<Song>>
    fun refresh()
}

class MediaStoreMusicRepository(context: Context) : MusicLibraryRepository {
    private val resolver = context.applicationContext.contentResolver
    private val audioCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    private val refreshRequests = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun observeSongs(): Flow<List<Song>> = mediaChangeSignals()
        .map { querySongs() }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

    override fun refresh() {
        refreshRequests.tryEmit(Unit)
    }

    fun observeAlbums(songs: Flow<List<Song>>): Flow<List<MusicAlbum>> = songs.map { all ->
        all.groupBy { it.albumId }.map { (id, tracks) ->
            MusicAlbum(
                id = id,
                title = tracks.first().album,
                artist = tracks.first().albumArtist?.takeUnless(String::isBlank)
                    ?: tracks.first().artist,
                songCount = tracks.size,
                artworkUri = tracks.first().artworkUri,
            )
        }.sortedBy { it.title.lowercase() }
    }

    fun observeArtists(songs: Flow<List<Song>>): Flow<List<MusicArtist>> = songs.map { all ->
        all.groupBy { it.artist }.map { (name, tracks) ->
            MusicArtist(name, tracks.size, tracks.map(Song::albumId).distinct().size)
        }.sortedBy { it.name.lowercase() }
    }

    fun observeFolders(songs: Flow<List<Song>>): Flow<List<MusicFolder>> = songs.map { all ->
        all.groupBy(Song::folderPath).map { (path, tracks) -> MusicFolder(path, tracks) }
            .sortedBy { it.path.lowercase() }
    }

    private fun mediaChangeSignals(): Flow<Unit> = merge(
        callbackFlow {
            trySend(Unit)
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean, uri: Uri?) {
                    trySend(Unit)
                }
            }
            resolver.registerContentObserver(audioCollection, true, observer)
            awaitClose { resolver.unregisterContentObserver(observer) }
        },
        refreshRequests,
    )

    private fun querySongs(): List<Song> {
        val projection = buildList {
            addAll(listOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            ))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
                add("album_artist")
            } else {
                add(MediaStore.Audio.Media.DATA)
            }
        }.toTypedArray()
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.SIZE} > 0"
        val sort = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        val result = mutableListOf<Song>()
        resolver.query(
            audioCollection,
            projection,
            selection,
            null,
            sort,
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                try {
                    cursor.toSong()?.let(result::add)
                } catch (error: RuntimeException) {
                    Log.w("WavyMediaStore", "Skipping an unreadable audio metadata row", error)
                }
            }
        }
        return result.distinctBy(Song::id)
    }

    private fun Cursor.toSong(): Song? {
        val id = long(MediaStore.Audio.Media._ID) ?: return null
        val albumId = long(MediaStore.Audio.Media.ALBUM_ID) ?: 0L
        val displayName = string(MediaStore.Audio.Media.DISPLAY_NAME).orEmpty()
        val title = fallbackSongTitle(string(MediaStore.Audio.Media.TITLE), displayName)
        val relativePath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            string(MediaStore.Audio.Media.RELATIVE_PATH)
        } else null
        val legacyPath = string(MediaStore.Audio.Media.DATA)
        val folder = relativePath ?: legacyPath?.let { File(it).parent } ?: "Unknown folder"
        val uri = ContentUris.withAppendedId(audioCollection, id)
        return Song(
            id = id,
            title = title,
            artist = string(MediaStore.Audio.Media.ARTIST)?.takeUnless { it.isBlank() || it == "<unknown>" }
                ?: "Unknown artist",
            album = string(MediaStore.Audio.Media.ALBUM)?.takeUnless(String::isBlank) ?: "Unknown album",
            albumArtist = string("album_artist")?.takeUnless(String::isBlank),
            durationMs = long(MediaStore.Audio.Media.DURATION) ?: 0L,
            trackNumber = (long(MediaStore.Audio.Media.TRACK) ?: 0L).rem(1000L).toInt(),
            albumId = albumId,
            contentUri = uri.toString(),
            dateAddedSeconds = long(MediaStore.Audio.Media.DATE_ADDED) ?: 0L,
            mimeType = string(MediaStore.Audio.Media.MIME_TYPE),
            sizeBytes = long(MediaStore.Audio.Media.SIZE) ?: 0L,
            folderPath = folder.trimEnd('/').ifBlank { "Unknown folder" },
            artworkUri = if (albumId > 0L) "content://media/external/audio/albumart/$albumId" else null,
        )
    }

    private fun Cursor.string(column: String): String? {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getString(index) else null
    }

    private fun Cursor.long(column: String): Long? {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getLong(index) else null
    }
}
