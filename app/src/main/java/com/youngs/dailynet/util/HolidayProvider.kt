package com.youngs.dailynet.util

import android.content.Context
import android.provider.CalendarContract
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * 기기 캘린더(구글 캘린더의 "대한민국의 휴일" 등 휴일 캘린더)에서 공휴일 날짜를 읽어온다.
 * READ_CALENDAR 권한이 필요하며, 휴일 캘린더가 없거나 권한이 없으면 빈 집합을 반환한다.
 *
 * 구글 "대한민국의 휴일" 캘린더에는 법정 공휴일(DESCRIPTION "공휴일")과 기념일
 * (DESCRIPTION "기념일", 예: 크리스마스 이브·어버이날)이 함께 들어 있으므로
 * 기념일은 빨간날로 치지 않는다. 설명이 비어 있는 사용자 캘린더의 일정은 휴일로 본다.
 */
class HolidayProvider(private val context: Context) {

    /** [startMillis, endMillis] 기간의 공휴일 날짜(yyyy-MM-dd) 집합 */
    fun getHolidays(startMillis: Long, endMillis: Long): Set<String> {
        val result = mutableSetOf<String>()
        try {
            // 1) 휴일 캘린더 ID 수집
            val calendars = mutableListOf<HolidayCalendar>()
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                arrayOf(
                    CalendarContract.Calendars._ID,
                    CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                    CalendarContract.Calendars.OWNER_ACCOUNT
                ),
                null, null, null
            )?.use { c ->
                while (c.moveToNext()) {
                    calendars.add(
                        HolidayCalendar(
                            id = c.getLong(0),
                            displayName = c.getString(1) ?: "",
                            ownerAccount = c.getString(2) ?: ""
                        )
                    )
                }
            }
            val holidayCalIds = holidayCalendarIds(calendars)
            if (holidayCalIds.isEmpty()) return emptySet()

            // 2) 해당 캘린더의 이벤트(Instances)에서 공휴일 날짜만 수집
            val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
                .appendPath(startMillis.toString())
                .appendPath(endMillis.toString())
                .build()
            val selection =
                "${CalendarContract.Instances.CALENDAR_ID} IN (${holidayCalIds.joinToString(",")})"
            // 종일 이벤트는 UTC 자정 기준이므로 UTC로 포맷해야 날짜가 밀리지 않음
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            context.contentResolver.query(
                uri,
                arrayOf(
                    CalendarContract.Instances.BEGIN,
                    CalendarContract.Instances.DESCRIPTION
                ),
                selection, null, null
            )?.use { c ->
                while (c.moveToNext()) {
                    if (isPublicHoliday(c.getString(1))) {
                        result.add(fmt.format(Date(c.getLong(0))))
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return result
    }
}

/** 기기 캘린더 행 하나 중 휴일 캘린더를 고르는 데 쓰는 값 */
internal data class HolidayCalendar(
    val id: Long,
    val displayName: String,
    val ownerAccount: String
)

/**
 * 공휴일을 읽을 휴일 캘린더의 ID를 고른다.
 *
 * 구글의 국가별 휴일 캘린더(예: "Holidays in the United States", ownerAccount `en.usa#holiday@…`)가
 * 함께 동기화돼 있어도 한국 휴일 캘린더만 쓴다. 이름만 휴일/공휴일/Holiday 인 사용자 캘린더
 * (기기에 직접 만든 것·구독한 것)는 함께 쓴다.
 */
internal fun holidayCalendarIds(calendars: List<HolidayCalendar>): List<Long> {
    val candidates = calendars.filter { isHolidayCalendar(it) }
    if (candidates.isEmpty()) return emptyList()
    val korean = candidates.filter { isKoreanHolidayCalendar(it) }
    val user = candidates.filter { !isGoogleCountryHolidayCalendar(it) }
    return (korean + user).map { it.id }.distinct()
}

private fun isHolidayCalendar(calendar: HolidayCalendar): Boolean {
    val name = calendar.displayName
    return name.contains("휴일") || name.contains("Holiday", ignoreCase = true) ||
        isGoogleCountryHolidayCalendar(calendar)
}

private fun isGoogleCountryHolidayCalendar(calendar: HolidayCalendar): Boolean =
    calendar.ownerAccount.contains("#holiday@group.v.calendar.google.com", ignoreCase = true)

private fun isKoreanHolidayCalendar(calendar: HolidayCalendar): Boolean {
    // 구글 "대한민국의 휴일": ko.south_korea#holiday@group.v.calendar.google.com (영어판은 en.south_korea#…)
    if (calendar.ownerAccount.contains("south_korea#holiday", ignoreCase = true)) return true
    val name = calendar.displayName
    return name.contains("대한민국") || name.contains("한국") || name.contains("Korea", ignoreCase = true)
}

/**
 * 일정 설명(DESCRIPTION)이 법정 공휴일을 뜻하는지.
 *
 * 구글 휴일 캘린더는 공휴일에는 "공휴일"(영어 "Public holiday"), 기념일에는
 * "기념일"(영어 "Observance")을 설명에 적는다. 대체공휴일도 설명은 "공휴일"이다.
 * 설명이 비어 있는 사용자가 직접 만든 휴일 캘린더의 일정은 휴일로 본다(null·빈 문자열).
 */
internal fun isPublicHoliday(description: String?): Boolean {
    if (description.isNullOrBlank()) return true
    val text = description.trim()
    // 기념일·Observance는 쉬는 날이 아니다. "비공휴일"은 "공휴일"을 포함하므로 이것도 먼저 거른다.
    if (text.contains("기념일") || text.contains("observance", ignoreCase = true)) return false
    if (text.contains("비공휴일")) return false
    return text.contains("공휴일") || text.contains("public holiday", ignoreCase = true)
}
