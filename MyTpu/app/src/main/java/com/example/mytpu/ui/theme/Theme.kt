package com.example.mytpu.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.mytpu.R

internal enum class DemoTheme(val label: Int) {
    LIGHT(R.string.theme_light), GRAPHITE(R.string.theme_graphite);

    companion object {
        fun fromPreference(value: String?): DemoTheme = when (value) {
            GRAPHITE.name, "DARK" -> GRAPHITE
            else -> LIGHT
        }
    }
}

internal object DemoSpacing {
    val page = 16.dp
    val gap = 12.dp
    val small = 8.dp
    val touch = 48.dp
    val tile = 16.dp
}

internal fun DemoTheme.isDark(@Suppress("UNUSED_PARAMETER") systemDark: Boolean): Boolean =
    this == DemoTheme.GRAPHITE

@Composable
internal fun MyTpuTheme(theme: DemoTheme, content: @Composable () -> Unit) {
    val colors = when (theme) {
        DemoTheme.LIGHT -> LightPalette
        DemoTheme.GRAPHITE -> GraphitePalette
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
