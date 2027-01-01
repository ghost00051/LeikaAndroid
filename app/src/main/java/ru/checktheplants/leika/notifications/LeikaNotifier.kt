package ru.checktheplants.leika.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import ru.checktheplants.leika.MainActivity
import ru.checktheplants.leika.R
import ru.checktheplants.leika.data.network.NotificationDto
import java.time.Instant


object LeikaNotifier {
    const val EXTRA_NOTIFICATION_ID = "notificationId"
    const val EXTRA_PLANT_ID = "plantId"
    const val EXTRA_OPEN_NOTIFICATIONS = "openNotifications"

    private const val ACTION_OPEN_NOTIFICATIONS = "ru.checktheplants.leika.action.OPEN_NOTIFICATIONS"
    private const val WELCOME_NOTIFICATION_ID = 900_001
    private const val TEST_NOTIFICATION_ID = 900_002

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val watering = NotificationChannel(
            CHANNEL_WATERING,
            "Полив и сводки",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Напоминания полить растение, утренняя сводка и итоги недели"
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 180L, 120L, 180L)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
        }
        val care = NotificationChannel(
            CHANNEL_CARE,
            "Уход и советы",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Подкормка, опрыскивание, обработка и сезонные советы"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
        }
        val garden = NotificationChannel(
            CHANNEL_GARDEN,
            "Сад",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "События публичного сада"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
        }
        val general = NotificationChannel(
            CHANNEL_GENERAL,
            "Лейка",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Служебные и прочие уведомления приложения"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PRIVATE
        }
        manager.createNotificationChannels(listOf(watering, care, garden, general))
    }

    
    fun hasRuntimePermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun areNotificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun canPost(context: Context): Boolean =
        hasRuntimePermission(context) && areNotificationsEnabled(context)

    @SuppressLint("MissingPermission")
    fun postServerNotification(context: Context, item: NotificationDto): Boolean {
        if (!canPost(context)) return false
        val kind = notificationKind(item.type)
        val title = item.title?.takeIf { it.isNotBlank() } ?: "Уведомление «Лейки»"
        val body = item.body?.takeIf { it.isNotBlank() } ?: "Откройте приложение, чтобы посмотреть подробности."

        val openUri = Uri.Builder()
            .scheme("leika")
            .authority("notifications")
            .appendQueryParameter(EXTRA_NOTIFICATION_ID, item.id.toString())
            .apply {
                item.plant_id?.let { appendQueryParameter(EXTRA_PLANT_ID, it.toString()) }
            }
            .build()
        val contentIntent = PendingIntent.getActivity(
            context,
            200_000 + item.id,
            Intent(context, MainActivity::class.java).apply {
                action = ACTION_OPEN_NOTIFICATIONS
                data = openUri
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val markReadIntent = PendingIntent.getBroadcast(
            context,
            300_000 + item.id,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_MARK_READ
                putExtra(EXTRA_NOTIFICATION_ID, item.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val priority = if (kind == NotificationKind.WATERING) {
            NotificationCompat.PRIORITY_HIGH
        } else {
            NotificationCompat.PRIORITY_DEFAULT
        }
        val builder = NotificationCompat.Builder(context, kind.channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setCategory(
                if (kind == NotificationKind.WATERING) {
                    NotificationCompat.CATEGORY_REMINDER
                } else {
                    NotificationCompat.CATEGORY_STATUS
                }
            )
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(contentIntent)
            .addAction(0, "Прочитать", markReadIntent)

        parseWhen(item.created_at ?: item.scheduled_for)?.let {
            builder.setWhen(it).setShowWhen(true)
        }
        return try {
            NotificationManagerCompat.from(context).notify(item.id, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    
    @SuppressLint("MissingPermission")
    fun postWelcome(context: Context, unreadCount: Int): Boolean {
        if (!canPost(context)) return false
        val text = if (unreadCount > 0) {
            "У вас ${pluralizeNotifications(unreadCount)}. Откройте приложение, чтобы посмотреть."
        } else {
            "Напоминания о поливе и советы по уходу будут появляться здесь."
        }
        val contentIntent = openNotificationsIntent(context, 900_001)
        val markAllIntent = PendingIntent.getBroadcast(
            context,
            900_001,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_MARK_ALL_READ
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_GENERAL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Уведомления «Лейки» включены")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .apply {
                if (unreadCount > 0) addAction(0, "Прочитать все", markAllIntent)
            }
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(WELCOME_NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun postTest(context: Context): Boolean {
        if (!canPost(context)) return false
        val text = "Системные уведомления «Лейки» работают. Нажмите, чтобы открыть раздел уведомлений."
        val notification = NotificationCompat.Builder(context, CHANNEL_GENERAL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Проверка уведомлений")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(openNotificationsIntent(context, 900_002))
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(TEST_NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelServerNotification(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    fun cancelWelcome(context: Context) {
        NotificationManagerCompat.from(context).cancel(WELCOME_NOTIFICATION_ID)
    }

    private fun openNotificationsIntent(context: Context, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            900_000 + requestCode,
            Intent(context, MainActivity::class.java).apply {
                action = ACTION_OPEN_NOTIFICATIONS
                data = "leika://notifications".toUri()
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun parseWhen(value: String?): Long? {
        if (value.isNullOrBlank()) return null
        return runCatching { Instant.parse(value).toEpochMilli() }.getOrNull()
    }
}
