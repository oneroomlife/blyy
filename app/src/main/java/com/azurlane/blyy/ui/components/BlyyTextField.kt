package com.azurlane.blyy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActionScope
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Error
import com.azurlane.blyy.ui.miuix.BlyyIcon as Icon
import com.azurlane.blyy.ui.miuix.BlyyIconButton as IconButton
import androidx.compose.material3.MaterialTheme
import com.azurlane.blyy.ui.miuix.BlyyText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.azurlane.blyy.ui.theme.AppColors
import com.azurlane.blyy.ui.theme.AppSpacing
import com.azurlane.blyy.ui.theme.AppTypography
import com.azurlane.blyy.ui.theme.BlyyShapes
import com.azurlane.blyy.ui.theme.LocalIsDark
import com.azurlane.blyy.ui.theme.LocalUiStyle
import com.azurlane.blyy.ui.theme.isCommandCenter
import com.azurlane.blyy.ui.miuix.BlyyOutlinedTextField
import com.azurlane.blyy.ui.miuix.isMiuixUi
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 统一输入框组件 — 支持指挥中心/经典双风格。
 *
 * 指挥中心风格：切角容器 + 渐变描边 + 聚焦高亮
 * 经典风格：圆角容器 + 简洁边框
 *
 * 设计规范：
 * - 触摸高度 ≥ [AppSpacing.Height.Input]（56dp）
 * - 使用 [AppTypography.BodyLarge] 文字样式
 * - 支持 leadingIcon / trailingIcon / error 状态
 */
