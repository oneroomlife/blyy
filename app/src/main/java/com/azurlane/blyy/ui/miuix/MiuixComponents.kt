package com.azurlane.blyy.ui.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azurlane.blyy.ui.components.BlyySegmentOption
import com.azurlane.blyy.ui.Screen
import com.azurlane.blyy.ui.components.DrawerMenuItem
import com.azurlane.blyy.ui.components.drawerMenuItems
import com.azurlane.blyy.ui.theme.LocalUiStyle
import com.azurlane.blyy.ui.theme.UiStyle
import com.azurlane.blyy.viewmodel.ArchiveType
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
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 标记当前内容位于 Miuix 分组 Card 中，卡片内的设置行不再重复绘制外壳。 */
val LocalMiuixGrouped = staticCompositionLocalOf { false }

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
    actions: @Composable RowScope.() -> Unit = {}
) {
    val c = MiuixTheme.colorScheme
    val backIcon = remember { MiuixIcons.Symbol.Back.toImageVector() }
    SmallTopAppBar(
        title = title,
        subtitle = subtitle.orEmpty(),
        modifier = modifier,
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
                            imageVector = Icons.Default.Menu,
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
    val c = MiuixTheme.colorScheme
    top.yukonga.miuix.kmp.basic.Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = 16.dp,
        minWidth = 64.dp,
        minHeight = 48.dp,
        colors = ButtonDefaults.buttonColors(
            color = c.secondaryContainer,
            contentColor = c.onSecondaryContainer,
            disabledColor = c.disabledSecondary,
            disabledContentColor = c.disabledOnSecondary
        ),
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
            Icon(Icons.Rounded.Warning, null, Modifier.size(28.dp), tint = c.onErrorContainer)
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
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SmallTitle(
            text = title,
            modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            insideMargin = PaddingValues(vertical = 4.dp)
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

@Composable
fun MiuixSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "搜索",
    onClear: (() -> Unit)? = null
) {
    val c = MiuixTheme.colorScheme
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
            Icon(Icons.Rounded.Search, null, Modifier.size(20.dp), tint = c.onBackgroundVariant)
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
                    cursorBrush = SolidColor(c.primary)
                )
            }
            if (query.isNotEmpty() && onClear != null) {
                IconButton(onClick = onClear, minWidth = 48.dp, minHeight = 48.dp) {
                    Icon(Icons.Rounded.Close, "清除", Modifier.size(20.dp), tint = c.onSurfaceVariantActions)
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
        color = c.secondaryContainer,
        contentColor = c.onSecondaryContainer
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
                    contentColor = if (isSelected) c.onPrimary else c.onSecondaryContainer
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

@Composable
fun MiuixRootNavigationBar(
    screens: List<Screen>,
    currentDestination: NavDestination?,
    galleryLabel: String,
    onNavigate: (String) -> Unit,
    onOpenMenu: () -> Unit
) {
    val c = MiuixTheme.colorScheme
    NavigationBar(
        color = c.surface,
        showDivider = true,
        defaultWindowInsetsPadding = true
    ) {
        screens.forEach { screen ->
            val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
            val label = if (screen.route == Screen.Gallery.route) galleryLabel else screen.label
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(screen.route) },
                icon = screen.icon,
                label = label
            )
        }
        NavigationBarItem(
            selected = false,
            onClick = onOpenMenu,
            icon = Icons.Default.Menu,
            label = "菜单"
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
                                                imageVector = item.icon,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                                tint = if (selected) c.onPrimaryContainer else c.primary
                                            )
                                        }
                                    },
                                    endActions = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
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
                    colors = ButtonDefaults.buttonColors(
                        color = c.secondaryContainer,
                        contentColor = c.onSecondaryContainer,
                        disabledColor = c.disabledSecondary,
                        disabledContentColor = c.disabledOnSecondary
                    )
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
