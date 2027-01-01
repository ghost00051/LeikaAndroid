package ru.checktheplants.leika.data.repository

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import ru.checktheplants.leika.data.auth.PasskeyCredential
import ru.checktheplants.leika.data.network.ApiClient
import ru.checktheplants.leika.data.network.ApiException
import ru.checktheplants.leika.data.network.LoginRequest
import ru.checktheplants.leika.data.network.MessageResponse
import ru.checktheplants.leika.data.network.RegisterRequest
import ru.checktheplants.leika.data.network.VerifyResetResponse
import ru.checktheplants.leika.data.session.SessionManager
import ru.checktheplants.leika.data.session.UserProfile
import java.util.TimeZone


class AuthRepository(
    private val api: ApiClient,
    private val sessionManager: SessionManager
) {
    suspend fun signIn(email: String, password: String, rememberMe: Boolean): UserProfile {
        val response = api.login(
            LoginRequest(
                email = email.trim(),
                password = password,
                rememberMe = rememberMe
            )
        )
        return sessionManager.openSession(response, remember = rememberMe)
    }

    suspend fun signUp(
        name: String,
        email: String,
        password: String,
        marketingConsent: Boolean
    ): UserProfile {
        val response = api.register(
            RegisterRequest(
                email = email.trim(),
                password = password,
                name = name.trim(),
                privacyPolicyAccepted = true,
                termsAccepted = true,
                marketingConsent = marketingConsent,
                rememberMe = true,
                timezone = TimeZone.getDefault().id
            )
        )
        return sessionManager.openSession(response, remember = true)
    }

    suspend fun signOut() = sessionManager.closeSession()

    
    @RequiresApi(Build.VERSION_CODES.P)
    suspend fun signInWithPasskey(
        context: Context,
        email: String?,
        rememberMe: Boolean
    ): UserProfile {
        val start = api.passkeyLoginStart(email)
        val key = start._key?.takeIf { it.isNotBlank() }
            ?: throw ApiException(0, "Сервер не вернул ключ проверки. Попробуйте ещё раз.")
        val assertion = PasskeyCredential.getAssertion(context, start)
        val response = api.passkeyLoginFinish(key, assertion, rememberMe)
        return sessionManager.openSession(response, remember = rememberMe)
    }

    suspend fun requestPasswordReset(email: String): MessageResponse =
        api.requestPasswordReset(email.trim())

    suspend fun verifyResetToken(token: String): VerifyResetResponse =
        api.verifyResetToken(token)

    suspend fun confirmPasswordReset(token: String, password: String): MessageResponse =
        api.confirmPasswordReset(token, password)
}
