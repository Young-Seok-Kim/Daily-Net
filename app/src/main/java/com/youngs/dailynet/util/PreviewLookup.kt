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

    /**
     * 적은 음식과 같은 것을 아는 음식에서 찾는다. 있으면 그때 값을 쓰고 AI를 부르지 않는다.
     *
     * "라면"과 "라면 한 그릇"은 같다. 양이 다르면("치킨"과 "치킨 반 마리") 열량이 달라지므로 같은 것으로
     * 치지 않고, [similarFoods]로 보여주고 사용자가 고르게 한다.
     */
    fun sameFood(items: List<PreviewFood>, typed: String): PreviewFood? {
        items.firstOrNull { key(it.name) == key(typed) }?.let { return it }
        val base = foodKey(typed)
        if (base.isEmpty()) return null
        val amount = amountOf(typed)
        return items.firstOrNull { foodKey(it.name) == base && (amountOf(it.name) ?: ONE) == (amount ?: ONE) }
    }

    /** 같지는 않지만 비슷한 음식. 양만 다른 것이 먼저, 이름에 적은 말이 든 것이 다음이다 */
    fun similarFoods(items: List<PreviewFood>, typed: String): List<PreviewFood> =
        similar(items, foodKey(typed)) { foodKey(it.name) }

    /** 같지는 않지만 비슷한 운동 ("복싱" → "킥복싱") */
    fun similarSports(items: List<NetPreview.Sport>, typed: String): List<NetPreview.Sport> =
        similar(items, sportKey(typed)) { sportKey(it.name) }

    private fun <T> similar(items: List<T>, wanted: String, keyOf: (T) -> String): List<T> {
        if (wanted.isEmpty()) return emptyList()
        return items.filter { wanted in keyOf(it) }.sortedByDescending { keyOf(it) == wanted }.take(MAX_SIMILAR)
    }

    private const val MAX_SIMILAR = 5

    /** 적은 운동과 같은 것. 시간은 따로 재므로 이름만 본다 ("자전거 타기" → "자전거") */
    fun sameSport(items: List<NetPreview.Sport>, typed: String): NetPreview.Sport? {
        val wanted = sportKey(typed)
        if (wanted.isEmpty()) return null
        return items.firstOrNull { key(it.name) == key(typed) } ?: items.firstOrNull { sportKey(it.name) == wanted }
    }

    private const val ONE = "1"

    private val NUMBERS = mapOf(
        "반" to "0.5", "한" to "1", "두" to "2", "세" to "3", "네" to "4", "다섯" to "5"
    )

    private val AMOUNT = Regex(
        """(\d+(?:[.,]\d+)?|(?<![가-힣])(?:반|한|두|세|네|다섯))\s*""" +
            """(인분|공기|그릇|개|마리|조각|잔|컵|캔|병|접시|줄|봉지|판|장|쪽|알|스쿱|kg|g|ml|l)(?![가-힣a-z])""",
        RegexOption.IGNORE_CASE
    )

    /** 적힌 양. "한 그릇"과 "1인분"은 똑같이 하나로 본다. 무게와 부피는 단위까지 같아야 한다 */
    private fun amountOf(name: String): String? {
        val (number, unit) = AMOUNT.find(name)?.destructured ?: return null
        val count = NUMBERS[number] ?: number.replace(',', '.')
        return if (unit[0] in 'a'..'z' || unit[0] in 'A'..'Z') count + unit.lowercase() else count
    }

    private fun foodKey(name: String) =
        key(name.replace(AMOUNT, " ")).replace("달걀", "계란").replace("돈가스", "돈까스").replace("라떼", "라테")

    private val SPORT_TAIL = Regex("(타기|하기|치기|뛰기|운동)$")

    private val SPORT_ALIASES = mapOf(
        "러닝" to "달리기", "런닝" to "달리기", "조깅" to "달리기", "사이클" to "자전거", "권투" to "복싱",
        "웨이트" to "헬스", "웨이트트레이닝" to "헬스"
    )

    private fun sportKey(name: String): String {
        val whole = key(NetPreview.sportName(name))
        val short = whole.replace(SPORT_TAIL, "").ifEmpty { whole }
        return SPORT_ALIASES[short] ?: short
    }

    /**
     * 적는 중인 글자가 든 것만 남긴다. 목록에 있는 것을 다시 AI에 묻지 않게 먼저 보여주려는 것이다.
     * 적은 게 없거나 맞는 게 없으면 null
     */
    fun <T> matching(items: List<T>, typed: String, name: (T) -> String): List<T>? {
        val wanted = key(typed)
        if (wanted.isEmpty()) return null
        return items.filter { wanted in key(name(it)) }.ifEmpty { null }
    }

    private fun key(name: String) = name.filterNot { it.isWhitespace() }.lowercase()

    /** 따옴표·줄바꿈으로 질문의 틀이 깨지지 않게 한다 */
    private fun clean(name: String) = name.replace(Regex("""["\r\n]"""), " ").trim().take(MAX_NAME)
}
