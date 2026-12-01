package com.akshay.wavy.feature.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.akshay.wavy.BuildConfig
import com.akshay.wavy.R
import com.akshay.wavy.core.design.GlassSurface
import com.akshay.wavy.core.design.WavyCorners
import com.akshay.wavy.core.design.WavySpacing
import com.akshay.wavy.core.design.WavyTheme
import com.akshay.wavy.data.PlaylistEntity
import com.akshay.wavy.domain.AccentChoice
import com.akshay.wavy.domain.LibrarySection
import com.akshay.wavy.domain.LibrarySort
import com.akshay.wavy.domain.AudioPermissionStatus
import com.akshay.wavy.domain.audioPermissionStatus
import com.akshay.wavy.domain.Song
import com.akshay.wavy.domain.SortDirection
import com.akshay.wavy.feature.home.HomeScreen
import com.akshay.wavy.feature.library.LibraryScreen
import com.akshay.wavy.feature.library.MusicLibraryUiState
import com.akshay.wavy.feature.library.MusicLibraryViewModel
import com.akshay.wavy.feature.library.SongDetailScreen
import com.akshay.wavy.feature.library.QueueScreen
import com.akshay.wavy.feature.library.NowPlayingScreen
import com.akshay.wavy.feature.settings.SettingsScreen
import com.akshay.wavy.feature.settings.WavySettingsViewModel
import com.akshay.wavy.feature.player.MiniPlayer
import com.akshay.wavy.playback.PlaybackViewModel
import com.akshay.wavy.playback.PlaybackUiState
import kotlinx.coroutines.launch

private enum class AppDestination { HOME, LIBRARY, QUEUE, SETTINGS, NOW_PLAYING, ALBUM, ARTIST, FOLDER, FAVORITES, PLAYLIST }

