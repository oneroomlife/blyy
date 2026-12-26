package com.azurlane.blyy.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.azurlane.blyy.ui.components.BlyyScreenScaffold
import com.azurlane.blyy.ui.components.BlyyTopBar
import com.azurlane.blyy.ui.components.drawerMenuItems
import com.azurlane.blyy.ui.miuix.LocalMiuixBottomClearance
import com.azurlane.blyy.ui.miuix.MiuixIconBadge
import com.azurlane.blyy.ui.miuix.MiuixSectionPanel
import com.azurlane.blyy.ui.miuix.miuixSymbolFor
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Miuix 一级“功能中心”页。
 *
 * 原实现把 15 个入口塞进可滚动的 OverlayBottomSheet；它需要搜索/滚动/分组阅读，属于内容型页面，
 * 因此独立为真实路由（miuix_menu）。数据仍来自共享 drawerMenuItems()，点击仍走原导航回调，
 * 只是入口从二级弹层提升为与后宅/船坞平级的一级目的地，返回手势自然回到上一 tab。
 */
@Composable
internal fun MiuixMenuScreen(
    onNavigate: (String) -> Unit
) {
    val c = MiuixTheme.colorScheme
    val menuItems = drawerMenuItems()
    val grouped = remember(menuItems) {
        menuItems.groupBy { it.group.ifBlank { "更多功能" } }
    }
    val arrowIcon = remember { MiuixIcons.Symbol.ChevronForward.toImageVector() }
    val bottomClearance = LocalMiuixBottomClearance.current

    BlyyScreenScaffold(
        topBar = {
            BlyyTopBar(
                title = "功能中心",
                subtitle = "娱乐、挑战、工具与系统"
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 8.dp,
                bottom = bottomClearance + 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            grouped.forEach { (group, entries) ->
                item(key = "menu_group_$group") {
                    MiuixSectionPanel(title = group) {
                        entries.forEachIndexed { index, item ->
                            BasicComponent(
                                modifier = Modifier.fillMaxWidth(),
                                title = item.label,
                                summary = item.description,
                                titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                                summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                                startAction = {
                                    MiuixIconBadge(
                                        icon = miuixSymbolFor(item.icon),
                                        tint = c.primary
                                    )
                                },
                                endActions = {
                                    top.yukonga.miuix.kmp.basic.Icon(
                                        imageVector = arrowIcon,
                                        contentDescription = null,
                                        modifier = Modifier.padding(start = 6.dp),
                                        tint = c.onSurfaceVariantActions
                                    )
                                },
                                insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                onClick = { onNavigate(item.route) }
                            )
                            if (index != entries.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 64.dp, end = 14.dp),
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
