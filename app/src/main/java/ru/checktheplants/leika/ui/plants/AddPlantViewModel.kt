package ru.checktheplants.leika.ui.plants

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
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import ru.checktheplants.leika.core.Haptics
import ru.checktheplants.leika.data.network.PlantCreateRequest
import ru.checktheplants.leika.data.network.PlantUpdateRequest
import ru.checktheplants.leika.data.repository.LeikaRepository
import ru.checktheplants.leika.ui.util.userMessage

data class AddPlantUiState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val isEdit: Boolean = false,
    val name: String = "",
    val species: String = "",
    val suggesting: Boolean = false,
    val suggestionError: String? = null,
    val location: String = "",
    val description: String = "",
    val intervalText: String = "7",
    val timeOfDay: String = "morning",
    val notifyMorning: Boolean = true,
    val notifyDayBefore: Boolean = false,
    val light: String = "",
    val adviceText: String? = null,
    val adviceLoading: Boolean = false,
    val photoUrls: List<String> = emptyList(),
    val photoBusy: Boolean = false,
    val photoError: String? = null,
    val nameError: String? = null,
    val intervalError: String? = null,
    val error: String? = null,
    val saved: Boolean = false
)

class AddPlantViewModel(
    private val repository: LeikaRepository,
    private val plantId: Int?,
    private val haptics: Haptics
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddPlantUiState(isEdit = plantId != null))
    val uiState: StateFlow<AddPlantUiState> = _uiState.asStateFlow()

    init {
        if (plantId != null) load()
    }

    fun retryLoad() = load()

    private fun load() {
        val id = plantId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null) }
            try {
                val plant = repository.plant(id)
                _uiState.update {
                    it.copy(
                        loading = false,
                        isEdit = true,
                        name = plant.name,
                        species = plant.species.orEmpty(),
                        location = plant.location.orEmpty(),
                        description = plant.description.orEmpty(),
                        intervalText = (plant.watering_interval_days ?: 7).toString(),
                        timeOfDay = plant.watering_time_of_day ?: "morning",
                        notifyMorning = plant.notify_morning ?: true,
                        notifyDayBefore = plant.notify_day_before ?: false,
                        light = runCatching {
                            plant.metadata?.jsonObject?.get("care_hints")
                                ?.jsonObject?.get("light")?.jsonPrimitive?.contentOrNull
                        }.getOrNull().orEmpty(),
                        photoUrls = plant.photos.mapNotNull { it.url }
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

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value, nameError = null, error = null) }
    }

    fun onSpeciesChange(value: String) {
        _uiState.update { it.copy(species = value, suggestionError = null, error = null) }
    }

    fun onLocationChange(value: String) {
        _uiState.update { it.copy(location = value, error = null) }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value, error = null) }
    }

    fun onIntervalChange(value: String) {
        _uiState.update {
            it.copy(intervalText = value.filter { ch -> ch.isDigit() }.take(3), intervalError = null, error = null)
        }
    }

    fun onTimeOfDayChange(value: String) {
        _uiState.update { it.copy(timeOfDay = value) }
    }

    fun onNotifyMorningChange(value: Boolean) {
        _uiState.update { it.copy(notifyMorning = value) }
    }

    fun onNotifyDayBeforeChange(value: Boolean) {
        _uiState.update { it.copy(notifyDayBefore = value) }
    }

    fun onLightChange(value: String) {
        _uiState.update { it.copy(light = if (it.light == value) "" else value) }
    }

    fun suggestSpecies() {
        val original = _uiState.value
        val name = original.name.trim()
        if (name.isBlank() || original.suggesting) return
        _uiState.update { it.copy(suggesting = true, suggestionError = null) }
        viewModelScope.launch {
            val result = try {
                repository.suggestSpecies(name)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            _uiState.update {
                if (it.name.trim() != name || it.species != original.species) it.copy(suggesting = false)
                else it.copy(
                    suggesting = false,
                    species = result ?: it.species,
                    suggestionError = if (result == null) "Не удалось определить вид. Введите его вручную." else null
                )
            }
        }
    }

    fun requestAdvice() {
        val state = _uiState.value
        if (state.adviceLoading) return
        val name = state.name.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(nameError = "Введите название растения.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(adviceLoading = true, adviceText = null) }
            try {
                val advice = repository.wateringAdvice(
                    name = name,
                    species = state.species.trim().takeIf { it.isNotEmpty() },
                    location = state.location.trim().takeIf { it.isNotEmpty() }
                )
                val interval = advice.intervalDays
                val text = when {
                    interval != null -> {
                        val reason = advice.reason?.takeIf { it.isNotBlank() }
                        "Рекомендуемый интервал: $interval дн." + (reason?.let { " $it" } ?: "")
                    }
                    !advice.question.isNullOrBlank() -> advice.question
                    else -> advice.reason ?: "Не удалось получить рекомендацию."
                }
                _uiState.update {
                    it.copy(
                        adviceLoading = false,
                        adviceText = text,
                        intervalText = interval?.toString() ?: it.intervalText
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        adviceLoading = false,
                        adviceText = e.userMessage("Не удалось получить подсказку.")
                    )
                }
            }
        }
    }

    fun addPhoto(context: Context, uri: Uri, capture: java.io.File? = null) {
        if (_uiState.value.photoBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(photoBusy = true, photoError = null) }
            try {
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            if (output.size() + count > 5 * 1024 * 1024) {
                                throw IllegalArgumentException("Фото больше 5 МБ. Выберите файл поменьше.")
                            }
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    }
                } ?: throw IllegalStateException("Не удалось прочитать файл")
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                val url = repository.uploadPlantPhoto(bytes, mime)
                if (plantId != null) {
                    repository.addPlantPhotos(plantId, listOf(url))
                }
                _uiState.update {
                    it.copy(photoBusy = false, photoUrls = it.photoUrls + url)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        photoBusy = false,
                        photoError = if (e is IllegalArgumentException && e.message?.startsWith("Фото больше") == true)
                            e.message else e.userMessage("Не удалось загрузить фото.")
                    )
                }
            } finally {
                capture?.delete()
            }
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.saving) return

        val name = state.name.trim()
        val species = state.species.trim()
        val location = state.location.trim()
        val description = state.description.trim()
        val interval = state.intervalText.toIntOrNull()

        val nameError = when {
            name.isEmpty() -> "Введите название растения."
            name.length > 255 -> "Название не должно превышать 255 символов."
            else -> null
        }
        val intervalError = when {
            interval == null || interval < 1 || interval > 365 ->
                "Интервал полива — целое число от 1 до 365 дней."
            else -> null
        }
        val extraError = when {
            species.length > 255 -> "Вид не должен превышать 255 символов."
            location.length > 255 -> "Местоположение не должно превышать 255 символов."
            description.length > 10000 -> "Описание слишком длинное."
            else -> null
        }
        if (nameError != null || intervalError != null || extraError != null) {
            haptics.error()
            _uiState.update {
                it.copy(nameError = nameError, intervalError = intervalError, error = extraError)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(saving = true, error = null) }
            try {
                if (plantId == null) {
                    repository.createPlant(
                        PlantCreateRequest(
                            name = name,
                            species = species.takeIf { it.isNotEmpty() },
                            location = location.takeIf { it.isNotEmpty() },
                            description = description.takeIf { it.isNotEmpty() },
                            watering_interval_days = interval ?: 7,
                            watering_time_of_day = state.timeOfDay,
                            notify_morning = state.notifyMorning,
                            notify_day_before = state.notifyDayBefore,
                            photos = state.photoUrls,
                            metadata = if (state.light.isNotBlank()) {
                                buildJsonObject {
                                    putJsonObject("care_hints") { put("light", state.light) }
                                }
                            } else {
                                null
                            }
                        )
                    )
                } else {
                    repository.updatePlant(
                        plantId,
                        PlantUpdateRequest(
                            name = name,
                            species = species.takeIf { it.isNotEmpty() },
                            location = location.takeIf { it.isNotEmpty() },
                            description = description.takeIf { it.isNotEmpty() },
                            watering_interval_days = interval ?: 7,
                            watering_time_of_day = state.timeOfDay,
                            notify_morning = state.notifyMorning,
                            notify_day_before = state.notifyDayBefore
                        )
                    )
                }
                haptics.success()
                _uiState.update { it.copy(saving = false, saved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                haptics.error()
                _uiState.update {
                    it.copy(saving = false, error = e.userMessage("Не удалось сохранить растение."))
                }
            }
        }
    }

    companion object {
        fun factory(
            repository: LeikaRepository,
            plantId: Int?,
            haptics: Haptics
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { AddPlantViewModel(repository, plantId, haptics) }
        }
    }
}
