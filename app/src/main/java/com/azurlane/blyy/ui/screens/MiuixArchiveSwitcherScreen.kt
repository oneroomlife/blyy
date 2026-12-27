package com.azurlane.blyy.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azurlane.blyy.ui.components.BlyyTopBar
import com.azurlane.blyy.ui.miuix.MiuixGlassScreenScaffold
import com.azurlane.blyy.ui.miuix.MiuixPrimaryButton
import com.azurlane.blyy.ui.miuix.MiuixSectionPanel
import com.azurlane.blyy.ui.miuix.MiuixSecondaryButton
import com.azurlane.blyy.viewmodel.ArchiveType
import com.azurlane.blyy.viewmodel.SettingsViewModel
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * “档案切换按钮”独立设置页（Miuix）。
 *
 * 三个开关 + 说明 + 批量操作原本放在窄底部面板中，横屏/1.3× 字号时需要滚动，因此提升为真实路由。
 * 复用 SettingsViewModel 的同一组 DataStore 状态与写方法，结果与旧两套主题完全一致。
 */
@Composable
internal fun MiuixArchiveSwitcherScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val saved by viewModel.visibleArchiveTabs.collectAsStateWithLifecycle()
    val visibleTabs = saved ?: ArchiveType.defaultSwitcherTabs
    val allSelected = ArchiveType.switcherOrder.all { it in visibleTabs }
    val c = MiuixTheme.colorScheme

    MiuixGlassScreenScaffold(
        topBar = {
            BlyyTopBar(
                title = "档案切换按钮",
                subtitle = "船坞顶栏显示哪些档案",
                onBackClick = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "explain") {
                Text(
                    text = "选择要保留在船坞顶栏的切换按钮，选择会立即生效。全部关闭后，顶栏会隐藏切换器。",
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    style = MiuixTheme.textStyles.body2,
                    color = c.onSurfaceVariantSummary
                )
            }
            item(key = "switches") {
                MiuixSectionPanel(title = "在顶栏显示") {
                    ArchiveType.switcherOrder.forEach { type ->
                        SwitchPreference(
                            checked = type in visibleTabs,
                            onCheckedChange = { checked -> viewModel.setArchiveTabVisible(type, checked) },
                            title = type.galleryTitle,
                            summary = "顶栏按钮「${type.switcherLabel}」",
                            titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                            summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary)
                        )
                    }
                }
            }
            item(key = "actions") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiuixSecondaryButton(
                        text = "全部显示",
                        onClick = viewModel::showAllArchiveTabs,
                        enabled = !allSelected
                    )
                    MiuixPrimaryButton(text = "完成", onClick = onBack)
                }
            }
        }
    }
}
