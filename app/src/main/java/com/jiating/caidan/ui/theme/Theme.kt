package com.jiating.caidan.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider

private val Clay = Color(0xFF9A3F1B)
private val ClayDeep = Color(0xFF5C1F00)
private val Rice = Color(0xFFFFF8F3)
private val Ink = Color(0xFF221A15)
private val Olive = Color(0xFF55624A)

private val LightColors = lightColorScheme(
    primary = Clay,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBCC),
    onPrimaryContainer = Color(0xFF351000),
    secondary = Olive,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8E7C8),
    onSecondaryContainer = Color(0xFF131F0C),
    tertiary = Color(0xFF7A5630),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDDB8),
    onTertiaryContainer = Color(0xFF2B1700),
    background = Rice,
    onBackground = Ink,
    surface = Rice,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF2E4DA),
    onSurfaceVariant = Color(0xFF52443C),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFF1E8),
    surfaceContainer = Color(0xFFFBE9DE),
    surfaceContainerHigh = Color(0xFFF6E3D6),
    surfaceContainerHighest = Color(0xFFF0DDCF),
    outline = Color(0xFF85746B),
    outlineVariant = Color(0xFFD7C3B8),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    inverseSurface = Color(0xFF382E28),
    inverseOnSurface = Color(0xFFFFEDE6),
    inversePrimary = Color(0xFFFFB596),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB596),
    onPrimary = ClayDeep,
    primaryContainer = Color(0xFF7A2E0C),
    onPrimaryContainer = Color(0xFFFFDBCC),
    secondary = Color(0xFFBCCBAE),
    onSecondary = Color(0xFF27331C),
    secondaryContainer = Color(0xFF3E4A33),
    onSecondaryContainer = Color(0xFFD8E7C8),
    tertiary = Color(0xFFE6C09A),
    onTertiary = Color(0xFF432C0A),
    tertiaryContainer = Color(0xFF5C4120),
    onTertiaryContainer = Color(0xFFFFDDB8),
    background = Color(0xFF1A120E),
    onBackground = Color(0xFFF6E6DC),
    surface = Color(0xFF1A120E),
    onSurface = Color(0xFFF6E6DC),
    surfaceVariant = Color(0xFF52443C),
    onSurfaceVariant = Color(0xFFD7C3B8),
    surfaceContainerLowest = Color(0xFF140E0B),
    surfaceContainerLow = Color(0xFF221912),
    surfaceContainer = Color(0xFF271E19),
    surfaceContainerHigh = Color(0xFF322822),
    surfaceContainerHighest = Color(0xFF3D332C),
    outline = Color(0xFFA08D83),
    outlineVariant = Color(0xFF52443C),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFF6E6DC),
    inverseOnSurface = Color(0xFF382E28),
    inversePrimary = Clay,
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
)

private val LightMealPalette = MealPalette(
    warning = Color(0xFF5C2800),
    onWarning = Color.White,
    warningContainer = Color(0xFFFFDCC2),
    breakfast = Color(0xFF8A5A12),
    lunch = Clay,
    dinner = Color(0xFF3D4F78),
    snack = Color(0xFF3E6844),
)

private val DarkMealPalette = MealPalette(
    warning = Color(0xFFFFDCC2),
    onWarning = Color(0xFF5C2800),
    warningContainer = Color(0xFF5C2E00),
    breakfast = Color(0xFFE7C888),
    lunch = Color(0xFFFFB596),
    dinner = Color(0xFFC5D4F2),
    snack = Color(0xFFB7D0AE),
)

val LocalMealPalette = staticCompositionLocalOf { LightMealPalette }

private val MealShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private val MealTypography = Typography(
    displaySmall = TextStyle(fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.SemiBold),
    headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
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
        "家常" -> if (dark) Color(0xFFFFB596) else Color(0xFF9A3F1B)
        "荤菜" -> if (dark) Color(0xFFFFAB9D) else Color(0xFF8E2F2A)
        "素菜" -> if (dark) Color(0xFFA8C98A) else Color(0xFF3F6B2E)
        "汤羹" -> if (dark) Color(0xFFA9C7E8) else Color(0xFF3D5F82)
        "冷菜" -> if (dark) Color(0xFFB7D0AE) else Color(0xFF3E6844)
        "主食" -> if (dark) Color(0xFFE7C888) else Color(0xFF8A5A12)
        "甜品" -> if (dark) Color(0xFFE7B4C8) else Color(0xFF8A3E62)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}
