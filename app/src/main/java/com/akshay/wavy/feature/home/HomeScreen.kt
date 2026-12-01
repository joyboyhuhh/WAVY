package com.akshay.wavy.feature.home

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import com.akshay.wavy.R
import com.akshay.wavy.core.design.GlassSurface
import com.akshay.wavy.core.design.LocalArtwork
import com.akshay.wavy.core.design.WavyCorners
import com.akshay.wavy.core.design.WavyPrimaryButton
import com.akshay.wavy.core.design.WavySectionHeader
import com.akshay.wavy.core.design.WavySpacing
import com.akshay.wavy.domain.MusicAlbum
import com.akshay.wavy.domain.Song
import com.akshay.wavy.feature.library.MusicLibraryUiState
import com.akshay.wavy.feature.library.AppPermissionMessage
import com.akshay.wavy.playback.PlaybackUiState

@Composable
fun HomeScreen(
    libraryState: MusicLibraryUiState,
    playbackState: PlaybackUiState,
    showArtwork: Boolean,
    onRequestAudio: () -> Unit,
    onOpenAppSettings: () -> Unit,
    permissionPermanentlyDenied: Boolean,
    onOpenLibrary: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenAlbum: (String, String) -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onFavorite: (Song, Boolean) -> Unit,
    onRefresh: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = WavySpacing.Screen, vertical = WavySpacing.Medium),
        verticalArrangement = Arrangement.spacedBy(WavySpacing.Large),
    ) {
        item(key = "wavy-brand") { BrandHeader() }
        item(key = "welcome") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Your music. Your space.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                Text("A quieter place\nto listen.", color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.headlineLarge)
                Text("Music stays on your device.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
        }
        when (libraryState) {
            MusicLibraryUiState.PermissionRequired -> item(key = "permission") {
                AppPermissionMessage(onRequestAudio, onOpenAppSettings, permissionPermanentlyDenied)
            }
            MusicLibraryUiState.Loading -> item(key = "loading") { InfoCard("Reading music on this device…") }
            is MusicLibraryUiState.Failed -> item(key = "error") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoCard("Could not read your music. ${libraryState.reason}")
                    WavyPrimaryButton("Try again", onRefresh)
                }
            }
            is MusicLibraryUiState.Ready -> {
                val ready = libraryState
                val recentlyAdded = ready.recentlyAdded
                if (ready.songs.isEmpty()) item(key = "empty-library") {
                    InfoCard("No music was found. Add audio files to your device, then refresh the library.")
                }
                item(key = "quick-actions") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WavyPrimaryButton("Open library", onOpenLibrary)
                        WavyPrimaryButton("Favorites (${ready.favorites.size})", onOpenFavorites)
                    }
                }
                if (ready.songs.isNotEmpty()) {
                    item(key = "recently-added-title") { WavySectionHeader("Recently added", "See all", onOpenLibrary) }
                    items(recentlyAdded.take(6), key = { "new-${it.id}" }) { song ->
                        val favorite = ready.favorites.any { it.id == song.id && it.contentUri == song.contentUri }
                        HomeSongRow(song, showArtwork, favorite, { onPlaySongs(recentlyAdded, recentlyAdded.indexOf(song)) }, { onFavorite(song, !favorite) })
                    }
                    if (ready.recentlyPlayed.isNotEmpty()) {
                        val recent = ready.recentlyPlayed
                        if (recent.isNotEmpty()) {
                            item(key = "recently-played-title") { WavySectionHeader("Recently played") }
                            items(recent, key = { "played-${it.id}" }) { song ->
                                val favorite = ready.favorites.any { it.id == song.id && it.contentUri == song.contentUri }
                                HomeSongRow(song, showArtwork, favorite, { onPlaySongs(recent, recent.indexOf(song)) }, { onFavorite(song, !favorite) })
                            }
                        }
                    }
                }
                if (ready.albums.isNotEmpty()) {
                    item(key = "albums-heading") { WavySectionHeader("Albums", "Browse", onOpenLibrary) }
                    item(key = "albums") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(ready.albums.take(12), key = { it.id }) { album -> AlbumTile(album) { onOpenAlbum(album.id.toString(), album.title) } }
                        }
                    }
                }
            }
        }
        item(key = "playback-status") {
            Text(
                if (playbackState.current == null) "Choose a song to start listening." else "Now playing · ${playbackState.current.title}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.fillMaxWidth().clickable(enabled = playbackState.current != null, onClick = onOpenNowPlaying)
                    .semantics { contentDescription = if (playbackState.current == null) "No song is playing" else "Open now playing" }
                    .padding(bottom = 4.dp),
            )
        }
    }
}

@Composable
private fun BrandHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.ic_wavy_mark), "WAVY logo", Modifier.size(42.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text("WAVY", color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.titleLarge, letterSpacing = 2.sp)
            Text("OFFLINE MUSIC", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.4.sp)
        }
    }
}

@Composable
fun HomeSongRow(song: Song, showArtwork: Boolean, favorite: Boolean, onPlay: () -> Unit, onFavorite: () -> Unit) {
    GlassSurface(shape = RoundedCornerShape(WavyCorners.Medium)) {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clickable(role = Role.Button, onClick = onPlay), verticalAlignment = Alignment.CenterVertically) {
                if (showArtwork) LocalArtwork(song.artworkUri, Modifier.size(52.dp).padding(end = 0.dp))
                Column(Modifier.weight(1f).padding(start = if (showArtwork) 12.dp else 4.dp)) {
                    Text(song.title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    Text("${song.artist} · ${song.album}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
            }
            Text(if (favorite) "★" else "☆", color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(role = Role.Button, onClick = onFavorite).semantics { contentDescription = if (favorite) "Remove from favorites" else "Add to favorites" }.padding(12.dp))
        }
    }
}

@Composable
private fun AlbumTile(album: MusicAlbum, onClick: () -> Unit) {
    Column(Modifier.width(144.dp).clickable(role = Role.Button, onClick = onClick), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LocalArtwork(album.artworkUri, Modifier.fillMaxWidth().height(144.dp), "Artwork for ${album.title}")
        Text(album.title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleSmall, maxLines = 1)
        Text(album.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
}

@Composable
private fun InfoCard(text: String) {
    GlassSurface(shape = RoundedCornerShape(WavyCorners.Medium)) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(18.dp))
    }
}
