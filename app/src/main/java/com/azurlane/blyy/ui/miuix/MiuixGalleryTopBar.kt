package com.azurlane.blyy.ui.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.azurlane.blyy.ui.components.BlyyTopBar
import com.azurlane.blyy.viewmodel.ArchiveType
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Filter
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 船坞玻璃控件统一 16dp 圆角，与 Miuix 搜索框/卡片的连续圆角语言一致。 */
private val GalleryControlShape = GlassShape(16.dp)

/**
 * Miuix 船坞顶栏：官方 GlassTopAppBar（标题/副标题 + 渐进模糊底带）+ 玻璃搜索框 + 玻璃筛选按钮 +
 * GlassSegmentedTabRow 档案切换。
 *
 * 顶栏作为内容录制层之外的覆盖层：`backdrop` 只采样列表，玻璃控件采样同一份 backdrop，因此不会自采样。
 * `isContentScrolled` 由 GalleryScreen 的 LazyGridState 显式提供，只驱动顶栏底带与按钮材质；
 * 搜索、筛选与分段标签始终使用玻璃材质，静止在顶部时也是完整玻璃态，不会退回平铺实底。
 *
 * 顶栏的上滑/淡入动画由 GalleryScreen 的 graphicsLayer 驱动；这里的 onSizeChanged 只负责把实测高度
 * 回传给网格 contentPadding 与隐藏位移。
 */
@Composable
internal fun MiuixGalleryTopBar(
    title: String,
    totalCount: Int,
    filteredCount: Int,
    searchInput: String,
    onSearchInputChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    suggestions: List<String>,
    onSuggestionClick: (String) -> Unit,
    onFilterClick: () -> Unit,
    activeFilterCount: Int,
    archiveType: ArchiveType,
    onSwitchArchive: (ArchiveType) -> Unit,
    visibleArchiveTabs: Set<ArchiveType>?,
    isSearchFocused: Boolean,
    onSearchFocusChange: (Boolean) -> Unit,
    searchFocusRequester: FocusRequester,
    onHeaderHeightChanged: (Int) -> Unit,
    backdrop: Backdrop? = null,
    isContentScrolled: Boolean = false
) {
    val visible = visibleArchiveTabs ?: ArchiveType.defaultSwitcherTabs
    val tabs = ArchiveType.switcherOrder.filter { it in visible }
    val subtitle = "共 $filteredCount 位 · 全部 $totalCount 位"
    // Miuix 紧凑顶栏的标题组在 52dp 内垂直居中：1.3× 仍可容纳标题+副标题，再大就会从
    // 顶部溢出被裁切。无障碍大字号下只保留标题，计数仍可由搜索/筛选结果感知。
    val accessibleSubtitle = if (LocalDensity.current.fontScale <= 1.3f) subtitle else ""
    val showSuggestions = isSearchFocused && searchInput.isNotBlank() && suggestions.isNotEmpty()

    // 建议面板是覆盖在列表之上的临时内容，不参与网格顶部内边距/顶栏隐藏距离的结算；
    // 否则每输入一个字、建议条数变化都会让网格整体跳动。只上报“无建议时”的稳定栏高。
    var baseHeaderHeightPx by remember { mutableIntStateOf(0) }
    val reportHeaderHeight: (Int) -> Unit = { height ->
        if (height > 0) {
            if (!showSuggestions) {
                if (baseHeaderHeightPx != height) {
                    baseHeaderHeightPx = height
                    onHeaderHeightChanged(height)
                }
            } else if (baseHeaderHeightPx == 0) {
                onHeaderHeightChanged(height)
            }
        }
    }

    if (backdrop != null) {
        Box(modifier = Modifier.fillMaxWidth().onSizeChanged { reportHeaderHeight(it.height) }) {
            // 显式 isContentScrolled 重载：底带、按钮材质与背景显隐都跟随真实重叠状态，
            // 不依赖 ScrollBehavior 是否收到 nestedScroll 事件（船坞的滚动 owner 是 LazyVerticalGrid）。
            GlassTopAppBar(
                title = title,
                subtitle = accessibleSubtitle,
                backdrop = backdrop,
                progressiveBlur = true,
                isContentScrolled = isContentScrolled,
                expandable = false,
                // 横向安全区已由 GalleryScreen 外层的 AdaptiveScreenBackground 统一消费，
                // 这里关闭默认横向 inset（顶部状态栏 inset 仍由 GlassTopAppBar 始终添加），避免双重留白。
                defaultWindowInsetsPadding = false,
                bottomContent = {
                    GalleryHeaderBody(
                        searchInput = searchInput,
                        onSearchInputChange = onSearchInputChange,
                        onSubmitSearch = onSubmitSearch,
                        suggestions = suggestions,
                        onSuggestionClick = onSuggestionClick,
                        onFilterClick = onFilterClick,
                        activeFilterCount = activeFilterCount,
                        tabs = tabs,
                        archiveType = archiveType,
                        onSwitchArchive = onSwitchArchive,
                        onSearchFocusChange = onSearchFocusChange,
                        searchFocusRequester = searchFocusRequester,
                        showSuggestions = showSuggestions,
                        backdrop = backdrop
                    )
                }
            )
        }
    } else {
        // 预览/无采样源的降级路径：保留相同的控件顺序与动画接口，只是不使用玻璃材质。
        Column(modifier = Modifier.fillMaxWidth().onSizeChanged { reportHeaderHeight(it.height) }) {
            BlyyTopBar(title = title, subtitle = accessibleSubtitle)
            GalleryHeaderBody(
                searchInput = searchInput,
                onSearchInputChange = onSearchInputChange,
                onSubmitSearch = onSubmitSearch,
                suggestions = suggestions,
                onSuggestionClick = onSuggestionClick,
                onFilterClick = onFilterClick,
                activeFilterCount = activeFilterCount,
                tabs = tabs,
                archiveType = archiveType,
                onSwitchArchive = onSwitchArchive,
                onSearchFocusChange = onSearchFocusChange,
                searchFocusRequester = searchFocusRequester,
                showSuggestions = showSuggestions,
                backdrop = null
            )
        }
    }
}

