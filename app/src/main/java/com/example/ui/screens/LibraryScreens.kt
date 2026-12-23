package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RadioStation
import com.example.data.RecordingItem
import com.example.ui.components.MiniEqualizerBars
import com.example.ui.theme.NeonCyanBlue
import com.example.ui.theme.NeonElectricBlue
import com.example.ui.theme.NeonHotPink
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRoyalViolet
import com.example.ui.theme.OfflineCoral
import com.example.ui.theme.TextLavenderLight
import com.example.ui.theme.TextMutedSlate
import com.example.ui.theme.TextPureWhite
import com.example.viewmodel.AkashvaniViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FavoritesScreen(
    favorites: List<RadioStation>,
    currentStationId: String?,
    isPlaying: Boolean,
    bottomContentPadding: Dp,
    onStationClick: (RadioStation) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (favorites.isEmpty()) {
            NeonEmptyState(
                icon = Icons.Outlined.FavoriteBorder,
                title = stringResource(R.string.empty_favorites_title),
                subtitle = stringResource(R.string.empty_favorites_subtitle)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 8.dp,
                    bottom = bottomContentPadding
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items = favorites, key = { it.id }) { station ->
                    val isActive = station.id == currentStationId
                    val cardShape = RoundedCornerShape(20.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(
                                if (isActive) {
                                    Brush.horizontalGradient(listOf(Color(0xD91A1652), Color(0xD9480C4B)))
                                } else {
                                    Brush.horizontalGradient(listOf(Color(0xB80E1236), Color(0xB8180E38)))
                                }
                            )
                            .border(
                                width = if (isActive) 1.5.dp else 1.dp,
                                brush = if (isActive) {
                                    Brush.horizontalGradient(listOf(NeonCyanBlue, NeonHotPink))
                                } else {
                                    Brush.horizontalGradient(
                                        listOf(NeonHotPink.copy(alpha = 0.35f), NeonElectricBlue.copy(alpha = 0.25f))
                                    )
                                },
                                shape = cardShape
                            )
                            .clickable { onStationClick(station) }
                            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
                            .testTag("favorite_item_${station.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(NeonMagenta, NeonHotPink))),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isActive && isPlaying) {
                                MiniEqualizerBars(isPlaying = true, height = 16.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = TextPureWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = station.name,
                                style = MaterialTheme.typography.titleMedium.copy(color = TextPureWhite),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = station.state,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (isActive) NeonCyanBlue else TextLavenderLight
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = { onRemoveFavorite(station.id) },
                            modifier = Modifier.testTag("remove_favorite_${station.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = OfflineCoral,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecordingsScreen(
    recordings: List<RecordingItem>,
    playingRecordingId: String?,
    playbackPositionMs: Long,
    playbackDurationMs: Long,
    bottomContentPadding: Dp,
    onTogglePlayRecording: (RecordingItem) -> Unit,
    onSeekRecording: (Long) -> Unit,
    onDeleteRecording: (RecordingItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormat = SimpleDateFormat("dd MMM • hh:mm a", Locale.getDefault())

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (recordings.isEmpty()) {
            NeonEmptyState(
                icon = Icons.Rounded.Mic,
                title = stringResource(R.string.empty_recordings_title),
                subtitle = stringResource(R.string.empty_recordings_subtitle)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 8.dp,
                    bottom = bottomContentPadding
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items = recordings, key = { it.id }) { item ->
                    val isPlayingThis = playingRecordingId == item.id
                    val cardShape = RoundedCornerShape(20.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(
                                if (isPlayingThis) {
                                    Brush.horizontalGradient(listOf(Color(0xD91A1652), Color(0xD9480C4B)))
                                } else {
                                    Brush.horizontalGradient(listOf(Color(0xB80E1236), Color(0xB8180E38)))
                                }
                            )
                            .border(
                                width = if (isPlayingThis) 1.5.dp else 1.dp,
                                brush = if (isPlayingThis) {
                                    Brush.horizontalGradient(listOf(NeonCyanBlue, NeonHotPink))
                                } else {
                                    Brush.horizontalGradient(
                                        listOf(NeonElectricBlue.copy(alpha = 0.35f), NeonRoyalViolet.copy(alpha = 0.35f))
                                    )
                                },
                                shape = cardShape
                            )
                            .clickable { onTogglePlayRecording(item) }
                            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
                            .testTag("recording_item_${item.id}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isPlayingThis) {
                                            Brush.linearGradient(listOf(NeonMagenta, NeonHotPink))
                                        } else {
                                            Brush.linearGradient(listOf(NeonElectricBlue, NeonRoyalViolet))
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlayingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.action_play_pause),
                                    tint = TextPureWhite,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.stationName,
                                    style = MaterialTheme.typography.titleMedium.copy(color = TextPureWhite),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${AkashvaniViewModel.formatDuration(item.durationSeconds)}  •  ${dateFormat.format(Date(item.createdAtMillis))}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (isPlayingThis) NeonCyanBlue else TextLavenderLight
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = { onDeleteRecording(item) },
                                modifier = Modifier.testTag("delete_recording_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = OfflineCoral,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        if (isPlayingThis && playbackDurationMs > 0L) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Slider(
                                value = playbackPositionMs.coerceIn(0L, playbackDurationMs).toFloat(),
                                onValueChange = { onSeekRecording(it.toLong()) },
                                valueRange = 0f..playbackDurationMs.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = TextPureWhite,
                                    activeTrackColor = NeonHotPink,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 10.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = AkashvaniViewModel.formatDuration(playbackPositionMs / 1000L),
                                    style = MaterialTheme.typography.labelSmall.copy(color = TextPureWhite)
                                )
                                Text(
                                    text = AkashvaniViewModel.formatDuration(playbackDurationMs / 1000L),
                                    style = MaterialTheme.typography.labelSmall.copy(color = TextMutedSlate)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NeonEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .padding(top = 92.dp, start = 28.dp, end = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(NeonRoyalViolet.copy(alpha = 0.45f), Color.Transparent)
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(listOf(NeonCyanBlue, NeonHotPink)),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TextPureWhite,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(color = TextPureWhite),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = TextLavenderLight,
                fontWeight = FontWeight.Normal
            ),
            textAlign = TextAlign.Center
        )
    }
}
