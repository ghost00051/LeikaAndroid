package ru.checktheplants.leika.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.checktheplants.leika.core.Haptics
import ru.checktheplants.leika.data.network.ApiException
import ru.checktheplants.leika.data.repository.AuthRepository

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val privacyAccepted: Boolean = false,
    val termsAccepted: Boolean = false,
    val marketingConsent: Boolean = false,
    val passwordVisible: Boolean = false,
    val loading: Boolean = false,
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val consentError: String? = null,
    val error: String? = null
)

class RegisterViewModel(
    private val repository: AuthRepository,
    private val haptics: Haptics
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, nameError = null, error = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, error = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, error = null) }
    }

    fun onPrivacyAcceptedChange(value: Boolean) {
        _uiState.update { it.copy(privacyAccepted = value, consentError = null, error = null) }
    }

    fun onTermsAcceptedChange(value: Boolean) {
        _uiState.update { it.copy(termsAccepted = value, consentError = null, error = null) }
    }

    fun onMarketingConsentChange(value: Boolean) {
        _uiState.update { it.copy(marketingConsent = value) }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.loading) return

        val nameError = AuthValidation.nameError(state.name)
        val emailError = AuthValidation.emailError(state.email)
        val passwordError = AuthValidation.newPasswordError(state.password)
        val consentError = when {
            !state.privacyAccepted -> "Дайте согласие на обработку персональных данных."
            !state.termsAccepted -> "Примите пользовательское соглашение."
            else -> null
        }

        if (nameError != null || emailError != null || passwordError != null || consentError != null) {
            haptics.error()
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    emailError = emailError,
                    passwordError = passwordError,
                    consentError = consentError,
                    error = null
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null) }
            try {
                repository.signUp(
                    name = state.name,
                    email = state.email,
                    password = state.password,
                    marketingConsent = state.marketingConsent
                )
                haptics.success()
                _uiState.update { it.copy(loading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        loading = false,
                        error = e.message?.takeIf { message -> message.isNotBlank() }
                            ?: "Не удалось создать аккаунт. Попробуйте ещё раз."
                    )
                }
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        loading = false,
                        error = "Не удалось создать аккаунт. Попробуйте ещё раз."
                    )
                }
            }
        }
    }

    companion object {
        fun factory(repository: AuthRepository, haptics: Haptics): ViewModelProvider.Factory = viewModelFactory {
            initializer { RegisterViewModel(repository, haptics) }
        }
    }
}