@Composable
private fun GalleryHeaderBody(
    searchInput: String,
    onSearchInputChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    suggestions: List<String>,
    onSuggestionClick: (String) -> Unit,
    onFilterClick: () -> Unit,
    activeFilterCount: Int,
    tabs: List<ArchiveType>,
    archiveType: ArchiveType,
    onSwitchArchive: (ArchiveType) -> Unit,
    onSearchFocusChange: (Boolean) -> Unit,
    searchFocusRequester: FocusRequester,
    showSuggestions: Boolean,
    backdrop: Backdrop?
) {
    val c = MiuixTheme.colorScheme
    val searchIcon = remember { MiuixIcons.Symbol.Search.toImageVector() }

    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GalleryGlassSearchField(
                query = searchInput,
                onQueryChange = onSearchInputChange,
                placeholder = "搜索${archiveType.subjectLabel}",
                onClear = { onSearchInputChange("") },
                // 键盘搜索键提交必须与旧主题一致：写历史、收键盘、清焦点均由原回调处理。
                onSearch = { onSubmitSearch(searchInput) },
                searchFocusRequester = searchFocusRequester,
                onSearchFocusChange = onSearchFocusChange,
                backdrop = backdrop,
                modifier = Modifier.weight(1f)
            )
            GalleryFilterButton(
                activeFilterCount = activeFilterCount,
                onClick = onFilterClick,
                backdrop = backdrop
            )
        }
        if (tabs.size > 1) {
            val labels = tabs.map { it.switcherLabel }
            val selectedIndex = tabs.indexOf(archiveType).coerceAtLeast(0)
            if (backdrop != null) {
                if (isRuntimeShaderSupported()) {
                    // 透明渐进模糊轨道：不再铺官方默认的不透明白色 trackColor/actionBarMask，
                    // 改用 miuix-blur 官方 progressiveTextureBlur（与顶栏渐进模糊带同向：顶部满强度、底部渐清），
                    // 内层官方 GlassSegmentedTabRow 只保留指示器/标签/拖动交互。
                    MiuixProgressiveGlassTabs(
                        tabs = labels,
                        selectedIndex = selectedIndex,
                        onSelect = { index -> onSwitchArchive(tabs[index]) },
                        backdrop = backdrop,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                    )
                } else {
                    // API<33 无 RuntimeShader：走官方 GlassSegmentedTabRow 自带实底降级。
                    GlassSegmentedTabRow(
                        tabs = labels,
                        selectedIndex = selectedIndex,
                        onSelect = { index -> onSwitchArchive(tabs[index]) },
                        backdrop = backdrop,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        surfaceAlpha = 1f
                    )
                }
            } else {
                MiuixTabRow(
                    tabs = labels,
                    selectedIndex = selectedIndex,
                    onTabSelected = { index -> onSwitchArchive(tabs[index]) },
                    modifier = Modifier.padding(horizontal = 0.dp)
                )
            }
        }
        if (showSuggestions) {
            GalleryGlassSurface(
                backdrop = backdrop,
                shape = GalleryControlShape,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    suggestions.forEach { suggestion ->
                        BasicComponent(
                            modifier = Modifier.fillMaxWidth(),
                            title = suggestion,
                            titleColor = BasicComponentDefaults.titleColor(color = c.onSurface),
                            summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                            startAction = { Icon(searchIcon, null, Modifier.size(18.dp), tint = c.primary) },
                            insideMargin = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            onClick = { onSuggestionClick(suggestion) }
                        )
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION") // 与 MiuixSearchBar 相同：rc06 官方 InputField 仍以 BasicTextField(value) 兼容单行搜索输入。
@Composable
private fun GalleryGlassSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    onClear: () -> Unit,
    onSearch: () -> Unit,
    searchFocusRequester: FocusRequester,
    onSearchFocusChange: (Boolean) -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier
) {
    val c = MiuixTheme.colorScheme
    val searchIcon = remember { MiuixIcons.Symbol.Search.toImageVector() }
    val clearIcon = remember { MiuixIcons.Symbol.Close1.toImageVector() }
    GalleryGlassSurface(
        backdrop = backdrop,
        shape = GalleryControlShape,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(searchIcon, null, Modifier.size(20.dp), tint = c.onBackgroundVariant)
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MiuixTheme.textStyles.body1,
                        color = c.onBackgroundVariant.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    // 把聚焦状态回传船坞页：聚焦期间顶栏不隐藏、点空白遮罩可收起建议。
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocusRequester)
                        .onFocusChanged { onSearchFocusChange(it.isFocused) },
                    singleLine = true,
                    textStyle = MiuixTheme.textStyles.body1.copy(color = c.onSurface),
                    cursorBrush = SolidColor(c.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() })
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = onClear, minWidth = 48.dp, minHeight = 48.dp) {
                    Icon(clearIcon, "清除", Modifier.size(20.dp), tint = c.onSurfaceVariantActions)
                }
            }
        }
    }
}

