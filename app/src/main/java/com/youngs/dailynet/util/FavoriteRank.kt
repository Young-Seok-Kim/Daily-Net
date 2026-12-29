package com.youngs.dailynet.util

import com.youngs.dailynet.data.local.entity.FavoriteItemEntity

/**
 * 즐겨찾기 정렬과 입력칸에 이어 붙이는 규칙. 화면·ViewModel이 공유하고, 유닛 테스트로 고정한다.
 */
object FavoriteRank {

    /** 입력칸 아래 칩 줄에 보여줄 최대 개수. 그 뒤는 "더보기"로 넘긴다 */
    const val CHIP_LIMIT = 8

    /** 걸음 항목의 걸음 수 꼴. `걸음 6199보`, `Walking 6,199 steps`. 서버 exerciseCheck.js의 STEPS와 같은 규칙 */
    private val STEP_COUNT = Regex("""\d[\d,]*\s*(?:보|steps?)(?![a-z])""", RegexOption.IGNORE_CASE)

    /** 시간·횟수 없이 걷기만 가리키는 말. 운동 칸에 넣어도 걸음수 칸이 이미 세고 있어 쓸 데가 없다 */
    private val WALK_WORDS = setOf("도보", "걸음", "걷기", "walking", "walk", "steps")

    /**
     * 걸음 항목인지. 운동 즐겨찾기에서 걸러낸다.
     *
     * 서버는 그날 걸음 수를 "걸음 6199보" 운동 항목으로 붙여 돌려주고(exerciseCalc.js), 옛 분석은
     * 모델이 "도보"를 운동 항목으로 넣은 것도 있다. 둘 다 즐겨찾기로 모이면 운동 칸 아래에
     * "도보" 칩이 서는데, 걸음은 바로 아래 걸음수 칸이 따로 세므로 운동으로 다시 넣을 일이 없다.
     */
    fun isStepItem(text: String): Boolean {
        val name = text.trim()
        if (name.isEmpty()) return false
        if (STEP_COUNT.containsMatchIn(name)) return true
        return name.lowercase() in WALK_WORDS
    }

    /** 즐겨찾기 화면에서 뺄 항목. 숨긴 것과, 운동이면 걸음 항목 */
    private fun isShown(item: FavoriteItemEntity): Boolean =
        !item.hidden && !(item.kind == FavoriteItemEntity.KIND_EXERCISE && isStepItem(item.text))

    /**
     * [field] 칸에 보여줄 순서로 정렬한다. 숨긴 항목과 운동의 걸음 항목은 뺀다.
     *
     * **그 칸에서** 고정한 항목, 칼로리를 정해 둔 항목, **그 칸에서 쓰인 횟수**가 많은 항목 순이다.
     * 점심에서 고정한 것은 아침 칸에서는 고정으로 치지 않는다. 점심 칸에는 점심에
     * 먹던 것이 먼저 나오고, 다른 끼니에서만 먹던 것은 뒤로 간다. 횟수가 같으면 전체 횟수,
     * 그래도 같으면 최근에 쓴 것이 앞이다.
     */
    fun rankForField(items: List<FavoriteItemEntity>, field: String): List<FavoriteItemEntity> =
        items.filter(::isShown)
            .sortedWith(
                compareByDescending<FavoriteItemEntity> { it.isPinnedFor(field) }
                    .thenByDescending { it.myKcal != null }
                    .thenByDescending { it.countFor(field) }
                    .thenByDescending { it.useCount }
                    .thenByDescending { it.lastUsedAt }
                    .thenBy { it.text }
            )

    /** 시트의 "전체" 탭 순서. [field] 칸에서 고정한 것이 먼저, 그 다음은 칼로리를 정해 둔 것, 끼니를 가리지 않고 많이 쓴 순 */
    fun rankOverall(items: List<FavoriteItemEntity>, field: String): List<FavoriteItemEntity> =
        items.filter(::isShown)
            .sortedWith(
                compareByDescending<FavoriteItemEntity> { it.isPinnedFor(field) }
                    .thenByDescending { it.myKcal != null }
                    .thenByDescending { it.useCount }
                    .thenByDescending { it.lastUsedAt }
                    .thenBy { it.text }
            )

    /** 이름에 적힌 칼로리. "프로틴밀 250ml 120kcal"의 120 */
    private val WRITTEN_KCAL = Regex("""(\d[\d,]*(?:\.\d+)?)\s*kcal""", RegexOption.IGNORE_CASE)
    private val KCAL_AT_END = Regex("""\s*\d[\d,]*(?:\.\d+)?\s*kcal$""", RegexOption.IGNORE_CASE)

    /** 첫 중량 뒤에 개수·중량·칼로리만 더 붙은 이름. "셰이크 50g 2개 100g", "셰이크 50g 206kcal ×2" */
    private val AFTER_WEIGHT = Regex(
        """^(.*?\d(?:\.\d+)?\s*(?:kg|g|ml|l))(?:\s*(?:\d[\d,]*(?:\.\d+)?\s*(?:kcal|kg|g|ml|l|개|봉지|봉|캔|병|팩|컵|잔)|[×x]\s*\d+))+$""",
        RegexOption.IGNORE_CASE
    )
    private val SPACES = Regex("""\s+""")

