package com.azurlane.blyy.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AppShortcut
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Sailing
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext
import com.azurlane.blyy.ui.components.BlyyScreenScaffold
import com.azurlane.blyy.ui.components.BlyySectionPanel
import com.azurlane.blyy.ui.components.BlyyTopBar
import com.azurlane.blyy.ui.miuix.MiuixIconBadge
import com.azurlane.blyy.ui.theme.MiuixAppearanceMode
import com.azurlane.blyy.ui.theme.UiStyle
import com.azurlane.blyy.viewmodel.ArchiveType
import com.azurlane.blyy.viewmodel.SettingsViewModel
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Miuix 主题下的设置页：与旧两套主题共享同一个 SettingsViewModel / DataStore，
 * 仅 UI 层用 SmallTitle + 分组 Card + Preference 重新组织。
 */
@Composable
internal fun MiuixSettingsScreen(
    onBack: () -> Unit,
    onNavigateToAssistantConfig: () -> Unit,
    onNavigateToJiuxinConfig: () -> Unit,
    onNavigateToAppIconSettings: () -> Unit,
    onNavigateToBackup: () -> Unit,
    viewModel: SettingsViewModel
) {
    val uiStyle by viewModel.uiStyle.collectAsStateWithLifecycle()
    val appearanceMode by viewModel.miuixAppearanceMode.collectAsStateWithLifecycle()
    val dynamicColor by viewModel.dynamicColorEnabled.collectAsStateWithLifecycle()
    val hideStatusBar by viewModel.hideStatusBar.collectAsStateWithLifecycle()
    val visibleArchiveTabs by viewModel.visibleArchiveTabs.collectAsStateWithLifecycle()
    val retainedArchiveTabs = visibleArchiveTabs ?: ArchiveType.defaultSwitcherTabs
    val autoCheckUpdate by viewModel.autoCheckUpdateEnabled.collectAsStateWithLifecycle()
    val diagnosticsInfo by viewModel.diagnosticsInfo.collectAsStateWithLifecycle()
    val exportingDiagnostics by viewModel.exportingDiagnostics.collectAsStateWithLifecycle()
    val diagnosticsMessage by viewModel.diagnosticsMessage.collectAsStateWithLifecycle()
    var showArchiveTabsDialog by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val c = MiuixTheme.colorScheme

    LaunchedEffect(Unit) { viewModel.refreshDiagnostics() }
    LaunchedEffect(diagnosticsMessage) {
        diagnosticsMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearDiagnosticsMessage()
        }
    }

    BlyyScreenScaffold(
        topBar = {
            BlyyTopBar(
                title = "设置",
                subtitle = "外观与显示偏好",
                onBackClick = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "appearance") {
                BlyySectionPanel(
                    title = "界面风格",
                    icon = Icons.Rounded.Sailing,
                    separateItems = true
                ) {
                    RadioButtonPreference(
                        title = "Miuix 主题",
                        summary = "小米澎湃风格 · 卡片分组、系统字体层级与 Monet 配色",
                        selected = uiStyle == UiStyle.MIUIX,
                        onClick = { viewModel.setUiStyle(UiStyle.MIUIX) }
                    )
                    RadioButtonPreference(
                        title = "指挥中心 UI",
                        summary = "碧蓝航线科技风 HUD 界面",
                        selected = uiStyle == UiStyle.COMMAND_CENTER,
                        onClick = { viewModel.setUiStyle(UiStyle.COMMAND_CENTER) }
                    )
                    RadioButtonPreference(
                        title = "经典 UI",
                        summary = "升级前的经典 Material 风格",
                        selected = uiStyle == UiStyle.CLASSIC,
                        onClick = { viewModel.setUiStyle(UiStyle.CLASSIC) }
                    )
                }
            }

            item(key = "display") {
                BlyySectionPanel(
                    title = "显示",
                    icon = Icons.Rounded.AutoMode,
                    separateItems = true
                ) {
                    val modeLabels = listOf("跟随系统", "浅色", "深色")
                    val modeIndex = when (appearanceMode) {
                        MiuixAppearanceMode.SYSTEM -> 0
                        MiuixAppearanceMode.LIGHT -> 1
                        MiuixAppearanceMode.DARK -> 2
                    }
                    OverlayDropdownPreference(
                        items = modeLabels,
                        selectedIndex = modeIndex,
                        title = "深浅色模式",
                        summary = if (dynamicColor) {
                            "当前：${modeLabels[modeIndex]} · Monet 动态取色跟随壁纸"
                        } else {
                            "当前：${modeLabels[modeIndex]} · 使用 Miuix 官方静态配色"
                        },
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(Icons.Rounded.AutoMode, c.primary) },
                        onSelectedIndexChange = { index ->
                            viewModel.setMiuixAppearanceMode(
                                when (index) {
                                    1 -> MiuixAppearanceMode.LIGHT
                                    2 -> MiuixAppearanceMode.DARK
                                    else -> MiuixAppearanceMode.SYSTEM
                                }
                            )
                        }
                    )
                    SwitchPreference(
                        checked = dynamicColor,
                        onCheckedChange = viewModel::setDynamicColorEnabled,
                        title = "Material You 动态取色",
                        summary = if (dynamicColor) {
                            "Miuix Monet：色板跟随壁纸，深浅由上方模式决定"
                        } else {
                            "使用 Miuix 官方静态蓝白配色"
                        },
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(Icons.Rounded.Palette, c.primary) }
                    )
                    SwitchPreference(
                        checked = hideStatusBar,
                        onCheckedChange = viewModel::setHideStatusBar,
                        title = "沉浸式状态栏",
                        summary = if (hideStatusBar) {
                            "已隐藏状态栏，从屏幕顶部下滑可临时呼出"
                        } else {
                            "显示系统状态栏"
                        },
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(Icons.Rounded.Fullscreen, c.primary) }
                    )
                    ArrowPreference(
                        title = "档案切换按钮",
                        summary = archiveSwitcherSummary(retainedArchiveTabs),
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(Icons.Rounded.SwapHoriz, c.primary) },
                        onClick = { showArchiveTabsDialog = true }
                    )
                }
            }

            item(key = "update") {
                BlyySectionPanel(title = "更新", icon = Icons.Rounded.CloudSync, separateItems = true) {
                    SwitchPreference(
                        checked = autoCheckUpdate,
                        onCheckedChange = viewModel::setAutoCheckUpdateEnabled,
                        title = "自动检测更新",
                        summary = if (autoCheckUpdate) "启动时自动检查新版本" else "不会自动检查更新，可在关于页手动检查",
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(Icons.Rounded.CloudSync, c.primary) }
                    )
                }
            }

            item(key = "assistant") {
                BlyySectionPanel(title = "碧蓝航线助手", icon = Icons.Rounded.PersonSearch, separateItems = true) {
                    ArrowPreference(
                        title = "助手配置",
                        summary = "配置 UID、服务器等查询参数",
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(Icons.Rounded.PersonSearch, c.primary) },
                        onClick = onNavigateToAssistantConfig
                    )
                }
            }

            item(key = "jiuxin") {
                BlyySectionPanel(title = "啾信", icon = Icons.Rounded.SmartToy, separateItems = true) {
                    ArrowPreference(
                        title = "啾信配置",
                        summary = "配置 API 密钥、人格提示词、聊天选项",
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(Icons.Rounded.SmartToy, c.primary) },
                        onClick = onNavigateToJiuxinConfig
                    )
                }
            }

            item(key = "shortcut") {
                BlyySectionPanel(title = "应用快捷方式", icon = Icons.Rounded.AppShortcut, separateItems = true) {
                    ArrowPreference(
                        title = "自定义 app 快捷方式",
                        summary = "从相册选择图片创建桌面快捷方式",
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(Icons.Rounded.AppShortcut, c.primary) },
                        onClick = onNavigateToAppIconSettings
                    )
                }
            }

            item(key = "backup") {
                BlyySectionPanel(title = "数据与备份", icon = Icons.Rounded.Backup, separateItems = true) {
                    ArrowPreference(
                        title = "备份与恢复",
                        summary = "换机迁移 / 回滚誓约、成绩与设置",
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(Icons.Rounded.Backup, c.primary) },
                        onClick = onNavigateToBackup
                    )
                }
            }

            item(key = "diagnostics") {
                val logKb = (diagnosticsInfo.logBytes / 1024).coerceAtLeast(0)
                val crashSummary = if (diagnosticsInfo.crashCount > 0) {
                    "崩溃记录 ${diagnosticsInfo.crashCount} 份 · 日志 ${logKb} KB"
                } else {
                    "暂无崩溃记录 · 日志 ${logKb} KB"
                }
                BlyySectionPanel(title = "诊断与反馈", icon = Icons.Rounded.BugReport, separateItems = true) {
                    ArrowPreference(
                        title = if (exportingDiagnostics) "正在生成诊断包…" else "导出诊断包",
                        summary = "日志 + 崩溃现场 + 设备信息（API Key/UID 等已打码）",
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(Icons.Rounded.FileDownload, c.primary) },
                        enabled = !exportingDiagnostics,
                        onClick = {
                            viewModel.exportDiagnostics { intent ->
                                runCatching {
                                    context.startActivity(Intent.createChooser(intent, "分享诊断包"))
                                }.onFailure {
                                    Toast.makeText(context, "没有可用的分享应用", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                    ArrowPreference(
                        title = "清空诊断日志",
                        summary = crashSummary,
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(Icons.Rounded.DeleteSweep, c.error) },
                        onClick = { viewModel.clearDiagnostics() }
                    )
                }
            }
        }
    }

    if (showArchiveTabsDialog) {
        ArchiveSwitcherSettingsDialog(
            visibleTabs = retainedArchiveTabs,
            onToggle = viewModel::setArchiveTabVisible,
            onShowAll = viewModel::showAllArchiveTabs,
            onDismiss = { showArchiveTabsDialog = false }
        )
    }
}
