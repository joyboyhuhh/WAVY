package com.akshay.wavy.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.akshay.wavy.domain.AccentChoice
import com.akshay.wavy.domain.LibrarySort
import com.akshay.wavy.domain.SortDirection
import com.akshay.wavy.domain.ThemeMode
import com.akshay.wavy.domain.WavyPreferences
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

internal val Context.wavyPreferencesDataStore by preferencesDataStore(
    name = "wavy_preferences",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

interface WavyPreferencesRepository {
    val preferences: Flow<WavyPreferences>

    suspend fun setThemeMode(value: ThemeMode)
    suspend fun setAccent(value: AccentChoice)
    suspend fun setResumeLastPosition(value: Boolean)
    suspend fun setRememberShuffle(value: Boolean)
    suspend fun setLibrarySort(value: LibrarySort)
    suspend fun setSortDirection(value: SortDirection)
    suspend fun setShowArtwork(value: Boolean)
}

class DataStoreWavyPreferencesRepository(
    private val dataStore: androidx.datastore.core.DataStore<Preferences>,
) : WavyPreferencesRepository {
    override val preferences: Flow<WavyPreferences> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { stored ->
            WavyPreferences(
                themeMode = stored.enumOrDefault(Keys.themeMode, ThemeMode.DARK),
                accent = stored.enumOrDefault(Keys.accent, AccentChoice.OCEAN_BLUE),
                resumeLastPosition = stored[Keys.resumeLastPosition] ?: false,
                rememberShuffle = stored[Keys.rememberShuffle] ?: false,
                librarySort = stored.enumOrDefault(Keys.librarySort, LibrarySort.DATE_ADDED),
                sortDirection = stored.enumOrDefault(Keys.sortDirection, SortDirection.DESCENDING),
                showArtwork = stored[Keys.showArtwork] ?: true,
            )
        }

    override suspend fun setThemeMode(value: ThemeMode) = dataStore.edit { it[Keys.themeMode] = value.name }.let { Unit }
    override suspend fun setAccent(value: AccentChoice) = dataStore.edit { it[Keys.accent] = value.name }.let { Unit }
    override suspend fun setResumeLastPosition(value: Boolean) = dataStore.edit { it[Keys.resumeLastPosition] = value }.let { Unit }
    override suspend fun setRememberShuffle(value: Boolean) = dataStore.edit { it[Keys.rememberShuffle] = value }.let { Unit }
    override suspend fun setLibrarySort(value: LibrarySort) = dataStore.edit { it[Keys.librarySort] = value.name }.let { Unit }
    override suspend fun setSortDirection(value: SortDirection) = dataStore.edit { it[Keys.sortDirection] = value.name }.let { Unit }
    override suspend fun setShowArtwork(value: Boolean) = dataStore.edit { it[Keys.showArtwork] = value }.let { Unit }

    private inline fun <reified T : Enum<T>> Preferences.enumOrDefault(
        key: Preferences.Key<String>,
        default: T,
    ): T = this[key]?.let { stored -> enumValues<T>().firstOrNull { it.name == stored } } ?: default

    private object Keys {
        val themeMode = stringPreferencesKey("theme_mode")
        val accent = stringPreferencesKey("accent")
        val resumeLastPosition = booleanPreferencesKey("resume_last_position")
        val rememberShuffle = booleanPreferencesKey("remember_shuffle")
        val librarySort = stringPreferencesKey("library_sort")
        val sortDirection = stringPreferencesKey("sort_direction")
        val showArtwork = booleanPreferencesKey("show_artwork")
    }
}
