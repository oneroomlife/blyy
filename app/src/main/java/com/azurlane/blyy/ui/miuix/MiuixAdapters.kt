package com.azurlane.blyy.ui.miuix

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActionScope
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip as M3AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button as M3Button
import androidx.compose.material3.ButtonDefaults as M3ButtonDefaults
import androidx.compose.material3.Card as M3Card
import androidx.compose.material3.CardColors as M3CardColors
import androidx.compose.material3.CardDefaults as M3CardDefaults
import androidx.compose.material3.CardElevation as M3CardElevation
import androidx.compose.material3.Checkbox as M3Checkbox
import androidx.compose.material3.CheckboxColors as M3CheckboxColors
import androidx.compose.material3.CheckboxDefaults as M3CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator as M3CircularProgressIndicator
import androidx.compose.material3.DropdownMenu as M3DropdownMenu
import androidx.compose.material3.DropdownMenuItem as M3DropdownMenuItem
import androidx.compose.material3.FilledTonalButton as M3FilledTonalButton
import androidx.compose.material3.FilterChip as M3FilterChip
import androidx.compose.material3.FilterChipDefaults as M3FilterChipDefaults
import androidx.compose.material3.SelectableChipElevation as M3SelectableChipElevation
import androidx.compose.material3.HorizontalDivider as M3HorizontalDivider
import androidx.compose.material3.DividerDefaults as M3DividerDefaults
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.IconButton as M3IconButton
import androidx.compose.material3.IconButtonColors as M3IconButtonColors
import androidx.compose.material3.IconButtonDefaults as M3IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator as M3LinearProgressIndicator
import androidx.compose.material3.LocalContentColor as M3LocalContentColor
import androidx.compose.material3.LocalTextStyle as M3LocalTextStyle
import androidx.compose.material3.MaterialTheme as M3MaterialTheme
import androidx.compose.material3.MenuDefaults as M3MenuDefaults
import androidx.compose.material3.ModalBottomSheet as M3ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetDefaults as M3ModalBottomSheetDefaults
import androidx.compose.material3.OutlinedButton as M3OutlinedButton
import androidx.compose.material3.OutlinedTextField as M3OutlinedTextField
import androidx.compose.material3.TextFieldColors as M3TextFieldColors
import androidx.compose.material3.OutlinedTextFieldDefaults as M3OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState as M3SheetState
import androidx.compose.material3.Slider as M3Slider
import androidx.compose.material3.SliderColors as M3SliderColors
import androidx.compose.material3.SliderDefaults as M3SliderDefaults
import androidx.compose.material3.Snackbar as M3Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost as M3SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold as M3Scaffold
import androidx.compose.material3.Surface as M3Surface
import androidx.compose.material3.Switch as M3Switch
import androidx.compose.material3.SwitchColors as M3SwitchColors
import androidx.compose.material3.SwitchDefaults as M3SwitchDefaults
import androidx.compose.material3.Text as M3Text
import androidx.compose.material3.TextButton as M3TextButton
import androidx.compose.material3.MenuItemColors as M3MenuItemColors
import androidx.compose.material3.SelectableChipColors as M3SelectableChipColors
import androidx.compose.material3.ChipColors as M3ChipColors
import androidx.compose.material3.ChipElevation as M3ChipElevation
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import com.azurlane.blyy.ui.theme.LocalUiStyle
import com.azurlane.blyy.ui.theme.UiStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.text.input.ImeAction
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox as MiuixCheckbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator as MiuixCircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.IconButtonDefaults as MiuixIconButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider as MiuixHorizontalDivider
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator as MiuixLinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults as MiuixProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Slider as MiuixSlider
import top.yukonga.miuix.kmp.basic.Scaffold as MiuixScaffold
import top.yukonga.miuix.kmp.basic.Surface as MiuixSurface
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.theme.LocalContentColor as MiuixLocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/**
 * Miuix 0.9.0 适配层。
 *
 * 旧两套主题继续走 Material3 原实现；只有 LocalUiStyle == MIUIX 时才渲染 Miuix 组件。
 * 通过 import alias 把全项目现有 Material3 调用接到这里，避免复制任何页面业务逻辑。
 */

@Composable
internal fun isMiuixUi(): Boolean = LocalUiStyle.current == UiStyle.MIUIX

/**
 * 页面骨架适配器：M3 Scaffold 的布局/Insets 语义不变，仅 Miuix 分支把容器和 inset owner
 * 切到官方 Miuix Scaffold，避免语音页等页面在 Miuix 下继续渲染 Material 外壳。
 */
@Composable
fun BlyyScaffold(
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    contentWindowInsets: WindowInsets = WindowInsets(0, 0, 0, 0),
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    if (!isMiuixUi()) {
        M3Scaffold(
            modifier = modifier,
            containerColor = if (containerColor == Color.Unspecified) M3MaterialTheme.colorScheme.background else containerColor,
            contentWindowInsets = contentWindowInsets,
            topBar = topBar,
            bottomBar = bottomBar,
            snackbarHost = snackbarHost,
            content = content
        )
    } else {
        MiuixScaffold(
            modifier = modifier,
            containerColor = if (containerColor == Color.Unspecified) MiuixTheme.colorScheme.surface else miuixTone(containerColor),
            contentWindowInsets = contentWindowInsets,
            topBar = topBar,
            bottomBar = bottomBar,
            snackbarHost = snackbarHost,
            content = content
        )
    }
}

