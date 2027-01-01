package ru.checktheplants.leika.ui

import androidx.compose.foundation.layout.ime
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.consumeWindowInsets
import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import ru.checktheplants.leika.core.AppContainer
import ru.checktheplants.leika.core.Haptics
import ru.checktheplants.leika.core.ThemeStore
import ru.checktheplants.leika.data.repository.AuthRepository
import ru.checktheplants.leika.data.session.SessionState
import ru.checktheplants.leika.data.session.UserProfile
import ru.checktheplants.leika.notifications.LeikaNotifier
import ru.checktheplants.leika.notifications.NotificationSyncWorker
import ru.checktheplants.leika.notifications.PendingNotificationTarget
import ru.checktheplants.leika.ui.auth.ForgotPasswordScreen
import ru.checktheplants.leika.ui.auth.ForgotPasswordViewModel
import ru.checktheplants.leika.ui.auth.LoginScreen
import ru.checktheplants.leika.ui.auth.LoginViewModel
import ru.checktheplants.leika.ui.auth.RegisterScreen
import ru.checktheplants.leika.ui.auth.RegisterViewModel
import ru.checktheplants.leika.ui.auth.ResetPasswordScreen
import ru.checktheplants.leika.ui.auth.ResetPasswordViewModel
import ru.checktheplants.leika.ui.chat.ChatScreen
import ru.checktheplants.leika.ui.chat.ChatViewModel
import ru.checktheplants.leika.ui.components.BrandHeader
import ru.checktheplants.leika.ui.components.LocalHaptics
import ru.checktheplants.leika.ui.components.OfflineBanner
import ru.checktheplants.leika.ui.components.WebMobileNav
import ru.checktheplants.leika.ui.legal.LegalDocsScreen
import ru.checktheplants.leika.ui.guides.GuidesScreen
import ru.checktheplants.leika.ui.garden.PublicGardenScreen
import ru.checktheplants.leika.ui.notifications.NotificationsScreen
import ru.checktheplants.leika.ui.notifications.NotificationsViewModel
import ru.checktheplants.leika.ui.plants.AddPlantScreen
import ru.checktheplants.leika.ui.plants.AddPlantViewModel
import ru.checktheplants.leika.ui.plants.HomeScreen
import ru.checktheplants.leika.ui.plants.MyPlantsScreen
import ru.checktheplants.leika.ui.plants.PlantDetailScreen
import ru.checktheplants.leika.ui.plants.PlantDetailViewModel
import ru.checktheplants.leika.ui.plants.PlantsViewModel
import ru.checktheplants.leika.ui.profile.ProfileScreen
import ru.checktheplants.leika.ui.profile.ProfileViewModel
import ru.checktheplants.leika.ui.profile.EditProfileScreen
import ru.checktheplants.leika.ui.profile.EditProfileViewModel
import ru.checktheplants.leika.ui.theme.LeikaTheme

private object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT = "forgot"
    const val HOME = "home"
    const val LEGAL = "legal/{docId}"
    const val RESET = "reset/{token}"
    const val PLANT_ADD = "plant_add"
    const val PLANT_DETAIL = "plant/{id}"
    const val PLANT_EDIT = "plant_edit/{id}"
    const val PLANTS = "plants"
    const val CHAT = "chat"
    const val NOTIFICATIONS = "notifications"
    const val PROFILE = "profile"
    const val EDIT_PROFILE = "edit_profile"
    const val GUIDES = "guides"

    fun legal(docId: String) = "legal/$docId"
    fun reset(token: String) = "reset/$token"
    fun plantDetail(id: Int) = "plant/$id"
    fun plantEdit(id: Int) = "plant_edit/$id"
}

