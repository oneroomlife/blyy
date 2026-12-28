package com.azurlane.blyy.ui.screens.gameimport

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.WarningAmber
import com.azurlane.blyy.ui.miuix.BlyyCircularProgressIndicator as CircularProgressIndicator
import com.azurlane.blyy.ui.miuix.BlyyFilterChip as FilterChip
import com.azurlane.blyy.ui.miuix.BlyyIcon as Icon
import com.azurlane.blyy.ui.miuix.BlyyIconButton as IconButton
import androidx.compose.material3.MaterialTheme
import com.azurlane.blyy.ui.miuix.BlyySurface as Surface
import com.azurlane.blyy.ui.miuix.BlyyText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.PaddingValues
import com.azurlane.blyy.ui.miuix.MiuixGlassScreenScaffold
import com.azurlane.blyy.ui.miuix.isMiuixUi
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import androidx.compose.ui.layout.ContentScale
import coil.size.Size
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.azurlane.blyy.ui.components.BlyyTopBar
import com.azurlane.blyy.ui.components.GaussianBlurBackdrop
import com.azurlane.blyy.ui.components.SpineSdView
import com.azurlane.blyy.ui.components.ZoomableImage
import com.azurlane.blyy.ui.theme.AppColors
import com.azurlane.blyy.ui.theme.AppSpacing
import com.azurlane.blyy.ui.theme.AppTypography
import com.azurlane.blyy.util.GameBackdropResolver
import com.azurlane.blyy.util.gameimport.GameAssetInfo
import com.azurlane.blyy.viewmodel.GameAssetViewerViewModel
import android.widget.Toast
import kotlinx.coroutines.launch

/**
 * 查看器退场时长（ms）。
 *
 * 只淡出不位移：Compose 内容与 GL 顶点 alpha 同步从 1 到 0，播完才 pop，pop 本身只剩一次
 * 极短淡出。取值略短于 [com.azurlane.blyy.ui.theme.AppAnimation.Duration.Fast]，
 * 让「返回」在观感上跟手，不像原来的 350ms 位移那样拖沓。
 */
private const val ViewerExitMillis = 160

/**
 * 进场淡入时长。
 *
 * 路由转场只淡入 Compose 内容；GL 图层不参与转场，会瞬间整块出现。
 * 用同一套 alpha 补一段淡入，两边观感才一致。
 */
private const val ViewerEnterMillis = 150

/**
 * 游戏资源查看器：Spine 小人 / 动态皮肤（GL 实时渲染）与静态立绘（可缩放图片）。
 *
 * 设计取舍：
 * - **不再有悬浮控制面板**：`SpineSdView` 内部是 `setZOrderOnTop(true)` 的
 *   GLSurfaceView，会盖住同窗口的 Compose 内容，悬浮按钮既难点也容易遮挡模型。
 * - **手势即控制**：单指拖动平移、双指缩放、双击复位；顶栏另有「适应屏幕」。
 * - 顶栏在 GL 视图之外（Column 布局），避免被 Surface 压住。
 */
