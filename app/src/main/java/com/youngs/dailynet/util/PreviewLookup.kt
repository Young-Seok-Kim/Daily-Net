package com.youngs.dailynet.util

/** 미리보기에서 고를 수 있는 음식 하나와 그 열량 */
data class PreviewFood(val name: String, val kcal: Int)

/**
 * 미리보기에서 목록에 없는 운동·음식을 글로 적었을 때 AI에 묻는 말과 답을 읽는 규칙.
 *
 * AI에게는 판단(운동 강도, 음식 열량)만 받고 곱셈은 앱이 한다 (functions/exerciseCalc.js와 같은 역할 분담).
 * 그래서 한 번 물어본 뒤에는 시간을 밀어도 다시 묻지 않는다.
 *
 * 새 서버 함수 없이 AI 질문(askAiCoach)을 쓴다. 글로 답하는 함수라 숫자를 정해진 꼴로 적게 하고,
 * 그 꼴이 아니거나 상식 밖의 값이면 버린다. 틀린 숫자를 보여주느니 못 구했다고 하는 편이 낫다.
 * 테스트: NetScaleTest
 */
object PreviewLookup {

    /** 이름 칸의 길이 상한. 질문 전체가 서버 상한(500자)을 넘지 않게 한다 */
    const val MAX_NAME = 40

    private val METS = Regex("""METS\s*[=:]\s*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
    private val KCAL = Regex("""KCAL\s*[=:]\s*(\d[\d,]*)""", RegexOption.IGNORE_CASE)
    private val HOURS = Regex("""(\d+)\s*(?:시간|hours?|hrs?|h)(?![a-z])""", RegexOption.IGNORE_CASE)
    private val MINUTES = Regex("""(\d+)\s*(?:분|minutes?|mins?|min)(?![a-z])""", RegexOption.IGNORE_CASE)

    fun sportQuestion(name: String): String =
        "기록에 대한 질문이 아니라 계산에 쓸 값 하나가 필요합니다. 운동 \"${clean(name)}\"의 표준 신체활동 강도(METs)를 " +
            "정하세요. 강도를 뜻하는 말이 있으면 반영하세요. 설명 없이 METS=숫자 한 줄로만 답하세요. 예: METS=5.5. " +
            "운동이 아니면 METS=0"

    fun foodQuestion(name: String): String =
        "기록에 대한 질문이 아니라 계산에 쓸 값 하나가 필요합니다. 음식 \"${clean(name)}\"의 총열량(kcal)을 추정하세요. " +
            "양이 없으면 보통 1인분으로 보세요. 설명 없이 KCAL=숫자 한 줄로만 답하세요. 예: KCAL=450. " +
            "음식이 아니면 KCAL=0"

    /** 답에서 강도를 읽는다. 운동으로 볼 수 없는 값(1 미만, 20 초과)이면 null */
    fun parseMets(answer: String): Double? =
        METS.find(answer)?.groupValues?.get(1)?.toDoubleOrNull()?.takeIf { it in 1.0..20.0 }

    /** 답에서 열량을 읽는다. 0이거나 한 번에 먹을 양이 아니면(5,000 초과) null */
    fun parseKcal(answer: String): Int? =
        KCAL.find(answer)?.groupValues?.get(1)?.replace(",", "")?.toIntOrNull()?.takeIf { it in 1..5000 }

    /** "클라이밍 1시간 30분"에 적힌 시간(분). 없으면 0 */
    fun minutesOf(text: String): Int {
        val hours = HOURS.find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val minutes = MINUTES.find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        return hours * 60 + minutes
    }

    /** 띄어쓰기·대소문자가 달라도 같은 이름으로 본다 */
    fun sameName(a: String, b: String): Boolean = key(a) == key(b)

    private fun key(name: String) = name.filterNot { it.isWhitespace() }.lowercase()

    /** 따옴표·줄바꿈으로 질문의 틀이 깨지지 않게 한다 */
    private fun clean(name: String) = name.replace(Regex("""["\r\n]"""), " ").trim().take(MAX_NAME)
}
