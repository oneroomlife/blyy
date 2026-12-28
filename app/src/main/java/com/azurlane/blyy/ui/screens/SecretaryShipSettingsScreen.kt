package com.azurlane.blyy.ui.screens

/*
 * 秘书舰设置页（secretary_settings 路由）— 自 SecretaryShipModeScreen.kt 机械拆分而来，
 * 纯移动零逻辑改动。SdScaleSlider / SdSkinSelector / SdResourceGalleryEntry /
 * SdResourceManagement / OrganizeProgressCard / OrganizeResultCard / skinDisplayName
 * 为本页私有助手，随迁并保持 private。
 */
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.TouchApp
import com.azurlane.blyy.ui.miuix.BlyyButton as Button
import androidx.compose.material3.ButtonDefaults
import com.azurlane.blyy.ui.miuix.BlyyCircularProgressIndicator as CircularProgressIndicator
import com.azurlane.blyy.ui.miuix.BlyyIcon as Icon
import com.azurlane.blyy.ui.miuix.BlyyIconButton as IconButton
import com.azurlane.blyy.ui.miuix.BlyyLinearProgressIndicator as LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.azurlane.blyy.ui.miuix.BlyyOutlinedButton as OutlinedButton
import com.azurlane.blyy.ui.miuix.BlyySlider as Slider
import androidx.compose.material3.SliderDefaults
import com.azurlane.blyy.ui.miuix.BlyySurface as Surface
import com.azurlane.blyy.ui.miuix.BlyyText as Text
import com.azurlane.blyy.ui.miuix.BlyyTextButton as TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azurlane.blyy.ui.components.BlyyGlassTopBarScaffold
import com.azurlane.blyy.ui.components.BlyyPanel
import com.azurlane.blyy.ui.components.BlyySectionPanel
import com.azurlane.blyy.ui.components.BlyySettingsRow
import com.azurlane.blyy.ui.components.BlyyChip
import com.azurlane.blyy.ui.components.BlyyTopBar
import com.azurlane.blyy.ui.theme.AppSpacing
import com.azurlane.blyy.ui.theme.AppTypography
import com.azurlane.blyy.util.LocalSdResolver
import com.azurlane.blyy.util.OrganizePhase
import com.azurlane.blyy.util.OrganizeProgress
import com.azurlane.blyy.util.ChibiFrameRate
import com.azurlane.blyy.util.OrganizeResult
import com.azurlane.blyy.util.SECRETARY_SD_SCALE_MAX
import com.azurlane.blyy.util.SECRETARY_SD_SCALE_SLIDER_MIN
import com.azurlane.blyy.util.SDResourceManager
import com.azurlane.blyy.util.SdResourceOrganizer
import com.azurlane.blyy.util.StoragePermissionHelper
import com.azurlane.blyy.viewmodel.SecretaryShipState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/**
 * 秘书舰设置独立界面。
 *
 * 全屏页面，包含所有秘书舰相关设置项：SD 小人大小/皮肤、显示设置、语音设置、SD 资源管理。
 * SD 小人本身在主界面通过 [com.azurlane.blyy.ui.components.SecretaryChibiOverlay] 悬浮显示，
 * 调整大小滑块时通过 StateFlow 实时驱动主界面小人 scaleMultiplier，无需在本界面重复预览。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecretaryShipSettingsScreen(
    secretaryState: SecretaryShipState,
    onBack: () -> Unit,
    isOverlayEnabled: Boolean,
    onToggleOverlay: (Boolean) -> Unit,
    onToggleDialogue: (Boolean) -> Unit,
    onSetAutoPlay: (Boolean, Int) -> Unit,
    onSetSdSkin: (String) -> Unit,
    onSetSdScale: (Float) -> Unit,
    /** 打开 SD 资源管理页面回调 */
    onOpenSdGallery: () -> Unit = {},
    /** 清除自定义 SD 资源选择，回退到舰名匹配 */
    onClearSdResource: () -> Unit = {},
    /** 切换悬浮窗触摸穿透开关回调 */
    onToggleOverlayTouchPassthrough: (Boolean) -> Unit = {},
    /** 切换 SD 小人渲染帧率（30 / 60）回调 */
    onSetSdFrameRate: (Int) -> Unit = {}
) {
    BlyyGlassTopBarScaffold(
        topBar = {
            BlyyTopBar(
                title = "秘书舰设置",
                subtitle = if (secretaryState.shipName.isNotEmpty()) secretaryState.shipName else "未选择秘书舰",
                onBackClick = onBack
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = AppSpacing.Screen.Horizontal)
                    .padding(bottom = AppSpacing.Lg)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = padding.calculateBottomPadding()),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.Gap.Lg)
            ) {
                if (padding.calculateTopPadding() > 0.dp) {
                    Spacer(modifier = Modifier.height(padding.calculateTopPadding()))
                }
                // 1. SD 小人显示大小 + 皮肤切换
                //    SD 小人本身已在主界面通过 SecretaryChibiOverlay 悬浮显示，
                //    此处仅保留滑块用于调整大小，StateFlow 实时驱动主界面小人缩放。
                BlyySectionPanel(
                    title = "SD 小人",
                    icon = Icons.Rounded.SmartToy,
                    accentColor = MaterialTheme.colorScheme.primary,
                    separateItems = true
                ) {
                    BlyyPanel {
                        SdScaleSlider(
                            sdScale = secretaryState.sdScale,
                            onSetSdScale = onSetSdScale
                        )
                    }
                    BlyyPanel {
                        SdSkinSelector(
                            shipName = secretaryState.shipName,
                            selectedSkin = secretaryState.sdSkin,
                            onSetSdSkin = onSetSdSkin,
                            sdResourceId = secretaryState.sdResourceId
                        )
                    }
                    BlyyPanel {
                        SdFrameRateSelector(
                            frameRate = secretaryState.sdFrameRate,
                            onSetSdFrameRate = onSetSdFrameRate
                        )
                    }
                    // SD 资源库入口：此前设置页只留了 onOpenSdGallery 回调却没有入口，
                    // 用户导入的 SD（含「游戏资源导入」解出的小人）在设置里根本选不到。
                    BlyyPanel {
                        SdResourceGalleryEntry(
                            sdResourceId = secretaryState.sdResourceId,
                            onOpenGallery = onOpenSdGallery,
                            onClearResource = onClearSdResource
                        )
                    }
                }

                // 2. 显示设置（悬浮窗 + 触摸穿透 + 台词弹窗）
                BlyySectionPanel(
                    title = "显示设置",
                    icon = Icons.Rounded.Visibility,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    separateItems = true
                ) {
                    BlyySettingsRow(
                        icon = Icons.Rounded.Visibility,
                        title = "桌面悬浮窗",
                        description = "在桌面或其他应用上显示秘书舰",
                        checked = isOverlayEnabled,
                        onCheckedChange = onToggleOverlay
                    )
                    BlyySettingsRow(
                        icon = Icons.Rounded.TouchApp,
                        title = "触摸穿透",
                        description = if (secretaryState.overlayTouchPassthrough) {
                            "已开启：点击与拖动穿透到下层应用，SD 小人不拦截触摸。" +
                                "Android 12 及以上要求窗口遮挡不透明度不超过 80% 才允许跨应用穿透，" +
                                "而 SD 小人的 GPU 渲染图层会额外计入遮挡，因此开启后小人会明显透出下层画面" +
                                "（关闭即恢复不透明）"
                        } else {
                            "关闭：SD 小人正常响应点击、拖动等交互；不透明显示，不穿透到下层应用"
                        },
                        checked = secretaryState.overlayTouchPassthrough,
                        onCheckedChange = onToggleOverlayTouchPassthrough
                    )
                    BlyySettingsRow(
                        icon = Icons.Rounded.Palette,
                        title = "台词弹窗",
                        description = "播放语音时在秘书舰上方显示台词字幕",
                        checked = secretaryState.dialogueEnabled,
                        onCheckedChange = onToggleDialogue
                    )
                }

                // 3. 语音设置（自动播放 + 间隔）
                BlyySectionPanel(
                    title = "语音设置",
                    icon = Icons.Rounded.GraphicEq,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    separateItems = true
                ) {
                    BlyySettingsRow(
                        icon = Icons.Rounded.GraphicEq,
                        title = "语音自动播放",
                        description = "定时播放秘书舰语音",
                        checked = secretaryState.autoPlayEnabled,
                        onCheckedChange = { onSetAutoPlay(it, secretaryState.autoPlayIntervalMinutes) }
                    )
                    AnimatedVisibility(
                        visible = secretaryState.autoPlayEnabled,
                        enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
                        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top)
                    ) {
                        BlyyPanel {
                            Column(modifier = Modifier.padding(AppSpacing.Lg)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("播放间隔", style = AppTypography.BodySmall)
                                Text(
                                    "${secretaryState.autoPlayIntervalMinutes} 分钟",
                                    style = AppTypography.BodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Slider(
                                value = secretaryState.autoPlayIntervalMinutes.toFloat(),
                                onValueChange = { onSetAutoPlay(true, it.toInt().coerceIn(1, 60)) },
                                valueRange = 1f..60f,
                                steps = 58,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                        }
                    }
                }

                // 4. SD 资源管理
                BlyySectionPanel(
                    title = "SD 资源库",
                    icon = Icons.Rounded.SdStorage,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    separateItems = true
                ) {
                    // SD 资源库入口：跳转到通用 SD 资源管理页面，
                    // 解除舰名限制，支持选择任意已发现的 SD 资源（舰娘/自定义）
                    BlyyPanel {
                        SdResourceGalleryEntry(
                            sdResourceId = secretaryState.sdResourceId,
                            onOpenGallery = onOpenSdGallery,
                            onClearResource = onClearSdResource
                        )
                    }
                    BlyyPanel {
                        SdResourceManagement()
                    }
                }
            }
        }
    }
}

