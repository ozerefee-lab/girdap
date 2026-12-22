package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val HoleLightColorScheme = lightColorScheme(
    primary = HoleCyan,
    onPrimary = Color.White,
    primaryContainer = HoleCyanContainer,
    onPrimaryContainer = HoleOnCyanContainer,
    secondary = HoleCoral,
    onSecondary = Color.White,
    secondaryContainer = HoleCoralContainer,
    onSecondaryContainer = HoleInk,
    tertiary = HoleGold,
    onTertiary = HoleInk,
    background = HoleSurface,
    onBackground = HoleInk,
    surface = HoleSurfaceCard,
    onSurface = HoleInk,
    surfaceVariant = Color(0xFFEDF2F7),
    onSurfaceVariant = HoleSlate,
    outline = HoleOutline
)

private val HoleShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun HoleIoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HoleLightColorScheme,
        typography = HoleTypography,
        shapes = HoleShapes,
        content = content
    )
}
