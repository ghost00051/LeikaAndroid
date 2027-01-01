package ru.checktheplants.leika.data.auth

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPublicKeyCredentialOption
import androidx.credentials.PublicKeyCredential
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import ru.checktheplants.leika.data.network.PasskeyLoginStartResponse


object PasskeyCredential {
    private const val DEFAULT_RP_ID = "checktheplants.ru"

    @RequiresApi(Build.VERSION_CODES.P)
    suspend fun getAssertion(
        context: Context,
        start: PasskeyLoginStartResponse
    ): String {
        val requestJson = buildJsonObject {
            put("challenge", start.challenge)
            put("rpId", start.rpId?.takeIf { it.isNotBlank() } ?: DEFAULT_RP_ID)
            putJsonArray("allowCredentials") {
                start.allowCredentials.orEmpty().forEach { credential ->
                    addJsonObject {
                        put("type", credential.type.ifBlank { "public-key" })
                        put("id", credential.id)
                        if (!credential.transports.isNullOrEmpty()) {
                            putJsonArray("transports") {
                                credential.transports.forEach { add(it) }
                            }
                        }
                    }
                }
            }
            start.timeout?.let { put("timeout", it) }
            put("userVerification", start.userVerification ?: "preferred")
        }

        val option = GetPublicKeyCredentialOption(requestJson = requestJson.toString())
        val request = GetCredentialRequest(listOf(option))
        val manager = CredentialManager.create(context)
        val response = manager.getCredential(context, request)
        val credential = response.credential
        if (credential !is PublicKeyCredential) {
            throw IllegalStateException("Устройство вернуло неподдерживаемый тип ключа доступа.")
        }
        return credential.authenticationResponseJson
    }
}
