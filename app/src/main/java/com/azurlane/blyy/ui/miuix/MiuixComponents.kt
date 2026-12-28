package com.azurlane.blyy.ui.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.azurlane.blyy.ui.components.BlyySegmentOption
import com.azurlane.blyy.ui.components.DrawerMenuItem
import com.azurlane.blyy.ui.components.drawerMenuItems
import com.azurlane.blyy.viewmodel.ArchiveType
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.Card as MiuixCardView
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator as MiuixProgress
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults as MiuixProgressDefaults
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRowDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.glassShadow
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.edgeStroke
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Error1
import top.yukonga.miuix.kmp.icon.symbol.Forward
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.ListView
import top.yukonga.miuix.kmp.icon.symbol.Menu
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 标记当前内容位于 Miuix 分组 Card 中，卡片内的设置行不再重复绘制外壳。 */
val LocalMiuixGrouped = staticCompositionLocalOf { false }

/**
 * 悬浮玻璃底栏为顶部页面内容预留的底部留白（含导航手势/三键区与胶囊呼吸间距）。
 * 只有显示底栏的三个一级入口消费它；其余页面底栏隐藏，读取为 0dp。
 */
val LocalMiuixBottomClearance = compositionLocalOf { 0.dp }

/** 玻璃顶栏采样所需的页面级 backdrop；只在 MiuixGlassScreenScaffold 的覆盖层子树中提供。 */
val LocalMiuixTopBarBackdrop = compositionLocalOf<Backdrop?> { null }

/** 与页面唯一垂直滚动 owner 绑定的 MiuixScrollBehavior；驱动 GlassTopAppBar 渐进模糊与收缩。 */
val LocalMiuixTopBarScrollBehavior = compositionLocalOf<ScrollBehavior?> { null }

@Composable
fun MiuixScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    // Miuix 页面底色使用 surface（亮色 #F7F7F7 / 深色 #000），与 surfaceContainer 卡片形成分组层次
    Box(modifier = modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface)) {
        content()
    }
}

