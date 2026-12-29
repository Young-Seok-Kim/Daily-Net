package com.youngs.dailynet

import com.youngs.dailynet.data.local.entity.FavoriteItemEntity
import com.youngs.dailynet.data.local.entity.FavoriteItemEntity.Companion.KIND_MEAL
import com.youngs.dailynet.util.FavoriteCloud
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 즐겨찾기 고정·숨김·직접 추가를 Firestore에 올리고 내려받는 변환 검증.
 */
class FavoriteCloudTest {

    private fun meal(text: String, useCount: Int = 3, pinned: String = "", hidden: Boolean = false) =
        FavoriteItemEntity(kind = KIND_MEAL, text = text, useCount = useCount, pinnedFields = pinned, hidden = hidden)

    @Test
    fun onlyTouchedItemsAreUploaded() {
        val entries = FavoriteCloud.toEntries(
            listOf(
                meal("밥"),                            // 자동 집계만 된 것 → 안 올림
                meal("닭가슴살", pinned = "lunch"),
                meal("과자", hidden = true),
                meal("직접 추가", useCount = 0)
            )
        )
        assertEquals(listOf("닭가슴살", "과자", "직접 추가"), entries.map { it.text })
        assertTrue(entries.first { it.text == "직접 추가" }.manual)
        assertFalse(entries.first { it.text == "닭가슴살" }.manual)
    }

    @Test
    fun mapRoundTripKeepsEverything() {
        val entry = FavoriteCloud.Entry(KIND_MEAL, "밥 1공기, 조금/반", "lunch,dinner", hidden = false, manual = true)
        val back = FavoriteCloud.fromList(listOf(FavoriteCloud.toMap(entry)))
        assertEquals(listOf(entry), back)
    }

    @Test
    fun malformedElementsAreDropped() {
        val back = FavoriteCloud.fromList(
            listOf("문자열", mapOf("kind" to KIND_MEAL), mapOf("kind" to KIND_MEAL, "text" to "  "))
        )
        assertTrue(back.isEmpty())
    }

    @Test
    fun applyKeepsLocalCountsAndOverridesPinHidden() {
        val local = meal("닭가슴살", useCount = 7)
        val applied = FavoriteCloud.apply(
            local, FavoriteCloud.Entry(KIND_MEAL, "닭가슴살", "lunch", hidden = false, manual = false), now = 1L
        )
        assertEquals(7, applied.useCount)
        assertEquals("lunch", applied.pinnedFields)
    }

    @Test
    fun applyCreatesMissingItemWithZeroCount() {
        val applied = FavoriteCloud.apply(
            null, FavoriteCloud.Entry(KIND_MEAL, "직접 추가", "", hidden = false, manual = true), now = 99L
        )
        assertEquals(0, applied.useCount)
        assertEquals(99L, applied.lastUsedAt)
        assertEquals("직접 추가", applied.text)
    }

    // ── 내가 정한 칼로리 ──

    @Test
    fun myKcalIsUploadedAndRestored() {
        val mine = meal("그릭요거트").copy(myKcal = 120, myAmount = "150g")
        val entry = FavoriteCloud.toEntries(listOf(meal("밥"), mine)).single()
        assertEquals(listOf(entry), FavoriteCloud.fromList(listOf(FavoriteCloud.toMap(entry))))
        // Firestore는 정수를 Long으로 돌려준다
        val fromServer = FavoriteCloud.fromList(listOf(FavoriteCloud.toMap(entry) + ("myKcal" to 120L))).single()
        val restored = FavoriteCloud.apply(null, fromServer, now = 1L)
        assertEquals("그릭요거트 150g 120kcal", restored.insertText)
    }

    @Test
    fun oldDocumentWithoutKcalKeepsLocalValue() {
        val local = meal("밥").copy(myKcal = 310, myAmount = "210g")
        val applied = FavoriteCloud.apply(local, FavoriteCloud.Entry(KIND_MEAL, "밥", "lunch", hidden = false, manual = false), 1L)
        assertEquals(310, applied.myKcal)
        assertEquals("210g", applied.myAmount)
    }

    @Test
    fun insertTextAddsAmountOnceAndNeverUsesAverage() {
        // 평균은 AI 추정이라 칩에 붙지 않는다
        assertEquals("밥", meal("밥").copy(kcalSum = 900, kcalCount = 3).insertText)
        assertEquals("밥 210g 310kcal", meal("밥 210g").copy(myKcal = 310, myAmount = "210g").insertText)
        assertEquals("물 0kcal", meal("물").copy(myKcal = 0).insertText)
        // 쉼표가 남으면 입력칸에서 항목이 둘로 갈린다
        assertEquals("우유 1000ml 610kcal", meal("우유").copy(myKcal = 610, myAmount = "1,000ml").insertText)
    }

    @Test
    fun sharedOrMergedNamesCannotKeepKcal() {
        assertTrue(FavoriteItemEntity.canKeepKcal("치킨 1마리"))
        assertFalse(FavoriteItemEntity.canKeepKcal("치킨 0.25마리 (1/4)"))
        assertFalse(FavoriteItemEntity.canKeepKcal("피자 0.6판 (60%)"))
        assertFalse(FavoriteItemEntity.canKeepKcal("코카콜라 ×2"))
        assertFalse(FavoriteItemEntity.canKeepKcal(" "))
    }
}
