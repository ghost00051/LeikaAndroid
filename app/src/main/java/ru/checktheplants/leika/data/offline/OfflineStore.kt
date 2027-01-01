package ru.checktheplants.leika.data.offline

import android.annotation.SuppressLint
import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PendingWatering(
    val plantId: Int,
    val userId: Int,
    val note: String? = null,
    val createdAt: Long,
    val attempts: Int = 0,
    val retryAt: Long = 0L
)

@Serializable
private data class CacheEnvelope(
    val savedAt: Long,
    val body: String
)

enum class EnqueueResult {
    ADDED,
    ALREADY_PENDING,
    FAILED
}


class OfflineStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }
    private val queueMutex = Mutex()

    private val _pending = MutableStateFlow(loadQueue())
    val pending: StateFlow<List<PendingWatering>> = _pending.asStateFlow()

    private fun loadQueue(): List<PendingWatering> = runCatching {
        val raw = prefs.getString(KEY_QUEUE, null) ?: return@runCatching emptyList()
        json.decodeFromString<List<PendingWatering>>(raw)
    }.getOrDefault(emptyList()).filter { it.plantId > 0 && it.userId > 0 }

    @SuppressLint("UseKtx")
    private suspend fun persistQueue(entries: List<PendingWatering>): Boolean =
        withContext(Dispatchers.IO) {
            prefs.edit()
                .putString(KEY_QUEUE, json.encodeToString(entries))
                .commit()
        }

    suspend fun enqueueWatering(userId: Int, plantId: Int, note: String?, retryAt: Long = 0L): EnqueueResult =
        queueMutex.withLock {
            val queue = _pending.value
            if (queue.any { it.userId == userId && it.plantId == plantId }) {
                return@withLock EnqueueResult.ALREADY_PENDING
            }
            val entry = PendingWatering(
                plantId = plantId,
                userId = userId,
                note = note?.takeIf { it.isNotBlank() },
                retryAt = retryAt,
                createdAt = System.currentTimeMillis()
            )
            val updated = queue + entry
            val saved = persistQueue(updated)
            if (saved) _pending.value = updated
            if (saved) EnqueueResult.ADDED else EnqueueResult.FAILED
        }

    suspend fun removePending(userId: Int, plantId: Int) {
        queueMutex.withLock {
            val updated = _pending.value.filterNot { it.userId == userId && it.plantId == plantId }
            if (updated.size == _pending.value.size) return@withLock
            if (persistQueue(updated)) _pending.value = updated
        }
    }

    suspend fun deferWatering(userId: Int, plantId: Int, retryAt: Long) = queueMutex.withLock {
        val updated = _pending.value.map {
            if (it.userId == userId && it.plantId == plantId) it.copy(retryAt = retryAt) else it
        }
        if (persistQueue(updated)) _pending.value = updated
    }

    
    suspend fun incrementAttempt(userId: Int, plantId: Int): Int = queueMutex.withLock {
        val queue = _pending.value
        val entry = queue.firstOrNull { it.userId == userId && it.plantId == plantId }
            ?: return@withLock 0
        val attempts = nextWateringAttempts(entry.attempts)
        val updated = if (!canRetryWateringEntry(attempts)) {
            queue.filterNot { it.userId == userId && it.plantId == plantId }
        } else {
            queue.map {
                if (it.userId == userId && it.plantId == plantId) it.copy(attempts = attempts) else it
            }
        }
        if (persistQueue(updated)) _pending.value = updated
        attempts
    }

    suspend fun pendingFor(userId: Int): List<PendingWatering> =
        queueMutex.withLock { _pending.value.filter { it.userId == userId } }

    suspend fun countFor(userId: Int): Int =
        queueMutex.withLock { _pending.value.count { it.userId == userId } }

    suspend fun putCache(
        userId: Int,
        key: String,
        body: String,
        now: Long = System.currentTimeMillis()
    ) {
        val envelope = json.encodeToString(CacheEnvelope(savedAt = now, body = body))
        withContext(Dispatchers.IO) {
            prefs.edit { putString(cacheKey(userId, key), envelope) }
        }
    }

    suspend fun getCache(
        userId: Int,
        key: String,
        ttlMs: Long,
        now: Long = System.currentTimeMillis()
    ): String? = withContext(Dispatchers.IO) {
        val raw = prefs.getString(cacheKey(userId, key), null) ?: return@withContext null
        val envelope = runCatching { json.decodeFromString<CacheEnvelope>(raw) }.getOrNull()
            ?: return@withContext null
        if (ttlMs <= 0L || now - envelope.savedAt > ttlMs) {
            prefs.edit { remove(cacheKey(userId, key)) }
            return@withContext null
        }
        envelope.body
    }

    suspend fun removeCache(userId: Int, key: String) {
        withContext(Dispatchers.IO) {
            prefs.edit { remove(cacheKey(userId, key)) }
        }
    }

    private fun cacheKey(userId: Int, key: String): String = "cache_${userId}_$key"

    private companion object {
        const val PREFS_NAME = "leika_offline"
        const val KEY_QUEUE = "watering_queue_v1"
    }
}