@Composable
fun BlyyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    onTrailingIconClick: (() -> Unit)? = null,
    isError: Boolean = false,
    errorMessage: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    if (isMiuixUi()) {
        val c = MiuixTheme.colorScheme
        // Miuix 0.9.5 起 TextField(value, onValueChange) 已弃用，统一迁移到 TextFieldState。
        // 对外仍保持 String 受控 API：外部值变化时同步进 state，用户输入经 snapshotFlow 回传。
        val state = rememberTextFieldState(initialText = value)
        val currentOnValueChange by rememberUpdatedState(onValueChange)
        val currentValue by rememberUpdatedState(value)
        LaunchedEffect(value) {
            if (state.text.toString() != value) {
                state.edit { replace(0, length, value) }
            }
        }
        LaunchedEffect(state) {
            snapshotFlow { state.text.toString() }.collect { text ->
                if (text != currentValue) currentOnValueChange(text)
            }
        }
        Column(modifier = modifier) {
            MiuixTextField(
                state = state,
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                label = label ?: placeholder.orEmpty(),
                useLabelAsPlaceholder = label == null,
                colors = top.yukonga.miuix.kmp.basic.TextFieldDefaults.textFieldColors(
                    // 次级表面用 secondaryVariant；占位/浮动标签用 onSurfaceVariantSummary，
                    // 避免默认 onSecondaryContainer（#A9A9A9 on #F0F0F0）在按钮旁显得灰蒙蒙。
                    backgroundColor = if (enabled) c.secondaryVariant else c.disabledSecondaryVariant,
                    labelColor = when {
                        isError -> c.error
                        !enabled -> c.disabledOnSecondaryVariant
                        else -> c.onSurfaceVariantSummary
                    },
                    borderColor = if (isError) c.error else c.primary
                ),
                lineLimits = if (singleLine) {
                    androidx.compose.foundation.text.input.TextFieldLineLimits.SingleLine
                } else {
                    androidx.compose.foundation.text.input.TextFieldLineLimits.Default
                },
                textStyle = MiuixTheme.textStyles.body1,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = { performDefault ->
                    val scope = object : KeyboardActionScope {
                        override fun defaultKeyboardAction(imeAction: ImeAction) = performDefault()
                    }
                    val handler = when (keyboardOptions.imeAction) {
                        ImeAction.Done -> keyboardActions.onDone
                        ImeAction.Go -> keyboardActions.onGo
                        ImeAction.Next -> keyboardActions.onNext
                        ImeAction.Previous -> keyboardActions.onPrevious
                        ImeAction.Search -> keyboardActions.onSearch
                        ImeAction.Send -> keyboardActions.onSend
                        else -> null
                    }
                    if (handler != null) handler.invoke(scope) else performDefault()
                },
                leadingIcon = leadingIcon?.let { icon ->
                    { MiuixIcon(icon, null, Modifier.size(20.dp), tint = c.onSurfaceVariantSummary) }
                },
                trailingIcon = trailingIcon?.let { icon ->
                    {
                        if (onTrailingIconClick != null) {
                            MiuixIconButton(
                                onClick = onTrailingIconClick,
                                minWidth = 48.dp,
                                minHeight = 48.dp
                            ) {
                                MiuixIcon(icon, null, Modifier.size(20.dp), tint = if (isError) c.error else c.onSurfaceVariantSummary)
                            }
                        } else {
                            MiuixIcon(icon, null, Modifier.size(20.dp), tint = if (isError) c.error else c.onSurfaceVariantSummary)
                        }
                    }
                }
            )
            errorMessage?.takeIf { isError }?.let {
                Text(
                    text = it,
                    style = AppTypography.BodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 6.dp, start = 12.dp)
                )
            }
        }
        return
    }
    val isCommandCenter = LocalUiStyle.current.isCommandCenter()
    val isDark = LocalIsDark.current
    var isFocused by remember { mutableStateOf(false) }

    val borderColor = when {
        isError -> MaterialTheme.colorScheme.error
        isFocused -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    }

    val containerColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.4f)
    }

    Column(modifier = modifier) {
        label?.let {
            Text(
                text = it,
                style = AppTypography.LabelLarge,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = AppSpacing.Xs)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(AppSpacing.Height.Input)
                .clip(if (isCommandCenter) BlyyShapes.PanelSmall else BlyyShapes.Button)
                .background(containerColor)
                .border(
                    width = AppSpacing.Border.Thin,
                    brush = if (isCommandCenter && (isFocused || isError)) {
                        Brush.linearGradient(
                            colors = listOf(
                                borderColor.copy(alpha = 0.8f),
                                borderColor.copy(alpha = 0.3f)
                            )
                        )
                    } else {
                        SolidColor(borderColor)
                    },
                    shape = if (isCommandCenter) BlyyShapes.PanelSmall else BlyyShapes.Button
                )
                .padding(horizontal = AppSpacing.Padding.InputHorizontal),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                leadingIcon?.let {
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(AppSpacing.Icon.Md)
                    )
                    Spacer(Modifier.width(AppSpacing.Sm))
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty() && placeholder != null) {
                        Text(
                            text = placeholder,
                            style = AppTypography.BodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = enabled,
                        singleLine = singleLine,
                        textStyle = AppTypography.BodyLarge.copy(
                            color = if (enabled) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        ),
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        visualTransformation = visualTransformation,
                        cursorBrush = SolidColor(
                            if (isError) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                    )
                }

                if (trailingIcon != null) {
                    Spacer(Modifier.width(AppSpacing.Sm))
                    if (onTrailingIconClick != null) {
                        IconButton(
                            onClick = onTrailingIconClick,
                            modifier = Modifier.size(AppSpacing.Icon.Xxl)
                        ) {
                            Icon(
                                imageVector = trailingIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(AppSpacing.Icon.Md)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = trailingIcon,
                            contentDescription = null,
                            tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(AppSpacing.Icon.Md)
                        )
                    }
                } else if (isError) {
                    Spacer(Modifier.width(AppSpacing.Sm))
                    Icon(
                        imageVector = Icons.Rounded.Error,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(AppSpacing.Icon.Md)
                    )
                }
            }
        }

        errorMessage?.takeIf { isError }?.let {
            Text(
                text = it,
                style = AppTypography.BodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = AppSpacing.Xs, start = AppSpacing.Sm)
            )
        }
    }
}

/**
 * 带清除按钮的输入框便利封装。
 */
@Composable
fun BlyySearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "搜索...",
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true
) {
    BlyyTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = if (value.isNotEmpty()) Icons.Rounded.Clear else null,
        onTrailingIconClick = if (value.isNotEmpty()) ({ onValueChange("") }) else null,
        enabled = enabled
    )
}

