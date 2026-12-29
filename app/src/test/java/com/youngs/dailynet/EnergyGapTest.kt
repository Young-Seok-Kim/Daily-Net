package com.youngs.dailynet

import com.youngs.dailynet.data.model.DailyRecordModel
import com.youngs.dailynet.util.EnergyGap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** 계산한 몸무게 변화와 실제 변화를 견주는 산수 검증 */
class EnergyGapTest {

    private val today = LocalDate.of(2026, 12, 29)

    /** [days]일 전부터 오늘까지 매일. 하루 순칼로리는 [net], 몸무게는 하루 [kgPerDay]씩 변한다 */
    private fun daily(days: Int, net: Int, kgPerDay: Double, noise: (Int) -> Double = { 0.0 }) =
        (0..days).map { i ->
            DailyRecordModel(
                date = today.minusDays((days - i).toLong()).toString(),
                weight = (80 + kgPerDay * i + noise(i)).toFloat(),
                netCalories = net, bmr = 1700, finalized = true
            )
        }

    @Test
    fun `계산만큼 빠졌으면 맞는 것으로 본다`() {
        val r = EnergyGap.of(daily(28, -550, -550 / 7700.0), today)!!
        assertTrue(r.withinNoise)
        assertEquals(-2.0, r.predictedKg, 0.01)
        assertEquals(-2.0, r.actualKg, 0.01)
        assertEquals(28, r.days)
    }

    @Test
    fun `절반만 빠졌으면 하루 차이가 양수로 나온다`() {
        val r = EnergyGap.of(daily(28, -500, -250 / 7700.0), today)!!
        assertFalse(r.withinNoise)
        assertEquals(250, r.dailyGapKcal)
    }

    @Test
    fun `더 많이 빠졌으면 음수로 나온다`() {
        assertEquals(-300, EnergyGap.of(daily(28, -200, -500 / 7700.0), today)!!.dailyGapKcal)
    }

    @Test
    fun `몸무게가 크게 출렁이면 작은 차이를 단정하지 않는다`() {
        val r = EnergyGap.of(daily(14, -500, -350 / 7700.0) { if (it % 2 == 0) 1.0 else -1.0 }, today)!!
        assertTrue(r.withinNoise)
    }

    @Test
    fun `기간이 짧거나 잰 횟수가 적으면 견주지 않는다`() {
        assertNull(EnergyGap.of(daily(13, -500, -0.05), today))
        assertNotNull(EnergyGap.of(daily(14, -500, -0.05), today))
        val fourWeighIns = daily(28, -500, -0.05).mapIndexed { i, r -> if (i % 9 == 0) r else r.copy(weight = 0f) }
        assertNull(EnergyGap.of(fourWeighIns, today))
    }

    @Test
    fun `정산을 빠뜨린 날이 많으면 견주지 않는다`() {
        val half = daily(28, -500, -0.05).mapIndexed { i, r -> if (i % 2 == 0) r else r.copy(finalized = false) }
        assertNull(EnergyGap.of(half, today))
    }

    @Test
    fun `오래된 기록과 마지막으로 잰 날의 식사는 넣지 않는다`() {
        val old = daily(28, -550, -550 / 7700.0).map { it.copy(date = LocalDate.parse(it.date).minusDays(60).toString(), weight = 120f) }
        val lastDayFeast = daily(28, -550, -550 / 7700.0).let { it.dropLast(1) + it.last().copy(netCalories = 9000) }
        val r = EnergyGap.of(old + lastDayFeast, today)!!
        assertEquals(-2.0, r.predictedKg, 0.01)
        assertEquals(-2.0, r.actualKg, 0.01)
    }

    @Test
    fun `기록이 없거나 날짜가 깨져도 죽지 않는다`() {
        assertNull(EnergyGap.of(emptyList(), today))
        assertNull(EnergyGap.of(listOf(DailyRecordModel(date = "", weight = 70f)), today))
    }
}
