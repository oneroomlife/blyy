package com.azurlane.blyy.ui.screens.gameimport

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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.WarningAmber
import com.azurlane.blyy.ui.miuix.BlyyCircularProgressIndicator as CircularProgressIndicator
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
import com.azurlane.blyy.ui.miuix.LocalMiuixTopBarBackdrop
import com.azurlane.blyy.ui.miuix.MiuixGlassScreenScaffold
import com.azurlane.blyy.ui.miuix.MiuixProgressiveGlassTabs
import com.azurlane.blyy.ui.miuix.isMiuixUi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.azurlane.blyy.ui.components.GaussianBlurBackdrop
import com.azurlane.blyy.ui.components.GameAssetPrefetcher
import com.azurlane.blyy.ui.theme.AppColors
import com.azurlane.blyy.ui.theme.AppElevation
import com.azurlane.blyy.ui.theme.AppSpacing
import com.azurlane.blyy.ui.theme.AppTypography
import com.azurlane.blyy.ui.theme.LocalIsDark
import com.azurlane.blyy.ui.theme.LocalSemanticColors
import com.azurlane.blyy.ui.theme.LocalUiStyle
import com.azurlane.blyy.ui.theme.isCommandCenter
import com.azurlane.blyy.util.GameBackdropResolver
import com.azurlane.blyy.util.gameimport.GameAssetInfo
import com.azurlane.blyy.util.gameimport.GameAssetKind
import com.azurlane.blyy.util.gameimport.GameBundleEntry
import com.azurlane.blyy.util.gameimport.ShellState
import com.azurlane.blyy.viewmodel.GameImportIntent
import com.azurlane.blyy.viewmodel.GameImportTab
import com.azurlane.blyy.viewmodel.GameImportViewModel
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import kotlinx.coroutines.delay

/**
 * 游戏资源导入（独立功能）。
 *
 * 与 Live2D 皮肤库分离：本页面对「游戏资源包」负责到底——扫描、导入、状态、库管理与查看；
 * Live2D 皮肤库只保留本地模型文件夹 / zip 导入，两边共享同一份产物目录。
 *
 * 支持的资源类型（自动识别，无需用户指定）：
 * - `live2d` → Cubism 模型（复用既有提取器）
 * - `char` → Spine SD 小人
 * - `spinepainting` → Spine 动态皮肤
 * - `painting` → 静态立绘
 */
@OptIn(
    ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)
