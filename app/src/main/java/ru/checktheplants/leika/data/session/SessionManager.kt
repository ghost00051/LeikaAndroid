package ru.checktheplants.leika.data.session

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.checktheplants.leika.data.network.ApiClient
import ru.checktheplants.leika.data.network.ApiException
import ru.checktheplants.leika.data.network.AuthResponse
import ru.checktheplants.leika.data.network.UserDto
import java.time.Instant
import java.util.concurrent.atomic.AtomicBoolean


class SessionManager(
    private val api: ApiClient,
    private val store: SecureSessionStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private val mutex = Mutex()
    private val restoreStarted = AtomicBoolean(false)
    @Volatile
    private var current: StoredSession? = null

    private sealed interface RefreshResult {
        data class Success(val session: StoredSession) : RefreshResult
        data object AuthFailed : RefreshResult
        data class NetworkError(val error: ApiException) : RefreshResult
    }

    
    fun restore() {
        
        
        if (!restoreStarted.compareAndSet(false, true)) return
        scope.launch {
            restoreInternal()
        }
    }

    private suspend fun restoreInternal() {
        val saved = store.load()
        if (saved == null) {
            _state.value = SessionState.Unauthenticated
            return
        }
        mutex.withLock { current = saved }
        val now = System.currentTimeMillis()

        if (saved.accessTokenExpiresAt > now + EXPIRY_SKEW_MS) {
            try {
                val user = api.me(saved.accessToken).toProfile()
                val updated = saved.copy(user = user, remember = true)
                mutex.withLock {
                    current = updated
                    store.save(updated)
                }
                _state.value = SessionState.Authenticated(user)
                return
            } catch (e: ApiException) {
                if (e.status != 401) {
                    
                    _state.value = SessionState.Authenticated(saved.user)
                    return
                }
            }
        }

        when (val result = mutex.withLock { refreshLocked() }) {
            is RefreshResult.Success -> _state.value = SessionState.Authenticated(result.session.user)
            is RefreshResult.AuthFailed -> {
                mutex.withLock {
                    current = null
                    store.clear()
                }
                _state.value = SessionState.Unauthenticated
            }
            is RefreshResult.NetworkError -> {
                _state.value = if (result.error.status == 0 && saved.refreshTokenExpiresAt > now) {
                    SessionState.Authenticated(saved.user)
                } else {
                    SessionState.Unauthenticated
                }
            }
        }
    }

    suspend fun openSession(response: AuthResponse, remember: Boolean): UserProfile {
        val session = response.toSession(previous = null, remember = remember)
            ?: throw ApiException(0, "Сервер не вернул данные сессии. Попробуйте ещё раз.")
        mutex.withLock {
            current = session
            if (remember) store.save(session) else store.clear()
        }
        _state.value = SessionState.Authenticated(session.user)
        return session.user
    }

    suspend fun closeSession() {
        val refreshToken = mutex.withLock {
            val token = current?.refreshToken
            current = null
            store.clear()
            token
        }
        _state.value = SessionState.Unauthenticated
        if (!refreshToken.isNullOrBlank()) {
            try {
                api.logout(refreshToken)
            } catch (_: ApiException) {
                
            }
        }
    }

    suspend fun refreshNow(): String? {
        val result = mutex.withLock { refreshLocked() }
        return when (result) {
            is RefreshResult.Success -> result.session.accessToken
            is RefreshResult.AuthFailed -> {
                _state.value = SessionState.Unauthenticated
                null
            }
            is RefreshResult.NetworkError -> throw result.error
        }
    }

    suspend fun updateUser(dto: UserDto) {
        mutex.withLock {
            val session = current ?: return
            val updated = session.copy(user = dto.toProfile())
            current = updated
            if (updated.remember) store.save(updated) else store.clear()
            _state.value = SessionState.Authenticated(updated.user)
        }
    }

    
    suspend fun accessTokenOrRefresh(): String? = mutex.withLock {
        val session = current ?: return null
        if (session.accessTokenExpiresAt > System.currentTimeMillis() + EXPIRY_SKEW_MS) {
            session.accessToken
        } else {
            when (val result = refreshLocked()) {
                is RefreshResult.Success -> result.session.accessToken
                is RefreshResult.AuthFailed -> {
                    _state.value = SessionState.Unauthenticated
                    null
                }
                is RefreshResult.NetworkError -> throw result.error
            }
        }
    }

    private suspend fun refreshLocked(): RefreshResult {
        val session = current ?: return RefreshResult.AuthFailed
        val refreshToken = session.refreshToken ?: return RefreshResult.AuthFailed
        return try {
            val response = api.refresh(refreshToken)
            val newSession = response.toSession(previous = session, remember = session.remember)
                ?: return RefreshResult.AuthFailed
            current = newSession
            if (newSession.remember) store.save(newSession) else store.clear()
            RefreshResult.Success(newSession)
        } catch (e: ApiException) {
            if (e.status == 400 || e.status == 401 || e.status == 403) {
                current = null
                store.clear()
                RefreshResult.AuthFailed
            } else {
                RefreshResult.NetworkError(e)
            }
        }
    }

    private fun AuthResponse.toSession(previous: StoredSession?, remember: Boolean): StoredSession? {
        val access = accessToken ?: return null
        val profile = user?.toProfile() ?: previous?.user ?: return null
        val now = System.currentTimeMillis()
        return StoredSession(
            accessToken = access,
            refreshToken = refreshToken ?: previous?.refreshToken,
            accessTokenExpiresAt = parseTime(accessTokenExpiresAt, now + DEFAULT_ACCESS_TTL_MS),
            refreshTokenExpiresAt = parseTime(refreshTokenExpiresAt, now + DEFAULT_REFRESH_TTL_MS),
            user = profile,
            remember = remember
        )
    }

    private fun parseTime(iso: String?, fallback: Long): Long {
        if (iso.isNullOrBlank()) return fallback
        return runCatching { Instant.parse(iso).toEpochMilli() }.getOrDefault(fallback)
    }

    private fun UserDto.toProfile() = UserProfile(
        id = id,
        email = email,
        name = name,
        username = username,
        phone = phone,
        bio = bio,
        timezone = timezone,
        createdAt = createdAt
    )

    private companion object {
        const val EXPIRY_SKEW_MS = 30_000L
        const val DEFAULT_ACCESS_TTL_MS = 15 * 60 * 1000L
        const val DEFAULT_REFRESH_TTL_MS = 30 * 24 * 60 * 60 * 1000L
    }
}