/**
 * 优化光标体验的 OutlinedTextField 封装
 *
 * 核心原理：维护本地 [TextFieldValue] 状态，用户输入时立即更新本地状态（光标不等待 StateFlow 往返），
 * 仅在外部值与本地值不一致时（如程序化清空、切换会话）才同步外部值。
 *
 * 解决问题：直接绑定 StateFlow String 值时，用户每次输入都要经 ViewModel 状态往返，
 * 导致光标位置丢失/跳变。
 *
 * 光标跳末尾修复（LaunchedEffect 异步同步方案）：
 * 原同步检查 `if (value != lastExternalValue)` 在 composable body 中执行，存在竞态：
 * 用户输入时 onValueChange 立即更新 lastExternalValue 为新文本，但 currentSession 派生自
 * combine(_sessions, _currentSessionId).stateIn(Eagerly)，combine 在协程中运行，
 * _sessions.value 更新后 currentSession.value 尚未同步更新。
 * 此时若因 localValue 变化触发重组，value 参数仍是旧值，
 * 同步检查会误判为"外部值变化"并用旧值覆盖 localValue，光标被重置到末尾。
 *
 * 现使用 [LaunchedEffect] (value) 异步处理外部值同步：
 * 1. 在重组完成后才执行，避开中间重组的竞态窗口
 * 2. value 快速变化（旧→新）时前一个 LaunchedEffect 被取消，只执行最后一个
 * 3. 用户输入后 value 经 ViewModel 往返回到新值，此时 lastExternalValue 已是新值，不触发同步
 */
@Composable
fun StableOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions = androidx.compose.foundation.text.KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    textStyle: androidx.compose.ui.text.TextStyle = androidx.compose.material3.LocalTextStyle.current,
    colors: androidx.compose.material3.TextFieldColors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(),
    shape: androidx.compose.ui.graphics.Shape = androidx.compose.material3.OutlinedTextFieldDefaults.shape
) {
    // 本地 TextFieldValue 状态：用户输入时立即更新，不等待外部 StateFlow 往返
    var localValue by remember { mutableStateOf(TextFieldValue(value)) }
    // 记录上一次的外部值：用于判断外部值是否真正变化（而非用户输入导致的 recompose）
    var lastExternalValue by remember { mutableStateOf(value) }

    // 异步同步外部值变化：仅在 value 真正变化且与本地不一致时才同步
    // 使用 LaunchedEffect(value) 而非同步检查，避免中间重组竞态导致光标跳末尾
    LaunchedEffect(value) {
        if (value != lastExternalValue && localValue.text != value) {
            localValue = TextFieldValue(
                text = value,
                selection = androidx.compose.ui.text.TextRange(value.length)
            )
            lastExternalValue = value
        }
    }

    if (isMiuixUi()) {
        BlyyOutlinedTextField(
            value = localValue.text,
            onValueChange = { newText ->
                val tfv = TextFieldValue(newText, androidx.compose.ui.text.TextRange(newText.length))
                localValue = tfv
                lastExternalValue = newText
                if (newText != value) onValueChange(newText)
            },
            modifier = modifier,
            enabled = enabled,
            readOnly = readOnly,
            label = label,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            supportingText = supportingText,
            isError = isError,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            maxLines = maxLines,
            minLines = minLines,
            textStyle = textStyle
        )
    } else {
        androidx.compose.material3.OutlinedTextField(
            value = localValue,
            onValueChange = { tfv ->
                localValue = tfv
                lastExternalValue = tfv.text  // 同步标记，避免 StateFlow 回流时重复同步
                if (tfv.text != value) {
                    onValueChange(tfv.text)
                }
            },
            modifier = modifier,
            enabled = enabled,
            readOnly = readOnly,
            label = label,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            supportingText = supportingText,
            isError = isError,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            maxLines = maxLines,
            minLines = minLines,
            textStyle = textStyle,
            colors = colors,
            shape = shape
        )
    }
}
