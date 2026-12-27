package com.azurlane.blyy.ui.screens

import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azurlane.blyy.ui.components.BlyyConfirmDialog
import com.azurlane.blyy.ui.components.BlyyTopBar
import com.azurlane.blyy.ui.miuix.MiuixIconBadge
import com.azurlane.blyy.ui.miuix.MiuixGlassScreenScaffold
import com.azurlane.blyy.ui.miuix.MiuixSectionPanel
import com.azurlane.blyy.ui.theme.MiuixAppearanceMode
import com.azurlane.blyy.ui.theme.UiStyle
import com.azurlane.blyy.viewmodel.ArchiveType
import com.azurlane.blyy.viewmodel.SettingsViewModel
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AccountsSync
import top.yukonga.miuix.kmp.icon.symbol.Ai
import top.yukonga.miuix.kmp.icon.symbol.Backup
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.FileDownloads
import top.yukonga.miuix.kmp.icon.symbol.FullScreen
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SwapSmallWindows
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.icon.symbol.ThemeCategories
import top.yukonga.miuix.kmp.icon.symbol.Widget
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Miuix 主题的真实设置页：与旧两套主题共享 SettingsViewModel/DataStore，只重排信息层级。
 *
 * 视觉规则：页面左右 12dp 外距；SmallTitle 在 Card 外；一卡一组、卡内行不重复套壳；
 * 所有分组标题与图标来自 miuix-icons-symbol。多选+批量的“档案切换按钮”已移至独立页面。
 */
@Composable
internal fun MiuixSettingsScreen(
    onBack: () -> Unit,
    onNavigateToAssistantConfig: () -> Unit,
    onNavigateToJiuxinConfig: () -> Unit,
    onNavigateToAppIconSettings: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToArchiveSwitcher: () -> Unit,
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
    var showClearDiagnosticsConfirm by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val c = MiuixTheme.colorScheme
    val monetSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val themeIcon = remember { MiuixIcons.Symbol.ThemeCategories.toImageVector() }
    val paletteIcon = remember { MiuixIcons.Symbol.Theme.toImageVector() }
    val fullscreenIcon = remember { MiuixIcons.Symbol.FullScreen.toImageVector() }
    val archiveIcon = remember { MiuixIcons.Symbol.SwapSmallWindows.toImageVector() }
    val updateIcon = remember { MiuixIcons.Symbol.AccountsSync.toImageVector() }
    val assistantIcon = remember { MiuixIcons.Symbol.Search.toImageVector() }
    val jiuxinIcon = remember { MiuixIcons.Symbol.Ai.toImageVector() }
    val shortcutIcon = remember { MiuixIcons.Symbol.Widget.toImageVector() }
    val backupIcon = remember { MiuixIcons.Symbol.Backup.toImageVector() }
    val exportIcon = remember { MiuixIcons.Symbol.FileDownloads.toImageVector() }
    val deleteIcon = remember { MiuixIcons.Symbol.Delete.toImageVector() }

    LaunchedEffect(Unit) { viewModel.refreshDiagnostics() }
    LaunchedEffect(diagnosticsMessage) {
        diagnosticsMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearDiagnosticsMessage()
        }
    }

    MiuixGlassScreenScaffold(
        topBar = {
            BlyyTopBar(
                title = "设置",
                subtitle = "外观、显示与数据",
                onBackClick = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            // 顶部留白放进内容 padding：首项在标题下，滚动后卡片可进入顶栏的渐进模糊带。
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "appearance") {
                MiuixSectionPanel(title = "界面风格") {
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
                MiuixSectionPanel(title = "显示") {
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
                        startAction = { MiuixIconBadge(themeIcon, c.primary) },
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
                        title = "Monet 动态取色",
                        summary = if (!monetSupported) {
                            "当前系统不支持壁纸取色，使用 Miuix 官方静态配色"
                        } else if (dynamicColor) {
                            "色板跟随壁纸，深浅由上方模式决定"
                        } else {
                            "使用 Miuix 官方静态蓝白配色"
                        },
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(paletteIcon, c.primary) },
                        enabled = monetSupported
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
                        startAction = { MiuixIconBadge(fullscreenIcon, c.primary) }
                    )
                    ArrowPreference(
                        title = "档案切换按钮",
                        summary = archiveSwitcherSummary(retainedArchiveTabs),
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(archiveIcon, c.primary) },
                        onClick = onNavigateToArchiveSwitcher
                    )
                }
            }

            item(key = "update") {
                MiuixSectionPanel(title = "更新") {
                    SwitchPreference(
                        checked = autoCheckUpdate,
                        onCheckedChange = viewModel::setAutoCheckUpdateEnabled,
                        title = "自动检测更新",
                        summary = if (autoCheckUpdate) "启动时自动检查新版本" else "不会自动检查更新，可在关于页手动检查",
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(updateIcon, c.primary) }
                    )
                }
            }

            item(key = "assistant") {
                MiuixSectionPanel(title = "碧蓝航线助手") {
                    ArrowPreference(
                        title = "助手配置",
                        summary = "配置 UID、服务器等查询参数",
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(assistantIcon, c.primary) },
                        onClick = onNavigateToAssistantConfig
                    )
                }
            }

            item(key = "jiuxin") {
                MiuixSectionPanel(title = "啾信") {
                    ArrowPreference(
                        title = "啾信配置",
                        summary = "配置 API 密钥、人格提示词、聊天选项",
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(jiuxinIcon, c.primary) },
                        onClick = onNavigateToJiuxinConfig
                    )
                }
            }

            item(key = "shortcut") {
                MiuixSectionPanel(title = "应用快捷方式") {
                    ArrowPreference(
                        title = "自定义 app 快捷方式",
                        summary = "从相册选择图片创建桌面快捷方式",
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(shortcutIcon, c.primary) },
                        onClick = onNavigateToAppIconSettings
                    )
                }
            }

            item(key = "backup") {
                MiuixSectionPanel(title = "数据与备份") {
                    ArrowPreference(
                        title = "备份与恢复",
                        summary = "换机迁移 / 回滚誓约、成绩与设置",
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(backupIcon, c.primary) },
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
                MiuixSectionPanel(title = "诊断与反馈") {
                    ArrowPreference(
                        title = if (exportingDiagnostics) "正在生成诊断包…" else "导出诊断包",
                        summary = "日志 + 崩溃现场 + 设备信息（API Key/UID 等已打码）",
                        titleColor = BasicComponentDefaults.titleColor(color = c.onSurfaceContainer),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(exportIcon, c.primary) },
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
                        summary = "$crashSummary · 清空后不可恢复",
                        titleColor = BasicComponentDefaults.titleColor(color = c.error),
                        summaryColor = BasicComponentDefaults.summaryColor(color = c.onSurfaceVariantSummary),
                        startAction = { MiuixIconBadge(deleteIcon, c.error) },
                        onClick = { showClearDiagnosticsConfirm = true }
                    )
                }
            }
        }
    }

    // 清空诊断日志是不可逆的破坏性操作：改成 Miuix OverlayDialog 的二次确认，避免误触。
    if (showClearDiagnosticsConfirm) {
        BlyyConfirmDialog(
            title = "清空诊断日志？",
            message = "所有已保存的日志与崩溃记录将被删除，且无法恢复。该操作不会删除你的誓约、成绩或设置数据。",
            confirmText = "清空",
            dismissText = "取消",
            isDestructive = true,
            icon = deleteIcon,
            onConfirm = {
                showClearDiagnosticsConfirm = false
                viewModel.clearDiagnostics()
            },
            onDismiss = { showClearDiagnosticsConfirm = false }
        )
    }
}
