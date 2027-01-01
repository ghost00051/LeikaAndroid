package ru.checktheplants.leika.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


@Composable
fun OfflineBanner(
    isOnline: Boolean,
    pending: Int,
    syncing: Boolean,
    modifier: Modifier = Modifier
) {
    val message = offlineBannerMessage(isOnline, pending, syncing)
    AnimatedVisibility(
        visible = message != null,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut()
    ) {
        val shape = RoundedCornerShape(999.dp)
        Row(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .shadow(8.dp, shape)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (isOnline) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = message.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                lineHeight = 17.sp
            )
        }
    }
}

private fun pluralizeWateringMarks(count: Int): String {
    val value = kotlin.math.abs(count)
    val lastTwo = value % 100
    val last = value % 10
    return when {
        last == 1 && lastTwo != 11 -> "$value отметка полива ждёт отправки"
        last in 2..4 && lastTwo !in 12..14 -> "$value отметки полива ждут отправки"
        else -> "$value отметок полива ждут отправки"
    }
}

internal fun offlineBannerMessage(isOnline: Boolean, pending: Int, syncing: Boolean): String? {
    val count = pending.coerceAtLeast(0)
    if (syncing && count > 0) return "Отправляем отметки полива…"
    if (!isOnline && count > 0) return "Нет сети — ${pluralizeWateringMarks(count)}"
    if (!isOnline) return "Нет сети — показываем сохранённые данные"
    if (count > 0) return pluralizeWateringMarks(count)
    return null
}
