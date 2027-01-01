package ru.checktheplants.leika.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.credentials.CredentialManager
import androidx.credentials.CreatePublicKeyCredentialRequest
import androidx.credentials.CreatePublicKeyCredentialResponse
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import ru.checktheplants.leika.data.network.AccountDeleteRequest
import ru.checktheplants.leika.data.network.ApiClient
import ru.checktheplants.leika.data.network.ApiException
import ru.checktheplants.leika.data.network.CareActionRequest
import ru.checktheplants.leika.data.network.CareActionResponse
import ru.checktheplants.leika.data.network.CareActionsResponse
import ru.checktheplants.leika.data.network.CareScheduleResponse
import ru.checktheplants.leika.data.network.CareStreakDto
import ru.checktheplants.leika.data.network.ChatHistoryResponse
import ru.checktheplants.leika.data.network.ChatSendRequest
import ru.checktheplants.leika.data.network.ChatSendResponse
import ru.checktheplants.leika.data.network.MessageResponse
import ru.checktheplants.leika.data.network.NotificationPreferencesDto
import ru.checktheplants.leika.data.network.NotificationsResponse
import ru.checktheplants.leika.data.offline.API_CACHE_TTL_MS
import ru.checktheplants.leika.data.offline.EnqueueResult
import ru.checktheplants.leika.data.offline.OfflineStore
import ru.checktheplants.leika.data.offline.WateringSyncAction
import ru.checktheplants.leika.data.offline.canRetryWateringEntry
import ru.checktheplants.leika.data.offline.classifyWateringStatus
import ru.checktheplants.leika.data.offline.isQueueEntryStale
import ru.checktheplants.leika.data.network.PasskeyInfoDto
import ru.checktheplants.leika.data.network.PlantCreateRequest
import ru.checktheplants.leika.data.network.PlantDto
import ru.checktheplants.leika.data.network.PlantHistoryResponse
import ru.checktheplants.leika.data.network.PlantUpdateRequest
import ru.checktheplants.leika.data.network.PreferencesUpdateRequest
import ru.checktheplants.leika.data.network.ProfileUpdateRequest
import ru.checktheplants.leika.data.network.SkipRequest
import ru.checktheplants.leika.data.network.UserDto
import ru.checktheplants.leika.data.network.WaterRequest
import ru.checktheplants.leika.data.network.WateringAdviceRequest
import ru.checktheplants.leika.data.network.WateringStateDto
import ru.checktheplants.leika.data.network.HealthCheckRequest
import ru.checktheplants.leika.data.session.SessionState
import ru.checktheplants.leika.data.session.SessionManager
import java.time.Instant
import java.time.temporal.ChronoUnit

data class WaterOutcome(
    val plant: PlantDto? = null,
    val queued: Boolean = false,
    val alreadyWatered: Boolean = false
)

data class OfflineSyncResult(
    val sent: Int = 0,
    val failed: Int = 0,
    val remaining: Int = 0,
    val rejected: Int = 0
)

