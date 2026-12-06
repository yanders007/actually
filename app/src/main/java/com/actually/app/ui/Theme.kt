package com.actually.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.actually.app.data.ThemeMode

val Accent1 = Color(0xFF7C5CFF)
val Accent2 = Color(0xFFC06CFF)
val AccentBrush = Brush.linearGradient(listOf(Accent1, Accent2))
val OkGreen = Color(0xFF2FBF86)

fun ThemeMode.isDark(systemDark: Boolean): Boolean = when (this) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA891FF),
    onPrimary = Color(0xFF14102B),
    background = Color(0xFF0A0B10),
    onBackground = Color(0xFFECEEF5),
    surface = Color(0xFF13151C),
    onSurface = Color(0xFFECEEF5),
    surfaceVariant = Color(0xFF1C1F2A),
    onSurfaceVariant = Color(0xFF9298AB),
    outline = Color(0xFF2C3040),
    outlineVariant = Color(0xFF232735),
    secondaryContainer = Color(0xFF2A2350),
    onSecondaryContainer = Color(0xFFDCD3FF),
    error = Color(0xFFFF8A80),
    errorContainer = Color(0xFF3A1A1F),
    onErrorContainer = Color(0xFFFFD9D6),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF6246EA),
    onPrimary = Color.White,
    background = Color(0xFFF6F4FA),
    onBackground = Color(0xFF15161C),
    surface = Color.White,
    onSurface = Color(0xFF15161C),
    surfaceVariant = Color(0xFFECE9F5),
    onSurfaceVariant = Color(0xFF686D80),
    outline = Color(0xFFD0CCDD),
    outlineVariant = Color(0xFFE6E3EE),
    secondaryContainer = Color(0xFFE6DFFF),
    onSecondaryContainer = Color(0xFF2A1B66),
    error = Color(0xFFC62828),
    errorContainer = Color(0xFFFDE3E1),
    onErrorContainer = Color(0xFF5C1111),
)

private val Serif = FontFamily.Serif

val AppTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = Serif, fontWeight = FontWeight.Bold,
        fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = Serif, fontWeight = FontWeight.Bold,
        fontSize = 25.sp, lineHeight = 31.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = Serif, fontWeight = FontWeight.Bold,
        fontSize = 22.sp, lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = Serif, fontWeight = FontWeight.Bold,
        fontSize = 19.sp, lineHeight = 26.sp,
    ),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 23.sp),
)

@Composable
fun ActuallyTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = mode.isDark(isSystemInDarkTheme())
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        content = content,
    )
}
