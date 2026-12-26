package com.youngs.dailynet

import com.youngs.dailynet.data.model.DailyRecordModel
import com.youngs.dailynet.util.MissionId
import com.youngs.dailynet.util.computeMissionBoard
import com.youngs.dailynet.util.currentStreak
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 미션 뱃지 판정. 저장 없이 기록에서 역산하므로 확인할 것은
 *  - 연속은 "오늘" 또는 "어제"로 끝나는 구간만 살아 있다
 *  - N일 연속 뱃지는 처음 N일을 채운 날이 달성일이고 구간 시작일을 같이 든다 (7일 챌린지 인증)
 *  - 정산 안 한 날(초안)·미래 날짜는 세지 않는다
 *  - 완벽한 한 주는 월~일 전부 + 주간 합계 조건을 둘 다 봐야 한다
 */
class MissionsTest {

    private fun rec(date: String, net: Int = -600, exercise: Boolean = false, finalized: Boolean = true) =
        DailyRecordModel(date = date, netCalories = net, hasExercise = exercise, finalized = finalized)

    /** start 부터 days 일 연속 */
    private fun run(start: String, days: Int, net: Int = -600, exercise: Boolean = false): List<DailyRecordModel> {
        val s = java.time.LocalDate.parse(start)
        return (0 until days).map { rec(s.plusDays(it.toLong()).toString(), net, exercise) }
    }

    @Test
    fun `위젯의 연속 일수는 뱃지 화면과 같다`() {
        val today = "2026-12-01"
        val cases = listOf(
            0 to emptyList(),
            7 to run("2026-11-25", 7),                          // 오늘까지
            5 to run("2026-11-26", 5),                          // 어제까지
            0 to run("2026-11-20", 10),                         // 그저께 끊김
            2 to run("2026-11-20", 5) + run("2026-11-30", 2),   // 끊겼다가 다시
            3 to run("2026-11-29", 5)                           // 미래 날짜는 세지 않는다
        )
        for ((expected, records) in cases) {
            assertEquals(expected, currentStreak(records.map { it.date }, today))
            assertEquals(expected, computeMissionBoard(records, today).currentStreak)
        }
        assertEquals(1, currentStreak(listOf("깨진 날짜", today), today))
    }

    @Test
    fun `기록이 없으면 전부 미달성이고 연속 0`() {
        val b = computeMissionBoard(emptyList(), "2026-12-01")
        assertEquals(0, b.achievedCount)
        assertEquals(0, b.currentStreak)
        assertNull(b.streakStart)
        assertFalse(b.todaySettled)
    }

    @Test
    fun `오늘로 끝나는 7일 연속이면 7일 뱃지와 구간을 든다`() {
        val b = computeMissionBoard(run("2026-11-25", 7), "2026-12-01")
        assertEquals(7, b.currentStreak)
        assertEquals("2026-11-25", b.streakStart)
        assertEquals("2026-12-01", b.streakEnd)
        assertTrue(b.todaySettled)
        val m = b.of(MissionId.STREAK_7)
        assertTrue(m.achieved)
        assertEquals("2026-12-01", m.achievedDate)
        assertEquals("2026-11-25", m.rangeStart)
        // 3일 뱃지는 셋째 날에 이미 달성
        assertEquals("2026-11-27", b.of(MissionId.STREAK_3).achievedDate)
        assertEquals(7, b.of(MissionId.STREAK_30).current)
        assertFalse(b.of(MissionId.STREAK_30).achieved)
    }

    @Test
    fun `오늘을 아직 안 했으면 어제까지 연속이 살아 있다`() {
        val b = computeMissionBoard(run("2026-11-26", 5), "2026-12-01") // 11-26 ~ 11-30
        assertEquals(5, b.currentStreak)
        assertFalse(b.todaySettled)
        assertEquals("2026-11-30", b.streakEnd)
    }

    @Test
    fun `이틀 비면 연속이 끊기고 최장은 남는다`() {
        val b = computeMissionBoard(run("2026-11-10", 10), "2026-12-01")
        assertEquals(0, b.currentStreak)
        assertEquals(10, b.bestStreak)
        // 끊겼어도 예전에 채운 7일 뱃지는 그대로
        assertEquals("2026-11-16", b.of(MissionId.STREAK_7).achievedDate)
        assertEquals("2026-11-10", b.of(MissionId.STREAK_7).rangeStart)
    }

    @Test
    fun `초안과 미래 날짜는 세지 않는다`() {
        val records = run("2026-11-28", 3) +
            rec("2026-12-01", finalized = false) +
            rec("2026-12-05")
        val b = computeMissionBoard(records, "2026-12-01")
        assertEquals(3, b.settledDays)
        assertEquals(3, b.currentStreak)
        assertFalse(b.todaySettled)
    }

    @Test
    fun `옛 기록은 finalized 없이 결과 글만 있어도 정산으로 본다`() {
        val r = DailyRecordModel(date = "2026-12-01", analysisResult = "총평", finalized = false)
        val b = computeMissionBoard(listOf(r), "2026-12-01")
        assertTrue(b.of(MissionId.FIRST_RECORD).achieved)
        assertEquals("2026-12-01", b.of(MissionId.FIRST_RECORD).achievedDate)
    }

