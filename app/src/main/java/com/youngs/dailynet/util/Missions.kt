package com.youngs.dailynet.util

import com.youngs.dailynet.data.model.DailyRecordModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * 미션 뱃지. 저장하지 않고 기록에서 매번 계산한다 ([computeMissionBoard]).
 *
 * 뱃지를 따로 저장하면 기록을 지우거나 고쳤을 때 뱃지와 기록이 어긋난다. 정산 기록이 유일한 근거라서
 * "언제 달성했는지"도 기록에서 역산한다 — 그래서 7일 연속 뱃지는 달성 구간(시작~끝)을 같이 들고 있어
 * 챌린지 인증 캡처에 바로 쓸 수 있다.
 *
 * @param target 달성 기준 수. 진행 표시 "5 / 7"의 분모
 */
enum class MissionId(val target: Int) {
    /** 첫 정산 */
    FIRST_RECORD(1),
    /** 3일 연속 정산 */
    STREAK_3(3),
    /** 7일 연속 정산 (7일 챌린지) */
    STREAK_7(7),
    /** 30일 연속 정산 */
    STREAK_30(30),
    /** 누적 정산 30일 */
    TOTAL_30(30),
    /** 누적 정산 100일 */
    TOTAL_100(100),
    /** 하루 목표(순칼로리 -500 이하) 달성 */
    GOAL_DAY(1),
    /** 하루 목표 달성 누적 7일 */
    GOAL_7(7),
    /** 운동한 날 누적 7일 */
    EXERCISE_7(7),
    /** 7일 연속 운동 (정산에 운동이 적힌 날이 7일 이어짐) */
    EXERCISE_STREAK_7(7),
    /** 30일 연속 운동 */
    EXERCISE_STREAK_30(30),
    /** 일주일 내내 적자 — 월~일 7일 모두 정산하고 매일 순칼로리가 0 이하 */
    DEFICIT_WEEK(7),
    /** 완벽한 한 주 — 월~일 7일 모두 정산하고 주간 순칼로리 합이 목표(-500×7) 이하 */
    PERFECT_WEEK(7)
}

/**
 * 미션 하나의 진행 상태.
 *
 * @param current 진행 값. 달성했으면 target 과 같다
 * @param achievedDate 처음 달성한 날(yyyy-MM-dd). null 이면 미달성
 * @param rangeStart 연속·주간 미션의 달성 구간 시작일. 단일 날짜 미션은 null
 */
data class MissionProgress(
    val id: MissionId,
    val current: Int,
    val achievedDate: String? = null,
    val rangeStart: String? = null
) {
    val target: Int get() = id.target
    val achieved: Boolean get() = achievedDate != null
}

/**
 * 뱃지 화면 전체가 보는 값.
 *
 * @param currentStreak 지금 이어지고 있는 연속 정산 일수. 오늘을 아직 안 했으면 어제까지가 살아 있는 연속이다.
 *   어제도 안 했으면 0
 * @param streakStart 현재 연속의 첫날. 연속이 0이면 null
 * @param streakEnd 현재 연속의 마지막 날(오늘 또는 어제)
 * @param bestStreak 역대 최장 연속
 * @param settledDays 정산한 날 수(누적)
 * @param todaySettled 오늘 정산을 마쳤는지. 안 했으면 "오늘 정산하면 N일" 안내에 쓴다
 */
data class MissionBoard(
    val missions: List<MissionProgress>,
    val currentStreak: Int,
    val streakStart: String?,
    val streakEnd: String?,
    val bestStreak: Int,
    val settledDays: Int,
    val todaySettled: Boolean
) {
    val achievedCount: Int get() = missions.count { it.achieved }
    val total: Int get() = missions.size

    fun of(id: MissionId): MissionProgress = missions.first { it.id == id }

    companion object {
        val EMPTY = MissionBoard(
            missions = MissionId.entries.map { MissionProgress(it, 0) },
            currentStreak = 0, streakStart = null, streakEnd = null,
            bestStreak = 0, settledDays = 0, todaySettled = false
        )
    }
}

