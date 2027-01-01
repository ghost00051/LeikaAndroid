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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import ru.checktheplants.leika.R
import ru.checktheplants.leika.data.network.CareScheduleItemDto
import ru.checktheplants.leika.data.network.CareStreakDto
import ru.checktheplants.leika.data.network.PlantDto
import ru.checktheplants.leika.data.session.UserProfile
import ru.checktheplants.leika.ui.components.AppCard
import ru.checktheplants.leika.ui.components.ErrorContent
import ru.checktheplants.leika.ui.components.LoadingContent
import ru.checktheplants.leika.ui.components.LocalHaptics
import ru.checktheplants.leika.ui.components.WebPillButton
import ru.checktheplants.leika.ui.util.PlantTone
import ru.checktheplants.leika.ui.util.formatIsoDate
import ru.checktheplants.leika.ui.util.plantStatusText
import ru.checktheplants.leika.ui.util.plantTone

private val monthsNom = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
)
private val monthsGen = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря"
)

@Composable
fun HomeScreen(
    viewModel: PlantsViewModel,
    user: UserProfile,
    unreadCount: Int,
    onOpenNotifications: () -> Unit,
    onAddPlant: () -> Unit,
    onOpenAllPlants: () -> Unit,
    onOpenPlant: (Int) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    var wateringTab by rememberSaveable { mutableStateOf("today") }
    var selectedIso by remember { mutableStateOf<String?>(null) }
    var firstDayDismissed by rememberSaveable { mutableStateOf<Int?>(null) }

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

    val todayPlants = state.plants.filter { it.watering_state?.status == "due_today" }
    val missedPlants = state.plants.filter { plantTone(it) == PlantTone.Missed }
    val urgentCount = state.plants.count {
        plantTone(it) == PlantTone.Due || plantTone(it) == PlantTone.Missed
    }
    val newestPlant = state.plants.maxByOrNull { it.created_at.orEmpty() }
    val firstDayPlant = newestPlant?.takeIf { plant ->
        val created = plant.created_at?.let {
            runCatching { Instant.parse(it).toEpochMilli() }.getOrNull()
        }
        created != null && System.currentTimeMillis() - created < 24 * 60 * 60 * 1000L &&
            firstDayDismissed != plant.id
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp)
        ) {
            DashboardHeader(
                greeting = timeGreeting(),
                plantsCount = state.plants.size,
                unreadCount = unreadCount,
                onOpenNotifications = onOpenNotifications,
                onOpenAllPlants = onOpenAllPlants
            )

            when {
                state.loading && state.plants.isEmpty() -> LoadingContent()
                state.error != null && state.plants.isEmpty() -> ErrorContent(
                    message = state.error.orEmpty(),
                    onRetry = { viewModel.refresh() }
                )
                else -> {
                    MiniCalendarCard(state.plants, selectedIso) { selectedIso = it }
                    Spacer(Modifier.height(18.dp))
                    WeekPlan(state.plants, state.careToday.size)
                    Spacer(Modifier.height(20.dp))
                    WateringTabs(selected = wateringTab, onSelect = { wateringTab = it })
                    Spacer(Modifier.height(14.dp))
                    if (firstDayPlant != null) {
                        FirstDayCard(
                            plant = firstDayPlant,
                            onDismiss = { firstDayDismissed = firstDayPlant.id }
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    when (wateringTab) {
                        "today" -> if (state.plants.isEmpty()) {
                            AppCard {
                                Text("ПЕРВЫЙ ШАГ", color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Text("Добавьте первое растение", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                Text("Выберите популярное растение или добавьте своё.",
                                    style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(12.dp))
                                WebPillButton("Добавить растение", onAddPlant, modifier = Modifier.fillMaxWidth())
                                TextButton(onClick = onOpenAllPlants, modifier = Modifier.fillMaxWidth()) {
                                    Text("Популярные растения и массовое добавление")
                                }
                            }
                        } else WateringPanel(
                            plants = todayPlants,
                            emptyText = "На сегодня полив не запланирован.",
                            wateringIds = state.wateringIds,
                            onWater = viewModel::water,
                            onOpen = onOpenPlant
                        )
                        "care" -> CareTodayPanel(
                            tasks = state.careToday,
                            busyKey = state.careBusy,
                            onComplete = viewModel::completeCareTask
                        )
                        else -> WateringPanel(
                            plants = missedPlants,
                            emptyText = "Пропущенных поливов нет.",
                            wateringIds = state.wateringIds,
                            onWater = viewModel::water,
                            onOpen = onOpenPlant
                        )
                    }
                    state.error?.let { message ->
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    if (state.plants.isNotEmpty() && state.streak != null) {
                        WeekSummaryCard(state.streak, state.plants.size, urgentCount)
                    }
                    if (state.refreshing) {
                        Text(
                            text = "Обновляем…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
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

    val dayIso = selectedIso
    if (dayIso != null) {
        val date = runCatching { LocalDate.parse(dayIso) }.getOrNull()
        if (date != null) {
            val dayPlants = state.plants.filter { plant ->
                localDay(plant.next_watering_at) == date || localDay(plant.last_watered_at) == date
            }
            PlantDayDialog(
                date = date,
                plants = dayPlants,
                wateringIds = state.wateringIds,
                onWater = viewModel::water,
                onOpen = { id ->
                    selectedIso = null
                    onOpenPlant(id)
                },
                onDismiss = { selectedIso = null }
            )
        }
    }
}

private fun timeGreeting(): String {
    val hour = LocalTime.now().hour
    return when {
        hour < 5 -> "Доброй ночи!"
        hour < 12 -> "Доброе утро!"
        hour < 18 -> "Добрый день!"
        else -> "Добрый вечер!"
    }
}

private fun seasonLabel(): String = when (LocalDate.now().monthValue) {
    12, 1, 2 -> "Сейчас зима: поливайте реже и уберите растения от батарей"
    3, 4, 5 -> "Сейчас весна: проверьте, пора ли пересаживать растения"
    6, 7, 8 -> "Сейчас лето: проверяйте влажность грунта чаще"
    else -> "Сейчас осень: постепенно сокращайте полив"
}

@Composable
private fun DashboardHeader(
    greeting: String,
    plantsCount: Int,
    unreadCount: Int,
    onOpenNotifications: () -> Unit,
    onOpenAllPlants: () -> Unit
) {
    val haptics = LocalHaptics.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Icon(painterResource(R.drawable.ic_drop), null, Modifier.size(24.dp), tint = Color(0xFF7C9082))
            Spacer(Modifier.height(4.dp))
            Text(
                text = greeting,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Мои растения",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Row(Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_drop),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.size(5.dp))
                Text(
                    text = seasonLabel(), fontSize = 12.sp, lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            if (plantsCount > 0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Все растения ($plantsCount)",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            haptics?.tick()
                            onOpenAllPlants()
                        }
                        .padding(vertical = 2.dp)
                )
            }
        }
        Spacer(Modifier.size(8.dp))
        IconButton(onClick = onOpenAllPlants, modifier = Modifier.background(MaterialTheme.colorScheme.surface, CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)) {
            Icon(painterResource(R.drawable.ic_auth_sparkles), "Все растения", Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.size(6.dp))
        IconButton(modifier = Modifier.background(MaterialTheme.colorScheme.surface, CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape), onClick = {
            haptics?.click()
            onOpenNotifications()
        }) {
            BadgedBox(
                badge = {
                    if (unreadCount > 0) {
                        Badge {
                            Text(if (unreadCount > 99) "99+" else unreadCount.toString())
                        }
                    }
                }
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_tab_bell),
                    contentDescription = "Уведомления",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FirstDayCard(plant: PlantDto, onDismiss: () -> Unit) {
    val haptics = LocalHaptics.current
    AppCard(contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Новое растение: ${plant.name}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Полив каждые ${plant.watering_interval_days ?: 7} дн., следующий — ${formatIsoDate(plant.next_watering_at, false)}. Напоминания настроены, менять их можно в карточке растения.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = {
                haptics?.tick()
                onDismiss()
            }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text("×", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun WateringTabs(selected: String, onSelect: (String) -> Unit) {
    val haptics = LocalHaptics.current
    val tabs = listOf(
        "today" to "Полив",
        "care" to "Уход",
        "missed" to "Пропущено"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tabs.forEach { (id, label) ->
            val active = selected == id
            val shape = RoundedCornerShape(11.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .then(
                        if (active) {
                            Modifier
                                .shadow(2.dp, shape, clip = false)
                                .clip(shape)
                                .background(MaterialTheme.colorScheme.surface)
                        } else {
                            Modifier.clip(shape)
                        }
                    )
                    .clickable {
                        haptics?.tick()
                        onSelect(id)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (active) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun WateringPanel(
    plants: List<PlantDto>,
    emptyText: String,
    wateringIds: Set<Int>,
    onWater: (Int) -> Unit,
    onOpen: (Int) -> Unit
) {
    val haptics = LocalHaptics.current
    if (plants.isEmpty()) {
        AppCard {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        plants.forEach { plant ->
            AppCard(
                modifier = Modifier.clickable {
                    haptics?.tick()
                    onOpen(plant.id)
                },
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = plant.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = plantStatusText(plant),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Полив каждые ${plant.watering_interval_days ?: 7} дн.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.size(10.dp))
                    WebPillButton(
                        text = if (wateringIds.contains(plant.id)) "Поливаю…" else "Полить",
                        onClick = { onWater(plant.id) },
                        enabled = !wateringIds.contains(plant.id)
                    )
                }
            }
        }
    }
}

@Composable
private fun CareTodayPanel(
    tasks: List<CareScheduleItemDto>,
    busyKey: String?,
    onComplete: (CareScheduleItemDto) -> Unit
) {
    if (tasks.isEmpty()) {
        AppCard {
            Text(
                text = "Задач ухода на сегодня нет.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Отмечайте подкормку, опрыскивание и другие действия в карточке растения — они появятся в журнале ухода.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tasks.forEach { task ->
            val key = "care:${task.plant_id}:${task.action_code}"
            AppCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = task.title ?: task.action_code,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = task.plant_name ?: "Растение",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.size(10.dp))
                    WebPillButton(
                        text = if (busyKey == key) "Отмечаю…" else "Отметить",
                        onClick = { onComplete(task) },
                        enabled = busyKey == null
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniCalendarCard(
    plants: List<PlantDto>,
    selectedIso: String?,
    onSelect: (String) -> Unit
) {
    val haptics = LocalHaptics.current
    val today = LocalDate.now()
    var page by rememberSaveable { androidx.compose.runtime.mutableIntStateOf(0) }
    val start = today.minusDays(today.dayOfWeek.value - 1L).plusWeeks(page * 2L)
    val next = plants.mapNotNull { localDay(it.next_watering_at) }.toSet()
    val past = plants.mapNotNull { localDay(it.last_watered_at) }.toSet()
    val colors = MaterialTheme.colorScheme
    val future = Color(0xFF276DBE)
    val done = Color(0xFF318558)
    val missed = colors.error
    AppCard(contentPadding = PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_achievement_calendar), null, Modifier.size(17.dp), tint = colors.primary)
            Text("  " + monthsNom[start.monthValue - 1] + " " + start.year, Modifier.weight(1f),
                fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            for (shift in listOf(-1, 1)) {
                IconButton(onClick = { haptics?.tick(); page += shift }, modifier = Modifier.size(40.dp)) {
                    Text(if (shift < 0) "‹" else "›", Modifier.clip(CircleShape).background(colors.surfaceVariant)
                        .semantics { contentDescription = if (shift < 0) "Предыдущие две недели" else "Следующие две недели" }
                        .padding(horizontal = 13.dp, vertical = 5.dp), fontSize = 19.sp)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row {
            listOf("Пн","Вт","Ср","Чт","Пт","Сб","Вс").forEach {
                Text(it, Modifier.weight(1f), color = colors.onSurfaceVariant, textAlign = TextAlign.Center, fontSize = 14.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        repeat(2) { week ->
            Row {
                repeat(7) { index ->
                    val date = start.plusDays(week * 7L + index)
                    Box(Modifier.weight(1f).heightIn(min = 46.dp).clip(CircleShape)
                        .then(if (date == today) Modifier.border(2.dp, colors.primary, CircleShape) else Modifier)
                        .background(if (date.toString() == selectedIso) colors.primaryContainer else Color.Transparent)
                        .clickable { haptics?.tick(); onSelect(date.toString()) }
                        .semantics { contentDescription = date.toString() }, contentAlignment = Alignment.Center) {
                        Text(date.dayOfMonth.toString(), fontSize = 16.sp)
                        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            if (date in past) Box(Modifier.size(5.dp).background(done, CircleShape))
                            if (date in next) Box(Modifier.size(5.dp).background(if (date < today) missed else future, CircleShape))
                        }
                    }
                }
            }
        }
        HorizontalDivider(Modifier.padding(top = 20.dp, bottom = 12.dp), color = colors.outline)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("Будущий полив" to future, "Прошлый полив" to done, "Пропущенный/просроченный" to missed,
                "Сегодня" to colors.primary).forEach { (label, color) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(if (label == "Сегодня") Modifier.size(13.dp).border(2.dp, color, CircleShape)
                        else Modifier.size(7.dp).background(color, CircleShape))
                    Text("  $label", fontSize = 12.sp, lineHeight = 17.sp, color = colors.onSurfaceVariant)
                }
            }
        }
    }
}

private fun localDay(value: String?): LocalDate? = value?.let {
    runCatching { Instant.parse(it).atZone(ZoneId.systemDefault()).toLocalDate() }.getOrNull()
}

@Composable
private fun WeekPlan(plants: List<PlantDto>, careCount: Int) {
    val start = LocalDate.now()
    val end = start.plusDays(6)
    val count = plants.count { localDay(it.next_watering_at)?.let { day -> day in start..end } == true }
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("На неделю", Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Icon(painterResource(R.drawable.ic_achievement_calendar), null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Text("${start.dayOfMonth} ${monthsGen[start.monthValue-1]} — ${end.dayOfMonth} ${monthsGen[end.monthValue-1]}",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text(if (count + careCount == 0) "Планов нет — просто наблюдайте за растениями и проверяйте грунт."
            else "Растений к поливу за неделю: $count. Задач по уходу сегодня: $careCount.",
            fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun WeekSummaryCard(
    streak: CareStreakDto?,
    plantsCount: Int,
    urgentCount: Int
) {
    val week = streak?.week
    AppCard(contentPadding = PaddingValues(14.dp)) {
        Text(
            text = "Итоги недели",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        if (week != null && week.days.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth()) {
                week.days.forEach { day ->
                    val color = when (day.status) {
                        "watered" -> MaterialTheme.colorScheme.primary
                        "late" -> Color(0xFFC9A227)
                        "skipped" -> MaterialTheme.colorScheme.surfaceVariant
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val dayNumber = runCatching { LocalDate.parse(day.date).dayOfMonth }.getOrNull()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(color),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dayNumber?.toString() ?: "",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (day.status == "watered" || day.status == "late") {
                                Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Полито вовремя: ${week.wateredOnTime} · с опозданием: ${week.wateredLate}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Пропущено: ${week.skipped} · действий ухода: ${week.careActions}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
        }
        Text(
            text = "Серия ухода: ${streak?.current ?: 0} · лучшая: ${streak?.best ?: 0}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Растений: $plantsCount · требуют внимания: $urgentCount",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PlantDayDialog(
    date: LocalDate,
    plants: List<PlantDto>,
    wateringIds: Set<Int>,
    onWater: (Int) -> Unit,
    onOpen: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalHaptics.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${date.dayOfMonth} ${monthsGen[date.monthValue - 1]}") },
        text = {
            Column {
                if (plants.isEmpty()) {
                    Text(
                        text = "На этот день полив не запланирован.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Полив растений:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    plants.forEach { plant ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = plant.name,
                                modifier = Modifier.weight(1f).clickable {
                                    haptics?.tick()
                                    onOpen(plant.id)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (localDay(plant.last_watered_at) == date && localDay(plant.next_watering_at) != date) {
                                Text("Полито", color = MaterialTheme.colorScheme.primary)
                            } else TextButton(
                                onClick = {
                                    haptics?.click()
                                    onWater(plant.id)
                                },
                                enabled = !wateringIds.contains(plant.id)
                            ) {
                                Text(
                                    text = if (wateringIds.contains(plant.id)) "Поливаю…" else "Полить",
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                haptics?.tick()
                onDismiss()
            }) { Text("Закрыть") }
        }
    )
}
