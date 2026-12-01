package com.akshay.wavy.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.akshay.wavy.core.design.GlassSurface
import com.akshay.wavy.core.design.WavySectionHeader
import com.akshay.wavy.core.design.WavySpacing
import com.akshay.wavy.domain.AccentChoice
import com.akshay.wavy.domain.LibrarySort
import com.akshay.wavy.domain.SortDirection
import com.akshay.wavy.domain.ThemeMode
import com.akshay.wavy.domain.WavyPreferences

@Composable
fun SettingsScreen(
    preferences: WavyPreferences,
    appVersion: String,
    onTheme: (ThemeMode) -> Unit,
    onAccent: (AccentChoice) -> Unit,
    onResumePosition: (Boolean) -> Unit,
    onRememberShuffle: (Boolean) -> Unit,
    onLibrarySort: (LibrarySort) -> Unit,
    onSortDirection: (SortDirection) -> Unit,
    onShowArtwork: (Boolean) -> Unit,
    sleepTimerSeconds: Int?,
    onSleepTimer: (Int) -> Unit,
    notificationsEnabled: Boolean?,
    onNotificationSettings: () -> Unit,
) {
    var dialog by remember { mutableStateOf<SettingDialog?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = WavySpacing.Screen, vertical = WavySpacing.Medium,
        ),
        verticalArrangement = Arrangement.spacedBy(WavySpacing.Medium),
    ) {
        item(key = "settings-title") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Settings", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text("Shape your listening space.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item(key = "appearance") {
            SettingsGroup("Appearance") {
                ChoiceRow("Theme", preferences.themeMode.label()) {
                    dialog = SettingDialog("Theme", ThemeMode.entries.map { it.label() }, preferences.themeMode.label()) { value ->
                        ThemeMode.entries.firstOrNull { it.label() == value }?.let(onTheme)
                    }
                }
                ChoiceRow("Accent", preferences.accent.label) {
                    dialog = SettingDialog("Accent colour", AccentChoice.entries.map { it.label }, preferences.accent.label) { value ->
                        AccentChoice.entries.firstOrNull { it.label == value }?.let(onAccent)
                    }
                }
            }
        }
        item(key = "playback") {
            SettingsGroup("Playback") {
                PreferenceSwitch("Resume last position", "Restore the last song and position when WAVY opens.", preferences.resumeLastPosition, onResumePosition)
                PreferenceSwitch("Remember shuffle", "Keep shuffle enabled for the next listening session.", preferences.rememberShuffle, onRememberShuffle)
                SettingRow("Audio focus", "Managed by Android. WAVY yields audio focus when required.")
                if (notificationsEnabled != null) SettingRow(
                    "Playback notification",
                    if (notificationsEnabled) "Enabled" else "Open Android app settings to enable controls",
                    onClick = if (notificationsEnabled) null else onNotificationSettings,
                )
                ChoiceRow("Sleep timer", sleepTimerSeconds?.let { "${it / 60} min remaining" } ?: "Off") {
                    val selected = sleepTimerSeconds?.let { "${((it + 59) / 60)} minutes" } ?: "Off"
                    dialog = SettingDialog("Pause playback after", listOf("Off", "15 minutes", "30 minutes", "45 minutes", "60 minutes"), selected) { value ->
                        onSleepTimer(value.substringBefore(' ').toIntOrNull() ?: 0)
                    }
                }
            }
        }
        item(key = "library") {
            SettingsGroup("Library") {
                ChoiceRow("Default sorting", preferences.librarySort.label) {
                    dialog = SettingDialog("Default sorting", LibrarySort.entries.map { it.label }, preferences.librarySort.label) { value ->
                        LibrarySort.entries.firstOrNull { it.label == value }?.let(onLibrarySort)
                    }
                }
                ChoiceRow("Sort direction", preferences.sortDirection.label) {
                    dialog = SettingDialog("Sort direction", SortDirection.entries.map { it.label }, preferences.sortDirection.label) { value ->
                        SortDirection.entries.firstOrNull { it.label == value }?.let(onSortDirection)
                    }
                }
                PreferenceSwitch("Display artwork", "Show or hide album art throughout WAVY.", preferences.showArtwork, onShowArtwork)
                Text(
                    "These options apply to music indexed on this device.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }
        item(key = "about") {
            SettingsGroup("About WAVY") {
                SettingRow("WAVY", "Your music. Your space.")
                SettingRow("Version", appVersion)
                SettingRow("Privacy", "Offline-first. No network access is requested.")
                SettingRow("Development status", "Offline local music player")
            }
        }
    }
    dialog?.let { current ->
        ChoiceDialog(current.title, current.options, current.selected, current.onSelect) { dialog = null }
    }
}

private data class SettingDialog(
    val title: String,
    val options: List<String>,
    val selected: String,
    val onSelect: (String) -> Unit,
)

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(WavySpacing.Small)) {
        WavySectionHeader(title)
        GlassSurface(shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) { content() }
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics { contentDescription = "$title. $subtitle" }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        trailing?.invoke()
    }
}

@Composable
private fun ChoiceRow(title: String, selected: String, onClick: () -> Unit) {
    SettingRow(title, selected, onClick = onClick, trailing = {
        Text("›", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
    })
}

@Composable
private fun PreferenceSwitch(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    SettingRow(title, subtitle, trailing = {
        Switch(
            checked = checked,
            onCheckedChange = onChecked,
            modifier = Modifier.semantics { contentDescription = title },
        )
    })
}

@Composable
private fun ChoiceDialog(title: String, options: List<String>, selected: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(role = Role.RadioButton) {
                            onSelect(option)
                            onDismiss()
                        }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == selected, onClick = {
                            onSelect(option)
                            onDismiss()
                        })
                        Text(option, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

private fun ThemeMode.label(): String = when (this) {
    ThemeMode.DARK -> "Dark"
    ThemeMode.LIGHT -> "Light"
    ThemeMode.SYSTEM -> "System default"
}
