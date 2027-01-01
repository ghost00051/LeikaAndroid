package ru.checktheplants.leika.data.session

import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val id: Int,
    val email: String,
    val name: String? = null,
    val username: String? = null,
    val phone: String? = null,
    val bio: String? = null,
    val timezone: String? = null,
    val createdAt: String? = null
)

sealed interface SessionState {
    data object Loading : SessionState
    data object Unauthenticated : SessionState
    data class Authenticated(val user: UserProfile) : SessionState
}


@Serializable
data class StoredSession(
    val accessToken: String,
    val refreshToken: String? = null,
    val accessTokenExpiresAt: Long = 0L,
    val refreshTokenExpiresAt: Long = 0L,
    val user: UserProfile,
    val remember: Boolean = true
)
