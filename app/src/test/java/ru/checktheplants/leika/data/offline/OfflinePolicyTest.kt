package ru.checktheplants.leika.data.offline

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflinePolicyTest {

    @Test
    fun cacheAndQueueLimitsMatchWebsite() {
        assertEquals(12 * 60 * 60 * 1000L, API_CACHE_TTL_MS)
        assertEquals(7 * 24 * 60 * 60 * 1000L, WATERING_QUEUE_TTL_MS)
        assertEquals(5, WATERING_QUEUE_MAX_ATTEMPTS)
    }

    @Test
    fun wateringStatusClassificationFollowsWebsiteQueueRules() {
        assertEquals(WateringSyncAction.REMOVE, classifyWateringStatus(200))
        assertEquals(WateringSyncAction.REMOVE, classifyWateringStatus(204))
        assertEquals(WateringSyncAction.REMOVE, classifyWateringStatus(409))
        assertEquals(WateringSyncAction.RETRY, classifyWateringStatus(401))
        assertEquals(WateringSyncAction.RETRY, classifyWateringStatus(429))
        assertEquals(WateringSyncAction.RETRY, classifyWateringStatus(408))
        assertEquals(WateringSyncAction.RETRY, classifyWateringStatus(500))
        assertEquals(WateringSyncAction.RETRY, classifyWateringStatus(503))
        assertEquals(WateringSyncAction.RETRY, classifyWateringStatus(0))
        assertEquals(WateringSyncAction.RETRY, classifyWateringStatus(302))
        assertEquals(WateringSyncAction.DROP, classifyWateringStatus(400))
        assertEquals(WateringSyncAction.DROP, classifyWateringStatus(404))
        assertEquals(WateringSyncAction.DROP, classifyWateringStatus(422))
    }

    @Test
    fun queueDropsAfterFiveAttempts() {
        assertEquals(1, nextWateringAttempts(0))
        assertEquals(5, nextWateringAttempts(4))
        assertEquals(1, nextWateringAttempts(-1))
        assertTrue(canRetryWateringEntry(0))
        assertTrue(canRetryWateringEntry(4))
        assertFalse(canRetryWateringEntry(5))
    }

    @Test
    fun queueEntryExpiresAfterSevenDays() {
        val now = 1_000_000_000_000L
        assertFalse(isQueueEntryStale(now - WATERING_QUEUE_TTL_MS, now))
        assertTrue(isQueueEntryStale(now - WATERING_QUEUE_TTL_MS - 1, now))
        assertFalse(isQueueEntryStale(0, now))
        assertTrue(isQueueEntryStale(now - 11, now, ttlMs = 10))
    }
}
