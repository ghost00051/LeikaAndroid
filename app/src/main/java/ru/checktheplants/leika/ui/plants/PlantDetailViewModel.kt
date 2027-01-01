package ru.checktheplants.leika.ui.plants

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
import ru.checktheplants.leika.data.network.CareActionRequest
import ru.checktheplants.leika.data.network.CareLogDto
import ru.checktheplants.leika.data.network.PlantDto
import ru.checktheplants.leika.data.network.WateringLogDto
import ru.checktheplants.leika.data.repository.LeikaRepository
import ru.checktheplants.leika.ui.util.careActionTitle
import ru.checktheplants.leika.ui.util.userMessage

data class PlantDetailUiState(
    val loading: Boolean = true,
    val plant: PlantDto? = null,
    val history: List<WateringLogDto> = emptyList(),
    val careLogs: List<CareLogDto> = emptyList(),
    val busyAction: String? = null,
    val error: String? = null,
    val message: String? = null,
    val deleted: Boolean = false,
    val healthBusy: Boolean = false,
    val healthResult: String? = null
)

class PlantDetailViewModel(
    private val repository: LeikaRepository,
    private val plantId: Int,
    private val haptics: Haptics
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlantDetailUiState())
    val uiState: StateFlow<PlantDetailUiState> = _uiState.asStateFlow()
    private var loadedOnce = false

    fun load() {
        if (_uiState.value.loading && loadedOnce) return
        viewModelScope.launch {
            _uiState.update { it.copy(loading = it.plant == null, error = null) }
            try {
                val plant = repository.plant(plantId)
                val history = runCatching { repository.plantHistory(plantId) }.getOrNull()?.items.orEmpty()
                val care = runCatching { repository.careActions(plantId) }.getOrNull()?.items.orEmpty()
                loadedOnce = true
                _uiState.update {
                    it.copy(
                        loading = false,
                        plant = plant,
                        history = history,
                        careLogs = care
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(loading = false, error = e.userMessage("Не удалось загрузить растение."))
                }
            }
        }
    }

    fun water() {
        if (_uiState.value.busyAction != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = "water", message = null) }
            try {
                val outcome = repository.waterPlant(plantId)
                haptics.success()
                val message = when {
                    outcome.queued ->
                        "Отметка сохранена и отправится автоматически"
                    outcome.alreadyWatered -> "Полив уже отмечен — график не изменился."
                    else -> "Полито!"
                }
                _uiState.update {
                    it.copy(
                        busyAction = null,
                        message = message,
                        plant = outcome.plant ?: it.plant
                    )
                }
                if (!outcome.queued) reload()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        busyAction = null,
                        message = e.userMessage("Не удалось отметить полив.")
                    )
                }
            }
        }
    }

    fun skip() = action("skip", "Полив пропущен — график сдвинут") {
        repository.skipPlant(plantId, 1)
    }

    fun care(code: String, product: String? = null, dose: String? = null) =
        action("care:$code", "Отмечено: ${careActionTitle(code)}") {
            repository.createCareAction(
                plantId,
                CareActionRequest(
                    action_code = code,
                    product_name = product?.trim()?.takeIf { it.isNotEmpty() },
                    dose = dose?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        }

    fun delete() {
        if (_uiState.value.busyAction != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = "delete", message = null) }
            try {
                repository.deletePlant(plantId)
                haptics.success()
                _uiState.update { it.copy(busyAction = null, deleted = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        busyAction = null,
                        message = e.userMessage("Не удалось удалить растение.")
                    )
                }
            }
        }
    }

    private fun action(key: String, successMessage: String, block: suspend () -> Unit) {
        if (_uiState.value.busyAction != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = key, message = null) }
            try {
                block()
                haptics.success()
                _uiState.update { it.copy(busyAction = null, message = successMessage) }
                reload()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        busyAction = null,
                        message = e.userMessage("Не удалось выполнить действие.")
                    )
                }
            }
        }
    }

    private suspend fun reload() {
        try {
            val plant = repository.plant(plantId)
            val history = runCatching { repository.plantHistory(plantId) }.getOrNull()?.items.orEmpty()
            val care = runCatching { repository.careActions(plantId) }.getOrNull()?.items.orEmpty()
            _uiState.update { it.copy(plant = plant, history = history, careLogs = care) }
        } catch (_: Exception) {
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun checkHealth() {
        val plant = _uiState.value.plant ?: return
        if (_uiState.value.healthBusy) return
        val photoUrl = plant.photos.firstOrNull()?.url
        if (photoUrl.isNullOrBlank()) {
            _uiState.update {
                it.copy(message = "Сначала добавьте фото растения — без него проверка недоступна.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(healthBusy = true, message = null) }
            try {
                val result = repository.healthCheck(plantId, photoUrl)
                haptics.success()
                _uiState.update {
                    it.copy(
                        healthBusy = false,
                        healthResult = result.text?.takeIf { text -> text.isNotBlank() }
                            ?: "Диагностика сохранена в карточке растения."
                    )
                }
                reload()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        healthBusy = false,
                        message = e.userMessage("Не удалось проверить здоровье. Попробуйте ещё раз.")
                    )
                }
            }
        }
    }

    fun dismissHealthResult() {
        _uiState.update { it.copy(healthResult = null) }
    }

    companion object {
        fun factory(
            repository: LeikaRepository,
            plantId: Int,
            haptics: Haptics
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { PlantDetailViewModel(repository, plantId, haptics) }
        }
    }
}
