package com.akshay.wavy.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.akshay.wavy.domain.AccentChoice
import com.akshay.wavy.domain.LibrarySort
import com.akshay.wavy.domain.SortDirection
import com.akshay.wavy.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class WavyPreferencesRepositoryTest {
    @Test
    fun defaultsAreSafeAndMatchInitialAppearance() = runTest {
        val repository = DataStoreWavyPreferencesRepository(MemoryPreferencesStore())

        assertEquals(com.akshay.wavy.domain.WavyPreferences(), repository.preferences.first())
    }

    @Test
    fun updatesAreStoredAndReflectedInPreferencesFlow() = runTest {
        val repository = DataStoreWavyPreferencesRepository(MemoryPreferencesStore())
        repository.setThemeMode(ThemeMode.LIGHT)
        repository.setAccent(AccentChoice.SEA_GLASS)
        repository.setResumeLastPosition(true)
        repository.setRememberShuffle(true)
        repository.setLibrarySort(LibrarySort.ARTIST)
        repository.setSortDirection(SortDirection.ASCENDING)
        repository.setShowArtwork(false)

        val stored = repository.preferences.first()
        assertEquals(ThemeMode.LIGHT, stored.themeMode)
        assertEquals(AccentChoice.SEA_GLASS, stored.accent)
        assertEquals(true, stored.resumeLastPosition)
        assertEquals(true, stored.rememberShuffle)
        assertEquals(LibrarySort.ARTIST, stored.librarySort)
        assertEquals(SortDirection.ASCENDING, stored.sortDirection)
        assertEquals(false, stored.showArtwork)
    }

    @Test
    fun invalidStoredEnumValuesFallBackToDefaults() = runTest {
        val invalidPrefs = mutablePreferencesOf(stringPreferencesKey("theme_mode") to "FUTURE_VALUE")
        val repository = DataStoreWavyPreferencesRepository(MemoryPreferencesStore(invalidPrefs))

        assertEquals(ThemeMode.DARK, repository.preferences.first().themeMode)
    }

    private class MemoryPreferencesStore(initial: Preferences = emptyPreferences()) : DataStore<Preferences> {
        private val state = MutableStateFlow(initial)
        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            return transform(state.value).also { state.value = it }
        }
    }
}
