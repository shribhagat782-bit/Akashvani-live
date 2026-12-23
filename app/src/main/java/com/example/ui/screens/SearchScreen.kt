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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DefaultStations
import com.example.data.RadioStation
import com.example.ui.theme.NeonCyanBlue
import com.example.ui.theme.NeonElectricBlue
import com.example.ui.theme.NeonHotPink
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRoyalViolet
import com.example.ui.theme.TextLavenderLight
import com.example.ui.theme.TextMutedSlate
import com.example.ui.theme.TextPureWhite

@Composable
fun SearchScreen(
    stations: List<RadioStation>,
    searchQuery: String,
    selectedStateFilter: String?,
    currentStationId: String?,
    isPlaying: Boolean,
    bottomContentPadding: Dp,
    onQueryChange: (String) -> Unit,
    onStateFilterClick: (String?) -> Unit,
    onStationClick: (RadioStation) -> Unit,
    modifier: Modifier = Modifier
) {
    val allStates = remember(stations) {
        DefaultStations.groupByState(stations).map { it.first }
    }

    val filtered = remember(stations, searchQuery, selectedStateFilter) {
        val q = searchQuery.trim().lowercase()
        stations.filter { station ->
            val matchesState = selectedStateFilter == null || station.state.equals(selectedStateFilter, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                station.name.lowercase().contains(q) ||
                station.state.lowercase().contains(q)
            matchesState && matchesQuery
        }
    }

    val grouped = remember(filtered) { DefaultStations.groupByState(filtered) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 660.dp)
                .fillMaxSize()
        ) {
            // Neon glowing search bar
            val searchShape = RoundedCornerShape(22.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .height(54.dp)
                    .clip(searchShape)
                    .background(Color(0xCC0D1033))
                    .border(
                        width = 1.3.dp,
                        brush = Brush.horizontalGradient(
                            listOf(NeonCyanBlue.copy(alpha = 0.8f), NeonRoyalViolet, NeonHotPink.copy(alpha = 0.8f))
                        ),
                        shape = searchShape
                    )
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = NeonCyanBlue,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_hint),
                            style = MaterialTheme.typography.bodyLarge.copy(color = TextMutedSlate)
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPureWhite),
                        cursorBrush = SolidColor(NeonHotPink),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.testTag("search_clear_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_clear),
                                tint = TextPureWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Horizontal state filter pills
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "all_states") {
                    NeonFilterChip(
                        label = "ALL (${stations.size})",
                        selected = selectedStateFilter == null,
                        onClick = { onStateFilterClick(null) }
                    )
                }
                items(items = allStates, key = { it }) { stateName ->
                    NeonFilterChip(
                        label = stateName,
                        selected = selectedStateFilter == stateName,
                        onClick = { onStateFilterClick(stateName) }
                    )
                }
            }

            if (grouped.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 60.dp, start = 24.dp, end = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = NeonHotPink.copy(alpha = 0.6f),
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.empty_stations),
                        style = MaterialTheme.typography.titleMedium.copy(color = TextLavenderLight)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 4.dp,
                        bottom = bottomContentPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(items = grouped, key = { _, pair -> pair.first }) { index, (stateName, list) ->
                        StateStationGroupCard(
                            stateName = stateName,
                            stations = list,
                            themeIndex = index,
                            currentStationId = currentStationId,
                            isPlaying = isPlaying,
                            onStationClick = onStationClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NeonFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .height(38.dp)
            .clip(shape)
            .background(
                brush = if (selected) {
                    Brush.horizontalGradient(listOf(NeonElectricBlue, NeonMagenta))
                } else {
                    Brush.horizontalGradient(listOf(Color(0x9912163D), Color(0x9912163D)))
                }
            )
            .border(
                width = 1.dp,
                color = if (selected) Color.White.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.16f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = if (selected) TextPureWhite else TextLavenderLight,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
            ),
            maxLines = 1
        )
    }
}
