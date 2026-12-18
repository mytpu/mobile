package com.example.mytpu

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/** Виджет доски: умолчания из WIDGETS сайта (ширина в колонках шестиколоночной сетки, высота в рядах). */
internal data class BoardWidgetInfo(
    val id: String,
    val title: String,
    val service: String,
    val cols: Int,
    val rows: Int,
)

internal data class BoardItem(
    val id: String,
    val visible: Boolean,
    val cols: Int,
    val rows: Int,
)

/** Модель доски как boardStore.ts сайта: сетка 6 колонок, размеры 2/3/4/6 × 1/2, порядок и скрытие. */
internal object BoardModel {
    val COLS = listOf(2, 3, 4, 6)
    val ROWS = listOf(1, 2)
    val PRESETS = listOf("S" to (2 to 1), "M" to (3 to 1), "L" to (6 to 2))

    val WIDGETS = listOf(
        BoardWidgetInfo("today", "Сегодня", "Расписание", 6, 2),
        BoardWidgetInfo("deadlines", "Дедлайны", "Moodle", 3, 1),
        BoardWidgetInfo("inbox", "Почта и курсы", "Почта", 3, 1),
        BoardWidgetInfo("marks", "Оценки", "Личный кабинет", 3, 1),
        BoardWidgetInfo("requests", "Заявки", "help.tpu.ru", 3, 1),
    )

    val DEFAULT_ITEMS: List<BoardItem> = WIDGETS.map { BoardItem(it.id, true, it.cols, it.rows) }

    const val STORAGE_KEY = "mytpu.board.v1"
    const val LEGACY_HIDDEN = "hidden"
    const val LEGACY_ORDER = "order"
    const val LEGACY_SIZES = "sizes"

    fun widget(id: String): BoardWidgetInfo = WIDGETS.firstOrNull { it.id == id } ?: WIDGETS[0]

    /** Сколько строк списка показывать: узкий виджет — короткая выжимка, высокий — до шести. */
    fun rowsFor(cols: Int, rows: Int): Int = when {
        rows == 2 -> 6
        cols <= 2 -> 2
        else -> 3
    }

    /** Размер старого формата S/M/L → колонки/ряды (только чтение сохранённых настроек). */
    fun fromLegacySize(size: String?, fallback: BoardWidgetInfo): Pair<Int, Int> = when (size) {
        "S" -> 2 to 1
        "M" -> 3 to 1
        "L" -> 6 to 2
        else -> fallback.cols to fallback.rows
    }

    /** Чтение настройки: неизвестные виджеты выбрасываем, пропущенные — добавляем из умолчаний. */
    fun read(raw: String?): List<BoardItem> {
        if (raw.isNullOrBlank()) return DEFAULT_ITEMS
        return runCatching {
            val array = JsonParser.parseString(raw)
            if (!array.isJsonArray) return DEFAULT_ITEMS
            parseItems(array.asJsonArray)
        }.getOrElse { DEFAULT_ITEMS }
    }

    private fun parseItems(array: JsonArray): List<BoardItem> {
        val items = mutableListOf<BoardItem>()
        for (element in array) {
            val obj = element.takeIf { it.isJsonObject }?.asJsonObject ?: continue
            val id = obj.string("id") ?: continue
            val meta = WIDGETS.firstOrNull { it.id == id } ?: continue
            if (items.any { it.id == id }) continue
            val legacy = fromLegacySize(obj.string("size"), meta)
            val cols = obj.int("cols")?.takeIf { it in COLS } ?: legacy.first
            val rows = obj.int("rows")?.takeIf { it in ROWS } ?: legacy.second
            items += BoardItem(id, obj.boolean("visible") ?: true, cols, rows)
        }
        for (fallback in DEFAULT_ITEMS) {
            if (items.none { it.id == fallback.id }) items += fallback
        }
        return items
    }

    fun write(items: List<BoardItem>): String {
        val array = JsonArray()
        for (item in items) {
            array.add(JsonObject().apply {
                addProperty("id", item.id)
                addProperty("visible", item.visible)
                addProperty("cols", item.cols)
                addProperty("rows", item.rows)
            })
        }
        return array.toString()
    }

    /** Старый формат Android (hidden/order/sizes отдельными ключами) → список виджетов доски. */
    fun fromLegacy(hidden: Set<String>?, order: String?, sizes: Map<String, String>): List<BoardItem> {
        val byId = DEFAULT_ITEMS.associateBy { it.id }
        val ordered = order.orEmpty().split(",").map(String::trim).filter { it in byId }.distinct()
        val all = ordered + DEFAULT_ITEMS.map { it.id }.filter { it !in ordered }
        return all.map { id ->
            val item = byId.getValue(id)
            val (cols, rows) = fromLegacySize(sizes[id], widget(id))
            item.copy(cols = cols, rows = rows, visible = id !in hidden.orEmpty())
        }
    }

    fun toggle(items: List<BoardItem>, id: String): List<BoardItem> =
        items.map { if (it.id == id) it.copy(visible = !it.visible) else it }

    fun setGrid(items: List<BoardItem>, id: String, cols: Int, rows: Int): List<BoardItem> {
        if (cols !in COLS || rows !in ROWS) return items
        return items.map { if (it.id == id) it.copy(cols = cols, rows = rows) else it }
    }

    fun move(items: List<BoardItem>, id: String, direction: Int): List<BoardItem> {
        val index = items.indexOfFirst { it.id == id }
        val target = index + direction
        if (index < 0 || target !in items.indices) return items
        val next = items.toMutableList()
        val saved = next[index]
        next[index] = next[target]
        next[target] = saved
        return next
    }

    fun reorder(items: List<BoardItem>, from: String, to: String): List<BoardItem> {
        val source = items.indexOfFirst { it.id == from }
        val target = items.indexOfFirst { it.id == to }
        if (source < 0 || target < 0 || source == target) return items
        val next = items.toMutableList()
        val moved = next.removeAt(source)
        next.add(target, moved)
        return next
    }

    fun reset(): List<BoardItem> = DEFAULT_ITEMS

    fun isCustom(items: List<BoardItem>): Boolean =
        items.size != DEFAULT_ITEMS.size ||
            items.withIndex().any { (index, item) ->
                val fallback = DEFAULT_ITEMS[index]
                item.id != fallback.id || item.cols != fallback.cols ||
                    item.rows != fallback.rows || item.visible != fallback.visible
            }

    /** Ширина ячейки в колонках с учётом брейкпоинтов сайта: ≤720 — один столбец, ≤1100 — c2→3, c4→6. */
    fun spanFor(cols: Int, widthDp: Int): Int = when {
        widthDp <= 720 -> 1
        widthDp <= 1100 -> when (cols) {
            2 -> 3
            4 -> 6
            else -> cols
        }
        else -> cols
    }

    /** Высота ячейки в рядах: на узком экране ряд один, как в медиазапросе сайта. */
    fun rowSpanFor(rows: Int, widthDp: Int): Int = if (widthDp <= 720) 1 else rows

    private fun JsonObject.string(name: String): String? {
        val value = get(name) ?: return null
        return if (value.isJsonPrimitive && value.asJsonPrimitive.isString) value.asString else null
    }

    private fun JsonObject.int(name: String): Int? {
        val value = get(name) ?: return null
        return if (value.isJsonPrimitive && value.asJsonPrimitive.isNumber) value.asInt else null
    }

    private fun JsonObject.boolean(name: String): Boolean? {
        val value = get(name) ?: return null
        return if (value.isJsonPrimitive && value.asJsonPrimitive.isBoolean) value.asBoolean else null
    }
}