/** 将旧 MaterialTheme 调色板角色映射到 Miuix 颜色角色（保留原 alpha）。 */
@Composable
internal fun miuixTone(color: Color): Color {
    if (color == Color.Unspecified || color == Color.Transparent) return color
    val m = M3MaterialTheme.colorScheme
    val c = MiuixTheme.colorScheme
    val opaque = color.copy(alpha = 1f)
    val mapped = when (opaque) {
        m.primary, m.inversePrimary -> c.primary
        m.onPrimary -> c.onPrimary
        m.primaryContainer -> c.primaryContainer
        m.onPrimaryContainer -> c.onPrimaryContainer
        m.secondary -> c.secondary
        m.onSecondary -> c.onSecondary
        m.secondaryContainer -> c.secondaryContainer
        m.onSecondaryContainer -> c.onSecondaryContainer
        m.tertiary -> c.onTertiaryContainer
        m.onTertiary -> c.onTertiaryContainer
        m.tertiaryContainer -> c.tertiaryContainer
        m.onTertiaryContainer -> c.onTertiaryContainer
        m.background -> c.background
        m.onBackground -> c.onBackground
        m.surface -> c.surface
        m.onSurface -> c.onSurface
        m.surfaceVariant -> c.surfaceContainer
        m.onSurfaceVariant -> c.onSurfaceVariantSummary
        m.surfaceContainerLowest -> c.surface
        m.surfaceContainerLow -> c.surfaceContainer
        m.surfaceContainer -> c.surfaceContainer
        m.surfaceContainerHigh -> c.surfaceContainerHigh
        m.surfaceContainerHighest -> c.surfaceContainerHighest
        m.outline -> c.outline
        m.outlineVariant -> c.dividerLine
        m.error -> c.error
        m.onError -> c.onError
        m.errorContainer -> c.errorContainer
        m.onErrorContainer -> c.onErrorContainer
        m.inverseSurface -> c.surfaceContainerHighest
        m.inverseOnSurface -> c.onSurfaceContainerHighest
        m.scrim -> c.windowDimming
        else -> null
    }
    return (mapped ?: color).copy(alpha = color.alpha)
}

@Composable
private fun miuixBorder(border: BorderStroke?): BorderStroke? {
    border ?: return null
    val brush = border.brush
    return if (brush is SolidColor) BorderStroke(border.width, miuixTone(brush.value)) else border
}

/** 旧字号 → Miuix 文本层级；行高/字距采用 Miuix 规范，颜色由调用方映射。 */
@Composable
private fun miuixTextStyle(style: TextStyle, sizeOverride: TextUnit, weightOverride: FontWeight?): TextStyle {
    val ts = MiuixTheme.textStyles
    val rawSize = (if (sizeOverride != TextUnit.Unspecified) sizeOverride else style.fontSize).value
    val base = when {
        rawSize >= 32f -> ts.title1
        rawSize >= 24f -> ts.title2
        rawSize >= 20f -> ts.title3
        rawSize >= 18f -> ts.title4
        rawSize >= 16f -> ts.body1
        rawSize >= 14f -> ts.body2
        rawSize >= 12f -> ts.footnote1
        else -> ts.footnote2
    }
    val weight = weightOverride ?: style.fontWeight
    val mappedWeight = when {
        weight == null -> base.fontWeight
        weight >= FontWeight.Bold -> FontWeight.SemiBold
        weight >= FontWeight.Medium -> FontWeight.Medium
        else -> base.fontWeight
    }
    return base.copy(
        color = Color.Unspecified,
        fontWeight = mappedWeight,
        fontStyle = style.fontStyle ?: FontStyle.Normal,
        fontFamily = FontFamily.Default,
        textDecoration = style.textDecoration ?: TextDecoration.None
    )
}

// ───────────────────────── Text / Icon / IconButton ─────────────────────────

@Composable
fun BlyyText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    autoSize: androidx.compose.foundation.text.TextAutoSize? = null,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((androidx.compose.ui.text.TextLayoutResult) -> Unit)? = null,
    style: TextStyle = M3LocalTextStyle.current
) {
    if (!isMiuixUi()) {
        M3Text(
            text = text, modifier = modifier, color = color, autoSize = autoSize,
            fontSize = fontSize, fontStyle = fontStyle, fontWeight = fontWeight,
            fontFamily = fontFamily, letterSpacing = letterSpacing, textDecoration = textDecoration,
            textAlign = textAlign, lineHeight = lineHeight, overflow = overflow, softWrap = softWrap,
            maxLines = maxLines, minLines = minLines, onTextLayout = onTextLayout, style = style
        )
        return
    }
    val effectiveColor = when {
        color != Color.Unspecified -> miuixTone(color)
        style.color != Color.Unspecified -> miuixTone(style.color)
        else -> MiuixLocalContentColor.current
    }
    val mappedStyle = miuixTextStyle(style, fontSize, fontWeight).copy(
        textAlign = textAlign ?: style.textAlign,
        letterSpacing = if (letterSpacing != TextUnit.Unspecified) letterSpacing else MiuixTheme.textStyles.main.letterSpacing,
        lineHeight = if (lineHeight != TextUnit.Unspecified) lineHeight else TextUnit.Unspecified
    )
    MiuixText(
        text = text, modifier = modifier, color = effectiveColor,
        fontStyle = fontStyle, fontWeight = fontWeight?.let {
            if (it >= FontWeight.Bold) FontWeight.SemiBold else it
        },
        fontFamily = FontFamily.Default,
        letterSpacing = if (letterSpacing != TextUnit.Unspecified) letterSpacing else TextUnit.Unspecified,
        textDecoration = textDecoration, textAlign = textAlign,
        lineHeight = if (lineHeight != TextUnit.Unspecified) lineHeight else TextUnit.Unspecified,
        overflow = overflow, softWrap = softWrap, maxLines = maxLines, minLines = minLines,
        onTextLayout = onTextLayout, style = mappedStyle
    )
}

