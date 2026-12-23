package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppTab
import com.example.ui.theme.DividerTranslucent
import com.example.ui.theme.DockGlassSurface
import com.example.ui.theme.NeonCyanBlue
import com.example.ui.theme.NeonElectricBlue
import com.example.ui.theme.NeonHotPink
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRoyalViolet
import com.example.ui.theme.TextLavenderLight
import com.example.ui.theme.TextPureWhite

private data class DockTabSpec(
    val tab: AppTab,
    val labelRes: Int,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val testTag: String
)

private val dockTabs = listOf(
    DockTabSpec(AppTab.STATIONS, R.string.tab_stations, Icons.Rounded.Radio, Icons.Rounded.Radio, "tab_stations"),
    DockTabSpec(AppTab.FAVORITES, R.string.tab_favorites, Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder, "tab_favorites"),
    DockTabSpec(AppTab.SEARCH, R.string.tab_search, Icons.Rounded.Search, Icons.Rounded.Search, "tab_search"),
    DockTabSpec(AppTab.RECORDINGS, R.string.tab_recordings, Icons.Rounded.Mic, Icons.Rounded.Mic, "tab_recordings")
)

/**
 * Floating pill bottom dock faithfully matching the attached reference image:
 * translucent midnight capsule with neon blue-to-magenta stroke, thin vertical
 * dividers, and vibrant magenta-violet active tab pill.
 */
@Composable
fun NeonBottomDock(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val outerShape = RoundedCornerShape(34.dp)
    val rimBrush = Brush.horizontalGradient(
        colors = listOf(
            NeonElectricBlue.copy(alpha = 0.72f),
            NeonRoyalViolet.copy(alpha = 0.65f),
            NeonHotPink.copy(alpha = 0.78f)
        )
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .height(66.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = outerShape,
                    ambientColor = NeonMagenta.copy(alpha = 0.45f),
                    spotColor = NeonElectricBlue.copy(alpha = 0.45f)
                )
                .clip(outerShape)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xE60A0B2B),
                            DockGlassSurface.copy(alpha = 0.92f),
                            Color(0xE6220628)
                        )
                    )
                )
                .border(width = 1.25.dp, brush = rimBrush, shape = outerShape)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            dockTabs.forEachIndexed { index, spec ->
                val isSelected = selectedTab == spec.tab
                val tintColor by animateColorAsState(
                    targetValue = if (isSelected) TextPureWhite else TextLavenderLight,
                    animationSpec = tween(220),
                    label = "tab_tint"
                )
                val pillShape = RoundedCornerShape(28.dp)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pillShape)
                        .then(
                            if (isSelected) {
                                Modifier
                                    .background(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                NeonMagenta,
                                                Color(0xFFA819D4),
                                                NeonHotPink.copy(alpha = 0.85f)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.55f),
                                                NeonCyanBlue.copy(alpha = 0.2f),
                                                NeonHotPink.copy(alpha = 0.55f)
                                            )
                                        ),
                                        shape = pillShape
                                    )
                            } else {
                                Modifier
                            }
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.25f)),
                            onClick = { onSelectTab(spec.tab) }
                        )
                        .testTag(spec.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) spec.activeIcon else spec.inactiveIcon,
                            contentDescription = stringResource(spec.labelRes),
                            tint = tintColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(spec.labelRes),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = tintColor
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Thin vertical divider between unselected neighboring tabs
                if (index < dockTabs.lastIndex) {
                    val hideDivider = isSelected || selectedTab == dockTabs[index + 1].tab
                    if (!hideDivider) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(28.dp)
                                .background(DividerTranslucent)
                        )
                    }
                }
            }
        }
    }
}
