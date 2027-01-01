package ru.checktheplants.leika.notifications

import ru.checktheplants.leika.data.network.NotificationPreferencesDto
import ru.checktheplants.leika.data.network.NotificationDto
import java.time.ZonedDateTime

const val CHANNEL_WATERING = "leika_watering"
const val CHANNEL_CARE = "leika_care"
const val CHANNEL_GARDEN = "leika_garden"
const val CHANNEL_GENERAL = "leika_general"

const val DEFAULT_QUIET_START_MINUTES = 22 * 60
const val DEFAULT_QUIET_END_MINUTES = 8 * 60

enum class NotificationKind(val channelId: String) {
    WATERING(CHANNEL_WATERING),
    CARE(CHANNEL_CARE),
    GARDEN(CHANNEL_GARDEN),
    GENERAL(CHANNEL_GENERAL)
}

fun notificationKind(type: String?): NotificationKind = when (type) {
    "watering_due", "watering_day_before", "morning_summary", "weekly_recap" ->
        NotificationKind.WATERING
    "care_reminder", "care_tip" -> NotificationKind.CARE
    "garden_view" -> NotificationKind.GARDEN
    else -> NotificationKind.GENERAL
}


fun parseClockMinutes(value: String?, fallback: Int): Int {
    val match = value?.trim()?.let { Regex("^([01]\\d|2[0-3]):([0-5]\\d)$").matchEntire(it) }
        ?: return fallback
    return match.groupValues[1].toInt() * 60 + match.groupValues[2].toInt()
}


fun isMinuteInQuietWindow(
    minuteOfDay: Int,
    enabled: Boolean,
    start: String? = null,
    end: String? = null
): Boolean {
    if (!enabled) return false
    if (minuteOfDay !in 0 until 24 * 60) return false
    val startMinutes = parseClockMinutes(start, DEFAULT_QUIET_START_MINUTES)
    val endMinutes = parseClockMinutes(end, DEFAULT_QUIET_END_MINUTES)
    if (startMinutes == endMinutes) return false
    return if (startMinutes < endMinutes) {
        minuteOfDay in startMinutes until endMinutes
    } else {
        minuteOfDay >= startMinutes || minuteOfDay < endMinutes
    }
}

fun isQuietTime(now: ZonedDateTime, prefs: NotificationPreferencesDto?): Boolean {
    if (prefs?.quiet_hours_enabled != true) return false
    return isMinuteInQuietWindow(
        minuteOfDay = now.hour * 60 + now.minute,
        enabled = true,
        start = prefs.quiet_hours_start,
        end = prefs.quiet_hours_end
    )
}


fun shouldNotifyByPreferences(
    type: String?,
    prefs: NotificationPreferencesDto?
): Boolean = when (type) {
    "morning_summary" -> prefs?.morning_summary_enabled == true
    "weekly_recap" -> prefs?.weekly_recap_enabled != false
    "care_tip", "care_reminder" -> prefs?.care_advice_enabled != false
    else -> true
}


fun freshNotifications(
    items: List<NotificationDto>,
    lastNotifiedId: Int?,
    prefs: NotificationPreferencesDto?
): List<NotificationDto> {
    if (lastNotifiedId == null) return emptyList()
    return items.filter {
        it.id > lastNotifiedId &&
            it.read_at == null &&
            shouldNotifyByPreferences(it.type, prefs)
    }.sortedBy { it.id }
}

fun pluralizeNotifications(count: Int): String {
    val value = kotlin.math.abs(count)
    val lastTwo = value % 100
    val last = value % 10
    return when {
        last == 1 && lastTwo != 11 -> "$value уведомление"
        last in 2..4 && lastTwo !in 12..14 -> "$value уведомления"
        else -> "$value уведомлений"
    }
}
