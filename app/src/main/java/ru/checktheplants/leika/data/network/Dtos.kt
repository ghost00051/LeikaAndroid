package ru.checktheplants.leika.data.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class SpeciesSuggestion(val species: String? = null)

@Serializable
data class UserDto(
    val id: Int,
    val email: String,
    val name: String? = null,
    val username: String? = null,
    val phone: String? = null,
    val bio: String? = null,
    val role: String? = null,
    val privilege_level: String? = null,
    val timezone: String? = null,
    val marketing_email_opt_in: Boolean = false,
    val createdAt: String? = null
)


@Serializable
data class AuthResponse(
    val message: String? = null,
    val user: UserDto? = null,
    val tokenType: String? = null,
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val accessTokenExpiresAt: String? = null,
    val refreshTokenExpiresAt: String? = null,
    val code: String? = null
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
    val rememberMe: Boolean = false
)

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    val name: String,
    val privacyPolicyAccepted: Boolean,
    val termsAccepted: Boolean,
    val marketingConsent: Boolean,
    val rememberMe: Boolean,
    val timezone: String? = null
)

@Serializable
data class RefreshRequest(val refreshToken: String)

@Serializable
data class LogoutRequest(val refreshToken: String)

@Serializable
data class MessageResponse(
    val message: String? = null,
    val code: String? = null,
    val expiresInMinutes: Int? = null
)

@Serializable
data class PasswordResetRequest(
    val email: String,
    val platform: String = "android"
)

@Serializable
data class PasswordResetConfirmRequest(
    val token: String,
    val password: String
)

@Serializable
data class VerifyResetResponse(
    val valid: Boolean = false,
    val email: String? = null,
    val expiresInMinutes: Int? = null,
    val message: String? = null
)

@Serializable
data class PasskeyLoginStartRequest(
    val email: String? = null
)

@Serializable
data class PasskeyAllowCredential(
    val id: String,
    val type: String = "public-key",
    val transports: List<String>? = null
)


@Serializable
data class PasskeyLoginStartResponse(
    val challenge: String,
    val rpId: String? = null,
    val allowCredentials: List<PasskeyAllowCredential>? = null,
    val timeout: Long? = null,
    val userVerification: String? = null,
    val _key: String? = null,
    val message: String? = null
)

@Serializable
data class PlantPhotoDto(
    val id: Int? = null,
    val url: String? = null,
    val thumb_url: String? = null
)

@Serializable
data class WateringStateDto(
    val status: String? = null,
    val scheduled_for: String? = null,
    val overdue: Boolean = false,
    val missed: Boolean = false,
    val missed_slots: Int = 0,
    val days_late: Int = 0,
    val hours_late: Int = 0,
    val can_backfill: Boolean = false,
    val reminders_paused: Boolean = false,
    val consecutive_skips: Int = 0
)

@Serializable
data class PlantDto(
    val id: Int,
    val name: String = "",
    val species: String? = null,
    val location: String? = null,
    val description: String? = null,
    val watering_interval_days: Int? = null,
    val watering_time_of_day: String? = null,
    val last_watered_at: String? = null,
    val next_watering_at: String? = null,
    val is_active: Boolean? = null,
    val notify_morning: Boolean? = null,
    val notify_day_before: Boolean? = null,
    val reminder_weekdays: List<Int> = emptyList(),
    val photos: List<PlantPhotoDto> = emptyList(),
    val metadata: kotlinx.serialization.json.JsonElement? = null,
    val watering_state: WateringStateDto? = null,
    val created_at: String? = null
)

@Serializable
data class PlantCreateRequest(
    val name: String,
    val species: String? = null,
    val location: String? = null,
    val description: String? = null,
    val watering_interval_days: Int,
    val watering_time_of_day: String = "morning",
    val notify_morning: Boolean = true,
    val notify_day_before: Boolean = false,
    val reminder_weekdays: List<Int> = emptyList(),
    val photos: List<String> = emptyList(),
    val metadata: kotlinx.serialization.json.JsonElement? = null
)

