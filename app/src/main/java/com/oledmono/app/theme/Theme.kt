package com.oledmono.app.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/**
 * Material 3 scheme locked to dark/OLED. There is intentionally no light scheme and no
 * dynamic color: the product *is* the black & white look.
 *
 * surfaceTint is forced to black; otherwise M3 tonal elevation tints surfaces gray.
 */
private val OledColorScheme = darkColorScheme(
    primary = Mono.White,
    onPrimary = Mono.Black,
    primaryContainer = Mono.Ink700,
    onPrimaryContainer = Mono.White,
    secondary = Mono.White,
    onSecondary = Mono.Black,
    secondaryContainer = Mono.Ink700,
    onSecondaryContainer = Mono.White,
    tertiary = Mono.White,
    onTertiary = Mono.Black,
    background = Mono.Black,
    onBackground = Mono.White,
    surface = Mono.Black,
    onSurface = Mono.White,
    surfaceVariant = Mono.Ink800,
    onSurfaceVariant = Mono.TextMuted,
    surfaceTint = Mono.Black,
    surfaceDim = Mono.Black,
    surfaceBright = Mono.Ink700,
    surfaceContainerLowest = Mono.Black,
    surfaceContainerLow = Mono.Black,
    surfaceContainer = Mono.Ink900,
    surfaceContainerHigh = Mono.Ink800,
    surfaceContainerHighest = Mono.Ink700,
    outline = Mono.TextFaint,
    outlineVariant = Mono.Hairline,
    inverseSurface = Mono.White,
    inverseOnSurface = Mono.Black,
    error = Mono.White,
    onError = Mono.Black,
    scrim = Mono.Black,
)

private val OledShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun OledMonoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OledColorScheme,
        typography = OledTypography,
        shapes = OledShapes,
        content = content,
    )
}