@Composable
fun BlyyText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    inlineContent: Map<String, androidx.compose.foundation.text.InlineTextContent> = mapOf(),
    onTextLayout: (androidx.compose.ui.text.TextLayoutResult) -> Unit = {},
    style: TextStyle = M3LocalTextStyle.current
) {
    if (!isMiuixUi()) {
        M3Text(
            text = text, modifier = modifier, color = color, fontSize = fontSize,
            fontStyle = fontStyle, fontWeight = fontWeight, fontFamily = fontFamily,
            letterSpacing = letterSpacing, textDecoration = textDecoration, textAlign = textAlign,
            lineHeight = lineHeight, overflow = overflow, softWrap = softWrap, maxLines = maxLines,
            minLines = minLines, inlineContent = inlineContent, onTextLayout = onTextLayout, style = style
        )
        return
    }
    val effectiveColor = when {
        color != Color.Unspecified -> miuixTone(color)
        style.color != Color.Unspecified -> miuixTone(style.color)
        else -> MiuixLocalContentColor.current
    }
    MiuixText(
        text = text, modifier = modifier, color = effectiveColor,
        style = miuixTextStyle(style, fontSize, fontWeight).copy(textAlign = textAlign ?: style.textAlign),
        fontStyle = fontStyle, fontWeight = fontWeight, fontFamily = FontFamily.Default,
        textDecoration = textDecoration, textAlign = textAlign, overflow = overflow,
        softWrap = softWrap, maxLines = maxLines, minLines = minLines,
        inlineContent = inlineContent, onTextLayout = onTextLayout
    )
}

@Composable
fun BlyyIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified
) {
    if (!isMiuixUi()) {
        M3Icon(imageVector, contentDescription, modifier, tint)
    } else {
        // 旧主题继续使用业务层的 Material/自定义图标；Miuix 渲染边界统一换算成官方 Symbol。
        MiuixIcon(
            imageVector = miuixSymbolFor(imageVector),
            contentDescription = contentDescription,
            modifier = modifier,
            tint = if (tint == Color.Unspecified) MiuixLocalContentColor.current else miuixTone(tint)
        )
    }
}

@Composable
fun BlyyIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: M3IconButtonColors? = null,
    content: @Composable BoxScope.() -> Unit
) {
    if (!isMiuixUi()) {
        M3IconButton(
            onClick = onClick, modifier = modifier, enabled = enabled,
            colors = colors ?: M3IconButtonDefaults.iconButtonColors(),
            content = { Box(contentAlignment = Alignment.Center) { content() } }
        )
    } else {
        // 触控目标补足 48dp；外层 sizeIn 放在调用方 modifier 之前，保证小图标布局不被撑大、点击区仍达标
        val touchModifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).then(modifier)
        MiuixIconButton(
            onClick = onClick,
            modifier = touchModifier,
            enabled = enabled,
            cornerRadius = MiuixIconButtonDefaults.CornerRadius,
            minWidth = 48.dp,
            minHeight = 48.dp,
        ) { Box(contentAlignment = Alignment.Center) { content() } }
    }
}

// ───────────────────────── Surface / Card ─────────────────────────

@Composable
fun BlyySurface(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    color: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    if (!isMiuixUi()) {
        val mColor = if (color == Color.Unspecified) M3MaterialTheme.colorScheme.surface else color
        val mContent = if (contentColor == Color.Unspecified) M3MaterialTheme.colorScheme.contentColorFor(mColor) else contentColor
        if (onClick != null) {
            M3Surface(
                onClick = onClick, modifier = modifier, enabled = enabled, shape = shape,
                color = mColor, contentColor = mContent, tonalElevation = tonalElevation,
                shadowElevation = shadowElevation, border = border, content = content
            )
        } else {
            M3Surface(
                modifier = modifier, shape = shape, color = mColor, contentColor = mContent,
                tonalElevation = tonalElevation, shadowElevation = shadowElevation,
                border = border, content = content
            )
        }
        return
    }
    val c = MiuixTheme.colorScheme
    val mColor = if (color == Color.Unspecified) c.surface else miuixTone(color)
    val mContent = if (contentColor == Color.Unspecified) c.onSurface else miuixTone(contentColor)
    if (onClick != null) {
        MiuixSurface(
            onClick = onClick, modifier = modifier, enabled = enabled, shape = shape,
            color = mColor, contentColor = mContent, border = miuixBorder(border),
            shadowElevation = shadowElevation, content = content
        )
    } else {
        MiuixSurface(
            modifier = modifier, shape = shape, color = mColor, contentColor = mContent,
            border = miuixBorder(border), shadowElevation = shadowElevation, content = content
        )
    }
}

@Composable
fun BlyyCard(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    colors: M3CardColors? = null,
    elevation: M3CardElevation? = null,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!isMiuixUi()) {
        val s = shape ?: M3CardDefaults.shape
        val c = colors ?: M3CardDefaults.cardColors()
        val e = elevation ?: M3CardDefaults.cardElevation()
        if (onClick != null) {
            M3Card(
                onClick = onClick, modifier = modifier, enabled = enabled, shape = s,
                colors = c, elevation = e, border = border, content = content
            )
        } else {
            M3Card(
                modifier = modifier, shape = s, colors = c, elevation = e,
                border = border, content = content
            )
        }
    } else {
        val cardColors = MiuixCardDefaults.defaultColors()
        MiuixCard(
            modifier = modifier, cornerRadius = 16.dp, insideMargin = PaddingValues(0.dp),
            colors = cardColors,
            pressFeedbackType = if (onClick != null && enabled) PressFeedbackType.Sink else PressFeedbackType.None,
            onClick = if (enabled) onClick else null,
            content = content
        )
    }
}

// ───────────────────────── Buttons ─────────────────────────

