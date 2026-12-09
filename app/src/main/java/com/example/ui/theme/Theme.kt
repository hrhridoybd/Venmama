package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = BengalEmerald,
    onPrimary = OnBengalEmerald,
    primaryContainer = MintLeafContainer,
    onPrimaryContainer = OnMintLeafContainer,
    secondary = MarigoldAmber,
    onSecondary = OnMarigoldAmber,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = OnSaffronContainer,
    tertiary = RickshawCrimson,
    onTertiary = OnRickshawCrimson,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = OnTerracottaContainer,
    error = RickshawCrimson,
    onError = OnRickshawCrimson,
    errorContainer = TerracottaContainer,
    onErrorContainer = OnTerracottaContainer,
    background = WarmIvory,
    onBackground = InkCharcoal,
    surface = WarmIvory,
    onSurface = InkCharcoal,
    surfaceVariant = WarmSand,
    onSurfaceVariant = MutedOliveText,
    surfaceContainerLowest = WarmSandLowest,
    surfaceContainerLow = WarmSandLow,
    surfaceContainer = WarmSand,
    surfaceContainerHigh = WarmSandHigh,
    surfaceContainerHighest = WarmSandHighest,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmerald,
    onPrimary = OnDarkEmerald,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = OnDarkEmeraldContainer,
    secondary = DarkMarigold,
    onSecondary = OnDarkMarigold,
    secondaryContainer = DarkMarigoldContainer,
    onSecondaryContainer = OnDarkMarigoldContainer,
    tertiary = DarkCrimson,
    onTertiary = OnDarkCrimson,
    tertiaryContainer = DarkCrimsonContainer,
    onTertiaryContainer = OnDarkCrimsonContainer,
    error = DarkCrimson,
    onError = OnDarkCrimson,
    errorContainer = DarkCrimsonContainer,
    onErrorContainer = OnDarkCrimsonContainer,
    background = DarkForestBg,
    onBackground = DarkInk,
    surface = DarkForestBg,
    onSurface = DarkInk,
    surfaceVariant = DarkSurface,
    onSurfaceVariant = DarkMutedText,
    surfaceContainerLowest = DarkForestBg,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

val VanMamaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun VanMamaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VanMamaTypography,
        shapes = VanMamaShapes,
        content = content
    )
}
