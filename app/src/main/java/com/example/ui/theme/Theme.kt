package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HorrorColorScheme = darkColorScheme(
    primary = LiveCrimson,
    onPrimary = PaperText,
    primaryContainer = LiveCrimsonDark,
    onPrimaryContainer = PaperText,
    secondary = CrtCyan,
    onSecondary = VoidBlack,
    secondaryContainer = CrtCyanDark,
    onSecondaryContainer = PaperText,
    tertiary = TungstenAmber,
    onTertiary = VoidBlack,
    tertiaryContainer = TungstenAmberDark,
    onTertiaryContainer = PaperText,
    background = VoidBlack,
    onBackground = PaperText,
    surface = CrtCharcoal,
    onSurface = PaperText,
    surfaceVariant = CrtSlate,
    onSurfaceVariant = FogText,
    outline = CrtBorder,
    outlineVariant = ShadowText,
    error = LiveCrimson,
    onError = PaperText
)

private val RetroShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(10.dp)
)

@Composable
fun SombraEnVivoTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = HorrorColorScheme,
        typography = Typography,
        shapes = RetroShapes,
        content = content
    )
}
