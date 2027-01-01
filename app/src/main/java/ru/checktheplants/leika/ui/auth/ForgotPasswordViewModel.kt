package ru.checktheplants.leika.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.checktheplants.leika.data.network.ApiException
import ru.checktheplants.leika.data.repository.AuthRepository

data class ForgotPasswordUiState(
    val email: String = "",
    val emailError: String? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val sentMessage: String? = null,
    val sentTo: String? = null,
    val expiresInMinutes: Int? = null,
    val cooldownSeconds: Int = 0,
    val showTokenInput: Boolean = false,
    val tokenInput: String = "",
    val tokenInputError: String? = null,
    val resolvedToken: String? = null
)

class ForgotPasswordViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()

    private var cooldownJob: Job? = null

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, error = null) }
    }

    fun onTokenInputChange(value: String) {
        _uiState.update { it.copy(tokenInput = value, tokenInputError = null) }
    }

    fun toggleTokenInput() {
        _uiState.update {
            it.copy(showTokenInput = !it.showTokenInput, tokenInputError = null)
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.loading || state.cooldownSeconds > 0) return

        val emailError = AuthValidation.emailError(state.email)
        if (emailError != null) {
            _uiState.update { it.copy(emailError = emailError, error = null) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null) }
            try {
                val response = repository.requestPasswordReset(state.email)
                _uiState.update {
                    it.copy(
                        loading = false,
                        sentTo = state.email.trim(),
                        sentMessage = response.message
                            ?: "Если аккаунт с таким email существует, мы отправили на него ссылку для сброса пароля. Проверьте папку «Спам».",
                        expiresInMinutes = response.expiresInMinutes,
                        cooldownSeconds = RESEND_COOLDOWN_SECONDS
                    )
                }
                startCooldown()
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        error = e.message?.takeIf { message -> message.isNotBlank() }
                            ?: "Не удалось отправить письмо. Попробуйте позже."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        error = "Не удалось отправить письмо. Попробуйте позже."
                    )
                }
            }
        }
    }

    
    fun continueWithToken() {
        val state = _uiState.value
        val token = AuthValidation.extractResetToken(state.tokenInput)
        if (token == null) {
            _uiState.update {
                it.copy(
                    tokenInputError = "Вставьте ссылку из письма целиком или сам код из неё."
                )
            }
            return
        }
        _uiState.update { it.copy(tokenInputError = null, resolvedToken = token) }
    }

    fun onTokenConsumed() {
        _uiState.update { it.copy(resolvedToken = null) }
    }

    private fun startCooldown() {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            while (_uiState.value.cooldownSeconds > 0) {
                delay(1_000)
                _uiState.update {
                    it.copy(cooldownSeconds = (it.cooldownSeconds - 1).coerceAtLeast(0))
                }
            }
        }
    }

    companion object {
        private const val RESEND_COOLDOWN_SECONDS = 60

        fun factory(repository: AuthRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { ForgotPasswordViewModel(repository) }
        }
    }
}
