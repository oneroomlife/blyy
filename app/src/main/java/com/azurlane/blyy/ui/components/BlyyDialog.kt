package com.azurlane.blyy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import com.azurlane.blyy.ui.miuix.BlyyIcon as Icon
import androidx.compose.material3.MaterialTheme
import com.azurlane.blyy.ui.miuix.BlyyModalBottomSheet as ModalBottomSheet
import com.azurlane.blyy.ui.miuix.BlyyText as Text
import com.azurlane.blyy.ui.miuix.BlyyTextButton as TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.azurlane.blyy.ui.theme.AppColors
import com.azurlane.blyy.ui.theme.AppSpacing
import com.azurlane.blyy.ui.theme.AppTypography
import com.azurlane.blyy.ui.theme.BlyyShapes
import com.azurlane.blyy.ui.theme.LocalIsDark
import com.azurlane.blyy.ui.theme.LocalUiStyle
import com.azurlane.blyy.ui.theme.isCommandCenter
import com.azurlane.blyy.ui.miuix.isMiuixUi
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 统一确认对话框 — 替代各 Screen 直接使用 AlertDialog 时的样式不一致问题。
 *
 * 设计规范：
 * - 指挥中心风格：切角容器 + 渐变描边
 * - 经典风格：标准 Material3 AlertDialog
 * - 使用 [AppTypography] 统一文字层级
 * - 按钮使用 [BlyyPrimaryButton]/[BlyySecondaryButton] 风格
 *
 * @param title 标题文字
 * @param message 正文内容
 * @param confirmText 确认按钮文字（默认"确认"）
 * @param dismissText 取消按钮文字（默认"取消"）
 * @param onConfirm 确认回调
 * @param onDismiss 取消/外部点击回调
 * @param isDestructive 是否为危险操作（确认按钮显示为错误色）
 */
