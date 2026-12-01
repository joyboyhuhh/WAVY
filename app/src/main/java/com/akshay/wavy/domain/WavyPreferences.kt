package com.akshay.wavy.domain

import androidx.compose.runtime.Immutable

@Immutable
data class WavyPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accent: AccentChoice = AccentChoice.OCEAN_BLUE,
    val resumeLastPosition: Boolean = false,
    val rememberShuffle: Boolean = false,
    val librarySort: LibrarySort = LibrarySort.DATE_ADDED,
    val sortDirection: SortDirection = SortDirection.DESCENDING,
    val showArtwork: Boolean = true,
)

enum class ThemeMode {
    DARK, LIGHT, SYSTEM;

    fun useDarkTheme(systemIsDark: Boolean): Boolean = when (this) {
        DARK -> true
        LIGHT -> false
        SYSTEM -> systemIsDark
    }
}

enum class AccentChoice(val label: String) {
    OCEAN_BLUE("Ocean blue"),
    SEA_GLASS("Sea glass"),
    TIDAL_VIOLET("Tidal violet"),
}

enum class LibrarySort(val label: String) { TITLE("Title"), ARTIST("Artist"), ALBUM("Album"), DURATION("Duration"), DATE_ADDED("Date added") }
enum class SortDirection(val label: String) { ASCENDING("Ascending"), DESCENDING("Descending") }
