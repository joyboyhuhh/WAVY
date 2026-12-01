package com.akshay.wavy.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.akshay.wavy.data.LocalMusicRepository
import com.akshay.wavy.data.MediaStoreMusicRepository
import com.akshay.wavy.data.PlaylistEntity
import com.akshay.wavy.data.PlaylistTrackEntity
import com.akshay.wavy.data.PlayedTrackEntity
import com.akshay.wavy.domain.LibrarySection
import com.akshay.wavy.domain.LibrarySort
import com.akshay.wavy.domain.MusicAlbum
import com.akshay.wavy.domain.MusicArtist
import com.akshay.wavy.domain.MusicFolder
import com.akshay.wavy.domain.Song
import com.akshay.wavy.domain.SortDirection
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.util.UUID

sealed interface MusicLibraryUiState {
    data object PermissionRequired : MusicLibraryUiState
    data object Loading : MusicLibraryUiState
    data class Failed(val reason: String) : MusicLibraryUiState
    data class Ready(
        val songs: List<Song>,
        val albums: List<MusicAlbum>,
        val artists: List<MusicArtist>,
        val folders: List<MusicFolder>,
        val favorites: List<Song>,
        val playlists: List<PlaylistEntity>,
        val recentlyPlayed: List<Song>,
        val query: String,
        val section: LibrarySection,
        val sort: LibrarySort,
        val direction: SortDirection,
        val filteredSongs: List<Song>,
        val filteredFavorites: List<Song>,
        val recentlyAdded: List<Song>,
        val filteredRecentlyAdded: List<Song>,
    ) : MusicLibraryUiState {
    }
}

private sealed interface LibrarySource {
    data object PermissionRequired : LibrarySource
    data object Loading : LibrarySource
    data class Failed(val reason: String) : LibrarySource
    data class Data(
        val catalog: MediaCatalog,
        val favorites: List<Song>,
        val playlists: List<PlaylistEntity>,
        val recentHistory: List<PlayedTrackEntity>,
    ) : LibrarySource
}

