package com.youngs.dailynet

import com.youngs.dailynet.data.local.entity.GoalEntity
import com.youngs.dailynet.util.FavoriteRank
import com.youngs.dailynet.util.goalsDueAt
import com.youngs.dailynet.util.nextGoalReminder
import com.youngs.dailynet.util.reminderToSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class GoalResultTest {
    private val day = "2026-12-26"
    private val goal = GoalEntity(id = "a", text = "킥복싱 60분", date = day)

    @Test
    fun `달성과 실패는 한쪽만 남는다`() {
        val failed = goal.withDone(day, true).withFailed(day, true)
        assertTrue(failed.isFailed(day))
        assertFalse(failed.isDone(day))
        val done = failed.withDone(day, true)
        assertTrue(done.isDone(day))
        assertFalse(done.isFailed(day))
        assertFalse(failed.withFailed(day, false).isSettled(day))
    }

    @Test
    fun `실패를 누른 날은 알리지 않는다`() {
        val at = LocalDateTime.parse("${day}T08:00")
        assertEquals(1, goalsDueAt(listOf(goal), at).size)
        assertTrue(goalsDueAt(listOf(goal.withFailed(day, true)), at).isEmpty())
    }

    @Test
    fun `알림을 끈 목표는 건너뛰고 켠 목표만 알린다`() {
        val at = LocalDateTime.parse("${day}T08:00")
        val quiet = goal.copy(id = "q", remind = false)
        assertNull(nextGoalReminder(listOf(quiet), at.minusHours(1)))
        assertEquals(at, nextGoalReminder(listOf(quiet, goal), at.minusHours(1)))
        assertEquals(listOf("a"), goalsDueAt(listOf(quiet, goal), at).map { it.id })
        // 걸어 둔 알람이 있어도 그 목표의 알림을 끄면 지운다
        assertNull(reminderToSchedule(listOf(quiet), at.plusMinutes(2), at, null))
    }

    @Test
    fun `끼니를 고른 식단만 칸이 정해진다`() {
        assertEquals("exercise", goal.inputField)
        val meal = goal.copy(kind = GoalEntity.KIND_MEAL)
        assertNull(meal.inputField)
        assertEquals("lunch", meal.copy(meal = "lunch").inputField)
    }

    @Test
    fun `저장했다 읽어도 같고 옛 문서는 빈 값이다`() {
        val full = goal.copy(kind = GoalEntity.KIND_MEAL, meal = "dinner").withFailed(day, true)
        assertEquals(full, GoalEntity.fromMap(full.toMap()))
        val old = GoalEntity.fromMap(goal.toMap() - "meal" - "failedDates" - "remind")!!
        assertEquals("", old.meal + old.failedDates)
        assertTrue(old.remind)
        assertFalse(GoalEntity.fromMap(goal.copy(remind = false).toMap())!!.remind)
    }

    @Test
    fun `풀면 넣은 항목만 빠지고 고친 글은 남는다`() {
        val items = FavoriteRank.splitItems("스쿼트, 런지")
        val filled = FavoriteRank.appendAll("걷기 30분", items)
        assertEquals("걷기 30분, 스쿼트, 런지", filled)
        assertEquals("걷기 30분", FavoriteRank.removeAll(filled, items))
        assertEquals("스쿼트 50개", FavoriteRank.removeAll("스쿼트 50개, 런지", items))
        assertEquals("걷기,  달리기", FavoriteRank.removeAll("걷기,  달리기", items))
    }
}
