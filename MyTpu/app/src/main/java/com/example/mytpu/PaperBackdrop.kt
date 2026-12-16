package com.example.mytpu

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.luminance

/**
 * «Оригами»-фон: на Android 13+ мягкие складки считает AGSL-шейдер (плавные волны двух
 * зелёных оттенков темы), на старых версиях — статичные полупрозрачные листы Canvas.
 */
@Composable
internal fun PaperBackdrop(modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val paper1 = if (dark) Color(0xFF1B3324) else Color(0xFFE4F4EA)
    val paper2 = if (dark) Color(0xFF12201A) else Color(0xFFB9DFC9)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        PaperShader(paper1, paper2, modifier)
    } else {
        PaperCanvas(paper1, paper2, modifier)
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun PaperShader(paper1: Color, paper2: Color, modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "paper")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(30_000, easing = LinearEasing), RepeatMode.Restart),
        label = "paper-time"
    )
    val shader = remember { RuntimeShader(PAPER_AGSL) }
    Canvas(modifier) {
        shader.setFloatUniform("uResolution", size.width, size.height)
        shader.setFloatUniform("uTime", time * 30f)
        shader.setFloatUniform("uColA", paper1.red, paper1.green, paper1.blue, 1f)
        shader.setFloatUniform("uColB", paper2.red, paper2.green, paper2.blue, 1f)
        drawRect(ShaderBrush(shader))
    }
}

@Composable
private fun PaperCanvas(paper1: Color, paper2: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawPath(Path().apply {
            moveTo(w * 0.55f, 0f); lineTo(w * 1.08f, h * 0.42f); lineTo(w * 0.18f, h * 0.38f); close()
        }, paper2.copy(alpha = 0.35f))
        drawPath(Path().apply {
            moveTo(0f, h * 0.55f); lineTo(w * 0.42f, h * 0.72f); lineTo(w * 0.08f, h * 0.95f); lineTo(-w * 0.1f, h * 0.8f); close()
        }, paper1.copy(alpha = 0.55f))
        drawPath(Path().apply {
            moveTo(w * 0.62f, h * 0.86f); lineTo(w * 1.05f, h * 0.78f); lineTo(w * 0.9f, h * 1.07f); lineTo(w * 0.5f, h * 1.02f); close()
        }, paper2.copy(alpha = 0.28f))
        drawRoundRect(
            color = paper1.copy(alpha = 0.5f),
            topLeft = Offset(w * 0.7f, h * 0.12f),
            size = androidx.compose.ui.geometry.Size(w * 0.16f, w * 0.16f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f)
        )
    }
}

private const val PAPER_AGSL = """
uniform float2 uResolution;
uniform float uTime;
uniform float4 uColA;
uniform float4 uColB;

half4 main(float2 p) {
    float x = p.x / uResolution.x;
    float y = p.y / uResolution.y;
    float wave = sin(x * 5.0 + uTime * 0.15) * 0.5 + 0.5;
    float fold = sin((x + y) * 4.0 - uTime * 0.10) * 0.5 + 0.5;
    float t = clamp(wave * 0.65 + fold * 0.35, 0.0, 1.0);
    return mix(half4(uColA), half4(uColB), half(t));
}
"""
