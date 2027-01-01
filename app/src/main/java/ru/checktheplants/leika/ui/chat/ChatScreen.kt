package ru.checktheplants.leika.ui.chat

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import ru.checktheplants.leika.R
import ru.checktheplants.leika.ui.auth.AuthFormErrorBanner
import ru.checktheplants.leika.ui.auth.AuthPillButton
import ru.checktheplants.leika.ui.auth.AuthTextField
import ru.checktheplants.leika.ui.components.AppTopBar
import ru.checktheplants.leika.ui.components.EmptyState
import ru.checktheplants.leika.ui.components.ErrorContent
import ru.checktheplants.leika.ui.components.LocalHaptics
import ru.checktheplants.leika.ui.components.LoadingContent
import ru.checktheplants.leika.ui.util.absoluteMediaUrl
import ru.checktheplants.leika.ui.util.formatIsoDate

private val suggestions = listOf(
    "Что полить сегодня?",
    "Покажи график полива",
    "Сколько у меня растений?"
)

@Composable
fun ChatScreen(viewModel: ChatViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) viewModel.sendPhoto(context, uri)
    }

    LaunchedEffect(state.messages.size, state.sending) {
        val count = state.messages.size + (if (state.sending) 1 else 0)
        if (count > 0) {
            listState.animateScrollToItem(count - 1)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().imePadding()) {
        val compact = maxHeight < 220.dp
        val narrow = maxWidth < 355.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.2f
        Column(Modifier.fillMaxSize()) {
            if (!compact) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(36.dp).background(Color(0xFF7C9082), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painterResource(R.drawable.ic_auth_sparkles), null, Modifier.size(20.dp), Color.White)
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(if (narrow) "Лейка" else "ИИ-помощник Лейка", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        if (!narrow) Text("Помню контекст разговора", fontSize = 12.sp, lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    listOf("Новый чат" to R.drawable.ic_add, "История" to R.drawable.ic_nav_chat)
                        .forEach { (label, icon) ->
                            IconButton(onClick = {
                                haptics?.click()
                                if (icon == R.drawable.ic_add) viewModel.newChat() else viewModel.openHistory()
                            }) {
                                Box(Modifier.size(34.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                                    contentAlignment = Alignment.Center) {
                                    Icon(painterResource(icon), label, Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                        }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.loading && state.messages.isEmpty() -> LoadingContent()
                    state.messages.isEmpty() && state.error != null -> ErrorContent(
                        message = state.error.orEmpty(),
                        onRetry = viewModel::reloadHistory
                    )
                    else -> Column(modifier = Modifier.fillMaxSize()) {
                        if (state.messages.isEmpty()) {
                            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 12.dp)) {
                                Text(
                                    "Привет! Я ИИ-помощник — помогу уследить за поливом и уходом за растениями. Напиши «Что полить?», «Покажи график» или «Сколько у меня растений?» — всё покажу. Можно прикрепить фото растения — посмотрю, что с ним, и продолжу разговор по этому же растению.",
                                    modifier = Modifier.fillMaxWidth(0.94f).padding(start = 12.dp)
                                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp,18.dp,18.dp,6.dp))
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    fontSize = 15.sp, lineHeight = 22.sp
                                )
                                Text("С ЧЕГО НАЧАТЬ", Modifier.padding(start = 16.dp, top = 14.dp, bottom = 8.dp),
                                    fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                SuggestionChips(onSuggestion = viewModel::send)
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(state.messages) { message ->
                                    MessageBubble(message)
                                }
                                if (state.sending) {
                                    item { TypingBubble() }
                                }
                            }
                        }
                        state.error?.let { message ->
                            AuthFormErrorBanner(
                                text = message,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (this@BoxWithConstraints.maxHeight >= 490.dp) {
                Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { photoPicker.launch("image/*") }, enabled = !state.sending,
                        modifier = Modifier.background(MaterialTheme.colorScheme.surface, CircleShape)) {
                        Icon(painterResource(R.drawable.ic_photo), null, Modifier.size(16.dp))
                        Text(" Диагностика по фото", fontSize = 12.sp)
                    }
                    Text("  1 фото", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            ChatInputBar(
                narrow = narrow,
                state = state,
                onInputChange = viewModel::onInputChange,
                onPickPhoto = { photoPicker.launch("image/*") },
                onSend = {
                    focusManager.clearFocus()
                    viewModel.send()
                },
                onDismissError = viewModel::dismissError
            )
            if (state.showHistory) {
                HistoryDialog(
                    state = state,
                    onSelect = viewModel::selectSession,
                    onDelete = viewModel::deleteSession,
                    onNewChat = {
                        viewModel.newChat()
                        viewModel.closeHistory()
                    },
                    onClose = viewModel::closeHistory
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuggestionChips(onSuggestion: (String) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        suggestions.forEach { suggestion ->
            Text(suggestion, fontSize = 12.sp, lineHeight = 18.sp,
                modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable { onSuggestion(suggestion) }.padding(horizontal = 14.dp, vertical = 10.dp))
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessageUi) {
    val isUser = message.role == "user"
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(shape)
                .background(
                    if (isUser) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surface
                )
                .border(
                    1.dp,
                    if (isUser) Color.Transparent else MaterialTheme.colorScheme.outline,
                    shape
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column {
                val photo = absoluteMediaUrl(message.photoUrl)
                if (photo != null) {
                    AsyncImage(
                        model = photo,
                        contentDescription = "Фото растения",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .widthIn(max = 230.dp)
                            .heightIn(max = 230.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.height(6.dp))
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun TypingBubble() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Лейка печатает…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChatInputBar(
    narrow: Boolean,
    state: ChatUiState,
    onInputChange: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onSend: () -> Unit,
    onDismissError: () -> Unit
) {
    val haptics = LocalHaptics.current
    val canSend = state.input.isNotBlank() && !state.sending
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(CircleShape).background(MaterialTheme.colorScheme.surface),
        verticalAlignment = Alignment.Bottom
    ) {
        IconButton(
            onClick = {
                haptics?.click()
                onPickPhoto()
            },
            enabled = !state.sending
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_photo),
                contentDescription = "Прикрепить фото",
                tint = if (state.sending) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        AuthTextField(
            value = state.input,
            onValueChange = onInputChange,
            modifier = Modifier
                .weight(1f),
            placeholder = if (state.sending) "Лейка думает…" else if (narrow) "Спросите…" else "Спросите про полив или фото",
            cornerRadius = 28.dp,
            showBorder = false,
            enabled = !state.sending,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Send
            ),
            keyboardActions = KeyboardActions(onSend = { onSend() }),
            trailing = {
                IconButton(onClick = {
                    haptics?.click()
                    onDismissError()
                    onSend()
                }, enabled = canSend) {
                    Icon(
                        painter = painterResource(R.drawable.ic_auth_send),
                        contentDescription = "Отправить",
                        modifier = Modifier.size(36.dp).background(
                            if (canSend) MaterialTheme.colorScheme.primary else Color(0xFF7C9082), CircleShape
                        ).padding(8.dp),
                        tint = if (canSend) MaterialTheme.colorScheme.onPrimary else Color.White
                    )
                }
            }
        )
    }
}

@Composable
private fun HistoryDialog(
    state: ChatUiState,
    onSelect: (String) -> Unit,
    onDelete: (String) -> Unit,
    onNewChat: () -> Unit,
    onClose: () -> Unit
) {
    val haptics = LocalHaptics.current
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("История чатов") },
        text = {
            Column {
                when {
                    state.sessionsLoading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Загружаем…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    state.sessions.isEmpty() -> Text(
                        text = "Сохранённых чатов пока нет.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    else -> LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(state.sessions, key = { it.id }) { session ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            haptics?.tick()
                                            onSelect(session.id)
                                        }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = session.title?.takeIf { it.isNotBlank() } ?: "Чат",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatIsoDate(session.updatedAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = {
                                    haptics?.click()
                                    onDelete(session.id)
                                }) {
                                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                haptics?.click()
                onNewChat()
            }) { Text("Новый чат") }
        },
        dismissButton = {
            TextButton(onClick = {
                haptics?.tick()
                onClose()
            }) { Text("Закрыть") }
        }
    )
}
