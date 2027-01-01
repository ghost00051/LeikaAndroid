package ru.checktheplants.leika.ui.profile

import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt


data class AchievementUi(
    val id: String,
    val icon: String,
    val title: String,
    val value: Int,
    val target: Int,
    val unlocked: Boolean,
    val progressPercent: Int,
    val progressText: String
)

private const val MONTH_WITH_LEYKA_TARGET = 1
private const val MONTH_WITH_LEYKA_DAYS = 30
private const val PLANTS_ACHIEVEMENT_TARGET = 5
private const val WATERINGS_ACHIEVEMENT_TARGET = 10
private const val DAY_MS = 24 * 60 * 60 * 1000L

fun pluralRu(count: Int, one: String, few: String, many: String): String {
    val value = abs(count)
    val lastTwo = value % 100
    val last = value % 10
    return when {
        last == 1 && lastTwo != 11 -> one
        last in 2..4 && lastTwo !in 12..14 -> few
        else -> many
    }
}

private fun readCount(value: Int?): Int = (value ?: 0).coerceAtLeast(0)

private fun parseInstant(value: String?): Instant? {
    if (value.isNullOrBlank()) return null
    return runCatching { OffsetDateTime.parse(value).toInstant() }.getOrNull()
        ?: runCatching { Instant.parse(value) }.getOrNull()
}

fun monthsWithLeyka(createdAt: String?, now: Instant, zone: ZoneId): Int? {
    val start = parseInstant(createdAt) ?: return null
    if (now.isBefore(start)) return 0
    val startDate = start.atZone(zone).toLocalDate()
    val currentDate = now.atZone(zone).toLocalDate()
    if (currentDate.isBefore(startDate)) return 0
    return ChronoUnit.MONTHS.between(startDate, currentDate).coerceAtLeast(0L).toInt()
}

fun daysWithLeyka(createdAt: String?, now: Instant): Int? {
    val start = parseInstant(createdAt) ?: return null
    return (Duration.between(start, now).toMillis().coerceAtLeast(0L) / DAY_MS).toInt()
}

private fun percentOf(value: Int, target: Int): Int {
    if (target <= 0) return 0
    return (value * 100.0 / target).roundToInt().coerceIn(0, 100)
}

private fun monthProgressText(months: Int?, days: Int?): String {
    if (months == null || days == null) return "Дата регистрации недоступна"
    if (months >= MONTH_WITH_LEYKA_TARGET) {
        return "С «Лейкой» $months ${pluralRu(months, "месяц", "месяца", "месяцев")}"
    }
    if (days <= 0) return "Первый день с «Лейкой»"
    return "С «Лейкой» $days ${pluralRu(days, "день", "дня", "дней")} · цель — месяц"
}

fun buildProfileAchievements(
    createdAt: String?,
    plantCount: Int?,
    wateringCount: Int?,
    now: Instant = Instant.now(),
    zone: ZoneId = ZoneId.systemDefault()
): List<AchievementUi> {
    val plants = readCount(plantCount)
    val waterings = readCount(wateringCount)
    val months = monthsWithLeyka(createdAt, now, zone)
    val days = daysWithLeyka(createdAt, now)
    val monthValue = if (months != null && days != null) {
        minOf(months, MONTH_WITH_LEYKA_TARGET)
    } else {
        0
    }
    val monthPercent = when {
        months == null || days == null -> 0
        months >= MONTH_WITH_LEYKA_TARGET -> 100
        else -> percentOf(days, MONTH_WITH_LEYKA_DAYS)
    }

    return listOf(
        AchievementUi(
            id = "month",
            icon = "calendar",
            title = "Месяц с «Лейкой»",
            value = monthValue,
            target = MONTH_WITH_LEYKA_TARGET,
            unlocked = months != null && days != null && months >= MONTH_WITH_LEYKA_TARGET,
            progressPercent = monthPercent,
            progressText = monthProgressText(months, days)
        ),
        AchievementUi(
            id = "plants",
            icon = "leaf",
            title = "$PLANTS_ACHIEVEMENT_TARGET растений",
            value = minOf(plants, PLANTS_ACHIEVEMENT_TARGET),
            target = PLANTS_ACHIEVEMENT_TARGET,
            unlocked = plants >= PLANTS_ACHIEVEMENT_TARGET,
            progressPercent = percentOf(plants, PLANTS_ACHIEVEMENT_TARGET),
            progressText = "${minOf(plants, PLANTS_ACHIEVEMENT_TARGET)} из $PLANTS_ACHIEVEMENT_TARGET растений"
        ),
        AchievementUi(
            id = "waterings",
            icon = "waterings",
            title = "$WATERINGS_ACHIEVEMENT_TARGET поливов",
            value = minOf(waterings, WATERINGS_ACHIEVEMENT_TARGET),
            target = WATERINGS_ACHIEVEMENT_TARGET,
            unlocked = waterings >= WATERINGS_ACHIEVEMENT_TARGET,
            progressPercent = percentOf(waterings, WATERINGS_ACHIEVEMENT_TARGET),
            progressText = "${minOf(waterings, WATERINGS_ACHIEVEMENT_TARGET)} из $WATERINGS_ACHIEVEMENT_TARGET поливов"
        )
    )
}

fun achievementsSummaryText(achievements: List<AchievementUi>): String {
    val total = achievements.size
    val unlocked = achievements.count { it.unlocked }
    return "Открыто $unlocked из $total ${pluralRu(total, "достижения", "достижений", "достижений")}"
}

fun streakCountLabel(count: Int): String {
    val value = count.coerceAtLeast(0)
    return "$value ${pluralRu(value, "полив", "полива", "поливов")}"
}