@Composable
private fun MiuixContainerButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    primary: Boolean,
    contentPadding: PaddingValues?,
    content: @Composable RowScope.() -> Unit
) {
    val c = MiuixTheme.colorScheme
    val colors = if (primary) {
        MiuixButtonDefaults.buttonColorsPrimary()
    } else {
        MiuixButtonDefaults.buttonColors(
            color = c.secondaryContainer,
            contentColor = c.onSecondaryContainer,
            disabledColor = c.disabledSecondary,
            disabledContentColor = c.disabledOnSecondary
        )
    }
    MiuixButton(
        onClick = onClick, modifier = modifier, enabled = enabled,
        cornerRadius = 16.dp, minWidth = 58.dp, minHeight = 48.dp, colors = colors,
        insideMargin = contentPadding ?: PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        content = content
    )
}

@Composable
fun BlyyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: Any? = null,
    elevation: Any? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues? = null,
    interactionSource: androidx.compose.foundation.interaction.MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    if (!isMiuixUi()) {
        M3Button(
            onClick = onClick, modifier = modifier, enabled = enabled,
            shape = shape ?: M3ButtonDefaults.shape,
            colors = colors as? androidx.compose.material3.ButtonColors ?: M3ButtonDefaults.buttonColors(),
            elevation = elevation as? androidx.compose.material3.ButtonElevation ?: M3ButtonDefaults.buttonElevation(),
            border = border, contentPadding = contentPadding ?: M3ButtonDefaults.ContentPadding,
            interactionSource = interactionSource, content = content
        )
    } else {
        MiuixContainerButton(onClick, modifier, enabled, true, contentPadding, content)
    }
}

@Composable
fun BlyyFilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: Any? = null,
    elevation: Any? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues? = null,
    interactionSource: androidx.compose.foundation.interaction.MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    if (!isMiuixUi()) {
        M3FilledTonalButton(
            onClick = onClick, modifier = modifier, enabled = enabled,
            shape = shape ?: M3ButtonDefaults.shape,
            colors = colors as? androidx.compose.material3.ButtonColors ?: M3ButtonDefaults.filledTonalButtonColors(),
            elevation = elevation as? androidx.compose.material3.ButtonElevation ?: M3ButtonDefaults.filledTonalButtonElevation(),
            border = border, contentPadding = contentPadding ?: M3ButtonDefaults.ContentPadding,
            interactionSource = interactionSource, content = content
        )
    } else {
        MiuixContainerButton(onClick, modifier, enabled, false, contentPadding, content)
    }
}

@Composable
fun BlyyOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: Any? = null,
    elevation: Any? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues? = null,
    interactionSource: androidx.compose.foundation.interaction.MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    if (!isMiuixUi()) {
        M3OutlinedButton(
            onClick = onClick, modifier = modifier, enabled = enabled,
            shape = shape ?: M3ButtonDefaults.outlinedShape,
            colors = colors as? androidx.compose.material3.ButtonColors ?: M3ButtonDefaults.outlinedButtonColors(),
            elevation = elevation as? androidx.compose.material3.ButtonElevation,
            border = border ?: M3ButtonDefaults.outlinedButtonBorder(enabled),
            contentPadding = contentPadding ?: M3ButtonDefaults.ContentPadding,
            interactionSource = interactionSource, content = content
        )
    } else {
        val c = MiuixTheme.colorScheme
        MiuixButton(
            onClick = onClick, modifier = modifier, enabled = enabled, cornerRadius = 16.dp,
            minWidth = 58.dp, minHeight = 48.dp,
            colors = MiuixButtonDefaults.buttonColors(
                color = c.surfaceContainer,
                contentColor = c.onSurfaceContainer,
                disabledColor = c.disabledSecondary,
                disabledContentColor = c.disabledOnSecondary
            ),
            insideMargin = contentPadding ?: PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            content = content
        )
    }
}

@Composable
fun BlyyTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    colors: Any? = null,
    elevation: Any? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues? = null,
    interactionSource: androidx.compose.foundation.interaction.MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    if (!isMiuixUi()) {
        M3TextButton(
            onClick = onClick, modifier = modifier, enabled = enabled,
            shape = shape ?: M3ButtonDefaults.textShape,
            colors = colors as? androidx.compose.material3.ButtonColors ?: M3ButtonDefaults.textButtonColors(),
            elevation = elevation as? androidx.compose.material3.ButtonElevation,
            border = border, contentPadding = contentPadding ?: M3ButtonDefaults.TextButtonContentPadding,
            interactionSource = interactionSource, content = content
        )
    } else {
        val c = MiuixTheme.colorScheme
        // Miuix 0.9.0 的 TextButton 只接受字符串，无法承载 Icon+Text；
        // 这里用无底色的 Miuix Button 封装，保留 Miuix 的按压反馈/圆角/排版。
        MiuixButton(
            onClick = onClick, modifier = modifier, enabled = enabled, cornerRadius = 16.dp,
            minWidth = 48.dp, minHeight = 48.dp,
            colors = MiuixButtonDefaults.buttonColors(
                color = Color.Transparent,
                contentColor = c.primary,
                disabledColor = Color.Transparent,
                disabledContentColor = c.disabledOnSurface
            ),
            insideMargin = contentPadding ?: PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            content = content
        )
    }
}

// ───────────────────────── Toggles / Slider / Progress ─────────────────────────

@Composable
fun BlyySwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: M3SwitchColors? = null
) {
    if (!isMiuixUi()) {
        M3Switch(checked, onCheckedChange, modifier, thumbContent = null, enabled = enabled, colors = colors ?: M3SwitchDefaults.colors())
    } else {
        MiuixSwitch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier, enabled = enabled)
    }
}

@Composable
fun BlyyCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: M3CheckboxColors? = null,
    interactionSource: androidx.compose.foundation.interaction.MutableInteractionSource? = null
) {
    if (!isMiuixUi()) {
        M3Checkbox(checked, onCheckedChange, modifier, enabled, colors ?: M3CheckboxDefaults.colors(), interactionSource)
    } else {
        MiuixCheckbox(
            state = androidx.compose.ui.state.ToggleableState(checked),
            onClick = onCheckedChange?.let { cb -> { cb(!checked) } },
            modifier = modifier, enabled = enabled
        )
    }
}

