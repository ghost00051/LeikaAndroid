package ru.checktheplants.leika.ui.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidationTest {

    private val validToken = "a".repeat(43)

    @Test
    fun emailValidationMatchesServerRules() {
        assertNull(AuthValidation.emailError("plant@example.com"))
        assertNull(AuthValidation.emailError("  plant@example.com  "))
        assertNotNull(AuthValidation.emailError(""))
        assertNotNull(AuthValidation.emailError("plant"))
        assertNotNull(AuthValidation.emailError("plant@example"))
        assertNotNull(AuthValidation.emailError("plant @example.com"))
    }

    @Test
    fun newPasswordRequiresEightCharactersAndRespectsByteLimit() {
        assertNotNull(AuthValidation.newPasswordError(""))
        assertNotNull(AuthValidation.newPasswordError("1234567"))
        assertNull(AuthValidation.newPasswordError("12345678"))
        
        assertNull(AuthValidation.newPasswordError("я".repeat(25)))
        assertNotNull(AuthValidation.newPasswordError("я".repeat(40)))
        assertNotNull(AuthValidation.newPasswordError("a".repeat(73)))
    }

    @Test
    fun nameIsRequiredAndLimitedToTwentyCharacters() {
        assertNotNull(AuthValidation.nameError("   "))
        assertNull(AuthValidation.nameError("Иван"))
        assertNull(AuthValidation.nameError("а".repeat(20)))
        assertNotNull(AuthValidation.nameError("а".repeat(21)))
    }

    @Test
    fun loginPasswordOnlyMustNotBeEmpty() {
        assertNotNull(AuthValidation.loginPasswordError(""))
        assertNull(AuthValidation.loginPasswordError("x"))
    }

    @Test
    fun passwordStrengthFollowsWebFormula() {
        assertEquals(0, AuthValidation.passwordStrength(""))
        assertEquals(0, AuthValidation.passwordStrength("abc"))
        
        assertEquals(0, AuthValidation.passwordStrength("abcdefgh"))
        
        assertEquals(1, AuthValidation.passwordStrength("abcdefgh1"))
        
        assertEquals(2, AuthValidation.passwordStrength("abcdef1!"))
        
        assertEquals(3, AuthValidation.passwordStrength("abcdefgh1234!"))
    }

    @Test
    fun resetTokenIsExtractedFromRawValueAndLinks() {
        assertEquals(validToken, AuthValidation.extractResetToken(validToken))
        assertEquals(
            validToken,
            AuthValidation.extractResetToken("leika://reset-password?token=$validToken")
        )
        assertEquals(
            validToken,
            AuthValidation.extractResetToken("https://checktheplants.ru/reset-password#token=$validToken")
        )
        assertNull(AuthValidation.extractResetToken(""))
        assertNull(AuthValidation.extractResetToken("https://checktheplants.ru/reset-password"))
    }
}