@Serializable
data class PlantUpdateRequest(
    val name: String,
    val species: String? = null,
    val location: String? = null,
    val description: String? = null,
    val watering_interval_days: Int,
    val watering_time_of_day: String,
    val notify_morning: Boolean,
    val notify_day_before: Boolean
)

@Serializable
data class WaterRequest(val note: String? = null)

@Serializable
data class SkipRequest(val days: Int = 1, val note: String? = null)

@Serializable
data class WateringLogDto(
    val id: Int,
    val action: String? = null,
    val action_at: String? = null,
    val scheduled_for: String? = null,
    val hours_late: Int? = null,
    val note: String? = null
)

@Serializable
data class PlantHistoryResponse(
    val total: Int = 0,
    val limit: Int = 50,
    val offset: Int = 0,
    val items: List<WateringLogDto> = emptyList()
)


@Serializable
data class WateringHistoryTotalResponse(
    val total: Int = 0,
    val limit: Int = 0,
    val offset: Int = 0
)

@Serializable
data class CareLogDto(
    val id: Int? = null,
    val plant_id: Int? = null,
    val action_code: String? = null,
    val title: String? = null,
    val product_name: String? = null,
    val dose: String? = null,
    val method: String? = null,
    val note: String? = null,
    val performed_at: String? = null
)

@Serializable
data class CareActionsResponse(
    val items: List<CareLogDto> = emptyList(),
    val total: Int = 0
)

@Serializable
data class CareActionRequest(
    val action_code: String,
    val product_name: String? = null,
    val dose: String? = null,
    val method: String? = null,
    val note: String? = null
)

@Serializable
data class CareActionResponse(val item: CareLogDto? = null)

@Serializable
data class CareStreakDto(
    val current: Int = 0,
    val best: Int = 0,
    val updatedAt: String? = null,
    val week: WeekSummaryDto? = null
)

@Serializable
data class WeekDayDto(
    val date: String,
    val status: String? = null
)

@Serializable
data class WeekSummaryDto(
    val wateredOnTime: Int = 0,
    val wateredLate: Int = 0,
    val skipped: Int = 0,
    val scheduled: Int = 0,
    val photos: Int = 0,
    val careActions: Int = 0,
    val startDate: String? = null,
    val days: List<WeekDayDto> = emptyList()
)

@Serializable
data class CareScheduleItemDto(
    val date: String,
    val action_code: String,
    val title: String? = null,
    val plant_id: Int,
    val plant_name: String? = null
)

@Serializable
data class CareScheduleResponse(
    val items: List<CareScheduleItemDto> = emptyList(),
    val days: Int = 90
)

@Serializable
data class NotificationDto(
    val id: Int,
    val plant_id: Int? = null,
    val type: String? = null,
    val title: String? = null,
    val body: String? = null,
    val url: String? = null,
    val scheduled_for: String? = null,
    val read_at: String? = null,
    val created_at: String? = null
)

@Serializable
data class NotificationsResponse(
    val items: List<NotificationDto> = emptyList(),
    val total: Int = 0,
    val unreadCount: Int = 0,
    val nextOffset: Int? = null,
    val unreadByCategory: kotlinx.serialization.json.JsonElement? = null
)

@Serializable
data class ChatHistoryItemDto(
    val id: Int,
    val role: String? = null,
    val text: String? = null,
    val createdAt: String? = null,
    val photoUrl: String? = null
)

@Serializable
data class ChatHistoryResponse(
    val sessionId: String? = null,
    val items: List<ChatHistoryItemDto> = emptyList()
)

@Serializable
data class ChatSendRequest(
    val message: String,
    val sessionId: String? = null
)

@Serializable
data class ChatSendResponse(
    val text: String? = null,
    val sessionId: String? = null,
    val local: Boolean? = null,
    val photoUrl: String? = null,
    val degraded: Boolean? = null
)

@Serializable
data class ChatSessionDto(
    val id: String,
    val title: String? = null,
    val updatedAt: String? = null,
    val messageCount: Int = 0,
    val hasPhoto: Boolean = false
)

@Serializable
data class ChatSessionsResponse(
    val items: List<ChatSessionDto> = emptyList()
)