@Composable
fun BlyySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: M3SliderColors? = null,
    interactionSource: androidx.compose.foundation.interaction.MutableInteractionSource? = null
) {
    if (!isMiuixUi()) {
        M3Slider(
            value = value, onValueChange = onValueChange, modifier = modifier, enabled = enabled,
            valueRange = valueRange, steps = steps, onValueChangeFinished = onValueChangeFinished,
            colors = colors ?: M3SliderDefaults.colors(),
            interactionSource = interactionSource ?: remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        )
    } else {
        MiuixSlider(
            value = value, onValueChange = onValueChange, modifier = modifier, enabled = enabled,
            valueRange = valueRange, steps = steps, onValueChangeFinished = onValueChangeFinished
        )
    }
}

@Composable
fun BlyyCircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    strokeWidth: Dp = Dp.Unspecified,
    trackColor: Color = Color.Unspecified,
    strokeCap: StrokeCap = StrokeCap.Butt
) {
    if (!isMiuixUi()) {
        M3CircularProgressIndicator(
            modifier = modifier, color = color, strokeWidth = if (strokeWidth == Dp.Unspecified) 4.dp else strokeWidth,
            trackColor = trackColor, strokeCap = strokeCap
        )
    } else {
        val c = MiuixTheme.colorScheme
        MiuixCircularProgressIndicator(
            modifier = modifier,
            progress = null,
            colors = MiuixProgressIndicatorDefaults.progressIndicatorColors(
                foregroundColor = if (color == Color.Unspecified) c.primary else miuixTone(color),
                backgroundColor = if (trackColor == Color.Unspecified) c.secondaryContainer else miuixTone(trackColor)
            ),
            strokeWidth = MiuixProgressIndicatorDefaults.DefaultCircularProgressIndicatorStrokeWidth
        )
    }
}

@Composable
fun BlyyCircularProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    strokeWidth: Dp = Dp.Unspecified,
    trackColor: Color = Color.Unspecified,
    strokeCap: StrokeCap = StrokeCap.Butt
) {
    if (!isMiuixUi()) {
        M3CircularProgressIndicator(
            progress = progress, modifier = modifier, color = color,
            strokeWidth = if (strokeWidth == Dp.Unspecified) 4.dp else strokeWidth,
            trackColor = trackColor, strokeCap = strokeCap
        )
    } else {
        val c = MiuixTheme.colorScheme
        MiuixCircularProgressIndicator(
            modifier = modifier, progress = progress(),
            colors = MiuixProgressIndicatorDefaults.progressIndicatorColors(
                foregroundColor = if (color == Color.Unspecified) c.primary else miuixTone(color),
                backgroundColor = if (trackColor == Color.Unspecified) c.secondaryContainer else miuixTone(trackColor)
            ),
            strokeWidth = MiuixProgressIndicatorDefaults.DefaultCircularProgressIndicatorStrokeWidth
        )
    }
}

@Composable
fun BlyyLinearProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    trackColor: Color = Color.Unspecified,
    strokeCap: StrokeCap = StrokeCap.Butt,
    gapSize: Dp = Dp.Unspecified,
    drawStopIndicator: Boolean = true,
    progress: (() -> Float)? = null
) {
    if (!isMiuixUi()) {
        if (progress != null) {
            M3LinearProgressIndicator(
                progress = progress, modifier = modifier, color = color, trackColor = trackColor,
                strokeCap = strokeCap, gapSize = if (gapSize == Dp.Unspecified) 4.dp else gapSize
            )
        } else {
            M3LinearProgressIndicator(
                modifier = modifier, color = color, trackColor = trackColor,
                strokeCap = strokeCap, gapSize = if (gapSize == Dp.Unspecified) 4.dp else gapSize
            )
        }
    } else {
        val c = MiuixTheme.colorScheme
        MiuixLinearProgressIndicator(
            modifier = modifier, progress = progress?.invoke(),
            colors = MiuixProgressIndicatorDefaults.progressIndicatorColors(
                foregroundColor = if (color == Color.Unspecified) c.primary else miuixTone(color),
                backgroundColor = if (trackColor == Color.Unspecified) c.secondaryContainer else miuixTone(trackColor)
            )
        )
    }
}

// ───────────────────────── Chips / Dropdown ─────────────────────────

@Composable
fun BlyyFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    shape: Shape? = null,
    colors: Any? = null,
    elevation: M3SelectableChipElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues? = null,
    interactionSource: androidx.compose.foundation.interaction.MutableInteractionSource? = null
) {
    if (!isMiuixUi()) {
        M3FilterChip(
            selected = selected, onClick = onClick, label = label, modifier = modifier, enabled = enabled,
            leadingIcon = leadingIcon, trailingIcon = trailingIcon,
            shape = shape ?: M3FilterChipDefaults.shape,
            colors = colors as? M3SelectableChipColors ?: M3FilterChipDefaults.filterChipColors(),
            elevation = elevation ?: M3FilterChipDefaults.filterChipElevation(),
            border = border ?: M3FilterChipDefaults.filterChipBorder(enabled = enabled, selected = selected),
            interactionSource = interactionSource
        )
    } else {
        val c = MiuixTheme.colorScheme
        val bg = if (selected) c.primary else c.surfaceContainerHigh
        val fg = if (selected) c.onPrimary else c.onSurface
        val shapeM = RoundedCornerShape(50)
        MiuixSurface(
            onClick = onClick, enabled = enabled,
            modifier = modifier.heightIn(min = 48.dp),
            shape = shapeM, color = if (enabled) bg else c.disabledSecondary,
            contentColor = if (enabled) fg else c.disabledOnSecondary,
            border = BorderStroke(1.dp, if (selected) c.primary else c.dividerLine)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                leadingIcon?.invoke()
                label()
                trailingIcon?.invoke()
            }
        }
    }
}

