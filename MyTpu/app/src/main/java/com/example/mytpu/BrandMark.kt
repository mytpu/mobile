package com.example.mytpu

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Микрологотип сайта: зелёный крест на сетке 3×3, углы графитовые. */
@Composable
internal fun BrandMark(size: Dp = 36.dp) {
    val cross = MaterialTheme.colorScheme.primary
    val corner = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.size(size)) {
        val cell = this.size.width / 3f
        for (row in 0..2) {
            for (col in 0..2) {
                val isCorner = row != 1 && col != 1
                drawRoundRect(
                    color = if (isCorner) corner else cross,
                    topLeft = Offset(col * cell + cell * 0.05f, row * cell + cell * 0.05f),
                    size = Size(cell * 0.9f, cell * 0.9f),
                    cornerRadius = CornerRadius(cell * 0.15f)
                )
            }
        }
    }
}
