package com.akshay.wavy.domain

import androidx.compose.runtime.Immutable

@Immutable
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String?,
    val durationMs: Long,
    val trackNumber: Int,
    val albumId: Long,
    val contentUri: String,
    val dateAddedSeconds: Long,
    val mimeType: String?,
    val sizeBytes: Long,
    val folderPath: String,
    val artworkUri: String?,
)

data class MusicAlbum(
    val id: Long,
    val title: String,
    val artist: String,
    val songCount: Int,
    val artworkUri: String?,
)

data class MusicArtist(val name: String, val songCount: Int, val albumCount: Int)
data class MusicFolder(val path: String, val songs: List<Song>)

enum class LibrarySection { SONGS, ALBUMS, ARTISTS, RECENTLY_ADDED, FOLDERS, FAVORITES, PLAYLISTS }
enum class AudioPermissionStatus { GRANTED, NOT_REQUESTED, RATIONALE, PERMANENTLY_DENIED }

fun audioPermissionStatus(granted: Boolean, requestedBefore: Boolean, shouldShowRationale: Boolean): AudioPermissionStatus = when {
    granted -> AudioPermissionStatus.GRANTED
    !requestedBefore -> AudioPermissionStatus.NOT_REQUESTED
    shouldShowRationale -> AudioPermissionStatus.RATIONALE
    else -> AudioPermissionStatus.PERMANENTLY_DENIED
}

fun fallbackSongTitle(title: String?, displayName: String?): String = title?.takeIf(String::isNotBlank)
    ?: displayName?.substringBeforeLast('.', displayName)?.takeIf(String::isNotBlank)
    ?: "Unknown title"
