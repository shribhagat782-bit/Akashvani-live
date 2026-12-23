package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppTab
import com.example.data.PlaybackStatusKind
import com.example.data.RadioUiState
import com.example.ui.components.NeonBackdrop
import com.example.ui.components.NeonBottomDock
import com.example.ui.components.NeonCircularPlayerHero
import com.example.ui.components.NeonRingSweepBrush
import com.example.ui.components.NeonWaveformLogo
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.NeonCyanBlue
import com.example.ui.theme.NeonElectricBlue
import com.example.ui.theme.NeonHotPink
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRoyalViolet
import com.example.ui.theme.OfflineCoral
import com.example.ui.theme.RecordingCrimson
import com.example.ui.theme.TextLavenderLight
import com.example.ui.theme.TextPureWhite
import com.example.viewmodel.AkashvaniViewModel

/**
 * Full-screen Now Playing radio experience faithfully styled after the attached
 * neon blue-to-magenta Music Player reference image.
 */
@Composable
fun NowPlayingScreen(
    uiState: RadioUiState,
    onMinimize: () -> Unit,
    onOpenSearch: () -> Unit,
    onRefresh: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onShuffle: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleRecord: () -> Unit,
    onClosePlayer: () -> Unit,
    onSelectTab: (AppTab) -> Unit
) {
    BackHandler(onBack = onMinimize)

    val station = uiState.currentStation ?: return
    val isFav = remember(uiState.favorites, station.id) {
        uiState.favorites.any { it.id == station.id }
    }

    val pulseTransition = rememberInfiniteTransition(label = "live_bar_pulse")
    val barProgress by pulseTransition.animateFloat(
        initialValue = 0.36f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar_progress"
    )
    val recBlinkAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rec_blink"
    )

    NeonBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar matching reference layout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier.testTag("player_minimize_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_minimize),
                        tint = TextPureWhite,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeonWaveformLogo(isAnimating = uiState.isPlaying, height = 26.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = station.state.ifBlank { stringResource(R.string.app_name) },
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = TextPureWhite,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("player_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.action_open_search),
                        tint = TextPureWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = onClosePlayer,
                    modifier = Modifier.testTag("player_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close_player),
                        tint = TextPureWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Centerpiece & controls container
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // Glowing Circular Artwork flanked by Electric Blue & Magenta Equalizer Bars
                NeonCircularPlayerHero(
                    isPlaying = uiState.isPlaying,
                    isConnecting = uiState.isConnecting
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Station Title + Glowing Heart Icon (matching "Dil Se Dil Tak ♡")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = station.name,
                        style = MaterialTheme.typography.displaySmall.copy(
                            color = TextPureWhite,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("player_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.action_favorite),
                            tint = if (isFav) NeonHotPink else Color(0xFFFF4DA6),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Subtitle with live status indicator
                val statusColor = when {
                    uiState.isRecording -> RecordingCrimson
                    uiState.statusKind == PlaybackStatusKind.LIVE -> LiveEmerald
                    uiState.statusKind == PlaybackStatusKind.OFFLINE -> OfflineCoral
                    uiState.statusKind == PlaybackStatusKind.CONNECTING -> NeonCyanBlue
                    else -> TextLavenderLight
                }
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                statusColor.copy(alpha = if (uiState.isRecording) recBlinkAlpha else 1f)
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${station.state}  •  ${uiState.statusText}",
                        style = MaterialTheme.typography.bodyLarge.copy(color = TextLavenderLight),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Glowing Neon Live Progress Bar + White Thumb (matching reference slider)
                val progressFraction = when {
                    uiState.isRecording -> ((uiState.recordingElapsedSeconds % 60L) / 60f).coerceIn(0.08f, 0.96f)
                    uiState.isPlaying -> barProgress
                    uiState.isConnecting -> 0.25f
                    else -> 0.05f
                }

                NeonLiveProgressBar(
                    fraction = progressFraction,
                    isRecording = uiState.isRecording,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = AkashvaniViewModel.formatDuration(
                            if (uiState.isRecording) uiState.recordingElapsedSeconds else uiState.liveElapsedSeconds
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = TextPureWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = when {
                            uiState.isRecording -> "REC"
                            uiState.isPlaying -> "LIVE"
                            uiState.isConnecting -> "SYNC"
                            else -> "AIR"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = if (uiState.isRecording) RecordingCrimson else TextPureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // 5-Control Playback Row matching reference image
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Shuffle / Random
                    IconButton(
                        onClick = onShuffle,
                        modifier = Modifier.testTag("player_shuffle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = stringResource(R.string.action_shuffle),
                            tint = TextPureWhite,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    // Previous Station
                    IconButton(
                        onClick = onPrevious,
                        modifier = Modifier.testTag("player_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.action_previous),
                            tint = TextPureWhite,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    // Primary Center Play / Pause Button with Neon Blue->Violet->Pink Halo
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .shadow(
                                elevation = 24.dp,
                                shape = CircleShape,
                                ambientColor = NeonElectricBlue.copy(alpha = 0.65f),
                                spotColor = NeonHotPink.copy(alpha = 0.65f)
                            )
                            .clip(CircleShape)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF1A144A),
                                        Color(0xFF0A0A2A)
                                    )
                                )
                            )
                            .border(width = 3.2.dp, brush = NeonRingSweepBrush, shape = CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.3f)),
                                onClick = onTogglePlay
                            )
                            .testTag("player_play_pause_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (uiState.isConnecting) {
                            CircularProgressIndicator(
                                color = TextPureWhite,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(30.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (uiState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.action_play_pause),
                                tint = TextPureWhite,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    // Next Station
                    IconButton(
                        onClick = onNext,
                        modifier = Modifier.testTag("player_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.action_next),
                            tint = TextPureWhite,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    // Record Live Stream Button
                    IconButton(
                        onClick = onToggleRecord,
                        modifier = Modifier.testTag("player_record_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (uiState.isRecording) RecordingCrimson.copy(alpha = recBlinkAlpha)
                                    else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (uiState.isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = stringResource(
                                    if (uiState.isRecording) R.string.action_stop_record else R.string.action_record
                                ),
                                tint = TextPureWhite,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Subtle Refresh Stream Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                        .clickable(onClick = onRefresh)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.action_refresh),
                        tint = NeonCyanBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (uiState.isRefreshing) "Refreshing…" else "Sync Stations",
                        style = MaterialTheme.typography.labelMedium.copy(color = TextLavenderLight)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Floating bottom dock mirroring the reference screen
            NeonBottomDock(
                selectedTab = uiState.selectedTab,
                onSelectTab = { tab ->
                    onSelectTab(tab)
                    onMinimize()
                }
            )
        }
    }
}

@Composable
private fun NeonLiveProgressBar(
    fraction: Float,
    isRecording: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .height(22.dp)
    ) {
        val trackHeight = 6.dp.toPx()
        val cy = size.height / 2f
        val top = cy - trackHeight / 2f
        val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

        // Background track
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset(0f, top),
            size = Size(size.width, trackHeight),
            cornerRadius = corner
        )

        val clamped = fraction.coerceIn(0.02f, 1f)
        val fillW = size.width * clamped

        // Ambient glow behind active bar
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = if (isRecording) listOf(NeonHotPink, RecordingCrimson)
                else listOf(NeonElectricBlue, NeonMagenta, NeonHotPink)
            ),
            topLeft = Offset(0f, top - 3.dp.toPx()),
            size = Size(fillW, trackHeight + 6.dp.toPx()),
            cornerRadius = CornerRadius(trackHeight, trackHeight),
            alpha = 0.35f
        )

        // Crisp filled neon track
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = if (isRecording) listOf(NeonMagenta, RecordingCrimson)
                else listOf(NeonMagenta, NeonHotPink)
            ),
            topLeft = Offset(0f, top),
            size = Size(fillW, trackHeight),
            cornerRadius = corner
        )

        // White glowing thumb
        val thumbRadius = 8.5.dp.toPx()
        val thumbX = fillW.coerceIn(thumbRadius, size.width - thumbRadius)
        drawCircle(
            color = Color.White.copy(alpha = 0.35f),
            radius = thumbRadius + 3.dp.toPx(),
            center = Offset(thumbX, cy)
        )
        drawCircle(
            color = Color.White,
            radius = thumbRadius,
            center = Offset(thumbX, cy)
        )
    }
}
