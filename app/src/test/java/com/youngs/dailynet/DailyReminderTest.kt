package com.youngs.dailynet

import com.youngs.dailynet.util.DailyReminder.lastRecordedAfter
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyReminderTest {
    private val today = "2026-12-19"

    @Test
    fun todayIsRecorded() {
        assertEquals(today, lastRecordedAfter("2026-12-18", today, today))
    }

    @Test
    fun reanalyzingPastDateKeepsToday() {
        assertEquals(today, lastRecordedAfter(today, "2026-12-10", today))
    }

    @Test
    fun pastDateAloneDoesNotCountAsToday() {
        assertEquals("", lastRecordedAfter("", "2026-12-18", today))
    }
}