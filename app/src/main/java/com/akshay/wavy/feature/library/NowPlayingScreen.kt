package com.akshay.wavy.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.wavy.core.design.GlassSurface
import com.akshay.wavy.core.design.LocalArtwork
import com.akshay.wavy.core.design.WavyPrimaryButton
import com.akshay.wavy.domain.Song
import com.akshay.wavy.playback.PlaybackUiState

@Composable
fun NowPlayingScreen(
    state: PlaybackUiState,
    songs: List<Song>,
    favorites: List<Song>,
    showArtwork: Boolean,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onFavorite: (Song, Boolean) -> Unit,
    onQueue: () -> Unit,
    onSleepTimer: (Int) -> Unit,
) {
    val current = state.current
    var draggedPosition by remember(current?.mediaId) { mutableFloatStateOf(Float.NaN) }
    val duration = state.durationMs.coerceAtLeast(1L)
    val currentSong = current?.mediaId?.substringBefore(':')?.toLongOrNull()?.let { id -> songs.firstOrNull { it.id == id } }
    val isFavorite = currentSong != null && favorites.any { it.id == currentSong.id }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable(onClick = onBack).semantics { contentDescription = "Back" }.padding(12.dp))
            Text("Now playing", color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.weight(1f))
            Text("Queue", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable(onClick = onQueue).padding(12.dp))
        }
        if (current == null) {
            Spacer(Modifier.height(40.dp))
            Text("Nothing is playing", color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.headlineSmall)
            Text("Choose a song in Library to start playback.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            if (showArtwork) LocalArtwork(current.artworkUri, Modifier.fillMaxWidth().weight(1f).padding(vertical = 10.dp), "Artwork for ${current.title}")
            else GlassSurface(Modifier.fillMaxWidth().weight(1f), RoundedCornerShape(28.dp)) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("WAVY", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineLarge, letterSpacing = 8.sp)
                }
            }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(current.title, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.headlineSmall, maxLines = 1)
                Text("${current.artist} · ${current.album}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
            }
            Slider(
                value = if (draggedPosition.isNaN()) state.positionMs.coerceIn(0, duration).toFloat() else draggedPosition,
                onValueChange = { draggedPosition = it },
                onValueChangeFinished = {
                    if (!draggedPosition.isNaN()) onSeek(draggedPosition.toLong())
                    draggedPosition = Float.NaN
                },
                valueRange = 0f..duration.toFloat(),
                enabled = state.durationMs > 0,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Playback position" },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDuration(if (draggedPosition.isNaN()) state.positionMs else draggedPosition.toLong()), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                Text(formatDuration(state.durationMs), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                ActionText(if (state.shuffleEnabled) "Shuffle on" else "Shuffle", "Toggle shuffle", onShuffle, state.shuffleEnabled)
                ActionText("Previous", "Previous track", onPrevious)
                GlassSurface(shape = RoundedCornerShape(100.dp)) {
                    Text(if (state.isPlaying) "Ⅱ" else "▶", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.clickable(role = Role.Button, onClick = onTogglePlay).semantics { contentDescription = if (state.isPlaying) "Pause" else "Play" }.padding(horizontal = 26.dp, vertical = 12.dp))
                }
                ActionText("Next", "Next track", onNext)
                ActionText(repeatLabel(state.repeatMode), "Change repeat mode", onRepeat, state.repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                if (currentSong != null) ActionText(
                    if (isFavorite) "★ Favorite" else "☆ Favorite",
                    if (isFavorite) "Remove favorite" else "Add favorite",
                    onClick = { onFavorite(currentSong, !isFavorite) },
                ) else Text("Track metadata is no longer available", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                Text(
                    state.sleepTimerRemainingSeconds?.let { "Sleep · ${it / 60}:${(it % 60).toString().padStart(2, '0')}" } ?: "Sleep timer",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onSleepTimer(if (state.sleepTimerRemainingSeconds == null) 30 else 0) }.padding(10.dp),
                )
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun ActionText(text: String, description: String, onClick: () -> Unit, selected: Boolean = false) {
    Text(text, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = description }.padding(8.dp))
}

private fun repeatLabel(mode: Int): String = when (mode) {
    androidx.media3.common.Player.REPEAT_MODE_ONE -> "Repeat one"
    androidx.media3.common.Player.REPEAT_MODE_ALL -> "Repeat all"
    else -> "Repeat off"
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0) / 1_000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
