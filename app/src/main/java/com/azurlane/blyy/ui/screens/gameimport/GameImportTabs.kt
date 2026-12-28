package com.azurlane.blyy.ui.screens.gameimport

/*
 * 游戏资源导入的两个 Tab 实现及其卡片/横幅 — 自 GameImportScreen.kt 机械拆分而来，
 * 纯移动零逻辑改动。BundlesTab / LibraryTab 保持 internal 供主屏调用，
 * ShellStateCard / DeviceNoticeCard / KindFilterRow / BundleEntryCard / LibrarySelectionBar /
 * AssetCard / BannerTone / MessageBanner 为私有助手随迁。
 */
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import com.azurlane.blyy.ui.miuix.BlyyCircularProgressIndicator as CircularProgressIndicator
import com.azurlane.blyy.ui.miuix.BlyyFilledTonalButton as FilledTonalButton
import com.azurlane.blyy.ui.miuix.BlyyFilterChip as FilterChip
import com.azurlane.blyy.ui.miuix.BlyyIcon as Icon
import com.azurlane.blyy.ui.miuix.BlyyIconButton as IconButton
import com.azurlane.blyy.ui.miuix.BlyyLinearProgressIndicator as LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.azurlane.blyy.ui.miuix.BlyyModalBottomSheet as ModalBottomSheet
import com.azurlane.blyy.ui.miuix.BlyyOutlinedTextField as OutlinedTextField
import com.azurlane.blyy.ui.miuix.BlyySurface as Surface
import com.azurlane.blyy.ui.miuix.BlyyText as Text
import com.azurlane.blyy.ui.miuix.BlyyTextButton as TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.azurlane.blyy.ui.components.AdaptiveScreenBackground
import com.azurlane.blyy.ui.components.BlyyAnimatedEmptyState
import com.azurlane.blyy.ui.components.BlyyButton
import com.azurlane.blyy.ui.components.BlyyButtonVariant
import com.azurlane.blyy.ui.components.BlyyCard
import com.azurlane.blyy.ui.components.BlyyCardElevation
import com.azurlane.blyy.ui.components.BlyyConfirmDialog
import com.azurlane.blyy.ui.components.BlyyFormDialog
import com.azurlane.blyy.ui.components.BlyySearchBar
import com.azurlane.blyy.ui.components.BlyyTabRow
import com.azurlane.blyy.ui.components.BlyyTopBar
import com.azurlane.blyy.ui.theme.AppColors
import com.azurlane.blyy.ui.theme.AppElevation
import com.azurlane.blyy.ui.theme.AppSpacing
import com.azurlane.blyy.ui.theme.AppTypography
import com.azurlane.blyy.ui.theme.LocalIsDark
import com.azurlane.blyy.ui.theme.LocalSemanticColors
import com.azurlane.blyy.util.gameimport.DeviceCapabilityNotice
import com.azurlane.blyy.util.gameimport.GameAssetInfo
import com.azurlane.blyy.util.gameimport.GameAssetKind
import com.azurlane.blyy.util.gameimport.GameBundleEntry
import com.azurlane.blyy.util.gameimport.GameSortField
import com.azurlane.blyy.util.gameimport.GameSortOrder
import com.azurlane.blyy.util.gameimport.ShellState
import com.azurlane.blyy.viewmodel.GameImportIntent
import com.azurlane.blyy.viewmodel.GameImportTab
import com.azurlane.blyy.viewmodel.GameImportViewModel
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------- 顶部状态区

/**
 * 顶部状态区：设备提示 + 批量结果横幅 + 错误横幅。
 *
 * 放在 Tab 之外渲染：删除、批量删除、重命名都发生在「资源库」里，横幅若只挂在资源包列表的
 * LazyColumn 里，用户在库里操作完看不到任何反馈，而且一滚动就跟着滚走。
 */
@Composable
internal fun GameImportStatusBar(
    state: GameImportViewModel.State,
    onIntent: (GameImportIntent) -> Unit
) {
    val notice = state.deviceNotice
    val message = state.batchMessage
    val error = state.error
    if (notice == null && message == null && error == null) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = AppSpacing.Screen.Horizontal,
                end = AppSpacing.Screen.Horizontal,
                top = AppSpacing.Sm
            ),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
    ) {
        if (notice != null) {
            DeviceNoticeCard(
                notice = notice,
                onDismiss = { onIntent(GameImportIntent.DismissDeviceNotice(notice.code)) }
            )
        }
        if (message != null) {
            val action = state.batchAction
            MessageBanner(
                message = message,
                tone = if (message.contains("失败")) BannerTone.Warning else BannerTone.Success,
                onDismiss = { onIntent(GameImportIntent.ConsumeMessage) },
                actionLabel = action?.label,
                onAction = action?.let { act -> { onIntent(act.intent) } }
            )
        }
        if (error != null) {
            MessageBanner(
                message = error,
                tone = BannerTone.Warning,
                onDismiss = { onIntent(GameImportIntent.DismissError) }
            )
        }
    }
}

// ---------------------------------------------------------------------------- 资源包分区

