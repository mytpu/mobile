package com.example.mytpu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal data class BoardFlipRequest(val oldPositions: Map<String, Offset>)

@Composable
internal fun rememberBoardFlips(): BoardFlips = remember { BoardFlips() }

/** Плавный переезд соседей после перестановки: старые места → новые за 280 мс (как FLIP на сайте). */
internal class BoardFlips {
    private val anims = mutableStateMapOf<String, Animatable<Offset, AnimationVector2D>>()
    var pending by mutableStateOf<BoardFlipRequest?>(null)

    fun offsetOf(id: String): Offset = anims[id]?.value ?: Offset.Zero

    fun launch(scope: CoroutineScope, rects: Map<String, Rect>) {
        val request = pending ?: return
        pending = null
        for ((id, oldPosition) in request.oldPositions) {
            val rect = rects[id] ?: continue
            val delta = oldPosition - rect.topLeft
            if (delta == Offset.Zero) continue
            val anim = anims.getOrPut(id) { Animatable(Offset.Zero, Offset.VectorConverter) }
            scope.launch {
                anim.snapTo(delta)
                anim.animateTo(Offset.Zero, tween(280, easing = FastOutSlowInEasing))
            }
        }
    }
}