@Composable
fun BlyyAssistChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    shape: Shape? = null,
    colors: Any? = null,
    elevation: Any? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues? = null,
    interactionSource: androidx.compose.foundation.interaction.MutableInteractionSource? = null
) {
    if (!isMiuixUi()) {
        M3AssistChip(
            onClick = onClick, label = label, modifier = modifier, enabled = enabled,
            leadingIcon = leadingIcon, trailingIcon = trailingIcon,
            shape = shape ?: AssistChipDefaults.shape,
            colors = colors as? M3ChipColors ?: AssistChipDefaults.assistChipColors(),
            elevation = elevation as? M3ChipElevation ?: AssistChipDefaults.assistChipElevation(),
            border = border,
            interactionSource = interactionSource
        )
    } else {
        val c = MiuixTheme.colorScheme
        MiuixSurface(
            onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = 48.dp),
            shape = RoundedCornerShape(50), color = c.surfaceContainerHigh,
            contentColor = c.onSurface, border = BorderStroke(1.dp, c.dividerLine)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                leadingIcon?.invoke()
                label()
                trailingIcon?.invoke()
            }
        }
    }
}

@Composable
fun BlyyDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    scrollState: ScrollState? = null,
    properties: PopupProperties = PopupProperties(),
    shape: Shape? = null,
    containerColor: Color = Color.Unspecified,
    tonalElevation: Dp = Dp.Unspecified,
    shadowElevation: Dp = Dp.Unspecified,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!isMiuixUi()) {
        M3DropdownMenu(
            expanded = expanded, onDismissRequest = onDismissRequest, modifier = modifier,
            offset = offset, scrollState = scrollState ?: rememberScrollState(), properties = properties,
            shape = shape ?: M3MenuDefaults.shape,
            containerColor = if (containerColor == Color.Unspecified) M3MenuDefaults.containerColor else containerColor,
            tonalElevation = if (tonalElevation == Dp.Unspecified) M3MenuDefaults.TonalElevation else tonalElevation,
            shadowElevation = if (shadowElevation == Dp.Unspecified) M3MenuDefaults.ShadowElevation else shadowElevation,
            border = border, content = content
        )
    } else {
        OverlayListPopup(
            show = expanded,
            popupModifier = modifier,
            onDismissRequest = onDismissRequest
        ) {
            val c = MiuixTheme.colorScheme
            MiuixSurface(
                shape = RoundedCornerShape(16.dp), color = c.surfaceContainer,
                shadowElevation = 8.dp, border = BorderStroke(1.dp, c.dividerLine)
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(min = 200.dp, max = 288.dp)
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun BlyyDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: M3MenuItemColors? = null,
    contentPadding: PaddingValues? = null,
    interactionSource: androidx.compose.foundation.interaction.MutableInteractionSource? = null
) {
    if (!isMiuixUi()) {
        M3DropdownMenuItem(
            text = text, onClick = onClick, modifier = modifier, leadingIcon = leadingIcon,
            trailingIcon = trailingIcon, enabled = enabled,
            colors = colors ?: M3MenuDefaults.itemColors(),
            contentPadding = contentPadding ?: M3MenuDefaults.DropdownMenuItemContentPadding,
            interactionSource = interactionSource
        )
    } else {
        BasicComponent(
            modifier = modifier.fillMaxWidth(),
            startAction = leadingIcon,
            endActions = trailingIcon?.let { { it() } },
            onClick = onClick,
            enabled = enabled
        ) {
            text()
        }
    }
}

// ───────────────────────── OutlinedTextField (Miuix 自封装) ─────────────────────────

/**
 * Miuix 状态化输入框：编辑与选区由 TextFieldState 持有，不再每次把 String 重建为光标末尾。
 * 用于 StableOutlinedTextField 的 Miuix 分支，修复配置/啾信长文本中间插入时跳光标。
 * 仅不支持旧 VisualTransformation；密码等 mask 字段继续走兼容路径（已单独在报告登记）。
 */
@Composable
private fun BlyyStatefulMiuixOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    readOnly: Boolean,
    textStyle: TextStyle,
    label: (@Composable () -> Unit)?,
    placeholder: (@Composable () -> Unit)?,
    leadingIcon: (@Composable () -> Unit)?,
    trailingIcon: (@Composable () -> Unit)?,
    prefix: (@Composable () -> Unit)?,
    suffix: (@Composable () -> Unit)?,
    supportingText: (@Composable () -> Unit)?,
    isError: Boolean,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    singleLine: Boolean,
    interactionSource: androidx.compose.foundation.interaction.MutableInteractionSource?
) {
    val c = MiuixTheme.colorScheme
    val ts = miuixTextStyle(textStyle, TextUnit.Unspecified, null)
        .copy(color = if (enabled) c.onSurface else c.disabledOnSurface)
    val state = rememberTextFieldState(initialText = value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentValue by rememberUpdatedState(value)
    LaunchedEffect(value) {
        if (state.text.toString() != value) {
            state.edit { replace(0, length, value) }
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.distinctUntilChanged().collect { text ->
            if (text != currentValue) currentOnValueChange(text)
        }
    }
    Column(modifier = modifier) {
        if (label != null) {
            CompositionLocalProvider(MiuixLocalContentColor provides c.onBackgroundVariant) {
                Box(modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)) { label() }
            }
        }
        BasicTextField(
            state = state,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            readOnly = readOnly,
            textStyle = ts,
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
            lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.Default,
            interactionSource = interactionSource,
            cursorBrush = SolidColor(c.primary),
            decorator = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (enabled) c.surfaceContainer else c.disabledSecondary)
                        .border(1.dp, if (isError) c.error else c.dividerLine, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    leadingIcon?.invoke()
                    prefix?.let {
                        CompositionLocalProvider(MiuixLocalContentColor provides c.onBackgroundVariant) { it() }
                    }
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (state.text.isEmpty() && placeholder != null) {
                            CompositionLocalProvider(MiuixLocalContentColor provides c.onSurfaceVariantSummary) {
                                placeholder()
                            }
                        }
                        innerTextField()
                    }
                    suffix?.let {
                        CompositionLocalProvider(MiuixLocalContentColor provides c.onBackgroundVariant) { it() }
                    }
                    trailingIcon?.invoke()
                }
            }
        )
        supportingText?.let {
            CompositionLocalProvider(MiuixLocalContentColor provides if (isError) c.error else c.onBackgroundVariant) {
                Box(modifier = Modifier.padding(start = 4.dp, top = 6.dp)) { it() }
            }
        }
    }
}

