package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PocketNextColorScheme = darkColorScheme(
    primary = CardPurple,
    onPrimary = TextWhite,
    primaryContainer = SurfaceContainerHigh,
    onPrimaryContainer = TextWhite,
    secondary = AccentCyan,
    onSecondary = DeepPlumDark,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = TextLavender,
    tertiary = AccentMint,
    onTertiary = DeepPlumDark,
    background = DeepPlumBg,
    onBackground = TextWhite,
    surface = SurfaceElevated,
    onSurface = TextWhite,
    surfaceVariant = SurfaceContainerHigh,
    onSurfaceVariant = TextLavender,
    outline = OutlinePurple,
    error = ErrorCoral,
    onError = DeepPlumDark
)

val PocketNextShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PocketNextTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PocketNextColorScheme,
        typography = PocketNextTypography,
        shapes = PocketNextShapes,
        content = content
    )
}
