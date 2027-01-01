package ru.checktheplants.leika.core

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.checktheplants.leika.data.offline.OfflineStore
import ru.checktheplants.leika.data.offline.isQueueEntryStale
import ru.checktheplants.leika.data.repository.LeikaRepository
import ru.checktheplants.leika.data.session.SessionManager
import ru.checktheplants.leika.data.session.SessionState
import java.util.concurrent.atomic.AtomicBoolean


class OfflineSyncManager(
    context: Context,
    private val repository: LeikaRepository,
    private val sessionManager: SessionManager,
    private val offlineStore: OfflineStore
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isOnline = MutableStateFlow(readOnlineState())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    val pendingCount: StateFlow<Int> = combine(
        sessionManager.state,
        offlineStore.pending
    ) { state, entries ->
        val userId = (state as? SessionState.Authenticated)?.user?.id ?: return@combine 0
        val now = System.currentTimeMillis()
        entries.count { it.userId == userId && !isQueueEntryStale(it.createdAt, now) }
    }.stateIn(scope, SharingStarted.Eagerly, 0)

    private val _rejected = MutableStateFlow(0)
    val rejected = _rejected.asStateFlow()
    fun dismissRejection() { _rejected.value = 0 }

    private val syncGate = AtomicBoolean(false)
    private var callbackRegistered = false
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            updateOnline()
        }

        override fun onLost(network: Network) {
            scope.launch {
                delay(300)
                updateOnline()
            }
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities
        ) {
            updateOnline()
        }
    }

    fun start() {
        registerNetworkCallback()
        scope.launch {
            combine(sessionManager.state, offlineStore.pending, isOnline) { state, entries, online ->
                val userId = (state as? SessionState.Authenticated)?.user?.id
                if (online) entries.filter { it.userId == userId && it.retryAt > 0L }
                    .minOfOrNull { it.retryAt } else null
            }.distinctUntilChanged().collectLatest { retryAt ->
                if (retryAt != null) {
                    delay((retryAt - System.currentTimeMillis()).coerceAtLeast(0L))
                    requestSync()
                }
            }
        }
        scope.launch {
            sessionManager.state.collect { state ->
                if (state is SessionState.Authenticated) requestSync() else dismissRejection()
            }
        }
        requestSync()
    }

    fun syncNow() {
        updateOnline()
        requestSync()
    }

    private fun readOnlineState(): Boolean {
        val manager = connectivityManager ?: return true
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun registerNetworkCallback() {
        val manager = connectivityManager ?: return
        if (callbackRegistered) return
        try {
            manager.registerDefaultNetworkCallback(networkCallback)
            callbackRegistered = true
        } catch (_: RuntimeException) {
            
            updateOnline()
        }
    }

    private fun updateOnline() {
        val online = readOnlineState()
        val wasOnline = _isOnline.value
        _isOnline.value = online
        if (online && !wasOnline) requestSync()
    }

    private fun requestSync() {
        if (!_isOnline.value) return
        if (!syncGate.compareAndSet(false, true)) return
        scope.launch {
            _syncing.value = true
            try {
                if (readOnlineState()) {
                    val result = repository.syncPendingWaterings()
                    if (result.rejected > 0) _rejected.value += result.rejected
                }
            } catch (_: Exception) {
            } finally {
                _syncing.value = false
                syncGate.set(false)
            }
        }
    }
}
