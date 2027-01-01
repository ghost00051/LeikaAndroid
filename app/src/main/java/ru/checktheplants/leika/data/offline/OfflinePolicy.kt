package ru.checktheplants.leika.data.offline


const val API_CACHE_TTL_MS = 12 * 60 * 60 * 1000L
const val WATERING_QUEUE_TTL_MS = 7 * 24 * 60 * 60 * 1000L
const val WATERING_QUEUE_MAX_ATTEMPTS = 5

enum class WateringSyncAction {
    REMOVE,
    DROP,
    RETRY
}

fun classifyWateringStatus(status: Int): WateringSyncAction = when {
    status in 200..299 || status == 409 -> WateringSyncAction.REMOVE
    status == 401 || status == 408 || status == 429 -> WateringSyncAction.RETRY
    status in 400..499 -> WateringSyncAction.DROP
    else -> WateringSyncAction.RETRY
}

fun nextWateringAttempts(attempts: Int): Int =
    if (attempts < 0) 1 else attempts + 1

fun canRetryWateringEntry(attempts: Int): Boolean =
    attempts < WATERING_QUEUE_MAX_ATTEMPTS

fun isQueueEntryStale(
    createdAt: Long,
    now: Long,
    ttlMs: Long = WATERING_QUEUE_TTL_MS
): Boolean {
    if (createdAt <= 0L || ttlMs <= 0L) return false
    return now - createdAt > ttlMs
}
