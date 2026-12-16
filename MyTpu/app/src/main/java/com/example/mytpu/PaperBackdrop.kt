package com.example.mytpu

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * «Оригами»-фон сайта: на Android 13+ мягкий анимированный градиент считает AGSL-шейдер,
 * поверх всегда плавают те же четыре бумажных листа, что и на сайте (треугольники, ромб,
 * пятиугольник; подъём на 18 dp за 41/37/46/29 секунд в обе стороны).
 */
@Composable
internal fun PaperBackdrop(modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val baseA = if (dark) Color(0xFF0C0C0E) else Color(0xFFF3F5F6)
    val baseB = if (dark) Color(0xFF101812) else Color(0xFFEAF3EE)
    val paper1 = if (dark) Color(0xFF1B3324) else Color(0xFFE4F4EA)
    val paper2 = if (dark) Color(0xFF12201A) else Color(0xFFB9DFC9)
    val shadow = if (dark) Color(0x80000000) else Color(0x290B7A37)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        PaperShader(baseA, baseB, modifier)
    } else {
        PaperFlat(baseA, modifier)
    }
    PaperSheets(paper1, paper2, shadow, dark, modifier)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun PaperShader(baseA: Color, baseB: Color, modifier: Modifier) {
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
        shader.setFloatUniform("uColA", baseA.red, baseA.green, baseA.blue, 1f)
        shader.setFloatUniform("uColB", baseB.red, baseB.green, baseB.blue, 1f)
        drawRect(ShaderBrush(shader))
    }
}

@Composable
private fun PaperFlat(base: Color, modifier: Modifier) {
    Canvas(modifier) { drawRect(base) }
}

@Composable
private fun PaperSheets(paper1: Color, paper2: Color, shadow: Color, dark: Boolean, modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "sheets")
    val driftA by transition.animateFloat(0f, 1f, infiniteRepeatable(
        tween(41_000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sheet-a")
    val driftB by transition.animateFloat(0f, 1f, infiniteRepeatable(
        tween(37_000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sheet-b")
    val driftC by transition.animateFloat(0f, 1f, infiniteRepeatable(
        tween(46_000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sheet-c")
    val driftD by transition.animateFloat(0f, 1f, infiniteRepeatable(
        tween(29_000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sheet-d")
    val opacity = if (dark) 0.70f else 0.62f
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val lift = 18.dp.toPx()

        fun path(vararg points: Pair<Float, Float>) = Path().apply {
            points.forEachIndexed { index, (x, y) ->
                if (index == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }

        fun brush(x: Float, y: Float, side: Float, alpha: Float) = Brush.linearGradient(
            colors = listOf(paper1.copy(alpha = alpha), paper2.copy(alpha = alpha), shadow.copy(alpha = alpha * 0.6f)),
            start = Offset(x, y),
            end = Offset(x + side, y + side)
        )

        // A — большой треугольник за шапкой (справа сверху), rotate(7deg)
        withTransform({
            translate(0f, -lift * driftA)
            rotate(7f, Offset(w * 0.74f, h * 0.16f))
        }) {
            drawPath(
                path(
                    w * 0.55f to -h * 0.05f,
                    w * 1.12f to h * 0.42f,
                    w * 0.05f to h * 0.38f
                ),
                brush(w * 0.55f, 0f, w * 0.6f, opacity)
            )
        }

        // B — ромб слева, rotate(-12deg)
        withTransform({
            translate(0f, -lift * driftB)
            rotate(-12f, Offset(w * 0.02f, h * 0.56f))
        }) {
            val s = w * 0.48f
            val left = -w * 0.24f
            val top = h * 0.4f
            drawPath(
                path(
                    left + s * 0.5f to top,
                    left + s to top + s * 0.5f,
                    left + s * 0.5f to top + s,
                    left to top + s * 0.5f
                ),
                brush(left, top, s, opacity * 0.75f)
            )
        }

        // C — загнутый угол у нижнего края (справа снизу), rotate(-4deg)
        withTransform({
            translate(0f, -lift * driftC)
            rotate(-4f, Offset(w * 0.74f, h * 0.86f))
        }) {
            val left = w * 0.58f
            val top = h * 0.74f
            drawPath(
                path(
                    left to top,
                    left + w * 0.44f to top,
                    left + w * 0.26f to top + h * 0.3f
                ),
                brush(left, top, w * 0.35f, opacity)
            )
        }

        // D — тихий пятиугольник вверху, rotate(16deg)
        withTransform({
            translate(0f, -lift * driftD)
            rotate(16f, Offset(w * 0.78f, h * 0.24f))
        }) {
            val s = w * 0.26f
            val left = w * 0.65f
            val top = h * 0.2f
            drawPath(
                path(
                    left + s * 0.5f to top,
                    left + s to top + s * 0.34f,
                    left + s * 0.8f to top + s,
                    left + s * 0.2f to top + s,
                    left to top + s * 0.34f
                ),
                brush(left, top, s, opacity * 0.5f)
            )
        }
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
