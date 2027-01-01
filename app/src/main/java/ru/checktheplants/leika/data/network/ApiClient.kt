package ru.checktheplants.leika.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import ru.checktheplants.leika.BuildConfig
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit


class ApiException(
    val status: Int,
    message: String,
    val code: String? = null,
    val retryAfterMs: Long? = null
) : Exception(message)


class ApiClient(private val baseUrl: String) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun login(request: LoginRequest): AuthResponse =
        post("users/login", request)

    suspend fun register(request: RegisterRequest): AuthResponse =
        post("users/registration", request)

    suspend fun refresh(refreshToken: String): AuthResponse =
        post("mobile/auth/refresh", RefreshRequest(refreshToken))

    suspend fun logout(refreshToken: String) {
        post<LogoutRequest, MessageResponse>("mobile/auth/logout", LogoutRequest(refreshToken))
    }

    suspend fun me(accessToken: String): UserDto =
        get("users/me", accessToken)

    suspend fun requestPasswordReset(email: String): MessageResponse =
        post("users/password-reset/request", PasswordResetRequest(email = email, platform = "android"))

    suspend fun verifyResetToken(token: String): VerifyResetResponse =
        get("users/password-reset/verify?token=${encode(token)}")

    suspend fun confirmPasswordReset(token: String, password: String): MessageResponse =
        post(
            "users/password-reset/confirm",
            PasswordResetConfirmRequest(token = token, password = password)
        )

    suspend fun passkeyLoginStart(email: String?): PasskeyLoginStartResponse =
        post(
            "users/passkey/login/start",
            PasskeyLoginStartRequest(email = email?.trim()?.takeIf { it.isNotEmpty() })
        )

    
    suspend fun passkeyLoginFinish(
        key: String,
        assertionJson: String,
        rememberMe: Boolean
    ): AuthResponse {
        val assertion = json.parseToJsonElement(assertionJson)
        val fields = linkedMapOf<String, kotlinx.serialization.json.JsonElement>()
        fields.putAll(assertion.jsonObject)
        fields["_key"] = kotlinx.serialization.json.JsonPrimitive(key)
        fields["rememberMe"] = kotlinx.serialization.json.JsonPrimitive(rememberMe)
        return postJsonBody(
            "users/passkey/login/finish",
            kotlinx.serialization.json.JsonObject(fields).toString()
        )
    }

    suspend fun plants(token: String): List<PlantDto> = get("plants", token)

    
    suspend fun rawGet(path: String, token: String): String = getRaw(path, token)

    suspend fun plant(id: Int, token: String): PlantDto = get("plants/$id", token)

    suspend fun createPlant(request: PlantCreateRequest, token: String): PlantDto =
        post("plants", request, token)

    suspend fun updatePlant(id: Int, request: PlantUpdateRequest, token: String): PlantDto =
        put("plants/$id", request, token)

    suspend fun deletePlant(id: Int, token: String): MessageResponse =
        delete("plants/$id", token)

    suspend fun waterPlant(id: Int, request: WaterRequest, token: String): PlantDto =
        post("plants/$id/water", request, token)

    suspend fun skipPlant(id: Int, request: SkipRequest, token: String): PlantDto =
        post("plants/$id/skip", request, token)

    suspend fun plantHistory(id: Int, token: String): PlantHistoryResponse =
        get("plants/$id/history?limit=50", token)

    suspend fun wateringHistoryTotal(token: String): WateringHistoryTotalResponse =
        get("plants/history?limit=1&offset=0", token)

    suspend fun careActions(id: Int, token: String): CareActionsResponse =
        get("plants/$id/care-actions?limit=50", token)

    suspend fun createCareAction(id: Int, request: CareActionRequest, token: String): CareActionResponse =
        post("plants/$id/care-actions", request, token)

    suspend fun careStreak(token: String): CareStreakDto =
        get("users/me/care-streak", token)

    suspend fun careSchedule(days: Int, token: String): CareScheduleResponse =
        get("plants/care-schedule?days=$days", token)

    suspend fun suggestSpecies(name: String, token: String): SpeciesSuggestion =
        post("plants/suggest-species", mapOf("name" to name), token)

    suspend fun wateringAdvice(request: WateringAdviceRequest, token: String): WateringAdviceResponse =
        post("plants/watering-advice", request, token)

    suspend fun healthCheck(id: Int, request: HealthCheckRequest, token: String): HealthCheckResponse =
        post("plants/$id/health-check", request, token)

    suspend fun gardenShare(token: String): GardenShareResponse =
        post("garden/share", EmptyBody(), token)

    suspend fun publicGarden(token: String): PublicGardenResponse =
        get("garden/$token")

    suspend fun addPlantPhotos(id: Int, urls: List<String>, token: String): MessageResponse =
        post("plants/$id/photos", AddPlantPhotosRequest(urls), token)

    suspend fun uploadPlantPhotos(
        imageBytes: ByteArray,
        mimeType: String,
        token: String
    ): UploadResponse = withContext(Dispatchers.IO) {
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "photos",
                "plant.jpg",
                imageBytes.toRequestBody(mimeType.toMediaTypeOrNull())
            )
            .build()
        val request = Request.Builder()
            .url(url("upload"))
            .commonHeaders()
            .header("Authorization", "Bearer $token")
            .post(multipart)
            .build()
        execute(request)
    }

    suspend fun notifications(
        status: String,
        category: String,
        limit: Int,
        offset: Int,
        token: String
    ): NotificationsResponse =
        get("notifications?status=$status&category=$category&limit=$limit&offset=$offset", token)

    suspend fun botChannels(token: String): BotChannelsResponse = get("bots", token)

    suspend fun createBotLinkCode(channel: String, token: String): BotLinkCodeResponse =
        post("bots/link-code", BotLinkCodeRequest(channel), token)

    suspend fun unlinkBot(channel: String, token: String): MessageResponse =
        post("bots/unlink", BotUnlinkRequest(channel), token)

    suspend fun updateBotPreferences(
        channel: String,
        enabled: Boolean,
        token: String
    ): MessageResponse = patch("bots/preferences", BotPreferencesRequest(channel, enabled), token)

    suspend fun markNotificationRead(id: Int, token: String): MessageResponse =
        patch("notifications/$id/read", EmptyBody(), token)

    suspend fun markNotificationClicked(id: Int, token: String): MessageResponse =
        post("notifications/$id/click", EmptyBody(), token)

    suspend fun markAllNotificationsRead(token: String): MessageResponse =
        patch("notifications/read-all", EmptyBody(), token)

    suspend fun chatHistory(sessionId: String?, token: String): ChatHistoryResponse =
        get("chat/history" + (sessionId?.let { "?sessionId=$it" } ?: ""), token)

    suspend fun chatSessions(token: String): ChatSessionsResponse =
        get("chat/sessions", token)

    suspend fun deleteChatSession(sessionId: String, token: String): MessageResponse =
        deleteWithBody("chat/history", ChatClearRequest(sessionId), token)

    suspend fun sendChatPhoto(
        imageBytes: ByteArray,
        mimeType: String,
        sessionId: String?,
        message: String?,
        token: String
    ): ChatSendResponse = withContext(Dispatchers.IO) {
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "photo",
                "photo.jpg",
                imageBytes.toRequestBody(mimeType.toMediaTypeOrNull())
            )
            .apply {
                if (!sessionId.isNullOrBlank()) addFormDataPart("sessionId", sessionId)
                if (!message.isNullOrBlank()) addFormDataPart("message", message)
            }
            .build()
        val request = Request.Builder()
            .url(url("chat/photo"))
            .commonHeaders()
            .header("Authorization", "Bearer $token")
            .post(multipart)
            .build()
        execute(request)
    }

    suspend fun sendChat(request: ChatSendRequest, token: String): ChatSendResponse =
        post("chat/chat", request, token)

    suspend fun updateProfile(request: ProfileUpdateRequest, token: String): UserDto =
        patch("users/me", request, token)

    suspend fun notificationPreferences(token: String): NotificationPreferencesDto =
        get("users/me/notification-preferences", token)

    suspend fun updateNotificationPreferences(
        request: PreferencesUpdateRequest,
        token: String
    ): NotificationPreferencesDto =
        patch("users/me/notification-preferences", request, token)

    suspend fun exportData(token: String): String = getRaw("users/me/export", token)

    suspend fun deleteAccount(request: AccountDeleteRequest, token: String): MessageResponse =
        deleteWithBody("users/me", request, token)

    suspend fun passkeys(token: String): List<PasskeyInfoDto> = get("users/passkey", token)

    suspend fun deletePasskey(id: Int, token: String): MessageResponse =
        delete("users/passkey/$id", token)

    suspend fun passkeyRegisterStart(token: String): kotlinx.serialization.json.JsonObject =
        post("users/passkey/register/start", EmptyBody(), token)

    suspend fun passkeyRegisterFinish(
        key: String,
        attestationJson: String,
        deviceName: String,
        token: String
    ): MessageResponse {
        val attestation = json.parseToJsonElement(attestationJson).jsonObject
        val fields = linkedMapOf<String, kotlinx.serialization.json.JsonElement>()
        fields.putAll(attestation)
        fields["_key"] = kotlinx.serialization.json.JsonPrimitive(key)
        fields["deviceName"] = kotlinx.serialization.json.JsonPrimitive(deviceName)
        return postJsonBody(
            "users/passkey/register/finish",
            kotlinx.serialization.json.JsonObject(fields).toString(),
            token
        )
    }

    private suspend inline fun <reified Res : Any> postJsonBody(
        path: String,
        bodyJson: String,
        accessToken: String? = null
    ): Res = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(url(path))
            .commonHeaders()
            .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
        if (accessToken != null) builder.header("Authorization", "Bearer $accessToken")
        execute(builder.build())
    }

    private suspend fun getRaw(path: String, token: String?): String = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(url(path)).commonHeaders().get()
        if (token != null) builder.header("Authorization", "Bearer $token")
        readResponse(builder.build()) { _, raw -> raw }
    }

    private suspend inline fun <reified Req : Any, reified Res : Any> deleteWithBody(
        path: String,
        body: Req,
        accessToken: String? = null
    ): Res = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(url(path))
            .commonHeaders()
            .delete(json.encodeToString(body).toRequestBody(JSON_MEDIA_TYPE))
        if (accessToken != null) builder.header("Authorization", "Bearer $accessToken")
        execute(builder.build())
    }

    private suspend inline fun <reified Req : Any, reified Res : Any> put(
        path: String,
        body: Req,
        accessToken: String? = null
    ): Res = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(url(path))
            .commonHeaders()
            .put(json.encodeToString(body).toRequestBody(JSON_MEDIA_TYPE))
        if (accessToken != null) builder.header("Authorization", "Bearer $accessToken")
        execute(builder.build())
    }

    private suspend inline fun <reified Req : Any, reified Res : Any> patch(
        path: String,
        body: Req,
        accessToken: String? = null
    ): Res = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(url(path))
            .commonHeaders()
            .patch(json.encodeToString(body).toRequestBody(JSON_MEDIA_TYPE))
        if (accessToken != null) builder.header("Authorization", "Bearer $accessToken")
        execute(builder.build())
    }

    private suspend inline fun <reified Res : Any> delete(
        path: String,
        accessToken: String? = null
    ): Res = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(url(path)).commonHeaders().delete()
        if (accessToken != null) builder.header("Authorization", "Bearer $accessToken")
        execute(builder.build())
    }

    private suspend inline fun <reified Req : Any, reified Res : Any> post(
        path: String,
        body: Req,
        accessToken: String? = null
    ): Res = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(url(path))
            .commonHeaders()
            .post(json.encodeToString(body).toRequestBody(JSON_MEDIA_TYPE))
        if (accessToken != null) builder.header("Authorization", "Bearer $accessToken")
        execute(builder.build())
    }

    private suspend inline fun <reified Res : Any> get(
        path: String,
        accessToken: String? = null
    ): Res = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(url(path)).commonHeaders().get()
        if (accessToken != null) builder.header("Authorization", "Bearer $accessToken")
        execute(builder.build())
    }

    private inline fun <reified Res : Any> execute(request: Request): Res =
        readResponse(request) { status, raw -> decodeResponse(status, raw) }

    private inline fun <T> readResponse(request: Request, decode: (Int, String) -> T): T {
        try {
            client.newCall(request).execute().use { res ->
                val raw = res.body.string()
                if (!res.isSuccessful) {
                    val error = runCatching { json.decodeFromString<ErrorBody>(raw) }.getOrNull()
                    val retryAfter = res.header("Retry-After")?.let { value ->
                        value.toLongOrNull()?.coerceIn(0L, 604800L)?.times(1000L)
                            ?: res.headers.getDate("Retry-After")?.let {
                                (it.time - System.currentTimeMillis()).coerceAtLeast(0L)
                            }
                    }
                    throw ApiException(
                        res.code,
                        error?.message?.takeIf { it.isNotBlank() } ?: defaultErrorMessage(res.code),
                        error?.code,
                        retryAfter
                    )
                }
                return decode(res.code, raw)
            }
        } catch (e: IOException) {
            throw ApiException(0, "Не удалось подключиться к серверу. Проверьте интернет и попробуйте ещё раз.")
        }
    }

    private inline fun <reified Res : Any> decodeResponse(status: Int, raw: String): Res {
        return runCatching { json.decodeFromString<Res>(raw) }.getOrElse {
            throw ApiException(
                status = status,
                message = "Сервер вернул неожиданный ответ. Попробуйте позже."
            )
        }
    }

    private fun Request.Builder.commonHeaders(): Request.Builder = apply {
        header("Accept", "application/json")
        header("X-Client-Platform", "android")
        header("X-Client-Version", BuildConfig.VERSION_NAME)
        header("User-Agent", "LeikaAndroid/${BuildConfig.VERSION_NAME}")
    }

    private fun url(path: String): String = "${baseUrl.trimEnd('/')}/$path"

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun defaultErrorMessage(status: Int): String = when (status) {
        400 -> "Проверьте введённые данные и попробуйте ещё раз."
        401 -> "Неверный email или пароль."
        403 -> "Нет доступа к этому действию."
        404 -> "Функция пока недоступна: сервер ещё не обновлён."
        409 -> "Не удалось создать аккаунт. Если он уже есть — войдите или восстановите пароль."
        429 -> "Слишком много попыток. Подождите немного и попробуйте ещё раз."
        in 500..599 -> "На сервере произошла ошибка. Попробуйте позже."
        else -> "Ошибка запроса ($status)."
    }

    private companion object {
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
