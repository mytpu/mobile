package com.example.mytpu.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/* Палитры согласованы с src/design/tokens.css сайта: светлая «Оригами» и «Графит». */
internal val LightPalette = lightColorScheme(
    primary = Color(0xFF0B7A37), onPrimary = Color.White,
    primaryContainer = Color(0xFFE3F4EA), onPrimaryContainer = Color(0xFF075C29),
    secondaryContainer = Color(0xFFE3F4EA), onSecondaryContainer = Color(0xFF075C29),
    background = Color(0xFFF3F5F6), onBackground = Color(0xFF1E1E1E),
    surface = Color.White, onSurface = Color(0xFF1E1E1E),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF3F5F6), surfaceContainerHigh = Color(0xFFEEF0F1),
    surfaceContainerHighest = Color(0xFFE4EAE6),
    surfaceVariant = Color(0xFFF3F5F6), onSurfaceVariant = Color(0xFF5F666D),
    outline = Color(0xFF8A9096), outlineVariant = Color(0xFFE5E8EA), error = Color(0xFFB42323)
)

internal val GraphitePalette = darkColorScheme(
    primary = Color(0xFF2FCB53), onPrimary = Color(0xFF0C0C0E),
    primaryContainer = Color(0xFF17291D), onPrimaryContainer = Color(0xFF9BE8AE),
    secondaryContainer = Color(0xFF17291D), onSecondaryContainer = Color(0xFF9BE8AE),
    background = Color(0xFF0C0C0E), onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF161618), onSurface = Color(0xFFF4F4F5),
    surfaceContainerLowest = Color(0xFF0C0C0E), surfaceContainerLow = Color(0xFF161618),
    surfaceContainer = Color(0xFF1E1E21), surfaceContainerHigh = Color(0xFF232327),
    surfaceContainerHighest = Color(0xFF2A2A2E),
    surfaceVariant = Color(0xFF232327), onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF8B8B93), outlineVariant = Color(0xFF2A2A2E), error = Color(0xFFF87171)
)
