package com.example.mytpu

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt

/**
 * Доска в один столбец (≤720dp): долгое нажатие поднимает карточку, она едет за пальцем,
 * а порядок меняется при отпускании — соседи плавно переезжают (FLIP), без дёрганья в процессе.
 */
@Composable
internal fun BoardGridNarrow(
    items: List<BoardItem>,
    onReorder: (String, String) -> Unit,
    onGrid: (String, Int, Int) -> Unit,
    onHide: (String) -> Unit,
    widgetContent: @Composable (BoardItem, @Composable RowScope.() -> Unit) -> Unit,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val gap = with(density) { BoardGap.toPx() }.roundToInt()
    val rects = remember { mutableMapOf<String, Rect>() }
    val flips = rememberBoardFlips()
    var dragId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    val dragStartPointer = remember { mutableStateOf(Offset.Zero) }
    val totalDelta = remember { mutableStateOf(Offset.Zero) }
    val latestOnReorder by rememberUpdatedState(onReorder)

    LaunchedEffect(items) { flips.launch(this, rects) }

    Layout(
        content = {
            items.forEach { item ->
                key(item.id) {
                    Box(
                        Modifier
                            .zIndex(if (dragId == item.id) 4f else 0f)
                            .graphicsLayer {
                                if (dragId == item.id) {
                                    translationX = dragOffset.x
                                    translationY = dragOffset.y
                                } else {
                                    val flip = flips.offsetOf(item.id)
                                    translationX = flip.x
                                    translationY = flip.y
                                }
                            }
                    ) {
                        BoardCell(
                            item,
                            narrow = true,
                            onGrid = onGrid,
                            onHide = onHide,
                            widgetContent = widgetContent,
                            minHeight = if (item.rows == 2) 320.dp else 0.dp,
                        )
                    }
                }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { pointer ->
                        val hit = rects.entries
                            .filter { (_, rect) -> rect.contains(pointer) }
                            .minByOrNull { (_, rect) -> (pointer - rect.center).getDistance() }
                            ?: return@detectDragGesturesAfterLongPress
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        dragId = hit.key
                        dragStartPointer.value = pointer
                        totalDelta.value = Offset.Zero
                        dragOffset = Offset.Zero
                    },
                    onDrag = { change, amount ->
                        if (dragId == null) return@detectDragGesturesAfterLongPress
                        change.consume()
                        totalDelta.value += amount
                        dragOffset = totalDelta.value
                    },
                    onDragEnd = {
                        val id = dragId
                        if (id != null) {
                            val pointer = dragStartPointer.value + totalDelta.value
                            val target = if (totalDelta.value.getDistance() > 8f) {
                                rects.entries
                                    .filter { (key, rect) -> key != id && rect.contains(pointer) }
                                    .minByOrNull { (_, rect) -> (pointer - rect.center).getDistance() }
                                    ?.key
                            } else null
                            val oldPositions = rects.mapValues { (key, rect) ->
                                rect.topLeft + if (key == id) dragOffset else Offset.Zero
                            }
                            dragId = null
                            dragOffset = Offset.Zero
                            if (target != null) {
                                flips.pending = BoardFlipRequest(oldPositions)
                                latestOnReorder(id, target)
                            }
                        } else {
                            dragOffset = Offset.Zero
                        }
                    },
                    onDragCancel = {
                        dragId = null
                        dragOffset = Offset.Zero
                    },
                )
            },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val placeables = measurables.map { it.measure(Constraints.fixedWidth(width)) }
        rects.clear()
        var top = 0
        placeables.forEachIndexed { index, placeable ->
            rects[items[index].id] = Rect(
                0f, top.toFloat(), width.toFloat(), (top + placeable.height).toFloat()
            )
            top += placeable.height + gap
        }
        val totalHeight = (top - gap).coerceAtLeast(0)
        layout(width, totalHeight) {
            var y = 0
            placeables.forEach { placeable ->
                placeable.place(0, y)
                y += placeable.height + gap
            }
        }
    }
}
