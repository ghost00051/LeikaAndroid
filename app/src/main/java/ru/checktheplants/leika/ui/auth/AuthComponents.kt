package ru.checktheplants.leika.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.checktheplants.leika.R
import ru.checktheplants.leika.ui.components.LocalHaptics
import ru.checktheplants.leika.ui.theme.AuthAccentDark
import ru.checktheplants.leika.ui.theme.AuthAccentLight
import ru.checktheplants.leika.ui.theme.AuthAccentStrongDark
import ru.checktheplants.leika.ui.theme.AuthAccentStrongLight
import ru.checktheplants.leika.ui.theme.AuthBorderDark
import ru.checktheplants.leika.ui.theme.AuthBorderLight
import ru.checktheplants.leika.ui.theme.AuthDangerDark
import ru.checktheplants.leika.ui.theme.AuthDangerLight
import ru.checktheplants.leika.ui.theme.AuthFieldResetDark
import ru.checktheplants.leika.ui.theme.AuthFieldResetFocusDark
import ru.checktheplants.leika.ui.theme.AuthFieldResetLight
import ru.checktheplants.leika.ui.theme.AuthMarketingBgDark
import ru.checktheplants.leika.ui.theme.AuthMarketingBgLight
import ru.checktheplants.leika.ui.theme.AuthMutedDark
import ru.checktheplants.leika.ui.theme.AuthMutedLight
import ru.checktheplants.leika.ui.theme.AuthOnAccentDark
import ru.checktheplants.leika.ui.theme.AuthOnAccentLight
import ru.checktheplants.leika.ui.theme.AuthPageDark
import ru.checktheplants.leika.ui.theme.AuthPageLight
import ru.checktheplants.leika.ui.theme.AuthPanelDark
import ru.checktheplants.leika.ui.theme.AuthPanelLight
import ru.checktheplants.leika.ui.theme.AuthPlaceholderLight
import ru.checktheplants.leika.ui.theme.AuthSurfaceDark
import ru.checktheplants.leika.ui.theme.AuthSurfaceLight
import ru.checktheplants.leika.ui.theme.AuthTextDark
import ru.checktheplants.leika.ui.theme.AuthTextLight
import ru.checktheplants.leika.ui.theme.InterFontFamily
import ru.checktheplants.leika.ui.theme.ResetDangerSoft
import ru.checktheplants.leika.ui.theme.ResetSuccessSoft
import ru.checktheplants.leika.ui.theme.ResetWarningSoft
import ru.checktheplants.leika.ui.theme.StrengthMedium
import ru.checktheplants.leika.ui.theme.StrengthStrong
import ru.checktheplants.leika.ui.theme.StrengthVeryWeak
import ru.checktheplants.leika.ui.theme.StrengthWeak


data class AuthColors(
    val page: Color,
    val surface: Color,
    val panel: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val accent: Color,
    val accentStrong: Color,
    val onAccent: Color,
    val placeholder: Color,
    val marketingBg: Color,
    val fieldReset: Color,
    val resetFocus: Color,
    val danger: Color,
    val heroGlow: Color,
    val isDark: Boolean
)

@Composable
fun authColors(): AuthColors = if (isSystemInDarkTheme()) {
    AuthColors(
        page = AuthPageDark,
        surface = AuthSurfaceDark,
        panel = AuthPanelDark,
        text = AuthTextDark,
        muted = AuthMutedDark,
        border = AuthBorderDark,
        accent = AuthAccentDark,
        accentStrong = AuthAccentStrongDark,
        onAccent = AuthOnAccentDark,
        placeholder = AuthMutedDark,
        marketingBg = AuthMarketingBgDark,
        fieldReset = AuthFieldResetDark,
        resetFocus = AuthFieldResetFocusDark,
        danger = AuthDangerDark,
        heroGlow = Color(0x297C9082),
        isDark = true
    )
} else {
    AuthColors(
        page = AuthPageLight,
        surface = AuthSurfaceLight,
        panel = AuthPanelLight,
        text = AuthTextLight,
        muted = AuthMutedLight,
        border = AuthBorderLight,
        accent = AuthAccentLight,
        accentStrong = AuthAccentStrongLight,
        onAccent = AuthOnAccentLight,
        placeholder = AuthPlaceholderLight,
        marketingBg = AuthMarketingBgLight,
        fieldReset = AuthFieldResetLight,
        resetFocus = AuthSurfaceLight,
        danger = AuthDangerLight,
        heroGlow = Color(0x297C9082),
        isDark = false
    )
}


