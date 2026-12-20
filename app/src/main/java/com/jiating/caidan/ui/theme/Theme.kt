package com.jiating.caidan.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Accent = Color(0xFF0A84FF)
private val AccentDark = Color(0xFF64D2FF)
private val Mist = Color(0xFFE8EEF6)
private val MistDeep = Color(0xFF0B1220)
private val Ink = Color(0xFF1C1C1E)
private val Fog = Color(0xFF636366)

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E7FF),
    onPrimaryContainer = Color(0xFF001B3D),
    secondary = Color(0xFF5E5CE6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4E3FF),
    onSecondaryContainer = Color(0xFF1A1860),
    tertiary = Color(0xFF30D158),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC8F5D4),
    onTertiaryContainer = Color(0xFF003918),
    background = Mist,
    onBackground = Ink,
    surface = Color(0xCCFFFFFF),
    onSurface = Ink,
    surfaceVariant = Color(0x99FFFFFF),
    onSurfaceVariant = Fog,
    surfaceContainerLowest = Color(0xE6FFFFFF),
    surfaceContainerLow = Color(0xCCFFFFFF),
    surfaceContainer = Color(0xB8FFFFFF),
    surfaceContainerHigh = Color(0xA3FFFFFF),
    surfaceContainerHighest = Color(0x8FFFFFFF),
    outline = Color(0x4D3C3C43),
    outlineVariant = Color(0x33FFFFFF),
    error = Color(0xFFFF3B30),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    inverseSurface = Color(0xFF2C2C2E),
    inverseOnSurface = Color(0xFFF2F2F7),
    inversePrimary = AccentDark,
)

private val DarkColors = darkColorScheme(
    primary = AccentDark,
    onPrimary = Color(0xFF00315F),
    primaryContainer = Color(0xFF004A8F),
    onPrimaryContainer = Color(0xFFD6E7FF),
    secondary = Color(0xFFBFBFFF),
    onSecondary = Color(0xFF2A2878),
    secondaryContainer = Color(0xFF413F9A),
    onSecondaryContainer = Color(0xFFE4E3FF),
    tertiary = Color(0xFF30D158),
    onTertiary = Color(0xFF003918),
    tertiaryContainer = Color(0xFF005227),
    onTertiaryContainer = Color(0xFFC8F5D4),
    background = MistDeep,
    onBackground = Color(0xFFF2F2F7),
    surface = Color(0x661C1C1E),
    onSurface = Color(0xFFF2F2F7),
    surfaceVariant = Color(0x522C2C2E),
    onSurfaceVariant = Color(0xFFAEAEB2),
    surfaceContainerLowest = Color(0x801C1C1E),
    surfaceContainerLow = Color(0x662C2C2E),
    surfaceContainer = Color(0x803A3A3C),
    surfaceContainerHigh = Color(0x9948484A),
    surfaceContainerHighest = Color(0xB35C5C5E),
    outline = Color(0x66EBEBF5),
    outlineVariant = Color(0x33EBEBF5),
    error = Color(0xFFFF453A),
    onError = Color.White,
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFF2F2F7),
    inverseOnSurface = Color(0xFF1C1C1E),
    inversePrimary = Accent,
)

@Immutable
data class MealPalette(
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val breakfast: Color,
    val lunch: Color,
    val dinner: Color,
    val snack: Color,
    val breakfastTitle: Color,
    val lunchTitle: Color,
    val dinnerTitle: Color,
    val snackTitle: Color,
    val glassStroke: Color,
    val glassFill: Color,
    val backdrop: Brush,
)

private val LightMealPalette = MealPalette(
    warning = Color(0xFFB54708),
    onWarning = Color.White,
    warningContainer = Color(0xFFFFE8CC),
    breakfast = Color(0xFFFF9F0A),
    lunch = Accent,
    dinner = Color(0xFF5E5CE6),
    snack = Color(0xFF30D158),
    breakfastTitle = Color(0xFF8A4500),
    lunchTitle = Color(0xFF003E99),
    dinnerTitle = Color(0xFF3F3DB8),
    snackTitle = Color(0xFF0F6B2C),
    glassStroke = Color.White.copy(alpha = 0.62f),
    glassFill = Color.White.copy(alpha = 0.34f),
    backdrop = Brush.verticalGradient(
        listOf(Color(0xFFF4F7FC), Color(0xFFE7EEF8), Color(0xFFD5E3F4)),
    ),
)

private val DarkMealPalette = MealPalette(
    warning = Color(0xFFFFD60A),
    onWarning = Color(0xFF3B2A00),
    warningContainer = Color(0xFF5C4100),
    breakfast = Color(0xFFFFD60A),
    lunch = AccentDark,
    dinner = Color(0xFFBFBFFF),
    snack = Color(0xFF30D158),
    breakfastTitle = Color(0xFFFFD60A),
    lunchTitle = AccentDark,
    dinnerTitle = Color(0xFFBFBFFF),
    snackTitle = Color(0xFF30D158),
    glassStroke = Color.White.copy(alpha = 0.22f),
    glassFill = Color.White.copy(alpha = 0.10f),
    backdrop = Brush.verticalGradient(
        listOf(Color(0xFF0B1220), Color(0xFF121A2C), Color(0xFF182235)),
    ),
)

val LocalMealPalette = staticCompositionLocalOf { LightMealPalette }

private val MealShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

private val MealTypography = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, lineHeight = 41.sp, fontWeight = FontWeight.Bold),
    headlineLarge = TextStyle(fontSize = 34.sp, lineHeight = 41.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun MealTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkMealPalette else LightMealPalette
    CompositionLocalProvider(LocalMealPalette provides palette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = MealTypography,
            shapes = MealShapes,
            content = content,
        )
    }
}

@Composable
fun categoryColor(category: String): Color {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when (category) {
        "家常" -> if (dark) Color(0xFFFF9F0A) else Color(0xFFC93400)
        "荤菜" -> if (dark) Color(0xFFFF6961) else Color(0xFFD70015)
        "素菜" -> if (dark) Color(0xFF30D158) else Color(0xFF248A3D)
        "汤羹" -> if (dark) Color(0xFF64D2FF) else Color(0xFF0071E3)
        "冷菜" -> if (dark) Color(0xFF63E6E2) else Color(0xFF0A7B75)
        "主食" -> if (dark) Color(0xFFFFD60A) else Color(0xFF9A6700)
        "甜品" -> if (dark) Color(0xFFFF85C0) else Color(0xFFD30F75)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}