/** 정산을 마친 기록인지. 옛 기록은 finalized 없이 결과 글만 있는 것이 있어 둘 중 하나면 정산으로 본다 */
fun DailyRecordModel.isSettled(): Boolean = finalized || analysisResult.isNotBlank()

private fun parseDate(iso: String): LocalDate? = runCatching { LocalDate.parse(iso) }.getOrNull()

/**
 * 지금 살아 있는 연속 정산 일수. 뱃지 화면의 [MissionBoard.currentStreak]와 같은 값이다.
 * 위젯은 기록 전체를 읽지 않고 정산한 날짜만으로 센다.
 */
fun currentStreak(settledDates: Collection<String>, today: String): Int {
    val todayDate = parseDate(today) ?: return 0
    val days = settledDates.mapNotNullTo(HashSet(), ::parseDate)
    // 오늘을 아직 안 했으면 어제까지가 살아 있는 연속이다
    var day = if (todayDate in days) todayDate else todayDate.minusDays(1)
    var count = 0
    while (day in days) {
        count++
        day = day.minusDays(1)
    }
    return count
}

/** 그 날이 속한 주의 월요일 */
private fun mondayOf(d: LocalDate): LocalDate = d.with(DayOfWeek.MONDAY)

/**
 * 기록 전체에서 미션 판정.
 *
 * @param records 순서 무관. 날짜 형식이 틀린 것은 건너뛴다
 * @param today 오늘(yyyy-MM-dd). 미래 날짜의 기록은 세지 않는다
 * @param goalKcal 하루 목표 순칼로리의 크기(기본 500). net ≤ -goalKcal 이면 달성
 */
