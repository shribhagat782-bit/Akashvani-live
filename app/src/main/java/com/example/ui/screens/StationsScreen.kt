package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DefaultStations
import com.example.data.RadioStation
import com.example.ui.components.MiniEqualizerBars
import com.example.ui.components.NeonRingSweepBrush
import com.example.ui.theme.NeonCyanBlue
import com.example.ui.theme.NeonElectricBlue
import com.example.ui.theme.NeonHotPink
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRoyalViolet
import com.example.ui.theme.PillBerryEnd
import com.example.ui.theme.PillBerryStart
import com.example.ui.theme.PillBlueEnd
import com.example.ui.theme.PillBlueStart
import com.example.ui.theme.PillCyanEnd
import com.example.ui.theme.PillCyanStart
import com.example.ui.theme.PillIndigoEnd
import com.example.ui.theme.PillIndigoStart
import com.example.ui.theme.PillMagentaEnd
import com.example.ui.theme.PillMagentaStart
import com.example.ui.theme.PillVioletEnd
import com.example.ui.theme.PillVioletStart
import com.example.ui.theme.TextLavenderLight
import com.example.ui.theme.TextPureWhite

private val pillGradients = listOf(
    listOf(PillBlueStart, PillBlueEnd),
    listOf(PillVioletStart, PillVioletEnd),
    listOf(PillMagentaStart, PillMagentaEnd),
    listOf(PillIndigoStart, PillIndigoEnd),
    listOf(PillCyanStart, PillCyanEnd),
    listOf(PillBerryStart, PillBerryEnd)
)

@Composable
fun StationsScreen(
    stations: List<RadioStation>,
    currentStation: RadioStation?,
    isPlaying: Boolean,
    bottomContentPadding: Dp,
    onStationClick: (RadioStation) -> Unit,
    onShuffleClick: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier
) {
    val grouped = remember(stations) { DefaultStations.groupByState(stations) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (grouped.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 80.dp, start = 24.dp, end = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Radio,
                    contentDescription = null,
                    tint = NeonCyanBlue.copy(alpha = 0.7f),
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.empty_stations),
                    style = MaterialTheme.typography.titleMedium.copy(color = TextLavenderLight)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 6.dp,
                    bottom = bottomContentPadding
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "hero_banner") {
                    FeaturedLiveHeroCard(
                        stationCount = stations.size,
                        stateCount = grouped.size,
                        currentStation = currentStation,
                        isPlaying = isPlaying,
                        onPrimaryClick = {
                            if (currentStation != null) onOpenNowPlaying()
                            else stations.firstOrNull()?.let(onStationClick)
                        },
                        onShuffleClick = onShuffleClick
                    )
                }

                itemsIndexed(
                    items = grouped,
                    key = { _, item -> item.first }
                ) { index, (stateName, stateStations) ->
                    StateStationGroupCard(
                        stateName = stateName,
                        stations = stateStations,
                        themeIndex = index,
                        currentStationId = currentStation?.id,
                        isPlaying = isPlaying,
                        onStationClick = onStationClick
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedLiveHeroCard(
    stationCount: Int,
    stateCount: Int,
    currentStation: RadioStation?,
    isPlaying: Boolean,
    onPrimaryClick: () -> Unit,
    onShuffleClick: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xD90A1D54),
                        Color(0xCC1B0F42),
                        Color(0xD9470A43)
                    )
                )
            )
            .border(
                width = 1.25.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(NeonCyanBlue.copy(alpha = 0.8f), NeonRoyalViolet, NeonHotPink.copy(alpha = 0.8f))
                ),
                shape = shape
            )
            .clickable(onClick = onPrimaryClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("featured_hero_card"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .border(width = 2.4.dp, brush = NeonRingSweepBrush, shape = CircleShape)
                .padding(3.dp)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.akashvani_launcher_icon_1798002530688),
                contentDescription = stringResource(R.string.cd_app_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = currentStation?.name ?: "All India Radio",
                style = MaterialTheme.typography.titleLarge.copy(
                    color = TextPureWhite,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (currentStation != null) {
                    "${currentStation.state} • ${if (isPlaying) "LIVE NOW" else "TAP TO OPEN"}"
                } else {
                    "$stationCount Live Stations • $stateCount Regions"
                },
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = if (isPlaying) NeonCyanBlue else TextLavenderLight
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Quick Shuffle circle button
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                .clickable(onClick = onShuffleClick)
                .testTag("hero_shuffle_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = stringResource(R.string.action_shuffle),
                tint = TextPureWhite,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Play / Now Playing glowing circle
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(NeonMagenta, NeonHotPink)))
                .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isPlaying) {
                MiniEqualizerBars(isPlaying = true, height = 16.dp)
            } else {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.action_play_pause),
                    tint = TextPureWhite,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun StateStationGroupCard(
    stateName: String,
    stations: List<RadioStation>,
    themeIndex: Int,
    currentStationId: String?,
    isPlaying: Boolean,
    onStationClick: (RadioStation) -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(22.dp)
    val borderAccent = if (themeIndex % 2 == 0) {
        Brush.horizontalGradient(
            listOf(NeonCyanBlue.copy(alpha = 0.48f), NeonRoyalViolet.copy(alpha = 0.32f), NeonHotPink.copy(alpha = 0.4f))
        )
    } else {
        Brush.horizontalGradient(
            listOf(NeonHotPink.copy(alpha = 0.48f), NeonRoyalViolet.copy(alpha = 0.32f), NeonCyanBlue.copy(alpha = 0.4f))
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(Color(0xA60B0E2E))
            .border(width = 1.dp, brush = borderAccent, shape = cardShape)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            Brush.verticalGradient(
                                if (themeIndex % 2 == 0) listOf(NeonCyanBlue, NeonElectricBlue)
                                else listOf(NeonHotPink, NeonMagenta)
                            )
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stateName,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = TextPureWhite,
                        letterSpacing = 1.3.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${stations.size}",
                    style = MaterialTheme.typography.labelSmall.copy(color = TextLavenderLight)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 3-column grid of neon pill station buttons matching the original HTML structure
        val rows = remember(stations) { stations.chunked(3) }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEachIndexed { rowIdx, rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEachIndexed { colIdx, station ->
                        val flatIdx = rowIdx * 3 + colIdx
                        val isActive = station.id == currentStationId
                        val gradientColors = pillGradients[(flatIdx + themeIndex) % pillGradients.size]
                        NeonStationTile(
                            station = station,
                            gradientColors = gradientColors,
                            isActive = isActive,
                            isPlaying = isActive && isPlaying,
                            onClick = { onStationClick(station) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun NeonStationTile(
    station: RadioStation,
    gradientColors: List<Color>,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tileShape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(58.dp)
            .clip(tileShape)
            .background(
                brush = Brush.linearGradient(
                    colors = if (isActive) {
                        listOf(NeonMagenta, NeonHotPink)
                    } else {
                        gradientColors.map { it.copy(alpha = 0.86f) }
                    }
                )
            )
            .border(
                width = if (isActive) 1.8.dp else 1.dp,
                brush = if (isActive) {
                    Brush.horizontalGradient(listOf(Color.White, NeonCyanBlue, Color.White))
                } else {
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.06f)))
                },
                shape = tileShape
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.3f)),
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag("station_tile_${station.id}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (isActive && isPlaying) {
                MiniEqualizerBars(isPlaying = true, height = 10.dp)
                Spacer(modifier = Modifier.height(2.dp))
            }
            Text(
                text = station.name.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    color = TextPureWhite,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (station.name.length > 14) 10.sp else 11.sp,
                    lineHeight = 13.sp
                ),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