@Suppress("DEPRECATION") // visualTransformation 兼容路径：旧 mask 仍由 value-based BasicTextField 处理。
@Composable
fun BlyyOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = TextStyle.Default,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    interactionSource: androidx.compose.foundation.interaction.MutableInteractionSource? = null,
    shape: Shape? = null,
    colors: M3TextFieldColors? = null
) {
    if (!isMiuixUi()) {
        M3OutlinedTextField(
            value = value, onValueChange = onValueChange, modifier = modifier, enabled = enabled,
            readOnly = readOnly, textStyle = textStyle, label = label, placeholder = placeholder,
            leadingIcon = leadingIcon, trailingIcon = trailingIcon, prefix = prefix, suffix = suffix,
            supportingText = supportingText, isError = isError, visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, singleLine = singleLine,
            maxLines = maxLines, minLines = minLines, interactionSource = interactionSource,
            shape = shape ?: M3OutlinedTextFieldDefaults.shape,
            colors = colors ?: M3OutlinedTextFieldDefaults.colors()
        )
        return
    }
    val c = MiuixTheme.colorScheme
    if (visualTransformation == VisualTransformation.None) {
        BlyyStatefulMiuixOutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            enabled = enabled,
            readOnly = readOnly,
            textStyle = textStyle,
            label = label,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            prefix = prefix,
            suffix = suffix,
            supportingText = supportingText,
            isError = isError,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            interactionSource = interactionSource
        )
        return
    }
    val ts = miuixTextStyle(textStyle, TextUnit.Unspecified, null).copy(color = if (enabled) c.onSurface else c.disabledOnSurface)
    Column(modifier = modifier) {
        if (label != null) {
            CompositionLocalProvider(MiuixLocalContentColor provides c.onBackgroundVariant) {
                Box(modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)) { label() }
            }
        }
        BasicTextField(
            value = value, onValueChange = onValueChange, enabled = enabled, readOnly = readOnly,
            textStyle = ts, singleLine = singleLine, maxLines = maxLines, minLines = minLines,
            visualTransformation = visualTransformation, keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions, interactionSource = interactionSource,
            cursorBrush = SolidColor(c.primary), modifier = Modifier.fillMaxWidth(),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (enabled) c.surfaceContainer else c.disabledSecondary)
                        .border(1.dp, if (isError) c.error else c.dividerLine, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    leadingIcon?.invoke()
                    prefix?.let {
                        CompositionLocalProvider(MiuixLocalContentColor provides c.onBackgroundVariant) { it() }
                    }
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty() && placeholder != null) {
                            CompositionLocalProvider(MiuixLocalContentColor provides c.onSurfaceVariantSummary) {
                                placeholder()
                            }
                        }
                        innerTextField()
                    }
                    suffix?.let {
                        CompositionLocalProvider(MiuixLocalContentColor provides c.onBackgroundVariant) { it() }
                    }
                    trailingIcon?.invoke()
                }
            }
        )
        supportingText?.let {
            CompositionLocalProvider(MiuixLocalContentColor provides if (isError) c.error else c.onBackgroundVariant) {
                Box(modifier = Modifier.padding(start = 4.dp, top = 6.dp)) { it() }
            }
        }
    }
}

// ───────────────────────── Sheet / Snackbar ─────────────────────────

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun BlyyModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: M3SheetState? = null,
    shape: Shape? = null,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    tonalElevation: Dp = Dp.Unspecified,
    scrimColor: Color = Color.Unspecified,
    dragHandle: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!isMiuixUi()) {
        val state = sheetState ?: androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
        when {
            shape == null && containerColor == Color.Unspecified && contentColor == Color.Unspecified &&
                tonalElevation == Dp.Unspecified && scrimColor == Color.Unspecified -> {
                M3ModalBottomSheet(
                    onDismissRequest = onDismissRequest, modifier = modifier, sheetState = state,
                    dragHandle = dragHandle, content = content
                )
            }
            shape == null && contentColor == Color.Unspecified && tonalElevation == Dp.Unspecified &&
                scrimColor == Color.Unspecified -> {
                M3ModalBottomSheet(
                    onDismissRequest = onDismissRequest, modifier = modifier, sheetState = state,
                    containerColor = containerColor, dragHandle = dragHandle, content = content
                )
            }
            contentColor == Color.Unspecified && tonalElevation == Dp.Unspecified && scrimColor == Color.Unspecified -> {
                M3ModalBottomSheet(
                    onDismissRequest = onDismissRequest, modifier = modifier, sheetState = state,
                    shape = shape ?: RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    containerColor = if (containerColor == Color.Unspecified) M3MaterialTheme.colorScheme.surfaceContainerLow else containerColor,
                    dragHandle = dragHandle, content = content
                )
            }
            else -> {
                M3ModalBottomSheet(
                    onDismissRequest = onDismissRequest, modifier = modifier, sheetState = state,
                    shape = shape ?: RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    containerColor = if (containerColor == Color.Unspecified) M3MaterialTheme.colorScheme.surfaceContainerLow else containerColor,
                    contentColor = if (contentColor == Color.Unspecified) M3MaterialTheme.colorScheme.onSurface else contentColor,
                    tonalElevation = if (tonalElevation == Dp.Unspecified) 0.dp else tonalElevation,
                    scrimColor = if (scrimColor == Color.Unspecified) M3MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f) else scrimColor,
                    dragHandle = dragHandle, content = content
                )
            }
        }
    } else {
        val c = MiuixTheme.colorScheme
        var visible by remember { mutableStateOf(true) }
        OverlayBottomSheet(
            show = visible, modifier = modifier,
            onDismissRequest = { visible = false },
            onDismissFinished = onDismissRequest,
            backgroundColor = if (containerColor == Color.Unspecified) c.surface else miuixTone(containerColor),
            cornerRadius = 24.dp, defaultWindowInsetsPadding = true
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp),
                content = content
            )
        }
    }
}

