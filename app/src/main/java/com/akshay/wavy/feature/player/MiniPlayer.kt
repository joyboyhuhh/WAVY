package com.akshay.wavy.feature.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.akshay.wavy.core.design.GlassSurface
import com.akshay.wavy.core.design.LocalArtwork
import com.akshay.wavy.core.design.WavyCorners
import com.akshay.wavy.playback.PlaybackUiState

@Composable
fun MiniPlayer(
    state: PlaybackUiState,
    showArtwork: Boolean,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
) {
    val current = state.current
    GlassSurface(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), RoundedCornerShape(WavyCorners.Medium)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (showArtwork && current != null) LocalArtwork(current.artworkUri, Modifier.size(42.dp))
            Column(
                Modifier.weight(1f).clickable(enabled = current != null, role = Role.Button, onClick = onOpen)
                    .semantics { contentDescription = if (current == null) "No song playing" else "Open ${current.title} in player" }
                    .padding(start = if (showArtwork && current != null) 10.dp else 4.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(current?.title ?: "Nothing playing", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                Text(current?.artist ?: "Choose a song from your library", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
            if (current != null) {
                Text(if (state.isPlaying) "Ⅱ" else "▶", color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onTogglePlay).semantics { contentDescription = if (state.isPlaying) "Pause" else "Play" }.padding(10.dp))
                Text("≫", color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onNext).semantics { contentDescription = "Next track" }.padding(10.dp))
            }
        }
    }
}
