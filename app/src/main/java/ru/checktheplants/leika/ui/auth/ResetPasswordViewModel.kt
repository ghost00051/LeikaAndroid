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
import ru.checktheplants.leika.data.network.ApiException
import ru.checktheplants.leika.data.repository.AuthRepository

enum class ResetPhase { Verifying, Ready, Invalid, Done }

data class ResetPasswordUiState(
    val phase: ResetPhase = ResetPhase.Verifying,
    val maskedEmail: String = "",
    val expiresInMinutes: Int? = null,
    val password: String = "",
    val passwordRepeat: String = "",
    val passwordVisible: Boolean = false,
    val passwordError: String? = null,
    val repeatError: String? = null,
    val error: String? = null,
    val loading: Boolean = false,
    val retryable: Boolean = false,
    val doneMessage: String? = null
)

class ResetPasswordViewModel(
    private val repository: AuthRepository,
    private val token: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(ResetPasswordUiState())
    val uiState: StateFlow<ResetPasswordUiState> = _uiState.asStateFlow()

    init {
        verify()
    }

    fun verify() {
        if (_uiState.value.loading) return
        if (token.isBlank()) {
            _uiState.update {
                it.copy(
                    phase = ResetPhase.Invalid,
                    error = "В ссылке нет кода восстановления. Запросите новую ссылку.",
                    retryable = false
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(phase = ResetPhase.Verifying, loading = true, error = null, retryable = false)
            }
            try {
                val response = repository.verifyResetToken(token)
                if (response.valid) {
                    _uiState.update {
                        it.copy(
                            phase = ResetPhase.Ready,
                            loading = false,
                            maskedEmail = response.email.orEmpty(),
                            expiresInMinutes = response.expiresInMinutes
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            phase = ResetPhase.Invalid,
                            loading = false,
                            error = response.message
                                ?: "Ссылка недействительна или устарела. Запросите новую.",
                            retryable = false
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                val invalidLink = e.status == 400 || e.status == 401 || e.status == 404
                _uiState.update {
                    it.copy(
                        phase = ResetPhase.Invalid,
                        loading = false,
                        error = e.message?.takeIf { message -> message.isNotBlank() }
                            ?: "Ссылка недействительна или устарела. Запросите новую.",
                        
                        retryable = !invalidLink
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        phase = ResetPhase.Invalid,
                        loading = false,
                        error = "Не удалось проверить ссылку. Попробуйте ещё раз.",
                        retryable = true
                    )
                }
            }
        }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, error = null) }
    }

    fun onPasswordRepeatChange(value: String) {
        _uiState.update { it.copy(passwordRepeat = value, repeatError = null, error = null) }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.loading || state.phase != ResetPhase.Ready) return

        val passwordError = AuthValidation.newPasswordError(state.password)
        val repeatError = if (state.passwordRepeat != state.password) "Пароли не совпадают." else null
        if (passwordError != null || repeatError != null) {
            _uiState.update {
                it.copy(passwordError = passwordError, repeatError = repeatError, error = null)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null) }
            try {
                val response = repository.confirmPasswordReset(token, state.password)
                _uiState.update {
                    it.copy(
                        phase = ResetPhase.Done,
                        loading = false,
                        password = "",
                        passwordRepeat = "",
                        doneMessage = response.message
                            ?: "Пароль изменён. Войдите с новым паролем."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                if (e.status == 400) {
                    
                    _uiState.update {
                        it.copy(
                            phase = ResetPhase.Invalid,
                            loading = false,
                            error = e.message
                                ?: "Ссылка недействительна или устарела. Запросите новую.",
                            retryable = false
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            loading = false,
                            error = e.message?.takeIf { message -> message.isNotBlank() }
                                ?: "Не удалось сохранить новый пароль. Попробуйте ещё раз."
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        error = "Не удалось сохранить новый пароль. Попробуйте ещё раз."
                    )
                }
            }
        }
    }

    companion object {
        fun factory(repository: AuthRepository, token: String): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { ResetPasswordViewModel(repository, token) }
            }
    }
}
