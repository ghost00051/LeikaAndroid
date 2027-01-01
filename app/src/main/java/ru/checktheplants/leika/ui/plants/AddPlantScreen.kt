package ru.checktheplants.leika.ui.plants

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.checktheplants.leika.R
import ru.checktheplants.leika.ui.auth.AuthCheckbox
import ru.checktheplants.leika.ui.auth.AuthFormErrorBanner
import ru.checktheplants.leika.ui.auth.AuthPillButton
import ru.checktheplants.leika.ui.auth.AuthPrimaryButton
import ru.checktheplants.leika.ui.auth.AuthTextField
import ru.checktheplants.leika.ui.components.AppCard
import ru.checktheplants.leika.ui.components.AppTopBar
import ru.checktheplants.leika.ui.components.ErrorContent
import ru.checktheplants.leika.ui.components.LoadingContent
import ru.checktheplants.leika.ui.components.LocalHaptics
import ru.checktheplants.leika.ui.components.WebPillButton
import ru.checktheplants.leika.ui.util.absoluteMediaUrl

@Composable
fun AddPlantScreen(
    viewModel: AddPlantViewModel,
    onMulti: () -> Unit = {},
    onDone: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    var step by rememberSaveable { androidx.compose.runtime.mutableIntStateOf(1) }
    var validation by rememberSaveable { mutableStateOf<String?>(null) }
    val scroll = rememberScrollState()
    fun goBack() {
        if (step > 1) step-- else onBack()
    }
    BackHandler(enabled = step > 1) { goBack() }
    LaunchedEffect(step) { validation = null; scroll.scrollTo(0) }
    LaunchedEffect(state.error) { if (state.error != null) scroll.scrollTo(0) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) viewModel.addPhoto(context, uri)
    }

    var choosePhoto by rememberSaveable { mutableStateOf(false) }
    var capturePath by rememberSaveable { mutableStateOf<String?>(null) }
    fun cameraUri(file: java.io.File) =
        FileProvider.getUriForFile(context, context.packageName + ".plantphotos", file)
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        capturePath?.let {
            val file = java.io.File(it)
            if (success) viewModel.addPhoto(context.applicationContext, cameraUri(file), file) else file.delete()
        }
        capturePath = null
    }
    if (choosePhoto) {
        AlertDialog(
            onDismissRequest = { choosePhoto = false },
            title = { Text("Фото растения") },
            text = {
                Column {
                    TextButton(onClick = {
                        choosePhoto = false
                        try {
                            val folder = java.io.File(context.cacheDir, "plant-camera")
                            folder.mkdirs()
                            val file = java.io.File.createTempFile("photo", ".jpg", folder)
                            capturePath = file.path
                            camera.launch(cameraUri(file))
                        } catch (_: Exception) {
                            capturePath?.let { java.io.File(it).delete() }
                            capturePath = null
                            validation = "Камера недоступна. Выберите фото из галереи."
                        }
                    }) { Text("Сфотографировать") }
                    TextButton(onClick = {
                        choosePhoto = false
                        photoPicker.launch("image/*")
                    }) { Text("Выбрать из галереи") }
                }
            },
            confirmButton = { TextButton(onClick = { choosePhoto = false }) { Text("Отмена") } }
        )
    }

    LaunchedEffect(state.saved) {
        if (state.saved) onDone()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .navigationBarsPadding()
    ) {
        AppTopBar(
            title = if (state.isEdit) "Редактирование" else "Добавить растение",
            subtitle = if (state.isEdit) state.name.takeIf { it.isNotBlank() } else null,
            onBack = ::goBack
        )
        when {
            state.loading -> LoadingContent()
            state.isEdit && state.name.isEmpty() && state.error != null -> ErrorContent(
                message = state.error.orEmpty(),
                onRetry = viewModel::retryLoad
            )
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = 20.dp)
            ) {
                state.error?.let {
                    AuthFormErrorBanner(it)
                    Spacer(Modifier.height(12.dp))
                }
                if (!state.isEdit) {
                    if (step == 1) WebPillButton("＋  Добавить сразу несколько", onMulti, filled = false)
                    Text("Новое растение", Modifier.padding(vertical = 8.dp), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        for (number in 1..3) {
                            if (number > 1) Spacer(Modifier.weight(1f).height(3.dp).background(MaterialTheme.colorScheme.outline))
                            Box(Modifier.size(26.dp).background(if (number <= step) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant, CircleShape), contentAlignment = Alignment.Center) {
                                Text(number.toString(), color = if (number <= step) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                            }
                        }
                    }
                    val labels = listOf("Вид и название", "Частота полива и напоминания", "Проверка и заметки")
                    Text("Шаг $step из 3 · " + labels[step - 1], Modifier.padding(vertical = 8.dp), fontSize = 13.sp)
                    if (step < 3) Text("Дальше: " + labels[step].lowercase(), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(18.dp))
                }
                if (state.isEdit || step == 1) {
                    AppCard {
                        Text("Фото растения", fontWeight = FontWeight.SemiBold)
                        Text("Сфотографируйте растение или выберите снимок из галереи",
                            Modifier.padding(vertical = 10.dp), fontSize = 13.sp, lineHeight = 16.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            repeat(3) { index ->
                                val photo = state.photoUrls.takeLast(2).getOrNull(index - 1)
                                Box(Modifier.weight(1f).height(90.dp).clip(RoundedCornerShape(16.dp))
                                    .background(if (index == 0) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer)
                                    .clickable(enabled = !state.photoBusy && !state.saving) { choosePhoto = true },
                                    contentAlignment = Alignment.Center) {
                                    if (index == 0) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(painterResource(R.drawable.ic_photo), null)
                                        Text(if (state.photoBusy) "Загрузка…" else "Добавить", fontSize = 12.sp)
                                    } else if (photo != null) {
                                        coil.compose.AsyncImage(model = absoluteMediaUrl(photo), contentDescription = "Фото растения",
                                            modifier = Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                    } else Icon(painterResource(R.drawable.ic_achievement_leaf), "Добавить фото", Modifier.size(30.dp))
                                }
                            }
                        }
                        if (state.photoUrls.isNotEmpty()) Text("Фото: ${state.photoUrls.size}", fontSize = 12.sp)
                        state.photoError?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    AppCard {
                        Text("Название и вид", Modifier.padding(bottom = 12.dp), fontWeight = FontWeight.SemiBold)
                        AuthTextField(
                            value = state.name,
                            minHeight = 40.dp,
                            labelSize = 13.sp,
                            fieldColor = MaterialTheme.colorScheme.surfaceVariant,
                            cornerRadius = 8.dp,
                            onValueChange = viewModel::onNameChange,
                            label = "Название",
                            placeholder = "Монстера Анна",
                            isError = state.nameError != null,
                            enabled = !state.saving,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Next
                            )
                        )
                        state.nameError?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Вид растения", Modifier.weight(1f), fontSize = 13.sp)
                            TextButton(onClick = viewModel::suggestSpecies,
                                enabled = state.name.isNotBlank() && !state.suggesting && !state.saving) {
                                Text(if (state.suggesting) "Подбираю…" else "✧ Подсказать вид", fontSize = 12.sp)
                            }
                        }
                        state.suggestionError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                        AuthTextField(
                            value = state.species,
                            minHeight = 40.dp,
                            labelSize = 13.sp,
                            fieldColor = MaterialTheme.colorScheme.surfaceVariant,
                            cornerRadius = 8.dp,
                            onValueChange = viewModel::onSpeciesChange,
                            placeholder = "Monstera deliciosa",
                            enabled = !state.saving,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Next
                            )
                        )
                        Spacer(Modifier.height(14.dp))
                        Text("Условия содержания", fontWeight = FontWeight.SemiBold)
                        Text("Подскажем интервал полива с учётом места и света", Modifier.padding(bottom = 12.dp), fontSize = 13.sp)
                        AuthTextField(
                            value = state.location,
                            minHeight = 40.dp,
                            labelSize = 13.sp,
                            fieldColor = MaterialTheme.colorScheme.surfaceVariant,
                            cornerRadius = 8.dp,
                            onValueChange = viewModel::onLocationChange,
                            label = "Комната",
                            placeholder = "Гостиная",
                            enabled = !state.saving,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Next
                            )
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Освещение",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "low" to "Мало света",
                                "medium" to "Рассеянный",
                                "bright" to "Яркий свет"
                            ).forEach { (code, label) ->
                                WebPillButton(
                                    text = label,
                                    onClick = { viewModel.onLightChange(code) },
                                    filled = state.light == code,
                                    enabled = !state.saving
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
                if (state.isEdit || step == 2) {
                    AppCard {
                        AuthTextField(
                            value = state.intervalText,
                            onValueChange = viewModel::onIntervalChange,
                            label = "Интервал полива, дней",
                            placeholder = "7",
                            isError = state.intervalError != null,
                            enabled = !state.saving,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next
                            )
                        )
                        state.intervalError?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Время полива",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("morning" to "Утро", "day" to "День", "evening" to "Вечер").forEach { (code, label) ->
                                AuthPillButton(
                                    text = label,
                                    onClick = { viewModel.onTimeOfDayChange(code) },
                                    filled = state.timeOfDay == code,
                                    enabled = !state.saving
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Spacer(Modifier.height(12.dp))
                        WebPillButton(
                            text = if (state.adviceLoading) "Подбираем интервал…" else "Подсказать интервал",
                            onClick = viewModel::requestAdvice,
                            filled = false,
                            enabled = !state.adviceLoading && !state.saving
                        )
                        state.adviceText?.let { advice ->
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = advice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = state.notifyMorning,
                                    enabled = !state.saving,
                                    role = Role.Checkbox,
                                    onValueChange = {
                                        haptics?.tick()
                                        viewModel.onNotifyMorningChange(it)
                                    }
                                )
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AuthCheckbox(checked = state.notifyMorning)
                            Text(
                                text = "Напоминать утром в день полива",
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 10.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = state.notifyDayBefore,
                                    enabled = !state.saving,
                                    role = Role.Checkbox,
                                    onValueChange = {
                                        haptics?.tick()
                                        viewModel.onNotifyDayBeforeChange(it)
                                    }
                                )
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AuthCheckbox(checked = state.notifyDayBefore)
                            Text(
                                text = "Напоминать накануне вечером",
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 10.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
                if (state.isEdit || step == 3) {
                    AppCard {
                        if (!state.isEdit) {
                            Text(state.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("Полив раз в ${state.intervalText} дн.", Modifier.padding(bottom = 14.dp))
                        }
                        AuthTextField(
                            value = state.description,
                            onValueChange = viewModel::onDescriptionChange,
                            label = "Заметки (необязательно)",
                            placeholder = "Освещение, грунт, особенности ухода",
                            enabled = !state.saving,
                            singleLine = false,
                            minHeight = 96.dp,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Default
                            )
                        )
                    }
                }
                validation?.let { AuthFormErrorBanner(it) }
                Spacer(Modifier.height(16.dp))
                AuthPrimaryButton(
                    text = when {
                        state.saving -> "Сохраняем…"
                        !state.isEdit && step < 3 -> "Далее"
                        state.isEdit -> "Сохранить изменения"
                        else -> "Добавить растение"
                    },
                    onClick = {
                        focusManager.clearFocus()
                        validation = when {
                            state.photoBusy -> "Дождитесь загрузки фото."
                            state.suggesting || state.adviceLoading -> "Дождитесь подсказки."
                            step == 1 && state.name.isBlank() -> "Введите название растения."
                            step == 1 && listOf(state.name, state.species, state.location).any { it.trim().length > 255 } ->
                                "Максимальная длина каждого поля — 255 символов."
                            step == 2 && state.intervalText.toIntOrNull() !in 1..365 -> "Укажите интервал от 1 до 365 дней."
                            else -> null
                        }
                        if (validation == null) {
                            if (state.isEdit || step == 3) viewModel.save() else step++
                        }
                    },
                    loading = state.saving,
                    leadingIconRes = if (state.isEdit || step < 3) null else ru.checktheplants.leika.R.drawable.ic_add
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
