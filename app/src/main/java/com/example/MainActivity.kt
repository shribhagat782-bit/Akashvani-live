package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppTab
import com.example.ui.components.NeonBackdrop
import com.example.ui.components.NeonBottomDock
import com.example.ui.components.NeonMiniPlayer
import com.example.ui.components.NeonWaveformLogo
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.RecordingsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SplashOverlay
import com.example.ui.screens.StationsScreen
import com.example.ui.theme.AkashvaniTheme
import com.example.ui.theme.NeonCyanBlue
import com.example.ui.theme.NeonElectricBlue
import com.example.ui.theme.NeonHotPink
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.TextPureWhite
import com.example.viewmodel.AkashvaniViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            AkashvaniTheme {
                AkashvaniApp()
            }
        }
    }
}

@Composable
private fun AkashvaniApp(
    viewModel: AkashvaniViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Return to Stations tab when pressing Back on secondary tabs
    BackHandler(
        enabled = !uiState.isFullPlayerOpen && !uiState.showSplash && uiState.selectedTab != AppTab.STATIONS
    ) {
        viewModel.selectTab(AppTab.STATIONS)
    }

    val bottomPaddingForLists = if (uiState.currentStation != null) 184.dp else 108.dp

    Box(modifier = Modifier.fillMaxSize()) {
        NeonBackdrop {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                MainNeonTopBar(
                    isPlaying = uiState.isPlaying,
                    isRefreshing = uiState.isRefreshing,
                    onShuffleClick = { viewModel.playRandomStation() },
                    onSearchClick = { viewModel.selectTab(AppTab.SEARCH) },
                    onRefreshClick = { viewModel.refreshStations(silent = false) }
                )

                AnimatedContent(
                    targetState = uiState.selectedTab,
                    transitionSpec = {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                    },
                    label = "tab_content",
                    modifier = Modifier.weight(1f)
                ) { tab ->
                    when (tab) {
                        AppTab.STATIONS -> StationsScreen(
                            stations = uiState.stations,
                            currentStation = uiState.currentStation,
                            isPlaying = uiState.isPlaying,
                            bottomContentPadding = bottomPaddingForLists,
                            onStationClick = { viewModel.playStation(it, openPlayer = true) },
                            onShuffleClick = { viewModel.playRandomStation() },
                            onOpenNowPlaying = { viewModel.openFullPlayer() }
                        )

                        AppTab.FAVORITES -> FavoritesScreen(
                            favorites = uiState.favorites,
                            currentStationId = uiState.currentStation?.id,
                            isPlaying = uiState.isPlaying,
                            bottomContentPadding = bottomPaddingForLists,
                            onStationClick = { viewModel.playStation(it, openPlayer = true) },
                            onRemoveFavorite = { viewModel.removeFavorite(it) }
                        )

                        AppTab.SEARCH -> SearchScreen(
                            stations = uiState.stations,
                            searchQuery = uiState.searchQuery,
                            selectedStateFilter = uiState.selectedStateFilter,
                            currentStationId = uiState.currentStation?.id,
                            isPlaying = uiState.isPlaying,
                            bottomContentPadding = bottomPaddingForLists,
                            onQueryChange = viewModel::updateSearchQuery,
                            onStateFilterClick = viewModel::selectStateFilter,
                            onStationClick = { viewModel.playStation(it, openPlayer = true) }
                        )

                        AppTab.RECORDINGS -> RecordingsScreen(
                            recordings = uiState.recordings,
                            playingRecordingId = uiState.playingRecordingId,
                            playbackPositionMs = uiState.recordingPlaybackPositionMs,
                            playbackDurationMs = uiState.recordingPlaybackDurationMs,
                            bottomContentPadding = bottomPaddingForLists,
                            onTogglePlayRecording = viewModel::togglePlayRecording,
                            onSeekRecording = viewModel::seekRecording,
                            onDeleteRecording = viewModel::deleteRecording
                        )
                    }
                }
            }

            // Floating Mini Player + Floating Pill Bottom Dock
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                AnimatedVisibility(
                    visible = uiState.currentStation != null,
                    enter = slideInVertically { it / 2 } + fadeIn(),
                    exit = slideOutVertically { it / 2 } + fadeOut()
                ) {
                    uiState.currentStation?.let { station ->
                        NeonMiniPlayer(
                            station = station,
                            isPlaying = uiState.isPlaying,
                            isConnecting = uiState.isConnecting,
                            statusText = uiState.statusText,
                            statusKind = uiState.statusKind,
                            onExpand = viewModel::openFullPlayer,
                            onTogglePlay = viewModel::togglePlayPause,
                            onClose = viewModel::closePlayer,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }

                NeonBottomDock(
                    selectedTab = uiState.selectedTab,
                    onSelectTab = viewModel::selectTab
                )
            }
        }

        // Full-Screen Now Playing Player Overlay (mirrors attached reference image)
        AnimatedVisibility(
            visible = uiState.isFullPlayerOpen && uiState.currentStation != null,
            enter = slideInVertically(animationSpec = tween(320)) { it } + fadeIn(tween(220)),
            exit = slideOutVertically(animationSpec = tween(280)) { it } + fadeOut(tween(180))
        ) {
            NowPlayingScreen(
                uiState = uiState,
                onMinimize = viewModel::minimizeFullPlayer,
                onOpenSearch = {
                    viewModel.minimizeFullPlayer()
                    viewModel.selectTab(AppTab.SEARCH)
                },
                onRefresh = { viewModel.refreshStations(silent = false) },
                onTogglePlay = viewModel::togglePlayPause,
                onPrevious = viewModel::playPreviousStation,
                onNext = viewModel::playNextStation,
                onShuffle = viewModel::playRandomStation,
                onToggleFavorite = {
                    uiState.currentStation?.let(viewModel::toggleFavorite)
                },
                onToggleRecord = viewModel::toggleRecording,
                onClosePlayer = viewModel::closePlayer,
                onSelectTab = viewModel::selectTab
            )
        }

        // Transient Neon Toast Pill
        AnimatedVisibility(
            visible = uiState.transientMessage != null,
            enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
            exit = fadeOut(tween(200)) + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp, start = 20.dp, end = 20.dp)
        ) {
            val msg = uiState.transientMessage.orEmpty()
            val pillShape = RoundedCornerShape(999.dp)
            Box(
                modifier = Modifier
                    .clip(pillShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(NeonElectricBlue.copy(alpha = 0.94f), NeonMagenta.copy(alpha = 0.94f))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.45f), pillShape)
                    .padding(horizontal = 18.dp, vertical = 9.dp)
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelLarge.copy(color = TextPureWhite),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Animated Splash Overlay (auto-dismisses in 1.8s or tap to skip)
        AnimatedVisibility(
            visible = uiState.showSplash,
            enter = fadeIn(),
            exit = fadeOut(tween(420)),
            modifier = Modifier.fillMaxSize()
        ) {
            SplashOverlay(onDismiss = viewModel::dismissSplash)
        }
    }
}

