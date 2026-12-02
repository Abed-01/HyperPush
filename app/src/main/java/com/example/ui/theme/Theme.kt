package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalHyperPushColors = staticCompositionLocalOf { LightHyperPushColors }

private val MonochromeLightScheme = lightColorScheme(
    primary = LightPrimaryText,
    onPrimary = Color.White,
    primaryContainer = LightSubtleSurface,
    onPrimaryContainer = LightPrimaryText,
    secondary = LightMutedText,
    onSecondary = Color.White,
    secondaryContainer = LightSubtleSurface,
    onSecondaryContainer = LightPrimaryText,
    background = LightCanvas,
    onBackground = LightPrimaryText,
    surface = LightCard,
    onSurface = LightPrimaryText,
    surfaceVariant = LightSubtleSurface,
    onSurfaceVariant = LightMutedText,
    outline = LightCardBorder,
    outlineVariant = LightDivider
)

private val MonochromeDarkScheme = darkColorScheme(
    primary = DarkPrimaryText,
    onPrimary = DarkCanvas,
    primaryContainer = DarkSubtleSurface,
    onPrimaryContainer = DarkPrimaryText,
    secondary = DarkMutedText,
    onSecondary = DarkCanvas,
    secondaryContainer = DarkSubtleSurface,
    onSecondaryContainer = DarkPrimaryText,
    background = DarkCanvas,
    onBackground = DarkPrimaryText,
    surface = DarkCard,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkSubtleSurface,
    onSurfaceVariant = DarkMutedText,
    outline = DarkCardBorder,
    outlineVariant = DarkDivider
)

private val HyperPushShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object HyperPushTheme {
    val colors: HyperPushColors
        @Composable
        @ReadOnlyComposable
        get() = LocalHyperPushColors.current
}

@Composable
fun HyperPushTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val hyperColors = if (darkTheme) DarkHyperPushColors else LightHyperPushColors
    val colorScheme = if (darkTheme) MonochromeDarkScheme else MonochromeLightScheme

    CompositionLocalProvider(LocalHyperPushColors provides hyperColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HyperPushTypography,
            shapes = HyperPushShapes,
            content = content
        )
    }
}
