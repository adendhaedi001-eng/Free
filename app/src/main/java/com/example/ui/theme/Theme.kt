package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.model.AttendanceStatus

@Immutable
data class AttendanceSemanticColors(
    val hadir: Color,
    val sakit: Color,
    val izin: Color,
    val alpa: Color,
    val highlight: Color,
    val subtleSurface: Color,
) {
    fun colorFor(status: AttendanceStatus): Color = when (status) {
        AttendanceStatus.H -> hadir
        AttendanceStatus.S -> sakit
        AttendanceStatus.I -> izin
        AttendanceStatus.A -> alpa
    }
}

val LocalAttendanceColors = staticCompositionLocalOf {
    AttendanceSemanticColors(
        hadir = HadirLight,
        sakit = SakitLight,
        izin = IzinLight,
        alpa = AlpaLight,
        highlight = AmberGold,
        subtleSurface = SurfaceAltLight,
    )
}

private val LightColorScheme = lightColorScheme(
    primary = NavyInk,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE3F0),
    onPrimaryContainer = NavyInk,
    secondary = AmberGold,
    onSecondary = NavyInk,
    secondaryContainer = Color(0xFFFFF2C6),
    onSecondaryContainer = NavyInk,
    background = CanvasLight,
    onBackground = NavyInk,
    surface = SurfaceLight,
    onSurface = NavyInk,
    surfaceVariant = CanvasLight,
    onSurfaceVariant = MuteLight,
    outline = LineLight,
    outlineVariant = LineLight,
    error = AlpaLight,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = NavyInk,
    primaryContainer = Color(0xFF2B3B58),
    onPrimaryContainer = InkDark,
    secondary = AmberGold,
    onSecondary = NavyInk,
    secondaryContainer = Color(0xFF332A0E),
    onSecondaryContainer = Color(0xFFFFE594),
    background = CanvasDark,
    onBackground = InkDark,
    surface = SurfaceDark,
    onSurface = InkDark,
    surfaceVariant = CanvasDark,
    onSurfaceVariant = MuteDark,
    outline = LineDark,
    outlineVariant = LineDark,
    error = AlpaDark,
    onError = CanvasDark,
)

@Composable
fun AbsensiRaportTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) {
        AttendanceSemanticColors(
            hadir = HadirDark,
            sakit = SakitDark,
            izin = IzinDark,
            alpa = AlpaDark,
            highlight = AmberGold,
            subtleSurface = SurfaceAltDark,
        )
    } else {
        AttendanceSemanticColors(
            hadir = HadirLight,
            sakit = SakitLight,
            izin = IzinLight,
            alpa = AlpaLight,
            highlight = AmberGold,
            subtleSurface = SurfaceAltLight,
        )
    }

    CompositionLocalProvider(LocalAttendanceColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}
