package com.youngs.dailynet

import com.youngs.dailynet.util.CalendarSettings
import com.youngs.dailynet.util.CalendarSettings.Companion.FIELD_TITLE_MODE
import com.youngs.dailynet.util.CalendarSettings.Companion.resolve
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarSettingsTest {
    private val fresh = CalendarSettings(enabled = false, titleMode = "content", fixedTitle = "", passMode = "edges")
    private val saved = CalendarSettings(enabled = true, titleMode = "fixed", fixedTitle = "운동", passMode = "span")

    @Test
    fun reinstallRestoresSavedSettings() {
        assertEquals(saved, resolve(saved.toMap(), fresh))
    }

    @Test
    fun accountWithoutSavedSettingsKeepsLocal() {
        assertEquals(fresh, resolve(null, fresh))
        assertEquals(saved, resolve(null, saved))
    }

    @Test
    fun deviceAlreadyConnectedIsNotTurnedOff() {
        assertEquals(saved, resolve(fresh.toMap(), saved))
    }

    @Test
    fun turnedOffAccountStaysOff() {
        val off = saved.copy(enabled = false)
        assertEquals(off, resolve(off.toMap(), fresh))
    }

    @Test
    fun missingFieldsKeepLocalValue() {
        assertEquals(fresh.copy(titleMode = "fixed"), resolve(mapOf(FIELD_TITLE_MODE to "fixed"), fresh))
    }
}