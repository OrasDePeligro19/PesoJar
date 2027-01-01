package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class PesoJarExtendedColors(
    val goldAccent: Color,
    val goldContainer: Color,
    val missedAccent: Color,
    val missedContainer: Color,
    val cardBorder: Color,
    val emeraldGlow: Color,
    val heroScrim: Color,
    val isDark: Boolean
)

private val LightExtendedColors = PesoJarExtendedColors(
    goldAccent = CoinGold,
    goldContainer = CoinGoldSoft,
    missedAccent = MissedAmber,
    missedContainer = MissedAmberSoft,
    cardBorder = WarmBorder,
    emeraldGlow = EmeraldBright,
    heroScrim = EmeraldDeep,
    isDark = false
)

private val DarkExtendedColors = PesoJarExtendedColors(
    goldAccent = DarkGoldAccent,
    goldContainer = DarkGoldContainer,
    missedAccent = DarkMissedAccent,
    missedContainer = DarkMissedContainer,
    cardBorder = DarkBorder,
    emeraldGlow = DarkEmeraldPrimary,
    heroScrim = Color(0xFF04261B),
    isDark = true
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDeep,
    secondary = CoinGold,
    onSecondary = Color.White,
    secondaryContainer = CoinGoldSoft,
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = EmeraldBright,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldMist,
    onTertiaryContainer = EmeraldDeep,
    background = WarmWhiteBg,
    onBackground = InkPrimary,
    surface = CrispSurface,
    onSurface = InkPrimary,
    surfaceVariant = WarmSurfaceLow,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = CrispSurface,
    surfaceContainerLow = WarmSurfaceLow,
    surfaceContainer = Color(0xFFF0ECE5),
    surfaceContainerHigh = WarmSurfaceHigh,
    surfaceContainerHighest = Color(0xFFE3DDD3),
    outline = WarmBorder,
    outlineVariant = Color(0xFFEDE8DF),
    error = MissedAmber,
    onError = Color.White,
    errorContainer = MissedAmberSoft,
    onErrorContainer = Color(0xFF7C2D12)
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = Color(0xFF04261B),
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = DarkGoldAccent,
    onSecondary = Color(0xFF3E2400),
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = Color(0xFF6EE7B7),
    onTertiary = Color(0xFF04261B),
    tertiaryContainer = Color(0xFF0D3327),
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = DarkBg,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLowest = Color(0xFF0A110E),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = Color(0xFF172620),
    surfaceContainerHigh = DarkSurfaceElevated,
    surfaceContainerHighest = Color(0xFF23362F),
    outline = DarkBorder,
    outlineVariant = Color(0xFF1F302A),
    error = DarkMissedAccent,
    onError = Color(0xFF3B1200),
    errorContainer = DarkMissedContainer,
    onErrorContainer = Color(0xFFFED7AA)
)

private val PesoJarShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

object PesoJarThemeTokens {
    val extended: PesoJarExtendedColors
        @Composable
        get() = LocalExtendedColors.current
}

@Composable
fun PesoJarTheme(
    themeMode: String = "LIGHT",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "DARK" -> true
        "SYSTEM" -> isSystemInDarkTheme()
        else -> false
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PesoJarTypography,
            shapes = PesoJarShapes,
            content = content
        )
    }
}
