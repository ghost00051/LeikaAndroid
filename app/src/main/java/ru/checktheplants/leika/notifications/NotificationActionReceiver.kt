package ru.checktheplants.leika.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import ru.checktheplants.leika.LeikaApplication
import ru.checktheplants.leika.data.session.SessionState


class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as? LeikaApplication
        if (app == null) {
            pendingResult.finish()
            return
        }
        val container = app.container
        val notificationId = intent.getIntExtra(LeikaNotifier.EXTRA_NOTIFICATION_ID, 0)
        val markAll = intent.action == ACTION_MARK_ALL_READ
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (container.sessionManager.state.value is SessionState.Loading) {
                    container.sessionManager.restore()
                }
                if (container.sessionManager.state.value is SessionState.Authenticated) {
                    if (markAll) {
                        runCatching { container.leikaRepository.markAllNotificationsRead() }
                    } else if (notificationId > 0) {
                        runCatching { container.leikaRepository.markNotificationRead(notificationId) }
                    }
                }
            } finally {
                val manager = NotificationManagerCompat.from(context)
                if (markAll) {
                    manager.cancelAll()
                } else if (notificationId > 0) {
                    manager.cancel(notificationId)
                }
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_READ = "ru.checktheplants.leika.action.MARK_READ"
        const val ACTION_MARK_ALL_READ = "ru.checktheplants.leika.action.MARK_ALL_READ"
    }
}