@Composable
fun MiuixTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onMenuClick: (() -> Unit)? = null,
    onBackClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: @Composable () -> Unit = {}
) {
    val c = MiuixTheme.colorScheme
    val backIcon = remember { MiuixIcons.Symbol.Back.toImageVector() }
    val menuIcon = remember { MiuixIcons.Symbol.Menu.toImageVector() }
    val topBarBackdrop = LocalMiuixTopBarBackdrop.current
    val topBarScrollBehavior = LocalMiuixTopBarScrollBehavior.current
    // 标题+副标题在 52dp 紧凑栏内垂直居中：1.3× 可容纳，再大只保留标题，避免顶部被裁切。
    val accessibleSubtitle = if (LocalDensity.current.fontScale <= 1.3f) subtitle.orEmpty() else ""
    if (topBarBackdrop != null && topBarScrollBehavior != null) {
        // 官方 GlassTopAppBar 显式滚动状态重载（与船坞顶栏同一标准）：
        // 内容进入顶栏下方（contentOffset < 0）或越界回弹时显示渐进模糊带；
        // 页面内容录制在 backdrop 里，顶栏是录制层外的覆盖层，模糊带只采样其下方真实滚动内容。
        val isContentScrolled by remember(topBarScrollBehavior) {
            derivedStateOf {
                val state = topBarScrollBehavior.state
                state.contentOffset < -1f || state.overscrollOffset < -1f
            }
        }
        GlassTopAppBar(
            title = title,
            subtitle = accessibleSubtitle,
            modifier = modifier,
            expandable = false,
            progressiveBlur = true,
            backdrop = topBarBackdrop,
            scrollBehavior = topBarScrollBehavior,
            isContentScrolled = isContentScrolled,
            // 使用官方默认渐雾带：渐隐从底边内侧开始，并向顶栏下方延伸 BandOverhang，
            // 随实测标题/副标题高度自适应，不在本组件里自造第二套渐变。
            defaultWindowInsetsPadding = true,
            navigationIcon = {
                when {
                    onBackClick != null -> {
                        GlassIconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = backIcon,
                                contentDescription = "返回",
                                tint = c.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    onMenuClick != null -> {
                        GlassIconButton(onClick = onMenuClick) {
                            Icon(
                                imageVector = menuIcon,
                                contentDescription = "菜单",
                                tint = c.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            },
            actions = actions,
            // 官方 GlassTopAppBar bottomContent：搜索栏/筛选条/标签行进入顶栏头部，
            // 渐进模糊带会按 bottomContent 高度自动调整渐隐起点，页面内容从整个头部下方滚入。
            bottomContent = bottomContent
        )
        return
    }
    Column(modifier = modifier.fillMaxWidth()) {
        SmallTopAppBar(
            title = title,
            subtitle = accessibleSubtitle,
            modifier = Modifier.fillMaxWidth(),
            color = c.surface,
            titleColor = c.onSurface,
            subtitleColor = c.onSurfaceVariantSummary,
            defaultWindowInsetsPadding = true,
            navigationIcon = {
                when {
                    onBackClick != null -> {
                        IconButton(
                            onClick = onBackClick,
                            minWidth = 48.dp,
                            minHeight = 48.dp
                        ) {
                            Icon(
                                imageVector = backIcon,
                                contentDescription = "返回",
                                tint = c.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    onMenuClick != null -> {
                        IconButton(
                            onClick = onMenuClick,
                            minWidth = 48.dp,
                            minHeight = 48.dp
                        ) {
                            Icon(
                                imageVector = menuIcon,
                                contentDescription = "菜单",
                                tint = c.onSurface,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            },
            actions = actions
        )
        bottomContent()
    }
}

/**
 * Miuix 渐雾顶栏页面骨架：内容层先绘制并录制到局部 backdrop，顶栏覆盖在其上。
 * 页面内容因此可以滚动到顶栏下方被渐进模糊，顶栏自身绝不进入采样层。
 * content 收到的是“初始内容内边距”（含实测顶栏高度），应作为列表的 contentPadding 使用，
 * 而不是把整个列表用 padding() 包在顶栏下方，否则滚动内容无法经过模糊带。
 */
@Composable
fun MiuixGlassScreenScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit,
    floatingBottomInset: Dp = 0.dp,
    containerColor: Color = MiuixTheme.colorScheme.surface,
    underlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val c = MiuixTheme.colorScheme
    val backdrop = rememberLayerBackdrop()
    val scrollBehavior = MiuixScrollBehavior()
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topBarHeight = if (topBarHeightPx > 0) {
        with(density) { topBarHeightPx.toDp() }
    } else {
        statusTop + 64.dp
    }
    Box(modifier = modifier.fillMaxSize().background(containerColor)) {
        // 录制层：内容全屏延伸到顶栏下方；顶栏在兄弟层，不会进入采样源。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(containerColor)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
        ) {
            // 自定义底图（聊天背景、相机底图等）录制在内容层最底部，同样参与顶栏渐进模糊采样。
            underlay()
            content(
                PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = topBarHeight + 4.dp,
                    bottom = floatingBottomInset + 20.dp
                )
            )
        }
        // 顶栏覆盖层：官方 GlassTopAppBar 读取上面录制的 backdrop，绘制渐进模糊带。
        // 只给顶栏子树提供 backdrop/scrollBehavior，避免页面深层再出现的顶栏意外复用同一采样源。
        CompositionLocalProvider(
            LocalMiuixTopBarBackdrop provides backdrop,
            LocalMiuixTopBarScrollBehavior provides scrollBehavior
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .onSizeChanged { topBarHeightPx = it.height }
            ) {
                topBar()
            }
        }
    }
}

@Composable
fun MiuixPanel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val c = MiuixTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = c.surfaceContainer,
        contentColor = c.onSurfaceContainer
    ) {
        content()
    }
}

@Composable
fun MiuixPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    top.yukonga.miuix.kmp.basic.Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = 16.dp,
        minWidth = 64.dp,
        minHeight = 48.dp,
        colors = ButtonDefaults.buttonColorsPrimary(),
        insideMargin = PaddingValues(horizontal = 22.dp, vertical = 11.dp)
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = MiuixTheme.textStyles.button, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun MiuixSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    top.yukonga.miuix.kmp.basic.Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = 16.dp,
        minWidth = 64.dp,
        minHeight = 48.dp,
        // 使用官方次级按钮默认色：secondaryVariant / onSecondaryVariant，
        // 禁用态也是官方 disabledSecondaryVariant / disabledOnSecondaryVariant。
        // 之前误用 secondaryContainer / onSecondaryContainer（#A9A9A9 灰字配 #F0F0F0 灰底）导致按钮发灰不可读。
        colors = ButtonDefaults.buttonColors(),
        insideMargin = PaddingValues(horizontal = 20.dp, vertical = 11.dp)
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = MiuixTheme.textStyles.button, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun MiuixChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MiuixTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(50),
        color = if (selected) c.primary else c.surfaceContainerHigh,
        contentColor = if (selected) c.onPrimary else c.onSurface
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, style = MiuixTheme.textStyles.footnote1, maxLines = 1)
        }
    }
}

@Composable
fun MiuixEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val c = MiuixTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.size(64.dp).background(c.secondaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, Modifier.size(30.dp), tint = c.primary)
        }
        Text(
            text = title,
            style = MiuixTheme.textStyles.title4,
            color = c.onSurface,
            textAlign = TextAlign.Center
        )
        if (description.isNotBlank()) {
            Text(
                text = description,
                style = MiuixTheme.textStyles.body2,
                color = c.onSurfaceVariantSummary,
                textAlign = TextAlign.Center
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(2.dp))
            MiuixPrimaryButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun MiuixErrorState(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    val c = MiuixTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = c.errorContainer,
        contentColor = c.onErrorContainer
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 深色 Monet 下 error 本身偏暗，错误卡片内图标与正文统一用 onErrorContainer，保证可读
            Icon(
                miuixSymbolFor(remember { MiuixIcons.Symbol.Error1.toImageVector() }),
                null,
                Modifier.size(28.dp),
                tint = c.onErrorContainer
            )
            Text(message, style = MiuixTheme.textStyles.body2, color = c.onErrorContainer, textAlign = TextAlign.Center)
            if (onRetry != null) {
                MiuixSecondaryButton(text = "重试", onClick = onRetry)
            }
        }
    }
}

