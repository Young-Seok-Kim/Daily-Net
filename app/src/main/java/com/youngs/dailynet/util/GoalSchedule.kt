package com.youngs.dailynet.util

import com.youngs.dailynet.data.local.entity.GoalEntity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/*
 * 목표가 언제 걸리고 언제 알릴지 계산한다. 안드로이드에 기대지 않는 순수 함수다. 테스트: GoalScheduleTest
 */

/** [day]에 걸린 목표. 알림 시각 순 */
fun goalsOn(goals: List<GoalEntity>, day: LocalDate): List<GoalEntity> =
    goals.filter { it.occursOn(day) }.sortedBy { it.remindMinutes }

/** [from]부터(그 날 포함) 처음 걸리는 날. 지나간 하루짜리면 null */
fun nextGoalDate(goal: GoalEntity, from: LocalDate): LocalDate? {
    val start = runCatching { LocalDate.parse(goal.date) }.getOrNull() ?: return null
    if (!goal.isRepeat) return start.takeIf { !it.isBefore(from) }
    val first = maxOf(start, from)
    return (0L..6L).map { first.plusDays(it) }.firstOrNull { goal.occursOn(it) }
}

/** [day]의 알림 시각 */
fun remindAt(goal: GoalEntity, day: LocalDate): LocalDateTime =
    day.atStartOfDay().plusMinutes(goal.remindMinutes.toLong())

/** [after]보다 뒤에 오는 가장 빠른 알림 시각. 이미 달성·실패를 누른 날은 건너뛴다. 없으면 null */
fun nextGoalReminder(goals: List<GoalEntity>, after: LocalDateTime): LocalDateTime? =
    goals.filter { it.remind }.mapNotNull { goal ->
        var day = nextGoalDate(goal, after.toLocalDate())
        var found: LocalDateTime? = null
        // 반복 목표는 오늘 시각이 지났거나 미리 달성했으면 다음 번을 본다
        repeat(MAX_LOOKAHEAD) {
            val d = day ?: return@repeat
            if (found != null) return@repeat
            val at = remindAt(goal, d)
            if (at.isAfter(after) && !goal.isSettled(d.toString())) found = at
            else day = if (goal.isRepeat) nextGoalDate(goal, d.plusDays(1)) else null
        }
        found
    }.minOrNull()

/**
 * 목표가 바뀌었을 때 걸어야 할 알림 시각. 없으면 null.
 *
 * 알람은 정해진 시각보다 늦게 울릴 수 있다. 그 사이 목표를 고치면 시각만 보고 "지났다"며 아직 안 울린 알람을
 * 지워 버리므로(2026-12-18 실기기), 걸어 둔 [pending]이 오늘 것이고 아직 알릴 목표가 있으면 그대로 다시 건다.
 * 지금과 같은 분으로 저장한 목표도 바로 알린다.
 *
 * @param pending 마지막으로 걸어 둔 시각
 * @param handled 마지막으로 알린 시각. 같은 알림을 두 번 띄우지 않게 한다
 */
fun reminderToSchedule(
    goals: List<GoalEntity>,
    now: LocalDateTime,
    pending: LocalDateTime?,
    handled: LocalDateTime?
): LocalDateTime? {
    if (pending != null && pending != handled && !pending.isAfter(now) &&
        pending.toLocalDate() == now.toLocalDate() && goalsDueAt(goals, pending).isNotEmpty()
    ) return pending
    val thisMinute = now.truncatedTo(ChronoUnit.MINUTES).minusNanos(1)
    // 시계를 되돌린 경우 미래의 handled는 무시한다
    val after = handled?.takeIf { !it.isAfter(now) && it.isAfter(thisMinute) } ?: thisMinute
    return nextGoalReminder(goals, after)
}

/** 정확히 [at]에 알릴 목표들 */
fun goalsDueAt(goals: List<GoalEntity>, at: LocalDateTime): List<GoalEntity> {
    val day = at.toLocalDate()
    return goalsOn(goals, day).filter { it.remind && remindAt(it, day) == at && !it.isSettled(day.toString()) }
}

/** 다음 번을 찾을 때 건너뛰어 볼 횟수. 앞으로의 날을 이만큼 미리 달성해 두는 일은 없다 */
private const val MAX_LOOKAHEAD = 14
