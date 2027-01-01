package ru.checktheplants.leika.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.checktheplants.leika.ui.auth.AuthFormErrorBanner
import ru.checktheplants.leika.ui.auth.AuthPrimaryButton
import ru.checktheplants.leika.ui.auth.AuthTextField
import ru.checktheplants.leika.ui.components.AppCard
import ru.checktheplants.leika.ui.components.AppTopBar

@Composable
fun EditProfileScreen(
    email: String,
    viewModel: EditProfileViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .navigationBarsPadding()
    ) {
        AppTopBar(title = "Редактировать профиль", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            state.error?.let {
                AuthFormErrorBanner(it)
                Spacer(Modifier.height(12.dp))
            }
            Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 18.dp)
                .size(96.dp).background(Color(0xFF80D3A5), CircleShape), contentAlignment = Alignment.Center) {
                Text((state.name.trim().firstOrNull() ?: email.firstOrNull() ?: 'Л').uppercase(),
                    style = MaterialTheme.typography.headlineLarge, color = Color(0xFF103625))
            }
            AppCard {
                AuthTextField(
                    minHeight = 46.dp,
                    labelSize = 13.sp,
                    fieldColor = MaterialTheme.colorScheme.background,
                    value = state.name,
                    onValueChange = viewModel::onNameChange,
                    label = "Имя",
                    placeholder = "Как к вам обращаться",
                    isError = state.nameError != null,
                    enabled = !state.saving
                )
                state.nameError?.let { FieldError(it) }
                Spacer(Modifier.height(12.dp))
                AuthTextField(
                    minHeight = 46.dp,
                    labelSize = 13.sp,
                    fieldColor = MaterialTheme.colorScheme.background,
                    value = state.username,
                    onValueChange = viewModel::onUsernameChange,
                    label = "Имя пользователя",
                    placeholder = "username",
                    isError = state.usernameError != null,
                    enabled = !state.saving
                )
                state.usernameError?.let { FieldError(it) }
                Spacer(Modifier.height(12.dp))
                AuthTextField(
                    minHeight = 46.dp,
                    labelSize = 13.sp,
                    fieldColor = MaterialTheme.colorScheme.background,
                    value = state.bio,
                    onValueChange = viewModel::onBioChange,
                    label = "О себе",
                    placeholder = "",
                    isError = state.bioError != null,
                    enabled = !state.saving,
                    singleLine = false
                )
                state.bioError?.let { FieldError(it) }
                Spacer(Modifier.height(12.dp))
                AuthTextField(
                    minHeight = 46.dp,
                    labelSize = 13.sp,
                    fieldColor = MaterialTheme.colorScheme.background,
                    value = email, onValueChange = {}, label = "Email", enabled = false)
                Spacer(Modifier.height(12.dp))
                AuthTextField(
                    minHeight = 46.dp,
                    labelSize = 13.sp,
                    fieldColor = MaterialTheme.colorScheme.background,
                    value = state.phone,
                    onValueChange = viewModel::onPhoneChange,
                    label = "Телефон (необязательно)",
                    placeholder = "+7 900 000-00-00",
                    isError = state.phoneError != null,
                    enabled = !state.saving
                )
                state.phoneError?.let { FieldError(it) }
                Spacer(Modifier.height(12.dp))
            }
            Spacer(Modifier.height(16.dp))
            AuthPrimaryButton(
                text = if (state.saving) "Сохраняем…" else "Сохранить",
                onClick = {
                    focusManager.clearFocus()
                    viewModel.save()
                },
                loading = state.saving,
                height = 48.dp,
                cornerRadius = 16.dp,
                buttonColor = Color(0xFF80D3A5),
                textColor = Color(0xFF103625)
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FieldError(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 2.dp)
    )
}