    @Test
    fun `누적 뱃지는 N번째 정산 날이 달성일이다`() {
        val b = computeMissionBoard(run("2026-10-01", 40), "2026-12-01")
        assertEquals("2026-10-30", b.of(MissionId.TOTAL_30).achievedDate)
        assertEquals(40, b.of(MissionId.TOTAL_100).current)
        assertTrue(b.of(MissionId.STREAK_30).achieved)
    }

    @Test
    fun `목표 달성은 순칼로리가 -500 이하인 날만 센다`() {
        val records = listOf(
            rec("2026-11-25", net = -499),
            rec("2026-11-26", net = -500),
            rec("2026-11-27", net = 100)
        )
        val b = computeMissionBoard(records, "2026-12-01")
        assertEquals("2026-11-26", b.of(MissionId.GOAL_DAY).achievedDate)
        assertEquals(1, b.of(MissionId.GOAL_7).current)
    }

    @Test
    fun `운동 7일은 운동한 정산 날만 센다`() {
        val records = run("2026-11-20", 6, exercise = true) + run("2026-11-26", 3, exercise = false)
        val b = computeMissionBoard(records, "2026-12-01")
        assertEquals(6, b.of(MissionId.EXERCISE_7).current)
        assertFalse(b.of(MissionId.EXERCISE_7).achieved)
    }

    @Test
    fun `운동 연속은 운동한 날만 이어 세고 쉰 날에 끊긴다`() {
        // 11-20~26 7일 운동, 27 쉼, 28~12-01 운동
        val records = run("2026-11-20", 7, exercise = true) + rec("2026-11-27", exercise = false) +
            run("2026-11-28", 4, exercise = true)
        val b = computeMissionBoard(records, "2026-12-01")
        val m = b.of(MissionId.EXERCISE_STREAK_7)
        assertTrue(m.achieved)
        assertEquals("2026-11-26", m.achievedDate)
        assertEquals("2026-11-20", m.rangeStart)
        // 30일 연속은 지금 살아 있는 운동 연속(4일)이 진행 값
        val m30 = b.of(MissionId.EXERCISE_STREAK_30)
        assertFalse(m30.achieved)
        assertEquals(4, m30.current)
        // 정산 연속 자체는 끊기지 않았다
        assertEquals(12, b.currentStreak)
    }

    @Test
    fun `완벽한 한 주는 월~일 전부 정산하고 합계가 -3500 이하여야 한다`() {
        // 2026-11-23(월) ~ 11-29(일), 하루 -500 → 합 -3500
        val b = computeMissionBoard(run("2026-11-23", 7, net = -500), "2026-12-01")
        val m = b.of(MissionId.PERFECT_WEEK)
        assertTrue(m.achieved)
        assertEquals("2026-11-29", m.achievedDate)
        assertEquals("2026-11-23", m.rangeStart)

        // 하루 모자라면 미달성, 이번 주 진행 일수만 보인다
        val short = computeMissionBoard(run("2026-11-24", 6, net = -600) + rec("2026-12-01"), "2026-12-01")
        assertFalse(short.of(MissionId.PERFECT_WEEK).achieved)
        assertEquals(1, short.of(MissionId.PERFECT_WEEK).current)

        // 7일 다 했는데 합계가 모자라면 미달성
        val weak = computeMissionBoard(run("2026-11-23", 7, net = -400), "2026-12-01")
        assertFalse(weak.of(MissionId.PERFECT_WEEK).achieved)
    }

    @Test
    fun `일주일 내내 적자는 7일 전부 정산하고 매일 0 이하여야 한다`() {
        // 2026-11-23(월)~29(일) 매일 -100 → 달성 (합계는 -700이라 완벽한 한 주는 아님)
        val b = computeMissionBoard(run("2026-11-23", 7, net = -100), "2026-12-01")
        val m = b.of(MissionId.DEFICIT_WEEK)
        assertTrue(m.achieved)
        assertEquals("2026-11-29", m.achievedDate)
        assertEquals("2026-11-23", m.rangeStart)
        assertFalse(b.of(MissionId.PERFECT_WEEK).achieved)

        // 하루라도 양수면 미달성. 0은 적자로 친다
        val mixed = run("2026-11-23", 6, net = 0) + rec("2026-11-29", net = 1)
        assertFalse(computeMissionBoard(mixed, "2026-12-01").of(MissionId.DEFICIT_WEEK).achieved)

        // 이번 주 진행은 적자였던 날 수
        val now = computeMissionBoard(run("2026-11-30", 2, net = -50), "2026-12-01")
        assertEquals(2, now.of(MissionId.DEFICIT_WEEK).current)
    }

    @Test
    fun `오늘 날짜가 틀리면 빈 보드`() {
        val b = computeMissionBoard(run("2026-11-25", 7), "nope")
        assertEquals(0, b.achievedCount)
    }
}
