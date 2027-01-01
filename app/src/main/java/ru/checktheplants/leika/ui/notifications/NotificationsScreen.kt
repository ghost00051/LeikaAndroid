package ru.checktheplants.leika.ui.notifications

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import ru.checktheplants.leika.data.network.NotificationDto
import ru.checktheplants.leika.data.network.NotificationPreferencesDto
import ru.checktheplants.leika.notifications.LeikaNotifier
import ru.checktheplants.leika.ui.auth.AuthTextField
import ru.checktheplants.leika.ui.components.AppCard
import ru.checktheplants.leika.ui.components.AppTopBar
import ru.checktheplants.leika.ui.components.EmptyState
import ru.checktheplants.leika.ui.components.ErrorContent
import ru.checktheplants.leika.ui.components.LoadingContent
import ru.checktheplants.leika.ui.components.LocalHaptics
import ru.checktheplants.leika.ui.components.WebPillButton
import ru.checktheplants.leika.ui.util.formatIsoDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationsScreen(
    viewModel: NotificationsViewModel,
    onOpenPlant: (Int) -> Unit,
    onBack: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    var showChannels by remember { mutableStateOf(false) }
    var showQuietHours by remember { mutableStateOf(false) }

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

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar(
            title = "Уведомления",
            onBack = onBack,
            subtitle = if (state.unreadCount > 0) {
                "Непрочитанных: ${state.unreadCount}"
            } else {
                "Центр уведомлений"
            },
            actions = {
                if (state.unreadCount > 0) {
                    TextButton(
                        onClick = {
                            haptics?.click()
                            viewModel.markAllRead()
                            NotificationManagerCompat.from(context).cancelAll()
                        },
                        enabled = !state.busy
                    ) {
                        Text("Прочитать все", color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        )

        Box(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        AppCard(contentPadding = PaddingValues(12.dp)) {
                            val deliveryMode = state.prefs?.delivery_mode ?: "per_plant"
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WebPillButton(
                                    modifier = Modifier.weight(1f),
                                    text = "Сводка",
                                    onClick = { viewModel.setDeliveryMode("digest") },
                                    filled = deliveryMode == "digest",
                                    enabled = state.savingPref == null
                                )
                                WebPillButton(
                                    modifier = Modifier.weight(1f),
                                    text = "По растениям",
                                    onClick = { viewModel.setDeliveryMode("per_plant") },
                                    filled = deliveryMode == "per_plant",
                                    enabled = state.savingPref == null
                                )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WebPillButton(
                        modifier = Modifier.weight(1f),
                        text = "Каналы",
                        onClick = {
                            showChannels = true
                            viewModel.loadChannels()
                        },
                        filled = false
                    )
                    val quiet = state.prefs?.quiet_hours_enabled == true
                    WebPillButton(
                        modifier = Modifier.weight(1f),
                        text = if (quiet) "Тихие часы: вкл" else "Тихие часы",
                        onClick = { showQuietHours = true },
                        filled = false,
                        enabled = state.savingPref == null
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (deliveryMode == "digest") {
                        "Одна сводка в день вместо сообщений по каждому растению."
                    } else {
                        "Отдельное напоминание по каждому растению — как раньше."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

                }
                item {
                    SystemNotificationsCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                item {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WebPillButton(
                            text = "Все статусы",
                            onClick = { viewModel.setFilter("all") },
                            filled = state.filter == "all"
                        )
                        WebPillButton(
                            text = "Непрочитанные",
                            onClick = { viewModel.setFilter("unread") },
                            filled = state.filter == "unread"
                        )
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "all" to "Все",
                            "watering" to "Поливы",
                            "care" to "Уход",
                            "garden" to "Сад"
                        ).forEach { (id, label) ->
                            WebPillButton(
                                text = label,
                                onClick = { viewModel.setCategory(id) },
                                filled = state.category == id
                            )
                        }
                    }
                }
                when {
                    state.loading && state.items.isEmpty() -> item { LoadingContent() }
                    state.error != null && state.items.isEmpty() -> item { ErrorContent(
                        message = state.error.orEmpty(),
                        onRetry = viewModel::refresh
                    ) }
                    state.items.isEmpty() -> item { EmptyState(
                        title = if (state.filter == "unread") "Непрочитанных нет" else "Пока нет уведомлений",
                        subtitle = "Здесь появятся напоминания о поливе, советы по уходу и другие события."
                    ) }
                    else -> {
                        items(state.items, key = { it.id }) { item ->
                            Box(Modifier.padding(horizontal = 16.dp)) { NotificationCard(
                                item = item,
                                onClick = {
                                    haptics?.tick()
                                    viewModel.markRead(item.id)
                                    viewModel.markClicked(item.id)
                                    LeikaNotifier.cancelServerNotification(context, item.id)
                                    item.plant_id?.let(onOpenPlant)
                                }
                            ) }
                        }
                    }
                }
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
            )
        }
    }

    if (showChannels) {
        ChannelsDialog(
            state = state,
            onClose = { showChannels = false },
            onReload = viewModel::loadChannels,
            onCreateCode = viewModel::createLinkCode,
            onUnlink = viewModel::unlinkChannel,
            onToggle = viewModel::setChannelNotifications,
            onOpenLink = { url ->
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                } catch (_: android.content.ActivityNotFoundException) {
                    android.widget.Toast.makeText(context, "Не удалось открыть ссылку", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (showQuietHours) {
        QuietHoursDialog(
            prefs = state.prefs,
            onDismiss = { showQuietHours = false },
            onSave = { enabled, start, end ->
                showQuietHours = false
                viewModel.saveQuietHours(enabled, start, end)
            }
        )
    }
}

@Composable
private fun NotificationCard(item: NotificationDto, onClick: () -> Unit) {
    val unread = item.read_at == null
    AppCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            if (unread) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title?.takeIf { it.isNotBlank() } ?: "Уведомление",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                item.body?.takeIf { it.isNotBlank() }?.let { body ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = formatIsoDate(item.created_at ?: item.scheduled_for),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ChannelsDialog(
    state: NotificationsUiState,
    onClose: () -> Unit,
    onReload: () -> Unit,
    onCreateCode: (String) -> Unit,
    onUnlink: (String) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onOpenLink: (String) -> Unit
) {
    val haptics = LocalHaptics.current
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Каналы уведомлений") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Напоминания можно получать в Telegram или MAX в дополнение к разделу «Уведомления».",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                if (state.channelsLoading && state.channels.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Загружаем каналы…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                state.channelsError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = {
                        haptics?.click()
                        onReload()
                    }) { Text("Проверить снова") }
                }
                state.channels.forEach { channel ->
                    val busy = state.channelsBusy != null
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = channel.title ?: channel.channel.uppercase(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when {
                                        channel.linked && !channel.externalUsername.isNullOrBlank() ->
                                            "Подключён: @${channel.externalUsername}"
                                        channel.linked -> "Подключён"
                                        !channel.configured -> "Канал не настроен на сервере"
                                        else -> "Не подключён"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (channel.linked) {
                                Switch(
                                    checked = channel.notificationsEnabled,
                                    onCheckedChange = {
                                        haptics?.tick()
                                        onToggle(channel.channel, it)
                                    },
                                    enabled = !busy
                                )
                            }
                        }
                        if (channel.linked) {
                            TextButton(onClick = {
                                haptics?.click()
                                onUnlink(channel.channel)
                            }, enabled = !busy) {
                                Text(
                                    text = if (state.channelsBusy == "unlink:${channel.channel}") "Отвязываем…" else "Отвязать",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        } else if (channel.configured) {
                            TextButton(onClick = {
                                haptics?.click()
                                onCreateCode(channel.channel)
                            }, enabled = !busy) {
                                Text(
                                    text = if (state.channelsBusy == "code:${channel.channel}") "Получаем код…" else "Подключить",
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        val code = state.linkCode
                        if (code?.channel == channel.channel) {
                            Text(
                                text = "Код подключения",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = code.code.orEmpty(),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Отправьте боту команду /start ${code.code.orEmpty()} или откройте мессенджер кнопкой ниже.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            val deepLink = code.deepLink
                            if (!deepLink.isNullOrBlank()) {
                                WebPillButton(
                                    text = "Открыть ${channel.title ?: "мессенджер"}",
                                    onClick = { onOpenLink(deepLink) }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Системные уведомления, Telegram и MAX работают независимо. Письма на e-mail и мгновенный push через RuStore подключаются отдельно.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                haptics?.tick()
                onClose()
            }) { Text("Закрыть") }
        }
    )
}

@Composable
private fun QuietHoursDialog(
    prefs: NotificationPreferencesDto?,
    onDismiss: () -> Unit,
    onSave: (Boolean, String, String) -> Unit
) {
    var enabled by remember { mutableStateOf(prefs?.quiet_hours_enabled == true) }
    var start by remember { mutableStateOf(prefs?.quiet_hours_start ?: "22:00") }
    var end by remember { mutableStateOf(prefs?.quiet_hours_end ?: "08:00") }
    var error by remember { mutableStateOf<String?>(null) }
    val haptics = LocalHaptics.current
    val timeRegex = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Тихие часы") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (enabled) "Тихие часы включены" else "Тихие часы выключены",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (enabled) "Доставка не раньше $end" else "Доставка в любое время",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = enabled, onCheckedChange = {
                        haptics?.tick()
                        enabled = it
                    })
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Начало",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AuthTextField(
                            value = start,
                            onValueChange = {
                                start = it.take(5)
                                error = null
                            },
                            label = null,
                            placeholder = "22:00"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Конец",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AuthTextField(
                            value = end,
                            onValueChange = {
                                end = it.take(5)
                                error = null
                            },
                            label = null,
                            placeholder = "08:00"
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Формат времени — ЧЧ:ММ, например 22:00 и 08:00.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                error?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                haptics?.click()
                when {
                    !timeRegex.matches(start.trim()) || !timeRegex.matches(end.trim()) ->
                        error = "Укажите время в формате ЧЧ:ММ."
                    enabled && start.trim() == end.trim() ->
                        error = "Начало и конец тихих часов не должны совпадать."
                    else -> onSave(enabled, start.trim(), end.trim())
                }
            }) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                haptics?.tick()
                onDismiss()
            }) { Text("Закрыть") }
        }
    )
}
