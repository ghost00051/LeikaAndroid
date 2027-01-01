package ru.checktheplants.leika.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.checktheplants.leika.R


@Composable
fun ForgotPasswordScreen(
    viewModel: ForgotPasswordViewModel,
    onBack: () -> Unit,
    onOpenReset: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val auth = authColors()

    LaunchedEffect(state.resolvedToken) {
        val token = state.resolvedToken
        if (token != null) {
            focusManager.clearFocus()
            viewModel.onTokenConsumed()
            onOpenReset(token)
        }
    }

    ResetPage(onBack = onBack) {
        val sentMessage = state.sentMessage
        if (sentMessage == null) {
            ResetHero(
                badge = true,
                title = "Сброс пароля",
                description = "Укажите email аккаунта — отправим ссылку для создания нового пароля. Ссылка действует 30 минут."
            )
            ResetBody {
                state.error?.let { message ->
                    AuthFormErrorBanner(text = message)
                    Spacer(Modifier.height(18.dp))
                }

                AuthTextField(
                    value = state.email,
                    onValueChange = viewModel::onEmailChange,
                    label = "Email",
                    placeholder = "name@example.com",
                    leadingIconRes = R.drawable.ic_auth_mail,
                    isError = state.emailError != null,
                    enabled = !state.loading,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            viewModel.submit()
                        }
                    ),
                    minHeight = 54.dp,
                    cornerRadius = 14.dp,
                    fieldColor = auth.fieldReset,
                    focusFieldColor = auth.resetFocus,
                    placeholderColor = auth.muted.copy(alpha = 0.8f),
                    labelSize = 13.sp
                )
                Spacer(Modifier.height(18.dp))

                AuthPrimaryButton(
                    text = if (state.loading) "Отправляем…" else "Отправить ссылку",
                    onClick = {
                        focusManager.clearFocus()
                        viewModel.submit()
                    },
                    loading = state.loading,
                    height = 54.dp,
                    cornerRadius = 14.dp,
                    leadingIconRes = R.drawable.ic_auth_send
                )

                ManualLinkEntry(
                    state = state,
                    viewModel = viewModel,
                    auth = auth,
                    focusManager = focusManager
                )
            }
        } else {
            ResetHero(
                badge = false,
                iconRes = R.drawable.ic_auth_check_circle,
                tone = ResetTone.Success,
                title = "Ссылка отправлена",
                description = "Проверьте почту ${state.sentTo.orEmpty()} — письмо от «Лейки». Если письма нет, посмотрите в папке «Спам»."
            )
            ResetBody {
                state.error?.let { message ->
                    AuthFormErrorBanner(text = message)
                    Spacer(Modifier.height(18.dp))
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AuthPillButton(
                        text = if (state.loading) "Отправляем…" else "Отправить снова",
                        onClick = viewModel::submit,
                        filled = false,
                        enabled = state.cooldownSeconds == 0 && !state.loading
                    )
                    AuthTimerText(
                        text = if (state.cooldownSeconds > 0) {
                            "Повторно через ${state.cooldownSeconds} с"
                        } else {
                            "Можно отправить сейчас"
                        }
                    )
                }

                ManualLinkEntry(
                    state = state,
                    viewModel = viewModel,
                    auth = auth,
                    focusManager = focusManager
                )
            }
        }
    }
}


@Composable
private fun ManualLinkEntry(
    state: ForgotPasswordUiState,
    viewModel: ForgotPasswordViewModel,
    auth: AuthColors,
    focusManager: FocusManager
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(14.dp))
        AuthPillButton(
            text = if (state.showTokenInput) {
                "Скрыть ввод ссылки"
            } else {
                "Ввести ссылку из письма"
            },
            onClick = viewModel::toggleTokenInput,
            filled = false,
            enabled = !state.loading
        )

        if (state.showTokenInput) {
            Spacer(Modifier.height(18.dp))
            AuthTextField(
                value = state.tokenInput,
                onValueChange = viewModel::onTokenInputChange,
                label = "Ссылка или код из письма",
                placeholder = "leika://reset-password?token=...",
                leadingIconRes = R.drawable.ic_auth_mail,
                isError = state.tokenInputError != null,
                enabled = !state.loading,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        viewModel.continueWithToken()
                    }
                ),
                minHeight = 54.dp,
                cornerRadius = 14.dp,
                fieldColor = auth.fieldReset,
                focusFieldColor = auth.resetFocus,
                placeholderColor = auth.muted.copy(alpha = 0.8f),
                labelSize = 13.sp
            )
            Spacer(Modifier.height(18.dp))
            AuthPrimaryButton(
                text = "Продолжить",
                onClick = {
                    focusManager.clearFocus()
                    viewModel.continueWithToken()
                },
                height = 54.dp,
                cornerRadius = 14.dp
            )
            state.tokenInputError?.let { error ->
                Spacer(Modifier.height(12.dp))
                AuthFormErrorBanner(text = error)
            }
        }
    }
}
