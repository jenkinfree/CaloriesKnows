package com.calorie.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF2FA36B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC9F2DD),
    onPrimaryContainer = Color(0xFF063B22),
    secondary = Color(0xFFF2994A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE7CC),
    onSecondaryContainer = Color(0xFF5A3200),
    tertiary = Color(0xFF3E7CB1),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD6E8FB),
    onTertiaryContainer = Color(0xFF06304F),
    background = Color(0xFFF5F8F5),
    onBackground = Color(0xFF17201B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF17201B),
    surfaceVariant = Color(0xFFE5EFE9),
    onSurfaceVariant = Color(0xFF506158),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F5F1),
    surfaceContainer = Color(0xFFEBF2ED),
    surfaceContainerHigh = Color(0xFFE4EDE7),
    surfaceContainerHighest = Color(0xFFDDE8E1),
    outline = Color(0xFF8EA096),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7FD8A8),
    onPrimary = Color(0xFF003824),
    primaryContainer = Color(0xFF1D5B3F),
    onPrimaryContainer = Color(0xFFC9F2DD),
    secondary = Color(0xFFFFB873),
    onSecondary = Color(0xFF4A2800),
    secondaryContainer = Color(0xFF6A3B05),
    onSecondaryContainer = Color(0xFFFFE7CC),
    tertiary = Color(0xFF9BCBF5),
    onTertiary = Color(0xFF003354),
    tertiaryContainer = Color(0xFF1D4C70),
    onTertiaryContainer = Color(0xFFD6E8FB),
    background = Color(0xFF111713),
    onBackground = Color(0xFFDEE5DF),
    surface = Color(0xFF17201B),
    onSurface = Color(0xFFDEE5DF),
    surfaceVariant = Color(0xFF3F4C44),
    onSurfaceVariant = Color(0xFFBECCC3),
    surfaceContainerLowest = Color(0xFF0C120E),
    surfaceContainerLow = Color(0xFF1B241F),
    surfaceContainer = Color(0xFF1F2923),
    surfaceContainerHigh = Color(0xFF29342E),
    surfaceContainerHighest = Color(0xFF34403A),
    outline = Color(0xFF89988F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val AppTypography = Typography()

/** 主题色板之外的语义色（浅色/深色各一套，保证文字对比度达到可读标准） */
@Immutable
data class AppColors(
    val summaryStart: Color,
    val summaryEnd: Color,
    val onSummary: Color,
    val summaryOver: Color,
    val water: Color,
    val exercise: Color,
    val fasting: Color,
    val onFasting: Color,
    val favorite: Color,
    val mealBreakfast: Color,
    val mealLunch: Color,
    val mealDinner: Color,
    val mealSnack: Color,
    val gradeExcellent: Color,
    val gradeGood: Color,
    val gradePass: Color
)

private val LightAppColors = AppColors(
    summaryStart = Color(0xFF2FA36B),
    summaryEnd = Color(0xFF57BE8B),
    onSummary = Color(0xFFFFFFFF),
    summaryOver = Color(0xFFFFD180),
    water = Color(0xFF1770B0),
    exercise = Color(0xFFB4550A),
    fasting = Color(0xFF7C3AED),
    onFasting = Color(0xFFFFFFFF),
    favorite = Color(0xFFB8790A),
    mealBreakfast = Color(0xFFB4550A),
    mealLunch = Color(0xFF1F8A55),
    mealDinner = Color(0xFF3F5FD8),
    mealSnack = Color(0xFFC2547A),
    gradeExcellent = Color(0xFF1F8A55),
    gradeGood = Color(0xFF1770B0),
    gradePass = Color(0xFFB4550A)
)

private val DarkAppColors = AppColors(
    summaryStart = Color(0xFF1D5B3F),
    summaryEnd = Color(0xFF267050),
    onSummary = Color(0xFFEAF7F0),
    summaryOver = Color(0xFFFFC46B),
    water = Color(0xFF7FC0F5),
    exercise = Color(0xFFFFB873),
    fasting = Color(0xFFB69CFF),
    onFasting = Color(0xFF23124A),
    favorite = Color(0xFFF5C063),
    mealBreakfast = Color(0xFFFFB873),
    mealLunch = Color(0xFF7FD8A8),
    mealDinner = Color(0xFF9BB4FF),
    mealSnack = Color(0xFFF4A6BF),
    gradeExcellent = Color(0xFF7FD8A8),
    gradeGood = Color(0xFF9BCBF5),
    gradePass = Color(0xFFFFB873)
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }

@Composable
fun CalorieTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalAppColors provides if (darkTheme) DarkAppColors else LightAppColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = AppTypography,
            content = content
        )
    }
}
