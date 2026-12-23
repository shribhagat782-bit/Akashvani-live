package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NeonDarkColorScheme = darkColorScheme(
    primary = NeonMagenta,
    onPrimary = TextPureWhite,
    primaryContainer = NeonRoyalViolet,
    onPrimaryContainer = TextPureWhite,
    secondary = NeonElectricBlue,
    onSecondary = TextPureWhite,
    secondaryContainer = DeepIndigoSurface,
    onSecondaryContainer = NeonCyanBlue,
    tertiary = NeonHotPink,
    onTertiary = TextPureWhite,
    background = MidnightVoid,
    onBackground = TextPureWhite,
    surface = DeepIndigoSurface,
    onSurface = TextPureWhite,
    surfaceVariant = ElevatedGlassSurface,
    onSurfaceVariant = TextLavenderLight,
    outline = GlassStrokeWhite,
    outlineVariant = DividerTranslucent,
    error = OfflineCoral,
    onError = TextPureWhite
)

private val AkashvaniShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AkashvaniTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NeonDarkColorScheme,
        typography = AkashvaniTypography,
        shapes = AkashvaniShapes,
        content = content
    )
}
