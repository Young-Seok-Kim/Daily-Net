package com.youngs.dailynet

import com.youngs.dailynet.data.local.entity.FavoriteItemEntity
import com.youngs.dailynet.data.local.entity.FavoriteItemEntity.Companion.KIND_EXERCISE
import com.youngs.dailynet.data.local.entity.FavoriteItemEntity.Companion.KIND_MEAL
import com.youngs.dailynet.util.FavoriteRank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 입력 즐겨찾기의 정렬과 이어 붙이기 규칙 검증.
 */
class FavoriteRankTest {

    private fun meal(
        text: String,
        lunch: Int = 0,
        dinner: Int = 0,
        pinned: String = "",
        hidden: Boolean = false,
        lastUsedAt: Long = 0L
    ) = FavoriteItemEntity(
        kind = KIND_MEAL, text = text,
        useCount = lunch + dinner, lunchCount = lunch, dinnerCount = dinner,
        pinnedFields = pinned, hidden = hidden, lastUsedAt = lastUsedAt
    )

    @Test
    fun `그 칸에서 고정한 항목이 먼저, 그 다음은 그 칸에서 쓴 횟수 순`() {
        val items = listOf(
            meal("샐러드", dinner = 10),          // 저녁에만 많이 먹음
            meal("김치찌개", lunch = 3),
            meal("닭가슴살", lunch = 1, pinned = "lunch"), // 점심에서만 고정
            meal("현미밥", lunch = 5)
        )

        val lunch = FavoriteRank.rankForField(items, "lunch").map { it.text }
        assertEquals(listOf("닭가슴살", "현미밥", "김치찌개", "샐러드"), lunch)

        // 점심에서 고정한 건 저녁 칸에서는 고정이 아니다. 횟수대로 간다
        val dinner = FavoriteRank.rankForField(items, "dinner").map { it.text }
        assertEquals(listOf("샐러드", "현미밥", "김치찌개", "닭가슴살"), dinner)
    }

    @Test
    fun `칸별 고정을 켜고 끄면 다른 칸은 그대로`() {
        val item = meal("닭가슴살").withPinned("lunch", true).withPinned("dinner", true)
        assertEquals(true, item.isPinnedFor("lunch"))
        assertEquals(true, item.isPinnedFor("dinner"))
        assertEquals(false, item.isPinnedFor("breakfast"))

        val unpinned = item.withPinned("lunch", false)
        assertEquals(false, unpinned.isPinnedFor("lunch"))
        assertEquals(true, unpinned.isPinnedFor("dinner"))
        assertEquals("dinner", unpinned.pinnedFields)
        assertEquals(false, unpinned.withPinned("dinner", false).isPinnedAnywhere)
    }

    @Test
    fun `숨긴 항목은 어디에도 나오지 않는다`() {
        val items = listOf(
            meal("라면", lunch = 20, hidden = true),
            meal("현미밥", lunch = 5)
        )
        assertEquals(listOf("현미밥"), FavoriteRank.rankForField(items, "lunch").map { it.text })
        assertEquals(listOf("현미밥"), FavoriteRank.rankOverall(items, "lunch").map { it.text })
    }

    @Test
    fun `횟수가 같으면 최근에 쓴 것이 앞`() {
        val items = listOf(
            meal("A", lunch = 2, lastUsedAt = 100),
            meal("B", lunch = 2, lastUsedAt = 300),
            meal("C", lunch = 2, lastUsedAt = 200)
        )
        assertEquals(listOf("B", "C", "A"), FavoriteRank.rankForField(items, "lunch").map { it.text })
    }

    @Test
    fun `빈 칸에는 그대로, 내용이 있으면 쉼표로 이어 붙인다`() {
        assertEquals("샐러드", FavoriteRank.append("", "샐러드"))
        assertEquals("김치찌개, 샐러드", FavoriteRank.append("김치찌개", "샐러드"))
        // 끝에 쉼표나 공백이 남아 있어도 깔끔하게 붙는다
        assertEquals("김치찌개, 샐러드", FavoriteRank.append("김치찌개, ", "샐러드"))
    }

    @Test
    fun `이미 들어 있는 항목은 다시 붙이지 않는다`() {
        assertEquals("김치찌개, 샐러드", FavoriteRank.append("김치찌개, 샐러드", "샐러드"))
        assertEquals("김치찌개, 샐러드", FavoriteRank.append("김치찌개, 샐러드", " 샐러드 "))
        assertEquals("Salad", FavoriteRank.append("Salad", "salad"))
    }

    @Test
    fun `여러 개를 한 번에 붙이면 순서대로, 중복은 빼고`() {
        val result = FavoriteRank.appendAll("현미밥", listOf("샐러드", "현미밥", "두부"))
        assertEquals("현미밥, 샐러드, 두부", result)
    }

    @Test
    fun `쉼표로 나눌 때 빈 조각은 버린다`() {
        assertEquals(listOf("김치찌개", "현미밥"), FavoriteRank.splitItems(" 김치찌개 ,, 현미밥, "))
        assertEquals(emptyList<String>(), FavoriteRank.splitItems("  "))
    }

