package ru.checktheplants.leika.ui.plants

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import ru.checktheplants.leika.data.network.PlantDto
import ru.checktheplants.leika.ui.auth.AuthFormErrorBanner
import ru.checktheplants.leika.ui.auth.AuthPillButton
import ru.checktheplants.leika.ui.auth.AuthPrimaryButton
import ru.checktheplants.leika.ui.auth.AuthTextField
import ru.checktheplants.leika.ui.components.AppCard
import ru.checktheplants.leika.ui.components.AppTopBar
import ru.checktheplants.leika.ui.components.ErrorContent
import ru.checktheplants.leika.ui.components.LoadingContent
import ru.checktheplants.leika.ui.components.LocalHaptics
import ru.checktheplants.leika.ui.components.SectionTitle
import ru.checktheplants.leika.ui.components.StatusPill
import ru.checktheplants.leika.ui.components.WebPillButton
import ru.checktheplants.leika.ui.util.PlantTone
import ru.checktheplants.leika.ui.util.careActionTitle
import ru.checktheplants.leika.ui.util.formatIsoDate
import ru.checktheplants.leika.ui.util.plantStatusText
import ru.checktheplants.leika.ui.util.plantTone
import ru.checktheplants.leika.ui.util.timeOfDayLabel

private val careCodes = listOf(
    "fertilize", "spray", "leaf_clean", "rotate", "pest_check", "humidity_support"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlantDetailScreen(
    viewModel: PlantDetailViewModel,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleted: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptics = LocalHaptics.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showFertilizeDialog by remember { mutableStateOf(false) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.load()
        }
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(state.deleted) {
        if (state.deleted) onDeleted()
    }

    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        AppTopBar(
            title = state.plant?.name ?: "Растение",
            subtitle = state.plant?.let { plant ->
                listOfNotNull(
                    plant.species?.takeIf { it.isNotBlank() },
                    plant.location?.takeIf { it.isNotBlank() }
                ).joinToString(" · ").takeIf { it.isNotBlank() }
            },
            onBack = onBack,
            actions = {
                if (state.plant != null) {
                    TextButton(onClick = {
                        haptics?.click()
                        onEdit()
                    }) {
                        Text("Изменить", color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        )

        Box(modifier = Modifier.weight(1f)) {
            when {
                state.loading && state.plant == null -> LoadingContent()
                state.plant == null -> ErrorContent(
                    message = state.error ?: "Растение не найдено.",
                    onRetry = { viewModel.load() }
                )
                else -> {
                    val plant = state.plant!!
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                    ) {
                        state.error?.let {
                            AuthFormErrorBanner(it)
                            Spacer(Modifier.height(12.dp))
                        }
                        WateringCard(plant = plant, state = state, viewModel = viewModel)
                        Spacer(Modifier.height(14.dp))

                        SectionTitle("Уход")
                        AppCard {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                careCodes.forEach { code ->
                                    AuthPillButton(
                                        text = careActionTitle(code),
                                        onClick = {
                                            if (code == "fertilize") {
                                                showFertilizeDialog = true
                                            } else {
                                                viewModel.care(code)
                                            }
                                        },
                                        filled = false,
                                        enabled = state.busyAction == null
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))

                        SectionTitle("История поливов")
                        AppCard {
                            if (state.history.isEmpty()) {
                                Text(
                                    text = "Пока нет отметок о поливе.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                state.history.forEachIndexed { index, log ->
                                    Column {
                                        Text(
                                            text = when (log.action) {
                                                "watered" -> "Полив"
                                                "skipped" -> "Пропуск полива"
                                                else -> log.action ?: "Полив"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = formatIsoDate(log.action_at ?: log.scheduled_for),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        log.note?.takeIf { it.isNotBlank() }?.let { note ->
                                            Text(
                                                text = note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (index != state.history.lastIndex) {
                                        Spacer(Modifier.height(10.dp))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))

                        if (state.careLogs.isNotEmpty()) {
                            SectionTitle("Журнал ухода")
                            AppCard {
                                state.careLogs.forEachIndexed { index, log ->
                                    Column {
                                        Text(
                                            text = log.title ?: careActionTitle(log.action_code.orEmpty()),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val extra = listOfNotNull(
                                            log.product_name?.takeIf { it.isNotBlank() },
                                            log.dose?.takeIf { it.isNotBlank() }
                                        ).joinToString(" · ")
                                        if (extra.isNotBlank()) {
                                            Text(
                                                text = extra,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = formatIsoDate(log.performed_at),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (index != state.careLogs.lastIndex) {
                                        Spacer(Modifier.height(10.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                        }

                        TextButton(
                            onClick = {
                                haptics?.click()
                                showDeleteDialog = true
                            },
                            enabled = state.busyAction == null,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = if (state.busyAction == "delete") "Удаляем…" else "Удалить растение",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
            )
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Удалить растение?") },
            text = { Text("Растение и его история будут удалены. Это действие нельзя отменить.") },
            confirmButton = {
            TextButton(onClick = {
                haptics?.click()
                showDeleteDialog = false
                viewModel.delete()
                }) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    haptics?.tick()
                    showDeleteDialog = false
                }) {
                    Text("Отмена")
                }
            }
        )
    }

    state.healthResult?.let { result ->
        AlertDialog(
            onDismissRequest = viewModel::dismissHealthResult,
            title = { Text("Проверка здоровья") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = result,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
            TextButton(onClick = {
                haptics?.tick()
                viewModel.dismissHealthResult()
            }) { Text("Закрыть") }
            }
        )
    }

    if (showFertilizeDialog) {
        FertilizeDialog(
            onDismiss = { showFertilizeDialog = false },
            onConfirm = { product, dose ->
                showFertilizeDialog = false
                viewModel.care("fertilize", product, dose)
            }
        )
    }
}

@Composable
private fun WateringCard(
    plant: PlantDto,
    state: PlantDetailUiState,
    viewModel: PlantDetailViewModel
) {
    val tone = plantTone(plant)
    val toneColor = when (tone) {
        PlantTone.Missed -> MaterialTheme.colorScheme.error
        PlantTone.Due -> Color(0xFF1F6E73)
        PlantTone.Paused -> MaterialTheme.colorScheme.onSurfaceVariant
        PlantTone.Normal -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    AppCard {
        StatusPill(text = plantStatusText(plant), color = toneColor)
        Spacer(Modifier.height(12.dp))
        InfoRow("Интервал", "каждые ${plant.watering_interval_days ?: 7} дн.")
        InfoRow("Время полива", timeOfDayLabel(plant.watering_time_of_day))
        InfoRow("Последний полив", formatIsoDate(plant.last_watered_at))
        InfoRow("Следующий полив", formatIsoDate(plant.next_watering_at))
        plant.description?.takeIf { it.isNotBlank() }?.let { description ->
            Spacer(Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AuthPrimaryButton(
                text = if (state.busyAction == "water") "Поливаю…" else "Полить",
                onClick = viewModel::water,
                loading = state.busyAction == "water",
                enabled = state.busyAction == null,
                modifier = Modifier.weight(1f)
            )
            AuthPillButton(
                text = if (state.busyAction == "skip") "Пропускаем…" else "Пропустить день",
                onClick = viewModel::skip,
                filled = false,
                enabled = state.busyAction == null,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))
        WebPillButton(
            text = if (state.healthBusy) "Проверяем здоровье…" else "Проверить здоровье по фото",
            onClick = viewModel::checkHealth,
            filled = false,
            enabled = state.busyAction == null && !state.healthBusy,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun FertilizeDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var product by remember { mutableStateOf("") }
    var dose by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val haptics = LocalHaptics.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Подкормка") },
        text = {
            Column {
                AuthTextField(
                    value = product,
                    onValueChange = {
                        product = it
                        error = null
                    },
                    label = "Средство",
                    placeholder = "Например, удобрение для лиственных"
                )
                Spacer(Modifier.height(10.dp))
                AuthTextField(
                    value = dose,
                    onValueChange = { dose = it },
                    label = "Доза (необязательно)",
                    placeholder = "По инструкции"
                )
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                haptics?.click()
                if (product.isBlank()) {
                    error = "Укажите средство для подкормки."
                } else {
                    onConfirm(product, dose)
                }
            }) {
                Text("Отметить")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                haptics?.tick()
                onDismiss()
            }) {
                Text("Отмена")
            }
        }
    )
}