@Composable
fun BlyyConfirmDialog(
    title: String,
    message: String,
    confirmText: String = "确认",
    dismissText: String = "取消",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false,
    icon: ImageVector? = null
) {
    if (isMiuixUi()) {
        val c = MiuixTheme.colorScheme
        var visible by remember { mutableStateOf(true) }
        var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
        OverlayDialog(
            show = visible,
            title = title,
            summary = message,
            onDismissRequest = {
                pendingAction = onDismiss
                visible = false
            },
            onDismissFinished = {
                val action = pendingAction
                pendingAction = null
                action?.invoke()
            }
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                if (icon != null) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Icon(icon, null, Modifier.size(28.dp), tint = if (isDestructive) c.error else c.primary)
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MiuixButton(
                        onClick = {
                            pendingAction = onDismiss
                            visible = false
                        },
                        modifier = Modifier.weight(1f),
                        minHeight = 48.dp,
                        colors = MiuixButtonDefaults.buttonColors(
                            color = c.secondaryContainer,
                            contentColor = c.onSecondaryContainer
                        )
                    ) {
                        MiuixText(dismissText, style = MiuixTheme.textStyles.button, color = c.onSecondaryContainer)
                    }
                    MiuixButton(
                        onClick = {
                            pendingAction = onConfirm
                            visible = false
                        },
                        modifier = Modifier.weight(1f),
                        minHeight = 48.dp,
                        colors = if (isDestructive) {
                            MiuixButtonDefaults.buttonColors(color = c.error, contentColor = c.onError)
                        } else {
                            MiuixButtonDefaults.buttonColorsPrimary()
                        }
                    ) {
                        MiuixText(
                            confirmText,
                            style = MiuixTheme.textStyles.button,
                            color = if (isDestructive) c.onError else c.onPrimary
                        )
                    }
                }
            }
        }
        return
    }
    val isCommandCenter = LocalUiStyle.current.isCommandCenter()
    val confirmColor = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = if (isCommandCenter) BlyyShapes.Dialog else BlyyShapes.DialogClassic,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = icon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = confirmColor
                )
            }
        },
        title = {
            Text(
                text = title,
                style = AppTypography.TitleLargeBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = message,
                style = AppTypography.BodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                lineHeight = AppTypography.BodyMedium.lineHeight
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmText,
                    style = AppTypography.LabelLarge,
                    color = confirmColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = dismissText,
                    style = AppTypography.LabelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

/**
 * 自定义内容对话框 — 当需要比 [BlyyConfirmDialog] 更复杂的内容时使用。
 *
 * @param onDismiss 外部点击/返回键回调
 * @param content 自定义内容
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlyyDialog(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    if (isMiuixUi()) {
        OverlayDialog(show = true, onDismissRequest = onDismiss) { content() }
        return
    }
    val isCommandCenter = LocalUiStyle.current.isCommandCenter()

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.clip(
            if (isCommandCenter) BlyyShapes.Dialog else BlyyShapes.DialogClassic
        )
    ) {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    width = AppSpacing.Border.Thin,
                    brush = if (isCommandCenter) AppColors.Gradient.PanelBorder
                    else Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                        )
                    ),
                    shape = if (isCommandCenter) BlyyShapes.Dialog else BlyyShapes.DialogClassic
                )
        ) {
            content()
        }
    }
}

/**
 * 表单对话框 — 与 [BlyyConfirmDialog] 同一弹窗外框（统一形状/底色/标题字级），
 * 但内容与操作按钮为自定义槽位，供含输入框等复杂内容的对话框迁移使用
 * （替代各 Screen 直接裸用 AlertDialog 造成的样式漂移）。
 *
 * @param onDismiss 外部点击/返回键回调
 * @param title 标题文字
 * @param text 自定义内容
 * @param confirmButton 确认按钮槽位
 * @param dismissButton 取消按钮槽位（null 不显示）
 */
@Composable
fun BlyyFormDialog(
    onDismiss: () -> Unit,
    title: String,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    titleStyle: TextStyle = AppTypography.TitleLargeBold
) {
    if (isMiuixUi()) {
        OverlayDialog(show = true, title = title, onDismissRequest = onDismiss) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 横屏 + 较大字体下表单内容可能高于 Miuix Dialog 的内容槽位：
                // 内容区独立滚动，操作按钮固定在底部，避免被裁剪。
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 140.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    icon?.invoke()
                    text()
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
        }
        return
    }
    val isCommandCenter = LocalUiStyle.current.isCommandCenter()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = if (isCommandCenter) BlyyShapes.Dialog else BlyyShapes.DialogClassic,
        containerColor = MaterialTheme.colorScheme.surface,
        icon = icon,
        title = {
            Text(
                text = title,
                style = titleStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton ?: {}
    )
}

/**
 * 统一底部弹窗 — 替代各 Screen 直接使用 ModalBottomSheet 时的样式不一致问题。
 *
 * 设计规范：
 * - 指挥中心风格：切角顶部 + 渐变描边
 * - 经典风格：标准圆角顶部
 * - 统一拖拽手柄样式（[BlyyDragHandle]）
 *
 * @param onDismissRequest 关闭回调
 * @param content 弹窗内容
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlyyBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (isMiuixUi()) {
        var visible by remember { mutableStateOf(true) }
        OverlayBottomSheet(
            show = visible,
            onDismissRequest = { visible = false },
            onDismissFinished = onDismissRequest,
            backgroundColor = MiuixTheme.colorScheme.surface,
            cornerRadius = 24.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding()
            ) {
                content()
            }
        }
        return
    }
    val isCommandCenter = LocalUiStyle.current.isCommandCenter()
    val isDark = LocalIsDark.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // containerColor 必须与 BlyyPanel 的 panelColor 协调，否则指挥中心风格下
    // BlyySectionPanel 之间的间距区域会透出 ModalBottomSheet 的 surface 色，
    // 在浅色主题下表现为刺眼的白色背景断层。
    // - 指挥中心模式：复用 AppColors.Panel 配色，与 BlyyPanel 保持同源
    // - 经典模式：使用 surfaceContainer（比 surface 深一阶，减少白屏感）
    val containerColor = when {
        isCommandCenter && isDark -> AppColors.Panel.Dark
        isCommandCenter -> AppColors.Panel.Light.copy(alpha = 0.95f)
        else -> MaterialTheme.colorScheme.surfaceContainer
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = if (isCommandCenter) BlyyShapes.BottomSheet else BlyyShapes.BottomSheetClassic,
        containerColor = containerColor,
        dragHandle = { BlyyDragHandle() }
    ) {
        content()
    }
}

/**
 * 统一拖拽手柄 — 全应用底部弹窗/自绘面板的唯一手柄实现。
 *
 * 尺寸规范：40×4dp 胶囊，垂直留白 [AppSpacing.Sm]，圆角 [AppSpacing.Corner.Xxs]。
 */
@Composable
fun BlyyDragHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(vertical = AppSpacing.Sm)
            .width(AppSpacing.Xxxxl)
            .height(AppSpacing.Xs)
            .clip(RoundedCornerShape(AppSpacing.Corner.Xxs))
            .background(
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
    )
}
