package ru.checktheplants.leika.core

import android.content.Context
import ru.checktheplants.leika.BuildConfig
import ru.checktheplants.leika.data.network.ApiClient
import ru.checktheplants.leika.data.offline.OfflineStore
import ru.checktheplants.leika.data.repository.AuthRepository
import ru.checktheplants.leika.data.repository.LeikaRepository
import ru.checktheplants.leika.data.session.SecureSessionStore
import ru.checktheplants.leika.data.session.SessionManager
import ru.checktheplants.leika.notifications.NotificationStateStore
import ru.checktheplants.leika.notifications.NotificationSynchronizer


class AppContainer(context: Context) {
    private val apiClient = ApiClient(BuildConfig.API_BASE_URL)
    private val sessionStore = SecureSessionStore(context.applicationContext)

    val sessionManager = SessionManager(apiClient, sessionStore)
    val authRepository = AuthRepository(apiClient, sessionManager)
    val offlineStore = OfflineStore(context)
    val leikaRepository = LeikaRepository(apiClient, sessionManager, offlineStore)
    val offlineSyncManager = OfflineSyncManager(
        context = context,
        repository = leikaRepository,
        sessionManager = sessionManager,
        offlineStore = offlineStore
    ).also { it.start() }
    val haptics = Haptics(context.applicationContext)
    val themeStore = ThemeStore(context.applicationContext)
    val notificationStateStore = NotificationStateStore(context.applicationContext)
    val notificationSynchronizer = NotificationSynchronizer(
        context = context,
        repository = leikaRepository,
        sessionManager = sessionManager,
        stateStore = notificationStateStore
    )
}
