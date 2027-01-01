package ru.checktheplants.leika.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.checktheplants.leika.data.network.NotificationPreferencesDto
import ru.checktheplants.leika.data.network.NotificationDto
import java.time.ZoneId
import java.time.ZonedDateTime

class NotificationRulesTest {

    private val zone = ZoneId.of("Europe/Moscow")

    @Test
    fun quietHoursWindowMatchesBackendAndWrapsMidnight() {
        assertEquals(22 * 60, parseClockMinutes("22:00", 0))
        assertEquals(8 * 60, parseClockMinutes("08:00", 0))
        assertEquals(22 * 60, parseClockMinutes("25:00", 22 * 60))
        assertEquals(22 * 60, parseClockMinutes(null, 22 * 60))

        assertTrue(isMinuteInQuietWindow(22 * 60, true, "22:00", "08:00"))
        assertTrue(isMinuteInQuietWindow(23 * 60 + 59, true, "22:00", "08:00"))
        assertTrue(isMinuteInQuietWindow(0, true, "22:00", "08:00"))
        assertTrue(isMinuteInQuietWindow(7 * 60 + 59, true, "22:00", "08:00"))
        assertFalse(isMinuteInQuietWindow(8 * 60, true, "22:00", "08:00"))
        assertFalse(isMinuteInQuietWindow(21 * 60 + 59, true, "22:00", "08:00"))

        assertTrue(isMinuteInQuietWindow(10 * 60, true, "10:00", "12:00"))
        assertFalse(isMinuteInQuietWindow(12 * 60, true, "10:00", "12:00"))
        assertFalse(isMinuteInQuietWindow(10 * 60, false, "10:00", "12:00"))
        assertFalse(isMinuteInQuietWindow(10 * 60, true, "10:00", "10:00"))
    }

    @Test
    fun isQuietTimeUsesUserZoneAndPreferences() {
        val prefs = NotificationPreferencesDto(
            quiet_hours_enabled = true,
            quiet_hours_start = "22:00",
            quiet_hours_end = "08:00"
        )
        val atNight = ZonedDateTime.of(2027, 1, 1, 23, 30, 0, 0, zone)
        val atMorning = ZonedDateTime.of(2027, 1, 2, 8, 0, 0, 0, zone)
        assertTrue(isQuietTime(atNight, prefs))
        assertFalse(isQuietTime(atMorning, prefs))
        assertFalse(isQuietTime(atNight, prefs.copy(quiet_hours_enabled = false)))
    }

    @Test
    fun notificationPreferencesFilterTypesLikeBackend() {
        val digest = NotificationPreferencesDto(
            morning_summary_enabled = true,
            care_advice_enabled = false,
            weekly_recap_enabled = false
        )
        assertTrue(shouldNotifyByPreferences("morning_summary", digest))
        assertFalse(shouldNotifyByPreferences("weekly_recap", digest))
        assertFalse(shouldNotifyByPreferences("care_tip", digest))
        assertFalse(shouldNotifyByPreferences("care_reminder", digest))
        assertTrue(shouldNotifyByPreferences("watering_due", digest))
        assertTrue(shouldNotifyByPreferences("garden_view", digest))

        val perPlant = digest.copy(
            morning_summary_enabled = false,
            care_advice_enabled = true,
            weekly_recap_enabled = true
        )
        assertFalse(shouldNotifyByPreferences("morning_summary", perPlant))
        assertTrue(shouldNotifyByPreferences("weekly_recap", perPlant))
        assertTrue(shouldNotifyByPreferences("care_tip", perPlant))
    }

    @Test
    fun channelsAndPluralsMatchNotificationTypes() {
        assertEquals(CHANNEL_WATERING, notificationKind("watering_due").channelId)
        assertEquals(CHANNEL_WATERING, notificationKind("morning_summary").channelId)
        assertEquals(CHANNEL_CARE, notificationKind("care_tip").channelId)
        assertEquals(CHANNEL_GARDEN, notificationKind("garden_view").channelId)
        assertEquals(CHANNEL_GENERAL, notificationKind("unknown").channelId)

        assertEquals("1 уведомление", pluralizeNotifications(1))
        assertEquals("2 уведомления", pluralizeNotifications(2))
        assertEquals("5 уведомлений", pluralizeNotifications(5))
        assertEquals("11 уведомлений", pluralizeNotifications(11))
        assertEquals("21 уведомление", pluralizeNotifications(21))
    }

    @Test
    fun freshNotificationsSkipsOldReadAndDisabledTypes() {
        val prefs = NotificationPreferencesDto(
            morning_summary_enabled = false,
            care_advice_enabled = false,
            weekly_recap_enabled = true
        )
        val items = listOf(
            NotificationDto(id = 5, type = "watering_due", read_at = "2027-01-01T00:00:00Z"),
            NotificationDto(id = 6, type = "care_tip"),
            NotificationDto(id = 7, type = "garden_view"),
            NotificationDto(id = 8, type = "watering_due", read_at = "2027-01-01T00:00:00Z"),
            NotificationDto(id = 9, type = "watering_due")
        )
        assertEquals(listOf(7, 9), freshNotifications(items, 5, prefs).map { it.id })
        assertEquals(emptyList<Int>(), freshNotifications(items, null, prefs).map { it.id })
        assertEquals(emptyList<Int>(), freshNotifications(items, 9, prefs).map { it.id })
    }
}
