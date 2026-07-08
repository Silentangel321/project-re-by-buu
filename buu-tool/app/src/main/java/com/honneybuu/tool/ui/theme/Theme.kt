package com.honneybuu.tool.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.honneybuu.tool.ui.state.BuuToolSession
import com.honneybuu.tool.ui.utils.darken
import com.honneybuu.tool.ui.utils.lighten
import com.honneybuu.tool.ui.utils.parseThemeColor

@Composable
fun BuuToolTheme(content: @Composable () -> Unit) {
    val base = parseThemeColor(BuuToolSession.baseColorHex, Color(0xFF7C3AED))
    val accent = parseThemeColor(BuuToolSession.accentColorHex, Color(0xFF22C55E))
    val darkTheme = BuuToolSession.darkModeEnabled

    val colors = if (darkTheme) {
        darkColorScheme(
            primary = lighten(base, 0.18f),
            secondary = lighten(base, 0.32f),
            tertiary = lighten(accent, 0.12f),
            background = Color(0xFF0F0B18),
            surface = Color(0xFF171222),
            surfaceVariant = darken(base, 0.62f),
            onPrimary = Color.Black,
            onSecondary = Color.Black,
            onTertiary = Color.Black,
            onBackground = Color(0xFFF6F3FF),
            onSurface = Color(0xFFF6F3FF),
            onSurfaceVariant = Color(0xFFD9D0F3)
        )
    } else {
        lightColorScheme(
            primary = darken(base, 0.08f),
            secondary = lighten(base, 0.14f),
            tertiary = darken(accent, 0.1f),
            background = Color(0xFFF8F5FF),
            surface = Color.White,
            surfaceVariant = lighten(base, 0.82f),
            onPrimary = Color.White,
            onSecondary = Color.White,
            onTertiary = Color.White,
            onBackground = Color(0xFF20172E),
            onSurface = Color(0xFF20172E),
            onSurfaceVariant = Color(0xFF5B5667)
        )
    }

    MaterialTheme(
        colorScheme = colors,
        content = content
    )
}
