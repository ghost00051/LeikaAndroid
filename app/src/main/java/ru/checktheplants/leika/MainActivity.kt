package ru.checktheplants.leika

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import ru.checktheplants.leika.notifications.PendingNotificationTarget
import ru.checktheplants.leika.notifications.parseNotificationLink
import ru.checktheplants.leika.ui.LeikaApp
import ru.checktheplants.leika.ui.auth.AuthValidation

class MainActivity : ComponentActivity() {

    private val pendingResetToken = mutableStateOf<String?>(null)
    private val pendingGardenToken = mutableStateOf<String?>(null)
    private val pendingNotification = mutableStateOf<PendingNotificationTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        pendingResetToken.value = if (savedInstanceState == null) {
            AuthValidation.extractResetTokenFromUri(intent?.data)
        } else {
            savedInstanceState.getString(RESET_TOKEN)
        }
        pendingGardenToken.value = if (savedInstanceState == null) {
            extractGardenToken(intent?.data)
        } else {
            savedInstanceState.getString(GARDEN_TOKEN)
        }
        pendingNotification.value = if (savedInstanceState == null) {
            parseNotificationLink(intent?.data)
        } else if (savedInstanceState.getBoolean(NOTIFICATION_PRESENT, false)) {
            PendingNotificationTarget(
                notificationId = savedInstanceState.getInt(NOTIFICATION_ID, -1).takeIf { it > 0 },
                plantId = savedInstanceState.getInt(PLANT_ID, -1).takeIf { it > 0 }
            )
        } else {
            null
        }

        val container = (application as LeikaApplication).container
        setContent {
            LeikaApp(
                container = container,
                pendingResetToken = pendingResetToken.value,
                onResetTokenConsumed = { pendingResetToken.value = null },
                pendingGardenToken = pendingGardenToken.value,
                onGardenTokenConsumed = { pendingGardenToken.value = null },
                pendingNotification = pendingNotification.value,
                onNotificationConsumed = { pendingNotification.value = null }
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(RESET_TOKEN, pendingResetToken.value)
        outState.putString(GARDEN_TOKEN, pendingGardenToken.value)
        outState.putBoolean(NOTIFICATION_PRESENT, pendingNotification.value != null)
        outState.putInt(NOTIFICATION_ID, pendingNotification.value?.notificationId ?: -1)
        outState.putInt(PLANT_ID, pendingNotification.value?.plantId ?: -1)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        AuthValidation.extractResetTokenFromUri(intent.data)?.let { token ->
            pendingResetToken.value = token
        }
        extractGardenToken(intent.data)?.let { token ->
            pendingGardenToken.value = token
        }
        parseNotificationLink(intent.data)?.let { target ->
            pendingNotification.value = target
        }
    }

    private fun extractGardenToken(uri: Uri?): String? {
        if (uri == null || uri.host != "checktheplants.ru") return null
        val segments = uri.pathSegments
        if (segments.firstOrNull() != "garden") return null
        return segments.getOrNull(1)?.takeIf { it.isNotBlank() }
    }

    private companion object {
        const val RESET_TOKEN = "pendingResetToken"
        const val GARDEN_TOKEN = "pendingGardenToken"
        const val NOTIFICATION_PRESENT = "pendingNotificationPresent"
        const val NOTIFICATION_ID = "pendingNotificationId"
        const val PLANT_ID = "pendingNotificationPlantId"
    }
}
