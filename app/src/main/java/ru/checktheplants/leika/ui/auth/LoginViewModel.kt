package ru.checktheplants.leika.ui.auth

import android.os.Build
import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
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

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val rememberMe: Boolean = false,
    val passwordVisible: Boolean = false,
    val loading: Boolean = false,
    val passkeyLoading: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val error: String? = null
)

class LoginViewModel(
    private val repository: AuthRepository,
    private val haptics: Haptics
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, error = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, error = null) }
    }

    fun onRememberChange(value: Boolean) {
        _uiState.update { it.copy(rememberMe = value) }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    fun loginWithPasskey(context: Context) {
        val state = _uiState.value
        if (state.loading || state.passkeyLoading) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            haptics.error()
            _uiState.update {
                it.copy(error = "Вход по ключу доступа поддерживается на Android 9 и новее.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(passkeyLoading = true, error = null, emailError = null, passwordError = null)
            }
            try {
                repository.signInWithPasskey(context, state.email, state.rememberMe)
                haptics.success()
                _uiState.update { it.copy(passkeyLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: GetCredentialCancellationException) {
                
                _uiState.update {
                    it.copy(passkeyLoading = false, error = "Вход по ключу доступа отменён.")
                }
            } catch (e: NoCredentialException) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        passkeyLoading = false,
                        error = "На этом устройстве не найден ключ доступа для аккаунта. Войдите по паролю."
                    )
                }
            } catch (e: GetCredentialException) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        passkeyLoading = false,
                        error = "Не удалось войти по ключу доступа. Попробуйте пароль."
                    )
                }
            } catch (e: ApiException) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        passkeyLoading = false,
                        error = e.message?.takeIf { message -> message.isNotBlank() }
                            ?: "Не удалось войти по ключу доступа. Попробуйте пароль."
                    )
                }
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        passkeyLoading = false,
                        error = "Не удалось войти по ключу доступа. Попробуйте пароль."
                    )
                }
            }
        }
    }

    fun submit() {
        val state = _uiState.value
        
        if (state.loading || state.passkeyLoading) return

        val emailError = AuthValidation.emailError(state.email)
        val passwordError = AuthValidation.loginPasswordError(state.password)
        if (emailError != null || passwordError != null) {
            haptics.error()
            _uiState.update {
                it.copy(emailError = emailError, passwordError = passwordError, error = null)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null) }
            try {
                repository.signIn(state.email, state.password, state.rememberMe)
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
                            ?: "Не удалось войти. Попробуйте ещё раз."
                    )
                }
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(loading = false, error = "Не удалось войти. Попробуйте ещё раз.")
                }
            }
        }
    }

    companion object {
        fun factory(repository: AuthRepository, haptics: Haptics): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { LoginViewModel(repository, haptics) }
            }
    }
}