    /** 입력칸 아래 추천. [rankForField]에서 거의 같은 이름을 하나로 묶는다. 묶인 것도 "더보기" 시트에는 다 나온다 */
    fun suggestions(items: List<FavoriteItemEntity>, field: String): List<FavoriteItemEntity> =
        foldSimilar(rankForField(items, field), field)

    /** 같은 음식인지 견줄 이름. 띄어쓰기와 대소문자, 흔한 표기 차이, 첫 중량 뒤에 덧붙은 양을 지운다 */
    private fun similarKey(text: String): String {
        val name = text.trim()
        val base = AFTER_WEIGHT.find(name)?.groupValues?.get(1) ?: name.replace(KCAL_AT_END, "")
        return base.replace(SPACES, "").lowercase().replace("쉐", "셰").replace("액티브", "active")
    }

    /**
     * [similarKey]가 같은 이름을 하나로 묶는다. "저당"처럼 말이 다르거나 첫 중량이 다르면 다른 항목이다.
     *
     * 고정했거나 칼로리를 정해 둔 것이 있으면 그것만, 없으면 맨 앞의 것만 남긴다. 다만 적힌 칼로리가 서로
     * 다르면 어느 쪽이 맞는지 모르므로 칼로리마다 하나씩 남긴다.
     */
    private fun foldSimilar(ranked: List<FavoriteItemEntity>, field: String): List<FavoriteItemEntity> {
        val kept = ranked.groupBy { similarKey(it.text) }
            .values.flatMapTo(HashSet()) { same ->
                val chosen = same.filter { it.isPinnedFor(field) || it.myKcal != null }
                if (chosen.isNotEmpty()) return@flatMapTo chosen
                val byKcal = same.groupBy { WRITTEN_KCAL.find(it.text.trim())?.groupValues?.get(1)?.replace(",", "") }
                if (byKcal.keys.count { it != null } <= 1) same.take(1) else byKcal.values.map { it.first() }
            }
        return ranked.filter { it in kept }
    }

    /**
     * 입력칸 텍스트 끝에 [item]을 ", "로 이어 붙인다.
     *
     * 이미 같은 항목이 들어 있으면 그대로 돌려준다. 칩을 두 번 눌러 "샐러드, 샐러드"가 되는 것보다
     * 아무 일도 안 일어나는 쪽이 낫다. 비어 있으면 그냥 그 항목이 된다.
     */
    fun append(current: String, item: String): String {
        val trimmed = item.trim()
        if (trimmed.isEmpty()) return current
        val existing = splitItems(current)
        if (existing.any { it.equals(trimmed, ignoreCase = true) }) return current
        val base = current.trimEnd().trimEnd(',').trimEnd()
        return if (base.isEmpty()) trimmed else "$base, $trimmed"
    }

    /** 지금 적고 있는 말. 마지막 쉼표 뒤다 */
    private fun typing(text: String): String = KoreanMatch.keysOf(text.substringAfterLast(','))

    /**
     * 적는 동안 보여줄 항목. 지금 적고 있는 말에 맞는 것만 남기고, 그 말로 시작하는 것을 앞에 둔다.
     * 아직 적은 말이 없으면(빈칸이거나 쉼표 바로 뒤) [ranked] 그대로다.
     */
    fun matching(ranked: List<FavoriteItemEntity>, text: String): List<FavoriteItemEntity> {
        val key = typing(text)
        if (key.isEmpty()) return ranked
        return ranked.map { it to KoreanMatch.find(it.text, key) }
            .filter { it.second >= 0 }
            .sortedBy { if (it.second == 0) 0 else 1 }
            .map { it.first }
    }

    /** 적는 중에 칩을 눌렀을 때의 글. 적고 있던 말을 그 항목으로 바꾼다. 맞지 않는 항목이면 뒤에 이어 붙인다 */
    fun complete(text: String, item: String): String =
        if (KoreanMatch.find(item, typing(text)) < 0) append(text, item)
        else append(text.substringBeforeLast(',', ""), item)

    /** 여러 항목을 한 번에 이어 붙인다 (시트에서 여러 개 골랐을 때) */
    fun appendAll(current: String, items: List<String>): String =
        items.fold(current) { acc, item -> append(acc, item) }

    /** [items]와 같은 항목만 뺀다. 고쳐 적은 항목은 남고, 뺄 것이 없으면 글을 그대로 둔다 */
    fun removeAll(current: String, items: List<String>): String {
        val existing = splitItems(current)
        val left = existing.filterNot { e -> items.any { it.trim().equals(e, ignoreCase = true) } }
        return if (left.size == existing.size) current else left.joinToString(", ")
    }

    /** 입력칸 텍스트를 항목 단위로 나눈다. 쉼표 기준이고 빈 조각은 버린다 */
    fun splitItems(text: String): List<String> =
        text.split(',').map { it.trim() }.filter { it.isNotEmpty() }
}
