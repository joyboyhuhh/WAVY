package com.akshay.wavy.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.akshay.wavy.data.WavyPreferencesRepository
import com.akshay.wavy.domain.AccentChoice
import com.akshay.wavy.domain.LibrarySort
import com.akshay.wavy.domain.SortDirection
import com.akshay.wavy.domain.ThemeMode
import com.akshay.wavy.domain.WavyPreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class WavySettingsViewModel(private val repository: WavyPreferencesRepository) : ViewModel() {
    private val _isLoaded = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded
    val preferences: StateFlow<WavyPreferences> = repository.preferences.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        WavyPreferences(),
    )

    init {
        viewModelScope.launch {
            repository.preferences.catch { emit(WavyPreferences()) }.first()
            _isLoaded.value = true
        }
    }

    fun setTheme(value: ThemeMode) = update { repository.setThemeMode(value) }
    fun setAccent(value: AccentChoice) = update { repository.setAccent(value) }
    fun setResumeLastPosition(value: Boolean) = update { repository.setResumeLastPosition(value) }
    fun setRememberShuffle(value: Boolean) = update { repository.setRememberShuffle(value) }
    fun setLibrarySort(value: LibrarySort) = update { repository.setLibrarySort(value) }
    fun setSortDirection(value: SortDirection) = update { repository.setSortDirection(value) }
    fun setShowArtwork(value: Boolean) = update { repository.setShowArtwork(value) }

    private fun update(action: suspend () -> Unit) {
        viewModelScope.launch { action() }
    }

    class Factory(private val repository: WavyPreferencesRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(WavySettingsViewModel::class.java))
            return WavySettingsViewModel(repository) as T
        }
    }
}
