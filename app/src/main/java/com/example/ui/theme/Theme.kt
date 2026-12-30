package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

@Immutable
data class GradeColors(
    val again: Color,
    val againContainer: Color,
    val hard: Color,
    val hardContainer: Color,
    val good: Color,
    val goodContainer: Color,
    val easy: Color,
    val easyContainer: Color
)

private val DarkGradeColors = GradeColors(
    again = GradeAgainDark,
    againContainer = GradeAgainBgDark,
    hard = GradeHardDark,
    hardContainer = GradeHardBgDark,
    good = GradeGoodDark,
    goodContainer = GradeGoodBgDark,
    easy = GradeEasyDark,
    easyContainer = GradeEasyBgDark
)

private val LightGradeColors = GradeColors(
    again = GradeAgainLight,
    againContainer = GradeAgainBgLight,
    hard = GradeHardLight,
    hardContainer = GradeHardBgLight,
    good = GradeGoodLight,
    goodContainer = GradeGoodBgLight,
    easy = GradeEasyLight,
    easyContainer = GradeEasyBgLight
)

val LocalGradeColors = staticCompositionLocalOf { LightGradeColors }

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = BrandCobalt,
    onPrimary = Color.White,
    primaryContainer = BrandCobaltSoft,
    onPrimaryContainer = BrandCobaltDeep,
    secondary = Color(0xFF0D9468),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDFF7EE),
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = AmberStreak,
    onTertiary = Color(0xFF231800),
    background = LightCanvas,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceSubtle,
    onSurfaceVariant = LightInkSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceSubtle,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = Color(0xFFC2CEE0),
    outline = LightInkMuted,
    outlineVariant = LightOutline,
    error = GradeAgainLight,
    onError = Color.White,
    errorContainer = GradeAgainBgLight,
    onErrorContainer = Color(0xFF9F1239)
)

private val DarkColorScheme = darkColorScheme(
    primary = BrandCobaltDark,
    onPrimary = Color(0xFF061B3A),
    primaryContainer = BrandCobaltDarkSoft,
    onPrimaryContainer = Color(0xFFD8E8FF),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF032A1D),
    secondaryContainer = Color(0xFF103025),
    onSecondaryContainer = Color(0xFFC2F7E2),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF2A1B00),
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceSubtle,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLowest = DarkCanvas,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceSubtle,
    surfaceContainerHighest = DarkSurfaceHigh,
    outline = DarkInkMuted,
    outlineVariant = DarkOutline,
    error = GradeAgainDark,
    onError = Color(0xFF4C0519),
    errorContainer = GradeAgainBgDark,
    onErrorContainer = Color(0xFFFFDFE6)
)

private val MindAnchorShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MindAnchorTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onDarkThemeResolved: (Boolean) -> Unit = {},
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // Only update system bar appearance when resolved theme actually flips (prevents per-frame Window thrash)
    val latestOnDarkThemeResolved = androidx.compose.runtime.rememberUpdatedState(onDarkThemeResolved)
    LaunchedEffect(darkTheme) {
        latestOnDarkThemeResolved.value(darkTheme)
    }

    // Memoize dynamic Material You color scheme so system color IPC runs only when theme changes
    val colorScheme = remember(context, darkTheme) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (darkTheme) {
                dynamicDarkColorScheme(context).copy(
                    background = DarkCanvas,
                    surface = DarkSurface,
                    surfaceVariant = DarkSurfaceSubtle,
                    outlineVariant = DarkOutline
                )
            } else {
                dynamicLightColorScheme(context).copy(
                    background = LightCanvas,
                    surface = LightSurface,
                    surfaceVariant = LightSurfaceSubtle,
                    onBackground = LightInk,
                    onSurface = LightInk,
                    onSurfaceVariant = LightInkSecondary,
                    outlineVariant = LightOutline
                )
            }
        } else {
            if (darkTheme) DarkColorScheme else LightColorScheme
        }
    }

    val gradeColors = if (darkTheme) DarkGradeColors else LightGradeColors

    CompositionLocalProvider(
        LocalGradeColors provides gradeColors,
        LocalIsDarkTheme provides darkTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MindAnchorTypography,
            shapes = MindAnchorShapes,
            content = content
        )
    }
}
