package ru.checktheplants.leika.data.network

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PasskeyDtosTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    @Test
    fun startResponseWithoutAllowCredentialsParses() {
        val response = json.decodeFromString<PasskeyLoginStartResponse>(
            """{"challenge":"abc","rpId":"checktheplants.ru","_key":"auth:anon:1","timeout":60000,"userVerification":"preferred"}"""
        )
        assertTrue(response.allowCredentials.isNullOrEmpty())
        assertEquals("auth:anon:1", response._key)
        assertEquals("checktheplants.ru", response.rpId)
    }

    @Test
    fun startResponseWithNullAllowCredentialsParses() {
        val response = json.decodeFromString<PasskeyLoginStartResponse>(
            """{"challenge":"abc","allowCredentials":null,"_key":"auth:1:1"}"""
        )
        assertNull(response.allowCredentials)
    }

    @Test
    fun startResponseWithCredentialsParses() {
        val response = json.decodeFromString<PasskeyLoginStartResponse>(
            """{"challenge":"abc","allowCredentials":[{"id":"cred-1","transports":["internal","hybrid"]}],"extra":"ignored"}"""
        )
        val credential = response.allowCredentials.orEmpty().single()
        assertEquals("cred-1", credential.id)
        assertEquals("public-key", credential.type)
        assertEquals(listOf("internal", "hybrid"), credential.transports)
    }

    @Test
    fun authResponseWithMobileTokensParses() {
        val response = json.decodeFromString<AuthResponse>(
            """{"message":"Вход выполнен успешно","ok":true,"user":{"id":7,"email":"plant@example.com","name":"Иван","guest":1},"tokenType":"Bearer","accessToken":"a.b.c","refreshToken":"d.e.f","accessTokenExpiresAt":"2026-12-31T20:00:00.000Z","refreshTokenExpiresAt":"2027-01-30T20:00:00.000Z"}"""
        )
        assertEquals("Bearer", response.tokenType)
        assertEquals("a.b.c", response.accessToken)
        assertEquals("d.e.f", response.refreshToken)
        assertEquals(7, response.user?.id)
    }
}
