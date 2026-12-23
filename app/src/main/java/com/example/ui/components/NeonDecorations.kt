package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.GlowBlueOuter
import com.example.ui.theme.GlowPinkOuter
import com.example.ui.theme.GlowPurpleMid
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.NeonCyanBlue
import com.example.ui.theme.NeonElectricBlue
import com.example.ui.theme.NeonHotPink
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRoyalViolet
import kotlin.math.PI
import kotlin.math.sin

val NeonBlueToMagentaBrush: Brush
    get() = Brush.horizontalGradient(
        colors = listOf(NeonCyanBlue, NeonElectricBlue, NeonRoyalViolet, NeonMagenta, NeonHotPink)
    )

val NeonRingSweepBrush: Brush
    get() = Brush.linearGradient(
        colors = listOf(NeonCyanBlue, NeonElectricBlue, NeonRoyalViolet, NeonMagenta, NeonHotPink)
    )

/**
 * Full-screen deep midnight backdrop featuring electric blue glow along the left edge,
 * hot magenta glow along the right edge, and soft violet depth in the center.
 */
@Composable
fun NeonBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightVoid)
            .drawBehind {
                val w = size.width
                val h = size.height

                // Left electric blue ambient glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonElectricBlue.copy(alpha = 0.58f),
                            NeonElectricBlue.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(x = -w * 0.14f, y = h * 0.42f),
                        radius = w * 0.92f
                    ),
                    radius = w * 0.92f,
                    center = Offset(x = -w * 0.14f, y = h * 0.42f)
                )

                // Top-left cyan shimmer
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonCyanBlue.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(x = w * 0.08f, y = h * 0.05f),
                        radius = w * 0.58f
                    ),
                    radius = w * 0.58f,
                    center = Offset(x = w * 0.08f, y = h * 0.05f)
                )

                // Right hot magenta/pink ambient glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonHotPink.copy(alpha = 0.52f),
                            NeonMagenta.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        center = Offset(x = w * 1.14f, y = h * 0.46f),
                        radius = w * 0.96f
                    ),
                    radius = w * 0.96f,
                    center = Offset(x = w * 1.14f, y = h * 0.46f)
                )

                // Bottom violet ambient bridge
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonRoyalViolet.copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        center = Offset(x = w * 0.52f, y = h * 0.96f),
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = Offset(x = w * 0.52f, y = h * 0.96f)
                )

                // Subtle bottom-left blue edge reflection
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GlowBlueOuter.copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        center = Offset(x = 0f, y = h),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(x = 0f, y = h)
                )

                // Subtle bottom-right magenta edge reflection
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GlowPinkOuter.copy(alpha = 0.26f),
                            Color.Transparent
                        ),
                        center = Offset(x = w, y = h),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(x = w, y = h)
                )
            },
        content = content
    )
}

/**
 * Compact vertical waveform emblem matching the "Music Player" logo in the header.
 */
