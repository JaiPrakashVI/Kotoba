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
import com.example.core.model.ThemeMode

private val KotobaLightColorScheme = lightColorScheme(
    primary = VermilionAccent,
    onPrimary = Color.White,
    primaryContainer = VermilionContainer,
    onPrimaryContainer = VermilionAccent,
    secondary = MatchaAccent,
    onSecondary = Color.White,
    secondaryContainer = MatchaContainer,
    onSecondaryContainer = SumiTextPrimary,
    tertiary = AmberReview,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = SumiTextPrimary,
    background = WashiBackground,
    onBackground = SumiTextPrimary,
    surface = WashiSurface,
    onSurface = SumiTextPrimary,
    surfaceVariant = WashiSurfaceVariant,
    onSurfaceVariant = StoneTextSecondary,
    outline = LinenBorder,
    outlineVariant = WarmNeutral,
    error = VermilionAccent,
    onError = Color.White,
    surfaceContainerLowest = WashiSurface,
    surfaceContainerLow = WashiBackground,
    surfaceContainer = WashiSurfaceVariant,
    surfaceContainerHigh = WarmNeutral,
    surfaceContainerHighest = LinenBorder,
)

private val KotobaDarkColorScheme = darkColorScheme(
    primary = NightVermilion,
    onPrimary = NightBackground,
    primaryContainer = NightVermilionContainer,
    onPrimaryContainer = NightVermilion,
    secondary = NightMatcha,
    onSecondary = NightBackground,
    secondaryContainer = NightMatchaContainer,
    onSecondaryContainer = NightTextPrimary,
    tertiary = NightAmber,
    onTertiary = NightBackground,
    tertiaryContainer = NightAmberContainer,
    onTertiaryContainer = NightTextPrimary,
    background = NightBackground,
    onBackground = NightTextPrimary,
    surface = NightSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightTextSecondary,
    outline = NightBorder,
    outlineVariant = NightWarmNeutral,
    error = NightVermilion,
    onError = NightBackground,
    surfaceContainerLowest = NightBackground,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurfaceVariant,
    surfaceContainerHigh = NightWarmNeutral,
    surfaceContainerHighest = NightBorder,
)

val KotobaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

data class KotobaExtraColors(
    val warmNeutral: Color,
    val ratingAgain: Color,
    val ratingHard: Color,
    val ratingGood: Color,
    val ratingEasy: Color,
    val isDark: Boolean,
)

val LocalKotobaExtraColors = staticCompositionLocalOf {
    KotobaExtraColors(
        warmNeutral = WarmNeutral,
        ratingAgain = RatingAgainLight,
        ratingHard = RatingHardLight,
        ratingGood = RatingGoodLight,
        ratingEasy = RatingEasyLight,
        isDark = false,
    )
}

object KotobaSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
}

@Composable
fun KotobaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) KotobaDarkColorScheme else KotobaLightColorScheme
    val extras = if (darkTheme) {
        KotobaExtraColors(
            warmNeutral = NightWarmNeutral,
            ratingAgain = RatingAgainDark,
            ratingHard = RatingHardDark,
            ratingGood = RatingGoodDark,
            ratingEasy = RatingEasyDark,
            isDark = true,
        )
    } else {
        KotobaExtraColors(
            warmNeutral = WarmNeutral,
            ratingAgain = RatingAgainLight,
            ratingHard = RatingHardLight,
            ratingGood = RatingGoodLight,
            ratingEasy = RatingEasyLight,
            isDark = false,
        )
    }

    CompositionLocalProvider(LocalKotobaExtraColors provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = KotobaShapes,
            content = content,
        )
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    KotobaTheme(
        themeMode = if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT,
        content = content,
    )
}
