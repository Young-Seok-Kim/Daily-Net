package com.youngs.dailynet

import com.youngs.dailynet.ui.view.ThousandsTransformation
import androidx.compose.ui.text.AnnotatedString
import com.youngs.dailynet.data.model.DailyRecordModel
import com.youngs.dailynet.ui.view.NetScaleStory
import com.youngs.dailynet.ui.view.ScaleKind
import com.youngs.dailynet.ui.view.calendarWeeks
import com.youngs.dailynet.ui.view.ledgerScale
import com.youngs.dailynet.ui.view.scaleItemsOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RedesignTest {

    private fun month(yearMonth: String, last: Int) = (1..last).map { "%s-%02d".format(yearMonth, it) }

    @Test
    fun `달력은 월요일에 시작하고 한 줄이 늘 일곱 칸이다`() {
        val weeks = calendarWeeks(month("2026-07", 31)) // 7월 1일은 수요일
        assertEquals(5, weeks.size)
        assertTrue(weeks.all { it.size == 7 })
        assertNull(weeks[0][1])
        assertEquals("2026-07-01", weeks[0][2])
        assertEquals("2026-07-06", weeks[1][0])
        assertEquals("2026-07-31", weeks[4][4])
        assertNull(weeks[4][5])
    }

    @Test
    fun `월요일에 시작하는 달은 앞 빈칸이 없고 날짜를 빠뜨리지 않는다`() {
        val days = month("2027-02", 28) // 2월 1일은 월요일
        val weeks = calendarWeeks(days)
        assertEquals("2027-02-01", weeks[0][0])
        assertEquals(days, weeks.flatten().filterNotNull())
        assertEquals(emptyList<List<String?>>(), calendarWeeks(emptyList()))
    }

    @Test
    fun `막대 배율은 이상치에 끌려가지 않고 하루 목표보다 작아지지 않는다`() {
        assertEquals(500, ledgerScale(emptyList()))
        assertEquals(500, ledgerScale(List(10) { DailyRecordModel(netCalories = -100) }))
        val rows = List(19) { DailyRecordModel(netCalories = -800) } + DailyRecordModel(netCalories = 9000)
        assertEquals(800, ledgerScale(rows))
    }

    @Test
    fun `항목이 없는 예전 기록은 집계값으로 저울에 올린다`() {
        val record = DailyRecordModel(
            breakfastKcal = 320, lunchKcal = 660, dinnerKcal = 560, bmr = 1513, exerciseKcal = 360, netCalories = -333
        )
        val items = scaleItemsOf(record)
        assertEquals(
            listOf(ScaleKind.BREAKFAST, ScaleKind.LUNCH, ScaleKind.DINNER, ScaleKind.BMR, ScaleKind.WORKOUT),
            items.map { it.kind }
        )
        assertEquals(-333, NetScaleStory(items).end().net)
        // b24 이전 기록은 집계값도 없다
        assertTrue(scaleItemsOf(DailyRecordModel(netCalories = -333)).isEmpty())
    }

    /** 커서 자리가 글자 밖으로 나가면 입력하는 순간 앱이 죽는다 */
    @Test
    fun `걸음 수에 쉼표를 찍어도 커서 자리가 맞는다`() {
        for (digits in listOf("", "7", "841", "8412", "18412", "1234567")) {
            val shown = ThousandsTransformation.filter(AnnotatedString(digits))
            assertEquals(if (digits.isEmpty()) "" else "%,d".format(digits.toInt()), shown.text.text)
            var last = 0
            for (i in 0..digits.length) {
                val at = shown.offsetMapping.originalToTransformed(i)
                assertTrue(at in last..shown.text.length)
                assertEquals(i, shown.offsetMapping.transformedToOriginal(at))
                last = at
            }
            assertEquals(shown.text.length, shown.offsetMapping.originalToTransformed(digits.length))
        }
    }
}
