package ru.checktheplants.leika.ui.notifications

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ru.checktheplants.leika.LeikaApplication
import ru.checktheplants.leika.notifications.LeikaNotifier
import ru.checktheplants.leika.notifications.NotificationSyncWorker
import ru.checktheplants.leika.ui.components.AppCard
import ru.checktheplants.leika.ui.components.LocalHaptics
import ru.checktheplants.leika.ui.components.WebPillButton

private enum class SystemNotificationState {
    ENABLED,
    RUNTIME_PERMISSION_REQUIRED,
    DISABLED_IN_SETTINGS
}


@Composable
fun SystemNotificationsCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    var runtimeGranted by remember { mutableStateOf(LeikaNotifier.hasRuntimePermission(context)) }
    var notificationsEnabled by remember { mutableStateOf(LeikaNotifier.areNotificationsEnabled(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current

    fun refreshState() {
        runtimeGranted = LeikaNotifier.hasRuntimePermission(context)
        notificationsEnabled = LeikaNotifier.areNotificationsEnabled(context)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val stateStore = (context.applicationContext as? LeikaApplication)
            ?.container?.notificationStateStore
        stateStore?.setPermissionAsked()
        refreshState()
        if (granted && LeikaNotifier.canPost(context)) {
            haptics?.success()
            NotificationSyncWorker.syncNow(context)
        } else {
            haptics?.error()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshState()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val state = when {
        !LeikaNotifier.canPost(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !runtimeGranted -> SystemNotificationState.RUNTIME_PERMISSION_REQUIRED
        !notificationsEnabled || !runtimeGranted -> SystemNotificationState.DISABLED_IN_SETTINGS
        else -> SystemNotificationState.ENABLED
    }

    AppCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Уведомления на телефоне",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = when (state) {
                        SystemNotificationState.ENABLED -> "Включены"
                        SystemNotificationState.RUNTIME_PERMISSION_REQUIRED -> "Нужно разрешение"
                        SystemNotificationState.DISABLED_IN_SETTINGS -> "Выключены в настройках"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state == SystemNotificationState.ENABLED) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = when (state) {
                SystemNotificationState.ENABLED ->
                    "Напоминания о поливе и уходе приходят как системные уведомления. Фоновая проверка идёт не чаще раза в 15 минут и учитывает тихие часы."
                SystemNotificationState.RUNTIME_PERMISSION_REQUIRED ->
                    "Разрешите уведомления, чтобы получать напоминания о поливе и советы, даже когда приложение закрыто."
                SystemNotificationState.DISABLED_IN_SETTINGS ->
                    "Уведомления выключены в настройках Android. Включите их для «Лейки», чтобы получать напоминания."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 17.sp
        )
        Spacer(Modifier.height(8.dp))
        when (state) {
            SystemNotificationState.RUNTIME_PERMISSION_REQUIRED -> {
                WebPillButton(
                    text = "Разрешить уведомления",
                    onClick = {
                        val stateStore = (context.applicationContext as? LeikaApplication)
                            ?.container?.notificationStateStore
                        stateStore?.setPermissionAsked()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = {
                        haptics?.click()
                        openNotificationSettings(context)
                    },
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Text("Настройки уведомлений", color = MaterialTheme.colorScheme.primary)
                }
            }
            SystemNotificationState.DISABLED_IN_SETTINGS -> {
                WebPillButton(
                    text = "Открыть настройки",
                    onClick = { openNotificationSettings(context) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            SystemNotificationState.ENABLED -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WebPillButton(
                        text = "Проверить уведомление",
                        onClick = {
                            val posted = LeikaNotifier.postTest(context)
                            if (posted) haptics?.success() else haptics?.error()
                            Toast.makeText(
                                context,
                                if (posted) {
                                    "Тестовое уведомление отправлено"
                                } else {
                                    "Не удалось показать уведомление"
                                },
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        filled = false,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        haptics?.click()
                        openNotificationSettings(context)
                    }) {
                        Text("Настройки", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

private fun openNotificationSettings(context: Context) {
    val appIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    val opened = runCatching { context.startActivity(appIntent) }.isSuccess
    if (!opened) {
        val fallback = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            "package:${context.packageName}".toUri()
        )
        runCatching { context.startActivity(fallback) }
    }
}
