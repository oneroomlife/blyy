package com.azurlane.blyy.ui.miuix

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azurlane.blyy.ui.components.BlyyTopBar
import com.azurlane.blyy.viewmodel.ArchiveType
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Filter
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Miuix 画廊顶栏：居中小标题 TopAppBar + 圆角搜索栏 + 48dp 筛选按钮 + Miuix TabRow。
 * 仅替换头部外观；搜索词仍经原回调进入 GalleryViewModel，过滤与数据逻辑不变。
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
    onHeaderHeightChanged: (Int) -> Unit
) {
    val c = MiuixTheme.colorScheme
    val filterIcon = remember { MiuixIcons.Symbol.Filter.toImageVector() }
    val searchIcon = remember { MiuixIcons.Symbol.Search.toImageVector() }
    val visible = visibleArchiveTabs ?: ArchiveType.defaultSwitcherTabs
    val tabs = ArchiveType.switcherOrder.filter { it in visible }
    Column(modifier = Modifier.fillMaxWidth().onSizeChanged { onHeaderHeightChanged(it.height) }) {
        BlyyTopBar(
            title = title,
            subtitle = "共 $filteredCount 位 · 全部 $totalCount 位"
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                MiuixSearchBar(
                    query = searchInput,
                    onQueryChange = onSearchInputChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "搜索${archiveType.subjectLabel}",
                    onClear = { onSearchInputChange("") },
                    // 键盘搜索键提交必须与旧主题一致：写历史、收键盘、清焦点均由原回调处理。
                    onSearch = { onSubmitSearch(searchInput) }
                )
            }
            Surface(
                onClick = onFilterClick,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics {
                        contentDescription = if (activeFilterCount > 0) {
                            "筛选，已启用 $activeFilterCount 项"
                        } else {
                            "筛选"
                        }
                    },
                shape = RoundedCornerShape(16.dp),
                color = if (activeFilterCount > 0) c.primary else c.surfaceContainer,
                contentColor = if (activeFilterCount > 0) c.onPrimary else c.onSurface
            ) {
                Row(
                    modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(filterIcon, null, Modifier.size(20.dp))
                    if (activeFilterCount > 0) {
                        Text(
                            text = "筛选 $activeFilterCount",
                            style = MiuixTheme.textStyles.footnote1,
                            color = c.onPrimary
                        )
                    } else {
                        Text("筛选", style = MiuixTheme.textStyles.footnote1)
                    }
                }
            }
        }
        if (tabs.size > 1) {
            MiuixTabRow(
                tabs = tabs.map { it.switcherLabel },
                selectedIndex = tabs.indexOf(archiveType).coerceAtLeast(0),
                onTabSelected = { index -> onSwitchArchive(tabs[index]) },
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
        if (searchInput.isNotBlank() && suggestions.isNotEmpty()) {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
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
