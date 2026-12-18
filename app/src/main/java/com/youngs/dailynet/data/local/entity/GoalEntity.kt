package com.youngs.dailynet.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * 날짜별 목표 하나. "12/20 킥복싱 60분"이나 "매주 화·목 운동" 같은 것.
 *
 * Firestore `users/{uid}/goals/{id}`가 원본이고 Room `goals`는 캐시다 (GoalRepository).
 * 달성 여부는 사용자가 직접 누른다. 목표가 자유로운 글이라 기록을 보고 판정하면 틀리기 쉽다.
 */
@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    /** [KIND_EXERCISE] 또는 [KIND_MEAL] */
    val kind: String = KIND_EXERCISE,
    val text: String = "",
    /** yyyy-MM-dd. 하루짜리면 그 날, 요일 반복이면 시작일 */
    val date: String = "",
    /** 반복 요일. 월=1 … 일=7을 쉼표로. 비었으면 하루짜리 */
    val weekdays: String = "",
    /** 알림 시각. 자정부터 센 분 (8시 = 480) */
    val remindMinutes: Int = DEFAULT_REMIND_MINUTES,
    /** 달성한 날짜들(yyyy-MM-dd), 쉼표로. 반복 목표는 날마다 따로 누른다 */
    val doneDates: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val isRepeat: Boolean get() = weekdays.isNotBlank()

    val weekdaySet: Set<Int>
        get() = weekdays.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSet()

    private val doneSet: Set<String>
        get() = doneDates.split(',').filter { it.isNotBlank() }.toSet()

    fun isDone(day: String): Boolean = day in doneSet

    fun withDone(day: String, done: Boolean): GoalEntity {
        val next = if (done) doneSet + day else doneSet - day
        return copy(doneDates = next.sorted().joinToString(","))
    }

    /** 이 날이 목표가 걸린 날인지 */
    fun occursOn(day: LocalDate): Boolean {
        val start = runCatching { LocalDate.parse(date) }.getOrNull() ?: return false
        return if (isRepeat) !day.isBefore(start) && day.dayOfWeek.value in weekdaySet
        else day == start
    }

    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "kind" to kind,
        "text" to text,
        "date" to date,
        "weekdays" to weekdays,
        "remindMinutes" to remindMinutes,
        "doneDates" to doneDates,
        "createdAt" to createdAt
    )

    companion object {
        const val KIND_EXERCISE = "exercise"
        const val KIND_MEAL = "meal"
        const val DEFAULT_REMIND_MINUTES = 8 * 60

        /** 목표 글의 길이 상한. 추천받은 운동 여러 개가 한 목표에 들어간다 */
        const val MAX_TEXT = 200

        /** Firestore 문서 → 엔티티. id·글·날짜가 없으면 null */
        fun fromMap(raw: Map<String, Any?>?): GoalEntity? {
            val map = raw ?: return null
            val id = (map["id"] as? String).orEmpty()
            val text = (map["text"] as? String).orEmpty()
            val date = (map["date"] as? String).orEmpty()
            if (id.isBlank() || text.isBlank() || date.isBlank()) return null
            return GoalEntity(
                id = id,
                kind = (map["kind"] as? String).takeIf { it == KIND_MEAL } ?: KIND_EXERCISE,
                text = text,
                date = date,
                weekdays = (map["weekdays"] as? String).orEmpty(),
                remindMinutes = ((map["remindMinutes"] as? Number)?.toInt() ?: DEFAULT_REMIND_MINUTES)
                    .coerceIn(0, 24 * 60 - 1),
                doneDates = (map["doneDates"] as? String).orEmpty(),
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
        }
    }
}
