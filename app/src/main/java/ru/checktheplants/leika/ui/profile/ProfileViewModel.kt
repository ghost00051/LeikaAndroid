package ru.checktheplants.leika.ui.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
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
import ru.checktheplants.leika.core.Haptics
import ru.checktheplants.leika.core.ThemeStore
import ru.checktheplants.leika.data.network.BotChannelDto
import ru.checktheplants.leika.data.network.BotLinkCodeResponse
import ru.checktheplants.leika.data.network.CareStreakDto
import ru.checktheplants.leika.data.network.NotificationPreferencesDto
import ru.checktheplants.leika.data.network.PasskeyInfoDto
import ru.checktheplants.leika.data.network.PreferencesUpdateRequest
import ru.checktheplants.leika.data.repository.AuthRepository
import ru.checktheplants.leika.data.repository.LeikaRepository
import ru.checktheplants.leika.data.session.UserProfile
import ru.checktheplants.leika.ui.util.userMessage

data class ProfileUiState(
    val loading: Boolean = true,
    val plantsCount: Int = 0,
    val streak: CareStreakDto? = null,
    val prefs: NotificationPreferencesDto? = null,
    val savingPref: String? = null,
    val passkeys: List<PasskeyInfoDto> = emptyList(),
    val passkeysLoading: Boolean = true,
    val passkeyBusy: Boolean = false,
    val exporting: Boolean = false,
    val deletingAccount: Boolean = false,
    val achievements: List<AchievementUi> = emptyList(),
    val achievementsLoading: Boolean = true,
    val achievementsError: String? = null,
    val channels: List<BotChannelDto> = emptyList(),
    val channelsLoading: Boolean = true,
    val channelsError: String? = null,
    val channelsBusy: String? = null,
    val linkCode: BotLinkCodeResponse? = null,
    val channelPolling: String? = null,
    val message: String? = null
)