@Serializable
data class ChatClearRequest(
    val sessionId: String
)

@Serializable
data class ProfileUpdateRequest(
    val name: String? = null,
    val username: String? = null,
    val phone: String? = null,
    val bio: String? = null
)

@Serializable
data class NotificationPreferencesDto(
    val morning_summary_enabled: Boolean = false,
    val care_advice_enabled: Boolean = true,
    val weekly_recap_enabled: Boolean = true,
    val quiet_hours_enabled: Boolean = false,
    val quiet_hours_start: String? = null,
    val quiet_hours_end: String? = null,
    val delivery_mode: String? = null,
    val theme_mode: String? = null
)

@Serializable
data class PreferencesUpdateRequest(
    val morning_summary_enabled: Boolean? = null,
    val care_advice_enabled: Boolean? = null,
    val weekly_recap_enabled: Boolean? = null,
    val quiet_hours_enabled: Boolean? = null,
    val quiet_hours_start: String? = null,
    val quiet_hours_end: String? = null,
    val theme_mode: String? = null,
    val delivery_mode: String? = null
)

@Serializable
data class BotChannelDto(
    val channel: String,
    val title: String? = null,
    val configured: Boolean = false,
    val botUsername: String? = null,
    val botName: String? = null,
    val botUrl: String? = null,
    val linked: Boolean = false,
    val externalUsername: String? = null,
    val linkedAt: String? = null,
    val notificationsEnabled: Boolean = false,
    val lastDeliveryAt: String? = null,
    val lastError: String? = null
)

@Serializable
data class BotChannelsResponse(
    val channels: List<BotChannelDto> = emptyList(),
    val linkCodeTtlMinutes: Int? = null
)

@Serializable
data class BotLinkCodeRequest(val channel: String)

@Serializable
data class BotLinkCodeResponse(
    val channel: String? = null,
    val code: String? = null,
    val deepLink: String? = null,
    val botUsername: String? = null,
    val expiresAt: String? = null
)

@Serializable
data class BotUnlinkRequest(val channel: String)

@Serializable
data class BotPreferencesRequest(
    val channel: String,
    val notificationsEnabled: Boolean
)

@Serializable
data class PasskeyInfoDto(
    val id: Int,
    val device_name: String? = null,
    val created_at: String? = null,
    val last_used_at: String? = null
)

@Serializable
data class AccountDeleteRequest(
    val password: String,
    val confirm: String
)

@Serializable
data class UploadResponse(
    val urls: List<String> = emptyList(),
    val thumbs: List<String?> = emptyList()
)

@Serializable
data class AddPlantPhotosRequest(val photos: List<String>)

@Serializable
data class WateringAdviceRequest(
    val name: String,
    val species: String? = null,
    val location: String? = null,
    val mode: String = "recommendation",
    val answers: List<JsonElement> = emptyList()
)

@Serializable
data class WateringAdviceResponse(
    val type: String? = null,
    val intervalDays: Int? = null,
    val reason: String? = null,
    val question: String? = null
)

@Serializable
data class HealthCheckRequest(
    val photoUrl: String? = null
)

@Serializable
data class HealthCheckResponse(
    val text: String? = null,
    val diagnosis: JsonElement? = null,
    val saved: Boolean? = null
)

@Serializable
data class GardenShareDto(
    val token: String? = null,
    val path: String? = null,
    val url: String? = null,
    val createdAt: String? = null
)

@Serializable
data class GardenShareResponse(val share: GardenShareDto? = null)

@Serializable
data class PublicPlantDto(
    val id: Int,
    val name: String = "",
    val species: String? = null,
    val intervalDays: Int? = null
)

@Serializable
data class PublicGardenDto(
    val token: String? = null,
    val ownerName: String? = null,
    val plantCount: Int = 0,
    val plants: List<PublicPlantDto> = emptyList(),
    val sharedAt: String? = null,
    val viewCount: Int = 0
)

@Serializable
data class PublicGardenResponse(val garden: PublicGardenDto? = null)

@Serializable
class EmptyBody

@Serializable
internal data class ErrorBody(
    val message: String? = null,
    val code: String? = null
)
