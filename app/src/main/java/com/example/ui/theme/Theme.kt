package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = SaffronPrimary,
    onPrimary = Color.White,
    primaryContainer = SaffronContainer,
    onPrimaryContainer = EspressoDark,
    secondary = EspressoDark,
    onSecondary = IvoryCanvas,
    secondaryContainer = IvoryMuted,
    onSecondaryContainer = EspressoDark,
    tertiary = TempleGold,
    onTertiary = Color.White,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = EspressoDark,
    background = IvoryCanvas,
    onBackground = EspressoDark,
    surface = WarmWhiteCard,
    onSurface = EspressoDark,
    surfaceVariant = IvoryMuted,
    onSurfaceVariant = UmberText,
    surfaceContainerLowest = WarmWhiteCard,
    surfaceContainerLow = Color(0xFFFFF8EE),
    surfaceContainer = IvoryMuted,
    surfaceContainerHigh = Color(0xFFF1E6D6),
    surfaceContainerHighest = Color(0xFFE9DBC7),
    outline = SandBorder,
    outlineVariant = SandDivider,
    error = StatusCrimson,
    onError = Color.White,
    errorContainer = StatusCrimsonBg,
    onErrorContainer = StatusCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = SaffronBright,
    onPrimary = EspressoDark,
    primaryContainer = Color(0xFF5A2C06),
    onPrimaryContainer = SaffronContainer,
    secondary = TempleGoldLight,
    onSecondary = EspressoDark,
    secondaryContainer = EspressoSurface,
    onSecondaryContainer = DarkOnSurface,
    tertiary = TempleGoldLight,
    onTertiary = EspressoDark,
    background = DarkCanvas,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkCard,
    onSurfaceVariant = DarkOnMuted,
    surfaceContainerLowest = DarkCanvas,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkCard,
    surfaceContainerHigh = Color(0xFF382218),
    surfaceContainerHighest = Color(0xFF422A1E),
    outline = DarkBorder,
    outlineVariant = Color(0xFF3A241A),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JSREnterprisesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
