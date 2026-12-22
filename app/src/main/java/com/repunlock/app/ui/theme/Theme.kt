package com.repunlock.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object RepColors {
    val Obsidian = Color(0xFF090B10)
    val Carbon = Color(0xFF121620)
    val SurfaceElevated = Color(0xFF1A202E)
    val GlassBorder = Color(0xFF283247)
    val VoltLime = Color(0xFFC8FF2E)
    val VoltLimeDim = Color(0xFF232E10)
    val KineticCyan = Color(0xFF2CE6FF)
    val KineticCyanDim = Color(0xFF0F2D36)
    val SolarAmber = Color(0xFFFF9F1C)
    val SolarAmberDim = Color(0xFF33230C)
    val PulseCoral = Color(0xFFFF4D6D)
    val Emerald = Color(0xFF34D399)
    val Violet = Color(0xFFA78BFA)
    val TextPrimary = Color(0xFFF4F6FB)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
    val StudioWhite = Color(0xFFFFFFFF)
}

private val RepDarkColorScheme = darkColorScheme(
    primary = RepColors.VoltLime,
    onPrimary = RepColors.Obsidian,
    primaryContainer = RepColors.VoltLimeDim,
    onPrimaryContainer = RepColors.VoltLime,
    secondary = RepColors.KineticCyan,
    onSecondary = RepColors.Obsidian,
    secondaryContainer = RepColors.KineticCyanDim,
    onSecondaryContainer = RepColors.KineticCyan,
    tertiary = RepColors.SolarAmber,
    onTertiary = RepColors.Obsidian,
    background = RepColors.Obsidian,
    onBackground = RepColors.TextPrimary,
    surface = RepColors.Carbon,
    onSurface = RepColors.TextPrimary,
    surfaceVariant = RepColors.SurfaceElevated,
    onSurfaceVariant = RepColors.TextSecondary,
    outline = RepColors.GlassBorder,
    error = RepColors.PulseCoral,
    onError = Color.White
)

private val RepTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-1.2).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        letterSpacing = 0.4.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun RepUnlockTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RepDarkColorScheme,
        typography = RepTypography,
        content = content
    )
}
