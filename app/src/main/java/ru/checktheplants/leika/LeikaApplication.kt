package ru.checktheplants.leika

import android.app.Application
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import ru.checktheplants.leika.core.AppContainer
import ru.checktheplants.leika.data.session.SessionState
import ru.checktheplants.leika.notifications.LeikaNotifier
import ru.checktheplants.leika.notifications.NotificationSyncWorker

class LeikaApplication : Application() {
    lateinit var container: AppContainer
        private set
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        LeikaNotifier.ensureChannels(this)
        NotificationSyncWorker.schedule(this)
        appScope.launch {
            container.sessionManager.state.collect { state ->
                if (state is SessionState.Unauthenticated) {
                    NotificationManagerCompat.from(this@LeikaApplication).cancelAll()
                }
            }
        }
    }
}
