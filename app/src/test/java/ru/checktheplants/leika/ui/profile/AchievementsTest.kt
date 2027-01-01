package ru.checktheplants.leika.ui.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class AchievementsTest {

    private val zone = ZoneId.of("Europe/Moscow")

    @Test
    fun monthAchievementUsesRegistrationDateAndCalendarMonths() {
        val createdAt = "2026-01-10T09:00:00Z"
        val beforeMonth = Instant.parse("2026-02-09T12:00:00Z")
        val atMonth = Instant.parse("2026-02-10T12:00:00Z")

        val before = buildProfileAchievements(createdAt, 0, 0, beforeMonth, zone)
            .first { it.id == "month" }
        assertFalse(before.unlocked)
        assertEquals(0, before.value)
        assertEquals(0, monthsWithLeyka(createdAt, beforeMonth, zone))
        
        assertEquals(100, before.progressPercent)
        assertTrue(before.progressText.contains("30 дней"))

        val after = buildProfileAchievements(createdAt, 0, 0, atMonth, zone)
            .first { it.id == "month" }
        assertTrue(after.unlocked)
        assertEquals(1, after.value)
        assertEquals(100, after.progressPercent)
        assertEquals("С «Лейкой» 1 месяц", after.progressText)
    }

    @Test
    fun monthAchievementWithoutRegistrationDateIsUnavailable() {
        val month = buildProfileAchievements(null, 0, 0, Instant.parse("2026-02-10T12:00:00Z"), zone)
            .first { it.id == "month" }
        assertFalse(month.unlocked)
        assertEquals(0, month.progressPercent)
        assertEquals("Дата регистрации недоступна", month.progressText)
    }

    @Test
    fun plantsAndWateringsProgressMatchesWebsiteTargets() {
        val now = Instant.parse("2026-02-10T12:00:00Z")
        val list = buildProfileAchievements("2026-01-10T09:00:00Z", 3, 12, now, zone)
        val plants = list.first { it.id == "plants" }
        val waterings = list.first { it.id == "waterings" }

        assertEquals(5, plants.target)
        assertEquals(3, plants.value)
        assertEquals(60, plants.progressPercent)
        assertFalse(plants.unlocked)
        assertEquals("3 из 5 растений", plants.progressText)

        assertEquals(10, waterings.target)
        assertEquals(10, waterings.value)
        assertEquals(100, waterings.progressPercent)
        assertTrue(waterings.unlocked)
        assertEquals("10 из 10 поливов", waterings.progressText)
    }

    @Test
    fun summaryAndStreakLabelsUseRussianPluralRules() {
        val now = Instant.parse("2026-02-10T12:00:00Z")
        val list = buildProfileAchievements("2026-01-10T09:00:00Z", 5, 10, now, zone)
        assertEquals("Открыто 3 из 3 достижений", achievementsSummaryText(list))
        assertEquals("Открыто 0 из 3 достижений", achievementsSummaryText(list.map { it.copy(unlocked = false) }))
        assertEquals("1 полив", streakCountLabel(1))
        assertEquals("2 полива", streakCountLabel(2))
        assertEquals("5 поливов", streakCountLabel(5))
        assertEquals("11 поливов", streakCountLabel(11))
        assertEquals("21 полив", streakCountLabel(21))
    }
}
