package ru.checktheplants.leika.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.checktheplants.leika.R
import ru.checktheplants.leika.ui.components.LocalHaptics
import ru.checktheplants.leika.ui.theme.InterFontFamily

@Composable
fun RegisterScreen(
    viewModel: RegisterViewModel,
    onNavigateToLogin: () -> Unit,
    onOpenLegal: (String) -> Unit,
    onHomeClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val haptics = LocalHaptics.current
    val auth = authColors()
    val busy = state.loading
    val formError = state.nameError
        ?: state.emailError
        ?: state.passwordError
        ?: state.consentError
        ?: state.error

    val consentTextStyle = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        color = auth.muted
    )

    AuthPage(onHomeClick = onHomeClick) {
        AuthCard(
            heroTitle = "Создать аккаунт",
            heroSubtitle = "Начните ухаживать за растениями вместе с «Лейкой»"
        ) {
            AuthTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                label = "Имя",
                placeholder = "Как вас зовут",
                leadingIconRes = R.drawable.ic_auth_user,
                isError = state.nameError != null,
                enabled = !busy,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                )
            )
            Spacer(Modifier.height(16.dp))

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
                placeholder = "Не менее 8 символов",
                visible = state.passwordVisible,
                onToggleVisibility = viewModel::onTogglePasswordVisibility,
                isError = state.passwordError != null,
                enabled = !busy,
                imeAction = ImeAction.Done,
                onImeAction = { focusManager.clearFocus() }
            )
            Spacer(Modifier.height(8.dp))
            PasswordStrengthMeter(password = state.password)
            Spacer(Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AuthConsentRow(
                    checked = state.privacyAccepted,
                    onCheckedChange = viewModel::onPrivacyAcceptedChange,
                    enabled = !busy,
                    isError = state.consentError != null && !state.privacyAccepted,
                    text = buildAnnotatedString {
                        append("Даю отдельное согласие на обработку ")
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "consent",
                                styles = linkStyles(auth.accentStrong)
                            ) {
                                haptics?.click()
                                onOpenLegal("consent")
                            }
                        ) {
                            append("персональных данных")
                        }
                    }
                )
                AuthConsentRow(
                    checked = state.termsAccepted,
                    onCheckedChange = viewModel::onTermsAcceptedChange,
                    enabled = !busy,
                    isError = state.consentError != null && !state.termsAccepted,
                    text = buildAnnotatedString {
                        append("Принимаю ")
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "terms",
                                styles = linkStyles(auth.accentStrong)
                            ) {
                                haptics?.click()
                                onOpenLegal("terms")
                            }
                        ) {
                            append("пользовательское соглашение")
                        }
                    }
                )
                Text(
                    text = buildAnnotatedString {
                        append("До регистрации ознакомьтесь с ")
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "privacy",
                                styles = linkStyles(auth.accentStrong)
                            ) {
                                haptics?.click()
                                onOpenLegal("privacy")
                            }
                        ) {
                            append("Политикой обработки персональных данных")
                        }
                        append(".")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    style = consentTextStyle
                )
                MarketingConsentCard(
                    checked = state.marketingConsent,
                    onCheckedChange = viewModel::onMarketingConsentChange,
                    onOpenPrivacy = { onOpenLegal("privacy") },
                    enabled = !busy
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
                text = if (state.loading) "Создаём аккаунт..." else "Создать аккаунт",
                onClick = {
                    focusManager.clearFocus()
                    viewModel.submit()
                },
                loading = state.loading
            )

            Spacer(Modifier.height(14.dp))
            SecurityNotice()

            AuthSwitchPrompt(
                prefix = "Уже есть аккаунт?",
                action = "Войти",
                onClick = onNavigateToLogin,
                enabled = !busy
            )
        }
    }
}