class LeikaRepository(
    private val api: ApiClient,
    private val sessionManager: SessionManager,
    private val offlineStore: OfflineStore
) {
    private val cacheJson = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    private fun currentUserId(): Int? =
        (sessionManager.state.value as? SessionState.Authenticated)?.user?.id

    private suspend fun <T> authed(block: suspend (String) -> T): T {
        val token = sessionManager.accessTokenOrRefresh()
            ?: throw ApiException(401, "Сессия истекла. Войдите снова.")
        return try {
            block(token)
        } catch (e: ApiException) {
            if (e.status != 401) throw e
            val fresh = sessionManager.refreshNow()
                ?: throw ApiException(401, "Сессия истекла. Войдите снова.")
            block(fresh)
        }
    }

    
    private suspend inline fun <reified T> cachedGet(key: String, path: String): T {
        val userId = currentUserId()
        return try {
            val raw = authed { api.rawGet(path, it) }
            val decoded = cacheJson.decodeFromString<T>(raw)
            if (userId != null) offlineStore.putCache(userId, key, raw)
            decoded
        } catch (e: ApiException) {
            if (e.status == 0) {
                val cached = userId?.let { offlineStore.getCache(it, key, API_CACHE_TTL_MS) }
                if (cached != null) {
                    val decoded = runCatching {
                        cacheJson.decodeFromString<T>(cached)
                    }.getOrNull()
                    if (decoded != null) return decoded
                }
            }
            throw e
        }
    }

    suspend fun plants(): List<PlantDto> {
        val id = currentUserId()
        val plants = cachedGet<List<PlantDto>>("plants", "plants")
        if (id == null) return plants
        val pending = offlineStore.pendingFor(id).mapTo(mutableSetOf()) { it.plantId }
        return plants.map { if (it.id in pending) cachedPlant(id, it.id) ?: it else it }
    }

    suspend fun plant(id: Int): PlantDto = cachedGet("plant:$id", "plants/$id")

    suspend fun createPlant(request: PlantCreateRequest): PlantDto {
        val plant = authed { api.createPlant(request, it) }
        currentUserId()?.let { upsertCachedPlant(it, plant) }
        return plant
    }

    suspend fun updatePlant(id: Int, request: PlantUpdateRequest): PlantDto {
        val plant = authed { api.updatePlant(id, request, it) }
        currentUserId()?.let { upsertCachedPlant(it, plant) }
        return plant
    }

    suspend fun deletePlant(id: Int): MessageResponse {
        val result = authed { api.deletePlant(id, it) }
        currentUserId()?.let { userId ->
            offlineStore.removeCache(userId, "plant:$id")
            updateCachedPlants(userId) { plants -> plants.filterNot { it.id == id } }
            offlineStore.removePending(userId, id)
        }
        return result
    }

    
    private fun wateringRetryAt(error: ApiException): Long =
        System.currentTimeMillis() + (error.retryAfterMs ?: 60_000L).coerceAtLeast(1_000L)

    suspend fun waterPlant(id: Int, note: String? = null): WaterOutcome {
        val userId = currentUserId()
        if (userId != null && offlineStore.pendingFor(userId).any { it.plantId == id }) {
            return WaterOutcome(plant = cachedPlant(userId, id), queued = true)
        }
        return try {
            val plant = authed { api.waterPlant(id, WaterRequest(note), it) }
            if (userId != null) {
                offlineStore.removePending(userId, id)
                upsertCachedPlant(userId, plant)
            }
            WaterOutcome(plant = plant)
        } catch (e: ApiException) {
            when {
                e.status == 409 -> WaterOutcome(
                    plant = userId?.let { cachedPlant(it, id) },
                    alreadyWatered = true
                )
                (e.status == 0 || e.status == 429) && userId != null -> {
                    val retryAt = if (e.status == 429) wateringRetryAt(e) else 0L
                    if (offlineStore.enqueueWatering(userId, id, note, retryAt) == EnqueueResult.FAILED) {
                        throw ApiException(
                            0,
                            "Не удалось сохранить отметку офлайн. Попробуйте ещё раз."
                        )
                    }
                    WaterOutcome(
                        plant = applyOptimisticWatering(userId, id),
                        queued = true
                    )
                }
                else -> throw e
            }
        }
    }

    suspend fun skipPlant(id: Int, days: Int = 1): PlantDto {
        val plant = authed { api.skipPlant(id, SkipRequest(days = days), it) }
        currentUserId()?.let { upsertCachedPlant(it, plant) }
        return plant
    }

    private suspend fun cachedPlant(userId: Int, id: Int): PlantDto? {
        val raw = offlineStore.getCache(userId, "plant:$id", API_CACHE_TTL_MS) ?: return null
        return runCatching { cacheJson.decodeFromString<PlantDto>(raw) }.getOrNull()
    }

    private suspend fun readCachedPlants(userId: Int): List<PlantDto>? {
        val raw = offlineStore.getCache(userId, "plants", API_CACHE_TTL_MS) ?: return null
        return runCatching { cacheJson.decodeFromString<List<PlantDto>>(raw) }.getOrNull()
    }

    private suspend fun updateCachedPlants(
        userId: Int,
        transform: (List<PlantDto>) -> List<PlantDto>
    ) {
        val current = readCachedPlants(userId) ?: return
        val updated = transform(current)
        offlineStore.putCache(userId, "plants", cacheJson.encodeToString(updated))
    }

    private suspend fun upsertCachedPlant(userId: Int, plant: PlantDto) {
        offlineStore.putCache(userId, "plant:${plant.id}", cacheJson.encodeToString(plant))
        updateCachedPlants(userId) { plants ->
            if (plants.any { it.id == plant.id }) {
                plants.map { if (it.id == plant.id) plant else it }
            } else {
                plants + plant
            }
        }
    }

    private suspend fun mutateCachedPlant(
        userId: Int,
        id: Int,
        transform: (PlantDto) -> PlantDto
    ): PlantDto? {
        val entry = cachedPlant(userId, id)
            ?: readCachedPlants(userId)?.firstOrNull { it.id == id }
            ?: return null
        val updated = transform(entry)
        offlineStore.putCache(userId, "plant:$id", cacheJson.encodeToString(updated))
        updateCachedPlants(userId) { plants ->
            if (plants.any { it.id == id }) {
                plants.map { if (it.id == id) updated else it }
            } else {
                plants + updated
            }
        }
        return updated
    }

    private suspend fun applyOptimisticWatering(userId: Int, id: Int): PlantDto? {
        val now = Instant.now()
        return mutateCachedPlant(userId, id) { plant ->
            val interval = (plant.watering_interval_days ?: 7).coerceAtLeast(1)
            val next = now.plus(interval.toLong(), ChronoUnit.DAYS)
            plant.copy(
                last_watered_at = now.toString(),
                next_watering_at = next.toString(),
                watering_state = (plant.watering_state ?: WateringStateDto()).copy(
                    status = "scheduled",
                    scheduled_for = next.toString(),
                    overdue = false,
                    missed = false,
                    missed_slots = 0,
                    days_late = 0,
                    hours_late = 0,
                    can_backfill = false,
                    consecutive_skips = 0
                )
            )
        }
    }

    suspend fun pendingWateringCount(): Int =
        currentUserId()?.let { offlineStore.countFor(it) } ?: 0

    
    suspend fun syncPendingWaterings(): OfflineSyncResult {
        val userId = currentUserId()
            ?: return OfflineSyncResult()
        val now = System.currentTimeMillis()
        val entries = offlineStore.pendingFor(userId)
        var sent = 0
        var failed = 0
        var rejected = 0

        suspend fun reject(entryId: Int) {
            offlineStore.removePending(userId, entryId)
            offlineStore.removeCache(userId, "plant:$entryId")
            offlineStore.removeCache(userId, "plants")
            rejected++
        }

        for (entry in entries) {
            if (currentUserId() != userId) break
            if (entry.retryAt > now) continue
            if (isQueueEntryStale(entry.createdAt, now)) {
                reject(entry.plantId)
                failed++
                continue
            }
            try {
                val plant = authed {
                    api.waterPlant(entry.plantId, WaterRequest(entry.note), it)
                }
                upsertCachedPlant(userId, plant)
                offlineStore.removePending(userId, entry.plantId)
                sent++
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                if (e.status == 429) {
                    val retryAt = wateringRetryAt(e)
                    for (pending in entries) {
                        if (pending.retryAt < retryAt) offlineStore.deferWatering(userId, pending.plantId, retryAt)
                    }
                    break
                }
                when (classifyWateringStatus(e.status)) {
                    WateringSyncAction.REMOVE -> {
                        offlineStore.removePending(userId, entry.plantId)
                        sent++
                    }
                    WateringSyncAction.DROP -> {
                        reject(entry.plantId)
                        failed++
                    }
                    WateringSyncAction.RETRY -> {
                        val attempts = offlineStore.incrementAttempt(userId, entry.plantId)
                        if (!canRetryWateringEntry(attempts)) {
                            reject(entry.plantId)
                        }
                        failed++
                    }
                }
            } catch (e: Exception) {
                val attempts = offlineStore.incrementAttempt(userId, entry.plantId)
                if (!canRetryWateringEntry(attempts)) {
                    reject(entry.plantId)
                }
                failed++
            }
        }
        return OfflineSyncResult(
            sent = sent,
            failed = failed,
            remaining = offlineStore.countFor(userId),
            rejected = rejected
        )
    }

    suspend fun plantHistory(id: Int): PlantHistoryResponse = authed { api.plantHistory(id, it) }

    suspend fun wateringHistoryTotal() = authed { api.wateringHistoryTotal(it) }

    suspend fun careActions(id: Int): CareActionsResponse = authed { api.careActions(id, it) }

    suspend fun createCareAction(id: Int, request: CareActionRequest): CareActionResponse =
        authed { api.createCareAction(id, request, it) }

    suspend fun careStreak(): CareStreakDto = cachedGet("care-streak", "users/me/care-streak")

    suspend fun careSchedule(days: Int = 90): CareScheduleResponse =
        cachedGet("care-schedule:$days", "plants/care-schedule?days=$days")

    suspend fun suggestSpecies(name: String): String? =
        authed { api.suggestSpecies(name, it).species?.trim()?.takeIf(String::isNotEmpty) }

    suspend fun wateringAdvice(
        name: String,
        species: String?,
        location: String?
    ) = authed {
        api.wateringAdvice(
            WateringAdviceRequest(name = name, species = species, location = location, mode = "recommendation"),
            it
        )
    }

    suspend fun healthCheck(id: Int, photoUrl: String) =
        authed { api.healthCheck(id, HealthCheckRequest(photoUrl = photoUrl), it) }

    suspend fun gardenShare() = authed { api.gardenShare(it) }

    suspend fun publicGarden(token: String) = api.publicGarden(token)

    suspend fun uploadPlantPhoto(imageBytes: ByteArray, mimeType: String): String {
        val response = authed { api.uploadPlantPhotos(imageBytes, mimeType, it) }
        return response.urls.firstOrNull()
            ?: throw ApiException(0, "Сервер не вернул ссылку на фото. Попробуйте ещё раз.")
    }

    suspend fun addPlantPhotos(id: Int, urls: List<String>): MessageResponse =
        authed { api.addPlantPhotos(id, urls, it) }

    suspend fun notifications(
        status: String,
        category: String = "all",
        limit: Int = 50,
        offset: Int = 0
    ): NotificationsResponse =
        authed { api.notifications(status, category, limit, offset, it) }

    suspend fun unreadCount(): Int =
        cachedGet<NotificationsResponse>(
            "notifications-unread",
            "notifications?status=all&category=all&limit=1&offset=0"
        ).unreadCount

    suspend fun markNotificationRead(id: Int): MessageResponse =
        authed { api.markNotificationRead(id, it) }

    suspend fun markNotificationClicked(id: Int): MessageResponse =
        authed { api.markNotificationClicked(id, it) }

    suspend fun markAllNotificationsRead(): MessageResponse =
        authed { api.markAllNotificationsRead(it) }

    suspend fun botChannels() = authed { api.botChannels(it) }

    suspend fun createBotLinkCode(channel: String) =
        authed { api.createBotLinkCode(channel, it) }

    suspend fun unlinkBot(channel: String): MessageResponse =
        authed { api.unlinkBot(channel, it) }

    suspend fun updateBotPreferences(channel: String, enabled: Boolean): MessageResponse =
        authed { api.updateBotPreferences(channel, enabled, it) }

    suspend fun chatHistory(sessionId: String? = null): ChatHistoryResponse =
        authed { api.chatHistory(sessionId, it) }

    suspend fun chatSessions() = authed { api.chatSessions(it) }

    suspend fun deleteChatSession(sessionId: String) =
        authed { api.deleteChatSession(sessionId, it) }

    suspend fun sendChatPhoto(
        imageBytes: ByteArray,
        mimeType: String,
        sessionId: String?,
        message: String?
    ) = authed { api.sendChatPhoto(imageBytes, mimeType, sessionId, message, it) }

    suspend fun sendChat(message: String, sessionId: String?): ChatSendResponse =
        authed { api.sendChat(ChatSendRequest(message = message, sessionId = sessionId), it) }

    suspend fun updateProfile(request: ProfileUpdateRequest): UserDto {
        val user = authed { api.updateProfile(request, it) }
        sessionManager.updateUser(user)
        return user
    }

    suspend fun notificationPreferences(): NotificationPreferencesDto =
        authed { api.notificationPreferences(it) }

    suspend fun updateNotificationPreferences(request: PreferencesUpdateRequest): NotificationPreferencesDto =
        authed { api.updateNotificationPreferences(request, it) }

    suspend fun exportData(): String = authed { api.exportData(it) }

    suspend fun deleteAccount(password: String): MessageResponse {
        val result = authed { api.deleteAccount(AccountDeleteRequest(password, "УДАЛИТЬ"), it) }
        sessionManager.closeSession()
        return result
    }

    suspend fun passkeys(): List<PasskeyInfoDto> = authed { api.passkeys(it) }

    suspend fun deletePasskey(id: Int): MessageResponse = authed { api.deletePasskey(id, it) }

    @RequiresApi(Build.VERSION_CODES.P)
    @SuppressLint("PublicKeyCredential")
    suspend fun registerPasskey(context: Context, deviceName: String): String {
        val start: JsonObject = authed { api.passkeyRegisterStart(it) }
        val key = start["_key"]?.jsonPrimitive?.contentOrNull
            ?: throw ApiException(0, "Сервер не вернул ключ проверки. Попробуйте ещё раз.")
        val requestJson = JsonObject(start.filterKeys { it != "_key" }).toString()
        val manager = CredentialManager.create(context)
        val response = manager.createCredential(
            context,
            CreatePublicKeyCredentialRequest(requestJson)
        )
        val credential = response as? CreatePublicKeyCredentialResponse
            ?: throw IllegalStateException("Устройство вернуло неподдерживаемый тип ключа доступа.")
        val result = authed {
            api.passkeyRegisterFinish(key, credential.registrationResponseJson, deviceName, it)
        }
        return result.message ?: "Ключ доступа создан."
    }
}
