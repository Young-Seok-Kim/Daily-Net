package com.youngs.dailynet.util

/**
 * AI가 추천한 운동 구성. [reason]은 고른 이유 한 문장, [items]는 "벤치프레스 10회 4세트" 꼴의 운동들.
 */
data class ExerciseSuggestion(val reason: String, val items: List<String>)

/** 한 번에 보여줄 운동 수의 상한. 모델이 길게 늘어놓아도 화면이 넘치지 않게 */
private const val MAX_ITEMS = 8

/** 종목 칸의 길이 상한. 질문 전체가 서버 상한(500자)을 넘지 않게 한다 */
const val EXERCISE_SUGGEST_SPORT_MAX = 40

/** 요구사항 칸의 길이 상한. 이유는 [EXERCISE_SUGGEST_SPORT_MAX]와 같다 */
const val EXERCISE_SUGGEST_REQUEST_MAX = 100

private val BULLET = Regex("""^\s*(?:[-•*·]|\d+[.)])\s+""")

/**
 * 서버(askAiCoach)의 글 답변을 운동 목록으로 가른다. "- "로 시작하는 줄이 운동, 나머지가 이유다.
 * 운동 칸은 쉼표로 항목을 나누므로 항목 안의 쉼표는 공백으로 바꾼다. 테스트: ExerciseSuggestTest
 */
fun parseExerciseSuggestion(answer: String): ExerciseSuggestion {
    val (bullets, rest) = answer.lines().filter { it.isNotBlank() }.partition { BULLET.containsMatchIn(it) }
    return ExerciseSuggestion(
        reason = rest.joinToString(" ") { it.trim() },
        items = bullets
            .map { it.replace(BULLET, "").replace(Regex("""\s*[,，]\s*"""), " ").trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_ITEMS)
    )
}

/**
 * 운동 칸에 이미 한 운동이 적혀 있는지. "복싱 60분"처럼 양이 있으면 한 것으로 보고 추가 운동을,
 * "헬스"처럼 이름만 있으면 무엇을 할지 묻는 것으로 보고 그 종목의 구성을 추천한다.
 */
fun hasFinishedExercise(exercise: String): Boolean = exercise.any { it.isDigit() }

/**
 * 운동 추천 시트를 처음 열 때 종목 칸에 채울 값. 이미 한 운동이 적혀 있으면(양이 있으면) 종목을 비우고
 * 추가 운동을 묻는다. [hasFinishedExercise]와 짝을 이룬다.
 */
fun initialSuggestSport(exercise: String): String =
    if (hasFinishedExercise(exercise)) "" else exercise.trim().take(EXERCISE_SUGGEST_SPORT_MAX)