@Composable
fun GameAssetViewerScreen(onBack: () -> Unit) {
    val viewModel: GameAssetViewerViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val asset = state.asset
    // 多骨骼资源（如旧版动态皮肤的 _hx 换装、4.x 动态皮肤的 B/M/T 图层组）
    // 默认primary，可在顶部切换查看；4.x 选 T_hx 会优先用该变体替换同一人物层。
    var selectedSkeleton by rememberSaveable(asset?.kind?.key, asset?.id) {
        mutableStateOf<String?>(null)
    }
    val activeSkeleton = selectedSkeleton
        ?.takeIf { name -> asset?.skeletons?.any { it.equals(name, ignoreCase = true) } == true }
        ?: state.skeleton

    // Spine 的 GL 线程把图集/骨骼/取景真正建好后通过 onContentAspect 通知；
    // 此前先显示海报占位（已缓存头像/模糊底图），避免透明 Surface 造成的空白等待。
    var spineReady by remember(asset?.kind?.key, asset?.id, activeSkeleton) {
        mutableStateOf(false)
    }

    // 复位信号：递增即让渲染视图把平移/缩放归零（不持有 View 引用）
    var resetSignal by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    // 导出结果用 Toast 反馈（不打断全屏看图）
    LaunchedEffect(state.toast) {
        state.toast?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.consumeToast()
        }
    }

    // ── 退场编排 ────────────────────────────────────────────────────────────────
    // 本页内容里有 setZOrderOnTop(true) 的 GLSurfaceView：它的 Surface 是 SurfaceFlinger 里的
    // 独立图层，既不吃 Compose 的 alpha/transform，也不跟随 NavHost 的转场动画移动，只能在
    // onDispose 里被动撤掉 —— 于是页面已经滑走、模型还留在屏幕上（「资源慢一步退出」）。
    //
    // 所以退场改由本页驱动：先把 Compose 内容（顶栏 / 图片）淡出，同时把同一个进度作为
    // 顶点 alpha 喂给 GL 内容，两条渲染路径一起归零后再 pop；pop 时路由侧只保留一次极短
    // 淡出（见 AppRoot 的 viewerExitTransition），不再做位移动画，彻底避免双重动画。
    val contentAlpha = remember { Animatable(0f) }
    val exitScope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }

    // 进场淡入：GL/content 两条渲染路径都从 0 起，避免模型在转场里「啪」地出现
    LaunchedEffect(Unit) {
        contentAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(ViewerEnterMillis, easing = FastOutLinearInEasing)
        )
    }

    val requestExit: () -> Unit = {
        if (!closing) {
            closing = true
            exitScope.launch {
                contentAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(ViewerExitMillis, easing = FastOutLinearInEasing)
                )
                onBack()
            }
        }
    }

    // 系统返回键与顶栏返回按钮走同一条退场路径（此前没有 BackHandler：返回键直接 pop，
    // 完全没有淡出，GL 图层只能等 onDispose 才消失）
    BackHandler { requestExit() }

    // 查看器背景取当前展示资源的真实内容：图片型是画作本身，Spine / 动态皮肤是图集页的
    // 资源像素，Live2D 由缩略图承接（缺失时头像兜底）。只解一份 80×80 预模糊位图，
    // 放在 Compose 层；Spine 的透明 GL Surface 会直接透出它，无需改 GL 渲染循环。
    val backdropSource = remember(asset) {
        asset?.let(GameBackdropResolver::forAsset)
    }
    val backdropFallback = remember {
        Brush.verticalGradient(listOf(AppColors.Live2DViewer.BgDark, Color(0xFF101A2C)))
    }
    // 查看器正文使用白色文字、且顶栏沿用既有主题面板：无论明暗主题都压成深色氛围，
    // 顶部略透出资源色彩，底部加深收束到页面边缘。
    val backdropScrim = remember {
        Brush.verticalGradient(
            listOf(
                Color(0x59081224),
                Color(0x73081224),
                Color(0xB8081224)
            )
        )
    }

    ViewerGlassFrame(
        isMiuix = isMiuixUi(),
        background = {
            GaussianBlurBackdrop(
                source = backdropSource,
                fallbackBrush = backdropFallback,
                scrimBrush = backdropScrim,
                imageAlpha = 0.95f,
                modifier = Modifier.fillMaxSize()
            ) {}
        },
        topBar = {
            BlyyTopBar(
                title = asset?.let { viewModel.displayName(it) } ?: "游戏资源",
                modifier = Modifier.graphicsLayer { alpha = contentAlpha.value },
                subtitle = asset?.let { subtitleOf(it) } ?: state.error,
                onBackClick = requestExit,
                actions = {
                    // 图片型：保存原图 PNG；Spine：导出完整模型 ZIP 资源包。
                    // 两种路径都落 Downloads/BLYY/，具体格式由资源类型决定。
                    if (asset != null) {
                        val quickImage = asset.isImage
                        IconButton(
                            onClick = {
                                if (quickImage) viewModel.export(asset) else viewModel.exportPackage(asset)
                            },
                            enabled = !state.exporting
                        ) {
                            if (state.exporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.SaveAlt,
                                    contentDescription = if (quickImage) {
                                        "保存原图到下载目录"
                                    } else {
                                        "导出完整资源包（ZIP）"
                                    },
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                    if (asset?.isSpine == true) {
                        IconButton(onClick = { resetSignal++ }) {
                            Icon(
                                Icons.Rounded.FitScreen,
                                contentDescription = "适应屏幕",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
        ) {
            if (asset?.isSpine == true && asset.skeletons.size > 1) {
                SkeletonSelectorRow(
                    names = asset.skeletons,
                    selected = activeSkeleton,
                    onSelect = { selectedSkeleton = it },
                    modifier = Modifier.graphicsLayer { alpha = contentAlpha.value }
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                when {
                    asset == null -> if (state.loading) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            LoadingStatusPill(text = "正在读取资源…")
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(AppSpacing.Xl)
                        ) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(42.dp)
                            )
                            Spacer(Modifier.height(AppSpacing.Md))
                            Text(
                                state.error ?: "资源不可用",
                                style = AppTypography.BodyMedium,
                                color = Color.White.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    asset.isImage -> {
                        val preview = asset.previewFile
                        if (preview != null) {
                            ZoomableImage(
                                model = preview,
                                contentDescription = viewModel.displayName(asset),
                                modifier = Modifier
                                    .fillMaxSize()
                                    // 图片是窗口内绘制的，可以直接用图层 alpha 参与退场淡出；
                                    // 注意不能把 alpha 加在 AndroidView 的祖先上（会破坏 Surface 合成）
                                    .graphicsLayer { alpha = contentAlpha.value },
                                contentScale = ContentScale.Fit,
                                // 立绘按原图最高分辨率解码：默认解码会按视图尺寸降采样，
                                // 双击 2.5x / 捏合 5x 一放大就糊
                                requestSize = Size.ORIGINAL,
                                // 缓存键带版本：重新导入同名立绘后路径不变，
                                // 不加版本键查看器会一直显示内存里的旧图
                                // 查看器使用独立原图键（与列表缩略图键分开，可由点击预取直接命中）
                                cacheKey = asset.viewerPreviewCacheKey,
                                // 原图尚未解码完成时先铺列表已缓存的缩略图，彻底消除空白等待
                                previewModel = preview,
                                previewCacheKey = asset.previewCacheKey
                            )
                        } else {
                            Text(
                                "立绘文件缺失",
                                style = AppTypography.BodyMedium,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }

                    asset.isSpine -> {
                        val skeleton = activeSkeleton
                        if (skeleton != null) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                // 占位海报在 GL 透明加载阶段可见，模型就绪后 180ms 淡出；
                                // 它在 AndroidView 之下，Surface 出画后不会叠在模型后面。
                                SpineLoadingPosterOverlay(
                                    visible = !spineReady,
                                    asset = asset,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                                SpineSdView(
                                    dirPath = asset.dir.absolutePath,
                                    assetName = skeleton,
                                    extraLayerDirs = state.layerDirs
                                        .map { it.absolutePath }
                                        .filter { it != asset.dir.absolutePath },
                                    modifier = Modifier.fillMaxSize(),
                                    panZoomEnabled = true,
                                    resetSignal = resetSignal,
                                    // GL 内容不参与 Compose 图层：只能靠 Skeleton.color.a 淡出
                                    contentAlpha = { contentAlpha.value },
                                    onContentAspect = { spineReady = true }
                                )
                                if (!spineReady) {
                                    LoadingStatusPill(
                                        text = "正在加载模型…",
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 20.dp)
                                    )
                                }
                            }
                        } else {
                            Text(
                                "骨骼数据缺失",
                                style = AppTypography.BodyMedium,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }

                    else -> Text(
                        "该资源请在 Live2D 皮肤库中查看",
                        style = AppTypography.BodyMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

/**
 * 资源查看器框架：
 * - Miuix：暗色沉浸查看器固定使用深色 Miuix 配色 + MiuixGlassScreenScaffold，
 *   底图录制在 underlay，顶栏走官方渐进模糊带（白色标题/图标在暗底上可读）；
 * - 旧主题：保持原背景层 + Column(topBar, content) 结构不变。
 */
@Composable
private fun ViewerGlassFrame(
    isMiuix: Boolean,
    background: @Composable () -> Unit,
    topBar: @Composable () -> Unit,
    content: @Composable (PaddingValues) -> Unit
) {
    if (isMiuix) {
        MiuixGlassScreenScaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            underlay = { background() },
            topBar = {
                MiuixTheme(colors = darkColorScheme()) {
                    topBar()
                }
            }
        ) { padding -> content(padding) }
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            background()
            Column(modifier = Modifier.fillMaxSize()) {
                topBar()
                content(PaddingValues(0.dp))
            }
        }
    }
}

/**
 * Spine 加载阶段的海报：优先使用已经随资源索引解析好的舰娘头像（Coil 内存/磁盘
 * 缓存里通常已有列表图），没有头像则显示类型图标卡片。仅作过渡，不参与 GL 渲染。
 */
@Composable
private fun SpineLoadingPosterOverlay(
    visible: Boolean,
    asset: GameAssetInfo,
    modifier: Modifier = Modifier
) {
    // 放在独立 Composable 里调用顶层 AnimatedVisibility，避免与外层 ColumnScope 的
    // AnimatedVisibility 扩展接收者产生歧义（调用点位于 Box 内）。
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(180))
    ) {
        SpineLoadingPoster(asset)
    }
}

@Composable
private fun SpineLoadingPoster(asset: GameAssetInfo) {
    val avatar = asset.avatarAsset
    if (avatar != null) {
        AsyncImage(
            model = "file:///android_asset/blhx_avatar/$avatar",
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(220.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(28.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(180.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Animation,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(64.dp)
            )
        }
    }
}

/** 轻量加载提示：玻璃胶囊 + 小转圈，替代原先悬在空白背景中央的孤立大转圈 */
@Composable
private fun LoadingStatusPill(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = Color(0x99081224),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = Color.White.copy(alpha = 0.92f)
            )
            Text(
                text = text,
                style = AppTypography.LabelSmall,
                color = Color.White.copy(alpha = 0.9f)
            )
        }
    }
}

/** 多骨骼切换条：横向滚动，小屏不挤压顶栏；样式跟随主题。 */
@Composable
private fun SkeletonSelectorRow(
    names: List<String>,
    selected: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "骨骼",
            style = AppTypography.LabelMedium,
            color = Color.White.copy(alpha = 0.65f)
        )
        names.forEach { name ->
            FilterChip(
                selected = name.equals(selected, ignoreCase = true),
                onClick = { onSelect(name) },
                label = { Text(name, style = AppTypography.LabelMedium) },
                modifier = Modifier.height(34.dp)
            )
        }
    }
}

/** 顶栏副标题：类型 + 版本 + 手势提示（替代原来的底部控制面板） */
private fun subtitleOf(asset: GameAssetInfo): String = buildString {
    append(asset.kind.label)
    asset.versionLabel?.let { append(" · ").append(it) }
    when {
        asset.isSpine -> {
            append(" · ").append(asset.pageCount).append(" 页图集 · 拖动/双指缩放/双击复位")
        }
        asset.isLoadingBg -> {
            if (asset.imageWidth > 0) {
                append(" · ").append(asset.imageWidth).append("×").append(asset.imageHeight)
            }
            append(" · 可导出到下载目录")
        }
        asset.isPainting -> {
            if (asset.imageWidth > 0) {
                append(" · ").append(asset.imageWidth).append("×").append(asset.imageHeight)
            }
            // 立绘不是「一张图」：游戏里是碎片图集 + 网格 + 图层布局拼出来的。
            // 导入时已按同样方式还原，这里把还原方式如实写在副标题里。
            when (asset.paintingMode) {
                "layout" -> {
                    val layers = asset.paintingLayers
                    if (layers > 0) append(" · ").append(layers).append(" 层合成")
                }
                "mesh" -> append(" · 网格还原")
            }
            // 素材不全时如实说明：这类资源在游戏内也是「按需下载」的，
            // 用户需要先在游戏里打开一次，再回来重新导入。
            asset.paintingWarning?.let { append(" · ⚠ ").append(it) }
        }
    }
    asset.paintingWarning?.takeIf { asset.isLoadingBg }?.let { append(" · ⚠ ").append(it) }
}
