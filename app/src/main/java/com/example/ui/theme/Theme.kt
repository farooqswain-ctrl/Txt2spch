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

private val LightColors = lightColorScheme(
    primary = Vermilion,
    onPrimary = StudioWhite,
    primaryContainer = VermilionContainer,
    onPrimaryContainer = OnVermilionContainer,
    secondary = StudioTeal,
    onSecondary = StudioWhite,
    secondaryContainer = StudioTealContainer,
    onSecondaryContainer = OnStudioTealContainer,
    tertiary = VuAmber,
    onTertiary = StudioWhite,
    tertiaryContainer = VuAmberContainer,
    onTertiaryContainer = OnVuAmberContainer,
    background = StudioPaper,
    onBackground = StudioInk,
    surface = StudioWhite,
    onSurface = StudioInk,
    surfaceVariant = StudioCream,
    onSurfaceVariant = StudioInkMuted,
    surfaceContainerLowest = StudioWhite,
    surfaceContainerLow = StudioCreamLow,
    surfaceContainer = StudioCream,
    surfaceContainerHigh = StudioCreamHigh,
    surfaceContainerHighest = Color(0xFFDCD6C9),
    outline = StudioOutline,
    outlineVariant = StudioOutlineVariant,
    error = StudioError,
    onError = StudioWhite,
    errorContainer = StudioErrorContainer,
    onErrorContainer = Color(0xFF410002),
)

private val DarkColors = darkColorScheme(
    primary = CoralDark,
    onPrimary = OnCoralDark,
    primaryContainer = CoralContainerDark,
    onPrimaryContainer = OnCoralContainerDark,
    secondary = TealDark,
    onSecondary = OnTealDark,
    secondaryContainer = TealContainerDark,
    onSecondaryContainer = OnTealContainerDark,
    tertiary = AmberDark,
    onTertiary = OnAmberDark,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = OnAmberContainerDark,
    background = ObsidianBg,
    onBackground = ObsidianInk,
    surface = ObsidianSurface,
    onSurface = ObsidianInk,
    surfaceVariant = ObsidianContainerHigh,
    onSurfaceVariant = ObsidianInkMuted,
    surfaceContainerLowest = Color(0xFF0A0C0F),
    surfaceContainerLow = ObsidianContainerLow,
    surfaceContainer = ObsidianContainer,
    surfaceContainerHigh = ObsidianContainerHigh,
    surfaceContainerHighest = Color(0xFF2F3543),
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

val VoxLinguaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VoxLinguaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VoxLinguaTypography,
        shapes = VoxLinguaShapes,
        content = content,
    )
}