@Composable
private fun GalleryFilterButton(
    activeFilterCount: Int,
    onClick: () -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier
) {
    val c = MiuixTheme.colorScheme
    val active = activeFilterCount > 0
    val filterIcon = remember { MiuixIcons.Symbol.Filter.toImageVector() }
    val label = if (active) "筛选 $activeFilterCount" else "筛选"
    val contentColor = if (active) c.primary else c.onSurface
    GalleryGlassSurface(
        backdrop = backdrop,
        shape = GalleryControlShape,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .semantics {
                    contentDescription = if (active) "筛选，已启用 $activeFilterCount 项" else "筛选"
                },
            shape = GalleryControlShape,
            color = Color.Transparent,
            contentColor = contentColor
        ) {
            Row(
                modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(filterIcon, null, Modifier.size(20.dp))
                Text(
                    text = label,
                    style = MiuixTheme.textStyles.footnote1,
                    color = contentColor,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 船坞玻璃控件外壳：有可用 backdrop 时走官方 glassPanel 的薄玻璃材质（无折射，适合栏内控件），
 * 否则/API<33 时退回 surfaceContainer 实体填充，保证搜索与筛选始终可读、可点。
 */
@Composable
private fun GalleryGlassSurface(
    backdrop: Backdrop?,
    shape: GlassShape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val c = MiuixTheme.colorScheme
    val isDark = c.background.luminance() < 0.5f
    Box(
        modifier = modifier.glassPanel(
            backdrop = backdrop,
            shape = shape,
            material = GlassMaterials.puredThinGlass(isDark),
            stroke = GlassEdgeStrokes.forTheme(
                isDark = isDark,
                light = GlassEdgeStrokes.SmallLight,
                dark = GlassEdgeStrokes.SmallDark
            ),
            shadow = null,
            shading = false,
            fallback = Modifier.clip(shape).background(c.surfaceContainer)
        )
    ) {
        content()
    }
}
