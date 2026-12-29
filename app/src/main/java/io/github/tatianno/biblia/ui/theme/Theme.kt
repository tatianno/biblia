package io.github.tatianno.biblia.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.tatianno.biblia.data.preferences.ThemeMode

private val LightBibleColorScheme = lightColorScheme(
    primary = DeepGold,
    onPrimary = LightPaper,
    primaryContainer = LightSurfaceElevated,
    onPrimaryContainer = LeatherBlack,
    secondary = LeatherBlack,
    onSecondary = ClassicGold,
    secondaryContainer = LightSurfaceElevated,
    onSecondaryContainer = LightInk,
    tertiary = AntiqueGold,
    onTertiary = LeatherBlack,
    background = LightPaper,
    onBackground = LightInk,
    surface = LightPaper,
    onSurface = LightInk,
    surfaceVariant = LightSurface,
    onSurfaceVariant = LightInkMuted,
    outline = LightRule,
    outlineVariant = LightSurfaceElevated,
)

private val SepiaBibleColorScheme = lightColorScheme(
    primary = SepiaGold,
    onPrimary = SepiaPaper,
    primaryContainer = SepiaSurfaceElevated,
    onPrimaryContainer = SepiaInk,
    secondary = Color(0xFF2E251B),
    onSecondary = SoftGold,
    secondaryContainer = SepiaSurfaceElevated,
    onSecondaryContainer = SepiaInk,
    tertiary = AntiqueGold,
    onTertiary = LeatherBlack,
    background = SepiaPaper,
    onBackground = SepiaInk,
    surface = SepiaPaper,
    onSurface = SepiaInk,
    surfaceVariant = SepiaSurface,
    onSurfaceVariant = SepiaInkMuted,
    outline = SepiaRule,
    outlineVariant = SepiaSurfaceElevated,
)

private val DarkBibleColorScheme = darkColorScheme(
    primary = SoftGold,
    onPrimary = LeatherBlack,
    primaryContainer = DarkSurfaceElevated,
    onPrimaryContainer = SoftGold,
    secondary = DarkInk,
    onSecondary = LeatherBlack,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = DarkInk,
    tertiary = AntiqueGold,
    onTertiary = LeatherBlack,
    background = DarkPaper,
    onBackground = DarkInk,
    surface = DarkPaper,
    onSurface = DarkInk,
    surfaceVariant = DarkSurface,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkRule,
    outlineVariant = DarkSurfaceElevated,
)

data class BibleExtraColors(
    val isDark: Boolean,
    val coverBlack: Color = LeatherBlack,
    val coverGold: Color = ClassicGold,
    val noteIndicator: Color,
    val selectionTint: Color,
    val chromeBackground: Color,
)

private val LocalBibleExtraColors = staticCompositionLocalOf {
    BibleExtraColors(
        isDark = false,
        noteIndicator = DeepGold,
        selectionTint = Color(0x1F8A6A28),
        chromeBackground = LightSurface,
    )
}

object BibliaThemeTokens {
    val extras: BibleExtraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalBibleExtraColors.current
}

@Composable
fun BibliaTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT, ThemeMode.SEPIA -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = when (themeMode) {
        ThemeMode.LIGHT -> LightBibleColorScheme
        ThemeMode.SEPIA -> SepiaBibleColorScheme
        ThemeMode.DARK -> DarkBibleColorScheme
        ThemeMode.SYSTEM -> if (isDark) DarkBibleColorScheme else LightBibleColorScheme
    }

    val extraColors = when {
        themeMode == ThemeMode.SEPIA -> BibleExtraColors(
            isDark = false,
            noteIndicator = SepiaGold,
            selectionTint = Color(0x22855E22),
            chromeBackground = SepiaSurface,
        )
        isDark -> BibleExtraColors(
            isDark = true,
            noteIndicator = SoftGold,
            selectionTint = Color(0x29D4B46A),
            chromeBackground = DarkSurface,
        )
        else -> BibleExtraColors(
            isDark = false,
            noteIndicator = DeepGold,
            selectionTint = Color(0x1F8A6A28),
            chromeBackground = LightSurface,
        )
    }

    CompositionLocalProvider(LocalBibleExtraColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
