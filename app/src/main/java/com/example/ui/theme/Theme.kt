package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NoxDarkColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = AmoledBlack,
    primaryContainer = SurfacePill,
    onPrimaryContainer = PureWhite,
    secondary = NothingRed,
    onSecondary = PureWhite,
    secondaryContainer = SurfaceCard,
    onSecondaryContainer = SoftWhite,
    tertiary = PresetGreen,
    onTertiary = AmoledBlack,
    background = AmoledBlack,
    onBackground = PureWhite,
    surface = AmoledBlack,
    onSurface = PureWhite,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = MutedGray,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = SurfaceElevated,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfacePill,
    surfaceContainerHighest = HairlineBorder,
    outline = HairlineStrong,
    outlineVariant = HairlineBorder,
    error = NothingRed,
    onError = PureWhite
)

private val NoxLightColorScheme = lightColorScheme(
    primary = LightInk,
    onPrimary = PureWhite,
    primaryContainer = LightSurfacePill,
    onPrimaryContainer = LightInk,
    secondary = NothingRed,
    onSecondary = PureWhite,
    secondaryContainer = LightSurfaceCard,
    onSecondaryContainer = LightInk,
    tertiary = PresetGreen,
    onTertiary = AmoledBlack,
    background = LightBackground,
    onBackground = LightInk,
    surface = LightBackground,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceCard,
    onSurfaceVariant = LightMuted,
    surfaceContainerLowest = LightSurfaceCard,
    surfaceContainerLow = LightSurfaceElevated,
    surfaceContainer = LightSurfaceCard,
    surfaceContainerHigh = LightSurfacePill,
    surfaceContainerHighest = LightHairlineBorder,
    outline = LightHairlineStrong,
    outlineVariant = LightHairlineBorder,
    error = NothingRed,
    onError = PureWhite
)

private val NoxShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NoxStanbyTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) NoxDarkColorScheme else NoxLightColorScheme,
        typography = NoxTypography,
        shapes = NoxShapes,
        content = content
    )
}
