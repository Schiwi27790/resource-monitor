package com.resourcemonitor.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MonitorColors = darkColorScheme(
    primary = Mint,
    onPrimary = Color(0xFF04231D),
    secondary = Blue,
    onSecondary = Color(0xFF06152E),
    tertiary = Purple,
    background = Bg,
    onBackground = TextPrimary,
    surface = CardDark,
    onSurface = TextPrimary,
    surfaceVariant = CardRaised,
    onSurfaceVariant = TextSecondary,
    outline = StrokeDark,
    error = Red,
    onError = Color.White
)

@Composable
fun ResourceMonitorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MonitorColors,
        typography = Typography,
        content = content
    )
}