fun linkStyles(color: Color) = TextLinkStyles(
    style = SpanStyle(
        color = color,
        textDecoration = TextDecoration.Underline,
        fontWeight = FontWeight.Medium
    )
)





@Composable
fun AuthBrandBar(
    onHomeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHaptics.current
    val auth = authColors()
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.ic_auth_logo_box),
                contentDescription = null,
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Лейка",
                color = auth.text,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = "На главную",
            color = auth.accentStrong,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                    haptics?.click()
                    onHomeClick()
                }
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}


@Composable
fun AuthPage(
    cardGap: Dp = 18.dp,
    onHomeClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val auth = authColors()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(auth.page)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            content = {
                AuthBrandBar(onHomeClick = onHomeClick)
                Spacer(Modifier.height(cardGap))
                content()
            }
        )
    }
}


@Composable
fun AuthCard(
    heroTitle: String,
    heroSubtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val auth = authColors()
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 18.dp,
                shape = shape,
                ambientColor = Color(0x1F2D372F),
                spotColor = Color(0x1F2D372F)
            )
            .clip(shape)
            .background(auth.surface)
            .border(1.dp, auth.accent.copy(alpha = 0.12f), shape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(auth.panel)
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(auth.heroGlow, Color.Transparent),
                            center = Offset(size.width / 2f, size.height * 0.22f),
                            radius = size.width * 0.62f
                        )
                    )
                }
                .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.ic_auth_logo_box),
                contentDescription = null,
                modifier = Modifier.size(64.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = heroTitle,
                color = auth.text,
                fontSize = 20.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = heroSubtitle,
                modifier = Modifier.widthIn(max = 340.dp),
                color = auth.muted,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 21.dp, bottom = 23.dp),
            content = content
        )
    }
}





@Composable
fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    leadingIconRes: Int? = null,
    trailing: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    minHeight: Dp = 52.dp,
    cornerRadius: Dp = 12.dp,
    fieldColor: Color? = null,
    focusFieldColor: Color? = null,
    placeholderColor: Color? = null,
    labelSize: TextUnit = 14.sp,
    showBorder: Boolean = true
) {
    val auth = authColors()
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = when {
        isError -> auth.danger
        focused -> auth.accent
        !showBorder -> Color.Transparent
        else -> auth.border
    }
    val background = if (focused) (focusFieldColor ?: auth.surface) else (fieldColor ?: auth.surface)
    val ringColor = if (isError) auth.danger.copy(alpha = 0.12f) else auth.accent.copy(alpha = 0.14f)

    Column(modifier) {
        if (label != null) {
            Text(
                text = label,
                modifier = Modifier.padding(start = 2.dp, bottom = 8.dp),
                color = auth.muted,
                fontSize = labelSize,
                lineHeight = labelSize * 1.45f,
                fontWeight = FontWeight.SemiBold
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .onFocusChanged { focused = it.isFocused },
            enabled = enabled,
            singleLine = singleLine,
            textStyle = TextStyle(
                fontFamily = InterFontFamily,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = auth.text
            ),
            cursorBrush = SolidColor(auth.accent),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minHeight)
                        .drawBehind {
                            if (focused) {
                                val ring = 3.dp.toPx()
                                drawRoundRect(
                                    color = ringColor,
                                    topLeft = Offset(-ring, -ring),
                                    size = Size(size.width + ring * 2, size.height + ring * 2),
                                    cornerRadius = CornerRadius(cornerRadius.toPx() + ring),
                                    style = Stroke(width = ring)
                                )
                            }
                        }
                        .clip(shape)
                        .background(background)
                        .border(if (focused) 1.5.dp else 1.dp, borderColor, shape)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (leadingIconRes != null) {
                        Image(
                            painter = painterResource(leadingIconRes),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                color = placeholderColor ?: auth.placeholder,
                                fontSize = 16.sp,
                                lineHeight = 22.sp,
                                maxLines = if (singleLine) 1 else 3,
                                overflow = TextOverflow.Ellipsis,
                                fontFamily = InterFontFamily
                            )
                        }
                        innerTextField()
                    }
                    trailing?.invoke()
                }
            }
        )
    }
}

