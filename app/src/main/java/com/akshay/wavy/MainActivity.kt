package com.akshay.wavy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.akshay.wavy.data.DataStoreWavyPreferencesRepository
import com.akshay.wavy.data.wavyPreferencesDataStore
import com.akshay.wavy.feature.app.WavyApp
import com.akshay.wavy.feature.library.MusicLibraryViewModel
import com.akshay.wavy.feature.settings.WavySettingsViewModel
import com.akshay.wavy.playback.PlaybackViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        val container = application as WavyApplication
        val preferencesRepository = DataStoreWavyPreferencesRepository(applicationContext.wavyPreferencesDataStore)
        val libraryFactory = MusicLibraryViewModel.Factory(container.musicLibraryRepository, container.localMusicRepository)
        val settingsFactory = WavySettingsViewModel.Factory(preferencesRepository)
        val playbackFactory = PlaybackViewModel.Factory(applicationContext, container.localMusicRepository)

        setContent {
            val libraryViewModel: MusicLibraryViewModel = viewModel(factory = libraryFactory)
            val settingsViewModel: WavySettingsViewModel = viewModel(factory = settingsFactory)
            val playbackViewModel: PlaybackViewModel = viewModel(factory = playbackFactory)
            WavyApp(libraryViewModel, settingsViewModel, playbackViewModel)
        }
    }
}
