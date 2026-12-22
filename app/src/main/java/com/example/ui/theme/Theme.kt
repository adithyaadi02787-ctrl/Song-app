package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AccentPreset

val SoniqShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SoniqTheme(
    darkTheme: Boolean = true,
    accentPreset: AccentPreset = AccentPreset.CYAN,
    content: @Composable () -> Unit
) {
    val primary = Color(accentPreset.hex)
    val onPrimary = if (accentPreset == AccentPreset.AMBER || accentPreset == AccentPreset.CYAN) {
        Color(0xFF071017)
    } else {
        Color(0xFFFFFFFF)
    }
    val secondary = when (accentPreset) {
        AccentPreset.AMBER -> CyanGlow
        else -> AmberGold
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primary.copy(alpha = 0.16f),
            onPrimaryContainer = primary,
            secondary = secondary,
            onSecondary = Color(0xFF141002),
            secondaryContainer = secondary.copy(alpha = 0.16f),
            onSecondaryContainer = secondary,
            tertiary = CoralRose,
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = CoralRose.copy(alpha = 0.16f),
            onTertiaryContainer = CoralRose,
            background = DarkBackground,
            onBackground = DarkOnSurface,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceMuted,
            surfaceContainerLowest = DarkBackground,
            surfaceContainerLow = DarkSurface,
            surfaceContainer = DarkSurfaceVariant,
            surfaceContainerHigh = DarkSurfaceElevated,
            surfaceContainerHighest = Color(0xFF2B3043),
            outline = DarkOutline,
            outlineVariant = DarkOutline.copy(alpha = 0.6f)
        )
    } else {
        val lightPrimary = when (accentPreset) {
            AccentPreset.CYAN -> Color(0xFF007A91)
            AccentPreset.AMBER -> Color(0xFFB57700)
            AccentPreset.CORAL -> Color(0xFFD62C63)
            AccentPreset.VIOLET -> Color(0xFF6344D4)
        }
        lightColorScheme(
            primary = lightPrimary,
            onPrimary = Color.White,
            primaryContainer = lightPrimary.copy(alpha = 0.14f),
            onPrimaryContainer = lightPrimary,
            secondary = Color(0xFFC07F00),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFFB300).copy(alpha = 0.18f),
            onSecondaryContainer = Color(0xFF6B4700),
            tertiary = Color(0xFFD62C63),
            onTertiary = Color.White,
            background = LightBackground,
            onBackground = LightOnSurface,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceMuted,
            surfaceContainerLowest = LightSurface,
            surfaceContainerLow = LightBackground,
            surfaceContainer = LightSurfaceVariant,
            surfaceContainerHigh = LightSurfaceElevated,
            surfaceContainerHighest = Color(0xFFD6DCEB),
            outline = LightOutline,
            outlineVariant = LightOutline.copy(alpha = 0.7f)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SoniqTypography,
        shapes = SoniqShapes,
        content = content
    )
}
