package com.azurlane.blyy.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.azurlane.blyy.util.Live2dNameResolver
import com.azurlane.blyy.util.Live2dSkinNameRegistry
import com.azurlane.blyy.util.MediaDownloader
import com.azurlane.blyy.util.gameimport.GameAssetExporter
import com.azurlane.blyy.util.gameimport.GameAssetExportTarget
import com.azurlane.blyy.util.gameimport.GameAssetInfo
import com.azurlane.blyy.util.gameimport.GameAssetKind
import com.azurlane.blyy.util.gameimport.GameAssetLibrary
import com.azurlane.blyy.util.gameimport.GameAssetNaming
import com.azurlane.blyy.util.gameimport.GameAssetViewerHandoff
import com.azurlane.blyy.util.gameimport.SpineSkinGrouping
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/**
 * 游戏资源查看器（Spine 小人 / 动态皮肤 / 静态立绘）。
 *
 * 只负责「读一个资源目录 + 展示名」；交互（拖动/缩放/复位）在渲染组件内部完成，
 * 查看器本身不再暴露动作列表 / 倍速拉条等控制项。
 * Live2D 资源仍由 [Live2dViewerViewModel] 渲染，本 VM 不处理。
 */
@HiltViewModel
class GameAssetViewerViewModel @Inject constructor(
    private val library: GameAssetLibrary,
    private val exporter: GameAssetExporter,
    private val nameResolver: Live2dNameResolver,
    private val skinNameRegistry: Live2dSkinNameRegistry,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val kind: GameAssetKind =
        GameAssetKind.fromKey(savedStateHandle.get<String>("kind")) ?: GameAssetKind.SD_CHAR

    private val assetId: String = savedStateHandle.get<String>("assetId").orEmpty()

    data class State(
        val kind: GameAssetKind,
        val loading: Boolean = true,
        val asset: GameAssetInfo? = null,
        val error: String? = null,
        /**
         * 动态皮肤同组图层目录（B/M/T 分包）。
         *
         * `zhibojianb` 与 `zhibojiant` 是同一皮肤的相邻两个资源；打开任意一个都要把
         * 另一个目录一起交给 Spine 渲染器合成，否则只显示背景或只显示人物。
         * 非分层资源/其它类型为空。
         */
        val layerDirs: List<File> = emptyList(),
        /** wiki 换装名序列快照：仅用于在真实皮肤名就绪后触发重组 */
        val skinNameSequences: Map<String, List<String>> = emptyMap(),
        /** 正在导出（按钮转圈 + 防重复点击） */
        val exporting: Boolean = false,
        /** 一次性提示（导出结果），由界面 Toast 后消费 */
        val toast: String? = null
    ) {
        /** Spine 主骨骼名（查看器只播放默认骨骼） */
        val skeleton: String? get() = asset?.primarySkeleton
    }

    /**
     * 列表点击时留下的交接快照：有它即可同步进入渲染态，不必先等一次磁盘扫描。
     * 快照超过新鲜窗口 / 直接路由进入时仍走原来的 library.find 校准路径。
     */
    private val handoff = GameAssetViewerHandoff.get(kind, assetId)

    private val _state = MutableStateFlow(
        State(
            kind = kind,
            loading = handoff == null,
            asset = handoff?.asset,
            layerDirs = handoff?.layerDirs.orEmpty()
        )
    )
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val initial = handoff
            val fresh = initial != null && GameAssetViewerHandoff.isFresh(initial)
            // 刚点击的资源直接复用列表里刚读出的快照（零 IO）：
            // 省掉重复的目录统计 / 侧车解析，导航转场第一帧就能画出标题、背景与预览。
            val asset = if (fresh) {
                initial!!.asset
            } else {
                withContext(Dispatchers.IO) {
                    runCatching { library.find(kind, assetId) }.getOrNull()
                }
            }
            val cachedLayers = initial?.layerDirs?.takeIf { fresh }
            val layerDirs = if (asset != null && kind == GameAssetKind.DYNAMIC_SKIN) {
                cachedLayers ?: withContext(Dispatchers.IO) {
                    runCatching { SpineSkinGrouping.companionDirs(asset.dir, asset.id) }
                        .getOrDefault(listOf(asset.dir))
                }
            } else {
                emptyList()
            }
            if (asset != null) {
                GameAssetViewerHandoff.putResolved(
                    asset = asset,
                    layerDirs = layerDirs.takeIf { kind == GameAssetKind.DYNAMIC_SKIN }
                )
            }
            _state.update {
                it.copy(
                    loading = false,
                    asset = asset,
                    layerDirs = layerDirs,
                    error = if (asset == null) "资源不存在或已被删除" else null
                )
            }
            // 真实换装名：先按舰名请求，就绪后经注册表钩子自动升级显示名
            if (asset != null) {
                nameResolver.baseShipName(assetId)?.let(skinNameRegistry::request)
            }
        }
        viewModelScope.launch {
            skinNameRegistry.skinSequences.collect { sequences ->
                _state.update { it.copy(skinNameSequences = sequences) }
            }
        }
    }

    /**
     * 显示名：中文舰名 + 皮肤/变体说明。
     *
     * 统一交给 [Live2dNameResolver.displayNameFor]——它内部已经处理了
     * 「换装序号（`_4`）」「形态后缀（`_hx` / `_doa` / `_rw` / `_n`）」
     * 与「纯字母数字舰名（`2b` / `a2`）」的大小写，避免查看器与资源库
     * 各写一套导致同一资源在两个页面显示成不同名字。
     */
    fun displayName(asset: GameAssetInfo): String = nameResolver.displayNameFor(asset.id)

    /**
     * 导出当前图片型资源到 `Downloads/BLYY/...`。
     *
     * 文件名 = `<显示名>_<资源 id>.png`：显示名方便人找，id 保证不同皮肤不重名。
     */
    fun export(asset: GameAssetInfo) {
        if (_state.value.exporting) return
        viewModelScope.launch {
            _state.update { it.copy(exporting = true) }
            val result = runCatching { exporter.export(asset, displayName(asset)) }
                .getOrElse { MediaDownloader.Result.Failure(it.message ?: "导出失败") }
            val message = when (result) {
                is MediaDownloader.Result.Success ->
                    "已保存到 Downloads/${result.relativePath}/${result.displayName}"
                is MediaDownloader.Result.Failure -> "导出失败：${result.message}"
            }
            _state.update { it.copy(exporting = false, toast = message) }
        }
    }

    /**
     * 将当前 Spine 资源（SD 小人 / 动态皮肤）打成完整 ZIP 资源包。
     *
     * 动态皮肤的 B/M/T 伴随目录由打包器按资源分组自动带齐；这里不传 `layerDirs`，
     * 因为打包器会直接按库内目录重新校验整组，避免将界面临时状态作为导出依据。
     */
    fun exportPackage(asset: GameAssetInfo) {
        if (_state.value.exporting) return
        viewModelScope.launch {
            _state.update { it.copy(exporting = true) }
            try {
                val result = exporter.exportPackages(
                    listOf(GameAssetExportTarget(asset, displayName(asset)))
                )
                _state.update {
                    it.copy(
                        exporting = false,
                        toast = "已导出到 Downloads/${result.relativePath}/${result.archiveName}"
                    )
                }
            } catch (c: kotlinx.coroutines.CancellationException) {
                _state.update { it.copy(exporting = false) }
                throw c
            } catch (t: Throwable) {
                val reason = t.message?.takeIf { it.isNotBlank() } ?: "未知错误"
                _state.update {
                    it.copy(
                        exporting = false,
                        toast = if (reason.startsWith("无法导出")) reason else "导出失败：$reason"
                    )
                }
            }
        }
    }

    /** 界面已展示完提示 */
    fun consumeToast() {
        _state.update { it.copy(toast = null) }
    }
}
