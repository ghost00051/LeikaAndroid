package ru.checktheplants.leika.ui.profile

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
import ru.checktheplants.leika.data.network.ProfileUpdateRequest
import ru.checktheplants.leika.data.repository.LeikaRepository
import ru.checktheplants.leika.data.session.UserProfile
import ru.checktheplants.leika.ui.util.userMessage

data class EditProfileUiState(
    val name: String = "",
    val username: String = "",
    val phone: String = "",
    val bio: String = "",
    val saving: Boolean = false,
    val nameError: String? = null,
    val usernameError: String? = null,
    val phoneError: String? = null,
    val bioError: String? = null,
    val error: String? = null,
    val saved: Boolean = false
)

class EditProfileViewModel(
    private val repository: LeikaRepository,
    private val haptics: Haptics,
    user: UserProfile
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        EditProfileUiState(
            name = user.name.orEmpty(),
            username = user.username.orEmpty(),
            phone = user.phone.orEmpty(),
            bio = user.bio.orEmpty()
        )
    )
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, nameError = null, error = null) }
    }

    fun onUsernameChange(value: String) {
        _uiState.update { it.copy(username = value, usernameError = null, error = null) }
    }

    fun onPhoneChange(value: String) {
        _uiState.update { it.copy(phone = value, phoneError = null, error = null) }
    }

    fun onBioChange(value: String) {
        _uiState.update { it.copy(bio = value, bioError = null, error = null) }
    }

    fun save() {
        val state = _uiState.value
        if (state.saving) return
        val name = state.name.trim()
        val username = state.username.trim().removePrefix("@").lowercase()
        val phone = state.phone.trim()
        val bio = state.bio.trim()

        val nameError = if (name.length > 100) "Имя — максимум 100 символов." else null
        val usernameError = if (
            username.isNotEmpty() && !Regex("^[a-z0-9._]{3,30}$").matches(username)
        ) {
            "Имя пользователя: 3–30 символов, латиница, цифры, точка, _."
        } else null
        val phoneError = if (
            phone.isNotEmpty() && !Regex("^\\+?[0-9\\s\\-()]{7,20}$").matches(phone)
        ) {
            "Некорректный телефон."
        } else null
        val bioError = if (bio.length > 300) "Описание — максимум 300 символов." else null

        if (nameError != null || usernameError != null || phoneError != null || bioError != null) {
            haptics.error()
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    usernameError = usernameError,
                    phoneError = phoneError,
                    bioError = bioError,
                    error = null
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(saving = true, error = null) }
            try {
                repository.updateProfile(
                    ProfileUpdateRequest(name = name, username = username, phone = phone, bio = bio)
                )
                haptics.success()
                _uiState.update { it.copy(saving = false, saved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        saving = false,
                        error = e.userMessage("Не удалось сохранить профиль.")
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            repository: LeikaRepository,
            haptics: Haptics,
            user: UserProfile
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { EditProfileViewModel(repository, haptics, user) }
        }
    }
}
