package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MayaCyberColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = VoidBlack,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = HudTextPrimary,
    secondary = NeuralEmerald,
    onSecondary = VoidBlack,
    secondaryContainer = Color(0xFF0A3229),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = AmberPulse,
    onTertiary = VoidBlack,
    tertiaryContainer = Color(0xFF3E2908),
    onTertiaryContainer = Color(0xFFFDE68A),
    background = VoidBlack,
    onBackground = HudTextPrimary,
    surface = PanelDark,
    onSurface = HudTextPrimary,
    surfaceVariant = GlassElevated,
    onSurfaceVariant = HudTextSecondary,
    outline = HudOutline,
    outlineVariant = CyanBorder,
    error = DangerRed,
    onError = Color.White,
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = Color(0xFFFECACA)
)

@Composable
fun MayaHudTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MayaCyberColorScheme,
        typography = Typography,
        content = content
    )
}
