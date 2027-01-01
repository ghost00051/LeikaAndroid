package ru.checktheplants.leika.ui.plants

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import coil.compose.AsyncImage
import ru.checktheplants.leika.R
import ru.checktheplants.leika.data.network.PlantDto
import ru.checktheplants.leika.ui.auth.AuthTextField
import ru.checktheplants.leika.ui.components.AppCard
import ru.checktheplants.leika.ui.components.EmptyState
import ru.checktheplants.leika.ui.components.ErrorContent
import ru.checktheplants.leika.ui.components.LoadingContent
import ru.checktheplants.leika.ui.components.LocalHaptics
import ru.checktheplants.leika.ui.components.WebPillButton
import ru.checktheplants.leika.ui.theme.InterFontFamily
import ru.checktheplants.leika.ui.util.PlantTone
import ru.checktheplants.leika.ui.util.formatIsoDate
import ru.checktheplants.leika.ui.util.plantPhotoUrl
import ru.checktheplants.leika.ui.util.plantStatusText
import ru.checktheplants.leika.ui.util.plantTone

internal data class PopularPlant(val name: String, val species: String, val days: Int, val hint: String)

internal val popularPlants = listOf(
    PopularPlant("Монстера", "Monstera deliciosa", 7, "7–10 дней"),
    PopularPlant("Фикус Бенджамина", "Ficus benjamina", 5, "5–7 дней"),
    PopularPlant("Сансевиерия", "Sansevieria trifasciata", 14, "2–3 недели"),
    PopularPlant("Спатифиллум", "Spathiphyllum wallisii", 4, "4–7 дней"),
    PopularPlant("Замиокулькас", "Zamioculcas zamiifolia", 14, "2–3 недели"),
    PopularPlant("Хлорофитум", "Chlorophytum comosum", 3, "3–7 дней")
)