class ProfileViewModel(
    private val repository: LeikaRepository,
    private val authRepository: AuthRepository,
    private val haptics: Haptics,
    private val themeStore: ThemeStore,
    private val user: UserProfile
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()
    private var channelPollJob: Job? = null
    private var achievementsJob: Job? = null

    init {
        load()
        loadAchievements()
        loadChannels()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true) }
            try {
                val plants = runCatching { repository.plants().size }
                    .getOrDefault(_uiState.value.plantsCount)
                val streak = runCatching { repository.careStreak() }.getOrNull()
                    ?: _uiState.value.streak
                val prefs = repository.notificationPreferences()
                themeStore.syncFromServer(prefs.theme_mode)
                val passkeys = runCatching { repository.passkeys() }.getOrDefault(_uiState.value.passkeys)
                _uiState.update {
                    it.copy(
                        loading = false,
                        plantsCount = plants,
                        streak = streak,
                        prefs = prefs,
                        passkeys = passkeys,
                        passkeysLoading = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        passkeysLoading = false,
                        message = e.userMessage("Не удалось загрузить настройки уведомлений.")
                    )
                }
            }
        }
    }

    fun loadPasskeys() {
        viewModelScope.launch {
            _uiState.update { it.copy(passkeysLoading = true) }
            try {
                val list = repository.passkeys()
                _uiState.update { it.copy(passkeys = list, passkeysLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        passkeysLoading = false,
                        message = e.userMessage("Не удалось загрузить ключи доступа.")
                    )
                }
            }
        }
    }

    fun loadAchievements() {
        if (achievementsJob?.isActive == true) return
        achievementsJob = viewModelScope.launch {
            _uiState.update { it.copy(achievementsLoading = true, achievementsError = null) }
            try {
                val plantsCount = repository.plants().size
                val historyTotal = repository.wateringHistoryTotal().total
                val achievements = buildProfileAchievements(
                    createdAt = user.createdAt,
                    plantCount = plantsCount,
                    wateringCount = historyTotal
                )
                _uiState.update {
                    it.copy(
                        achievements = achievements,
                        achievementsLoading = false,
                        achievementsError = null,
                        plantsCount = plantsCount
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        achievementsLoading = false,
                        achievementsError = e.userMessage("Не удалось загрузить достижения.")
                    )
                }
            }
        }
    }

    fun loadChannels() {
        viewModelScope.launch {
            _uiState.update { it.copy(channelsLoading = true, channelsError = null) }
            try {
                val response = repository.botChannels()
                _uiState.update {
                    it.copy(
                        channels = response.channels,
                        channelsLoading = false,
                        channelsError = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        channelsLoading = false,
                        channelsError = e.userMessage("Не удалось загрузить каналы. Попробуйте ещё раз.")
                    )
                }
            }
        }
    }

    fun connectChannel(channel: String) {
        if (_uiState.value.channelsBusy != null) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    channelsBusy = "code:$channel",
                    channelsError = null,
                    linkCode = null,
                    channelPolling = null
                )
            }
            try {
                val code = repository.createBotLinkCode(channel)
                _uiState.update { it.copy(channelsBusy = null, linkCode = code) }
                haptics.success()
                startChannelPolling(channel)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        channelsBusy = null,
                        channelsError = e.userMessage("Не удалось получить код подключения.")
                    )
                }
            }
        }
    }

    private fun startChannelPolling(channel: String) {
        channelPollJob?.cancel()
        _uiState.update { it.copy(channelPolling = channel) }
        channelPollJob = viewModelScope.launch {
            repeat(40) {
                delay(3000)
                val channels = runCatching { repository.botChannels().channels }.getOrNull()
                    ?: return@repeat
                _uiState.update { it.copy(channels = channels) }
                if (channels.firstOrNull { it.channel == channel }?.linked == true) {
                    haptics.success()
                    _uiState.update {
                        it.copy(
                            channels = channels,
                            channelPolling = null,
                            linkCode = null,
                            channelsBusy = null,
                            message = "${channelName(channel)} подключён"
                        )
                    }
                    return@launch
                }
            }
            _uiState.update { it.copy(channelPolling = null) }
        }
    }

    fun checkChannelConnection(channel: String) {
        if (_uiState.value.channelsBusy != null) return
        channelPollJob?.cancel()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    channelsBusy = "check:$channel",
                    channelPolling = null,
                    channelsError = null
                )
            }
            try {
                val channels = repository.botChannels().channels
                val linked = channels.firstOrNull { it.channel == channel }?.linked == true
                if (linked) haptics.success()
                _uiState.update {
                    it.copy(
                        channels = channels,
                        channelsBusy = null,
                        linkCode = if (linked && it.linkCode?.channel == channel) null else it.linkCode,
                        message = if (linked) {
                            "${channelName(channel)} подключён"
                        } else {
                            "Пока не подключён. Откройте бота и отправьте код подключения."
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        channelsBusy = null,
                        channelsError = e.userMessage("Не удалось проверить подключение.")
                    )
                }
            }
        }
    }

    fun unlinkChannel(channel: String) {
        if (_uiState.value.channelsBusy != null) return
        channelPollJob?.cancel()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    channelsBusy = "unlink:$channel",
                    channelsError = null,
                    channelPolling = null
                )
            }
            try {
                repository.unlinkBot(channel)
                _uiState.update {
                    it.copy(
                        channelsBusy = null,
                        linkCode = if (it.linkCode?.channel == channel) null else it.linkCode,
                        message = "${channelName(channel)} отвязан"
                    )
                }
                haptics.success()
                loadChannels()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        channelsBusy = null,
                        channelsError = e.userMessage("Не удалось отвязать канал.")
                    )
                }
            }
        }
    }

    fun setChannelNotifications(channel: String, enabled: Boolean) {
        if (_uiState.value.channelsBusy != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(channelsBusy = "toggle:$channel", channelsError = null) }
            try {
                repository.updateBotPreferences(channel, enabled)
                _uiState.update { it.copy(channelsBusy = null) }
                haptics.success()
                loadChannels()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        channelsBusy = null,
                        channelsError = e.userMessage("Не удалось сохранить настройку канала.")
                    )
                }
            }
        }
    }

    private fun channelName(channel: String): String =
        _uiState.value.channels.firstOrNull { it.channel == channel }?.title
            ?: when (channel) {
                "telegram" -> "Telegram"
                "max" -> "MAX"
                else -> channel
            }

    fun createPasskey(context: Context) {
        if (_uiState.value.passkeyBusy) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            _uiState.update {
                it.copy(message = "Ключи доступа поддерживаются на Android 9 и новее.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(passkeyBusy = true, message = null) }
            try {
                val message = repository.registerPasskey(context, "Android")
                haptics.success()
                _uiState.update { it.copy(passkeyBusy = false, message = message) }
                loadPasskeys()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        passkeyBusy = false,
                        message = e.userMessage("Не удалось создать ключ доступа.")
                    )
                }
            }
        }
    }

    fun deletePasskey(id: Int) {
        viewModelScope.launch {
            try {
                repository.deletePasskey(id)
                _uiState.update { it.copy(message = "Ключ доступа удалён") }
                loadPasskeys()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(message = e.userMessage("Не удалось удалить ключ доступа."))
                }
            }
        }
    }

    fun setMorningSummary(value: Boolean) = updatePrefs("morning") {
        PreferencesUpdateRequest(morning_summary_enabled = value)
    }

    fun setCareAdvice(value: Boolean) = updatePrefs("care") {
        PreferencesUpdateRequest(care_advice_enabled = value)
    }

    fun setWeeklyRecap(value: Boolean) = updatePrefs("weekly") {
        PreferencesUpdateRequest(weekly_recap_enabled = value)
    }

    fun setQuietHours(value: Boolean) = updatePrefs("quiet") {
        PreferencesUpdateRequest(quiet_hours_enabled = value)
    }

    fun applyTheme(mode: String) {
        if (_uiState.value.savingPref != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(savingPref = "theme") }
            try {
                val updated = repository.updateNotificationPreferences(
                    PreferencesUpdateRequest(theme_mode = mode)
                )
                themeStore.setMode(mode)
                _uiState.update { it.copy(savingPref = null, prefs = updated) }
                haptics.success()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        savingPref = null,
                        message = e.userMessage("Не удалось сохранить тему оформления.")
                    )
                }
            }
        }
    }

    private fun updatePrefs(key: String, request: () -> PreferencesUpdateRequest) {
        if (_uiState.value.savingPref != null || _uiState.value.prefs == null) return
        viewModelScope.launch {
            _uiState.update { it.copy(savingPref = key) }
            try {
                val updated = repository.updateNotificationPreferences(request())
                _uiState.update { it.copy(savingPref = null, prefs = updated) }
                haptics.success()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        savingPref = null,
                        message = e.userMessage("Не удалось сохранить настройку.")
                    )
                }
            }
        }
    }

    fun exportData(context: Context) {
        if (_uiState.value.exporting) return
        viewModelScope.launch {
            _uiState.update { it.copy(exporting = true, message = null) }
            try {
                val json = repository.exportData()
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("leika-export", json))
                _uiState.update {
                    it.copy(
                        exporting = false,
                        message = "Данные экспортированы и скопированы в буфер обмена"
                    )
                }
                haptics.success()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        exporting = false,
                        message = e.userMessage("Не удалось экспортировать данные.")
                    )
                }
            }
        }
    }

    fun deleteAccount(password: String) {
        if (_uiState.value.deletingAccount) return
        viewModelScope.launch {
            _uiState.update { it.copy(deletingAccount = true, message = null) }
            try {
                repository.deleteAccount(password)
                haptics.success()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        deletingAccount = false,
                        message = e.userMessage("Не удалось удалить аккаунт.")
                    )
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            haptics.success()
            authRepository.signOut()
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    override fun onCleared() {
        channelPollJob?.cancel()
    }

    companion object {
        fun factory(
            repository: LeikaRepository,
            authRepository: AuthRepository,
            haptics: Haptics,
            themeStore: ThemeStore,
            user: UserProfile
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ProfileViewModel(repository, authRepository, haptics, themeStore, user) }
        }
    }
}
