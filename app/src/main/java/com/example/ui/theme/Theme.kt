package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorJumpColorScheme = lightColorScheme(
    primary = BerryCoral,
    onPrimary = CloudWhite,
    primaryContainer = BerryCoralLight,
    onPrimaryContainer = BerryCoralDark,
    secondary = SunnyMint,
    onSecondary = CloudWhite,
    secondaryContainer = SunnyMintLight,
    onSecondaryContainer = SunnyMintDark,
    tertiary = HoneyGold,
    onTertiary = PlumInk,
    tertiaryContainer = HoneyGoldLight,
    onTertiaryContainer = HoneyGoldDark,
    background = SkyCyanBottom,
    onBackground = PlumInk,
    surface = CloudWhite,
    onSurface = PlumInk,
    surfaceVariant = MistSurface,
    onSurfaceVariant = PlumMuted,
    outline = OutlineTint,
    error = HazardRed,
    onError = CloudWhite
)

private val ColorJumpShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun ColorJumpTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ColorJumpColorScheme,
        typography = AppTypography,
        shapes = ColorJumpShapes,
        content = content
    )
}