@Composable
fun MyPlantsScreen(
    startMulti: Boolean,
    onPreset: (Int) -> Unit,
    onEdit: (Int) -> Unit,
    viewModel: PlantsViewModel,
    onBack: () -> Unit,
    onAddPlant: () -> Unit,
    onOpenPlant: (Int) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val search = rememberTextFieldState()
    val query = search.text.toString()
    var showMulti by rememberSaveable { mutableStateOf(startMulti) }
    var deleting by rememberSaveable { mutableStateOf<Int?>(null) }
    state.plants.firstOrNull { it.id == deleting }?.let { target ->
        AlertDialog(onDismissRequest = { deleting = null },
            title = { Text("Удалить растение «${target.name}»?") },
            text = { Text("Отменить удаление будет нельзя.") },
            confirmButton = { TextButton(onClick = { deleting = null; viewModel.removePlant(target.id) }) { Text("Удалить") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Отмена") } })
    }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.refresh()
        }
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    val filtered = remember(state.plants, query) {
        val needle = query.trim()
        if (needle.isEmpty()) state.plants
        else state.plants.filter { it.name.contains(needle, ignoreCase = true) }
    }

    Box(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 14.dp, top = 10.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    haptics?.click()
                    onBack()
                }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_auth_back),
                        contentDescription = "Назад",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    text = "Мои растения",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        haptics?.click()
                        viewModel.shareGarden(context)
                    },
                    enabled = !state.shareBusy
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_share),
                        contentDescription = "Поделиться садом",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onAddPlant, modifier = Modifier.size(44.dp).background(Color(0xFF80D3A5), CircleShape)) {
                    Icon(painterResource(R.drawable.ic_add), "Добавить растение", Modifier.size(18.dp))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Поиск по названию",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Light,
                            fontFamily = InterFontFamily
                        )
                    }
                    BasicTextField(
                        state = search,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 16.sp,
                            fontFamily = InterFontFamily
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Text(
                        text = "×",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 20.sp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                haptics?.tick()
                                search.clearText()
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            when {
                state.loading && state.plants.isEmpty() -> LoadingContent()
                state.error != null && state.plants.isEmpty() -> ErrorContent(
                    message = state.error.orEmpty(),
                    onRetry = viewModel::refresh
                )
                state.plants.isEmpty() -> Column(Modifier.verticalScroll(rememberScrollState()).padding(14.dp)) {
                    AppCard {
                        Text("Здесь появятся ваши растения", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("Начните с популярного — вид и интервал полива подставим автоматически. Напоминания настроятся сами.",
                            Modifier.padding(vertical = 12.dp), fontSize = 12.sp, lineHeight = 18.sp)
                        val columns = if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f) 1 else 2
                        popularPlants.chunked(columns).forEachIndexed { row, group ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                group.forEachIndexed { index, preset ->
                                    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.background)
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                                        .clickable { onPreset(row * columns + index) }.padding(12.dp)) {
                                        Text(preset.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                        Text(preset.species, fontSize = 12.sp, lineHeight = 16.sp)
                                        Text("раз в " + preset.hint, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                        WebPillButton("＋  Добавить растение", onAddPlant, Modifier.fillMaxWidth())
                        WebPillButton("Добавить сразу несколько", { showMulti = true }, Modifier.fillMaxWidth(), filled = false)
                    }
                }
                filtered.isEmpty() -> EmptyState(
                    title = "Ничего не найдено",
                    subtitle = "Попробуйте изменить запрос."
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(1),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { it.id }) { plant ->
                        MyPlantGridCard(
                            plant = plant,
                            watering = state.wateringIds.contains(plant.id),
                            onEdit = { onEdit(plant.id) },
                            onDelete = { deleting = plant.id },
                            onOpen = { onOpenPlant(plant.id) },
                            onWater = { viewModel.water(plant.id) }
                        )
                    }
                    item { WebPillButton("＋  Добавить ещё растение", onAddPlant, Modifier.fillMaxWidth(), filled = false) }
                    item { WebPillButton("Добавить сразу несколько", { showMulti = true }, Modifier.fillMaxWidth(), filled = false) }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        )
    }

    if (showMulti) {
        MultiAddDialog(
            busy = state.multiBusy,
            onDismiss = { showMulti = false },
            onConfirm = { names, interval ->
                showMulti = false
                viewModel.addMultiple(names, interval)
            }
        )
    }
}

@Composable
private fun MultiAddDialog(
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (List<String>, Int) -> Unit
) {
    var names by remember { mutableStateOf("") }
    var intervalText by remember { mutableStateOf("7") }
    var error by remember { mutableStateOf<String?>(null) }
    val haptics = LocalHaptics.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить несколько растений") },
        text = {
            Column {
                AuthTextField(
                    value = names,
                    onValueChange = {
                        names = it
                        error = null
                    },
                    label = "Названия — по одному в строке",
                    placeholder = "Монстера\nФикус\nАлоэ",
                    enabled = !busy,
                    singleLine = false,
                    minHeight = 110.dp
                )
                Spacer(Modifier.height(10.dp))
                AuthTextField(
                    value = intervalText,
                    onValueChange = {
                        intervalText = it.filter { ch -> ch.isDigit() }.take(3)
                        error = null
                    },
                    label = "Интервал полива, дней",
                    placeholder = "7",
                    enabled = !busy
                )
                error?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Виды, свет и фото можно уточнить в карточке каждого растения позже.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = {
                    haptics?.click()
                    val lines = names.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    val interval = intervalText.toIntOrNull()
                    when {
                        lines.isEmpty() -> error = "Введите хотя бы одно название."
                        interval == null || interval < 1 || interval > 365 ->
                            error = "Интервал — целое число от 1 до 365 дней."
                        else -> onConfirm(lines, interval)
                    }
                }
            ) {
                Text("Добавить")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                haptics?.tick()
                onDismiss()
            }, enabled = !busy) { Text("Отмена") }
        }
    )
}

@Composable
private fun MyPlantGridCard(
    plant: PlantDto,
    watering: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onWater: () -> Unit
) {
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(16.dp)
    val tone = plantTone(plant)
    val toneColor = when (tone) {
        PlantTone.Missed -> MaterialTheme.colorScheme.error
        PlantTone.Due -> Color(0xFF2F6B47)
        PlantTone.Paused -> MaterialTheme.colorScheme.onSurfaceVariant
        PlantTone.Normal -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable {
                haptics?.tick()
                onOpen()
            }
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF0EEE8)),
                contentAlignment = Alignment.Center
            ) {
                val photoUrl = plantPhotoUrl(plant)
                if (photoUrl != null) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = plant.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_water),
                        contentDescription = null,
                        tint = Color(0xFF7C9082),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = plant.name,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,

                )
                Text(
                    text = plant.species?.takeIf { it.isNotBlank() } ?: "Вид не указан",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = plant.location?.takeIf { it.isNotBlank() }?.let { "Комната: $it" }
                        ?: "Комната не указана",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Последний полив" to (plant.last_watered_at?.let { formatIsoDate(it, false) } ?: "нет данных"),
                "Следующий полив" to (formatIsoDate(plant.next_watering_at, false) + " · раз в ${plant.watering_interval_days ?: 7} дн.")
            ).forEach { (title, value) ->
                Column(Modifier.weight(1f)) {
                    Text(title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(value, fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = plantStatusText(plant),
            color = toneColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Start,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        val context = LocalContext.current
        Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WebPillButton(if (watering) "Поливаю…" else "Полить", onWater, Modifier.weight(1f), enabled = !watering)
            WebPillButton("Поделиться", {
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, listOfNotNull(plant.name, plant.species,
                        "Полив каждые ${plant.watering_interval_days ?: 7} дн.").joinToString(" · "))
                }
                context.startActivity(android.content.Intent.createChooser(intent, "Поделиться растением"))
            }, Modifier.weight(1f), filled = false)
        }
        FlowRow {
            TextButton(onClick = onOpen) { Text("Уход") }
            TextButton(onClick = onEdit) { Text("Изменить") }
            TextButton(onClick = onDelete) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
        }
    }
}
