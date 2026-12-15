package com.sameerkhan.dotsandboxes.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Palette {
    val Navy950 = Color(0xFF060A16)
    val Navy900 = Color(0xFF0A1022)
    val Navy800 = Color(0xFF111A33)
    val Navy700 = Color(0xFF18233F)
    val TextPrimary = Color(0xFFEAF0FF)
    val TextSecondary = Color(0xFF8E9AB8)
    val TextMuted = Color(0xFF5B6684)
    val Dot = Color(0xFFDDE5FF)
    val GlassBorder = Color(0x26FFFFFF)
    val ElectricBlue = Color(0xFF2E8BFF)
    val VibrantOrange = Color(0xFFFF8A1E)
    val Violet = Color(0xFF7B5CFF)
    val Gold = Color(0xFFFFC93C)
}

data class PlayerColor(val name: String, val color: Color)

/** Selectable player colours. Keep in sync with PreferencesStore.COLOR_COUNT. */
val PlayerColors = listOf(
    PlayerColor("Electric Blue", Palette.ElectricBlue),
    PlayerColor("Vibrant Orange", Palette.VibrantOrange),
    PlayerColor("Neon Pink", Color(0xFFFF4D9D)),
    PlayerColor("Emerald", Color(0xFF1ED6A0)),
    PlayerColor("Violet", Color(0xFF9D6BFF)),
    PlayerColor("Gold", Palette.Gold),
    PlayerColor("Cyan", Color(0xFF26D7F0)),
    PlayerColor("Crimson", Color(0xFFFF5260)),
)

fun playerColor(index: Int): Color = PlayerColors[index.coerceIn(0, PlayerColors.lastIndex)].color

private val Sans = FontFamily.SansSerif

val AppTypography = Typography(
    displayLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Black, fontSize = 52.sp, letterSpacing = 2.sp),
    displayMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Black, fontSize = 42.sp, letterSpacing = 2.sp),
    displaySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Black, fontSize = 34.sp, letterSpacing = 3.sp),
    headlineLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Black, fontSize = 30.sp, letterSpacing = 1.sp),
    headlineMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 26.sp),
    headlineSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = 1.sp),
    titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, letterSpacing = 0.2.sp),
    titleSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 0.2.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 1.4.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, letterSpacing = 1.8.sp),
    labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 1.6.sp),
)

private val DarkScheme = darkColorScheme(
    primary = Palette.ElectricBlue,
    onPrimary = Color.White,
    secondary = Palette.VibrantOrange,
    onSecondary = Color.White,
    background = Palette.Navy900,
    onBackground = Palette.TextPrimary,
    surface = Palette.Navy800,
    onSurface = Palette.TextPrimary,
    surfaceVariant = Palette.Navy700,
    onSurfaceVariant = Palette.TextSecondary,
    outline = Palette.GlassBorder,
)

@Composable
fun DotsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkScheme, typography = AppTypography, content = content)
}