@Composable
internal fun BundlesTab(
    topInset: Dp = 0.dp,
    state: GameImportViewModel.State,
    viewModel: GameImportViewModel,
    entries: List<GameBundleEntry>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onImport: (GameBundleEntry) -> Unit,
    onImportAll: (List<String>) -> Unit,
    onOpen: (GameBundleEntry) -> Unit,
    onSetSecretary: (GameBundleEntry) -> Unit
) {
    val progress = state.progress
    // 「需要导入」= 从未导入过（NEW）或上次失败（FAILED）。
    // CHANGED 表示「已导入但源包/管线更新过」，属于可选更新，
    // 不能算进待导入数量——否则用户已经导入过的资源会一直显示导入按钮。
    //
    // 计数口径必须与列表里真正看得见的条目一致（类型 + 搜索），否则会出现
    // 「搜索「企业」只列出 3 个，按钮却写 800 个」。键用 entries 列表实例：
    // 父级只在筛选条件变化时才重新生成它，同实例比较是 O(1)。
    val pendingEntries = remember(entries) {
        entries.filter {
            it.state == GameBundleEntry.State.NEW || it.state == GameBundleEntry.State.FAILED
        }
    }
    // 可更新数量（单独提示，不占「导入」按钮名额）
    val updatableInScope = remember(entries) {
        entries.count { it.state == GameBundleEntry.State.CHANGED }
    }
    // 显示名与排序都由 ViewModel 在后台算好（state.entryNames / state.sortedEntries）：
    // 卡片直接查表，组合期不再逐条反查舰名、也不再跑 ICU 排序（滚动更顺、切排序不顿）
    val displayNames = state.entryNames
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = AppSpacing.Screen.Horizontal,
            end = AppSpacing.Screen.Horizontal,
            top = topInset + AppSpacing.Sm,
            bottom = AppSpacing.Screen.Bottom + 72.dp
        ),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.Md)
    ) {
        // Shizuku 提示只在「没跑起来 / 没授权」时出现：连接成功后这张卡片纯属噪音
        if (state.shellNeedsAttention) {
            item(key = "shell") { ShellStateCard(state, viewModel) }
        }

        if (progress != null) {
            item(key = "progress") {
                ImportProgressCard(
                    progress = progress,
                    onCancel = { viewModel.onIntent(GameImportIntent.CancelImport) }
                )
            }
        }

        // 设备提示 / 结果横幅 / 错误横幅统一由 GameImportStatusBar 在 Tab 之外渲染
        item(key = "filters") { KindFilterRow(state = state, viewModel = viewModel) }

        item(key = "sort") {
            SortOrderRow(
                order = state.sortOrder,
                onOrderChange = { viewModel.onIntent(GameImportIntent.SetSortOrder(it)) },
                timeHint = "按资源包自身的时间排序（游戏内下载时间）"
            )
        }

        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Xs)) {
                BlyyButton(
                    text = if (pendingEntries.isNotEmpty()) {
                        "全部导入 ${pendingEntries.size}"
                    } else {
                        "全部已导入"
                    },
                    onClick = { onImportAll(pendingEntries.map { it.path }) },
                    enabled = !state.busy && pendingEntries.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (updatableInScope > 0) {
                    Text(
                        "另有 $updatableInScope 个已导入资源可更新（提取管线升级）",
                        style = AppTypography.CaptionSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (state.entries.size >= 6) {
            item(key = "search") {
                BlyySearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchChange,
                    placeholder = "搜索资源名 / 文件名",
                    onClear = { onSearchChange("") }
                )
            }
        }

        if (state.scanning) {
            item(key = "scanning") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = AppSpacing.Md),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.size(AppSpacing.Sm))
                    Text(
                        state.scanStatus ?: "正在扫描游戏资源目录…",
                        style = AppTypography.BodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (entries.isEmpty() && !state.scanning) {
            item(key = "empty") {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = AppSpacing.Xl),
                    contentAlignment = Alignment.Center
                ) {
                    BlyyAnimatedEmptyState(
                        visible = true,
                        icon = Icons.Rounded.CloudDownload,
                        title = "没有待导入的资源包",
                        description = if (state.shellState == ShellState.READY) {
                            "Shizuku 已连接，点右上角刷新可重新扫描资源目录\n（若游戏资源未下载完，请先在游戏内下载）"
                        } else {
                            "接通 Shizuku 后点右上角刷新，自动扫描游戏资源目录\n（支持官服 / 渠道服 / 外服包名）"
                        }
                    )
                }
            }
        }

        // 顺序直接用 ViewModel 排好的 entries；contentType 按类型分组，
        // 不同类型卡片高度不同，LazyColumn 复用错类型会多一次测量
        items(entries, key = { it.path }, contentType = { it.kind.key }) { entry ->
            BundleEntryCard(
                entry = entry,
                displayName = displayNames[entry.path] ?: entry.fileName,
                // 体积格式化要查表 + 拼字符串，别在滚动重组里反复做
                sizeText = remember(entry.size) { viewModel.formatSize(entry.size) },
                busy = state.busy,
                onImport = { onImport(entry) },
                onOpen = { onOpen(entry) },
                onSetSecretary = { onSetSecretary(entry) }
            )
        }
    }
}

