package com.akshay.wavy.feature.library

import android.Manifest
import android.app.Activity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.akshay.wavy.core.design.GlassSurface
import com.akshay.wavy.core.design.LocalArtwork
import com.akshay.wavy.core.design.WavyCorners
import com.akshay.wavy.core.design.WavyPrimaryButton
import com.akshay.wavy.core.design.WavySectionHeader
import com.akshay.wavy.core.design.WavySpacing
import com.akshay.wavy.data.PlaylistEntity
import com.akshay.wavy.data.PlaylistTrackEntity
import com.akshay.wavy.domain.LibrarySection
import com.akshay.wavy.domain.LibrarySort
import com.akshay.wavy.domain.Song
import com.akshay.wavy.domain.SortDirection
import com.akshay.wavy.playback.PlaybackUiState

@Composable
fun AppPermissionMessage(onRequest: () -> Unit, onOpenSettings: () -> Unit, permanentlyDenied: Boolean) {
    GlassSurface(shape = RoundedCornerShape(WavyCorners.Large)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Let WAVY find your music", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "WAVY reads audio names and artwork from this device to build your local library. Your music stays on your phone; WAVY does not upload or scan other file types.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (permanentlyDenied) {
                WavyPrimaryButton("Open app permissions", onOpenSettings)
                Text("Allow music and audio access in Android Settings, then return to WAVY.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else WavyPrimaryButton("Allow music access", onRequest)
        }
    }
}

@Composable
fun LibraryScreen(
    state: MusicLibraryUiState,
    showArtwork: Boolean,
    onRequestAudio: () -> Unit,
    onOpenAppSettings: () -> Unit,
    permissionPermanentlyDenied: Boolean,
    onQuery: (String) -> Unit,
    onSection: (LibrarySection) -> Unit,
    onRefresh: () -> Unit,
    onSort: (LibrarySort) -> Unit,
    onDirection: (SortDirection) -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onOpenAlbum: (com.akshay.wavy.domain.MusicAlbum) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenPlaylist: (String, String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onAddToPlaylist: (String, Song) -> Unit,
    onFavorite: (Song, Boolean) -> Unit,
    onQueue: (Song) -> Unit,
    onPlayNext: (Song) -> Unit,
) {
    var createPlaylist by remember { mutableStateOf(false) }
    var addSong by remember { mutableStateOf<Song?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = WavySpacing.Screen, vertical = WavySpacing.Medium),
        verticalArrangement = Arrangement.spacedBy(WavySpacing.Medium),
    ) {
        item(key = "library-header") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Your library", color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.headlineMedium)
                    Text("Music stored on this device", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
                Text("↻", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable(role = Role.Button, onClick = onRefresh).semantics { contentDescription = "Refresh music library" }.padding(14.dp))
            }
        }
        when (state) {
            MusicLibraryUiState.PermissionRequired -> item(key = "permission") { AppPermissionMessage(onRequestAudio, onOpenAppSettings, permissionPermanentlyDenied) }
            MusicLibraryUiState.Loading -> item(key = "loading") { Text("Reading music…", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            is MusicLibraryUiState.Failed -> item(key = "failed") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("WAVY could not read this library. ${state.reason}", color = MaterialTheme.colorScheme.error)
                    WavyPrimaryButton("Refresh", onRefresh)
                }
            }
            is MusicLibraryUiState.Ready -> {
                item(key = "search") {
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = onQuery,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Search songs, albums, artists, folders") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    )
                }
                item(key = "section-tabs") {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LibrarySection.entries.forEach { section ->
                            val label = section.label()
                            Text(
                                label,
                                color = if (state.section == section) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier
                                    .clickable(role = Role.Tab, onClick = { onSection(section) })
                                    .semantics { contentDescription = "$label tab${if (state.section == section) ", selected" else ""}" }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
                if (state.songs.isEmpty()) item(key = "empty") { Text("No audio files found. Add music to your device and refresh.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                when (state.section) {
                    LibrarySection.SONGS, LibrarySection.RECENTLY_ADDED -> {
                        item(key = "sort-controls") { SortControls(state.sort, state.direction, onSort, onDirection) }
                        val songs = if (state.section == LibrarySection.RECENTLY_ADDED) {
                            state.filteredRecentlyAdded
                        } else state.filteredSongs
                        if (songs.isEmpty()) item(key = "no-matches") { Text("No songs match this search.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        items(songs, key = { it.id }) { song ->
                            LibrarySongRow(song, state.favorites.any { it.id == song.id }, state.playlists, showArtwork,
                                onPlay = { onPlaySongs(songs, songs.indexOf(song)) },
                                onFavorite = { onFavorite(song, state.favorites.none { it.id == song.id }) },
                                onQueue = { onQueue(song) }, onPlayNext = { onPlayNext(song) },
                                onAddToPlaylist = { addSong = song })
                        }
                    }
                    LibrarySection.ALBUMS -> items(state.albums.filter { it.title.contains(state.query, true) || it.artist.contains(state.query, true) }, key = { "album-${it.id}" }) { album ->
                        DirectoryRow(album.title, "${album.artist} · ${album.songCount} songs", album.artworkUri.takeIf { showArtwork }) { onOpenAlbum(album) }
                    }
                    LibrarySection.ARTISTS -> items(state.artists.filter { it.name.contains(state.query, true) }, key = { "artist-${it.name}" }) { artist ->
                        DirectoryRow(artist.name, "${artist.songCount} songs · ${artist.albumCount} albums", null) { onOpenArtist(artist.name) }
                    }
                    LibrarySection.FOLDERS -> items(state.folders.filter { it.path.contains(state.query, true) }, key = { "folder-${it.path}" }) { folder ->
                        DirectoryRow(folder.path.substringAfterLast('/').ifBlank { "Music" }, "${folder.songs.size} songs · ${folder.path}", null) { onOpenFolder(folder.path) }
                    }
                    LibrarySection.FAVORITES -> {
                        if (state.filteredFavorites.isEmpty()) item(key = "no-favorites") { Text("No favorites yet. Mark a song with ☆ to save it here.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        val playableFavorites = state.filteredFavorites.filter { favorite -> state.songs.any { it.id == favorite.id && it.contentUri == favorite.contentUri } }
                        if (playableFavorites.isNotEmpty()) item(key = "play-favorites") { WavyPrimaryButton("Play favorites", { onPlaySongs(playableFavorites, 0) }) }
                        items(state.filteredFavorites, key = { "favorite-${it.id}" }) { song ->
                            val playable = state.songs.any { it.id == song.id && it.contentUri == song.contentUri }
                            LibrarySongRow(song, true, state.playlists, showArtwork, playable,
                                onPlay = { if (playable) onPlaySongs(playableFavorites, playableFavorites.indexOfFirst { it.id == song.id }) },
                                onFavorite = { onFavorite(song, false) }, onQueue = { onQueue(song) }, onPlayNext = { onPlayNext(song) }, onAddToPlaylist = { addSong = song })
                        }
                    }
                    LibrarySection.PLAYLISTS -> {
                        item(key = "create-playlist") { WavyPrimaryButton("Create playlist", { createPlaylist = true }) }
                        if (state.playlists.isEmpty()) item(key = "no-playlists") { Text("Create a playlist to organize music on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        items(state.playlists, key = { "playlist-${it.id}" }) { playlist ->
                            DirectoryRow(playlist.name, "Open playlist", null) { onOpenPlaylist(playlist.id, playlist.name) }
                        }
                    }
                }
            }
        }
    }
    if (createPlaylist) TextEntryDialog("New playlist", "Playlist name", onDismiss = { createPlaylist = false }) { name ->
        onCreatePlaylist(name); createPlaylist = false
    }
    addSong?.let { song ->
        PlaylistPicker(song, (state as? MusicLibraryUiState.Ready)?.playlists.orEmpty(), onDismiss = { addSong = null }) { playlist ->
            onAddToPlaylist(playlist.id, song); addSong = null
        }
    }
}

@Composable
private fun SortControls(sort: LibrarySort, direction: SortDirection, onSort: (LibrarySort) -> Unit, onDirection: (SortDirection) -> Unit) {
    var showSort by remember { mutableStateOf(false) }
    var showDirection by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Sort: ${sort.label}", modifier = Modifier.clickable { showSort = true }.padding(8.dp), color = MaterialTheme.colorScheme.primary)
        DropdownMenu(showSort, { showSort = false }) { LibrarySort.entries.forEach { option -> DropdownMenuItem(text = { Text(option.label) }, onClick = { onSort(option); showSort = false }) } }
        Text(direction.label, modifier = Modifier.clickable { showDirection = true }.padding(8.dp), color = MaterialTheme.colorScheme.primary)
        DropdownMenu(showDirection, { showDirection = false }) { SortDirection.entries.forEach { option -> DropdownMenuItem(text = { Text(option.label) }, onClick = { onDirection(option); showDirection = false }) } }
    }
}

@Composable
private fun LibrarySongRow(
    song: Song,
    favorite: Boolean,
    playlists: List<PlaylistEntity>,
    showArtwork: Boolean = true,
    playable: Boolean = true,
    onPlay: () -> Unit,
    onFavorite: () -> Unit,
    onQueue: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToPlaylist: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    GlassSurface(shape = RoundedCornerShape(WavyCorners.Medium)) {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clickable(enabled = playable, role = Role.Button, onClick = onPlay), verticalAlignment = Alignment.CenterVertically) {
                if (showArtwork) LocalArtwork(song.artworkUri, Modifier.size(48.dp))
                Column(Modifier.weight(1f).padding(start = if (showArtwork) 12.dp else 4.dp)) {
                    Text(song.title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    Text(if (playable) "${song.artist} · ${song.album}" else "Unavailable on this device", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
            }
            Text(if (favorite) "★" else "☆", color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(role = Role.Button, onClick = onFavorite).semantics { contentDescription = if (favorite) "Remove favorite" else "Add favorite" }.padding(10.dp))
            Column {
                Text("⋮", color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable(role = Role.Button, onClick = { menu = true }).semantics { contentDescription = "Actions for ${song.title}" }.padding(10.dp))
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text("Add to queue") }, onClick = { onQueue(); menu = false })
                    DropdownMenuItem(text = { Text("Play next") }, onClick = { onPlayNext(); menu = false })
                    DropdownMenuItem(text = { Text("Add to playlist") }, enabled = playlists.isNotEmpty(), onClick = { onAddToPlaylist(); menu = false })
                }
            }
        }
    }
}

@Composable
private fun DirectoryRow(title: String, subtitle: String, artwork: String?, onClick: () -> Unit) {
    GlassSurface(shape = RoundedCornerShape(WavyCorners.Medium)) {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (artwork != null) LocalArtwork(artwork, Modifier.size(48.dp))
            Column(Modifier.weight(1f).padding(start = if (artwork != null) 12.dp else 2.dp)) {
                Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
            Text("›", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
fun SongDetailScreen(
    destination: String,
    id: String,
    title: String,
    state: MusicLibraryUiState,
    playlistTracks: List<PlaylistTrackEntity>,
    showArtwork: Boolean,
    onBack: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onFavorite: (Song, Boolean) -> Unit,
    onAddToPlaylist: (String, Song) -> Unit,
    onRemoveFromPlaylist: (String, Long) -> Unit,
    onReorderPlaylist: (String, List<PlaylistTrackEntity>) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onPlayNext: (Song) -> Unit,
) {
    val ready = state as? MusicLibraryUiState.Ready
    val all = ready?.songs.orEmpty()
    val songs = when (destination) {
        "ALBUM" -> all.filter { it.albumId.toString() == id }.sortedBy(Song::trackNumber)
        "ARTIST" -> all.filter { it.artist == id }
        "FOLDER" -> all.filter { it.folderPath == id }
        "FAVORITES" -> ready?.favorites.orEmpty()
        else -> emptyList()
    }
    val playableSongs = songs.filter { candidate -> all.any { it.id == candidate.id && it.contentUri == candidate.contentUri } }
    var addSongsOpen by remember { mutableStateOf(false) }
    var renameOpen by remember { mutableStateOf(false) }
    var menuSong by remember { mutableStateOf<Song?>(null) }
    Column(Modifier.fillMaxSize().padding(horizontal = WavySpacing.Screen, vertical = WavySpacing.Medium), verticalArrangement = Arrangement.spacedBy(WavySpacing.Medium)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable(onClick = onBack).padding(12.dp).semantics { contentDescription = "Back" })
            Text(title, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.headlineSmall)
        }
        if (destination == "ALBUM" && songs.firstOrNull()?.artworkUri != null) LocalArtwork(songs.firstOrNull()?.artworkUri, Modifier.fillMaxWidth().height(230.dp))
        if (destination == "PLAYLIST") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WavyPrimaryButton("Play playlist", { val playable = playlistTracks.mapNotNull { track -> all.firstOrNull { it.id == track.songId && it.contentUri == track.contentUri } }; if (playable.isNotEmpty()) onPlaySongs(playable, 0) })
                Text("Add songs", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { addSongsOpen = true }.padding(12.dp))
                Text("Rename", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { renameOpen = true }.padding(12.dp))
                Text("Delete", color = MaterialTheme.colorScheme.error, modifier = Modifier.clickable { onDeletePlaylist(id); onBack() }.padding(12.dp))
            }
            if (playlistTracks.isEmpty()) Text("This playlist has no songs yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(playlistTracks, key = { "${it.playlistId}-${it.position}" }) { saved ->
                    val song = all.firstOrNull { it.id == saved.songId }
                    GlassSurface(shape = RoundedCornerShape(WavyCorners.Medium)) {
                        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).clickable(enabled = song != null) { song?.let { onPlaySongs(all.filter { item -> playlistTracks.any { p -> p.songId == item.id } }, 0) } }) {
                                Text(saved.title, color = MaterialTheme.colorScheme.onSurface)
                                Text(if (song == null) "Unavailable on this device" else saved.artist, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("↑", modifier = Modifier.clickable(enabled = saved.position > 0) { onReorderPlaylist(id, com.akshay.wavy.data.movePlaylistTrack(playlistTracks, saved.position, saved.position - 1)) }.padding(8.dp), color = MaterialTheme.colorScheme.primary)
                            Text("↓", modifier = Modifier.clickable(enabled = saved.position < playlistTracks.lastIndex) { onReorderPlaylist(id, com.akshay.wavy.data.movePlaylistTrack(playlistTracks, saved.position, saved.position + 1)) }.padding(8.dp), color = MaterialTheme.colorScheme.primary)
                            Text("×", modifier = Modifier.clickable { onRemoveFromPlaylist(id, saved.songId) }.padding(8.dp), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        } else {
            if (songs.isEmpty() && destination == "FAVORITES") Text("No saved favorites yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (playableSongs.isNotEmpty()) WavyPrimaryButton("Play all", { onPlaySongs(playableSongs, 0) })
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(songs, key = { it.id }) { song ->
                    val playable = ready?.songs?.any { it.id == song.id && it.contentUri == song.contentUri } == true
                    LibrarySongRow(song, ready?.favorites?.any { it.id == song.id } == true, ready?.playlists.orEmpty(), showArtwork, playable,
                        onPlay = { onPlaySongs(songs, songs.indexOf(song)) },
                        onFavorite = { onFavorite(song, ready?.favorites?.none { it.id == song.id } ?: true) },
                        onQueue = { onAddToQueue(song) }, onPlayNext = { onPlayNext(song) }, onAddToPlaylist = { menuSong = song })
                }
            }
        }
    }
    if (addSongsOpen) AddSongDialog(all.filter { candidate -> playlistTracks.none { it.songId == candidate.id } }, onDismiss = { addSongsOpen = false }) { song ->
        onAddToPlaylist(id, song); addSongsOpen = false
    }
    if (renameOpen) TextEntryDialog("Rename playlist", "Playlist name", title, { renameOpen = false }) { name -> onRenamePlaylist(id, name); renameOpen = false }
    menuSong?.let { song -> PlaylistPicker(song, ready?.playlists.orEmpty(), { menuSong = null }) { playlist -> onAddToPlaylist(playlist.id, song); menuSong = null } }
}

@Composable
fun QueueScreen(state: PlaybackUiState, onPlayItem: (Int) -> Unit, onMove: (Int, Int) -> Unit, onRemove: (Int) -> Unit, onClear: () -> Unit, onOpenNowPlaying: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(WavySpacing.Screen), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Queue", modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.headlineMedium)
            Text("Clear", modifier = Modifier.clickable(enabled = state.queue.isNotEmpty(), onClick = onClear).padding(12.dp), color = MaterialTheme.colorScheme.error)
        }
        if (state.queue.isEmpty()) Text("Your queue is empty. Add songs from the Library.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.queue, key = { "${it.mediaId}-${state.queue.indexOf(it)}" }) { entry ->
                val index = state.queue.indexOf(entry)
                GlassSurface(shape = RoundedCornerShape(WavyCorners.Medium)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable(role = Role.Button) { onPlayItem(index); onOpenNowPlaying() }) {
                            Text(if (index == state.currentIndex) "Playing · ${entry.title}" else entry.title, color = MaterialTheme.colorScheme.onSurface)
                            Text(entry.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("↑", modifier = Modifier.clickable(enabled = index > 0) { onMove(index, index - 1) }.padding(8.dp), color = MaterialTheme.colorScheme.primary)
                        Text("↓", modifier = Modifier.clickable(enabled = index < state.queue.lastIndex) { onMove(index, index + 1) }.padding(8.dp), color = MaterialTheme.colorScheme.primary)
                        Text("×", modifier = Modifier.clickable { onRemove(index) }.padding(8.dp), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistPicker(song: Song, playlists: List<PlaylistEntity>, onDismiss: () -> Unit, onPick: (PlaylistEntity) -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Add ${song.title} to playlist") }, text = {
        Column {
            if (playlists.isEmpty()) Text("Create a playlist first in Library.")
            playlists.forEach { playlist -> TextButton(onClick = { onPick(playlist) }) { Text(playlist.name) } }
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun AddSongDialog(songs: List<Song>, onDismiss: () -> Unit, onAdd: (Song) -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Add songs") }, text = {
        Column {
            if (songs.isEmpty()) Text("All available songs are already in this playlist.")
            songs.take(80).forEach { song -> TextButton(onClick = { onAdd(song) }) { Text("${song.title} · ${song.artist}") } }
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } })
}

@Composable
private fun TextEntryDialog(title: String, label: String, initial: String = "", onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var value by remember(title) { mutableStateOf(initial) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = {
        TextField(value, { value = it }, label = { Text(label) }, singleLine = true)
    }, confirmButton = { TextButton(onClick = { if (value.isNotBlank()) onSave(value.trim()) }) { Text("Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

private fun LibrarySection.label(): String = when (this) {
    LibrarySection.SONGS -> "Songs"
    LibrarySection.ALBUMS -> "Albums"
    LibrarySection.ARTISTS -> "Artists"
    LibrarySection.RECENTLY_ADDED -> "Recently added"
    LibrarySection.FOLDERS -> "Folders"
    LibrarySection.FAVORITES -> "Favorites"
    LibrarySection.PLAYLISTS -> "Playlists"
}
