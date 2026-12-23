package com.liquidfreenotes.app.ui.theme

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class LiquidColors(
    val isDark: Boolean,
    val background: Color,
    val railBackground: Color,
    val sidebarBackground: Color,
    val glassSurface: Color,
    val glassElevated: Color,
    val glassBorder: Color,
    val glassRimTop: Color,
    val chipBackground: Color,
    val accent: Color,
    val accentContainer: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val paperBackground: Color,
    val paperLine: Color,
    val shadowColor: Color,
    val pdfBadgeBg: Color,
    val pdfBadgeFg: Color,
    val docxBadgeBg: Color,
    val docxBadgeFg: Color,
    val noteBadgeBg: Color,
    val noteBadgeFg: Color,
    val voiceBadgeBg: Color,
    val voiceBadgeFg: Color
)

val LightLiquidColors = LiquidColors(
    isDark = false,
    background = Color(0xFFF5F7F6),
    railBackground = Color(0xFFFBFCFC),
    sidebarBackground = Color(0xFFFDFEFE),
    glassSurface = Color(0xE8FFFFFF),
    glassElevated = Color(0xFFFFFFFF),
    glassBorder = Color(0x1815231D),
    glassRimTop = Color(0xCCFFFFFF),
    chipBackground = Color(0xFFF0F3F2),
    accent = Color(0xFF28523D),
    accentContainer = Color(0xFFDCECE4),
    onAccent = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF131D19),
    textSecondary = Color(0xFF4D5E57),
    textMuted = Color(0xFF83938C),
    paperBackground = Color(0xFFFFFFFF),
    paperLine = Color(0xFFE5ECE8),
    shadowColor = Color(0x140E1C16),
    pdfBadgeBg = Color(0xFFFCE8E6),
    pdfBadgeFg = Color(0xFFC44D40),
    docxBadgeBg = Color(0xFFE3EEF9),
    docxBadgeFg = Color(0xFF2F659B),
    noteBadgeBg = Color(0xFFE0F0E8),
    noteBadgeFg = Color(0xFF2E6E4E),
    voiceBadgeBg = Color(0xFFECE6F8),
    voiceBadgeFg = Color(0xFF6B4EA0)
)

/**
 * True OLED-friendly dark palette: near-black surfaces turn off pixels
 * on AMOLED tablets & phones for dramatically lower battery drain.
 */
val AmoledLiquidColors = LiquidColors(
    isDark = true,
    background = Color(0xFF070A0D),
    railBackground = Color(0xFF0A0F13),
    sidebarBackground = Color(0xFF0D1318),
    glassSurface = Color(0xCC121920),
    glassElevated = Color(0xFF18222B),
    glassBorder = Color(0x28FFFFFF),
    glassRimTop = Color(0x36D7EFE2),
    chipBackground = Color(0xFF151E26),
    accent = Color(0xFF72B592),
    accentContainer = Color(0xFF1A3429),
    onAccent = Color(0xFF06160E),
    textPrimary = Color(0xFFEDF3F0),
    textSecondary = Color(0xFF9EB0A8),
    textMuted = Color(0xFF64766E),
    paperBackground = Color(0xFF0E1419),
    paperLine = Color(0xFF1E2931),
    shadowColor = Color(0x66000000),
    pdfBadgeBg = Color(0xFF33191A),
    pdfBadgeFg = Color(0xFFF28B82),
    docxBadgeBg = Color(0xFF16283B),
    docxBadgeFg = Color(0xFF8AB4F8),
    noteBadgeBg = Color(0xFF152E23),
    noteBadgeFg = Color(0xFF81C995),
    voiceBadgeBg = Color(0xFF271B3A),
    voiceBadgeFg = Color(0xFFC5A3F5)
)

val LocalLiquidColors = staticCompositionLocalOf { LightLiquidColors }

private val LiquidTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.4.sp
    )
)

private val LiquidShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun LiquidFreenotesTheme(
    isAmoledDark: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (isAmoledDark) AmoledLiquidColors else LightLiquidColors
    val m3Scheme = if (isAmoledDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentContainer,
            background = palette.background,
            surface = palette.glassSurface,
            surfaceVariant = palette.chipBackground,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.glassBorder
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentContainer,
            background = palette.background,
            surface = palette.glassSurface,
            surfaceVariant = palette.chipBackground,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.glassBorder
        )
    }

    CompositionLocalProvider(LocalLiquidColors provides palette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = LiquidTypography,
            shapes = LiquidShapes,
            content = content
        )
    }
}