/**
 * SD 小人显示大小滑块。
 *
 * SD 小人本身已在主界面通过 [com.azurlane.blyy.ui.components.SecretaryChibiOverlay] 悬浮显示，
 * 此处不再重复渲染预览窗。拖动滑块时通过 StateFlow 实时驱动主界面小人 scaleMultiplier，
 * SpineSdView 的 update 块立即生效，无需重建 GLSurfaceView。
 */
@Composable
private fun SdScaleSlider(
    sdScale: Float,
    onSetSdScale: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = AppSpacing.Lg)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("显示大小", style = AppTypography.BodySmall)
            Text(
                "${(sdScale * 100).roundToInt()}%",
                style = AppTypography.BodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = sdScale.coerceIn(SECRETARY_SD_SCALE_SLIDER_MIN, SECRETARY_SD_SCALE_MAX),
            onValueChange = { onSetSdScale(it) },
            valueRange = SECRETARY_SD_SCALE_SLIDER_MIN..SECRETARY_SD_SCALE_MAX,
            // 0.5%..300% 每 10% 一档（25 段）
            steps = 24,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

/**
 * SD 小人渲染帧率选择。
 *
 * 悬浮窗常驻桌面时，渲染是持续耗电的主要来源：原实现用 RENDERMODE_CONTINUOUSLY
 * 无条件跟随屏幕刷新率出帧。这里让用户在「60fps 顺滑」与「30fps 省电」之间取舍，
 * 切换即时生效（写入 DataStore → State 下行 → SpineSdView.update），无需重启。
 *
 * 30fps 档只降低出帧密度，动画仍按真实时间推进（每帧 delta 翻倍），动作不会变慢。
 */
@Composable
private fun SdFrameRateSelector(
    frameRate: Int,
    onSetSdFrameRate: (Int) -> Unit
) {
    val normalized = ChibiFrameRate.normalize(frameRate)
    Column(modifier = Modifier.padding(horizontal = AppSpacing.Lg)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("渲染帧率", style = AppTypography.BodySmall)
            Text(
                if (normalized == ChibiFrameRate.FPS_LOW) "30 fps" else "60 fps",
                style = AppTypography.BodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(AppSpacing.Sm))
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)) {
            BlyyChip(
                label = "60 fps 顺滑",
                selected = normalized == ChibiFrameRate.FPS_DEFAULT,
                onClick = { onSetSdFrameRate(ChibiFrameRate.FPS_DEFAULT) }
            )
            BlyyChip(
                label = "30 fps 省电",
                selected = normalized == ChibiFrameRate.FPS_LOW,
                onClick = { onSetSdFrameRate(ChibiFrameRate.FPS_LOW) }
            )
        }
        Text(
            "30 fps 明显降低 GPU 占用与耗电，动画节奏不变；60 fps 更顺滑。",
            style = AppTypography.BodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = AppSpacing.Xs)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SdSkinSelector(
    shipName: String,
    selectedSkin: String,
    onSetSdSkin: (String) -> Unit,
    /** 自定义 SD 资源 ID（非空时优先按资源 ID 获取皮肤列表，否则按舰名查找） */
    sdResourceId: String = ""
) {
    val context = LocalContext.current
    var refreshTrigger by remember { mutableStateOf(0) }

    // 皮肤列表来源优先级：
    // 1. sdResourceId 非空 → 通过 SDResourceManager.listSkins(resourceId) 获取
    //    确保切换 SD 资源后皮肤列表及时更新为新资源的皮肤
    // 2. sdResourceId 为空 → 回退到 LocalSdResolver.listSkins(shipName)
    //    保持原有舰名匹配行为，向后兼容
    // 磁盘 I/O 后台化：listSkins 内部有目录扫描/索引构建，不能在组合期主线程执行
    // 同时监听两个 revision，整理/清理任一索引后自动刷新
    var skins by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(shipName, sdResourceId, refreshTrigger, LocalSdResolver.revision.value, SDResourceManager.revision.value) {
        skins = withContext(Dispatchers.IO) {
            when {
                sdResourceId.isNotBlank() -> SDResourceManager.listSkins(context, sdResourceId)
                shipName.isBlank() -> emptyList()
                else -> {
                    // 未 pin 时按舰名走「统一解析」：先看 SD 资源库（含「游戏资源导入」解出的
                    // 小人），再退回旧的 blhx_sd 索引。只查 LocalSdResolver 的话，
                    // 用户明明导入了该舰娘的 SD，这里却显示「未找到 SD 资源」。
                    val unified = SDResourceManager
                        .resolve(context, "", shipName, null)
                        ?.skinNames
                        .orEmpty()
                    unified.ifEmpty { LocalSdResolver.listSkins(context, shipName) }
                }
            }
        }
    }

    // 【UI 重叠修复】BlyyPanel 的内容容器是 Box（非 Column），
    // 此处必须用 Column 包裹所有子元素：旧实现把"皮肤切换"Row 与皮肤 chips
    // FlowRow 作为两个兄弟节点直接 emit 进 Box，两者叠放在同一起点造成 UI 重叠。
    Column(modifier = Modifier.padding(vertical = AppSpacing.Xs)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.Lg),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("皮肤切换", style = AppTypography.BodySmall)
            TextButton(onClick = {
                LocalSdResolver.refreshIndex()
                refreshTrigger++
            }) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.size(AppSpacing.Xs))
                Text("刷新")
            }
        }

        if (skins.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(horizontal = AppSpacing.Lg, vertical = AppSpacing.Xs),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Xs),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.Xs)
            ) {
                // 实际生效皮肤与 SDResource.defaultSkin 保持同一规则：
                // 有 default 用 default，没有（新版只有 skin2 等）用列表第一项。
                // 旧逻辑把空白选择硬编码成 default，导致 nuomandi 这类资源明明
                // 已渲染 skin2，却没有一个皮肤 chip 处于选中状态。
                val currentSkin = selectedSkin.takeIf { it.isNotBlank() && it in skins }
                    ?: skins.firstOrNull { it == "default" }
                    ?: skins.firstOrNull().orEmpty()
                skins.forEach { skin ->
                    BlyyChip(
                        label = skinDisplayName(skin),
                        selected = currentSkin == skin,
                        onClick = { onSetSdSkin(skin) }
                    )
                }
            }
        } else {
            Column(modifier = Modifier.padding(horizontal = AppSpacing.Lg, vertical = AppSpacing.Xs)) {
                Text(
                    if (shipName.isNotBlank()) {
                        "未找到「$shipName」的 SD 资源（可到「游戏资源导入」导入该舰娘的 SD 包）"
                    } else {
                        "未选择秘书舰"
                    },
                    style = AppTypography.BodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "导入方法：将 SD 三件套（.skel + .atlas + .png）放入以下目录的舰娘拼音子文件夹中：",
                    style = AppTypography.BodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Download/BLYY/blhx_sd/<舰娘拼音>/",
                    style = AppTypography.BodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * SD 资源库入口卡 — 跳转到通用 SD 资源管理页面。
 *
 * 解除舰名列表驱动限制：用户可在此选择任意已发现的 SD 资源（舰娘/非舰娘/自定义），
 * 选中后通过 [SDResourceManager.resolveById] 直接按 ID 加载，不再依赖舰名匹配。
 *
 * 布局结构：
 * - 顶部行：资源库图标 + 标题/状态 + "管理"按钮
 * - 底部行（仅自定义资源时显示）：精致的"清除选择"按钮
 */
@Composable
private fun SdResourceGalleryEntry(
    sdResourceId: String,
    onOpenGallery: () -> Unit,
    onClearResource: () -> Unit
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val hasCustomResource = sdResourceId.isNotBlank()
    val errorColor = MaterialTheme.colorScheme.error

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.Lg, vertical = AppSpacing.Xs)
    ) {
        // 顶部行：图标 + 标题/状态 + 管理按钮
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
            ) {
                // 资源库图标（带强调色背景圆形）
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(AppSpacing.Corner.Sm))
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SdStorage,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column {
                    Text(
                        "SD 资源库",
                        style = AppTypography.BodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (hasCustomResource) "已选择：$sdResourceId"
                        else "未指定（跟随当前秘书舰）",
                        style = AppTypography.LabelSmall,
                        color = if (hasCustomResource) accentColor
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 管理按钮 — OutlinedButton 带箭头图标，精致美观
            OutlinedButton(
                onClick = onOpenGallery,
                shape = RoundedCornerShape(AppSpacing.Corner.Sm),
                border = androidx.compose.foundation.BorderStroke(
                    AppSpacing.Border.Thin,
                    accentColor.copy(alpha = 0.5f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = accentColor
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = AppSpacing.Md,
                    vertical = AppSpacing.Xs
                )
            ) {
                Text("管理", style = AppTypography.LabelMedium)
                Spacer(modifier = Modifier.size(AppSpacing.Xs))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        // 底部：清除自定义选择按钮（仅自定义资源时显示）
        // 使用带边框和淡背景的精致按钮样式，error 色调提示风险操作
        if (hasCustomResource) {
            Spacer(modifier = Modifier.height(AppSpacing.Sm))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AppSpacing.Corner.Sm))
                    .clickable(onClick = onClearResource),
                shape = RoundedCornerShape(AppSpacing.Corner.Sm),
                color = errorColor.copy(alpha = 0.08f),
                border = androidx.compose.foundation.BorderStroke(
                    AppSpacing.Border.Thin,
                    errorColor.copy(alpha = 0.3f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AppSpacing.Md, vertical = AppSpacing.Sm),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = null,
                        tint = errorColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(AppSpacing.Xs))
                    Text(
                        "清除自定义选择，回退舰名匹配",
                        style = AppTypography.LabelMedium,
                        color = errorColor,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun SdResourceManagement() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var refreshTrigger by remember { mutableStateOf(0) }

    // 整理状态：null=空闲，非 null=进行中或已完成
    var organizeProgress by remember { mutableStateOf<OrganizeProgress?>(null) }
    var organizeResult by remember { mutableStateOf<OrganizeResult?>(null) }
    var isOrganizing by remember { mutableStateOf(false) }

    // 将 LocalSdResolver.revision 作为 key，
    // 整理/清理资源后自动刷新资源计数和路径显示
    // 磁盘 I/O 后台化：listAllAssets 全目录扫描 / getResourceDir 目录探测，
    // 不能在组合期主线程执行（否则每次 revision 变化都卡主线程）
    var importedCount by remember { mutableStateOf(0) }
    var resourceDir by remember { mutableStateOf<File?>(null) }
    LaunchedEffect(refreshTrigger, organizeResult, LocalSdResolver.revision.value) {
        val (count, dir) = withContext(Dispatchers.IO) {
            LocalSdResolver.listAllAssets(context).size to LocalSdResolver.getResourceDir(context)
        }
        importedCount = count
        resourceDir = dir
    }
    val resourcePath = resourceDir?.absolutePath ?: ""
    val isAppPrivateDir = resourceDir?.absolutePath?.contains("/Android/data/") == true

    // SAF 选择源目录的 Launcher
    val pickDirectoryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri == null) {
            // 用户取消选择，无操作
            return@rememberLauncherForActivityResult
        }
        // 持久化 SAF URI，便于后续读取
        StoragePermissionHelper.persistSafUri(context, uri)
        // 启动整理任务
        scope.launch {
            isOrganizing = true
            organizeResult = null
            organizeProgress = OrganizeProgress(
                OrganizePhase.SCANNING,
                message = "正在扫描源目录…"
            )
            val result = SdResourceOrganizer.organize(context, uri) { progress ->
                organizeProgress = progress
            }
            organizeResult = result
            isOrganizing = false
            if (result.isSuccess) {
                // 触发刷新本地资源计数
                refreshTrigger++
            }
        }
    }

    Column(modifier = Modifier.padding(horizontal = AppSpacing.Lg, vertical = AppSpacing.Xs)) {
        // 资源状态概览
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "已导入 $importedCount 个舰娘资源",
                    style = AppTypography.BodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    if (isAppPrivateDir) "应用专属目录（免权限）" else "公共 Download 目录",
                    style = AppTypography.LabelSmall,
                    color = if (isAppPrivateDir) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.primary
                )
            }
            if (importedCount > 0) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(AppSpacing.Xs))
        Text(
            "资源路径：$resourcePath",
            style = AppTypography.LabelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // 整理操作区
        Spacer(modifier = Modifier.height(AppSpacing.Md))

        if (isOrganizing) {
            // 整理中：显示进度条
            OrganizeProgressCard(progress = organizeProgress)
        } else {
            // 整理按钮
            Button(
                onClick = { pickDirectoryLauncher.launch(null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(AppSpacing.Corner.Sm),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(AppSpacing.Icon.Md)
                )
                Spacer(modifier = Modifier.size(AppSpacing.Xs))
                Text("导入并整理 SD 资源", style = AppTypography.LabelLarge)
            }

            // 整理结果展示
            organizeResult?.let { result ->
                Spacer(modifier = Modifier.height(AppSpacing.Sm))
                OrganizeResultCard(result = result)
            }

            // 清空已整理资源按钮（仅应用专属目录时有意义）
            if (importedCount > 0 && isAppPrivateDir) {
                Spacer(modifier = Modifier.height(AppSpacing.Xs))
                TextButton(
                    onClick = {
                        if (SdResourceOrganizer.clearAppSdDir(context)) {
                            LocalSdResolver.refreshIndex()
                            refreshTrigger++
                            organizeResult = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(AppSpacing.Icon.Sm),
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.size(AppSpacing.Xs))
                    Text("清空已整理资源", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        // 使用说明
        Spacer(modifier = Modifier.height(AppSpacing.Sm))
        Text(
            "使用说明：将 SD 资源（.skel/.atlas/.png 三件套）放到任意文件夹，" +
                "点击上方按钮选择该文件夹，App 会自动按舰娘和皮肤分类整理到应用专属目录，" +
                "整理后即可在主界面显示可动 SD 小人。",
            style = AppTypography.LabelSmall.copy(lineHeight = 16.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 整理进度卡片 — 显示当前阶段、进度条和状态文字。
 */
@Composable
private fun OrganizeProgressCard(progress: OrganizeProgress?) {
    val accentColor = MaterialTheme.colorScheme.tertiary
    val phaseLabel = when (progress?.phase) {
        OrganizePhase.SCANNING -> "扫描源目录中"
        OrganizePhase.ORGANIZING -> "整理资源中"
        OrganizePhase.FINALIZING -> "写入清单中"
        OrganizePhase.COMPLETED -> "已完成"
        OrganizePhase.ERROR -> "失败"
        null -> "准备中"
    }

    BlyyPanel(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppSpacing.Corner.Md)),
        accentColor = accentColor
    ) {
        Column(modifier = Modifier.padding(AppSpacing.Lg)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
            ) {
                if (progress?.phase != OrganizePhase.ERROR) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = accentColor
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    phaseLabel,
                    style = AppTypography.TitleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.Xs))
            Text(
                progress?.message ?: "请稍候…",
                style = AppTypography.BodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 进度条：仅整理阶段显示具体进度
            if (progress?.phase == OrganizePhase.ORGANIZING && progress.total > 0) {
                Spacer(modifier = Modifier.height(AppSpacing.Sm))
                LinearProgressIndicator(
                    progress = { (progress.current.toFloat() / progress.total).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = accentColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${progress.current}/${progress.total}",
                        style = AppTypography.LabelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "舰娘 ${progress.shipCount} · 皮肤 ${progress.skinCount}",
                        style = AppTypography.LabelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (progress?.phase == OrganizePhase.SCANNING) {
                // 扫描阶段使用不确定进度条
                Spacer(modifier = Modifier.height(AppSpacing.Sm))
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = accentColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                if (progress.shipCount > 0) {
                    Text(
                        "已发现 ${progress.shipCount} 个舰娘 · ${progress.skinCount} 个皮肤",
                        style = AppTypography.LabelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * 整理结果卡片 — 显示整理完成后的统计信息。
 */
@Composable
private fun OrganizeResultCard(result: OrganizeResult) {
    val isSuccess = result.isSuccess
    val accentColor = if (isSuccess) MaterialTheme.colorScheme.tertiary
        else MaterialTheme.colorScheme.error

    BlyyPanel(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppSpacing.Corner.Md)),
        accentColor = accentColor
    ) {
        Row(
            modifier = Modifier.padding(AppSpacing.Lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
        ) {
            Icon(
                imageVector = if (isSuccess) Icons.Rounded.CheckCircle
                    else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                if (isSuccess) {
                    Text(
                        "整理完成",
                        style = AppTypography.TitleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "${result.shipCount} 个舰娘 · ${result.skinCount} 个皮肤 · " +
                            "复制 ${result.copiedCount} 项 · 跳过 ${result.skippedCount} 项",
                        style = AppTypography.BodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        "整理失败",
                        style = AppTypography.TitleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        result.errorMessage ?: "未知错误",
                        style = AppTypography.BodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** 皮肤分类名 → 中文显示名 */
private fun skinDisplayName(skin: String): String = when (skin.lowercase()) {
    "default" -> "默认"
    "gai" -> "改造"
    "huan" -> "换装"
    "huangxiang" -> "幻象"
    "doa" -> "DOA联动"
    "teyao" -> "特别计划"
    "mirror" -> "镜像"
    else -> if (skin.startsWith("skin")) "皮肤${skin.removePrefix("skin")}" else skin
}
