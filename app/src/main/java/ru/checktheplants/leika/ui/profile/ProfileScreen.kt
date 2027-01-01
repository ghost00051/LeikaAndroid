package ru.checktheplants.leika.ui.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import ru.checktheplants.leika.R
import ru.checktheplants.leika.core.ThemeStore
import ru.checktheplants.leika.data.network.BotChannelDto
import ru.checktheplants.leika.data.session.UserProfile
import ru.checktheplants.leika.ui.auth.AuthTextField
import ru.checktheplants.leika.ui.components.AppCard
import ru.checktheplants.leika.ui.components.LocalHaptics
import ru.checktheplants.leika.ui.components.SectionTitle
import ru.checktheplants.leika.ui.components.WebPillButton
import ru.checktheplants.leika.ui.util.formatIsoDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    user: UserProfile,
    onEditProfile: () -> Unit,
    onOpenGuides: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var channelToUnlink by remember { mutableStateOf<BotChannelDto?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.loadAchievements()
        }
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Личный кабинет",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 10.dp, bottom = 12.dp)
            )

            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (user.name?.trim()?.firstOrNull()
                                ?: user.username?.firstOrNull()
                                ?: 'Л').uppercase(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.size(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user.name?.takeIf { it.isNotBlank() } ?: "Без имени",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = user.email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                WebPillButton(
                    text = "Редактировать профиль",
                    onClick = onEditProfile,
                    filled = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(12.dp))

            SectionTitle("Напоминания")
            Text("Выберите канал, чтобы не пропустить полив. Уведомления можно получать на телефоне, в Telegram или MAX.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
            AppCard {
                val prefs = state.prefs
                if (prefs == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(
                            text = "Загружаем настройки…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    PrefSwitchRow(
                        title = "Утренняя сводка",
                        description = "Одно уведомление утром вместо отдельных напоминаний",
                        checked = prefs.morning_summary_enabled,
                        enabled = state.savingPref == null,
                        onCheckedChange = viewModel::setMorningSummary
                    )
                    PrefSwitchRow(
                        title = "Советы по уходу",
                        description = "Сезонные подсказки для ваших растений",
                        checked = prefs.care_advice_enabled,
                        enabled = state.savingPref == null,
                        onCheckedChange = viewModel::setCareAdvice
                    )
                    PrefSwitchRow(
                        title = "Итоги недели",
                        description = "Что полито, что пропущено, и один совет",
                        checked = prefs.weekly_recap_enabled,
                        enabled = state.savingPref == null,
                        onCheckedChange = viewModel::setWeeklyRecap
                    )
                    PrefSwitchRow(
                        title = "Тихие часы",
                        description = prefs.quiet_hours_start?.let { start ->
                            "Не беспокоить с $start до ${prefs.quiet_hours_end.orEmpty()}"
                        } ?: "Не беспокоить ночью",
                        checked = prefs.quiet_hours_enabled,
                        enabled = state.savingPref == null,
                        onCheckedChange = viewModel::setQuietHours
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Системные уведомления включаются в разделе «Уведомления»: там же разрешение, настройки и проверка. Мгновенный push через RuStore появится после публикации приложения.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(16.dp))

            MessengerBotsSection(
                state = state,
                onReload = viewModel::loadChannels,
                onConnect = viewModel::connectChannel,
                onCheck = viewModel::checkChannelConnection,
                onUnlinkRequest = { channelToUnlink = it },
                onToggle = viewModel::setChannelNotifications
            )
            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    value = "${state.plantsCount}",
                    label = "растений",
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    value = "${state.streak?.current ?: 0}",
                    label = "серия ухода",
                    hint = "лучшая: ${state.streak?.best ?: 0}",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(16.dp))

            SectionTitle("Оформление")
            AppCard {
                val currentTheme = state.prefs?.theme_mode ?: ThemeStore.MODE_SYSTEM
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ThemeStore.MODE_SYSTEM to "Системная",
                        ThemeStore.MODE_LIGHT to "Светлая",
                        ThemeStore.MODE_DARK to "Тёмная"
                    ).forEach { (mode, label) ->
                        WebPillButton(
                            text = label,
                            onClick = { viewModel.applyTheme(mode) },
                            filled = currentTheme == mode,
                            enabled = state.savingPref == null
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            AchievementsSection(
                state = state,
                onRetry = viewModel::loadAchievements
            )
            Spacer(Modifier.height(16.dp))

            SectionTitle("Ключи доступа")
            AppCard {
                if (state.passkeysLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(
                            text = "Загружаем ключи…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (state.passkeys.isEmpty()) {
                    Text(
                        text = "Ключей доступа пока нет.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    state.passkeys.forEach { passkey ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = passkey.device_name?.takeIf { it.isNotBlank() }
                                        ?: "Ключ доступа",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Создан: ${formatIsoDate(passkey.created_at, false)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = {
                                haptics?.click()
                                viewModel.deletePasskey(passkey.id)
                            }) {
                                Text(
                                    text = "Удалить",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                WebPillButton(
                    text = if (state.passkeyBusy) "Подтвердите в системе…" else "Создать ключ доступа",
                    onClick = { viewModel.createPasskey(context) },
                    filled = false,
                    enabled = !state.passkeyBusy,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Для создания и входа по ключу нужен экран блокировки и опубликованный assetlinks.json для домена checktheplants.ru.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(16.dp))

            SectionTitle("Полезное")
            AppCard {
                WebPillButton(
                    text = "Справочник растений и ухода",
                    onClick = onOpenGuides,
                    filled = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(16.dp))

            SectionTitle("Данные и аккаунт")
            AppCard {
                WebPillButton(
                    text = if (state.exporting) "Готовим экспорт…" else "Экспортировать данные",
                    onClick = { viewModel.exportData(context) },
                    filled = false,
                    enabled = !state.exporting,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = {
                        haptics?.click()
                        showDeleteDialog = true
                    },
                    enabled = !state.deletingAccount,
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Text(
                        text = if (state.deletingAccount) "Удаляем…" else "Удалить аккаунт",
                        color = MaterialTheme.colorScheme.error
                    )
                }
                TextButton(
                    onClick = {
                        haptics?.click()
                        showLogoutDialog = true
                    },
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Text("Выйти из аккаунта", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Выйти из аккаунта?") },
            text = { Text("Данные растений останутся в аккаунте. Для входа снова понадобится пароль или ключ доступа.") },
            confirmButton = {
                TextButton(onClick = {
                    haptics?.click()
                    showLogoutDialog = false
                    viewModel.logout()
                }) {
                    Text("Выйти", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    haptics?.tick()
                    showLogoutDialog = false
                }) {
                    Text("Отмена")
                }
            }
        )
    }

    if (showDeleteDialog) {
        DeleteAccountDialog(
            busy = state.deletingAccount,
            onDismiss = { showDeleteDialog = false },
            onConfirm = { password ->
                showDeleteDialog = false
                viewModel.deleteAccount(password)
            }
        )
    }

    channelToUnlink?.let { channel ->
        val name = channel.displayTitle()
        AlertDialog(
            onDismissRequest = { channelToUnlink = null },
            title = { Text("Отвязать $name?") },
            text = {
                Text("Напоминания сюда больше не придут, но подключить мессенджер можно снова.")
            },
            confirmButton = {
                TextButton(onClick = {
                    haptics?.click()
                    channelToUnlink = null
                    viewModel.unlinkChannel(channel.channel)
                }) {
                    Text("Да, отвязать", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    haptics?.tick()
                    channelToUnlink = null
                }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun DeleteAccountDialog(
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current
    val haptics = LocalHaptics.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Удалить аккаунт?") },
        text = {
            Column {
                Text(
                    text = "Будут удалены растения, история поливов, сообщения чата и сессии. Действие необратимо.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                AuthTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        error = null
                    },
                    label = "Пароль",
                    placeholder = "Пароль от аккаунта",
                    enabled = !busy,
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                Spacer(Modifier.height(10.dp))
                AuthTextField(
                    value = confirm,
                    onValueChange = {
                        confirm = it
                        error = null
                    },
                    label = "Подтверждение",
                    placeholder = "Введите слово УДАЛИТЬ",
                    enabled = !busy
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
            TextButton(
                enabled = !busy,
                onClick = {
                    focusManager.clearFocus()
                    haptics?.click()
                    when {
                        password.isBlank() -> error = "Введите пароль от аккаунта."
                        confirm.trim().uppercase() != "УДАЛИТЬ" ->
                            error = "Введите слово УДАЛИТЬ, чтобы подтвердить удаление."
                        else -> onConfirm(password)
                    }
                }
            ) {
                Text("Удалить", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = {
                haptics?.tick()
                onDismiss()
            }, enabled = !busy) {
                Text("Отмена")
            }
        }
    )
}

@Composable
private fun StatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null
) {
    AppCard(modifier = modifier, contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (hint != null) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PrefSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val haptics = LocalHaptics.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = {
                haptics?.tick()
                onCheckedChange(it)
            },
            enabled = enabled
        )
    }
}

private fun BotChannelDto.displayTitle(): String =
    title?.takeIf { it.isNotBlank() } ?: when (channel) {
        "telegram" -> "Telegram"
        "max" -> "MAX"
        else -> "Мессенджер"
    }

private fun messengerHint(channel: String): String = when (channel) {
    "telegram" -> "Напоминания о поливе, советы по уходу и итоги недели будут приходить в чат с ботом «Лейка»."
    "max" -> "Напоминания о поливе, советы по уходу и итоги недели будут приходить в чат с ботом «Лейка» в MAX."
    else -> "Напоминания о поливе, советы по уходу и итоги недели будут приходить в этот мессенджер."
}

@Composable
private fun MessengerBotsSection(
    state: ProfileUiState,
    onReload: () -> Unit,
    onConnect: (String) -> Unit,
    onCheck: (String) -> Unit,
    onUnlinkRequest: (BotChannelDto) -> Unit,
    onToggle: (String, Boolean) -> Unit
) {
    SectionTitle("Мессенджеры")
    AppCard {
        Text(
            text = "Напоминания о поливе и итоги недели могут приходить в Telegram или MAX — даже если уведомления в приложении выключены. Подключение займёт меньше минуты.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(10.dp))
        when {
            state.channelsLoading && state.channels.isEmpty() -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.size(10.dp))
                    Text(
                        text = "Проверяем подключение мессенджеров…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            state.channelsError != null && state.channels.isEmpty() -> {
                Text(
                    text = state.channelsError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(6.dp))
                WebPillButton(
                    text = "Проверить снова",
                    onClick = onReload,
                    filled = false
                )
            }
            state.channels.isEmpty() -> {
                Text(
                    text = "Подключение мессенджеров пока не настроено на сервере.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> {
                state.channels.forEachIndexed { index, channel ->
                    if (index > 0) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        Spacer(Modifier.height(10.dp))
                    }
                    MessengerChannelCard(
                        channel = channel,
                        state = state,
                        onConnect = onConnect,
                        onCheck = onCheck,
                        onUnlinkRequest = onUnlinkRequest,
                        onToggle = onToggle
                    )
                }
                state.channelsError?.let { error ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Код подключения одноразовый и действует недолго. Отвязать мессенджер можно в любой момент — напоминания останутся в приложении.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun MessengerChannelCard(
    channel: BotChannelDto,
    state: ProfileUiState,
    onConnect: (String) -> Unit,
    onCheck: (String) -> Unit,
    onUnlinkRequest: (BotChannelDto) -> Unit,
    onToggle: (String, Boolean) -> Unit
) {
    val name = channel.displayTitle()
    val busy = state.channelsBusy != null
    val busyKey = state.channelsBusy
    val polling = state.channelPolling == channel.channel
    val code = state.linkCode?.takeIf { it.channel == channel.channel }
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val username = channel.externalUsername?.trim()?.takeIf { it.isNotEmpty() }?.let {
        if (it.startsWith("@")) it else "@$it"
    }
    val stateLabel = when {
        !channel.configured -> "Канал пока недоступен"
        channel.linked && username != null -> "Подключён · $username"
        channel.linked -> "Подключён"
        else -> "Не подключён"
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stateLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (channel.linked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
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
        Spacer(Modifier.height(6.dp))
        when {
            !channel.configured -> {
                Text(
                    text = "Подключение $name пока не настроено на сервере. Как только канал станет доступен, здесь появится кнопка подключения.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            }
            channel.linked -> {
                Text(
                    text = messengerHint(channel.channel),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
                if (!channel.linkedAt.isNullOrBlank()) {
                    Text(
                        text = "Подключён ${formatIsoDate(channel.linkedAt, false)}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!channel.notificationsEnabled) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Напоминания выключены",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (!channel.lastError.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Последнее сообщение не доставлено. Проверьте, что бот не заблокирован в $name.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        lineHeight = 16.sp
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Присылать напоминания сюда",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = {
                            haptics?.click()
                            onCheck(channel.channel)
                        },
                        enabled = !busy && !polling
                    ) {
                        Text(
                            text = if (busyKey == "check:${channel.channel}") "Проверяем…" else "Проверить подключение",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(
                        onClick = {
                            haptics?.click()
                            onUnlinkRequest(channel)
                        },
                        enabled = !busy
                    ) {
                        Text(
                            text = if (busyKey == "unlink:${channel.channel}") "Отвязываем…" else "Отвязать",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            code != null -> {
                Text(
                    text = "Откройте бота по кнопке ниже — привязка произойдёт автоматически. Если бот не открылся, отправьте ему код сообщением.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Код подключения",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = code.code.orEmpty(),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val expiry = code.expiresAt?.takeIf { it.isNotBlank() }
                Text(
                    text = if (expiry != null) {
                        "Код действует до ${formatIsoDate(expiry, true)}. Если не успели — получите новый."
                    } else {
                        "Код действует недолго. Если не успели — получите новый."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WebPillButton(
                        text = "Открыть $name",
                        onClick = {
                            val opened = code.deepLink?.takeIf { it.isNotBlank() }?.let { link ->
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, link.toUri()))
                                }.isSuccess
                            } ?: false
                            if (!opened) {
                                Toast.makeText(
                                    context,
                                    "Не удалось открыть $name. Скопируйте код и отправьте боту вручную.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.weight(1f)
                    )
                    WebPillButton(
                        text = "Скопировать код",
                        onClick = { copyText(context, code.code.orEmpty(), "Код подключения скопирован") },
                        filled = false,
                        enabled = !code.code.isNullOrBlank(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Или отправьте боту команду /start ${code.code.orEmpty()}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WebPillButton(
                        text = if (polling) "Проверяем подключение…" else "Проверить подключение",
                        onClick = { onCheck(channel.channel) },
                        filled = false,
                        enabled = !busy && !polling,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            haptics?.click()
                            onConnect(channel.channel)
                        },
                        enabled = !busy && !polling
                    ) {
                        Text(
                            text = if (busyKey == "code:${channel.channel}") "Получаем код…" else "Новый код",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (polling) {
                    Text(
                        text = "Ждём, пока бот получит код. Проверяем каждые несколько секунд, это может занять до двух минут.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        lineHeight = 16.sp
                    )
                }
            }
            else -> {
                Text(
                    text = messengerHint(channel.channel),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(6.dp))
                WebPillButton(
                    text = if (busyKey == "code:${channel.channel}") "Получаем код…" else "Подключить",
                    onClick = { onConnect(channel.channel) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun AchievementsSection(
    state: ProfileUiState,
    onRetry: () -> Unit
) {
    SectionTitle("Достижения")
    AppCard {
        Text(
            text = "Коллекция маленьких побед: месяц с «Лейкой», растения и поливы.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(10.dp))
        when {
            state.achievementsLoading -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.size(10.dp))
                    Text(
                        text = "Считаем достижения…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            state.achievementsError != null -> {
                Text(
                    text = state.achievementsError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(6.dp))
                WebPillButton(
                    text = "Повторить",
                    onClick = onRetry,
                    filled = false
                )
            }
            state.achievements.isEmpty() -> {
                Text(
                    text = "Достижения пока недоступны.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> {
                state.achievements.forEachIndexed { index, achievement ->
                    if (index > 0) Spacer(Modifier.height(12.dp))
                    AchievementRow(achievement)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = achievementsSummaryText(state.achievements),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                val best = state.streak?.best ?: 0
                if (best > 0) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Личный рекорд серии: ${streakCountLabel(best)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AchievementRow(achievement: AchievementUi) {
    val iconRes = when (achievement.icon) {
        "calendar" -> R.drawable.ic_achievement_calendar
        "leaf" -> R.drawable.ic_achievement_leaf
        else -> R.drawable.ic_achievement_droplet
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (achievement.unlocked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.size(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = achievement.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = achievement.progressText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (achievement.progressPercent > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(achievement.progressPercent / 100f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (achievement.unlocked) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                }
                            )
                    )
                }
            }
        }
        if (achievement.unlocked) {
            Spacer(Modifier.size(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Получено",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun copyText(context: Context, text: String, toast: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("leika-bot-code", text))
    Toast.makeText(context, toast, Toast.LENGTH_SHORT).show()
}
