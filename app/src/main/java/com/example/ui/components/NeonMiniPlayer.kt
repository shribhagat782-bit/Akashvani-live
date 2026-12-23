package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlaybackStatusKind
import com.example.data.RadioStation
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.NeonCyanBlue
import com.example.ui.theme.NeonElectricBlue
import com.example.ui.theme.NeonHotPink
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRoyalViolet
import com.example.ui.theme.OfflineCoral
import com.example.ui.theme.TextLavenderLight
import com.example.ui.theme.TextPureWhite

@Composable
fun NeonMiniPlayer(
    station: RadioStation,
    isPlaying: Boolean,
    isConnecting: Boolean,
    statusText: String,
    statusKind: PlaybackStatusKind,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = shape,
                    ambientColor = NeonElectricBlue.copy(alpha = 0.45f),
                    spotColor = NeonHotPink.copy(alpha = 0.45f)
                )
                .clip(shape)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xF00B1440),
                            Color(0xF0170C36),
                            Color(0xF0380938)
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(NeonCyanBlue.copy(alpha = 0.85f), NeonRoyalViolet, NeonHotPink.copy(alpha = 0.85f))
                    ),
                    shape = shape
                )
                .clickable(onClick = onExpand)
                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                .testTag("mini_player_bar"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Miniature glowing circular artwork
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .border(width = 1.5.dp, brush = NeonRingSweepBrush, shape = CircleShape)
                    .padding(2.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.akashvani_launcher_icon_1798002530688),
                    contentDescription = stringResource(R.string.cd_station_artwork),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = station.name.uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = TextPureWhite,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isPlaying) {
                        Spacer(modifier = Modifier.width(6.dp))
                        MiniEqualizerBars(isPlaying = true, height = 12.dp)
                    }
                }
                val subtitleColor = when (statusKind) {
                    PlaybackStatusKind.LIVE -> LiveEmerald
                    PlaybackStatusKind.OFFLINE -> OfflineCoral
                    PlaybackStatusKind.CONNECTING -> NeonCyanBlue
                    else -> TextLavenderLight
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium.copy(color = subtitleColor),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Play / Pause circle button inside 48.dp touch target
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier.testTag("mini_player_toggle")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            brush = if (isPlaying) {
                                Brush.linearGradient(listOf(NeonMagenta, NeonHotPink))
                            } else {
                                Brush.linearGradient(listOf(NeonElectricBlue, NeonRoyalViolet))
                            }
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            color = TextPureWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.action_play_pause),
                            tint = TextPureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("mini_player_close")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_close_player),
                    tint = TextLavenderLight,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