private data class MediaCatalog(
    val songs: List<Song>,
    val recentlyAdded: List<Song>,
    val albums: List<MusicAlbum>,
    val artists: List<MusicArtist>,
    val folders: List<MusicFolder>,
) {
    companion object {
        fun from(songs: List<Song>) = MediaCatalog(
            songs = songs,
            recentlyAdded = songs.sortedByDescending(Song::dateAddedSeconds),
            albums = songs.groupBy(Song::albumId).map { (id, tracks) ->
                MusicAlbum(id, tracks.first().album, tracks.first().albumArtist ?: tracks.first().artist, tracks.size, tracks.first().artworkUri)
            }.sortedBy { it.title.lowercase() },
            artists = songs.groupBy(Song::artist).map { (name, tracks) ->
                MusicArtist(name, tracks.size, tracks.map(Song::albumId).distinct().size)
            }.sortedBy { it.name.lowercase() },
            folders = songs.groupBy(Song::folderPath).map { (path, tracks) -> MusicFolder(path, tracks) }.sortedBy { it.path.lowercase() },
        )
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MusicLibraryViewModel(
    private val mediaStore: MediaStoreMusicRepository,
    private val local: LocalMusicRepository,
) : ViewModel() {
    private val hasPermission = MutableStateFlow(false)
    private val query = MutableStateFlow("")
    private val section = MutableStateFlow(LibrarySection.SONGS)
    private val sort = MutableStateFlow(LibrarySort.DATE_ADDED)
    private val direction = MutableStateFlow(SortDirection.DESCENDING)
    private val selectedPlaylistId = MutableStateFlow<String?>(null)
    val selectedPlaylistTracks = selectedPlaylistId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList<PlaylistTrackEntity>()) else local.observePlaylist(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private val source = hasPermission.flatMapLatest { granted ->
        if (!granted) flowOf(LibrarySource.PermissionRequired)
        else combine(
            mediaStore.observeSongs().map { MediaCatalog.from(it) }.flowOn(Dispatchers.Default).distinctUntilChanged(),
            local.observeFavorites(),
            local.observePlaylists(),
            local.observeRecentlyPlayed(),
        ) { catalog, favorites, playlists, history ->
            LibrarySource.Data(catalog, favorites.map { it.toSong() }, playlists, history)
        }.map { it as LibrarySource }
            .onStart { emit(LibrarySource.Loading) }
            .catch { error -> emit(LibrarySource.Failed(error.message ?: "WAVY could not read music on this device.")) }
    }

    val uiState = combine(source, query, section, sort, direction) { current, queryValue, sectionValue, sortValue, directionValue ->
        when (current) {
            LibrarySource.PermissionRequired -> MusicLibraryUiState.PermissionRequired
            LibrarySource.Loading -> MusicLibraryUiState.Loading
            is LibrarySource.Failed -> MusicLibraryUiState.Failed(current.reason)
            is LibrarySource.Data -> MusicLibraryUiState.Ready(
                songs = current.catalog.songs,
                albums = current.catalog.albums,
                artists = current.catalog.artists,
                folders = current.catalog.folders,
                favorites = current.favorites,
                playlists = current.playlists,
                recentlyPlayed = current.recentHistory.mapNotNull { played ->
                    current.catalog.songs.firstOrNull { it.id == played.songId && it.contentUri == played.contentUri }
                },
                query = queryValue,
                section = sectionValue,
                sort = sortValue,
                direction = directionValue,
                filteredSongs = sortSongs(current.catalog.songs.filter { it.matches(queryValue) }, sortValue, directionValue),
                filteredFavorites = sortSongs(current.favorites.filter { it.matches(queryValue) }, sortValue, directionValue),
                recentlyAdded = current.catalog.recentlyAdded,
                filteredRecentlyAdded = current.catalog.recentlyAdded.filter { it.matches(queryValue) },
            )
        }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MusicLibraryUiState.Loading)

    fun setPermissionGranted(granted: Boolean) { hasPermission.value = granted }
    fun setQuery(value: String) { query.value = value }
    fun setSection(value: LibrarySection) { section.value = value }
    fun setSort(value: LibrarySort) { sort.value = value }
    fun setSortDirection(value: SortDirection) { direction.value = value }
    fun selectPlaylist(id: String?) { selectedPlaylistId.value = id }
    fun refresh() { mediaStore.refresh() }

    fun setFavorite(song: Song, favorite: Boolean) = action("Could not update favorite.") {
        local.setFavorite(song, favorite)
    }

    fun createPlaylist(name: String) = action("Could not create playlist.") {
        local.createPlaylist(name, UUID.randomUUID().toString())
    }

    fun renamePlaylist(id: String, name: String) = action("Could not rename playlist.") {
        local.renamePlaylist(id, name)
    }

    fun deletePlaylist(id: String) = action("Could not delete playlist.") { local.deletePlaylist(id) }
    fun addToPlaylist(id: String, song: Song) = action("Could not add song to playlist.") { local.addToPlaylist(id, song) }
    fun removeFromPlaylist(id: String, songId: Long) = action("Could not remove song from playlist.") { local.removeFromPlaylist(id, songId) }
    fun reorderPlaylist(id: String, tracks: List<PlaylistTrackEntity>) = action("Could not reorder playlist.") { local.reorderPlaylist(id, tracks) }

    private fun action(message: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onFailure { _events.emit(message) }
        }
    }

    class Factory(private val mediaStore: MediaStoreMusicRepository, private val local: LocalMusicRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(MusicLibraryViewModel::class.java))
            return MusicLibraryViewModel(mediaStore, local) as T
        }
    }
}

fun sortSongs(songs: List<Song>, sort: LibrarySort, direction: SortDirection): List<Song> {
    val sorted = when (sort) {
        LibrarySort.TITLE -> songs.sortedBy { it.title.lowercase() }
        LibrarySort.ARTIST -> songs.sortedBy { it.artist.lowercase() }
        LibrarySort.ALBUM -> songs.sortedWith(compareBy<Song> { it.album.lowercase() }.thenBy { it.trackNumber })
        LibrarySort.DURATION -> songs.sortedBy(Song::durationMs)
        LibrarySort.DATE_ADDED -> songs.sortedBy(Song::dateAddedSeconds)
    }
    return if (direction == SortDirection.DESCENDING) sorted.asReversed() else sorted
}

private fun Song.matches(query: String): Boolean = query.isBlank() || title.contains(query, true) ||
    artist.contains(query, true) || album.contains(query, true) || folderPath.contains(query, true)