@Composable
fun WavyApp(
    libraryViewModel: MusicLibraryViewModel,
    settingsViewModel: WavySettingsViewModel,
    playbackViewModel: PlaybackViewModel,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val preferences by settingsViewModel.preferences.collectAsStateWithLifecycle()
    val settingsLoaded by settingsViewModel.isLoaded.collectAsStateWithLifecycle()
    val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by playbackViewModel.state.collectAsStateWithLifecycle()
    val playlistTracks by libraryViewModel.selectedPlaylistTracks.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var destination by rememberSaveable { mutableStateOf(AppDestination.HOME) }
    var detailId by rememberSaveable { mutableStateOf("") }
    var detailTitle by rememberSaveable { mutableStateOf("") }
    var audioPermission by remember { mutableStateOf(context.hasAudioPermission()) }
    var notificationPermission by remember { mutableStateOf(context.hasNotificationPermission()) }
    var permissionAttempted by rememberSaveable { mutableStateOf(false) }
    var notificationPermissionAsked by rememberSaveable { mutableStateOf(false) }
    var pendingPlayback by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permissionStatus = audioPermissionStatus(audioPermission, permissionAttempted, context.shouldShowAudioRationale())

    val audioPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        audioPermission = granted
        permissionAttempted = true
        libraryViewModel.setPermissionGranted(granted)
        if (granted) libraryViewModel.refresh()
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationPermissionAsked = true
        notificationPermission = granted
        val action = pendingPlayback
        pendingPlayback = null
        action?.invoke()
        if (!granted) coroutineScope.launch {
            snackbar.showSnackbar("Playback continues, but notification controls are unavailable until permission is granted.")
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                audioPermission = context.hasAudioPermission()
                notificationPermission = context.hasNotificationPermission()
                libraryViewModel.setPermissionGranted(audioPermission)
                if (audioPermission) libraryViewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(preferences.librarySort, preferences.sortDirection) {
        libraryViewModel.setSort(preferences.librarySort)
        libraryViewModel.setSortDirection(preferences.sortDirection)
    }
    LaunchedEffect(libraryState, preferences, settingsLoaded) {
        if (settingsLoaded && libraryState is MusicLibraryUiState.Ready) {
            playbackViewModel.restoreWhenReady((libraryState as MusicLibraryUiState.Ready).songs, preferences)
        }
    }
    LaunchedEffect(libraryViewModel) { libraryViewModel.events.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(playbackViewModel) { playbackViewModel.events.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(libraryState, detailId, destination) {
        if (destination == AppDestination.PLAYLIST) libraryViewModel.selectPlaylist(detailId)
    }

    val darkTheme = preferences.themeMode.useDarkTheme(androidx.compose.foundation.isSystemInDarkTheme())
    WavyTheme(darkTheme = darkTheme, accent = preferences.accent) {
        SideEffect {
            val window = (context as Activity).window
            val bars = WindowCompat.getInsetsController(window, window.decorView)
            bars.isAppearanceLightStatusBars = !darkTheme
            bars.isAppearanceLightNavigationBars = !darkTheme
        }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                BottomNavigation(destination) { selected -> destination = selected }
            },
        ) { insets ->
            Column(Modifier.fillMaxSize().padding(insets)) {
                when (destination) {
                    AppDestination.HOME -> HomeScreen(
                        libraryState = libraryState,
                        playbackState = playbackState,
                        showArtwork = preferences.showArtwork,
                        onRequestAudio = { audioPermissionLauncher.launch(context.audioPermission()) },
                        onOpenAppSettings = { context.openAppSettings() },
                        permissionPermanentlyDenied = permissionStatus == AudioPermissionStatus.PERMANENTLY_DENIED,
                        onOpenLibrary = { destination = AppDestination.LIBRARY },
                        onOpenFavorites = { destination = AppDestination.FAVORITES },
                        onOpenNowPlaying = { destination = AppDestination.NOW_PLAYING },
                        onOpenAlbum = { id, title -> detailId = id; detailTitle = title; destination = AppDestination.ALBUM },
                        onPlaySongs = { songs, index -> playWithNotificationPermission(songs, index, context, notificationPermissionAsked, { pendingPlayback = it }, { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }, playbackViewModel, { destination = AppDestination.NOW_PLAYING }) },
                        onFavorite = libraryViewModel::setFavorite,
                        onRefresh = libraryViewModel::refresh,
                    )
                    AppDestination.LIBRARY -> LibraryScreen(
                        state = libraryState,
                        showArtwork = preferences.showArtwork,
                        onRequestAudio = { audioPermissionLauncher.launch(context.audioPermission()) },
                        onOpenAppSettings = { context.openAppSettings() },
                        permissionPermanentlyDenied = permissionStatus == AudioPermissionStatus.PERMANENTLY_DENIED,
                        onQuery = libraryViewModel::setQuery,
                        onSection = libraryViewModel::setSection,
                        onRefresh = libraryViewModel::refresh,
                        onSort = { libraryViewModel.setSort(it); settingsViewModel.setLibrarySort(it) },
                        onDirection = { libraryViewModel.setSortDirection(it); settingsViewModel.setSortDirection(it) },
                        onPlaySongs = { songs, index -> playWithNotificationPermission(songs, index, context, notificationPermissionAsked, { pendingPlayback = it }, { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }, playbackViewModel, { destination = AppDestination.NOW_PLAYING }) },
                        onOpenAlbum = { album -> detailId = album.id.toString(); detailTitle = album.title; destination = AppDestination.ALBUM },
                        onOpenArtist = { artist -> detailId = artist; detailTitle = artist; destination = AppDestination.ARTIST },
                        onOpenFolder = { folder -> detailId = folder; detailTitle = folder; destination = AppDestination.FOLDER },
                        onOpenPlaylist = { id, title -> detailId = id; detailTitle = title; destination = AppDestination.PLAYLIST },
                        onCreatePlaylist = libraryViewModel::createPlaylist,
                        onRenamePlaylist = libraryViewModel::renamePlaylist,
                        onDeletePlaylist = libraryViewModel::deletePlaylist,
                        onAddToPlaylist = libraryViewModel::addToPlaylist,
                        onFavorite = libraryViewModel::setFavorite,
                        onQueue = playbackViewModel::addToQueue,
                        onPlayNext = playbackViewModel::playNext,
                    )
                    AppDestination.QUEUE -> QueueScreen(
                        state = playbackState,
                        onPlayItem = playbackViewModel::playQueueItem,
                        onMove = playbackViewModel::moveQueueItem,
                        onRemove = playbackViewModel::removeFromQueue,
                        onClear = playbackViewModel::clearQueue,
                        onOpenNowPlaying = { destination = AppDestination.NOW_PLAYING },
                    )
                    AppDestination.SETTINGS -> SettingsScreen(
                        preferences = preferences,
                        appVersion = BuildConfig.VERSION_NAME,
                        onTheme = settingsViewModel::setTheme,
                        onAccent = settingsViewModel::setAccent,
                        onResumePosition = settingsViewModel::setResumeLastPosition,
                        onRememberShuffle = settingsViewModel::setRememberShuffle,
                        onLibrarySort = { libraryViewModel.setSort(it); settingsViewModel.setLibrarySort(it) },
                        onSortDirection = { libraryViewModel.setSortDirection(it); settingsViewModel.setSortDirection(it) },
                        onShowArtwork = settingsViewModel::setShowArtwork,
                        sleepTimerSeconds = playbackState.sleepTimerRemainingSeconds,
                        onSleepTimer = playbackViewModel::setSleepTimer,
                        notificationsEnabled = notificationPermission.takeIf { Build.VERSION.SDK_INT >= 33 },
                        onNotificationSettings = { context.openAppSettings() },
                    )
                    AppDestination.NOW_PLAYING -> NowPlayingScreen(
                        state = playbackState,
                        songs = (libraryState as? MusicLibraryUiState.Ready)?.songs.orEmpty(),
                        favorites = (libraryState as? MusicLibraryUiState.Ready)?.favorites.orEmpty(),
                        showArtwork = preferences.showArtwork,
                        onBack = { destination = AppDestination.HOME },
                        onTogglePlay = playbackViewModel::togglePlayPause,
                        onPrevious = playbackViewModel::previous,
                        onNext = playbackViewModel::next,
                        onSeek = playbackViewModel::seek,
                        onShuffle = playbackViewModel::toggleShuffle,
                        onRepeat = playbackViewModel::cycleRepeat,
                        onFavorite = libraryViewModel::setFavorite,
                        onQueue = { destination = AppDestination.QUEUE },
                        onSleepTimer = playbackViewModel::setSleepTimer,
                    )
                    AppDestination.ALBUM, AppDestination.ARTIST, AppDestination.FOLDER, AppDestination.FAVORITES, AppDestination.PLAYLIST -> {
                        SongDetailScreen(
                            destination = destination.name,
                            id = detailId,
                            title = detailTitle,
                            state = libraryState,
                            playlistTracks = playlistTracks,
                            showArtwork = preferences.showArtwork,
                            onBack = { destination = AppDestination.LIBRARY },
                            onPlaySongs = { songs, index -> playWithNotificationPermission(songs, index, context, notificationPermissionAsked, { pendingPlayback = it }, { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }, playbackViewModel, { destination = AppDestination.NOW_PLAYING }) },
                            onFavorite = libraryViewModel::setFavorite,
                            onAddToPlaylist = libraryViewModel::addToPlaylist,
                            onRemoveFromPlaylist = libraryViewModel::removeFromPlaylist,
                            onReorderPlaylist = libraryViewModel::reorderPlaylist,
                            onRenamePlaylist = libraryViewModel::renamePlaylist,
                            onDeletePlaylist = libraryViewModel::deletePlaylist,
                            onAddToQueue = playbackViewModel::addToQueue,
                            onPlayNext = playbackViewModel::playNext,
                        )
                    }
                }
                if (destination != AppDestination.NOW_PLAYING) MiniPlayer(
                    playbackState,
                    preferences.showArtwork,
                    onOpen = { destination = AppDestination.NOW_PLAYING },
                    onTogglePlay = playbackViewModel::togglePlayPause,
                    onNext = playbackViewModel::next,
                )
            }
        }
    }
}

@Composable
private fun BottomNavigation(destination: AppDestination, onSelect: (AppDestination) -> Unit) {
    val selected = when (destination) {
        AppDestination.LIBRARY, AppDestination.ALBUM, AppDestination.ARTIST, AppDestination.FOLDER,
        AppDestination.FAVORITES, AppDestination.PLAYLIST -> AppDestination.LIBRARY
        else -> destination
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
        listOf(AppDestination.HOME, AppDestination.LIBRARY, AppDestination.QUEUE, AppDestination.SETTINGS).forEach { item ->
            val icon = when (item) {
                AppDestination.HOME -> R.drawable.ic_nav_home
                AppDestination.LIBRARY -> R.drawable.ic_nav_library
                AppDestination.QUEUE -> R.drawable.ic_nav_queue
                else -> R.drawable.ic_nav_settings
            }
            Column(
                modifier = Modifier.weight(1f).clickable(role = Role.Tab, onClick = { onSelect(item) })
                    .semantics { contentDescription = "${item.name.lowercase()} tab${if (selected == item) ", selected" else ""}" }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(painterResource(icon), null, colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                    if (selected == item) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                ))
                Text(item.name.lowercase().replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.labelSmall,
                    color = if (selected == item) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun android.content.Context.hasAudioPermission(): Boolean = ContextCompat.checkSelfPermission(this, audioPermission()) == PackageManager.PERMISSION_GRANTED
private fun android.content.Context.hasNotificationPermission(): Boolean = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
private fun android.content.Context.audioPermission(): String = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
private fun android.content.Context.shouldShowAudioRationale(): Boolean = (this as? Activity)?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, audioPermission()) } ?: false
private fun android.content.Context.openAppSettings() {
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun playWithNotificationPermission(
    songs: List<Song>,
    index: Int,
    context: android.content.Context,
    asked: Boolean,
    hold: (() -> Unit) -> Unit,
    request: () -> Unit,
    playback: PlaybackViewModel,
    openPlayer: () -> Unit,
) {
    val play = { playback.playSongs(songs, index); openPlayer() }
    if (Build.VERSION.SDK_INT >= 33 && !asked && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
        hold(play)
        request()
    } else play()
}