@Composable
fun BlyySnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    if (!isMiuixUi()) {
        M3SnackbarHost(hostState = hostState, modifier = modifier)
        return
    }
    val data = hostState.currentSnackbarData
    LaunchedEffect(data) {
        if (data != null && data.visuals.duration != SnackbarDuration.Indefinite) {
            delay(if (data.visuals.duration == SnackbarDuration.Short) 4_000L else 10_000L)
            data.dismiss()
        }
    }
    Box(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
        if (data != null) {
            val c = MiuixTheme.colorScheme
            MiuixSurface(
                modifier = Modifier.padding(16.dp).widthIn(max = 520.dp),
                shape = RoundedCornerShape(16.dp), color = c.surfaceContainerHighest,
                contentColor = c.onSurfaceContainerHighest, shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BlyyText(
                        text = data.visuals.message, modifier = Modifier.weight(1f),
                        color = c.onSurfaceContainerHighest, style = MiuixTheme.textStyles.body2
                    )
                    data.visuals.actionLabel?.let { action ->
                        BlyyTextButton(onClick = { data.performAction() }) {
                            BlyyText(action, color = c.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BlyySnackbar(
    data: androidx.compose.material3.SnackbarData,
    modifier: Modifier = Modifier
) {
    if (!isMiuixUi()) {
        M3Snackbar(data, modifier)
    } else {
        val c = MiuixTheme.colorScheme
        MiuixSurface(
            modifier = modifier, shape = RoundedCornerShape(12.dp),
            color = c.surfaceContainerHighest, contentColor = c.onSurfaceContainerHighest,
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BlyyText(
                    data.visuals.message, modifier = Modifier.weight(1f),
                    color = c.onSurfaceContainerHighest, style = MiuixTheme.textStyles.body2
                )
                data.visuals.actionLabel?.let { action ->
                    BlyyTextButton(onClick = { data.performAction() }) {
                        BlyyText(action, color = c.primary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun BlyySnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    content: @Composable (androidx.compose.material3.SnackbarData) -> Unit
) {
    if (!isMiuixUi()) {
        M3SnackbarHost(hostState, modifier, content)
    } else {
        // Miuix 宿主只需观察同一个 Material3 SnackbarHostState；视觉由传入的 Miuix Snackbar 槽位决定
        val data = hostState.currentSnackbarData
        LaunchedEffect(data) {
            if (data != null && data.visuals.duration != SnackbarDuration.Indefinite) {
                delay(if (data.visuals.duration == SnackbarDuration.Short) 4_000L else 10_000L)
                data.dismiss()
            }
        }
        Box(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
            if (data != null) content(data)
        }
    }
}

@Composable
fun BlyyHorizontalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = Dp.Unspecified,
    color: Color = Color.Unspecified
) {
    if (!isMiuixUi()) {
        M3HorizontalDivider(
            modifier = modifier,
            thickness = if (thickness == Dp.Unspecified) M3DividerDefaults.Thickness else thickness,
            color = if (color == Color.Unspecified) M3DividerDefaults.color else color
        )
    } else {
        MiuixHorizontalDivider(
            modifier = modifier,
            color = if (color == Color.Unspecified) MiuixTheme.colorScheme.dividerLine else miuixTone(color)
        )
    }
}

@Composable
fun BlyySnackbar(
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    content: @Composable () -> Unit
) {
    if (!isMiuixUi()) {
        if (containerColor == Color.Unspecified && contentColor == Color.Unspecified) {
            M3Snackbar(modifier = modifier, content = content)
        } else {
            M3Snackbar(
                modifier = modifier,
                containerColor = if (containerColor == Color.Unspecified) M3MaterialTheme.colorScheme.inverseSurface else containerColor,
                contentColor = if (contentColor == Color.Unspecified) M3MaterialTheme.colorScheme.inverseOnSurface else contentColor,
                content = content
            )
        }
    } else {
        val c = MiuixTheme.colorScheme
        MiuixSurface(
            modifier = modifier, shape = RoundedCornerShape(12.dp),
            color = if (containerColor == Color.Unspecified) c.surfaceContainerHighest else miuixTone(containerColor),
            contentColor = if (contentColor == Color.Unspecified) c.onSurfaceContainerHighest else miuixTone(contentColor),
            shadowElevation = 8.dp
        ) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) { content() }
        }
    }
}

/** 旧自定义组件里的 Material ripple 指示：MIUIX 下改用 MiuixTheme 注入的 MiuixIndication。 */
@Composable
fun blyyRipple(color: Color): androidx.compose.foundation.Indication =
    if (isMiuixUi()) androidx.compose.foundation.LocalIndication.current
    else androidx.compose.material3.ripple(color = color)