@Composable
private fun MainNeonTopBar(
    isPlaying: Boolean,
    isRefreshing: Boolean,
    onShuffleClick: () -> Unit,
    onSearchClick: () -> Unit,
    onRefreshClick: () -> Unit
) {
    val spinTransition = rememberInfiniteTransition(label = "refresh_spin")
    val spinDegrees by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "refresh_angle"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onShuffleClick,
            modifier = Modifier.testTag("header_shuffle_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = stringResource(R.string.action_shuffle),
                tint = TextPureWhite,
                modifier = Modifier.size(24.dp)
            )
        }

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeonWaveformLogo(isAnimating = isPlaying, height = 24.dp)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge.copy(
                    color = TextPureWhite,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = onSearchClick,
            modifier = Modifier.testTag("header_search_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.action_open_search),
                tint = TextPureWhite,
                modifier = Modifier.size(24.dp)
            )
        }

        IconButton(
            onClick = onRefreshClick,
            modifier = Modifier.testTag("header_refresh_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.action_refresh),
                tint = if (isRefreshing) NeonCyanBlue else NeonHotPink.copy(alpha = 0.92f),
                modifier = Modifier
                    .size(24.dp)
                    .rotate(if (isRefreshing) spinDegrees else 0f)
            )
        }
    }
}
