package com.youngs.dailynet

import com.youngs.dailynet.util.EXERCISE_SUGGEST_SPORT_MAX
import com.youngs.dailynet.util.hasFinishedExercise
import com.youngs.dailynet.util.initialSuggestSport
import com.youngs.dailynet.util.parseExerciseSuggestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseSuggestTest {

    @Test
    fun splitsReasonAndItems() {
        val s = parseExerciseSuggestion("최근 하체가 없어 하체로 골랐습니다.\n\n- 스쿼트 10회 4세트\n- 런지 12회 3세트")
        assertEquals("최근 하체가 없어 하체로 골랐습니다.", s.reason)
        assertEquals(listOf("스쿼트 10회 4세트", "런지 12회 3세트"), s.items)
    }

    @Test
    fun acceptsOtherBulletsAndRemovesCommas() {
        val s = parseExerciseSuggestion("1. 줄넘기 3분, 3라운드\n• 섀도복싱 3분 3라운드\n• 섀도복싱 3분 3라운드")
        assertEquals(listOf("줄넘기 3분 3라운드", "섀도복싱 3분 3라운드"), s.items)
    }

    @Test
    fun plainAnswerHasNoItems() {
        val s = parseExerciseSuggestion("오늘은 쉬는 편이 좋습니다.")
        assertTrue(s.items.isEmpty())
        assertEquals("오늘은 쉬는 편이 좋습니다.", s.reason)
    }

    @Test
    fun amountMeansFinished() {
        assertFalse(hasFinishedExercise(""))
        assertFalse(hasFinishedExercise("헬스"))
        assertTrue(hasFinishedExercise("복싱 60분"))
    }

    @Test
    fun initialSportUsesExerciseOnlyWhenNoAmount() {
        assertEquals("헬스", initialSuggestSport("헬스"))
        assertEquals("", initialSuggestSport("복싱 60분"))
        assertEquals("", initialSuggestSport(""))
        assertEquals("가".repeat(EXERCISE_SUGGEST_SPORT_MAX), initialSuggestSport("가".repeat(200)))
    }
}