@Composable
fun MiuixLoadingState(
    message: String = "加载中...",
    modifier: Modifier = Modifier
) {
    val c = MiuixTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MiuixProgress(
            modifier = Modifier.size(32.dp),
            progress = null,
            colors = MiuixProgressDefaults.progressIndicatorColors(
                foregroundColor = c.primary,
                backgroundColor = c.secondaryContainer
            )
        )
        Text(message, style = MiuixTheme.textStyles.body2, color = c.onBackgroundVariant)
    }
}

@Composable
fun MiuixIconBadge(icon: ImageVector, tint: Color) {
    val c = MiuixTheme.colorScheme
    Box(
        modifier = Modifier.size(36.dp).background(c.secondaryContainer, RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = tint)
    }
}

@Composable
fun MiuixSettingsRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    asCard: Boolean = true
) {
    val grouped = LocalMiuixGrouped.current
    val c = MiuixTheme.colorScheme
    val row = @Composable {
        SwitchPreference(
            checked = checked,
            onCheckedChange = onCheckedChange,
            title = title,
            summary = description,
            titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
            summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
            startAction = { MiuixIconBadge(icon, if (checked) c.primary else c.onSurfaceVariantSummary) },
            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
        )
    }
    when {
        grouped -> row()
        asCard -> MiuixCardView(
            modifier = modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            insideMargin = PaddingValues(0.dp),
            colors = MiuixCardDefaults.defaultColors()
        ) { row() }
        else -> Box(modifier = modifier.fillMaxWidth()) { row() }
    }
}

