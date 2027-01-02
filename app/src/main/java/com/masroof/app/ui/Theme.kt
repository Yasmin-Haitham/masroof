package com.masroof.app.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

// Masroof palette. Gradients are for page backgrounds, cards, the selected tab and main actions only.
val Ink = Color(0xFF101A24) // deep navy
val Teal = Color(0xFF4DB5B1)
val Lavender = Color(0xFF987FE0)
val DeepTeal = Color(0xFF1D6A72)
val DeepPurple = Color(0xFF6850A0)
val DarkPanel = Color(0xFF263541)
val PanelStroke = Color(0xFF526675)
val OnCard = Color(0xFF17252A)
val SheetColor = Color(0xFFF6F5F2)

val Good = Color(0xFF4E9B70)
val Warn = Color(0xFFE6A13A)
val Bad = Color(0xFFD65E5E)

/** Darker, so small text is readable on the light sheet. */
val GoodText = Color(0xFF2F7650)
val BadText = Color(0xFFB53F3F)

/** The same three levels for the dark background. */
val GoodOnDark = Color(0xFF6FCDC8)
val WarnOnDark = Color(0xFFFFC978)
val BadOnDark = Color(0xFFF08C8C)

private val Panel = Color(0xFFE9EAE8)

private val Dark = darkColorScheme(
    primary = SheetColor, onPrimary = Color(0xFF1C2429),
    background = Ink, onBackground = Color(0xFFF7F8F7),
    surface = Ink, onSurface = Color(0xFFF7F8F7),
    surfaceVariant = DarkPanel, onSurfaceVariant = Color(0xFFB5C0C8),
    surfaceContainer = DarkPanel, outline = PanelStroke, outlineVariant = Color(0xFF3A4B59),
)
private val Sheet = lightColorScheme(
    primary = Color(0xFF1C2429), onPrimary = Color.White,
    secondaryContainer = Color(0xFFDCE9E9), onSecondaryContainer = Color(0xFF1C2429),
    background = SheetColor, onBackground = Color(0xFF1C2429),
    surface = SheetColor, onSurface = Color(0xFF1C2429),
    surfaceVariant = Panel, onSurfaceVariant = Color(0xFF5C676D),
    surfaceContainerLow = SheetColor, surfaceContainer = SheetColor, surfaceContainerHigh = SheetColor,
    surfaceContainerHighest = Panel,
    outline = Color(0xFF748087), outlineVariant = Color(0xFFDDDFDD),
)

/** Always dark. Light areas use [SheetTheme]. */
@Composable
fun MasroofTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = Dark, content = content)

@Composable
fun SheetTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = Sheet) {
    CompositionLocalProvider(LocalContentColor provides Sheet.onSurface, content = content)
}

/** Green when fine, amber when close, red when over. */
fun levelColor(fraction: Double, onDark: Boolean = false): Color = when {
    fraction >= 1.0 -> if (onDark) BadOnDark else Bad
    fraction >= 0.8 -> if (onDark) WarnOnDark else Warn
    else -> if (onDark) GoodOnDark else Good
}