@Composable
fun AuthPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    visible: Boolean,
    onToggleVisibility: () -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: (() -> Unit)? = null,
    minHeight: Dp = 52.dp,
    cornerRadius: Dp = 12.dp,
    fieldColor: Color? = null,
    focusFieldColor: Color? = null,
    placeholderColor: Color? = null,
    labelSize: TextUnit = 14.sp
) {
    val haptics = LocalHaptics.current
    val auth = authColors()
    AuthTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = label,
        placeholder = placeholder,
        leadingIconRes = R.drawable.ic_auth_lock,
        isError = isError,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onDone = { onImeAction?.invoke() },
            onNext = { onImeAction?.invoke() }
        ),
        visualTransformation = if (visible) VisualTransformation.None
        else PasswordVisualTransformation(),
        minHeight = minHeight,
        cornerRadius = cornerRadius,
        fieldColor = fieldColor,
        focusFieldColor = focusFieldColor,
        placeholderColor = placeholderColor,
        labelSize = labelSize,
        trailing = {
            Box(
                modifier = Modifier
                    .offset(x = 7.dp)
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = enabled) {
                        haptics?.tick()
                        onToggleVisibility()
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_auth_eye),
                    contentDescription = if (visible) "Скрыть пароль" else "Показать пароль",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    )
}





