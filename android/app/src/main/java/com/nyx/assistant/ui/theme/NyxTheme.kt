package com.nyx.assistant.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal object NyxColors {
    val Background = Color(0xFF080B12)
    val Surface = Color(0xFF101725)
    val SurfaceElevated = Color(0xFF151F30)
    val SurfaceSoft = Color(0xFF1A2638)
    val Cyan = Color(0xFF35D8EF)
    val CyanMuted = Color(0xFF1B8498)
    val Violet = Color(0xFF8981FF)
    val TextPrimary = Color(0xFFF1F6FC)
    val TextSecondary = Color(0xFF9AAABD)
    val Divider = Color(0xFF263448)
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
