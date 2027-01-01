package ru.checktheplants.leika.ui.plants

import android.content.Context
import android.content.Intent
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
import ru.checktheplants.leika.data.network.CareScheduleItemDto
import ru.checktheplants.leika.data.network.CareStreakDto
import ru.checktheplants.leika.data.network.ApiException
import ru.checktheplants.leika.data.network.PlantCreateRequest
import ru.checktheplants.leika.data.network.PlantDto
import ru.checktheplants.leika.data.repository.LeikaRepository
import ru.checktheplants.leika.ui.util.userMessage
import java.time.LocalDate

data class PlantsUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val plants: List<PlantDto> = emptyList(),
    val streak: CareStreakDto? = null,
    val wateringIds: Set<Int> = emptySet(),
    val careToday: List<CareScheduleItemDto> = emptyList(),
    val careBusy: String? = null,
    val multiBusy: Boolean = false,
    val shareBusy: Boolean = false,
    val error: String? = null,
    val message: String? = null
)

class PlantsViewModel(
    private val repository: LeikaRepository,
    private val haptics: Haptics
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlantsUiState())
    val uiState: StateFlow<PlantsUiState> = _uiState.asStateFlow()
    private var hasLoaded = false

    fun refresh() {
        if (_uiState.value.loading && hasLoaded) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    loading = !hasLoaded,
                    refreshing = hasLoaded,
                    error = null
                )
            }
            try {
                val plants = repository.plants()
                val streak = runCatching { repository.careStreak() }.getOrNull()
                val todayIso = LocalDate.now().toString()
                val care = runCatching { repository.careSchedule() }
                    .getOrNull()?.items.orEmpty().filter { it.date == todayIso }
                hasLoaded = true
                _uiState.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        plants = plants,
                        streak = streak ?: it.streak,
                        careToday = care,
                        error = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = e.userMessage("Не удалось загрузить растения.")
                    )
                }
            }
        }
    }

    fun water(plantId: Int) {
        if (_uiState.value.wateringIds.contains(plantId)) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(wateringIds = it.wateringIds + plantId, message = null)
            }
            try {
                val outcome = repository.waterPlant(plantId)
                haptics.success()
                val message = when {
                    outcome.queued ->
                        "Отметка сохранена и отправится автоматически"
                    outcome.alreadyWatered ->
                        "Полив уже отмечен: ${outcome.plant?.name ?: "растение"}"
                    else -> "Полито: ${outcome.plant?.name ?: "растение"}"
                }
                if (outcome.queued) {
                    val updated = outcome.plant
                    _uiState.update { state ->
                        state.copy(
                            plants = if (updated != null) {
                                state.plants.map { if (it.id == updated.id) updated else it }
                            } else {
                                state.plants
                            },
                            wateringIds = state.wateringIds - plantId,
                            message = message
                        )
                    }
                } else {
                    _uiState.update { it.copy(message = message) }
                    reloadSilently()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()

                _uiState.update {
                    it.copy(message = e.userMessage("Не удалось отметить полив."))
                }
            } finally {
                _uiState.update { it.copy(wateringIds = it.wateringIds - plantId) }
            }
        }
    }

    private suspend fun reloadSilently() {
        try {
            val plants = repository.plants()
            _uiState.update { it.copy(plants = plants) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun completeCareTask(item: CareScheduleItemDto) {
        val key = "care:${item.plant_id}:${item.action_code}"
        if (_uiState.value.careBusy != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(careBusy = key, message = null) }
            try {
                repository.createCareAction(
                    item.plant_id,
                    CareActionRequest(action_code = item.action_code)
                )
                haptics.success()
                _uiState.update {
                    it.copy(
                        careBusy = null,
                        message = "Отмечено: ${item.title ?: item.action_code}"
                    )
                }
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        careBusy = null,
                        message = e.userMessage("Не удалось отметить уход.")
                    )
                }
            }
        }
    }

    fun removePlant(id: Int) {
        viewModelScope.launch {
            try {
                repository.deletePlant(id)
                _uiState.update { state -> state.copy(plants = state.plants.filterNot { it.id == id }) }
                reloadSilently()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(message = "Не удалось удалить растение. Обновите список.") }
            }
        }
    }

    fun addMultiple(names: List<String>, interval: Int) {
        if (_uiState.value.multiBusy) return
        val clean = names.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (clean.isEmpty()) {
            _uiState.update { it.copy(message = "Введите хотя бы одно название растения.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(multiBusy = true, message = null) }
            var added = 0
            val failed = ArrayList<String>()
            for (name in clean) {
                try {
                    repository.createPlant(
                        PlantCreateRequest(
                            name = name,
                            watering_interval_days = interval,
                            watering_time_of_day = "morning",
                            notify_morning = true,
                            notify_day_before = false
                        )
                    )
                    added++
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failed.add(name)
                }
            }
            if (failed.isEmpty()) haptics.success() else haptics.error()
            _uiState.update {
                it.copy(
                    multiBusy = false,
                    message = buildString {
                        append("Добавлено: $added")
                        if (failed.isNotEmpty()) {
                            append(". Не добавлены: ${failed.joinToString(", ")}")
                        }
                    }
                )
            }
            refresh()
        }
    }

    fun shareGarden(context: Context) {
        if (_uiState.value.shareBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(shareBusy = true, message = null) }
            try {
                val share = repository.gardenShare().share
                val url = share?.url?.takeIf { it.isNotBlank() }
                    ?: share?.path?.let { "https://checktheplants.ru$it" }
                    ?: throw ApiException(0, "Сервер не вернул ссылку на сад. Попробуйте ещё раз.")
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Мой сад в «Лейке»")
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Мой сад в «Лейке» — коллекция комнатных растений и напоминания об уходе. Посмотрите, что у меня растёт: $url"
                    )
                }
                context.startActivity(Intent.createChooser(intent, "Поделиться садом"))
                haptics.success()
                _uiState.update { it.copy(shareBusy = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(
                        shareBusy = false,
                        message = e.userMessage("Не удалось создать ссылку на сад.")
                    )
                }
            }
        }
    }

    companion object {
        fun factory(repository: LeikaRepository, haptics: Haptics): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { PlantsViewModel(repository, haptics) }
            }
    }
}
