package ru.checktheplants.leika.notifications

import android.net.Uri


data class PendingNotificationTarget(
    val notificationId: Int? = null,
    val plantId: Int? = null
)

fun parseNotificationLink(uri: Uri?): PendingNotificationTarget? {
    if (uri == null || uri.scheme != "leika" || uri.host != "notifications") return null
    return PendingNotificationTarget(
        notificationId = uri.getQueryParameter("notificationId")?.toIntOrNull()?.takeIf { it > 0 },
        plantId = uri.getQueryParameter("plantId")?.toIntOrNull()?.takeIf { it > 0 }
    )
}
