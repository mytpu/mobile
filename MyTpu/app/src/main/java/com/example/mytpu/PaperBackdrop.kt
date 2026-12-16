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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * «Оригами»-фон сайта: AGSL-шейдер мягкого градиента (Android 13+) и поверх него те же
 * четыре бумажных листа, что в paper.css: большой треугольник, ромб, нижний треугольник,
 * пятиугольник. На мобильном размере сайта — 340, 220, 220×180 и 96 dp; листы плавно
 * поднимаются и чуть поворачиваются, как в анимации paper-drift.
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
        tween(18_000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sheet-a")
    val driftB by transition.animateFloat(0f, 1f, infiniteRepeatable(
        tween(15_000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sheet-b")
    val driftC by transition.animateFloat(0f, 1f, infiniteRepeatable(
        tween(21_000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sheet-c")
    val driftD by transition.animateFloat(0f, 1f, infiniteRepeatable(
        tween(13_000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sheet-d")
    val opacity = if (dark) 0.70f else 0.62f
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val lift = 22.dp.toPx()

        // A — большой треугольник за шапкой (340×340, top -110, right -90).
        val sideA = 340.dp.toPx()
        val leftA = w - sideA + 90.dp.toPx()
        val topA = -110.dp.toPx()
        withTransform({
            translate(0f, -lift * driftA)
            rotate(7f + driftA * 1.6f, Offset(leftA + sideA / 2f, topA + sideA / 2f))
        }) {
            val path = Path().apply {
                moveTo(leftA + sideA * 0.48f, topA)
                lineTo(leftA + sideA, topA + sideA)
                lineTo(leftA, topA + sideA)
                close()
            }
            drawPaper(path, paper1, paper2, shadow, leftA, topA, sideA, opacity)
        }

        // B — ромб слева (220×220, left -120, top 38%).
        val sideB = 220.dp.toPx()
        val leftB = -120.dp.toPx()
        val topB = h * 0.38f
        withTransform({
            translate(0f, -lift * driftB)
            rotate(-12f + driftB * 1.4f, Offset(leftB + sideB / 2f, topB + sideB / 2f))
        }) {
            val path = Path().apply {
                moveTo(leftB + sideB * 0.5f, topB)
                lineTo(leftB + sideB, topB + sideB * 0.5f)
                lineTo(leftB + sideB * 0.5f, topB + sideB)
                lineTo(leftB, topB + sideB * 0.5f)
                close()
            }
            drawPaper(path, paper1, paper2, shadow, leftB, topB, sideB, opacity * 0.7f)
        }

        // C — нижний треугольник (220×180, right 8%, bottom -90).
        val widthC = 220.dp.toPx()
        val heightC = 180.dp.toPx()
        val leftC = w * 0.92f - widthC
        val topC = h - heightC + 90.dp.toPx()
        withTransform({
            translate(0f, -lift * driftC)
            rotate(-4f - driftC * 1.2f, Offset(leftC + widthC / 2f, topC + heightC / 2f))
        }) {
            val path = Path().apply {
                moveTo(leftC, topC)
                lineTo(leftC + widthC, topC)
                lineTo(leftC + widthC * 0.58f, topC + heightC)
                close()
            }
            drawPaper(path, paper1, paper2, shadow, leftC, topC, widthC, opacity * 0.8f)
        }

        // D — тихий пятиугольник (96×96, top 9%, right 12%).
        val sideD = 96.dp.toPx()
        val leftD = w * 0.88f - sideD
        val topD = h * 0.09f
        withTransform({
            translate(0f, -lift * 0.6f * driftD)
            rotate(16f + driftD * 2f, Offset(leftD + sideD / 2f, topD + sideD / 2f))
        }) {
            val path = Path().apply {
                moveTo(leftD + sideD * 0.5f, topD)
                lineTo(leftD + sideD, topD + sideD * 0.34f)
                lineTo(leftD + sideD * 0.8f, topD + sideD)
                lineTo(leftD + sideD * 0.2f, topD + sideD)
                lineTo(leftD, topD + sideD * 0.34f)
                close()
            }
            drawPaper(path, paper1, paper2, shadow, leftD, topD, sideD, opacity * 0.5f)
        }
    }
}

private fun DrawScope.drawPaper(
    path: Path, paper1: Color, paper2: Color, shadow: Color,
    left: Float, top: Float, side: Float, alpha: Float
) {
    val start = Offset(left, top)
    val end = Offset(left + side * 0.75f, top + side)
    drawPath(
        path,
        Brush.linearGradient(
            colors = listOf(paper1.copy(alpha = alpha), paper2.copy(alpha = alpha)),
            start = start,
            end = end
        )
    )
    drawPath(
        path,
        Brush.linearGradient(
            0f to Color.Transparent,
            0.58f to Color.Transparent,
            1f to shadow.copy(alpha = alpha),
            start = start,
            end = end
        )
    )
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