@Composable
fun AuthPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    cornerRadius: Dp = 12.dp,
    leadingIconRes: Int? = null,
    buttonColor: Color? = null,
    textColor: Color? = null
) {
    val haptics = LocalHaptics.current
    val auth = authColors()
    val active = enabled && !loading
    Button(
        onClick = {
            haptics?.click()
            onClick()
        },
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .alpha(if (active) 1f else 0.65f),
        enabled = active,
        shape = RoundedCornerShape(cornerRadius),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = buttonColor ?: auth.accent,
            contentColor = textColor ?: auth.onAccent,
            disabledContainerColor = buttonColor ?: auth.accent,
            disabledContentColor = textColor ?: auth.onAccent
        )
    ) {
        if (leadingIconRes != null) {
            Icon(
                painter = painterResource(leadingIconRes),
                contentDescription = null,
                tint = textColor ?: auth.onAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = text,
            textAlign = TextAlign.Center,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun AuthPasskeyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val haptics = LocalHaptics.current
    val auth = authColors()
    OutlinedButton(
        onClick = {
            haptics?.click()
            onClick()
        },
        modifier = modifier.fillMaxWidth().heightIn(min = 50.dp),
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, auth.border),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = auth.surface,
            contentColor = auth.text,
            disabledContainerColor = auth.surface,
            disabledContentColor = auth.text
        )
    ) {
        Image(
            painter = painterResource(R.drawable.ic_auth_fingerprint),
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            textAlign = TextAlign.Center,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun AuthOrDivider(modifier: Modifier = Modifier) {
    val auth = authColors()
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), thickness = 1.dp, color = auth.border)
        Text(
            text = "или",
            color = auth.muted,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
        HorizontalDivider(modifier = Modifier.weight(1f), thickness = 1.dp, color = auth.border)
    }
}

@Composable
fun AuthFormError(
    text: String?,
    modifier: Modifier = Modifier
) {
    if (text == null) return
    val auth = authColors()
    Text(
        text = text,
        modifier = modifier.fillMaxWidth(),
        color = auth.danger,
        fontSize = 14.sp,
        lineHeight = 21.sp
    )
}

@Composable
fun AuthFormErrorBanner(
    text: String?,
    modifier: Modifier = Modifier
) {
    if (text == null) return
    val auth = authColors()
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(auth.danger.copy(alpha = 0.07f))
            .border(1.dp, auth.danger.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        color = auth.danger,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthSwitchPrompt(
    prefix: String,
    action: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val haptics = LocalHaptics.current
    val auth = authColors()
    FlowRow(
        modifier = modifier.fillMaxWidth().padding(top = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = prefix,
            color = auth.muted,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
        Text(
            text = action,
            textAlign = TextAlign.Center,
            color = auth.accentStrong,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = enabled) {
                    haptics?.click()
                    onClick()
                }
                .padding(4.dp)
        )
    }
}


@Composable
fun AuthCheckbox(
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    enabled: Boolean = true,
    isError: Boolean = false
) {
    val haptics = LocalHaptics.current
    val auth = authColors()
    val shape = RoundedCornerShape(4.dp)
    val borderColor = when {
        isError -> auth.danger
        checked -> auth.accent
        else -> auth.muted.copy(alpha = 0.8f)
    }
    Box(
        modifier = modifier
            .size(18.dp)
            .clip(shape)
            .background(if (checked) auth.accent else Color.Transparent)
            .border(if (isError) 2.dp else 1.5.dp, borderColor, shape)
            .then(
                if (onCheckedChange == null) Modifier
                else Modifier.toggleable(checked, enabled, Role.Checkbox) {
                    haptics?.tick()
                    onCheckedChange(it)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Image(
                painter = painterResource(R.drawable.ic_auth_check),
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}


@Composable
fun AuthConsentRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false
) {
    val haptics = LocalHaptics.current
    val auth = authColors()
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        AuthCheckbox(
            checked = checked,
            isError = isError,
            modifier = Modifier.padding(top = 1.dp)
                .semantics { contentDescription = text.text }
                .toggleable(checked, enabled, Role.Checkbox) {
                    haptics?.tick()
                    onCheckedChange(it)
                }
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            color = auth.muted,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            fontFamily = InterFontFamily
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PasswordStrengthMeter(
    password: String,
    modifier: Modifier = Modifier
) {
    val auth = authColors()
    val levels = listOf(
        "Очень слабый" to StrengthVeryWeak,
        "Слабый" to StrengthWeak,
        "Средний" to StrengthMedium,
        "Надёжный" to StrengthStrong
    )
    val level = if (password.isEmpty()) null else AuthValidation.passwordStrength(password)
    val current = level?.let { levels[it] }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(4) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (current != null && index <= level) current.second
                            else auth.border
                        )
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = current?.first ?: "Надёжность пароля",
                color = current?.second ?: auth.muted,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "8+ символов, буквы и цифры",
                color = auth.muted,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}


@Composable
fun MarketingConsentCard(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val haptics = LocalHaptics.current
    val auth = authColors()
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(auth.marketingBg)
            .border(1.dp, auth.border, shape)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Image(
                painter = painterResource(R.drawable.ic_auth_sparkles),
                contentDescription = null,
                modifier = Modifier.padding(top = 1.dp).size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "Итоги недели и советы по уходу",
                    color = auth.text,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Раз в неделю пришлём, что полито и что пропущено, и один совет по вашим растениям. Без спама — отписка в один клик.",
                    color = auth.muted,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .toggleable(checked, enabled, Role.Checkbox) {
                    haptics?.tick()
                    onCheckedChange(it)
                }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AuthCheckbox(checked = checked)
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Да, присылайте итоги недели и советы",
                modifier = Modifier.weight(1f),
                color = auth.text,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = buildAnnotatedString {
                append("Необязательно: зарегистрироваться можно и без этого согласия. Отписаться можно в любом письме — подробнее в ")
                withLink(
                    LinkAnnotation.Clickable(
                        tag = "marketing-policy",
                        styles = linkStyles(auth.accentStrong)
                    ) {
                        haptics?.click()
                        onOpenPrivacy()
                    }
                ) {
                    append("Политике")
                }
                append(".")
            },
            color = auth.muted,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            fontFamily = InterFontFamily
        )
    }
}

@Composable
fun SecurityNotice(modifier: Modifier = Modifier) {
    val auth = authColors()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.ic_auth_shield_check),
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = "Данные передаются по защищённому каналу",
            color = auth.muted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center
        )
    }
}





@Composable
fun ResetPage(
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val haptics = LocalHaptics.current
    val auth = authColors()
    val glow = if (auth.isDark) Color(0x1A7FD1A0) else Color(0x297C9082)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(auth.page)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(glow, Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.06f),
                        radius = size.maxDimension * 0.42f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(glow, Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.94f),
                        radius = size.maxDimension * 0.46f
                    )
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        val shape = RoundedCornerShape(22.dp)
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 24.dp,
                    shape = shape,
                    ambientColor = Color(0x262D372F),
                    spotColor = Color(0x262D372F)
                )
                .clip(shape)
                .background(auth.surface)
                .border(1.dp, auth.border, shape)
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(glow, Color.Transparent),
                            center = Offset(size.width / 2f, size.height * 0.25f),
                            radius = size.width * 0.62f
                        )
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 19.dp, end = 19.dp, top = 22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(auth.surface)
                        .border(1.dp, auth.border, RoundedCornerShape(12.dp))
                        .clickable {
                            haptics?.click()
                            onBack()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_auth_back),
                        contentDescription = "Вернуться на главную",
                        tint = auth.text,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Восстановление пароля",
                    modifier = Modifier.weight(1f),
                    color = auth.muted,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.15.sp
                )
            }
            content()
        }
    }
}

