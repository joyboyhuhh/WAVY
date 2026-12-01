package com.akshay.wavy.domain

import com.akshay.wavy.data.FavoriteEntity
import com.akshay.wavy.data.PlaylistTrackEntity
import com.akshay.wavy.data.movePlaylistTrack
import com.akshay.wavy.feature.library.sortSongs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaLibraryLogicTest {
    @Test
    fun permissionStatesDistinguishFirstRequestRetryAndSettingsRecovery() {
        assertEquals(AudioPermissionStatus.GRANTED, audioPermissionStatus(true, true, false))
        assertEquals(AudioPermissionStatus.NOT_REQUESTED, audioPermissionStatus(false, false, false))
        assertEquals(AudioPermissionStatus.RATIONALE, audioPermissionStatus(false, true, true))
        assertEquals(AudioPermissionStatus.PERMANENTLY_DENIED, audioPermissionStatus(false, true, false))
    }

    @Test
    fun missingMediaMetadataUsesReadableFallbacks() {
        assertEquals("song", fallbackSongTitle(null, "song.flac"))
        assertEquals("Unknown title", fallbackSongTitle("", null))
        assertEquals("Named track", fallbackSongTitle("Named track", "song.flac"))
    }

    @Test
    fun sortingSupportsMetadataAndEmptyLibrary() {
        val songs = listOf(song(1, "Zulu", "B", "Second", 240_000, 20), song(2, "Alpha", "A", "First", 100_000, 10))
        assertEquals(listOf(2L, 1L), sortSongs(songs, LibrarySort.TITLE, SortDirection.ASCENDING).map { it.id })
        assertEquals(listOf(1L, 2L), sortSongs(songs, LibrarySort.ARTIST, SortDirection.DESCENDING).map { it.id })
        assertEquals(listOf(2L, 1L), sortSongs(songs, LibrarySort.ALBUM, SortDirection.ASCENDING).map { it.id })
        assertEquals(listOf(2L, 1L), sortSongs(songs, LibrarySort.DURATION, SortDirection.ASCENDING).map { it.id })
        assertEquals(listOf(1L, 2L), sortSongs(songs, LibrarySort.DATE_ADDED, SortDirection.DESCENDING).map { it.id })
        assertTrue(sortSongs(emptyList(), LibrarySort.DATE_ADDED, SortDirection.DESCENDING).isEmpty())
    }

    @Test
    fun favoriteSnapshotRetainsSongUriAndMetadata() {
        val song = song(9, "Ocean Line", "WAVY Artist", "Blue", 180_000, 40)

        assertEquals(song, FavoriteEntity.from(song, now = 123L).toSong())
    }

    @Test
    fun playlistReorderMaintainsContiguousPositions() {
        val tracks = listOf(track("a", 0), track("b", 1), track("c", 2))

        val moved = movePlaylistTrack(tracks, fromIndex = 0, toIndex = 2)

        assertEquals(listOf("b", "c", "a"), moved.map { it.title })
        assertEquals(listOf(0, 1, 2), moved.map { it.position })
        assertSame(tracks, movePlaylistTrack(tracks, fromIndex = 8, toIndex = 0))
    }

    private fun song(id: Long, title: String, artist: String, album: String, duration: Long, date: Long) = Song(
        id = id, title = title, artist = artist, album = album, albumArtist = null,
        durationMs = duration, trackNumber = 1, albumId = id, contentUri = "content://media/audio/$id",
        dateAddedSeconds = date, mimeType = "audio/mpeg", sizeBytes = 1000, folderPath = "Music", artworkUri = null,
    )

    private fun track(title: String, position: Int) = PlaylistTrackEntity(
        playlistId = "playlist", position = position, songId = position.toLong(), title = title,
        artist = "artist", album = "album", contentUri = "content://media/$position", durationMs = 10, artworkUri = null,
    )
}
