package ru.checktheplants.leika.ui.auth

import android.net.Uri


object AuthValidation {
    const val MIN_PASSWORD_LENGTH = 8
    const val MAX_NAME_LENGTH = 20

    private const val MAX_EMAIL_LENGTH = 254
    private const val MAX_PASSWORD_BYTES = 72
    private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private val TOKEN_REGEX = Regex("^[A-Za-z0-9_-]{43}$")
    private val TOKEN_IN_TEXT_REGEX = Regex("(?:[?#&]|^)token=([A-Za-z0-9_-]+)")

    fun emailError(email: String): String? {
        val value = email.trim()
        if (value.isEmpty()) return "Введите email."
        if (value.length > MAX_EMAIL_LENGTH || !EMAIL_REGEX.matches(value)) {
            return "Введите email в формате name@example.com."
        }
        return null
    }

    fun loginPasswordError(password: String): String? =
        if (password.isEmpty()) "Введите пароль." else null

    fun newPasswordError(password: String): String? {
        if (password.isEmpty()) return "Придумайте пароль."
        if (password.length < MIN_PASSWORD_LENGTH) {
            return "Пароль должен содержать минимум $MIN_PASSWORD_LENGTH символов."
        }
        if (password.toByteArray(Charsets.UTF_8).size > MAX_PASSWORD_BYTES) {
            return "Пароль слишком длинный: максимум $MAX_PASSWORD_BYTES байт."
        }
        return null
    }

    fun nameError(name: String): String? {
        val value = name.trim()
        if (value.isEmpty()) return "Введите имя."
        if (value.length > MAX_NAME_LENGTH) {
            return "Имя должно быть не длиннее $MAX_NAME_LENGTH символов."
        }
        return null
    }

    
    fun passwordStrength(value: String): Int {
        if (value.isEmpty()) return 0
        var score = 0
        if (value.length >= 8) score += 1
        if (value.any { it.isLetter() } && value.any { it.isDigit() }) score += 1
        if (value.any { !it.isLetterOrDigit() }) score += 1
        if (value.length >= 12) score += 1
        return (score - 1).coerceIn(0, 3)
    }

    
    fun extractResetToken(raw: String): String? {
        val value = raw.trim()
        if (value.isEmpty()) return null
        if (TOKEN_REGEX.matches(value)) return value
        val match = TOKEN_IN_TEXT_REGEX.find(value) ?: return null
        return match.groupValues.getOrNull(1)?.takeIf { it.isNotEmpty() }
    }

    
    fun extractResetTokenFromUri(uri: Uri?): String? {
        if (uri == null) return null
        val queryToken = uri.getQueryParameter("token")
        if (!queryToken.isNullOrBlank()) return queryToken
        val fragment = uri.fragment
        if (!fragment.isNullOrBlank()) {
            TOKEN_IN_TEXT_REGEX.find(fragment)?.groupValues?.getOrNull(1)?.let { return it }
        }
        return extractResetToken(uri.toString())
    }
}
