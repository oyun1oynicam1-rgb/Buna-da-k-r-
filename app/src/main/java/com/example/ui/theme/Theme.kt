package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VoraDarkColorScheme = darkColorScheme(
    primary = CoralRoseSoft,
    onPrimary = Color(0xFF3E0018),
    primaryContainer = CoralRoseContainerDark,
    onPrimaryContainer = Color(0xFFFFD9E2),
    secondary = ChampagneGold,
    onSecondary = Color(0xFF3B2800),
    secondaryContainer = GoldContainerDark,
    onSecondaryContainer = Color(0xFFFFE6A8),
    tertiary = ElectricVioletSoft,
    onTertiary = Color(0xFF21005E),
    tertiaryContainer = VioletContainerDark,
    onTertiaryContainer = Color(0xFFE7DEFF),
    background = ObsidianBg,
    onBackground = DarkTextPrimary,
    surface = MidnightSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = MidnightSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = Color(0xFF0A0814),
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = MidnightSurfaceElevated,
    surfaceContainerHigh = MidnightSurfaceHighest,
    surfaceContainerHighest = Color(0xFF352B5B),
    outline = MidnightOutline,
    outlineVariant = MidnightOutlineSoft,
    error = DangerRose,
    onError = Color(0xFF3F0010),
)

private val VoraLightColorScheme = lightColorScheme(
    primary = CoralRose,
    onPrimary = Color.White,
    primaryContainer = CoralRoseContainerLight,
    onPrimaryContainer = Color(0xFF6B0029),
    secondary = ChampagneGoldDark,
    onSecondary = Color.White,
    secondaryContainer = GoldContainerLight,
    onSecondaryContainer = Color(0xFF4F3400),
    tertiary = ElectricViolet,
    onTertiary = Color.White,
    tertiaryContainer = VioletContainerLight,
    onTertiaryContainer = Color(0xFF2E1065),
    background = IvoryBg,
    onBackground = LightTextPrimary,
    surface = PearlSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = PearlSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBF6FD),
    surfaceContainer = PearlSurfaceVariant,
    surfaceContainerHigh = PearlSurfaceHighest,
    surfaceContainerHighest = Color(0xFFDCD0EB),
    outline = LightOutline,
    outlineVariant = LightOutlineSoft,
    error = DangerRose,
    onError = Color.White,
)

val VoraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun VoraTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) VoraDarkColorScheme else VoraLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = VoraTypography,
        shapes = VoraShapes,
        content = content,
    )
}
