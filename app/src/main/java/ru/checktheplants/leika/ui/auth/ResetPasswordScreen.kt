package ru.checktheplants.leika.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.checktheplants.leika.R


@Composable
fun ResetPasswordScreen(
    viewModel: ResetPasswordViewModel,
    onNavigateToLogin: () -> Unit,
    onRequestNewLink: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val auth = authColors()
    val repeatFocus = remember { FocusRequester() }

    ResetPage(onBack = onNavigateToLogin) {
        when (state.phase) {
            ResetPhase.Verifying -> {
                ResetHero(
                    badge = true,
                    title = "Проверяем ссылку…",
                    description = "Это займёт пару секунд."
                )
                ResetBody { ResetSpinner() }
            }

            ResetPhase.Invalid -> {
                ResetHero(
                    badge = false,
                    iconRes = R.drawable.ic_auth_alert_triangle,
                    tone = ResetTone.Warning,
                    title = "Ссылка не работает",
                    description = state.error
                        ?: "Ссылка недействительна или устарела. Запросите новую."
                )
                ResetBody {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AuthPillButton(
                            text = "Запросить новую ссылку",
                            onClick = onRequestNewLink,
                            filled = true
                        )
                        if (state.retryable) {
                            AuthPillButton(
                                text = if (state.loading) "Проверяем…" else "Попробовать снова",
                                onClick = viewModel::verify,
                                filled = false,
                                enabled = !state.loading
                            )
                        }
                    }
                }
            }

            ResetPhase.Ready -> {
                val description = buildString {
                    if (state.maskedEmail.isNotBlank()) {
                        append("Придумайте новый пароль для аккаунта ${state.maskedEmail}. ")
                    } else {
                        append("Придумайте новый пароль. ")
                    }
                    append("Минимум ${AuthValidation.MIN_PASSWORD_LENGTH} символов. ")
                    append("После смены пароля все активные сессии будут закрыты.")
                }
                ResetHero(
                    badge = true,
                    title = "Новый пароль",
                    description = description
                )
                ResetBody {
                    val formError = state.passwordError ?: state.repeatError ?: state.error
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        AuthPasswordField(
                            value = state.password,
                            onValueChange = viewModel::onPasswordChange,
                            label = "Новый пароль",
                            placeholder = "Минимум 8 символов",
                            visible = state.passwordVisible,
                            onToggleVisibility = viewModel::onTogglePasswordVisibility,
                            isError = state.passwordError != null,
                            enabled = !state.loading,
                            imeAction = ImeAction.Next,
                            onImeAction = { repeatFocus.requestFocus() },
                            minHeight = 54.dp,
                            cornerRadius = 14.dp,
                            fieldColor = auth.fieldReset,
                            focusFieldColor = auth.resetFocus,
                            placeholderColor = auth.muted.copy(alpha = 0.8f),
                            labelSize = 13.sp
                        )
                        AuthPasswordField(
                            value = state.passwordRepeat,
                            onValueChange = viewModel::onPasswordRepeatChange,
                            label = "Повторите пароль",
                            placeholder = "Повторите пароль",
                            visible = state.passwordVisible,
                            onToggleVisibility = viewModel::onTogglePasswordVisibility,
                            isError = state.repeatError != null,
                            enabled = !state.loading,
                            imeAction = ImeAction.Done,
                            onImeAction = {
                                focusManager.clearFocus()
                                viewModel.submit()
                            },
                            modifier = Modifier.focusRequester(repeatFocus),
                            minHeight = 54.dp,
                            cornerRadius = 14.dp,
                            fieldColor = auth.fieldReset,
                            focusFieldColor = auth.resetFocus,
                            placeholderColor = auth.muted.copy(alpha = 0.8f),
                            labelSize = 13.sp
                        )
                        ShowPasswordToggle(
                            checked = state.passwordVisible,
                            onCheckedChange = { viewModel.onTogglePasswordVisibility() },
                            modifier = Modifier.align(Alignment.Start)
                        )
                        if (formError != null) {
                            AuthFormErrorBanner(text = formError)
                        }
                        AuthPrimaryButton(
                            text = if (state.loading) "Сохраняем…" else "Сохранить новый пароль",
                            onClick = {
                                focusManager.clearFocus()
                                viewModel.submit()
                            },
                            loading = state.loading,
                            height = 54.dp,
                            cornerRadius = 14.dp
                        )
                    }
                }
            }

            ResetPhase.Done -> {
                ResetHero(
                    badge = false,
                    iconRes = R.drawable.ic_auth_shield_check,
                    tone = ResetTone.Success,
                    title = "Пароль изменён",
                    description = "Теперь войдите в аккаунт с новым паролем. Все прежние сессии закрыты — на других устройствах потребуется войти заново."
                )
                ResetBody {
                    AuthPillButton(
                        text = "Войти",
                        onClick = onNavigateToLogin,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }
}