@Composable
fun GameImportScreen(
    onBack: () -> Unit,
    onOpenLive2d: (id: String, name: String) -> Unit,
    onOpenAsset: (kind: GameAssetKind, id: String, name: String) -> Unit,
    initialKind: GameAssetKind? = null
) {
    val viewModel: GameImportViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // 列表点击 → 视图渲染的交接：把已读好的资源快照同步交给查看器，
    // 并并行预热原图、虚化背景与动态皮肤图层目录（不阻塞导航）。
    fun openImportedAsset(asset: GameAssetInfo, name: String) {
        GameAssetPrefetcher.prepare(context, asset)
        onOpenAsset(asset.kind, asset.id, name)
    }

    // 搜索词必须 rememberSaveable：点「查看」进查看器再返回时，NavHost 会重建本页，
    // `remember` 的状态随组合销毁 —— 用户回到列表发现搜索栏空了、列表回到全量，
    // 要从几千条里重新找一遍。（其余对话框状态不需要保存：返回时不该自动弹窗。）
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var detailAsset by remember { mutableStateOf<GameAssetInfo?>(null) }
    var deleteTarget by remember { mutableStateOf<GameAssetInfo?>(null) }
    var renameTarget by remember { mutableStateOf<GameAssetInfo?>(null) }
    var renameText by remember { mutableStateOf("") }

    LaunchedEffect(initialKind) {
        if (initialKind != null) viewModel.onIntent(GameImportIntent.SelectKind(initialKind))
    }

    // 上千条条目时，每敲一个字都要把全部条目（含舰名反查）过一遍过滤器。
    // 这里只给「结果列表」加 120ms 防抖：输入框本身仍是本地 state，回显零延迟。
    // 防抖值也要随搜索词一起恢复，否则返回瞬间列表会先闪一次全量再收敛
    var debouncedQuery by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(searchQuery, state.entriesRevision) {
        if (searchQuery.isBlank() || state.entries.size < SearchDebounceThreshold) {
            debouncedQuery = searchQuery
        } else {
            delay(SearchDebounceMillis)
            debouncedQuery = searchQuery
        }
    }

    // 提示横幅 8 秒自动收起；带「撤销」的横幅不自动收起 —— 撤销必须由用户主动点，
    // 否则按钮可能在用户抬手前就消失了。
    // key 用 messageSeq 而不是文案：连续两条「已导入 1 个资源」是不同事件，按文案做 key
    // 时新横幅会继承上一条的剩余倒计时（表现为闪一下就没了）。
    LaunchedEffect(state.messageSeq, state.batchAction) {
        if (state.batchMessage != null && state.batchAction == null) {
            delay(8000)
            viewModel.onIntent(GameImportIntent.ConsumeMessage)
        }
    }

    // key 用版本号而不是 state.entries：后者是几千条记录，每次重组做一次结构比较
    // （List.equals 逐元素）比重新过滤还贵，而版本号是 O(1) 的 Int 比较。
    //
    // 排序已经由 ViewModel 在后台算好（state.sortedEntries），这里只做「类型 + 搜索」筛选，
    // 顺序直接沿用 —— 切升/降序时不需要再过滤一遍全表。
    val filteredEntries = remember(
        state.entriesRevision,
        state.sortRevision,
        state.sortOrder,
        state.kindFilter,
        debouncedQuery
    ) {
        val ordered = if (state.sortedEntries.isEmpty()) state.filteredEntries else state.sortedEntries
        val scoped = if (state.kindFilter == null) ordered else ordered.filter { it.kind == state.kindFilter }
        if (debouncedQuery.isBlank()) {
            scoped
        } else {
            val names = state.entryNames
            scoped.filter {
                it.displayName.contains(debouncedQuery, ignoreCase = true) ||
                    it.fileName.contains(debouncedQuery, ignoreCase = true) ||
                    names[it.path]?.contains(debouncedQuery, ignoreCase = true) == true
            }
        }
    }

    // 背景取当前排在最前的已导入资源（随类型 / 排序变化）：导入页与资源库
    // 即使在「资源包」分区也能看到一份来自游戏资源内容的虚化氛围，空库时自然退回主题底。
    // 用 libraryRevision / sortRevision 这两个 Int 当 key，不比较几千条 GameAssetInfo。
    val backdropSource = remember(
        state.libraryRevision,
        state.sortRevision,
        state.kindFilter
    ) {
        // 只认后台算好的最终顺序：缓存预填 / 扫描途中 sortedAssets 尚空时先保持主题底，
        // 避免先按旧顺序模糊一张、排序完成又换另一张，白做一次解码。
        val ordered = state.sortedAssets
        val scoped = state.kindFilter?.let { kind -> ordered.filter { it.kind == kind } } ?: ordered
        scoped.firstNotNullOfOrNull(GameBackdropResolver::forAsset)
    }
    val isDark = LocalIsDark.current
    val commandCenter = LocalUiStyle.current.isCommandCenter()
    val surfaceContainer = MaterialTheme.colorScheme.surfaceContainer
    val backdropFallback = remember(isDark, commandCenter, surfaceContainer) {
        when {
            !commandCenter -> SolidColor(surfaceContainer)
            isDark -> AppColors.Gradient.BackgroundDark()
            else -> AppColors.Gradient.BackgroundLight()
        }
    }
    // 背景始终是装饰层：用主题容器色的渐变遮罩压住高亮像素，保证 Tab、排序提示、
    // 容量统计等直接铺在背景上的文字仍有足够对比度（暗色压暗、亮色提亮）。
    val backdropScrim = remember(isDark, surfaceContainer) {
        Brush.verticalGradient(
            if (isDark) {
                listOf(
                    surfaceContainer.copy(alpha = 0.36f),
                    surfaceContainer.copy(alpha = 0.48f),
                    surfaceContainer.copy(alpha = 0.62f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.58f),
                    surfaceContainer.copy(alpha = 0.68f),
                    surfaceContainer.copy(alpha = 0.80f)
                )
            }
        )
    }

    val tabBody: @Composable (Dp) -> Unit = { topInset ->
        when (state.tab) {
            GameImportTab.BUNDLES -> BundlesTab(
                topInset = topInset,
                state = state,
                viewModel = viewModel,
                entries = filteredEntries,
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                onImport = { entry -> viewModel.onIntent(GameImportIntent.ImportEntry(entry)) },
                onImportAll = { paths ->
                    viewModel.onIntent(GameImportIntent.ImportPending(paths))
                },
                onOpen = { entry ->
                    val name = viewModel.displayNameOfEntry(entry)
                    if (entry.kind == GameAssetKind.LIVE2D) onOpenLive2d(entry.assetId, name)
                    else {
                        val cached = state.assets[entry.kind]
                            ?.firstOrNull { it.id == entry.assetId }
                        if (cached != null) openImportedAsset(cached, name)
                        else onOpenAsset(entry.kind, entry.assetId, name)
                    }
                },
                onSetSecretary = { entry ->
                    viewModel.onIntent(
                        GameImportIntent.SetAsSecretary(entry.kind, entry.assetId)
                    )
                }
            )

            GameImportTab.LIBRARY -> LibraryTab(
                topInset = topInset,
                state = state,
                viewModel = viewModel,
                onOpen = { asset ->
                    val name = viewModel.displayNameFor(asset)
                    if (asset.kind == GameAssetKind.LIVE2D) onOpenLive2d(asset.id, name)
                    else openImportedAsset(asset, name)
                },
                onDetail = { detailAsset = it },
                onRequestRename = { asset ->
                    renameTarget = asset
                    renameText = asset.id
                },
                onExport = { assets ->
                    viewModel.onIntent(
                        GameImportIntent.ExportAssets(assets.map { it.kind to it.id })
                    )
                },
                onGoBundles = { viewModel.onIntent(GameImportIntent.SelectTab(GameImportTab.BUNDLES)) }
            )
        }
    }

    val headerBottom: @Composable () -> Unit = {
        // Tab 文案只依赖「条目数 / 库内资源数」这两个数字：remember 一下，
        // 避免每次重组都新建一个 List 让标签行整行重组
        val tabLabels = remember(state.entries.size, state.totalAssets) {
            GameImportTab.entries.map { "${it.label}${countSuffix(state, it)}" }
        }
        val selectedTabIndex = GameImportTab.entries.indexOf(state.tab)
        val onTabSelected: (Int) -> Unit = { index ->
            viewModel.onIntent(GameImportIntent.SelectTab(GameImportTab.entries[index]))
        }
        // Miuix：顶栏子树内有页面级 backdrop 时改走透明渐进模糊胶囊，
        // 与船坞分段标签同一视觉；无 backdrop/旧主题保持官方实底 TabRow。
        val topBarBackdrop = LocalMiuixTopBarBackdrop.current
        if (isMiuixUi() && topBarBackdrop != null) {
            val tabsModifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
            if (isRuntimeShaderSupported()) {
                MiuixProgressiveGlassTabs(
                    tabs = tabLabels,
                    selectedIndex = selectedTabIndex,
                    onSelect = onTabSelected,
                    backdrop = topBarBackdrop,
                    modifier = tabsModifier
                )
            } else {
                // API<33 无 RuntimeShader：走官方 GlassSegmentedTabRow 自带实底降级。
                GlassSegmentedTabRow(
                    tabs = tabLabels,
                    selectedIndex = selectedTabIndex,
                    onSelect = onTabSelected,
                    backdrop = topBarBackdrop,
                    modifier = tabsModifier,
                    surfaceAlpha = 1f
                )
            }
        } else {
            BlyyTabRow(
                tabs = tabLabels,
                selectedIndex = selectedTabIndex,
                onTabSelected = onTabSelected
            )
        }
        // 设备提示 / 结果横幅 / 错误横幅：Tab 之外统一渲染，资源库里操作也有反馈
        GameImportStatusBar(
            state = state,
            onIntent = { viewModel.onIntent(it) }
        )
    }

    if (isMiuixUi()) {
        // Miuix：渐变底图作为录制层 underlay，Tab 行与状态条进入 GlassTopAppBar.bottomContent，
        // 顶栏改走官方渐进模糊带；内容滚动到头部下方时透出虚化效果。
        MiuixGlassScreenScaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            underlay = {
                GaussianBlurBackdrop(
                    source = backdropSource,
                    fallbackBrush = backdropFallback,
                    scrimBrush = backdropScrim,
                    imageAlpha = 0.97f,
                    modifier = Modifier.fillMaxSize()
                ) {}
            },
            topBar = {
                BlyyTopBar(
                    title = "游戏资源导入",
                    subtitle = if (state.entries.isEmpty()) {
                        "支持 Live2D / SD 小人 / 动态皮肤 / 静态立绘"
                    } else {
                        "${state.importedCount}/${state.entries.size} 已导入 · 库内 ${state.totalAssets} 个资源"
                    },
                    onBackClick = onBack,
                    actions = {
                        IconButton(
                            onClick = { viewModel.onIntent(GameImportIntent.Scan) },
                            enabled = !state.busy
                        ) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "重新扫描",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    bottomContent = headerBottom
                )
            }
        ) { padding ->
            tabBody(padding.calculateTopPadding())
        }
    } else {
        GaussianBlurBackdrop(
            source = backdropSource,
            fallbackBrush = backdropFallback,
            scrimBrush = backdropScrim,
            imageAlpha = 0.97f,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(Modifier.fillMaxSize()) {
                BlyyTopBar(
                    title = "游戏资源导入",
                    subtitle = if (state.entries.isEmpty()) {
                        "支持 Live2D / SD 小人 / 动态皮肤 / 静态立绘"
                    } else {
                        "${state.importedCount}/${state.entries.size} 已导入 · 库内 ${state.totalAssets} 个资源"
                    },
                    onBackClick = onBack,
                    actions = {
                        IconButton(
                            onClick = { viewModel.onIntent(GameImportIntent.Scan) },
                            enabled = !state.busy
                        ) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "重新扫描",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )
                headerBottom()
                tabBody(0.dp)
            }
        }
    }

    // ---- 导出进度（模态；完成/失败/取消后由 exportProgress=null 自动收起） ----
    state.exportProgress?.let { progress ->
        GameExportProgressDialog(
            progress = progress,
            onCancel = { viewModel.onIntent(GameImportIntent.CancelExport) }
        )
    }

    // ---- 资源详情 ----
    detailAsset?.let { asset ->
        ModalBottomSheet(onDismissRequest = { detailAsset = null }) {
            AssetDetailSheet(
                asset = asset,
                displayName = viewModel.displayNameFor(asset),
                sizeText = viewModel.formatSize(asset.sizeBytes),
                onOpen = {
                    detailAsset = null
                    val name = viewModel.displayNameFor(asset)
                    if (asset.kind == GameAssetKind.LIVE2D) onOpenLive2d(asset.id, name)
                    else openImportedAsset(asset, name)
                },
                onRename = {
                    renameTarget = asset
                    renameText = asset.id
                    detailAsset = null
                },
                onExport = {
                    detailAsset = null
                    viewModel.onIntent(GameImportIntent.ExportAssets(listOf(asset.kind to asset.id)))
                },
                onDelete = {
                    deleteTarget = asset
                    detailAsset = null
                }
            )
        }
    }

    // ---- 删除确认 ----
    deleteTarget?.let { asset ->
        BlyyConfirmDialog(
            title = "删除资源？",
            message = "「${viewModel.displayNameFor(asset)}」（${viewModel.formatSize(asset.sizeBytes)}）将被永久删除，" +
                "游戏资源包本身不受影响，可随时重新导入。",
            confirmText = "删除",
            onConfirm = {
                viewModel.onIntent(GameImportIntent.DeleteAsset(asset.kind, asset.id))
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
            isDestructive = true,
            icon = Icons.Rounded.DeleteOutline
        )
    }

    // ---- 重命名 ----
    renameTarget?.let { asset ->
        BlyyFormDialog(
            onDismiss = { renameTarget = null },
            title = "重命名资源",
            icon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
            text = {
                Column {
                    Text(
                        "只改资源目录名，骨骼与图集内部引用均为相对路径，重命名安全。",
                        style = AppTypography.CaptionSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = AppSpacing.Md)
                    )
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        singleLine = true,
                        label = { Text("资源名称") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.onIntent(GameImportIntent.RenameAsset(asset.kind, asset.id, renameText))
                        renameTarget = null
                    },
                    enabled = renameText.isNotBlank()
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("取消") }
            }
        )
    }
}

private fun countSuffix(state: GameImportViewModel.State, tab: GameImportTab): String = when (tab) {
    GameImportTab.BUNDLES -> if (state.entries.isEmpty()) "" else " ${state.entries.size}"
    GameImportTab.LIBRARY -> if (state.totalAssets == 0) "" else " ${state.totalAssets}"
}

/** 条目数达到这个规模后，搜索才需要防抖（小列表即时过滤更跟手） */
private const val SearchDebounceThreshold = 500

/** 搜索防抖窗口：略大于一帧，足以吃掉连续击键 */
private const val SearchDebounceMillis = 120L
