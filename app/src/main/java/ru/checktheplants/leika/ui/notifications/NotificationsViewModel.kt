package ru.checktheplants.leika.ui.notifications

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
import ru.checktheplants.leika.data.network.BotChannelDto
import ru.checktheplants.leika.data.network.BotLinkCodeResponse
import ru.checktheplants.leika.data.network.NotificationDto
import ru.checktheplants.leika.data.network.NotificationPreferencesDto
import ru.checktheplants.leika.data.network.PreferencesUpdateRequest
import ru.checktheplants.leika.data.repository.LeikaRepository
import ru.checktheplants.leika.ui.util.userMessage
import java.time.Instant
import java.time.format.DateTimeFormatter

data class NotificationsUiState(
    val loading: Boolean = true,
    val items: List<NotificationDto> = emptyList(),
    val unreadCount: Int = 0,
    val filter: String = "all",
    val category: String = "all",
    val busy: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val prefs: NotificationPreferencesDto? = null,
    val savingPref: String? = null,
    val channels: List<BotChannelDto> = emptyList(),
    val channelsLoading: Boolean = false,
    val channelsError: String? = null,
    val channelsBusy: String? = null,
    val linkCode: BotLinkCodeResponse? = null
)

class NotificationsViewModel(
    private val repository: LeikaRepository,
    private val haptics: Haptics
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()
    private var loaded = false

    init {
        loadPrefs()
    }

    private fun loadPrefs() {
        viewModelScope.launch {
            val prefs = runCatching { repository.notificationPreferences() }.getOrNull()
            if (prefs != null) _uiState.update { it.copy(prefs = prefs) }
        }
    }

    fun refresh() {
        if (_uiState.value.loading && loaded) return
        load(showLoading = !loaded)
    }

    fun setFilter(filter: String) {
        if (_uiState.value.filter == filter) return
        _uiState.update { it.copy(filter = filter) }
        load(showLoading = true)
    }

    fun setCategory(category: String) {
        if (_uiState.value.category == category) return
        _uiState.update { it.copy(category = category) }
        load(showLoading = true)
    }

    private fun load(showLoading: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = showLoading, error = null) }
            try {
                val response = repository.notifications(_uiState.value.filter, _uiState.value.category)
                loaded = true
                _uiState.update {
                    it.copy(
                        loading = false,
                        items = response.items,
                        unreadCount = response.unreadCount
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        error = e.userMessage("Не удалось загрузить уведомления.")
                    )
                }
            }
        }
    }

    fun markRead(id: Int) {
        val item = _uiState.value.items.firstOrNull { it.id == id } ?: return
        if (item.read_at != null) return
        viewModelScope.launch {
            try {
                repository.markNotificationRead(id)
                val now = DateTimeFormatter.ISO_INSTANT.format(Instant.now())
                _uiState.update { state ->
                    val updated = state.items.map {
                        if (it.id == id) it.copy(read_at = now) else it
                    }
                    state.copy(
                        items = if (state.filter == "unread") {
                            updated.filter { it.read_at == null }
                        } else {
                            updated
                        },
                        unreadCount = (state.unreadCount - 1).coerceAtLeast(0)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(message = e.userMessage("Не удалось отметить уведомление прочитанным."))
                }
            }
        }
    }

    
    fun markClicked(id: Int) {
        viewModelScope.launch {
            runCatching { repository.markNotificationClicked(id) }
        }
    }

    fun markAllRead() {
        val state = _uiState.value
        if (state.busy || state.unreadCount == 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true) }
            try {
                repository.markAllNotificationsRead()
                val now = DateTimeFormatter.ISO_INSTANT.format(Instant.now())
                _uiState.update {
                    val updated = it.items.map { item ->
                        if (item.read_at == null) item.copy(read_at = now) else item
                    }
                    it.copy(
                        busy = false,
                        items = if (it.filter == "unread") emptyList() else updated,
                        unreadCount = 0,
                        message = "Все уведомления прочитаны"
                    )
                }
                haptics.success()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        busy = false,
                        message = e.userMessage("Не удалось отметить уведомления прочитанными.")
                    )
                }
            }
        }
    }

    fun setDeliveryMode(mode: String) {
        updatePrefs("delivery") { PreferencesUpdateRequest(delivery_mode = mode) }
    }

    fun saveQuietHours(enabled: Boolean, start: String, end: String) {
        updatePrefs("quiet") {
            PreferencesUpdateRequest(
                quiet_hours_enabled = enabled,
                quiet_hours_start = start,
                quiet_hours_end = end
            )
        }
    }

    private fun updatePrefs(key: String, request: () -> PreferencesUpdateRequest) {
        if (_uiState.value.savingPref != null) return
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

    fun loadChannels() {
        viewModelScope.launch {
            _uiState.update { it.copy(channelsLoading = true, channelsError = null) }
            try {
                val response = repository.botChannels()
                _uiState.update {
                    it.copy(channels = response.channels, channelsLoading = false)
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

    fun createLinkCode(channel: String) {
        if (_uiState.value.channelsBusy != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(channelsBusy = "code:$channel", channelsError = null) }
            try {
                val code = repository.createBotLinkCode(channel)
                _uiState.update { it.copy(channelsBusy = null, linkCode = code) }
                haptics.success()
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

    fun unlinkChannel(channel: String) {
        if (_uiState.value.channelsBusy != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(channelsBusy = "unlink:$channel", channelsError = null) }
            try {
                repository.unlinkBot(channel)
                _uiState.update {
                    it.copy(
                        channelsBusy = null,
                        linkCode = if (it.linkCode?.channel == channel) null else it.linkCode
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

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    companion object {
        fun factory(repository: LeikaRepository, haptics: Haptics): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { NotificationsViewModel(repository, haptics) }
            }
    }
}