@Composable
fun MiuixListItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    asCard: Boolean = false
) {
    val grouped = LocalMiuixGrouped.current
    val c = MiuixTheme.colorScheme
    val row = @Composable {
        BasicComponent(
            modifier = Modifier.fillMaxWidth(),
            title = title,
            summary = subtitle,
            titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
            summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
            startAction = leadingIcon?.let { { MiuixIconBadge(it, c.primary) } },
            endActions = trailingIcon?.let { icon ->
                {
                    Icon(icon, null, Modifier.size(20.dp), tint = c.onSurfaceVariantActions)
                }
            },
            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            onClick = onClick,
            enabled = onClick != null || leadingIcon == null
        )
    }
    when {
        grouped -> row()
        asCard -> MiuixCardView(
            modifier = modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            insideMargin = PaddingValues(0.dp),
            colors = MiuixCardDefaults.defaultColors()
        ) { row() }
        else -> Box(modifier = modifier.fillMaxWidth()) { row() }
    }
}

@Composable
fun MiuixSectionPanel(
    title: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SmallTitle(
            text = title,
            // 官方 SmallTitle 相对卡片边缩进 16dp（页 gutter 12dp + 16dp = 28dp 文字起点），
            // 垂直沿用官方 8dp；此前 4dp 起始/4dp 纵距偏离 Miuix 规范。
            modifier = Modifier.padding(start = 16.dp),
            insideMargin = PaddingValues(vertical = 8.dp)
        )
        CompositionLocalProvider(LocalMiuixGrouped provides true) {
            MiuixCardView(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(0.dp),
                colors = MiuixCardDefaults.defaultColors()
            ) {
                Column(verticalArrangement = Arrangement.Center) { content() }
            }
        }
    }
}

@Composable
fun MiuixTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    TabRow(
        tabs = tabs,
        selectedTabIndex = selectedIndex,
        onTabSelected = onTabSelected,
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * 透明渐进模糊分段标签轨道（miuix-blur 官方 `progressiveTextureBlur`）。
 *
 * 视觉上对应官方 `GlassTopAppBar` 的渐进模糊带：顶部模糊满强度、底部过渡到清晰，
 * 胶囊本身只叠加随模糊淡出的表面色层、官方玻璃描边与投影，不绘制任何不透明轨道，
 * 内容滚动到顶栏下方时可透出模糊的卡片画面；选中指示器、标签与拖动手势仍由官方
 * `GlassSegmentedTabRow` 承担（关闭其自带材质，避免 actionBarMask 把轨道洗成实白）。
 *
 * 仅用于已有页面级 backdrop 的玻璃顶栏 `bottomContent` / 玻璃容器内；无 backdrop 的
 * 普通页面（或 API<33 无 RuntimeShader）仍应使用 [MiuixTabRow] 或官方实底降级。
 */
@Composable
fun MiuixProgressiveGlassTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier
) {
    val c = MiuixTheme.colorScheme
    val isDark = c.background.luminance() < 0.5f
    val height = GlassSegmentedTabRowDefaults.Height
    val trackShape = remember(height) { GlassShape(height / 2, smoothing = 0f) }
    // curve > 1：模糊半径在胶囊大部分高度保持满强度，仅靠近底边时渐进衰减到清晰，
    // 既保证标签可读的磨砂底，又保留顶栏同向的渐进模糊尾部。
    val gradient = remember { ProgressiveBlur.Top.copy(curve = 3.2f) }
    val blurColors = BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(
                color = c.surfaceContainer.copy(alpha = if (isDark) 0.46f else 0.56f),
                mode = BlurBlendMode.SrcOver
            )
        )
    )
    Box(
        modifier = modifier
            .height(height)
            .glassShadow(trackShape, GlassShadows.Float)
            .progressiveTextureBlur(
                backdrop = backdrop,
                shape = trackShape,
                blurRadius = 64f,
                gradient = gradient,
                colors = blurColors
            )
            .edgeStroke(
                shape = trackShape,
                stroke = GlassEdgeStrokes.forTheme(
                    isDark = isDark,
                    light = GlassEdgeStrokes.MiddleLight,
                    dark = GlassEdgeStrokes.MiddleDark
                )
            )
    ) {
        GlassSegmentedTabRow(
            tabs = tabs,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
            // 关闭官方自带材质/轨道：玻璃底由外层渐进模糊提供，避免不透明白色覆盖。
            surfaceAlpha = 0f,
            trackColor = Color.Transparent,
            stroke = null,
            shadow = null,
            material = null
        )
    }
}

