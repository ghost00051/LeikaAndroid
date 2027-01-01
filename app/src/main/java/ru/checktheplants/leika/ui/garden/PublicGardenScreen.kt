package ru.checktheplants.leika.ui.garden

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.checktheplants.leika.data.network.PublicGardenDto
import ru.checktheplants.leika.data.repository.LeikaRepository
import ru.checktheplants.leika.ui.components.AppCard
import ru.checktheplants.leika.ui.components.AppTopBar
import ru.checktheplants.leika.ui.components.EmptyState
import ru.checktheplants.leika.ui.components.ErrorContent
import ru.checktheplants.leika.ui.components.LoadingContent
import ru.checktheplants.leika.ui.util.formatIsoDate
import ru.checktheplants.leika.ui.util.userMessage

@Composable
fun PublicGardenScreen(
    repository: LeikaRepository,
    token: String,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var garden by remember { mutableStateOf<PublicGardenDto?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(token, attempt) {
        loading = true
        error = null
        try {
            val response = repository.publicGarden(token)
            garden = response.garden
            if (response.garden == null) {
                error = "Сад не найден или ссылка отозвана."
            }
        } catch (e: Exception) {
            error = e.userMessage("Не удалось загрузить сад. Проверьте подключение.")
        } finally {
            loading = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        AppTopBar(title = "Публичный сад", onBack = onBack)
        when {
            loading -> LoadingContent()
            error != null -> ErrorContent(
                message = error.orEmpty(),
                onRetry = { attempt++ }
            )
            garden != null -> {
                val data = garden ?: return@Column
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                ) {
                    AppCard {
                        Text(
                            text = "Сад: ${data.ownerName?.takeIf { it.isNotBlank() } ?: "Садовод-любитель"}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Растений: ${data.plantCount} · просмотров: ${data.viewCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        data.sharedAt?.let { iso ->
                            Text(
                                text = "Опубликован: ${formatIsoDate(iso, false)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (data.plants.isEmpty()) {
                        EmptyState(
                            title = "В саду пока нет растений",
                            subtitle = "Владелец ещё не добавил растения в этот публичный сад."
                        )
                    } else {
                        data.plants.forEach { plant ->
                            AppCard(contentPadding = PaddingValues(14.dp)) {
                                Text(
                                    text = plant.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (!plant.species.isNullOrBlank()) {
                                    Text(
                                        text = plant.species.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Полив каждые ${plant.intervalDays ?: 7} дн.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
            else -> EmptyState(
                title = "Сад не найден",
                subtitle = "Ссылка недействительна или была отозвана."
            )
        }
    }
}
