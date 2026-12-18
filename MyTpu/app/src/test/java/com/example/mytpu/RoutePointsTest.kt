package com.example.mytpu

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutePointsTest {
    @Test
    fun `без обоих корпусов дуги нет`() {
        assertNull(routePoints(null, "bldg_1"))
        assertNull(routePoints("bldg_1", null))
        assertNull(routePoints("bldg_1", "нет такого"))
    }

    @Test
    fun `дуга начинается и заканчивается в центрах корпусов на высоте 6`() {
        val from = buildingById("bldg_1")!!
        val to = buildingById("bldg_10")!!
        val points = routePoints(from.id, to.id)
        assertNotNull(points)
        points!!
        assertEquals(49 * 3, points.size)
        assertEquals(from.x, points[0], 0.001f)
        assertEquals(6f, points[1], 0.001f)
        assertEquals(from.z, points[2], 0.001f)
        assertEquals(to.x, points[48 * 3], 0.001f)
        assertEquals(6f, points[48 * 3 + 1], 0.001f)
        assertEquals(to.z, points[48 * 3 + 2], 0.001f)
    }

    @Test
    fun `середина дуги поднята над крышами`() {
        val points = routePoints("bldg_1", "bldg_10")!!
        val top = (1 until 49).maxOf { points[it * 3 + 1] }
        assertTrue(top >= 90f)
    }
}