@Composable
private fun ShellStateCard(
    state: GameImportViewModel.State,
    viewModel: GameImportViewModel
) {
    // 连接成功后整张卡片不再渲染（BundlesTab 也不会给它 item 位置），这里再兜一层
    if (state.shellState == ShellState.READY) return
    val (icon, title, description) = when (state.shellState) {
        ShellState.NO_PERMISSION -> Triple(
            Icons.Rounded.Shield,
            "等待 Shizuku 授权",
            "授权后可直接读取 Android/data 下的游戏资源包（免复制）"
        )
        ShellState.NOT_RUNNING -> Triple(
            Icons.Rounded.WarningAmber,
            "未检测到 Shizuku 服务",
            "启动 Shizuku 后可一键扫描游戏目录并导入资源包"
        )
        // 已授权但 UserService 绑不上/不应答：以前会被误显示成「已连接」，
        // 用户看到的是「连上了却扫不到资源」，这里把真实原因摆出来
        ShellState.SERVICE_UNREACHABLE -> Triple(
            Icons.Rounded.WarningAmber,
            "Shizuku 通道未连通",
            state.shellDetail?.takeIf { it.isNotBlank() } ?: "服务未响应，点「重试」重新绑定"
        )
        ShellState.READY, ShellState.UNKNOWN -> Triple(
            Icons.Rounded.Shield,
            "正在检查 Shizuku 状态",
            "首次进入需要一次授权，之后无需重复操作"
        )
    }

    val accent = when (state.shellState) {
        ShellState.NO_PERMISSION -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }

    BlyyCard(
        modifier = Modifier.fillMaxWidth(),
        elevation = BlyyCardElevation.Flat,
        accentColor = accent
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = AppTypography.TitleSmall)
                    Text(
                        description,
                        style = AppTypography.BodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                when (state.shellState) {
                    ShellState.NO_PERMISSION -> TextButton(
                        onClick = { viewModel.onIntent(GameImportIntent.RequestPermission) }
                    ) { Text("授权") }

                    ShellState.SERVICE_UNREACHABLE -> TextButton(
                        onClick = { viewModel.onIntent(GameImportIntent.RequestPermission) }
                    ) { Text("重试") }

                    else -> Unit
                }
            }
        }
    }
}

/**
 * 设备能力提示（GPU 不支持 ASTC 6x6 / 暂时读不到 GL 能力时）。
 *
 * 不阻断操作：这类资源会自动改走 CPU 软解，只是慢一点——把原因摆在明面上即可。
 * 允许「不再提示」：同一句话每次进页面都顶在列表最前面，比不知道原因更烦；隐藏后由
 * ViewModel 给一条带「撤销」的横幅兜住误触。
 */
@Composable
private fun DeviceNoticeCard(notice: DeviceCapabilityNotice, onDismiss: () -> Unit) {
    val accent = MaterialTheme.colorScheme.tertiary
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppSpacing.Corner.Md),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(AppSpacing.Border.Thin, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(
                start = AppSpacing.Md,
                end = AppSpacing.Xs,
                top = AppSpacing.Sm,
                bottom = AppSpacing.Xs
            )
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
            ) {
                Icon(
                    Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp)
                )
                Text(
                    notice.text,
                    style = AppTypography.LabelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
            // 「不再提示」独占一行右对齐：文案本身就长，塞进同一行会把它挤成三四行
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = AppSpacing.Sm)
                ) {
                    Text("不再提示", style = AppTypography.LabelSmall)
                }
            }
        }
    }
}

/**
 * 排序条：字段（名称 / 时间）+ 方向（升序 / 降序）。
 *
 * 排序列的是「候选对象」——资源包是游戏下载下来的包文件，已导入是库里的目录，
 * 所以时间语义不同，由调用方用 [timeHint] 各自解释。
 *
 * 交互约定（与市面列表排序一致）：
 * - 点当前已选字段 = 翻转方向（不弹菜单，少一次点击）；
 * - 点另一个字段 = 切字段并套用它自己的默认方向（名称正序、时间倒序 = 最新在前）；
 * - 右侧按钮永远显示当前方向并可直接翻转，纯键盘/无障碍路径也能用。
 */
@Composable
private fun SortOrderRow(
    order: GameSortOrder,
    onOrderChange: (GameSortOrder) -> Unit,
    timeHint: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.SwapVert,
                contentDescription = null,
                tint = secondaryTextColor(),
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                "排序",
                style = AppTypography.LabelSmall,
                color = secondaryTextColor()
            )
            Spacer(Modifier.width(AppSpacing.Sm))
            GameSortField.entries.forEach { field ->
                SortFieldChip(
                    field = field,
                    active = order.field == field,
                    // 选中态图标直接显示当前方向，避免「芯片说升序、按钮说降序」的歧义
                    ascending = order.ascending,
                    onClick = { onOrderChange(order.selecting(field)) }
                )
                Spacer(Modifier.width(AppSpacing.Xs))
            }
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = { onOrderChange(order.toggled()) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Icon(
                    if (order.ascending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(order.directionLabel, style = AppTypography.LabelSmall)
            }
        }
        if (order.field == GameSortField.TIME && timeHint != null) {
            Text(
                timeHint,
                style = AppTypography.CaptionSmall,
                color = secondaryTextColor(),
                modifier = Modifier.padding(start = 19.dp, top = 2.dp)
            )
        }
    }
}

@Composable
private fun SortFieldChip(
    field: GameSortField,
    active: Boolean,
    ascending: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = active,
        onClick = onClick,
        label = { Text(field.label, style = AppTypography.LabelSmall) },
        leadingIcon = if (active) {
            {
                Icon(
                    if (ascending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp)
                )
            }
        } else {
            null
        }
    )
}

