package com.youngs.dailynet

import com.youngs.dailynet.data.model.AnalysisItem
import com.youngs.dailynet.util.ScaleEmoji
import org.junit.Assert.assertEquals
import org.junit.Test

/** 이름에서 고른 그림이 엉뚱하지 않은지 */
class ScaleEmojiTest {

    private fun check(find: (String) -> String?, vararg cases: Pair<String, String?>) {
        val wrong = cases.filter { (name, emoji) -> find(name) != emoji }.map { "${it.first}: ${find(it.first)}" }
        assertEquals(emptyList<String>(), wrong)
    }

    @Test
    fun `메뉴는 이름 뒤쪽 낱말로 고른다`() = check(
        ScaleEmoji::food,
        "비빔밥" to "🥘", "쌀밥 1공기" to "🍚", "참치김밥" to "🍙", "바나나우유" to "🥛", "바나나" to "🍌",
        "김치찌개" to "🍲", "마라탕" to "🍲", "감자탕" to "🍲", "탕수육" to "🍖", "감자튀김" to "🍟",
        "닭가슴살 샐러드" to "🥗", "양념치킨" to "🍗", "치즈버거" to "🍔", "고구마피자" to "🍕",
        "비빔냉면" to "🍜", "콩국수" to "🍜", "미역국" to "🍲", "딸기케이크" to "🍰", "소보로빵" to "🍞",
        "모둠회" to "🍣", "녹차" to "🍵", "아이스 아메리카노" to "☕", "chicken salad" to "🥗", "steak" to "🥩"
    )

    @Test
    fun `비슷한 글자가 든 다른 말에는 걸리지 않는다`() = check(
        ScaleEmoji::food,
        "설탕" to null, "중국집 세트" to null, "비타민 1회" to null, "면역 영양제" to null, "donut" to "🍩",
        "eggplant" to null, "" to null
    )

    @Test
    fun `운동`() = check(
        ScaleEmoji::sport,
        "킥복싱 30분" to "🥊", "클라이밍 1시간" to "🧗", "실내 자전거" to "🚴", "러닝머신 달리기" to "🏃",
        "수영" to "🏊", "근력운동" to null, "헬스" to null, "table tennis" to "🏓"
    )

    @Test
    fun `끼니는 열량이 큰 메뉴로 보여주고 곁들인 것으로 대신하지 않는다`() {
        fun of(vararg items: Pair<String, Int>) =
            ScaleEmoji.of(items.map { AnalysisItem(it.first, it.second) }, ScaleEmoji::food)
        assertEquals("🍗", of("맥주" to 200, "치킨" to 900))
        assertEquals(null, of("이름 모를 요리" to 700, "아메리카노" to 15))
        assertEquals("🍲", of("처음 보는 반찬" to 250, "국" to 150))
        assertEquals(null, of())
    }
}