@Composable
fun NeonWaveformLogo(
    isAnimating: Boolean = true,
    modifier: Modifier = Modifier,
    height: Dp = 26.dp
) {
    val transition = rememberInfiniteTransition(label = "logo_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "logo_phase"
    )

    val baseHeights = listOf(0.32f, 0.58f, 0.92f, 0.72f, 1.0f, 0.64f, 0.82f, 0.42f)
    Canvas(
        modifier = modifier
            .height(height)
            .width(height * 1.18f)
    ) {
        val count = baseHeights.size
        val barWidth = size.width / (count * 1.75f)
        val gap = (size.width - barWidth * count) / (count - 1).coerceAtLeast(1)
        val gradient = Brush.horizontalGradient(
            colors = listOf(NeonCyanBlue, NeonElectricBlue, NeonRoyalViolet, NeonMagenta, NeonHotPink)
        )
        for (i in 0 until count) {
            val wave = if (isAnimating) {
                0.78f + 0.22f * sin(phase + i * 0.85f)
            } else {
                1f
            }
            val barH = (size.height * baseHeights[i] * wave).coerceIn(size.height * 0.2f, size.height)
            val x = i * (barWidth + gap)
            val y = (size.height - barH) / 2f
            drawRoundRect(
                brush = gradient,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Centerpiece glowing circular emblem flanked on left by electric blue equalizer bars
 * and on right by hot magenta/violet equalizer bars.
 */
@Composable
fun NeonCircularPlayerHero(
    isPlaying: Boolean,
    isConnecting: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "hero_eq")
    val eqPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase"
    )
    val spinAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin_ring"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_pulse"
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val circleSize = (maxWidth * 0.56f).coerceIn(176.dp, 232.dp)
        val eqHeight = circleSize * 0.68f
        val leftPattern = listOf(0.18f, 0.34f, 0.56f, 0.42f, 0.92f, 0.68f, 0.84f, 0.54f, 0.28f)
        val rightPattern = listOf(0.28f, 0.54f, 0.84f, 0.68f, 0.92f, 0.42f, 0.56f, 0.34f, 0.18f)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Electric Blue Equalizer Bars
            SideEqualizerCanvas(
                pattern = leftPattern,
                phase = eqPhase,
                isPlaying = isPlaying,
                colors = listOf(NeonCyanBlue, NeonElectricBlue),
                modifier = Modifier
                    .weight(1f)
                    .height(eqHeight)
            )

            Spacer(modifier = Modifier.width(6.dp))

            // Glowing Circular Artwork & Animated Neon Ring
            Box(
                modifier = Modifier.size(circleSize + 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = (size.minDimension / 2f) * if (isPlaying) pulse else 1f

                    // Left Blue Halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                NeonElectricBlue.copy(alpha = if (isPlaying) 0.55f else 0.32f),
                                Color.Transparent
                            ),
                            center = center.copy(x = center.x - size.minDimension * 0.12f),
                            radius = outerRadius
                        ),
                        radius = outerRadius,
                        center = center.copy(x = center.x - size.minDimension * 0.12f)
                    )

                    // Right Magenta Halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                NeonHotPink.copy(alpha = if (isPlaying) 0.55f else 0.32f),
                                Color.Transparent
                            ),
                            center = center.copy(x = center.x + size.minDimension * 0.12f),
                            radius = outerRadius
                        ),
                        radius = outerRadius,
                        center = center.copy(x = center.x + size.minDimension * 0.12f)
                    )

                    // Center Violet Bloom
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                GlowPurpleMid.copy(alpha = 0.4f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = outerRadius * 0.95f
                        ),
                        radius = outerRadius * 0.95f,
                        center = center
                    )

                    // Neon Blue -> Violet -> Pink Circular Ring
                    val ringRadius = (circleSize.toPx() / 2f) + 2.dp.toPx()
                    drawCircle(
                        brush = NeonRingSweepBrush,
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = 4.dp.toPx())
                    )

                    // Soft white inner specular shimmer hairline
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f),
                        radius = ringRadius - 2.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // Connecting spinner arc
                    if (isConnecting) {
                        rotate(degrees = spinAngle, pivot = center) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        NeonCyanBlue,
                                        Color.White,
                                        NeonHotPink,
                                        Color.Transparent
                                    ),
                                    center = center
                                ),
                                startAngle = 0f,
                                sweepAngle = 140f,
                                useCenter = false,
                                topLeft = Offset(center.x - ringRadius - 6.dp.toPx(), center.y - ringRadius - 6.dp.toPx()),
                                size = Size((ringRadius + 6.dp.toPx()) * 2f, (ringRadius + 6.dp.toPx()) * 2f),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                // Circular Neon Broadcast Emblem Artwork
                Box(
                    modifier = Modifier
                        .size(circleSize - 4.dp)
                        .clip(CircleShape)
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.2f),
                            shape = CircleShape
                        )
                        .background(MidnightVoid),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.akashvani_launcher_icon_1798002530688),
                        contentDescription = stringResource(R.string.cd_station_artwork),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Right Magenta/Violet Equalizer Bars
            SideEqualizerCanvas(
                pattern = rightPattern,
                phase = eqPhase + 1.2f,
                isPlaying = isPlaying,
                colors = listOf(NeonHotPink, NeonMagenta, NeonRoyalViolet),
                modifier = Modifier
                    .weight(1f)
                    .height(eqHeight)
            )
        }
    }
}

@Composable
private fun SideEqualizerCanvas(
    pattern: List<Float>,
    phase: Float,
    isPlaying: Boolean,
    colors: List<Color>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val count = pattern.size
        if (count == 0 || size.width <= 0f) return@Canvas
        val barWidth = (size.width / (count * 2.15f)).coerceIn(2.2.dp.toPx(), 4.5.dp.toPx())
        val totalBarsWidth = barWidth * count
        val gap = if (count > 1) (size.width - totalBarsWidth) / (count - 1) else 0f
        val barBrush = Brush.verticalGradient(colors = colors)
        val glowColor = colors.first().copy(alpha = 0.30f)

        for (i in 0 until count) {
            val animFactor = if (isPlaying) {
                0.62f + 0.38f * sin(phase + i * 0.72f + (i % 3) * 0.6f)
            } else {
                0.85f
            }
            val barH = (size.height * pattern[i] * animFactor).coerceIn(barWidth * 2f, size.height)
            val x = i * (barWidth + gap)
            val y = (size.height - barH) / 2f

            // Soft neon aura behind each bar
            drawRoundRect(
                color = glowColor,
                topLeft = Offset(x - barWidth * 0.55f, y - barWidth * 0.25f),
                size = Size(barWidth * 2.1f, barH + barWidth * 0.5f),
                cornerRadius = CornerRadius(barWidth, barWidth)
            )
            // Crisp glowing vertical bar
            drawRoundRect(
                brush = barBrush,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Compact 4-bar animated equalizer badge used on active station pills and mini player.
 */
@Composable
fun MiniEqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 16.dp
) {
    val transition = rememberInfiniteTransition(label = "mini_eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mini_phase"
    )
    Canvas(
        modifier = modifier
            .height(height)
            .width(height * 1.1f)
    ) {
        val count = 4
        val barWidth = size.width / 7f
        val gap = (size.width - barWidth * count) / (count - 1)
        val heights = listOf(0.5f, 0.9f, 0.65f, 0.85f)
        for (i in 0 until count) {
            val scale = if (isPlaying) 0.45f + 0.55f * ((sin(phase + i * 1.2f) + 1f) / 2f) else 0.4f
            val h = (size.height * heights[i] * scale).coerceAtLeast(3.dp.toPx())
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(x, size.height - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
