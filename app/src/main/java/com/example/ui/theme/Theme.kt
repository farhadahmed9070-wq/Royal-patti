package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RoyalDarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = MaroonDeepest,
    primaryContainer = MaroonElevated,
    onPrimaryContainer = GoldBright,
    secondary = EmeraldAccent,
    onSecondary = MaroonDeepest,
    secondaryContainer = EmeraldFelt,
    onSecondaryContainer = IvoryText,
    tertiary = RubyAccent,
    onTertiary = IvoryText,
    background = MaroonDeepest,
    onBackground = IvoryText,
    surface = MaroonDark,
    onSurface = IvoryText,
    surfaceVariant = MaroonCard,
    onSurfaceVariant = WarmSubtext,
    outline = GoldBorder,
    outlineVariant = GoldMuted,
    error = CrimsonAlert,
    onError = IvoryText
)

val RoyalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RoyalPattiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RoyalDarkColorScheme,
        typography = RoyalTypography,
        shapes = RoyalShapes,
        content = content
    )
}
