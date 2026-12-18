package com.youngs.dailynet

import com.youngs.dailynet.util.NotificationSettings
import com.youngs.dailynet.util.NotificationSettings.Companion.FIELD_DAILY
import com.youngs.dailynet.util.NotificationSettings.Companion.FIELD_GOAL
import com.youngs.dailynet.util.NotificationSettings.Companion.marker
import com.youngs.dailynet.util.NotificationSettings.Companion.resolve
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationSettingsTest {
    private val default = NotificationSettings()
    private val saved = mapOf<String, Any?>(FIELD_DAILY to true, FIELD_GOAL to false)

    @Test
    fun reinstallRestoresAccountSettings() {
        assertEquals(NotificationSettings(true, false), resolve("", "me", 100, saved, default))
    }

    @Test
    fun alreadySyncedInstallKeepsDeviceValue() {
        assertNull(resolve(marker("me", 100), "me", 100, saved, default))
    }

    @Test
    fun markerRevivedByBackupDoesNotBlockRestore() {
        assertEquals(NotificationSettings(true, false), resolve(marker("me", 100), "me", 200, saved, default))
    }

    @Test
    fun accountWithoutSavedSettingsKeepsLocal() {
        val local = NotificationSettings(dailyReminder = true, goalReminder = false)
        assertEquals(local, resolve("", "me", 100, null, local))
    }

    @Test
    fun onlySavedSwitchIsOverwritten() {
        val local = NotificationSettings(dailyReminder = false, goalReminder = false)
        assertEquals(
            NotificationSettings(dailyReminder = true, goalReminder = false),
            resolve("", "me", 100, mapOf(FIELD_DAILY to true), local)
        )
    }

    @Test
    fun otherAccountSettingsAreNotInherited() {
        val local = NotificationSettings(dailyReminder = true, goalReminder = false)
        assertEquals(default, resolve(marker("other", 100), "me", 100, null, local))
    }
}