@Composable
private fun KindFilterRow(
    state: GameImportViewModel.State,
    viewModel: GameImportViewModel,
    // 「资源包」在 LazyColumn 里，横向留白由列表的 contentPadding 给；
    // 「已导入」是普通 Column，需要自己留白，否则芯片会贴到屏幕边缘、与网格错开
    contentPadding: PaddingValues = PaddingValues()
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm),
        contentPadding = contentPadding
    ) {
        item(key = "all") {
            FilterChip(
                selected = state.kindFilter == null,
                onClick = { viewModel.onIntent(GameImportIntent.SelectKind(null)) },
                label = {
                    Text(
                        "全部 ${if (state.tab == GameImportTab.BUNDLES) state.entries.size else state.totalAssets}",
                        style = AppTypography.LabelSmall
                    )
                }
            )
        }
        items(GameAssetKind.ordered, key = { it.key }) { kind ->
            val count = if (state.tab == GameImportTab.BUNDLES) {
                state.countOf(kind)
            } else {
                state.importedCountOf(kind)
            }
            FilterChip(
                selected = state.kindFilter == kind,
                onClick = { viewModel.onIntent(GameImportIntent.SelectKind(kind)) },
                label = {
                    Text("${kind.shortLabel} $count", style = AppTypography.LabelSmall)
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BundleEntryCard(
    entry: GameBundleEntry,
    displayName: String,
    sizeText: String,
    busy: Boolean,
    onImport: () -> Unit,
    onOpen: () -> Unit,
    onSetSecretary: () -> Unit
) {
    val isDark = LocalIsDark.current
    val stateColor = when (entry.state) {
        GameBundleEntry.State.IMPORTED -> MaterialTheme.colorScheme.primary
        GameBundleEntry.State.CHANGED -> MaterialTheme.colorScheme.tertiary
        GameBundleEntry.State.FAILED -> MaterialTheme.colorScheme.error
        GameBundleEntry.State.NEW -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val stateLabel = when (entry.state) {
        GameBundleEntry.State.IMPORTED -> "已导入"
        GameBundleEntry.State.CHANGED -> "有更新"
        GameBundleEntry.State.FAILED -> "失败"
        GameBundleEntry.State.NEW -> "待导入"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppSpacing.Corner.Lg),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.95f else 0.92f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = AppElevation.Level1,
        border = BorderStroke(
            AppSpacing.Border.Thin,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.5f else 0.4f)
        )
    ) {
        Column(Modifier.padding(AppSpacing.Md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KindBadge(entry.kind)
                Spacer(Modifier.size(AppSpacing.Sm))
                Column(Modifier.weight(1f)) {
                    Text(
                        displayName,
                        style = AppTypography.LabelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${entry.fileName} · $sizeText",
                        style = AppTypography.CaptionSmall,
                        color = secondaryTextColor(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(AppSpacing.Corner.Full),
                    color = stateColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        stateLabel,
                        style = AppTypography.LabelSmall,
                        color = stateColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (!entry.error.isNullOrBlank()) {
                Text(
                    entry.error,
                    style = AppTypography.CaptionSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = AppSpacing.Xs),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = AppSpacing.Sm),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
            ) {
                when (entry.state) {
                    GameBundleEntry.State.IMPORTED -> {
                        BlyyButton(
                            text = "查看",
                            onClick = onOpen,
                            icon = Icons.Rounded.ViewInAr,
                            enabled = !busy,
                            modifier = Modifier.weight(1f)
                        )
                        BlyyButton(
                            text = "重新导入",
                            onClick = onImport,
                            variant = BlyyButtonVariant.Secondary,
                            enabled = !busy,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    GameBundleEntry.State.NEW -> BlyyButton(
                        text = "导入",
                        onClick = onImport,
                        enabled = !busy,
                        modifier = Modifier.weight(1f)
                    )

                    GameBundleEntry.State.CHANGED -> {
                        BlyyButton(
                            text = "更新",
                            onClick = onImport,
                            enabled = !busy,
                            modifier = Modifier.weight(1f)
                        )
                        BlyyButton(
                            text = "查看",
                            onClick = onOpen,
                            variant = BlyyButtonVariant.Secondary,
                            enabled = !busy,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    GameBundleEntry.State.FAILED -> BlyyButton(
                        text = "重试",
                        onClick = onImport,
                        enabled = !busy,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // SD 小人导入后可以直接设成今日秘书舰：省掉「去秘书舰设置里翻资源库」这一步。
            // 其它类型（Live2D/立绘/过场图）不属于秘书舰 SD 资源，不显示该入口。
            if (entry.kind == GameAssetKind.SD_CHAR &&
                (entry.state == GameBundleEntry.State.IMPORTED ||
                    entry.state == GameBundleEntry.State.CHANGED)
            ) {
                TextButton(
                    onClick = onSetSecretary,
                    enabled = !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AppSpacing.Xs)
                ) {
                    Icon(
                        Icons.Rounded.SmartToy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.size(AppSpacing.Xs))
                    Text("设为今日秘书舰", style = AppTypography.LabelMedium)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------- 已导入分区

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LibraryTab(
    topInset: Dp = 0.dp,
    state: GameImportViewModel.State,
    viewModel: GameImportViewModel,
    onOpen: (GameAssetInfo) -> Unit,
    onDetail: (GameAssetInfo) -> Unit,
    onRequestRename: (GameAssetInfo) -> Unit,
    onExport: (List<GameAssetInfo>) -> Unit,
    onGoBundles: () -> Unit
) {
    // 排序结果由 ViewModel 在后台算好（state.sortedAssets），这里只做一次类型筛选。
    // key 用 sortRevision（O(1) 的 Int）而不是 sortedAll 本身：后者变化时做 equals 要逐条比
    // 几千个资源，而版本号既便宜又能保证「后台算完那一刻」列表一定刷新。
    // 下面的 LaunchedEffect(assets) 与网格靠这个稳定的 List 才不会每次重组都白跑一轮。
    val sortedAll = state.sortedAssets
    val assets = remember(
        state.libraryRevision,
        state.sortRevision,
        state.sortOrder,
        state.kindFilter
    ) {
        val source = if (sortedAll.isEmpty()) state.filteredAssets else sortedAll
        val kind = state.kindFilter
        if (kind == null) source else source.filter { it.kind == kind }
    }
    // 容量概览：几千条资源求和，不能每帧算
    val totalBytes = remember(assets) { assets.sumOf { it.sizeBytes } }
    // 显示名同样来自 ViewModel 的批量结果（拼音表 / wiki 换装名就绪后会自动升级）
    val displayNames = state.assetNames

    // ---- 多选（编辑/删除）----
    // 长按任意卡片进入多选；多选下单击切换选中，顶部工具条支持全选/重命名/删除。
    // 键用 "kind/id" 保证跨类型不撞车（同一 id 可能在立绘与动态皮肤里都存在）。
    var selectionMode by remember { mutableStateOf(false) }
    val selected = remember { mutableStateMapOf<String, GameAssetInfo>() }
    var confirmBatchDelete by remember { mutableStateOf(false) }

    fun keyOf(asset: GameAssetInfo) = "${asset.kind.key}/${asset.id}"

    fun exitSelection() {
        selectionMode = false
        selected.clear()
    }

    fun toggle(asset: GameAssetInfo) {
        val key = keyOf(asset)
        if (selected.remove(key) == null) selected[key] = asset
    }

    // 资源被外部删除（导入/重命名/单删）后，选中表里可能残留已失效的键
    LaunchedEffect(assets) {
        if (selected.isEmpty()) return@LaunchedEffect
        val alive = assets.map(::keyOf).toSet()
        selected.keys.retainAll(alive)
        if (selectionMode && selected.isEmpty()) selectionMode = false
    }

    Column(Modifier.fillMaxSize().padding(top = topInset)) {
        KindFilterRow(
            state = state,
            viewModel = viewModel,
            contentPadding = PaddingValues(horizontal = AppSpacing.Screen.Horizontal)
        )

        // 多选态下隐藏排序条：此时顶部要给批量工具条腾位置，且排序会打乱「勾了哪几个」的心智
        if (!selectionMode) {
            SortOrderRow(
                order = state.sortOrder,
                onOrderChange = { viewModel.onIntent(GameImportIntent.SetSortOrder(it)) },
                timeHint = "按资源导入到本机的时间排序（最上面是最新导入）",
                modifier = Modifier.padding(
                    start = AppSpacing.Screen.Horizontal,
                    end = AppSpacing.Screen.Horizontal,
                    top = AppSpacing.Xs,
                    bottom = AppSpacing.Xs
                )
            )
        }

        if (selectionMode) {
            LibrarySelectionBar(
                selectedCount = selected.size,
                selectedSizeText = viewModel.formatSize(selected.values.sumOf { it.sizeBytes }),
                allSelected = assets.isNotEmpty() && selected.size == assets.size,
                singleSelected = selected.size == 1,
                onToggleAll = {
                    if (selected.size == assets.size) {
                        selected.clear()
                    } else {
                        assets.forEach { selected[keyOf(it)] = it }
                    }
                },
                onRename = {
                    selected.values.singleOrNull()?.let { asset ->
                        exitSelection()
                        onRequestRename(asset)
                    }
                },
                onDetail = {
                    selected.values.singleOrNull()?.let(onDetail)
                },
                onExport = {
                    if (selected.isNotEmpty()) {
                        val targets = selected.values.toList()
                        exitSelection()
                        onExport(targets)
                    }
                },
                onDelete = { confirmBatchDelete = true },
                onExit = { exitSelection() }
            )
        }

        // 批量删除确认：一次说清数量与总体积，避免误删
        if (confirmBatchDelete && selected.isNotEmpty()) {
            val targets = selected.values.toList()
            BlyyConfirmDialog(
                title = "删除 ${targets.size} 个资源？",
                message = "将永久删除已选资源（共 ${viewModel.formatSize(targets.sumOf { it.sizeBytes })}），" +
                    "游戏资源包本身不受影响，可随时重新导入。",
                confirmText = "删除",
                onConfirm = {
                    confirmBatchDelete = false
                    val keys = targets.map { it.kind to it.id }
                    exitSelection()
                    viewModel.onIntent(GameImportIntent.DeleteAssets(keys))
                },
                onDismiss = { confirmBatchDelete = false },
                isDestructive = true,
                icon = Icons.Rounded.DeleteOutline
            )
        }

        if (assets.isEmpty()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(AppSpacing.Screen.Horizontal),
                contentAlignment = Alignment.Center
            ) {
                BlyyAnimatedEmptyState(
                    visible = true,
                    icon = Icons.Rounded.ViewInAr,
                    title = "资源库还是空的",
                    description = "在「资源包」里导入后，模型与立绘会出现在这里",
                    actionLabel = if (state.entries.isNotEmpty()) "去导入" else null,
                    onAction = if (state.entries.isNotEmpty()) onGoBundles else null
                )
            }
        } else {
            LazyVerticalGrid(
                // 自适应列数：横屏/平板上固定 2 列会把卡片拉得过大
                columns = GridCells.Adaptive(minSize = 168.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = AppSpacing.Screen.Horizontal,
                    end = AppSpacing.Screen.Horizontal,
                    top = AppSpacing.Sm,
                    bottom = AppSpacing.Screen.Bottom + 72.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.Md),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.Md)
            ) {
                // 库容量概览：告诉用户当前占用，避免「导入了很多但不知道占多少」
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = AppSpacing.Xs, bottom = AppSpacing.Xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "共 ${assets.size} 个资源 · 占用 ${remember(totalBytes) { viewModel.formatSize(totalBytes) }}",
                            style = AppTypography.CaptionSmall,
                            color = secondaryTextColor(),
                            modifier = Modifier.weight(1f)
                        )
                        // 长按卡片也能进入多选；这里再给一个显式入口，避免新用户不知道如何「选中导出」。
                        if (!selectionMode) {
                            TextButton(
                                onClick = { selectionMode = true },
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("多选", style = AppTypography.LabelSmall)
                            }
                        }
                    }
                }
                // contentType 按类型分组：同类型卡片尺寸一致，网格能直接复用、少测一次
                items(assets, key = { keyOf(it) }, contentType = { it.kind.key }) { asset ->
                    AssetCard(
                        asset = asset,
                        displayName = displayNames[keyOf(asset)] ?: asset.id,
                        sizeText = remember(asset.sizeBytes) { viewModel.formatSize(asset.sizeBytes) },
                        isSelected = selectionMode && selected.containsKey(keyOf(asset)),
                        selectionMode = selectionMode,
                        onClick = {
                            if (selectionMode) toggle(asset) else onOpen(asset)
                        },
                        onLongClick = {
                            if (selectionMode) {
                                toggle(asset)
                            } else {
                                selectionMode = true
                                selected[keyOf(asset)] = asset
                            }
                        }
                    )
                }
            }
        }
    }
}

/**
 * 资源库多选工具条。
 *
 * 只在多选态出现：第一行是数量/体积与全选、退出；第二行是四个等宽动作按钮。
 * 「导出」作为主操作高亮，重命名与详情仅在恰好选中 1 个时可用。
 */
@Composable
private fun LibrarySelectionBar(
    selectedCount: Int,
    selectedSizeText: String,
    allSelected: Boolean,
    singleSelected: Boolean,
    onToggleAll: () -> Unit,
    onRename: () -> Unit,
    onDetail: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onExit: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.Screen.Horizontal, vertical = AppSpacing.Xs),
        shape = RoundedCornerShape(AppSpacing.Corner.Lg),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        border = BorderStroke(
            AppSpacing.Border.Thin,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
        ),
        tonalElevation = AppElevation.Level1
    ) {
        Column(
            modifier = Modifier.padding(
                start = AppSpacing.Md,
                end = AppSpacing.Sm,
                top = AppSpacing.Sm,
                bottom = AppSpacing.Sm
            )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "已选 $selectedCount 个资源",
                        style = AppTypography.LabelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "共 $selectedSizeText · 将导出为标准格式 ZIP",
                        style = AppTypography.CaptionSmall,
                        color = secondaryTextColor(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onToggleAll,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        if (allSelected) "取消全选" else "全选",
                        style = AppTypography.LabelMedium
                    )
                }
                IconButton(onClick = onExit, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "退出多选",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SelectionActionButton(
                    label = "导出",
                    icon = Icons.Rounded.SaveAlt,
                    onClick = onExport,
                    enabled = selectedCount > 0,
                    emphasized = true,
                    modifier = Modifier.weight(1f)
                )
                SelectionActionButton(
                    label = "详情",
                    icon = Icons.Rounded.Info,
                    onClick = onDetail,
                    enabled = singleSelected,
                    modifier = Modifier.weight(1f)
                )
                SelectionActionButton(
                    label = "重命名",
                    icon = Icons.Rounded.Edit,
                    onClick = onRename,
                    enabled = singleSelected,
                    modifier = Modifier.weight(1f)
                )
                SelectionActionButton(
                    label = "删除",
                    icon = Icons.Rounded.DeleteOutline,
                    onClick = onDelete,
                    destructive = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SelectionActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    emphasized: Boolean = false,
    destructive: Boolean = false
) {
    val colors = when {
        emphasized -> ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
        destructive -> ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
        else -> ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    }
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        colors = colors,
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            label,
            style = AppTypography.LabelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AssetCard(
    asset: GameAssetInfo,
    displayName: String,
    sizeText: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    isSelected: Boolean = false,
    selectionMode: Boolean = false
) {
    val isDark = LocalIsDark.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(AppSpacing.Corner.Lg),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f)
        },
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = AppElevation.Level2,
        border = BorderStroke(
            if (isSelected) AppSpacing.Border.Thick else AppSpacing.Border.Thin,
            if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.4f)
            }
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.85f)
                    // 渐变刷子提到文件级常量：每张卡片重组都 new 一个 ShaderBrush 太浪费
                    .background(CoverGradientBrush)
            ) {
                val context = LocalContext.current
                val preview = asset.previewFile
                // 缩略图请求：关掉淡入（一屏十几张图同时做动画很吃 GPU，滚动时尤其明显）、
                // 允许 RGB565 解码（卡片这么小看不出色差，内存直接减半）。
                // 缓存键必须带上「版本」：Coil 对 File 默认只按路径做键，重新导入同名资源后路径不变，
                // 内存缓存会一直命中旧图 —— 用 asset.previewCacheKey（路径 + 目录 mtime + 体积）
                // 让重新导入 / 更新后的新图走新键，刷新一次就能看到。
                val previewCacheKey = asset.previewCacheKey
                val previewRequest = remember(preview, previewCacheKey) {
                    preview?.let {
                        ImageRequest.Builder(context)
                            .data(it)
                            .crossfade(false)
                            .allowRgb565(true)
                            // 源文件已在磁盘：再写一份 Coil 磁盘缓存只会重复占用空间、
                            // 增加首屏滚动 IO；内存键仍带版本，重导入后照常刷新。
                            .diskCachePolicy(CachePolicy.DISABLED)
                            .apply {
                                if (previewCacheKey != null) {
                                    memoryCacheKey(previewCacheKey)
                                }
                            }
                            .build()
                    }
                }
                val avatarRequest = remember(asset.avatarAsset) {
                    asset.avatarAsset?.let {
                        ImageRequest.Builder(context)
                            .data("file:///android_asset/blhx_avatar/$it")
                            .crossfade(false)
                            .allowRgb565(true)
                            .diskCachePolicy(CachePolicy.DISABLED)
                            .build()
                    }
                }
                when {
                    previewRequest != null -> AsyncImage(
                        model = previewRequest,
                        contentDescription = displayName,
                        contentScale = if (asset.isImage) ContentScale.Fit else ContentScale.Crop,
                        // 缩略图是缩小显示，双线性（Low）足够，比 Medium 省一次滤波
                        filterQuality = FilterQuality.Low,
                        modifier = Modifier.fillMaxSize()
                    )

                    avatarRequest != null -> AsyncImage(
                        model = avatarRequest,
                        contentDescription = displayName,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.Low,
                        modifier = Modifier.fillMaxSize()
                    )

                    else -> Icon(
                        if (asset.isSpine) Icons.Rounded.Animation else Icons.Rounded.Image,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.35f),
                        modifier = Modifier
                            .size(48.dp)
                            .align(Alignment.Center)
                    )
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(AppSpacing.Sm),
                    shape = RoundedCornerShape(AppSpacing.Corner.Full),
                    color = AppColors.Live2DViewer.ChipScrim,
                    border = BorderStroke(AppSpacing.Border.Thin, Color.White.copy(alpha = 0.22f))
                ) {
                    Text(
                        asset.kind.shortLabel,
                        style = AppTypography.LabelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                asset.variantLabel?.let { label ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(AppSpacing.Sm),
                        shape = RoundedCornerShape(AppSpacing.Corner.Full),
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f)
                    ) {
                        Text(
                            label,
                            style = AppTypography.LabelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // 多选态：右下角勾选指示（选中=主色实心勾，未选=半透明空圈）
                if (selectionMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(AppSpacing.Sm)
                            .size(24.dp)
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    AppColors.Live2DViewer.GenericScrim
                                },
                                CircleShape
                            )
                            .border(
                                AppSpacing.Border.Thin,
                                Color.White.copy(alpha = 0.7f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            Column(Modifier.padding(AppSpacing.Md)) {
                Text(
                    displayName,
                    style = AppTypography.LabelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    buildString {
                        append(sizeText)
                        asset.versionLabel?.let { append(" · ").append(it) }
                        // 分层素材：图集是碎片，静态预览看起来「拼不起来」
                        when (asset.paintingMode) {
                            "layout" -> if (asset.paintingLayers > 0) {
                                append(" · ").append(asset.paintingLayers).append(" 层合成")
                            }
                            "mesh" -> append(" · 网格还原")
                        }
                    },
                    style = AppTypography.CaptionSmall,
                    color = secondaryTextColor(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------- 通用组件

private enum class BannerTone { Success, Warning }

@Composable
private fun MessageBanner(
    message: String,
    tone: BannerTone,
    onDismiss: () -> Unit,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val semantics = LocalSemanticColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppSpacing.Corner.Lg),
        color = when (tone) {
            BannerTone.Success -> semantics.successContainer
            BannerTone.Warning -> semantics.warningContainer
        },
        tonalElevation = AppElevation.Level1
    ) {
        Row(
            modifier = Modifier.padding(
                start = AppSpacing.Md,
                top = AppSpacing.Sm,
                bottom = AppSpacing.Sm,
                end = AppSpacing.Xs
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (tone == BannerTone.Success) Icons.Rounded.Check else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = when (tone) {
                    BannerTone.Success -> semantics.onSuccessContainer
                    BannerTone.Warning -> semantics.onWarningContainer
                },
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.size(AppSpacing.Sm))
            Text(
                message,
                style = AppTypography.CaptionMedium,
                color = when (tone) {
                    BannerTone.Success -> semantics.onSuccessContainer
                    BannerTone.Warning -> semantics.onWarningContainer
                },
                modifier = Modifier.weight(1f)
            )
            // 撤销入口：横幅自动收起前给用户一次反悔的机会（例如误点「不再提示」）
            if (actionLabel != null && onAction != null) {
                TextButton(
                    onClick = onAction,
                    contentPadding = PaddingValues(horizontal = AppSpacing.Sm),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text(
                        actionLabel,
                        style = AppTypography.LabelSmall,
                        color = when (tone) {
                            BannerTone.Success -> semantics.onSuccessContainer
                            BannerTone.Warning -> semantics.onWarningContainer
                        }
                    )
                }
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "关闭",
                    tint = when (tone) {
                        BannerTone.Success -> semantics.onSuccessContainer
                        BannerTone.Warning -> semantics.onWarningContainer
                    },
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ImportProgressCard(
    progress: GameImportViewModel.ImportProgress,
    onCancel: () -> Unit
) {
    val isDark = LocalIsDark.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppSpacing.Corner.Lg),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (isDark) 0.97f else 0.95f),
        tonalElevation = AppElevation.Level2,
        border = BorderStroke(
            AppSpacing.Border.Thin,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.4f)
        )
    ) {
        Column(Modifier.padding(AppSpacing.Md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "正在导入 ${progress.index}/${progress.total}",
                    style = AppTypography.LabelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onCancel) { Text("停止") }
            }
            LinearProgressIndicator(
                progress = { progress.fraction.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(AppSpacing.Xs))
            Text(
                "${progress.fileName} · ${progress.message}",
                style = AppTypography.CaptionSmall,
                color = secondaryTextColor(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun KindBadge(kind: GameAssetKind) {
    val color = when (kind) {
        GameAssetKind.LIVE2D -> MaterialTheme.colorScheme.primary
        GameAssetKind.SD_CHAR -> MaterialTheme.colorScheme.secondary
        GameAssetKind.DYNAMIC_SKIN -> MaterialTheme.colorScheme.tertiary
        GameAssetKind.PAINTING -> MaterialTheme.colorScheme.primary
        GameAssetKind.LOADING_BG -> MaterialTheme.colorScheme.secondary
    }
    Surface(
        shape = RoundedCornerShape(AppSpacing.Corner.Sm),
        color = color.copy(alpha = 0.16f)
    ) {
        Text(
            kind.shortLabel,
            style = AppTypography.LabelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
internal fun AssetDetailSheet(
    asset: GameAssetInfo,
    displayName: String,
    sizeText: String,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.Screen.Horizontal)
            .padding(bottom = AppSpacing.Xl)
    ) {
        Text(displayName, style = AppTypography.TitleMedium, fontWeight = FontWeight.Bold)
        Text(
            "${asset.kind.label} · ${asset.id}",
            style = AppTypography.CaptionSmall,
            color = secondaryTextColor(),
            modifier = Modifier.padding(bottom = AppSpacing.Md)
        )

        DetailRow("类型", asset.kind.description)
        when {
            asset.isSpine -> {
                DetailRow("骨骼", "${asset.skeletons.size} 套 · 默认 ${asset.primarySkeleton ?: "-"}")
                DetailRow("图集页", "${asset.pageCount} 页")
                asset.spineVersion?.let { DetailRow("Spine 版本", it) }
            }
            asset.isImage -> {
                if (asset.imageWidth > 0) {
                    DetailRow("分辨率", "${asset.imageWidth}×${asset.imageHeight}")
                }
                // 立绘才有「几层合成」的概念；过场图是整张图
                when (asset.paintingMode) {
                    "layout" -> DetailRow("合成", "${asset.paintingLayers} 层（背景/人物/舰装）")
                    "mesh" -> DetailRow("合成", "网格还原（碎片图集）")
                    "raw" -> DetailRow("合成", "原始贴图")
                }
            }
            else -> {
                if (asset.pageCount > 0) DetailRow("贴图", "${asset.pageCount} 张")
            }
        }
        DetailRow("占用", "$sizeText · ${asset.fileCount} 个文件")
        asset.sourceNote?.let { DetailRow("备注", it) }

        Spacer(Modifier.height(AppSpacing.Lg))
        Text(
            "导出为 ZIP 资源包：保留可被外部软件加载的标准模型文件与完整引用，并附格式清单。",
            style = AppTypography.CaptionSmall,
            color = secondaryTextColor(),
            modifier = Modifier.padding(bottom = AppSpacing.Md)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.Md)) {
            BlyyButton(
                text = "打开",
                onClick = onOpen,
                icon = Icons.Rounded.ViewInAr,
                modifier = Modifier.weight(1f)
            )
            BlyyButton(
                text = "导出资源包",
                onClick = onExport,
                variant = BlyyButtonVariant.Secondary,
                icon = Icons.Rounded.SaveAlt,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(AppSpacing.Sm))
        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.Md)) {
            BlyyButton(
                text = "重命名",
                onClick = onRename,
                variant = BlyyButtonVariant.Secondary,
                icon = Icons.Rounded.Edit,
                modifier = Modifier.weight(1f)
            )
            BlyyButton(
                text = "删除",
                onClick = onDelete,
                variant = BlyyButtonVariant.Secondary,
                icon = Icons.Rounded.DeleteOutline,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = AppTypography.BodyMedium, color = secondaryTextColor())
        Text(
            value,
            style = AppTypography.BodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = AppSpacing.Md)
        )
    }
}

/**
 * 次级文字色：暗色下把 onSurfaceVariant 向 onSurface 混 45%，提升小字号对比度
 * （与 Live2D 皮肤库的视觉处理保持一致）。
 */
@Composable
private fun secondaryTextColor(): Color = if (LocalIsDark.current) {
    lerp(
        MaterialTheme.colorScheme.onSurfaceVariant,
        MaterialTheme.colorScheme.onSurface,
        0.45f
    )
} else {
    MaterialTheme.colorScheme.onSurfaceVariant
}

/**
 * 资源在列表/选中表里的唯一键。
 *
 * 同一个 id 可能同时存在于立绘与动态皮肤，裸 id 会撞车，必须带上 kind。
 */
private fun keyOfAsset(asset: GameAssetInfo): String = "${asset.kind.key}/${asset.id}"

/**
 * 卡片封面的兜底渐变。
 *
 * 提到文件级：原先每个卡片在组合期都 `Brush.verticalGradient(...)` 新建一个 ShaderBrush，
 * 一屏 20 张卡片滚动时就是每秒上千次分配。这里只依赖静态色板，可以安全地做成常量。
 */
private val CoverGradientBrush = Brush.verticalGradient(AppColors.Live2DViewer.CoverGradient)
