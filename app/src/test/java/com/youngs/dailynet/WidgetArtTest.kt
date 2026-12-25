package com.youngs.dailynet

import com.youngs.dailynet.widget.WidgetArt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max

class WidgetArtTest {
    private fun height(side: List<Int>, k: Float, min: Float) = side.sumOf { max(min, it * k).toDouble() }

    @Test
    fun `더 높은 쪽이 자리를 꽉 채운다`() {
        val k = WidgetArt.perKcal(listOf(1540), listOf(1873), 34f, 0f)
        assertEquals(34.0, height(listOf(1873), k, 0f), 0.01)
    }

    @Test
    fun `작은 항목이 최소 높이로 늘어나도 자리를 넘지 않는다`() {
        val eat = listOf(1200, 900, 30, 20)
        val k = WidgetArt.perKcal(eat, listOf(1500, 40), 94f, 15f)
        val tall = height(eat, k, 15f)
        assertTrue(tall <= 94.01 && tall > 93)
    }

    @Test
    fun `한쪽이 비어도 계산된다`() {
        assertTrue(WidgetArt.perKcal(emptyList(), listOf(1500), 94f, 15f) > 0f)
    }
}
