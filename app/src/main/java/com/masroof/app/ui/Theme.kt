package com.masroof.app.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val Good = Color(0xFF2E7D32)
val Warn = Color(0xFFE08A00)
val Bad = Color(0xFFC62828)

private val Light = lightColorScheme(
    primary = Color(0xFF00695C),
    secondary = Color(0xFF4E6A65),
    tertiary = Color(0xFF8D5B00),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF6FD8C4),
    secondary = Color(0xFFB3CCC7),
    tertiary = Color(0xFFF2BE6B),
)

@Composable
fun MasroofTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        dark -> Dark
        else -> Light
    }
    MaterialTheme(colorScheme = colors, content = content)
}

/** Green when fine, amber when close, red when over. */
fun levelColor(fraction: Double): Color = when {
    fraction >= 1.0 -> Bad
    fraction >= 0.8 -> Warn
    else -> Good
}
