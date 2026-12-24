package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SaathiDarkColorScheme = darkColorScheme(
    primary = ArcCyan,
    onPrimary = VoidNavy,
    primaryContainer = HoloBlueDim,
    onPrimaryContainer = ArcCyanSoft,
    secondary = AmberGold,
    onSecondary = VoidNavy,
    secondaryContainer = AmberGoldDim,
    onSecondaryContainer = AmberGold,
    tertiary = HoloBlue,
    onTertiary = TextPrimary,
    background = VoidNavy,
    onBackground = TextPrimary,
    surface = SurfaceNavy,
    onSurface = TextPrimary,
    surfaceVariant = CardNavy,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidNavy,
    surfaceContainerLow = DeepNavy,
    surfaceContainer = SurfaceNavy,
    surfaceContainerHigh = CardNavy,
    surfaceContainerHighest = CardNavyElevated,
    outline = BorderCyan,
    outlineVariant = HoloBlueDim,
    error = DangerCoral,
    onError = VoidNavy,
    errorContainer = DangerSurface,
    onErrorContainer = DangerCoral
)

// Sharp, technical HUD geometry (no toy-like bulky rounded pills)
val SaathiShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(10.dp)
)

@Composable
fun SaathiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SaathiDarkColorScheme,
        typography = SaathiTypography,
        shapes = SaathiShapes,
        content = content
    )
}
