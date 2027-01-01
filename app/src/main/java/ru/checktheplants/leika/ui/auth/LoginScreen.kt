package ru.checktheplants.leika.ui.auth

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.checktheplants.leika.R
import ru.checktheplants.leika.ui.components.LocalHaptics

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onNavigateToRegister: () -> Unit,
    onNavigateToForgot: () -> Unit,
    onHomeClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val auth = authColors()
    val busy = state.loading || state.passkeyLoading
    val formError = state.error ?: state.emailError ?: state.passwordError

    AuthPage(cardGap = 38.dp, onHomeClick = onHomeClick) {
        AuthCard(
            heroTitle = "С возвращением",
            heroSubtitle = "Войдите, чтобы продолжить уход за растениями"
        ) {
            AuthTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = "Email",
                placeholder = "name@example.com",
                leadingIconRes = R.drawable.ic_auth_mail,
                isError = state.emailError != null,
                enabled = !busy,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                )
            )
            Spacer(Modifier.height(16.dp))

            AuthPasswordField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                label = "Пароль",
                placeholder = "Пароль",
                visible = state.passwordVisible,
                onToggleVisibility = viewModel::onTogglePasswordVisibility,
                isError = state.passwordError != null,
                enabled = !busy,
                imeAction = ImeAction.Done,
                onImeAction = {
                    focusManager.clearFocus()
                    viewModel.submit()
                }
            )
            Spacer(Modifier.height(18.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .toggleable(state.rememberMe, !busy, Role.Checkbox, onValueChange = viewModel::onRememberChange),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AuthCheckbox(checked = state.rememberMe)
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = "Запомнить меня",
                        color = auth.muted,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                }
                Text(
                    text = "Забыли пароль?",
                    color = auth.muted,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(enabled = !busy) {
                            haptics?.tick()
                            onNavigateToForgot()
                        }
                        .padding(horizontal = 2.dp, vertical = 4.dp)
                )
            }

            if (formError != null) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = formError,
                    color = auth.danger,
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )
            }

            Spacer(Modifier.height(16.dp))
            AuthPrimaryButton(
                text = if (state.loading) "Выполняется вход..." else "Войти",
                onClick = {
                    focusManager.clearFocus()
                    viewModel.submit()
                },
                loading = state.loading,
                enabled = !state.passkeyLoading
            )
            Spacer(Modifier.height(16.dp))

            AuthOrDivider()
            Spacer(Modifier.height(16.dp))

            AuthPasskeyButton(
                text = if (state.passkeyLoading) {
                    "Подтвердите вход..."
                } else {
                    "Войти с ключом доступа"
                },
                onClick = {
                    focusManager.clearFocus()
                    viewModel.loginWithPasskey(context)
                },
                enabled = !busy
            )

            AuthSwitchPrompt(
                prefix = "Нет аккаунта?",
                action = "Создать аккаунт",
                onClick = onNavigateToRegister,
                enabled = !busy
            )
        }
    }
}