enum class ResetTone { Success, Warning, Danger }


@Composable
fun ResetHero(
    badge: Boolean,
    title: String,
    description: String,
    iconRes: Int? = null,
    tone: ResetTone = ResetTone.Success
) {
    val auth = authColors()
    val toneBackground = when (tone) {
        ResetTone.Success -> if (auth.isDark) Color(0x297FD1A0) else ResetSuccessSoft
        ResetTone.Warning -> if (auth.isDark) Color(0x29F0C07A) else ResetWarningSoft
        ResetTone.Danger -> if (auth.isDark) Color(0x29FF786E) else ResetDangerSoft
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 19.dp, end = 19.dp, top = 18.dp, bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (badge) {
            Image(
                painter = painterResource(R.drawable.ic_auth_badge),
                contentDescription = null,
                modifier = Modifier.padding(bottom = 16.dp).size(96.dp)
            )
        } else if (iconRes != null) {
            Box(
                modifier = Modifier
                    .padding(bottom = 16.dp)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(toneBackground),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth(),
            color = auth.text,
            fontSize = 20.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = description,
            modifier = Modifier.widthIn(max = 340.dp),
            color = auth.muted,
            fontSize = 14.sp,
            lineHeight = 24.sp,
            textAlign = TextAlign.Center
        )
    }
}


@Composable
fun ResetBody(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 19.dp, end = 19.dp, bottom = 20.dp),
        content = content
    )
}


@Composable
fun AuthPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    enabled: Boolean = true
) {
    val haptics = LocalHaptics.current
    val auth = authColors()
    val shape = RoundedCornerShape(999.dp)
    if (filled) {
        Button(
            onClick = {
                haptics?.click()
                onClick()
            },
            modifier = modifier.heightIn(min = 46.dp).alpha(if (enabled) 1f else 0.6f),
            enabled = enabled,
            shape = shape,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = auth.accent,
                contentColor = auth.onAccent,
                disabledContainerColor = auth.accent,
                disabledContentColor = auth.onAccent
            )
        ) {
            Text(
                text = text,
                textAlign = TextAlign.Center,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    } else {
        OutlinedButton(
            onClick = {
                haptics?.click()
                onClick()
            },
            modifier = modifier.heightIn(min = 46.dp).alpha(if (enabled) 1f else 0.6f),
            enabled = enabled,
            shape = shape,
            border = BorderStroke(1.dp, auth.border),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.Transparent,
                contentColor = auth.accent,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = auth.accent
            )
        ) {
            Text(
                text = text,
                textAlign = TextAlign.Center,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}


@Composable
fun ShowPasswordToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHaptics.current
    val auth = authColors()
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(auth.fieldReset)
            .border(1.dp, auth.border, shape)
            .clickable(role = Role.Switch) {
                haptics?.tick()
                onCheckedChange(!checked)
            }
            .padding(start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(20.dp)
                .clip(shape)
                .background(if (checked) auth.accent else auth.border)
        ) {
            Box(
                modifier = Modifier
                    .padding(start = if (checked) 19.dp else 3.dp, top = 3.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = "Показать пароль",
            color = auth.muted,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun ResetSpinner(modifier: Modifier = Modifier) {
    val auth = authColors()
    Box(modifier = modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp), contentAlignment = Alignment.Center) {
        androidx.compose.material3.CircularProgressIndicator(
            modifier = Modifier.size(44.dp),
            color = auth.accent,
            trackColor = auth.border,
            strokeWidth = 3.dp
        )
    }
}


@Composable
fun AuthTimerText(
    text: String,
    modifier: Modifier = Modifier
) {
    val auth = authColors()
    Text(
        text = text,
        modifier = modifier,
        color = auth.muted,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium
    )
}
