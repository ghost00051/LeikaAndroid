package ru.checktheplants.leika.notifications

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import android.content.Context
import ru.checktheplants.leika.data.repository.LeikaRepository
import ru.checktheplants.leika.data.session.SessionManager
import ru.checktheplants.leika.data.session.SessionState
import java.time.ZoneId
import java.time.ZonedDateTime

enum class NotificationSyncOutcome {
    NOT_AUTHENTICATED,
    PERMISSION_MISSING,
    QUIET_HOURS,
    NO_NEW,
    POSTED,
    FAILED
}

data class NotificationSyncResult(
    val outcome: NotificationSyncOutcome,
    val posted: Int = 0,
    val unreadCount: Int = 0,
    val newCount: Int = 0
)


class NotificationSynchronizer(
    context: Context,
    private val repository: LeikaRepository,
    private val sessionManager: SessionManager,
    private val stateStore: NotificationStateStore
) {
    private val appContext = context.applicationContext

    suspend fun sync(): NotificationSyncResult {
        if (sessionManager.state.value is SessionState.Loading) {
            sessionManager.restore()
        }
        val restored = withTimeoutOrNull(60_000L) {
            sessionManager.state.first { it !is SessionState.Loading }
        } ?: return NotificationSyncResult(NotificationSyncOutcome.FAILED)
        val user = (restored as? SessionState.Authenticated)?.user
            ?: return NotificationSyncResult(NotificationSyncOutcome.NOT_AUTHENTICATED)
        if (!LeikaNotifier.canPost(appContext)) {
            return NotificationSyncResult(NotificationSyncOutcome.PERMISSION_MISSING)
        }
        val prefs = runCatching { repository.notificationPreferences() }.getOrNull()
            ?: return NotificationSyncResult(NotificationSyncOutcome.FAILED)
        val zone = runCatching { ZoneId.of(user.timezone.orEmpty()) }
            .getOrElse { ZoneId.systemDefault() }
        if (isQuietTime(ZonedDateTime.now(zone), prefs)) {
            return NotificationSyncResult(NotificationSyncOutcome.QUIET_HOURS)
        }
        val response = runCatching {
            repository.notifications(status = "all", category = "all", limit = 50, offset = 0)
        }.getOrNull() ?: return NotificationSyncResult(NotificationSyncOutcome.FAILED)

        val items = response.items.sortedBy { it.id }
        val maxId = items.maxOfOrNull { it.id } ?: 0
        val lastNotifiedId = stateStore.lastNotifiedId(user.id)

        if (lastNotifiedId == null) {
            
            stateStore.setLastNotifiedId(user.id, maxId)
            val posted = if (LeikaNotifier.postWelcome(appContext, response.unreadCount)) 1 else 0
            stateStore.setLastSyncAt(System.currentTimeMillis())
            return NotificationSyncResult(
                outcome = if (posted > 0) NotificationSyncOutcome.POSTED else NotificationSyncOutcome.NO_NEW,
                posted = posted,
                unreadCount = response.unreadCount,
                newCount = 0
            )
        }

        val fresh = freshNotifications(items, lastNotifiedId, prefs)
        val toPost = if (fresh.size > 10) fresh.takeLast(10) else fresh
        var posted = 0
        for (item in toPost) {
            if (LeikaNotifier.postServerNotification(appContext, item)) posted++
        }
        stateStore.setLastNotifiedId(user.id, maxOf(lastNotifiedId, maxId))
        stateStore.setLastSyncAt(System.currentTimeMillis())
        return NotificationSyncResult(
            outcome = if (posted > 0) NotificationSyncOutcome.POSTED else NotificationSyncOutcome.NO_NEW,
            posted = posted,
            unreadCount = response.unreadCount,
            newCount = fresh.size
        )
    }
}
