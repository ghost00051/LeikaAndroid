package ru.checktheplants.leika.ui.chat

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.checktheplants.leika.core.Haptics
import ru.checktheplants.leika.data.network.ChatSessionDto
import ru.checktheplants.leika.data.repository.LeikaRepository
import ru.checktheplants.leika.ui.util.userMessage

data class ChatMessageUi(
    val role: String,
    val text: String,
    val createdAt: String? = null,
    val photoUrl: String? = null
)

data class ChatUiState(
    val loading: Boolean = true,
    val messages: List<ChatMessageUi> = emptyList(),
    val input: String = "",
    val sending: Boolean = false,
    val sessionId: String? = null,
    val error: String? = null,
    val sessions: List<ChatSessionDto> = emptyList(),
    val sessionsLoading: Boolean = false,
    val showHistory: Boolean = false
)

class ChatViewModel(
    private val repository: LeikaRepository,
    private val haptics: Haptics
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    init {
        reloadHistory()
        loadSessions()
    }

    fun reloadHistory() {
        loadHistory(null)
    }

    private fun loadHistory(sessionId: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null) }
            try {
                val history = repository.chatHistory(sessionId)
                _uiState.update {
                    it.copy(
                        loading = false,
                        messages = history.items.map { item ->
                            ChatMessageUi(
                                role = item.role ?: "assistant",
                                text = item.text.orEmpty(),
                                createdAt = item.createdAt,
                                photoUrl = item.photoUrl
                            )
                        },
                        sessionId = history.sessionId
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(loading = false, error = e.userMessage("Не удалось загрузить историю чата."))
                }
            }
        }
    }

    fun loadSessions() {
        viewModelScope.launch {
            _uiState.update { it.copy(sessionsLoading = true) }
            try {
                val response = repository.chatSessions()
                _uiState.update { it.copy(sessions = response.items, sessionsLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(sessionsLoading = false) }
            }
        }
    }

    fun openHistory() {
        _uiState.update { it.copy(showHistory = true) }
        loadSessions()
    }

    fun closeHistory() {
        _uiState.update { it.copy(showHistory = false) }
    }

    fun selectSession(sessionId: String) {
        _uiState.update { it.copy(showHistory = false) }
        loadHistory(sessionId)
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            try {
                repository.deleteChatSession(sessionId)
                _uiState.update { state ->
                    state.copy(
                        sessions = state.sessions.filter { it.id != sessionId },
                        messages = if (state.sessionId == sessionId) emptyList() else state.messages,
                        sessionId = if (state.sessionId == sessionId) null else state.sessionId,
                        error = null
                    )
                }
                haptics.success()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update { it.copy(error = e.userMessage("Не удалось удалить чат.")) }
            }
        }
    }

    fun onInputChange(value: String) {
        if (value.length > 1000) return
        _uiState.update { it.copy(input = value, error = null) }
    }

    fun send(preset: String? = null) {
        val state = _uiState.value
        if (state.sending) return
        val text = (preset ?: state.input).trim()
        if (text.isEmpty()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    messages = it.messages + ChatMessageUi(role = "user", text = text),
                    input = "",
                    sending = true,
                    error = null
                )
            }
            try {
                val response = repository.sendChat(text, state.sessionId)
                val answer = response.text?.takeIf { it.isNotBlank() }
                    ?: "Не удалось получить ответ. Попробуйте переформулировать вопрос."
                _uiState.update {
                    it.copy(
                        messages = it.messages + ChatMessageUi(role = "assistant", text = answer),
                        sessionId = response.sessionId ?: it.sessionId,
                        sending = false
                    )
                }
                haptics.success()
                loadSessions()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        sending = false,
                        error = e.userMessage("Не удалось отправить сообщение.")
                    )
                }
            }
        }
    }

    fun sendPhoto(context: Context, uri: Uri) {
        val state = _uiState.value
        if (state.sending) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    messages = it.messages + ChatMessageUi(
                        role = "user",
                        text = "Фото растения для диагностики",
                        photoUrl = uri.toString()
                    ),
                    sending = true,
                    error = null
                )
            }
            try {
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                } ?: throw IllegalStateException("Не удалось прочитать файл")
                if (bytes.size > 5 * 1024 * 1024) {
                    throw IllegalArgumentException("Фото больше 5 МБ. Выберите файл поменьше.")
                }
                val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
                val response = repository.sendChatPhoto(bytes, mimeType, state.sessionId, null)
                val answer = response.text?.takeIf { it.isNotBlank() }
                    ?: "Не удалось получить ответ по фото. Попробуйте ещё раз."
                _uiState.update {
                    it.copy(
                        messages = it.messages + ChatMessageUi(role = "assistant", text = answer),
                        sessionId = response.sessionId ?: it.sessionId,
                        sending = false
                    )
                }
                haptics.success()
                loadSessions()
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                haptics.error()
                _uiState.update {
                    it.copy(sending = false, error = e.message ?: "Фото больше 5 МБ.")
                }
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        sending = false,
                        error = e.userMessage("Не удалось отправить фото.")
                    )
                }
            }
        }
    }

    fun newChat() {
        _uiState.update {
            it.copy(messages = emptyList(), sessionId = null, error = null, input = "")
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    companion object {
        fun factory(repository: LeikaRepository, haptics: Haptics): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { ChatViewModel(repository, haptics) }
            }
    }
}
