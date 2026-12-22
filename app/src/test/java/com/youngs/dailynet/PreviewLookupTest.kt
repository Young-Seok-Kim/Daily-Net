package com.youngs.dailynet

import com.youngs.dailynet.util.NetPreview
import com.youngs.dailynet.util.PreviewFood
import com.youngs.dailynet.util.PreviewLookup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 미리보기에 적은 이름을 전에 나온 항목과 맞춰 보는 규칙 */
class PreviewLookupTest {

    private fun foods(vararg names: String) = names.map { PreviewFood(it, 500) }

    @Test
    fun `같은 음식이면 전에 나온 것을 쓰고 양이 다르면 쓰지 않는다`() {
        val foods = foods("치킨 반 마리", "라면", "달걀 2개", "우유 200ml")
        fun find(typed: String) = PreviewLookup.sameFood(foods, typed)?.name
        assertEquals("라면", find("라면 한 그릇"))
        assertEquals("라면", find("라면 1인분"))
        assertEquals("치킨 반 마리", find("치킨 0.5마리"))
        assertEquals("달걀 2개", find("계란 두 개"))
        listOf("치킨", "치킨 한 마리", "치킨 샐러드", "라면 2개", "우유", "우유 500ml", "", "한 그릇")
            .forEach { assertNull(it, find(it)) }
    }

    @Test
    fun `운동은 시간과 꼬리말이 달라도 같은 것으로 본다`() {
        val sports = listOf("자전거", "킥복싱", "달리기", "근력운동").map { NetPreview.Sport(it, 5.0) }
        fun find(typed: String) = PreviewLookup.sameSport(sports, typed)?.name
        assertEquals("자전거", find("자전거 타기"))
        assertEquals("킥복싱", find("킥복싱 1시간"))
        assertEquals("달리기", find("러닝 30분"))
        assertEquals("근력운동", find("근력 운동"))
        listOf("복싱", "클라이밍", "").forEach { assertNull(it, find(it)) }
        assertEquals(listOf("킥복싱"), PreviewLookup.findSports(sports, "복싱").map { it.name })
    }

    @Test
    fun `찾은 것은 같은 것, 양만 다른 것, 그 말이 든 것 순서다`() {
        val foods = foods("양념치킨", "치킨 반 마리", "라면")
        fun find(typed: String) = PreviewLookup.findFoods(foods, typed).map { it.name }
        assertEquals(listOf("치킨 반 마리", "양념치킨"), find("치킨"))
        assertEquals(listOf("치킨 반 마리", "양념치킨"), find("치킨 한 마리"))
        assertEquals(listOf("라면"), find("라면 한 그릇"))
        assertEquals(listOf("치킨 반 마리"), find("치킨 반"))
        assertEquals(emptyList<String>(), find("마라탕"))
        assertEquals(emptyList<String>(), find(" "))
        assertEquals(emptyList<String>(), find("한 그릇"))
    }
}
