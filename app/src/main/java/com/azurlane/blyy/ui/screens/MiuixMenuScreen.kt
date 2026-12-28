package com.azurlane.blyy.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.azurlane.blyy.ui.components.BlyyTopBar
import com.azurlane.blyy.ui.components.drawerMenuItems
import com.azurlane.blyy.ui.miuix.LocalMiuixBottomClearance
import com.azurlane.blyy.ui.miuix.MiuixGlassScreenScaffold
import com.azurlane.blyy.ui.miuix.MiuixIconBadge
import com.azurlane.blyy.ui.miuix.MiuixSectionPanel
import com.azurlane.blyy.ui.miuix.miuixSymbolFor
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Miuix 一级“功能中心”页。
 *
 * 原实现把 15 个入口塞进可滚动的 OverlayBottomSheet；它需要搜索/滚动/分组阅读，属于内容型页面，
 * 因此独立为真实路由（miuix_menu）。数据仍来自共享 drawerMenuItems()，点击仍走原导航回调，
 * 只是入口从二级弹层提升为与后宅/船坞平级的一级目的地，返回手势自然回到上一 tab。
 *
 * 布局对齐官方示例（MainPage/SettingsPage）：SmallTitle 外置缩进 28dp 网格、Card 内行使用
 * 官方 ArrowPreference（内置 Next 轻量箭头与按压反馈）且不加分割线、长列表挂官方 VerticalScrollBar。
 */
@OptIn(ExperimentalScrollBarApi::class)
@Composable
internal fun MiuixMenuScreen(
    onNavigate: (String) -> Unit
) {
    val c = MiuixTheme.colorScheme
    val menuItems = drawerMenuItems()
    val grouped = remember(menuItems) {
        menuItems.groupBy { it.group.ifBlank { "更多功能" } }
    }
    val bottomClearance = LocalMiuixBottomClearance.current
    val listState = rememberLazyListState()

    MiuixGlassScreenScaffold(
        topBar = {
            BlyyTopBar(
                title = "功能中心",
                subtitle = "娱乐、挑战、工具与系统"
            )
        }
    ) { padding ->
        val contentPadding = PaddingValues(
            top = padding.calculateTopPadding(),
            bottom = bottomClearance + 12.dp
        )
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                grouped.forEach { (group, entries) ->
                    item(key = "menu_group_$group") {
                        MiuixSectionPanel(title = group) {
                            entries.forEach { item ->
                                ArrowPreference(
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
                                    onClick = { onNavigate(item.route) }
                                )
                            }
                        }
                    }
                }
            }
            VerticalScrollBar(
                adapter = rememberScrollBarAdapter(listState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                trackPadding = contentPadding
            )
        }
    }
}
