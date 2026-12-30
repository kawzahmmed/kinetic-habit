package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class CadenceExtraColors(
    val hairline: Color,
    val subtleText: Color,
    val success: Color,
    val successContainer: Color,
    val cobalt: Color,
    val amber: Color,
    val slate: Color,
    val isDark: Boolean,
)

private val LightColorScheme = lightColorScheme(
    primary = VermilionLight,
    onPrimary = Color.White,
    primaryContainer = VermilionContainerLight,
    onPrimaryContainer = VermilionLight,
    secondary = CarbonInk,
    onSecondary = Color.White,
    secondaryContainer = PaperSurfaceVariant,
    onSecondaryContainer = CarbonInk,
    tertiary = ForestInkLight,
    onTertiary = Color.White,
    tertiaryContainer = ForestContainerLight,
    onTertiaryContainer = ForestInkLight,
    background = PaperBackground,
    onBackground = CarbonInk,
    surface = PaperSurface,
    onSurface = CarbonInk,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = GraphiteMuted,
    outline = PaperHairline,
    outlineVariant = PaperSurfaceVariant,
    error = ErrorLight,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = VermilionDark,
    onPrimary = Color(0xFF1A0905),
    primaryContainer = VermilionContainerDark,
    onPrimaryContainer = VermilionDark,
    secondary = AlabasterInk,
    onSecondary = ObsidianBackground,
    secondaryContainer = ObsidianSurfaceVariant,
    onSecondaryContainer = AlabasterInk,
    tertiary = ForestInkDark,
    onTertiary = Color(0xFF062017),
    tertiaryContainer = ForestContainerDark,
    onTertiaryContainer = ForestInkDark,
    background = ObsidianBackground,
    onBackground = AlabasterInk,
    surface = ObsidianSurface,
    onSurface = AlabasterInk,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = AshMuted,
    outline = ObsidianHairline,
    outlineVariant = ObsidianSurfaceVariant,
    error = ErrorDark,
    onError = Color(0xFF690005),
)

private val LightExtraColors = CadenceExtraColors(
    hairline = PaperHairline,
    subtleText = GraphiteSubtle,
    success = ForestInkLight,
    successContainer = ForestContainerLight,
    cobalt = CobaltInkLight,
    amber = AmberInkLight,
    slate = SlateInkLight,
    isDark = false,
)

private val DarkExtraColors = CadenceExtraColors(
    hairline = ObsidianHairline,
    subtleText = AshSubtle,
    success = ForestInkDark,
    successContainer = ForestContainerDark,
    cobalt = CobaltInkDark,
    amber = AmberInkDark,
    slate = SlateInkDark,
    isDark = true,
)

val LocalCadenceColors = staticCompositionLocalOf { LightExtraColors }

val CadenceShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Composable
fun CadenceTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extraColors = if (useDark) DarkExtraColors else LightExtraColors

    CompositionLocalProvider(LocalCadenceColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = CadenceShapes,
            content = content,
        )
    }
}

object CadenceThemeTokens {
    val extra: CadenceExtraColors
        @Composable
        get() = LocalCadenceColors.current
}