    @Test
    fun `걸음 항목 판정 - 걸음 수 꼴과 걷기만 가리키는 말`() {
        assertTrue(FavoriteRank.isStepItem("걸음 6199보"))
        assertTrue(FavoriteRank.isStepItem("Walking 6,199 steps"))
        assertTrue(FavoriteRank.isStepItem("도보"))
        assertTrue(FavoriteRank.isStepItem(" 걷기 "))
        assertTrue(FavoriteRank.isStepItem("Walking"))

        // 시간을 적은 걷기는 운동이다. 러닝·스쿼트 같은 일반 운동도 걸러지면 안 된다
        assertFalse(FavoriteRank.isStepItem("걷기 30분"))
        assertFalse(FavoriteRank.isStepItem("러닝 5km"))
        assertFalse(FavoriteRank.isStepItem("스쿼트 100개"))
        assertFalse(FavoriteRank.isStepItem("보행기 30분"))
        assertFalse(FavoriteRank.isStepItem(""))
    }

    @Test
    fun `운동 즐겨찾기에서 걸음 항목은 빼고, 식사 쪽은 건드리지 않는다`() {
        val exercises = listOf(
            FavoriteItemEntity(kind = KIND_EXERCISE, text = "도보", useCount = 20),
            FavoriteItemEntity(kind = KIND_EXERCISE, text = "걸음 6199보", useCount = 1),
            FavoriteItemEntity(kind = KIND_EXERCISE, text = "러닝 30분", useCount = 3)
        )
        assertEquals(listOf("러닝 30분"), FavoriteRank.rankForField(exercises, "exercise").map { it.text })
        assertEquals(listOf("러닝 30분"), FavoriteRank.rankOverall(exercises, "exercise").map { it.text })

        // 같은 글자라도 식사 종류면 그대로 둔다 (걸음 판정은 운동에만 적용)
        val meals = listOf(meal("도보", lunch = 1))
        assertEquals(listOf("도보"), FavoriteRank.rankForField(meals, "lunch").map { it.text })
    }

    private val foods = listOf(meal("샐러드"), meal("돼지고기 김치찜"), meal("김치찌개"), meal("닭가슴살"), meal("과자"), meal("밥"), meal("비빔밥"))
    private fun shown(typed: String) = FavoriteRank.matching(foods, typed).map { it.text }

    @Test
    fun `치는 중인 한글에 맞는 항목만 나온다`() {
        // 김치 → 기, 김, 김ㅊ, 김치. 그 말로 시작하는 것이 먼저다
        for (typed in listOf("기", "김", "김ㅊ", "김치", "김칮", "샐러드, 김")) {
            assertEquals(typed, "김치찌개", shown(typed).first())
            assertFalse(typed, "샐러드" in shown(typed))
        }
        assertEquals(listOf("김치찌개", "돼지고기 김치찜"), shown("김치"))
        for (typed in listOf("ㄷ", "다", "달", "닭", "닭가")) assertTrue(typed, "닭가슴살" in shown(typed))
        for (typed in listOf("고", "과", "과ㅈ")) assertTrue(typed, "과자" in shown(typed))
        assertEquals(listOf("돼지고기 김치찜"), shown("고기김치"))
        assertEquals(emptyList<String>(), shown("피자"))
    }

    @Test
    fun `밥을 치는 동안 월병은 나오지 않는다`() {
        val items = listOf(meal("월병"), meal("비빔밥"), meal("밥"), meal("밥 1공기"))
        for (typed in listOf("ㅂ", "바", "밥")) {
            assertFalse(typed, "월병" in FavoriteRank.matching(items, typed).map { it.text })
        }
        assertEquals(listOf("밥", "밥 1공기", "비빔밥"), FavoriteRank.matching(items, "밥").map { it.text })
    }

    @Test
    fun `적은 말이 없으면 순서 그대로 전부 나온다`() {
        for (typed in listOf("", "샐러드,", "샐러드, ")) assertEquals(typed, foods, FavoriteRank.matching(foods, typed))
    }

    @Test
    fun `맞는 칩은 적던 말을 바꾸고 다른 칩은 이어 붙인다`() {
        assertEquals("김치찌개", FavoriteRank.complete("김ㅊ", "김치찌개"))
        assertEquals("샐러드, 김치찌개", FavoriteRank.complete("샐러드, 김", "김치찌개"))
        assertEquals("비빔밥", FavoriteRank.complete("밥", "비빔밥"))
        assertEquals("김, 샐러드", FavoriteRank.complete("김", "샐러드"))
        assertEquals("샐러드, 밥", FavoriteRank.complete("샐러드, ", "밥"))
    }

    @Test
    fun `항목이 천 개여도 한 글자에 걸리는 시간이 짧다`() {
        val many = List(1000) { meal("돼지고기 김치찌개 $it") }
        repeat(50) { FavoriteRank.matching(many, "김치ㅉ") }
        val start = System.nanoTime()
        repeat(50) { FavoriteRank.matching(many, "김치ㅉ") }
        val ms = (System.nanoTime() - start) / 50 / 1e6
        println("MATCH_MS=$ms")
        assertTrue("$ms ms", ms < 16)
    }
}
