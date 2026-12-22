package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.FloatingMiniPlayer
import com.example.ui.screens.DsaLabScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingOverlay
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.PresentationModeScreen
import com.example.ui.screens.StudioMoreScreen
import com.example.ui.theme.SoniqTheme
import com.example.viewmodel.MainTab
import com.example.viewmodel.SoniqViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: SoniqViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            SoniqTheme(
                darkTheme = settings.darkTheme,
                accentPreset = settings.accentPreset
            ) {
                SoniqAppShell(viewModel = viewModel)
            }
        }
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean): ImageVector = when (tab) {
    MainTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
    MainTab.LIBRARY -> if (selected) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic
    MainTab.PLAYLISTS -> if (selected) Icons.Rounded.QueueMusic else Icons.Outlined.QueueMusic
    MainTab.DSA_LAB -> if (selected) Icons.Rounded.Science else Icons.Outlined.Science
    MainTab.STUDIO -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
}

@Composable
private fun SoniqAppShell(viewModel: SoniqViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var showNowPlaying by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackMessage) {
        val msg = uiState.snackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackMessage()
        }
    }

    if (uiState.isLoading) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Initializing SONIQ offline audio & DSA engine…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }
        }
        return
    }

    val currentSong = uiState.songs.firstOrNull { it.id == uiState.currentSongId }
    val progress = if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isWideScreen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        if (currentSong != null) {
                            FloatingMiniPlayer(
                                song = currentSong,
                                isPlaying = playerState.isPlaying,
                                progress = progress,
                                reduceMotion = settings.reduceMotion,
                                onOpenNowPlaying = { showNowPlaying = true },
                                onTogglePlay = viewModel::togglePlayPause,
                                onSkipNext = viewModel::skipNext,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.padding(top = 12.dp)
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = { Icon(tabIcon(tab, selected), contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)
                    val screenPadding = PaddingValues(
                        top = innerPadding.calculateTopPadding(),
                        bottom = innerPadding.calculateBottomPadding() + if (isWideScreen && currentSong != null) 78.dp else 0.dp
                    )

                    Box(modifier = contentModifier) {
                        when (currentTab) {
                            MainTab.HOME -> HomeScreen(
                                uiState = uiState,
                                playerState = playerState,
                                reduceMotion = settings.reduceMotion,
                                onPlaySong = { viewModel.playSong(it) },
                                onTogglePlay = viewModel::togglePlayPause,
                                onEnqueueSong = viewModel::enqueueSong,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenNowPlaying = { showNowPlaying = true },
                                onOpenPlaylist = { plId ->
                                    viewModel.selectPlaylistDetail(plId)
                                    currentTab = MainTab.PLAYLISTS
                                },
                                onNavigateToLibrary = { currentTab = MainTab.LIBRARY },
                                onNavigateToPlaylists = { currentTab = MainTab.PLAYLISTS },
                                onNavigateToDsaLab = { currentTab = MainTab.DSA_LAB },
                                onStartPresentation = viewModel::startPresentationMode,
                                contentPadding = screenPadding
                            )

                            MainTab.LIBRARY -> LibraryScreen(
                                uiState = uiState,
                                playerState = playerState,
                                onPlaySong = { viewModel.playSong(it) },
                                onEnqueueSong = viewModel::enqueueSong,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onAddSongToPlaylist = { plId, sid -> viewModel.addSongToPlaylist(plId, sid) },
                                onDeleteSong = viewModel::deleteSongFromLibrary,
                                onQueryChange = viewModel::updateLibraryQuery,
                                onGenreChange = viewModel::updateGenreFilter,
                                onArtistChange = viewModel::updateArtistFilter,
                                onAlbumChange = viewModel::updateAlbumFilter,
                                onRunSort = viewModel::runLibrarySort,
                                onBstSearch = { viewModel.searchBstByExactTitle(it) },
                                onAddManualSong = viewModel::addManualDemoSong,
                                onImportAudioUris = viewModel::importLocalAudioUris,
                                onOpenDsaTab = { tab ->
                                    viewModel.selectDsaTab(tab)
                                    currentTab = MainTab.DSA_LAB
                                },
                                contentPadding = screenPadding
                            )

                            MainTab.PLAYLISTS -> PlaylistsScreen(
                                uiState = uiState,
                                playerState = playerState,
                                onSelectPlaylistDetail = viewModel::selectPlaylistDetail,
                                onCreatePlaylist = viewModel::createPlaylist,
                                onRenamePlaylist = viewModel::renamePlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onPlaySongInPlaylist = { sid, plId -> viewModel.playSong(sid, playlistId = plId) },
                                onPlayAll = { plId -> viewModel.activatePlaylist(plId, autoPlayFirst = true) },
                                onAddSongToPlaylist = viewModel::addSongToPlaylist,
                                onRemoveSongFromActive = viewModel::removeSongFromActivePlaylist,
                                onMoveSong = viewModel::moveSongInActivePlaylist,
                                onReverseActive = viewModel::reverseActivePlaylist,
                                onUndo = viewModel::undoLastPlaylistEdit,
                                contentPadding = screenPadding
                            )

                            MainTab.DSA_LAB -> DsaLabScreen(
                                uiState = uiState,
                                animSpeed = settings.animationSpeed,
                                onSelectDsaTab = viewModel::selectDsaTab,
                                onDllInsertBegin = { sid ->
                                    uiState.activePlaylistId?.let { viewModel.addSongToPlaylist(it, sid, atBeginning = true) }
                                },
                                onDllInsertEnd = { sid ->
                                    uiState.activePlaylistId?.let { viewModel.addSongToPlaylist(it, sid, atBeginning = false) }
                                },
                                onDllDeleteTail = {
                                    viewModel.playlistDll.tailSongId?.let { viewModel.removeSongFromActivePlaylist(it) }
                                },
                                onDllPrev = viewModel::skipPrevious,
                                onDllNext = viewModel::skipNext,
                                onDllReverse = viewModel::reverseActivePlaylist,
                                onDllTraverse = viewModel::logDllTraversal,
                                onQueueEnqueue = viewModel::enqueueSong,
                                onQueueDequeue = viewModel::dequeueAndPlay,
                                onQueuePeek = viewModel::peekQueue,
                                onQueueClear = viewModel::clearQueue,
                                onStackPushSample = {
                                    uiState.songs.randomOrNull()?.let { viewModel.playSong(it.id) }
                                },
                                onStackPopHistory = viewModel::popHistory,
                                onStackPeekHistory = viewModel::peekHistory,
                                onStackClearHistory = viewModel::clearHistory,
                                onUndo = viewModel::undoLastPlaylistEdit,
                                onRunSort = viewModel::runLibrarySort,
                                onBstSearch = { viewModel.searchBstByExactTitle(it) },
                                onBstTraverse = viewModel::runBstTraversal,
                                onBstRebuild = viewModel::rebuildBstFromLibrary,
                                onBstDeleteDemo = viewModel::deleteSongFromBstOnlyDemo,
                                onStartPresentation = viewModel::startPresentationMode,
                                contentPadding = screenPadding
                            )

                            MainTab.STUDIO -> StudioMoreScreen(
                                uiState = uiState,
                                playerState = playerState,
                                settings = settings,
                                onPlaySong = { viewModel.playSong(it) },
                                onDequeueAndPlay = viewModel::dequeueAndPlay,
                                onRemoveQueueItem = viewModel::removeQueueItem,
                                onMoveQueueItem = viewModel::moveQueueItem,
                                onClearQueue = viewModel::clearQueue,
                                onPopHistory = viewModel::popHistory,
                                onClearHistory = viewModel::clearHistory,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onToggleDarkTheme = viewModel::toggleDarkTheme,
                                onSelectAccent = viewModel::setAccentPreset,
                                onAnimSpeedChange = viewModel::setAnimationSpeed,
                                onToggleReduceMotion = viewModel::toggleReduceMotion,
                                onToggleAutoPlayNext = viewModel::toggleAutoPlayNext,
                                onExportJson = viewModel::exportPlaylistsJson,
                                onDismissExport = viewModel::dismissExportPreview,
                                onImportJson = viewModel::importPlaylistsJson,
                                onResetDemo = viewModel::resetDemoData,
                                onStartPresentation = viewModel::startPresentationMode,
                                contentPadding = screenPadding
                            )
                        }

                        if (isWideScreen && currentSong != null) {
                            FloatingMiniPlayer(
                                song = currentSong,
                                isPlaying = playerState.isPlaying,
                                progress = progress,
                                reduceMotion = settings.reduceMotion,
                                onOpenNowPlaying = { showNowPlaying = true },
                                onTogglePlay = viewModel::togglePlayPause,
                                onSkipNext = viewModel::skipNext,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Immersive Full-Screen Now Playing Overlay
        AnimatedVisibility(
            visible = showNowPlaying && currentSong != null,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            currentSong?.let { song ->
                NowPlayingOverlay(
                    song = song,
                    uiState = uiState,
                    playerState = playerState,
                    reduceMotion = settings.reduceMotion,
                    onClose = { showNowPlaying = false },
                    onTogglePlay = viewModel::togglePlayPause,
                    onNext = viewModel::skipNext,
                    onPrevious = viewModel::skipPrevious,
                    onSeek = viewModel::seekTo,
                    onVolumeChange = viewModel::setVolume,
                    onToggleMute = viewModel::toggleMute,
                    onSpeedChange = viewModel::setSpeed,
                    onToggleShuffle = viewModel::toggleShuffle,
                    onCycleRepeat = viewModel::cycleRepeatMode,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onPlaySong = { viewModel.playSong(it) }
                )
            }
        }

        // Full-Screen 10-Step Presentation Mode Overlay
        AnimatedVisibility(
            visible = uiState.presentationActive,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            PresentationModeScreen(
                steps = viewModel.presentationSteps,
                uiState = uiState,
                onExecuteStep = viewModel::executeCurrentPresentationStep,
                onGoToStep = viewModel::goToPresentationStep,
                onClose = viewModel::exitPresentationMode
            )
        }
    }
}