@Composable
fun LeikaApp(
    container: AppContainer,
    pendingResetToken: String?,
    onResetTokenConsumed: () -> Unit,
    pendingGardenToken: String? = null,
    onGardenTokenConsumed: () -> Unit = {},
    pendingNotification: PendingNotificationTarget? = null,
    onNotificationConsumed: () -> Unit = {}
) {
    val themeMode by container.themeStore.mode.collectAsStateWithLifecycle()
    val isOnline by container.offlineSyncManager.isOnline.collectAsStateWithLifecycle()
    val pendingWaterings by container.offlineSyncManager.pendingCount.collectAsStateWithLifecycle()
    val rejected by container.offlineSyncManager.rejected.collectAsStateWithLifecycle()
    val offlineSyncing by container.offlineSyncManager.syncing.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && LeikaNotifier.canPost(context)) {
            container.haptics.success()
            NotificationSyncWorker.syncNow(context)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                container.offlineSyncManager.syncNow()
                NotificationSyncWorker.syncNow(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    CompositionLocalProvider(LocalHaptics provides container.haptics) {
        LeikaTheme(
            darkTheme = when (themeMode) {
                ThemeStore.MODE_DARK -> true
                ThemeStore.MODE_LIGHT -> false
                else -> isSystemInDarkTheme()
            }
        ) {
        val sessionState by container.sessionManager.state.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            if (container.sessionManager.state.value is SessionState.Loading) {
                container.sessionManager.restore()
            }
        }

        LaunchedEffect(sessionState) {
            if (sessionState is SessionState.Authenticated) {
                val runtimeGranted = LeikaNotifier.hasRuntimePermission(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !runtimeGranted &&
                    !container.notificationStateStore.permissionAsked()
                ) {
                    container.notificationStateStore.setPermissionAsked()
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                NotificationSyncWorker.syncNow(context)
            }
        }

        val scope = rememberCoroutineScope()
        if (sessionState is SessionState.Authenticated && pendingResetToken != null) {
            AlertDialog(
                onDismissRequest = onResetTokenConsumed,
                title = { Text("Перейти к сбросу пароля?") },
                text = { Text("Чтобы открыть ссылку из письма, нужно выйти из текущего аккаунта.") },
                confirmButton = {
                    TextButton(onClick = {
                        container.haptics.click()
                        scope.launch { container.authRepository.signOut() }
                    }) {
                        Text("Выйти и продолжить")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        container.haptics.tick()
                        onResetTokenConsumed()
                    }) { Text("Отмена") }
                }
            )
        }

        if (rejected > 0 && sessionState is SessionState.Authenticated) {
            AlertDialog(
                onDismissRequest = container.offlineSyncManager::dismissRejection,
                title = { Text("Не удалось отправить отметки полива") },
                text = { Text("Не сохранено на сервере: $rejected. Проверьте растения и повторите полив вручную.") },
                confirmButton = {
                    TextButton(onClick = container.offlineSyncManager::dismissRejection) { Text("Понятно") }
                }
            )
        }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val banner = !isOnline || pendingWaterings > 0
            Column(
                modifier = Modifier.fillMaxSize().then(if (banner) Modifier.statusBarsPadding() else Modifier),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (banner) {
                    OfflineBanner(isOnline, pendingWaterings, offlineSyncing, Modifier.padding(vertical = 4.dp))
                }
                if (!pendingGardenToken.isNullOrBlank()) {
                    androidx.compose.ui.window.Dialog(
                        onDismissRequest = onGardenTokenConsumed,
                        properties = androidx.compose.ui.window.DialogProperties(
                            usePlatformDefaultWidth = false, decorFitsSystemWindows = false
                        )
                    ) {
                        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            PublicGardenScreen(
                                repository = container.leikaRepository,
                                token = pendingGardenToken,
                                onBack = onGardenTokenConsumed
                            )
                        }
                    }
                }
                when (val state = sessionState) {
                    SessionState.Loading -> SplashScreen()
                    is SessionState.Authenticated -> SignedInNavHost(
                        container = container,
                        user = state.user,
                        pendingNotification = pendingNotification,
                        onNotificationConsumed = onNotificationConsumed
                    )
                    SessionState.Unauthenticated -> AuthNavHost(
                        repository = container.authRepository,
                        haptics = container.haptics,
                        pendingResetToken = pendingResetToken,
                        onResetTokenConsumed = onResetTokenConsumed
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BrandHeader()
            Spacer(Modifier.height(24.dp))
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun AuthNavHost(
    repository: AuthRepository,
    haptics: Haptics,
    pendingResetToken: String?,
    onResetTokenConsumed: () -> Unit
) {
    val navController = rememberNavController()
    val context = LocalContext.current

    LaunchedEffect(pendingResetToken) {
        if (!pendingResetToken.isNullOrBlank()) {
            navController.navigate(Routes.reset(pendingResetToken)) {
                launchSingleTop = true
            }
            onResetTokenConsumed()
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.LOGIN
    ) {
        composable(Routes.LOGIN) {
            val viewModel: LoginViewModel = viewModel(
                factory = LoginViewModel.factory(repository, haptics)
            )
            LoginScreen(
                viewModel = viewModel,
                onNavigateToRegister = { navController.navigate(Routes.REGISTER) },
                onNavigateToForgot = { navController.navigate(Routes.FORGOT) },
                onHomeClick = {
                    try {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, "https://checktheplants.ru".toUri())
                        )
                    } catch (_: android.content.ActivityNotFoundException) {
                        android.widget.Toast.makeText(context, "Не удалось открыть ссылку", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        composable(Routes.REGISTER) {
            val viewModel: RegisterViewModel = viewModel(
                factory = RegisterViewModel.factory(repository, haptics)
            )
            RegisterScreen(
                viewModel = viewModel,
                onNavigateToLogin = { navController.popBackStack() },
                onOpenLegal = { docId -> navController.navigate(Routes.legal(docId)) },
                onHomeClick = {
                    try {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, "https://checktheplants.ru".toUri())
                        )
                    } catch (_: android.content.ActivityNotFoundException) {
                        android.widget.Toast.makeText(context, "Не удалось открыть ссылку", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        composable(Routes.FORGOT) {
            val viewModel: ForgotPasswordViewModel = viewModel(
                factory = ForgotPasswordViewModel.factory(repository)
            )
            ForgotPasswordScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenReset = { token -> navController.navigate(Routes.reset(token)) }
            )
        }

        composable(
            route = Routes.RESET,
            arguments = listOf(navArgument("token") { type = NavType.StringType })
        ) { entry ->
            val token = entry.arguments?.getString("token").orEmpty()
            val viewModel: ResetPasswordViewModel = viewModel(
                key = "reset-$token",
                factory = ResetPasswordViewModel.factory(repository, token)
            )
            ResetPasswordScreen(
                viewModel = viewModel,
                onNavigateToLogin = {
                    navController.popBackStack(Routes.LOGIN, inclusive = false)
                },
                onRequestNewLink = {
                    navController.navigate(Routes.FORGOT) {
                        popUpTo(Routes.LOGIN)
                    }
                }
            )
        }

        composable(
            route = Routes.LEGAL,
            arguments = listOf(navArgument("docId") { type = NavType.StringType })
        ) { entry ->
            LegalDocsScreen(
                docId = entry.arguments?.getString("docId") ?: "privacy",
                onBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
private fun SignedInNavHost(
    container: AppContainer,
    user: UserProfile,
    pendingNotification: PendingNotificationTarget? = null,
    onNotificationConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val repository = container.leikaRepository
    val haptics = container.haptics
    val context = LocalContext.current
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val tabRoutes = setOf(Routes.HOME, Routes.CHAT, Routes.PROFILE)
    val showBottomNav = route in tabRoutes
    var unreadCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(route) {
        if (route != null) {
            unreadCount = runCatching { repository.unreadCount() }.getOrDefault(unreadCount)
        }
    }

    LaunchedEffect(pendingNotification) {
        val target = pendingNotification ?: return@LaunchedEffect
        target.notificationId?.let { id ->
            try {
                repository.markNotificationRead(id)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                
            }
            try {
                repository.markNotificationClicked(id)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                
            }
            NotificationManagerCompat.from(context).cancel(id)
        }
        if (target.plantId != null) {
            navController.navigate(Routes.plantDetail(target.plantId))
        } else {
            navController.navigate(Routes.NOTIFICATIONS) { launchSingleTop = true }
        }
        onNotificationConsumed()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomNav && WindowInsets.ime.getBottom(LocalDensity.current) == 0) {
                WebMobileNav(
                    currentRoute = route,
                    onSelect = { target ->
                        if (target != route) {
                            navController.navigate(target) {
                                popUpTo(Routes.HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    onAdd = { navController.navigate(Routes.PLANT_ADD) }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .then(if (showBottomNav) Modifier.statusBarsPadding() else Modifier)
        ) {
            composable(Routes.HOME) {
                val viewModel: PlantsViewModel = viewModel(
                    factory = PlantsViewModel.factory(repository, haptics)
                )
                HomeScreen(
                    viewModel = viewModel,
                    user = user,
                    unreadCount = unreadCount,
                    onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                    onAddPlant = { navController.navigate(Routes.PLANT_ADD) },
                    onOpenAllPlants = { navController.navigate(Routes.PLANTS) },
                    onOpenPlant = { id -> navController.navigate(Routes.plantDetail(id)) }
                )
            }

            composable(Routes.PLANTS) {
                val viewModel: PlantsViewModel = viewModel(
                    key = "all-plants",
                    factory = PlantsViewModel.factory(repository, haptics)
                )
                MyPlantsScreen(
                    startMulti = it.savedStateHandle.get<Boolean>("multi") == true,
                    onPreset = { index ->
                        navController.navigate(Routes.PLANT_ADD)
                        navController.currentBackStackEntry?.savedStateHandle?.set("preset", index)
                    },
                    onEdit = { id -> navController.navigate(Routes.plantEdit(id)) },
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onAddPlant = { navController.navigate(Routes.PLANT_ADD) },
                    onOpenPlant = { id -> navController.navigate(Routes.plantDetail(id)) }
                )
            }

            composable(Routes.PLANT_ADD) {
                val viewModel: AddPlantViewModel = viewModel(
                    key = "add-plant",
                    factory = AddPlantViewModel.factory(repository, null, haptics)
                )
                LaunchedEffect(viewModel) {
                    it.savedStateHandle.remove<Int>("preset")?.let { index ->
                        val preset = ru.checktheplants.leika.ui.plants.popularPlants[index]
                        viewModel.onNameChange(preset.name)
                        viewModel.onSpeciesChange(preset.species)
                        viewModel.onIntervalChange(preset.days.toString())
                    }
                }
                AddPlantScreen(
                    onMulti = {
                        navController.navigate(Routes.PLANTS)
                        navController.currentBackStackEntry?.savedStateHandle?.set("multi", true)
                    },
                    viewModel = viewModel,
                    onDone = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Routes.PLANT_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) { entry ->
                val id = entry.arguments?.getInt("id") ?: 0
                val viewModel: PlantDetailViewModel = viewModel(
                    key = "plant-$id",
                    factory = PlantDetailViewModel.factory(repository, id, haptics)
                )
                PlantDetailScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.plantEdit(id)) },
                    onDeleted = { navController.popBackStack() }
                )
            }

            composable(
                route = Routes.PLANT_EDIT,
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) { entry ->
                val id = entry.arguments?.getInt("id") ?: 0
                val viewModel: AddPlantViewModel = viewModel(
                    key = "edit-plant-$id",
                    factory = AddPlantViewModel.factory(repository, id, haptics)
                )
                AddPlantScreen(
                    viewModel = viewModel,
                    onDone = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.CHAT) {
                val viewModel: ChatViewModel = viewModel(
                    factory = ChatViewModel.factory(repository, haptics)
                )
                ChatScreen(viewModel = viewModel)
            }

            composable(Routes.NOTIFICATIONS) {
                val viewModel: NotificationsViewModel = viewModel(
                    factory = NotificationsViewModel.factory(repository, haptics)
                )
                NotificationsScreen(
                    viewModel = viewModel,
                    onOpenPlant = { id -> navController.navigate(Routes.plantDetail(id)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.PROFILE) {
                val viewModel: ProfileViewModel = viewModel(
                    factory = ProfileViewModel.factory(
                        repository = repository,
                        authRepository = container.authRepository,
                        haptics = haptics,
                        themeStore = container.themeStore,
                        user = user
                    )
                )
                ProfileScreen(
                    viewModel = viewModel,
                    user = user,
                    onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                    onOpenGuides = { navController.navigate(Routes.GUIDES) }
                )
            }

            composable(Routes.EDIT_PROFILE) {
                val viewModel: EditProfileViewModel = viewModel(
                    factory = EditProfileViewModel.factory(repository, haptics, user)
                )
                EditProfileScreen(
                    email = user.email,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() }
                )
            }

            composable(Routes.GUIDES) {
                GuidesScreen(onBack = { navController.popBackStack() })
            }

            composable(
                route = Routes.LEGAL,
                arguments = listOf(navArgument("docId") { type = NavType.StringType })
            ) { entry ->
                LegalDocsScreen(
                    docId = entry.arguments?.getString("docId") ?: "privacy",
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
