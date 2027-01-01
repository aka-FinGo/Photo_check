package com.fingo.photocheck.ui.theme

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class PhotoCheckColors(
    val isDark: Boolean,
    val surfaceElevated: Color,
    val glassBackground: Color,
    val border: Color,
    val borderStrong: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val dangerSoft: Color,
    val accentViolet: Color,
    val stackLayer1: Color,
    val stackLayer2: Color,
    val sleepTop: Color,
    val sleepMid: Color,
    val sleepBottom: Color,
    val scrim: Color
)

private val DarkExtendedColors = PhotoCheckColors(
    isDark = true,
    surfaceElevated = Color(0xFF191F2C),
    glassBackground = Color(0xD1121620),
    border = Color(0x1AFFFFFF),
    borderStrong = Color(0x2EFFFFFF),
    success = Color(0xFF10B981),
    successSoft = Color(0x2910B981),
    warning = Color(0xFFF59E0B),
    warningSoft = Color(0x29F59E0B),
    dangerSoft = Color(0x29EF4444),
    accentViolet = Color(0xFF8B5CF6),
    stackLayer1 = Color(0xFF1E293B),
    stackLayer2 = Color(0xFF0F172A),
    sleepTop = Color(0xFF090D1B),
    sleepMid = Color(0xFF1E254D),
    sleepBottom = Color(0xFF04060D),
    scrim = Color(0x99000000)
)

private val LightExtendedColors = PhotoCheckColors(
    isDark = false,
    surfaceElevated = Color(0xFFECEFF5),
    glassBackground = Color(0xDBFFFFFF),
    border = Color(0x170F172A),
    borderStrong = Color(0x2E0F172A),
    success = Color(0xFF059669),
    successSoft = Color(0x1F059669),
    warning = Color(0xFFD97706),
    warningSoft = Color(0x1FD97706),
    dangerSoft = Color(0x1FDC2626),
    accentViolet = Color(0xFF7C3AED),
    stackLayer1 = Color(0xFFCBD5E1),
    stackLayer2 = Color(0xFFE2E8F0),
    sleepTop = Color(0xFF0B1022),
    sleepMid = Color(0xFF1E254D),
    sleepBottom = Color(0xFF05070F),
    scrim = Color(0x80000000)
)

val LocalPhotoCheckColors = staticCompositionLocalOf { DarkExtendedColors }

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF3B82F6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1D4ED8),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF8B5CF6),
    onSecondary = Color.White,
    tertiary = Color(0xFF10B981),
    onTertiary = Color.White,
    background = Color(0xFF05070B),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF11151E),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF191F2C),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0x29FFFFFF),
    error = Color(0xFFEF4444),
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF7C3AED),
    onSecondary = Color.White,
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    background = Color(0xFFF6F7FA),
    onBackground = Color(0xFF09090B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF09090B),
    surfaceVariant = Color(0xFFECEFF5),
    onSurfaceVariant = Color(0xFF52525B),
    outline = Color(0x240F172A),
    error = Color(0xFFDC2626),
    onError = Color.White
)

val PhotoCheckTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium
    )
)

val PhotoCheckShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object PhotoCheckThemeTokens {
    val colors: PhotoCheckColors
        @Composable
        get() = LocalPhotoCheckColors.current
}

@Composable
fun PhotoCheckTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalPhotoCheckColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PhotoCheckTypography,
            shapes = PhotoCheckShapes,
            content = content
        )
    }
}
