package com.nyx.assistant.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal object NyxColors {
    val Background = Color(0xFF080B14)
    val BackgroundGlow = Color(0xFF101A2A)
    val Surface = Color(0xFF101827)
    val SurfaceElevated = Color(0xFF172337)
    val SurfaceSoft = Color(0xFF202D43)
    val Cyan = Color(0xFF65E6D2)
    val CyanMuted = Color(0xFF2A9F98)
    val Violet = Color(0xFFA394FF)
    val TextPrimary = Color(0xFFF3F6FC)
    val TextSecondary = Color(0xFFA3B0C4)
    val Divider = Color(0xFF2A3950)
    val Success = Color(0xFF6BD6A4)
    val Warning = Color(0xFFF0C477)
    val Error = Color(0xFFFF7C88)
}

private val NyxDarkScheme = darkColorScheme(
    primary = NyxColors.Cyan,
    onPrimary = Color(0xFF001419),
    secondary = NyxColors.Violet,
    onSecondary = Color(0xFF100D2D),
    background = NyxColors.Background,
    onBackground = NyxColors.TextPrimary,
    surface = NyxColors.Surface,
    onSurface = NyxColors.TextPrimary,
    surfaceVariant = NyxColors.SurfaceSoft,
    onSurfaceVariant = NyxColors.TextSecondary,
    outline = NyxColors.Divider,
    error = NyxColors.Error
)

@Composable
fun NyxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NyxDarkScheme,
        content = content
    )
}