fun computeMissionBoard(
    records: List<DailyRecordModel>,
    today: String,
    goalKcal: Int = 500
): MissionBoard {
    val todayDate = parseDate(today) ?: return MissionBoard.EMPTY

    // 정산한 날만, 날짜 오름차순, 같은 날 중복 제거(Room 은 날짜가 PK 라 없지만 방어)
    val settled = records
        .filter { it.isSettled() }
        .mapNotNull { r -> parseDate(r.date)?.takeIf { !it.isAfter(todayDate) }?.let { it to r } }
        .sortedBy { it.first }
        .distinctBy { it.first }
    val dates = settled.map { it.first }
    val byDate = settled.toMap()

    /** 오름차순 날짜 목록을 연속 구간(시작, 끝)들로 묶는다 */
    fun runsOf(sorted: List<LocalDate>): List<Pair<LocalDate, LocalDate>> {
        val runs = mutableListOf<Pair<LocalDate, LocalDate>>()
        var runStart: LocalDate? = null
        var prev: LocalDate? = null
        for (d in sorted) {
            if (prev == null || ChronoUnit.DAYS.between(prev, d) != 1L) {
                runStart?.let { runs += it to prev!! }
                runStart = d
            }
            prev = d
        }
        runStart?.let { runs += it to prev!! }
        return runs
    }
    fun lengthOf(run: Pair<LocalDate, LocalDate>): Int = ChronoUnit.DAYS.between(run.first, run.second).toInt() + 1
    /** 현재 살아 있는 연속: 오늘로 끝나거나, 오늘을 아직 안 했으면 어제로 끝나는 구간 */
    fun liveRun(runs: List<Pair<LocalDate, LocalDate>>) = runs.lastOrNull { (_, end) ->
        end == todayDate || end == todayDate.minusDays(1)
    }

    val runs = runsOf(dates)
    val todaySettled = dates.lastOrNull() == todayDate
    val currentRun = liveRun(runs)
    val currentStreak = currentRun?.let(::lengthOf) ?: 0
    val bestStreak = runs.maxOfOrNull(::lengthOf) ?: 0

    /** 연속 N일을 처음 채운 날과 그 구간 시작일. 미달성이면 지금 살아 있는 연속 길이가 진행 값 */
    fun streakMission(id: MissionId, runs: List<Pair<LocalDate, LocalDate>>): MissionProgress {
        val n = id.target
        for (run in runs) {
            if (lengthOf(run) >= n) {
                val reached = run.first.plusDays((n - 1).toLong())
                return MissionProgress(id, n, reached.toString(), run.first.toString())
            }
        }
        val live = liveRun(runs)?.let(::lengthOf) ?: 0
        return MissionProgress(id, live.coerceAtMost(n))
    }

    /** 조건을 만족한 날이 N번째가 되는 날 */
    fun countMission(id: MissionId, matches: List<LocalDate>): MissionProgress {
        val n = id.target
        return if (matches.size >= n) MissionProgress(id, n, matches[n - 1].toString())
        else MissionProgress(id, matches.size)
    }

    val goalDays = dates.filter { byDate.getValue(it).netCalories <= -goalKcal }
    val exerciseDays = dates.filter { byDate.getValue(it).hasExercise }
    val exerciseRuns = runsOf(exerciseDays)

    // ── 완벽한 한 주: 월~일 7일 전부 정산 + 주간 합계 ≤ -goal×7 ──
    val weeks = dates.groupBy { mondayOf(it) }
    val perfectWeek = weeks.entries
        .sortedBy { it.key }
        .firstOrNull { (_, days) ->
            days.size == 7 && days.sumOf { byDate.getValue(it).netCalories } <= -goalKcal * 7
        }
    val thisWeekDays = weeks[mondayOf(todayDate)]?.size ?: 0

    // ── 일주일 내내 적자: 월~일 7일 전부 정산 + 매일 net ≤ 0 (0은 적자 쪽, 앱 전체 규칙) ──
    val deficitWeek = weeks.entries
        .sortedBy { it.key }
        .firstOrNull { (_, days) -> days.size == 7 && days.all { byDate.getValue(it).netCalories <= 0 } }
    val thisWeekDeficitDays = weeks[mondayOf(todayDate)]?.count { byDate.getValue(it).netCalories <= 0 } ?: 0
    val deficitWeekProgress = deficitWeek?.let { (monday, _) ->
        MissionProgress(MissionId.DEFICIT_WEEK, 7, monday.plusDays(6).toString(), monday.toString())
    } ?: MissionProgress(MissionId.DEFICIT_WEEK, thisWeekDeficitDays)
    val perfectWeekProgress = perfectWeek?.let { (monday, _) ->
        MissionProgress(MissionId.PERFECT_WEEK, 7, monday.plusDays(6).toString(), monday.toString())
    } ?: MissionProgress(MissionId.PERFECT_WEEK, thisWeekDays)

    val missions = MissionId.entries.map { id ->
        when (id) {
            MissionId.FIRST_RECORD -> countMission(id, dates)
            MissionId.STREAK_3, MissionId.STREAK_7, MissionId.STREAK_30 -> streakMission(id, runs)
            MissionId.TOTAL_30, MissionId.TOTAL_100 -> countMission(id, dates)
            MissionId.GOAL_DAY, MissionId.GOAL_7 -> countMission(id, goalDays)
            MissionId.EXERCISE_7 -> countMission(id, exerciseDays)
            MissionId.EXERCISE_STREAK_7, MissionId.EXERCISE_STREAK_30 -> streakMission(id, exerciseRuns)
            MissionId.DEFICIT_WEEK -> deficitWeekProgress
            MissionId.PERFECT_WEEK -> perfectWeekProgress
        }
    }

    return MissionBoard(
        missions = missions,
        currentStreak = currentStreak,
        streakStart = currentRun?.first?.toString(),
        streakEnd = currentRun?.second?.toString(),
        bestStreak = bestStreak,
        settledDays = dates.size,
        todaySettled = todaySettled
    )
}
