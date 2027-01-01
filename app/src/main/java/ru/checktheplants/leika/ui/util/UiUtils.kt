package ru.checktheplants.leika.ui.util

import ru.checktheplants.leika.data.network.ApiException
import ru.checktheplants.leika.data.network.PlantDto
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

private val monthsGenitive = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря"
)

fun Throwable.userMessage(fallback: String = "Что-то пошло не так. Попробуйте ещё раз."): String =
    when (this) {
        is ApiException -> message?.takeIf { it.isNotBlank() } ?: fallback
        is kotlinx.serialization.SerializationException -> "Не удалось прочитать ответ сервера. Попробуйте позже."
        else -> fallback
    }

fun formatIsoDate(iso: String?, withTime: Boolean = true): String {
    if (iso.isNullOrBlank()) return "—"
    return runCatching {
        val zoned = Instant.parse(iso).atZone(ZoneId.systemDefault())
        val date = "${zoned.dayOfMonth} ${monthsGenitive[zoned.monthValue - 1]}"
        if (withTime) {
            "$date, ${String.format(Locale.ROOT, "%02d:%02d", zoned.hour, zoned.minute)}"
        } else {
            date
        }
    }.getOrDefault("—")
}

enum class PlantTone { Normal, Due, Missed, Paused }

fun plantTone(plant: PlantDto): PlantTone {
    val state = plant.watering_state ?: return PlantTone.Normal
    return when (state.status) {
        "due_today" -> PlantTone.Due
        "missed" -> PlantTone.Missed
        "paused" -> PlantTone.Paused
        else -> PlantTone.Normal
    }
}

fun plantStatusText(plant: PlantDto): String {
    val state = plant.watering_state
    return when (state?.status) {
        "due_today" -> "Полив сегодня"
        "missed" -> when {
            state.reminders_paused -> "Напоминания на паузе"
            state.days_late > 0 -> "Просрочен на ${state.days_late} ${daysWord(state.days_late)}"
            else -> "Полив просрочен"
        }
        "paused" -> "Напоминания на паузе"
        "scheduled" -> "Следующий полив: ${formatIsoDate(state.scheduled_for ?: plant.next_watering_at, false)}"
        else -> if (plant.next_watering_at.isNullOrBlank()) {
            "Полив не запланирован"
        } else {
            "Следующий полив: ${formatIsoDate(plant.next_watering_at, false)}"
        }
    }
}

fun daysWord(count: Int): String {
    val mod10 = count % 10
    val mod100 = count % 100
    return when {
        mod10 == 1 && mod100 != 11 -> "день"
        mod10 in 2..4 && mod100 !in 12..14 -> "дня"
        else -> "дней"
    }
}

fun timeOfDayLabel(value: String?): String = when (value) {
    "morning" -> "Утро"
    "day" -> "День"
    "evening" -> "Вечер"
    else -> "Утро"
}

fun careActionTitle(code: String): String = when (code) {
    "fertilize" -> "Подкормка"
    "spray" -> "Опрыскивание"
    "leaf_clean" -> "Протирание листьев"
    "rotate" -> "Поворот к свету"
    "pest_check" -> "Осмотр на вредителей"
    "humidity_support" -> "Влажность воздуха"
    else -> code
}

private const val MEDIA_BASE = "https://server.checktheplants.ru"

fun plantPhotoUrl(plant: PlantDto): String? {
    val photo = plant.photos.firstOrNull() ?: return null
    val raw = photo.thumb_url?.takeIf { it.isNotBlank() }
        ?: photo.url?.takeIf { it.isNotBlank() }
        ?: return null
    return if (raw.startsWith("http://") || raw.startsWith("https://")) {
        raw
    } else {
        MEDIA_BASE + if (raw.startsWith("/")) raw else "/$raw"
    }
}

fun absoluteMediaUrl(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    return if (raw.startsWith("http://") || raw.startsWith("https://")) {
        raw
    } else {
        MEDIA_BASE + if (raw.startsWith("/")) raw else "/$raw"
    }
}
