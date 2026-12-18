package com.youngs.dailynet

import com.youngs.dailynet.data.local.entity.GoalEntity
import com.youngs.dailynet.util.goalsDueAt
import com.youngs.dailynet.util.nextGoalDate
import com.youngs.dailynet.util.nextGoalReminder
import com.youngs.dailynet.util.reminderToSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class GoalScheduleTest {
    // 2026-12-18은 금요일
    private val once = GoalEntity(id = "a", text = "킥복싱 60분", date = "2026-12-20")
    private val tueThu = GoalEntity(id = "b", text = "운동", date = "2026-12-18", weekdays = "2,4")

    private fun at(s: String) = LocalDateTime.parse(s)

    @Test
    fun onceOccursOnlyOnItsDate() {
        assertTrue(once.occursOn(LocalDate.parse("2026-12-20")))
        assertFalse(once.occursOn(LocalDate.parse("2026-12-27")))
        assertNull(nextGoalDate(once, LocalDate.parse("2026-12-21")))
    }

    @Test
    fun repeatStartsAtStartDate() {
        assertFalse(tueThu.occursOn(LocalDate.parse("2026-12-17")))
        assertTrue(tueThu.occursOn(LocalDate.parse("2026-12-22")))
        assertEquals(LocalDate.parse("2026-12-22"), nextGoalDate(tueThu, LocalDate.parse("2026-12-18")))
    }

    @Test
    fun picksNearestReminder() {
        assertEquals(at("2026-12-20T08:00"), nextGoalReminder(listOf(tueThu, once), at("2026-12-18T12:00")))
        assertEquals(at("2026-12-22T08:00"), nextGoalReminder(listOf(tueThu, once), at("2026-12-20T08:00")))
        assertNull(nextGoalReminder(listOf(once), at("2026-12-20T08:00")))
        assertNull(nextGoalReminder(emptyList(), at("2026-12-20T08:00")))
    }

    @Test
    fun skipsDaysAlreadyDone() {
        val done = tueThu.withDone("2026-12-22", true)
        assertEquals(at("2026-12-24T08:00"), nextGoalReminder(listOf(done), at("2026-12-18T12:00")))
        assertTrue(goalsDueAt(listOf(done), at("2026-12-22T08:00")).isEmpty())
        assertEquals("", done.withDone("2026-12-22", false).doneDates)
    }

    @Test
    fun dueMatchesExactTime() {
        val evening = once.copy(id = "c", remindMinutes = 18 * 60 + 30)
        val all = listOf(once, evening)
        assertEquals(listOf("a"), goalsDueAt(all, at("2026-12-20T08:00")).map { it.id })
        assertEquals(listOf("c"), goalsDueAt(all, at("2026-12-20T18:30")).map { it.id })
        assertEquals(at("2026-12-20T18:30"), nextGoalReminder(all, at("2026-12-20T08:00")))
    }

    @Test
    fun mapRoundTrip() {
        val g = tueThu.withDone("2026-12-22", true).copy(kind = GoalEntity.KIND_MEAL, remindMinutes = 1020)
        assertEquals(g, GoalEntity.fromMap(g.toMap()))
        assertNull(GoalEntity.fromMap(mapOf("id" to "x")))
    }

    @Test
    fun editingGoalsDoesNotDropAlarmThatIsStillLate() {
        val due = once.copy(remindMinutes = 16 * 60 + 56)
        val t = at("2026-12-20T16:56")
        val now = at("2026-12-20T16:58:05")
        // 16:56 알람이 아직 안 울렸는데 목표 목록이 바뀐 경우
        assertEquals(t, reminderToSchedule(listOf(due), now, pending = t, handled = null))
        // 이미 알렸거나, 달성했거나, 시각을 바꿨으면 다시 걸지 않는다
        assertNull(reminderToSchedule(listOf(due), now, pending = t, handled = t))
        assertNull(reminderToSchedule(listOf(due.withDone("2026-12-20", true)), now, pending = t, handled = null))
        assertEquals(
            at("2026-12-20T17:30"),
            reminderToSchedule(listOf(due.copy(remindMinutes = 17 * 60 + 30)), now, pending = t, handled = null)
        )
    }

    @Test
    fun goalForThisMinuteRemindsOnceRightAway() {
        val due = once.copy(remindMinutes = 16 * 60 + 56)
        val t = at("2026-12-20T16:56")
        val now = at("2026-12-20T16:56:20")
        assertEquals(t, reminderToSchedule(listOf(due), now, pending = null, handled = null))
        assertNull(reminderToSchedule(listOf(due), now, pending = t, handled = t))
        // 이미 지난 시각으로 만든 목표는 알리지 않는다
        assertNull(reminderToSchedule(listOf(due), at("2026-12-20T17:30"), pending = null, handled = null))
    }
}
