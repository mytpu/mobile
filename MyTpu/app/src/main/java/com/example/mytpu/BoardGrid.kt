package com.example.mytpu

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.ceil
import kotlin.math.roundToInt

internal val BoardGap = 16.dp

/**
 * Доска как Board.tsx сайта: на узком экране (≤720dp) один столбец, на широком — сетка
 * из шести колонок с размерами 2/3/4/6 и высотой 1/2 ряда; порядок меняется перетаскиванием.
 */
@Composable
internal fun BoardGrid(
    items: List<BoardItem>,
    onReorder: (from: String, to: String) -> Unit,
    onGrid: (id: String, cols: Int, rows: Int) -> Unit,
    onHide: (id: String) -> Unit,
    modifier: Modifier = Modifier,
    widgetContent: @Composable (item: BoardItem, tools: @Composable RowScope.() -> Unit) -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val widthDp = maxWidth.value.roundToInt()
        if (widthDp <= 720) {
            BoardGridNarrow(items, onReorder, onGrid, onHide, widgetContent)
        } else {
            BoardGridWide(widthDp, items, onReorder, onGrid, onHide, widgetContent)
        }
    }
}

@Composable
private fun BoardGridWide(
    widthDp: Int,
    items: List<BoardItem>,
    onReorder: (String, String) -> Unit,
    onGrid: (String, Int, Int) -> Unit,
    onHide: (String) -> Unit,
    widgetContent: @Composable (BoardItem, @Composable RowScope.() -> Unit) -> Unit,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val gap = with(density) { BoardGap.roundToPx() }
    val rects = remember { mutableMapOf<String, Rect>() }
    val flips = rememberBoardFlips()
    var dragId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    val dragStartPointer = remember { mutableStateOf(Offset.Zero) }
    val totalDelta = remember { mutableStateOf(Offset.Zero) }
    val latestOnReorder by rememberUpdatedState(onReorder)

    fun targetAt(pointer: Offset, exclude: String): String? {
        var best: String? = null
        var bestDistance = Float.MAX_VALUE
        for ((id, rect) in rects) {
            if (id == exclude || !rect.contains(pointer)) continue
            val distance = (pointer - rect.center).getDistance()
            if (distance < bestDistance) {
                bestDistance = distance
                best = id
            }
        }
        return best
    }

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
                        BoardCell(item, narrow = false, onGrid, onHide, widgetContent)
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
                                targetAt(pointer, id)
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
        val columnWidth = (width - gap * 5) / 6f
        val spans = items.map { BoardModel.spanFor(it.cols, widthDp).coerceIn(1, 6) }
        val rowSpans = items.map { BoardModel.rowSpanFor(it.rows, widthDp) }
        val widths = spans.map { span ->
            (span * columnWidth + (span - 1) * gap).roundToInt().coerceAtLeast(0)
        }

        val natural = measurables.mapIndexed { index, measurable ->
            measurable.measure(Constraints.fixedWidth(widths[index]))
        }
        var rowHeight = 0
        natural.forEachIndexed { index, placeable ->
            val needed = if (rowSpans[index] == 2) (placeable.height - gap) / 2f else placeable.height.toFloat()
            rowHeight = maxOf(rowHeight, ceil(needed).toInt())
        }

        // Плотная упаковка (grid-auto-flow: dense): первая свободная позиция в строке.
        val occupied = HashSet<Long>()
        val cells = ArrayList<GridCell>(items.size)
        fun fits(row: Int, col: Int, span: Int, rows: Int): Boolean {
            for (dr in 0 until rows) for (dc in 0 until span) {
                if ((row + dr).toLong() * 8 + (col + dc) in occupied) return false
            }
            return true
        }
        for (index in items.indices) {
            val span = spans[index]
            val rows = rowSpans[index]
            var row = 0
            var col = 0
            var placed = false
            while (!placed) {
                for (candidate in 0..(6 - span)) {
                    if (fits(row, candidate, span, rows)) {
                        col = candidate
                        placed = true
                        break
                    }
                }
                if (!placed) row++
            }
            for (dr in 0 until rows) for (dc in 0 until span) {
                occupied += row.toLong() * 8 + (col + dc)
            }
            cells += GridCell(index, row, col, rows)
        }

        val measured = cells.map { cell ->
            val w = widths[cell.index]
            val h = rowHeight * cell.rows + gap * (cell.rows - 1)
            val x = (cell.col * (columnWidth + gap)).roundToInt()
            val y = cell.row * (rowHeight + gap)
            Triple(
                cell,
                measurables[cell.index].measure(Constraints.fixed(w, h.coerceAtLeast(0))),
                Offset(x.toFloat(), y.toFloat()),
            )
        }
        rects.clear()
        measured.forEach { (cell, _, position) ->
            val w = widths[cell.index].toFloat()
            val h = (rowHeight * cell.rows + gap * (cell.rows - 1)).toFloat()
            rects[items[cell.index].id] = Rect(position.x, position.y, position.x + w, position.y + h)
        }
        val rowCount = cells.maxOfOrNull { it.row + it.rows } ?: 0
        val totalHeight = if (rowCount == 0) 0 else rowCount * rowHeight + (rowCount - 1) * gap
        layout(width, totalHeight.coerceIn(0, constraints.maxHeight)) {
            measured.forEach { (_, placeable, position) ->
                placeable.place(position.x.roundToInt(), position.y.roundToInt())
            }
        }
    }
}

private data class GridCell(val index: Int, val row: Int, val col: Int, val rows: Int)

@Composable
internal fun BoardCell(
    item: BoardItem,
    narrow: Boolean,
    onGrid: (String, Int, Int) -> Unit,
    onHide: (String) -> Unit,
    widgetContent: @Composable (BoardItem, @Composable RowScope.() -> Unit) -> Unit,
    minHeight: Dp = 0.dp,
) {
    var flipped by rememberSaveable(item.id) { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 480),
        label = "boardFlip",
    )
    val front = rotation <= 90f
    Box(
        Modifier
            .fillMaxSize()
            .then(if (minHeight.value > 0f) Modifier.heightIn(min = minHeight) else Modifier)
            .graphicsLayer {
                rotationY = if (front) rotation else rotation - 180f
                cameraDistance = 12f * density
            }
    ) {
        if (front) {
            widgetContent(item) {
                if (!narrow) BoardPresets(item, onGrid)
                IconButton(
                    onClick = { flipped = true },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_demo_settings),
                        contentDescription = "Настройки «${BoardModel.widget(item.id).title}»",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        } else {
            BoardSettingsFace(item, narrow, onGrid, onHide) { flipped = false }
        }
    }
}
