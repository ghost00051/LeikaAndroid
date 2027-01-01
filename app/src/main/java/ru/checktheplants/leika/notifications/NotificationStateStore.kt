package ru.checktheplants.leika.notifications

import android.content.Context
import androidx.core.content.edit


class NotificationStateStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    
    fun lastNotifiedId(userId: Int): Int? {
        val key = "last_notified_$userId"
        return if (prefs.contains(key)) prefs.getInt(key, 0) else null
    }

    fun setLastNotifiedId(userId: Int, notificationId: Int) {
        prefs.edit { putInt("last_notified_$userId", notificationId.coerceAtLeast(0)) }
    }

    fun permissionAsked(): Boolean = prefs.getBoolean(KEY_PERMISSION_ASKED, false)

    fun setPermissionAsked() {
        prefs.edit { putBoolean(KEY_PERMISSION_ASKED, true) }
    }

    fun lastSyncAt(): Long = prefs.getLong(KEY_LAST_SYNC_AT, 0L)

    fun setLastSyncAt(value: Long) {
        prefs.edit { putLong(KEY_LAST_SYNC_AT, value) }
    }

    private companion object {
        const val PREFS_NAME = "leika_notifications_state"
        const val KEY_PERMISSION_ASKED = "permission_asked"
        const val KEY_LAST_SYNC_AT = "last_sync_at"
    }
}