@Suppress("DEPRECATION") // Miuix 0.9.5-rc06 官方 InputField 同样以 BasicTextField(value) 实现胶囊输入；保留兼容封装。
@Composable
fun MiuixSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "搜索",
    onClear: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null
) {
    val c = MiuixTheme.colorScheme
    val searchIcon = remember { MiuixIcons.Symbol.Search.toImageVector() }
    val clearIcon = remember { MiuixIcons.Symbol.Close1.toImageVector() }
    Surface(
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(16.dp),
        color = c.surfaceContainer,
        contentColor = c.onSurface
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(searchIcon, null, Modifier.size(20.dp), tint = c.onBackgroundVariant)
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(placeholder, style = MiuixTheme.textStyles.body1, color = c.onBackgroundVariant.let { it.copy(alpha = 0.72f) })
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = MiuixTheme.textStyles.body1.copy(color = c.onSurface),
                    cursorBrush = SolidColor(c.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() })
                )
            }
            if (query.isNotEmpty() && onClear != null) {
                IconButton(onClick = onClear, minWidth = 48.dp, minHeight = 48.dp) {
                    Icon(clearIcon, "清除", Modifier.size(20.dp), tint = c.onSurfaceVariantActions)
                }
            }
        }
    }
}

@Composable
fun <T> MiuixSegmentedControl(
    options: List<BlyySegmentOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MiuixTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = c.secondaryVariant,
        contentColor = c.onSecondaryVariant
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                val isSelected = option.value == selected
                Surface(
                    onClick = { onSelect(option.value) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) c.primary else Color.Transparent,
                    contentColor = if (isSelected) c.onPrimary else c.onSecondaryVariant
                ) {
                    Row(
                        modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (option.icon != null) {
                            Icon(option.icon, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = option.label,
                            style = MiuixTheme.textStyles.footnote1,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Miuix 一级导航：官方 GlassNavigationBar。
 *
 * - `backdrop` 由根节点对页面内容录制；此组件必须作为录制层兄弟节点放在其外侧，
 *   因此玻璃自己不会进入采样源。
 * - 三个一级入口直接复用真实路由（home / gallery / miuix_menu），选中指示器的弹性
 *   移动、按住拖动切换、按压缩放和浅色/深色材质均由官方组件负责。
 * - `visible=false` 时组件自己做收拢/模糊退场；调用方不要用 if 把它从组合树移除，
 *   否则切换详情页时无法播完退场动画。
 */
@Composable
fun MiuixRootNavigationBar(
    currentRoute: String?,
    galleryLabel: String,
    backdrop: Backdrop?,
    visible: Boolean = true,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val routes = remember { listOf("home", "gallery", "miuix_menu") }
    val labels = remember(galleryLabel) { listOf("后宅", galleryLabel, "菜单") }
    val icons = remember {
        listOf(
            MiuixIcons.Symbol.HomeScreen.toImageVector(),
            MiuixIcons.Symbol.ListView.toImageVector(),
            MiuixIcons.Symbol.Menu.toImageVector()
        )
    }
    val items = remember(galleryLabel) {
        routes.indices.map { index ->
            GlassNavigationItem(
                icon = icons[index],
                label = labels[index],
                contentDescription = labels[index]
            )
        }
    }
    val routeVisible = currentRoute in routes
    val selectedIndex = when (currentRoute) {
        "gallery" -> 1
        "miuix_menu" -> 2
        else -> 0
    }
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        GlassNavigationBar(
            items = items,
            selectedIndex = selectedIndex,
            onSelect = { onNavigate(routes[it]) },
            backdrop = backdrop,
            visible = visible && routeVisible,
            defaultWindowInsetsPadding = true,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
        )
    }
}

@Composable
fun MiuixMenuSheet(
    show: Boolean,
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit
) {
    val c = MiuixTheme.colorScheme
    val arrowIcon = remember { MiuixIcons.Symbol.Forward.toImageVector() }
    val menuItems = drawerMenuItems()
    val grouped = remember(menuItems) { menuItems.groupBy { it.group } }
    OverlayBottomSheet(
        show = show,
        title = "玩法菜单",
        backgroundColor = c.surface,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        cornerRadius = 24.dp,
        defaultWindowInsetsPadding = true
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            grouped.forEach { (group, entries) ->
                item(key = "title_$group") {
                    SmallTitle(
                        text = group,
                        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
                        insideMargin = PaddingValues(top = 4.dp, bottom = 2.dp)
                    )
                }
                item(key = "card_$group") {
                    MiuixCardView(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 16.dp,
                        insideMargin = PaddingValues(0.dp),
                        colors = MiuixCardDefaults.defaultColors()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            entries.forEachIndexed { index, item: DrawerMenuItem ->
                                val selected = currentRoute == item.route
                                BasicComponent(
                                    modifier = Modifier.fillMaxWidth(),
                                    title = item.label,
                                    summary = item.description,
                                    titleColor = BasicComponentDefaults.titleColor(
                                        color = if (selected) c.primary else c.onSurfaceContainer
                                    ),
                                    summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                                    startAction = {
                                        Box(
                                            modifier = Modifier.size(36.dp).background(
                                                if (selected) c.primaryContainer else c.secondaryContainer,
                                                RoundedCornerShape(11.dp)
                                            ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = miuixSymbolFor(item.icon),
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                                tint = if (selected) c.onPrimaryContainer else c.primary
                                            )
                                        }
                                    },
                                    endActions = {
                                        Icon(
                                            imageVector = arrowIcon,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = c.onSurfaceVariantActions
                                        )
                                    },
                                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    onClick = { onNavigate(item.route) }
                                )
                                if (index != entries.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                                        color = c.dividerLine
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 设置页「档案切换按钮」在 Miuix 下使用底部面板，避免横屏/大字体时塞进窄弹窗裁切内容。 */
@Composable
fun MiuixArchiveSwitcherSheet(
    visibleTabs: Set<ArchiveType>,
    onToggle: (ArchiveType, Boolean) -> Unit,
    onShowAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = MiuixTheme.colorScheme
    val allSelected = ArchiveType.switcherOrder.all { it in visibleTabs }
    var visible by remember { mutableStateOf(true) }
    OverlayBottomSheet(
        show = visible,
        title = "档案切换按钮",
        backgroundColor = c.surface,
        onDismissRequest = { visible = false },
        onDismissFinished = onDismiss,
        cornerRadius = 24.dp,
        defaultWindowInsetsPadding = true
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "选择要保留在船坞顶栏的切换按钮，选择会立即生效。全部关闭后，顶栏会隐藏切换器。",
                style = MiuixTheme.textStyles.body2,
                color = c.onSurfaceVariantSummary
            )
            ArchiveType.switcherOrder.forEach { type ->
                val checked = type in visibleTabs
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (checked) c.primaryContainer.copy(alpha = 0.55f) else c.surfaceContainer,
                    contentColor = c.onSurface
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(type.galleryTitle, style = MiuixTheme.textStyles.title4, color = c.onSurface)
                            Text(
                                text = "顶栏按钮「${type.switcherLabel}」",
                                style = MiuixTheme.textStyles.footnote1,
                                color = c.onSurfaceVariantSummary
                            )
                        }
                        MiuixSwitch(
                            checked = checked,
                            onCheckedChange = { onToggle(type, it) }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiuixButton(
                    onClick = onShowAll,
                    enabled = !allSelected,
                    minHeight = 48.dp,
                    colors = ButtonDefaults.buttonColors()
                ) {
                    Text("全部显示", style = MiuixTheme.textStyles.button)
                }
                MiuixButton(
                    onClick = { visible = false },
                    minHeight = 48.dp,
                    colors = ButtonDefaults.buttonColorsPrimary()
                ) {
                    Text("完成", style = MiuixTheme.textStyles.button, color = c.onPrimary)
                }
            }
        }
    }
}
