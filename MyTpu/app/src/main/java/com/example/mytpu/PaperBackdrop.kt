package com.example.mytpu

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance

/** «Оригами»-фон сайта: полупрозрачные зелёные листы за содержимым. */
@Composable
internal fun PaperBackdrop(modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val sheet = if (dark) Color(0xFF1B3324) else Color(0xFFB9DFC9)
    val sheetSoft = if (dark) Color(0xFF12201A) else Color(0xFFE4F4EA)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawPath(Path().apply {
            moveTo(w * 0.55f, 0f); lineTo(w * 1.08f, h * 0.42f); lineTo(w * 0.18f, h * 0.38f); close()
        }, sheet.copy(alpha = 0.35f))
        drawPath(Path().apply {
            moveTo(0f, h * 0.55f); lineTo(w * 0.42f, h * 0.72f); lineTo(w * 0.08f, h * 0.95f); lineTo(-w * 0.1f, h * 0.8f); close()
        }, sheetSoft.copy(alpha = 0.55f))
        drawPath(Path().apply {
            moveTo(w * 0.62f, h * 0.86f); lineTo(w * 1.05f, h * 0.78f); lineTo(w * 0.9f, h * 1.07f); lineTo(w * 0.5f, h * 1.02f); close()
        }, sheet.copy(alpha = 0.28f))
        drawPath(Path().apply {
            moveTo(w * 0.72f, h * 0.12f); lineTo(w * 0.9f, h * 0.2f); lineTo(w * 0.84f, h * 0.38f); lineTo(w * 0.66f, h * 0.32f); close()
        }, sheetSoft.copy(alpha = 0.5f))
    }
}
