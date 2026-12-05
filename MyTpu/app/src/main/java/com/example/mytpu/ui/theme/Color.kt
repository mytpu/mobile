package com.example.mytpu.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal val LightPalette = lightColorScheme(
    primary = Color(0xFF0B7A37), onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2E7), onPrimaryContainer = Color(0xFF075C29),
    secondaryContainer = Color(0xFFE0F2E7), onSecondaryContainer = Color(0xFF075C29),
    background = Color(0xFFF1F3F4), onBackground = Color(0xFF1E1E1E),
    surface = Color.White, onSurface = Color(0xFF1E1E1E),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF1F3F4), surfaceContainerHigh = Color(0xFFE9EDEE),
    surfaceContainerHighest = Color(0xFFE3E7E8),
    surfaceVariant = Color(0xFFF1F3F4), onSurfaceVariant = Color(0xFF5F666D),
    outline = Color(0xFF778088), outlineVariant = Color(0xFFE1E5E7), error = Color(0xFFA61B1B)
)

internal val DarkPalette = darkColorScheme(
    primary = Color(0xFF53D479), onPrimary = Color(0xFF0E1110),
    primaryContainer = Color(0xFF103A22), onPrimaryContainer = Color(0xFF9BE8AE),
    secondaryContainer = Color(0xFF103A22), onSecondaryContainer = Color(0xFF9BE8AE),
    background = Color(0xFF0E1110), onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF171B19), onSurface = Color(0xFFF4F4F5),
    surfaceContainerLowest = Color(0xFF0E1110), surfaceContainerLow = Color(0xFF171B19),
    surfaceContainer = Color(0xFF1D231F), surfaceContainerHigh = Color(0xFF242A27),
    surfaceContainerHighest = Color(0xFF29312C),
    surfaceVariant = Color(0xFF242A27), onSurfaceVariant = Color(0xFFB4BDB8),
    outline = Color(0xFF85938B), outlineVariant = Color(0xFF323B36), error = Color(0xFFF87171)
)

internal val GraphitePalette = DarkPalette.copy(
    primary = Color(0xFF2FCB53), onPrimary = Color(0xFF0C0C0E),
    primaryContainer = Color(0xFF17291D), secondaryContainer = Color(0xFF17291D),
    background = Color(0xFF0C0C0E), surface = Color(0xFF161618),
    surfaceContainerLowest = Color(0xFF0C0C0E), surfaceContainerLow = Color(0xFF161618),
    surfaceContainer = Color(0xFF1E1E21), surfaceContainerHigh = Color(0xFF232327),
    surfaceContainerHighest = Color(0xFF2A2A2E),
    surfaceVariant = Color(0xFF232327), onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF8B8B93), outlineVariant = Color(0xFF2A2A2E)
)
