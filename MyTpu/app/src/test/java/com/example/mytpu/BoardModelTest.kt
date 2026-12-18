package com.example.mytpu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardModelTest {
    @Test
    fun `умолчания совпадают с сайтом`() {
        val defaults = BoardModel.DEFAULT_ITEMS
        assertEquals(listOf("today", "deadlines", "inbox", "marks", "requests"), defaults.map { it.id })
        assertEquals(6 to 2, defaults[0].cols to defaults[0].rows)
        defaults.drop(1).forEach { assertEquals(3 to 1, it.cols to it.rows) }
        assertTrue(defaults.all { it.visible })
        assertFalse(BoardModel.isCustom(defaults))
    }

    @Test
    fun `число строк списка как rowsFor на сайте`() {
        assertEquals(2, BoardModel.rowsFor(2, 1))
        assertEquals(3, BoardModel.rowsFor(3, 1))
        assertEquals(3, BoardModel.rowsFor(4, 1))
        assertEquals(3, BoardModel.rowsFor(6, 1))
        assertEquals(6, BoardModel.rowsFor(2, 2))
        assertEquals(6, BoardModel.rowsFor(6, 2))
    }

    @Test
    fun `чтение битого значения возвращает умолчания`() {
        assertEquals(BoardModel.DEFAULT_ITEMS, BoardModel.read(null))
        assertEquals(BoardModel.DEFAULT_ITEMS, BoardModel.read("{не json"))
        assertEquals(BoardModel.DEFAULT_ITEMS, BoardModel.read("""{"id":"today"}"""))
    }

    @Test
    fun `чтение выбрасывает неизвестные и добавляет пропущенные`() {
        val raw = """
            [
              {"id":"marks","visible":false,"cols":2,"rows":2},
              {"id":"unknown","visible":true,"cols":6,"rows":2},
              {"id":"marks","visible":true,"cols":6,"rows":2},
              {"id":"today","size":"S"}
            ]
        """.trimIndent()
        val items = BoardModel.read(raw)
        assertEquals(listOf("marks", "today", "deadlines", "inbox", "requests"), items.map { it.id })
        assertEquals(BoardItem("marks", false, 2, 2), items[0])
        assertEquals(BoardItem("today", true, 2, 1), items[1])
        assertEquals(BoardItem("deadlines", true, 3, 1), items[2])
    }

    @Test
    fun `недопустимые размеры заменяются умолчанием или старым размером`() {
        val raw = """[{"id":"today","cols":5,"rows":3,"size":"M"},{"id":"inbox","cols":4},{"id":"requests","rows":2}]"""
        val items = BoardModel.read(raw)
        assertEquals(3 to 1, items.first { it.id == "today" }.let { it.cols to it.rows })
        assertEquals(4 to 1, items.first { it.id == "inbox" }.let { it.cols to it.rows })
        assertEquals(3 to 2, items.first { it.id == "requests" }.let { it.cols to it.rows })
    }

    @Test
    fun `запись и чтение обратимы`() {
        val items = BoardModel.setGrid(BoardModel.toggle(BoardModel.DEFAULT_ITEMS, "inbox"), "marks", 4, 2)
        assertEquals(items, BoardModel.read(BoardModel.write(items)))
    }

    @Test
    fun `старые настройки Android переносятся`() {
        val items = BoardModel.fromLegacy(
            hidden = setOf("deadlines"),
            order = "marks,today,bad,today",
            sizes = mapOf("today" to "M", "requests" to "S"),
        )
        assertEquals(listOf("marks", "today", "deadlines", "inbox", "requests"), items.map { it.id })
        assertFalse(items.first { it.id == "deadlines" }.visible)
        assertEquals(3 to 1, items.first { it.id == "today" }.let { it.cols to it.rows })
        assertEquals(2 to 1, items.first { it.id == "requests" }.let { it.cols to it.rows })
    }

    @Test
    fun `перестановка toggle и размеры`() {
        val items = BoardModel.DEFAULT_ITEMS
        assertEquals(
            listOf("deadlines", "inbox", "marks", "requests", "today"),
            BoardModel.reorder(items, "today", "requests").map { it.id },
        )
        assertEquals(
            listOf("deadlines", "inbox", "marks", "today", "requests"),
            BoardModel.reorder(items, "today", "marks").map { it.id },
        )
        assertEquals(
            listOf("deadlines", "today", "inbox", "marks", "requests"),
            BoardModel.move(items, "today", 1).map { it.id },
        )
        assertFalse(BoardModel.toggle(items, "today").first().visible)
        assertTrue(BoardModel.isCustom(BoardModel.setGrid(items, "today", 3, 1)))
        assertEquals(items, BoardModel.setGrid(items, "today", 5, 2))
        assertEquals(items, BoardModel.reorder(items, "today", "нет такого"))
    }

    @Test
    fun `брейкпоинты сетки как в Board css`() {
        assertEquals(1, BoardModel.spanFor(2, 720))
        assertEquals(1, BoardModel.spanFor(6, 360))
        assertEquals(3, BoardModel.spanFor(2, 900))
        assertEquals(6, BoardModel.spanFor(4, 900))
        assertEquals(3, BoardModel.spanFor(3, 900))
        assertEquals(2, BoardModel.spanFor(2, 1101))
        assertEquals(4, BoardModel.spanFor(4, 1101))
        assertEquals(6, BoardModel.spanFor(6, 1101))
        assertEquals(1, BoardModel.rowSpanFor(2, 720))
        assertEquals(2, BoardModel.rowSpanFor(2, 721))
    }
}
