package com.example.mytpu.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.mytpu.R

internal enum class DemoTheme(val label: Int) {
    LIGHT(R.string.theme_light), DARK(R.string.theme_dark),
    GRAPHITE(R.string.theme_graphite), SYSTEM(R.string.theme_system);

    companion object {
        fun fromPreference(value: String?) = entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

internal object DemoSpacing {
    val page = 16.dp
    val gap = 12.dp
    val small = 8.dp
    val touch = 48.dp
    val tile = 16.dp
}

internal fun DemoTheme.isDark(systemDark: Boolean) =
    this == DemoTheme.DARK || this == DemoTheme.GRAPHITE || this == DemoTheme.SYSTEM && systemDark

@Composable
internal fun MyTpuTheme(theme: DemoTheme, content: @Composable () -> Unit) {
    val colors = when (theme) {
        DemoTheme.LIGHT -> LightPalette
        DemoTheme.DARK -> DarkPalette
        DemoTheme.GRAPHITE -> GraphitePalette
        DemoTheme.SYSTEM -> if (isSystemInDarkTheme()) DarkPalette else LightPalette
    }
    MaterialTheme(
        colorScheme = colors,
        typography = Typography,
        shapes = Shapes(
            small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(DemoSpacing.tile),
            large = RoundedCornerShape(DemoSpacing.tile)
        ),
        content = content
    )
}
