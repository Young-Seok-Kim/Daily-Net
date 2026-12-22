package com.youngs.dailynet

import com.youngs.dailynet.ui.theme.LightNetColors
import com.youngs.dailynet.ui.view.weekdayColor
import com.youngs.dailynet.util.HolidayCalendar
import com.youngs.dailynet.util.holidayCalendarIds
import com.youngs.dailynet.util.isPublicHoliday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 구글 "대한민국의 휴일" 캘린더의 공휴일·기념일 구분과 휴일 캘린더 고르기 */
class HolidayProviderTest {

    // --- isPublicHoliday ---

    @Test
    fun `설명이 공휴일이면 공휴일이다`() {
        assertTrue(isPublicHoliday("공휴일"))
    }

    @Test
    fun `대체공휴일과 임시공휴일도 공휴일이다`() {
        assertTrue(isPublicHoliday("대체공휴일"))
        assertTrue(isPublicHoliday("임시공휴일"))
    }

    @Test
    fun `영어 Public holiday 도 공휴일이다`() {
        assertTrue(isPublicHoliday("Public holiday"))
        assertTrue(isPublicHoliday("public holiday"))
    }

    @Test
    fun `기념일은 공휴일이 아니다`() {
        assertFalse(isPublicHoliday("기념일"))
        // 구글 캘린더가 실제로 내려 주는 설명 (크리스마스 이브, 어버이날 등)
        assertFalse(
            isPublicHoliday("기념일\n기념일을 숨기려면 Google Calendar 설정 > 대한민국의 휴일 캘린더로 이동하세요.")
        )
    }

    @Test
    fun `영어 Observance 는 공휴일이 아니다`() {
        assertFalse(isPublicHoliday("Observance"))
        assertFalse(
            isPublicHoliday("Observance\nTo hide observances, go to Google Calendar Settings > Holidays in South Korea")
        )
    }

    @Test
    fun `비공휴일은 공휴일이 아니다`() {
        assertFalse(isPublicHoliday("비공휴일"))
    }

    @Test
    fun `설명이 비어 있으면 사용자 휴일 캘린더 일정으로 보고 휴일이다`() {
        assertTrue(isPublicHoliday(null))
        assertTrue(isPublicHoliday(""))
        assertTrue(isPublicHoliday("   "))
    }

    @Test
    fun `공휴일과 상관없는 설명은 공휴일이 아니다`() {
        assertFalse(isPublicHoliday("사내 행사"))
    }

    // --- holidayCalendarIds ---

    private val korean = HolidayCalendar(
        id = 1L,
        displayName = "대한민국의 휴일",
        ownerAccount = "ko.south_korea#holiday@group.v.calendar.google.com"
    )
    private val us = HolidayCalendar(
        id = 2L,
        displayName = "Holidays in the United States",
        ownerAccount = "en.usa#holiday@group.v.calendar.google.com"
    )
    private val japan = HolidayCalendar(
        id = 3L,
        displayName = "日本の祝日",
        ownerAccount = "ja.japanese#holiday@group.v.calendar.google.com"
    )
    private val work = HolidayCalendar(id = 4L, displayName = "내 캘린더", ownerAccount = "me@gmail.com")

    @Test
    fun `한국 휴일 캘린더만 고르고 다른 나라 휴일 캘린더는 뺀다`() {
        assertEquals(listOf(1L), holidayCalendarIds(listOf(us, korean, japan, work)))
    }

    @Test
    fun `영어 이름의 한국 휴일 캘린더도 고른다`() {
        val englishKorean = HolidayCalendar(
            id = 5L,
            displayName = "Holidays in South Korea",
            ownerAccount = "en.south_korea#holiday@group.v.calendar.google.com"
        )
        assertEquals(listOf(5L), holidayCalendarIds(listOf(englishKorean)))
    }

    @Test
    fun `한국 캘린더가 없으면 직접 만든 휴일 캘린더를 쓴다`() {
        val custom = HolidayCalendar(id = 6L, displayName = "공휴일", ownerAccount = "me@gmail.com")
        assertEquals(listOf(6L), holidayCalendarIds(listOf(custom)))
    }

    @Test
    fun `한국 캘린더가 없고 다른 나라 구글 휴일 캘린더만 있으면 고르지 않는다`() {
        assertTrue(holidayCalendarIds(listOf(us, japan)).isEmpty())
    }

    @Test
    fun `휴일 캘린더가 없으면 빈 목록이다`() {
        assertTrue(holidayCalendarIds(listOf(work)).isEmpty())
        assertTrue(holidayCalendarIds(emptyList()).isEmpty())
    }

    @Test
    fun `한국 캘린더와 직접 만든 휴일 캘린더는 함께 쓰고 다른 나라 캘린더는 뺀다`() {
        val custom = HolidayCalendar(id = 6L, displayName = "회사 휴일", ownerAccount = "me@gmail.com")
        assertEquals(listOf(1L, 6L), holidayCalendarIds(listOf(us, korean, custom, work)))
    }

    // --- weekdayColor: 목록·차트의 날짜 글씨 색 ---

    @Test
    fun `일요일은 빨간 날 글씨 색이다`() {
        // 2026-12-20은 일요일
        assertEquals(LightNetColors.sunday, weekdayColor("2026-12-20", emptySet(), LightNetColors))
    }

    @Test
    fun `공휴일은 평일이어도 빨간 날 글씨 색이다`() {
        assertEquals(LightNetColors.sunday, weekdayColor("2026-12-25", setOf("2026-12-25"), LightNetColors))
        assertEquals(LightNetColors.sunday, weekdayColor("2026-12-24", setOf("2026-12-24"), LightNetColors))
    }

    @Test
    fun `토요일은 파란 글씨 색이고 평일은 기본색이다`() {
        assertEquals(LightNetColors.saturday, weekdayColor("2026-12-19", emptySet(), LightNetColors))
        assertNull(weekdayColor("2026-12-18", emptySet(), LightNetColors))
        // 다른 날짜가 공휴일 집합에 있어도 그 날은 기본색이다
        assertNull(weekdayColor("2026-12-22", setOf("2026-12-25"), LightNetColors))
    }
}
