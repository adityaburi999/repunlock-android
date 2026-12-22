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
    val Obsidian = Color(0xFF080A0F)
    val Midnight = Color(0xFF0D1321)
    val Carbon = Color(0xFF141B2B)
    val SurfaceElevated = Color(0xFF1C2538)
    val PillActive = Color(0xFF2B354B)
    val GlassBorder = Color(0xFF253047)
    val Hairline = Color(0x18FFFFFF)

    val VoltLime = Color(0xFFC8FF2E)
    val VoltLimeDim = Color(0xFF222E10)
    val KineticCyan = Color(0xFF2CE6FF)
    val KineticCyanDim = Color(0xFF0F2D36)
    val SolarAmber = Color(0xFFFF9F1C)
    val SolarAmberDim = Color(0xFF33230C)
    val PulseCoral = Color(0xFFFF4D6D)
    val PulseCoralDim = Color(0xFF3A1520)
    val Emerald = Color(0xFF22C55E)
    val Violet = Color(0xFF8B8CF8)

    val MuscleIdle = Color(0xFF3D4559)
    val MuscleWarm = Color(0xFFB64866)
    val MuscleHot = Color(0xFFE11D48)

    val TextPrimary = Color(0xFFF8FAFC)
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
    background = RepColors.Midnight,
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
        fontSize = 42.sp,
        lineHeight = 46.sp,
        letterSpacing = (-1.4).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.7).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 23.sp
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
        letterSpacing = 0.3.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 0.7.sp,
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
