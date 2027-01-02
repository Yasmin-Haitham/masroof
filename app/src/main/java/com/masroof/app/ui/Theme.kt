package com.masroof.app.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

val Good = Color(0xFF2E7D32)
val Warn = Color(0xFFE08A00)
val Bad = Color(0xFFC62828)

/** The same three levels, readable on the dark background. */
val GoodOnDark = Color(0xFF6FE39A)
val WarnOnDark = Color(0xFFFFC65C)
val BadOnDark = Color(0xFFFF8A80)

val Ink = Color(0xFF101214)
val DarkPanel = Color(0xFF2A2D31)
private val Panel = Color(0xFFF3F3F5)

private val Dark = darkColorScheme(
    primary = Color.White, onPrimary = Ink,
    background = Ink, onBackground = Color.White,
    surface = Ink, onSurface = Color.White, onSurfaceVariant = Color(0xFFA3A7AC),
)
private val Sheet = lightColorScheme(
    primary = Color(0xFF1B1D20), onPrimary = Color.White,
    secondaryContainer = Color(0xFFE4E4E8), onSecondaryContainer = Ink,
    background = Color.White, onBackground = Color(0xFF1B1D20),
    surface = Color.White, onSurface = Color(0xFF1B1D20),
    surfaceVariant = Panel, onSurfaceVariant = Color(0xFF6B6E73),
    surfaceContainerLow = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Panel,
    outline = Color(0xFF7A7D82), outlineVariant = Color(0xFFE6E6E9),
)

/** Always dark. White areas use [SheetTheme]. */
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
