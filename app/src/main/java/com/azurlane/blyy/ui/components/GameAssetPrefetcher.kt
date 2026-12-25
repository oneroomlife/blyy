package com.azurlane.blyy.ui.components

import android.content.Context
import coil.Coil
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.azurlane.blyy.util.GameBackdropResolver
import com.azurlane.blyy.util.gameimport.GameAssetInfo
import com.azurlane.blyy.util.gameimport.GameAssetKind
import com.azurlane.blyy.util.gameimport.GameAssetViewerHandoff
import com.azurlane.blyy.util.gameimport.SpineBinaryHeader
import com.azurlane.blyy.util.gameimport.SpineSkinGrouping
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

/**
 * 资源点击时的并行预热器。
 *
 * 导航与预取同时发生，查看器无需再从零开始：
 * - 元信息快照登记到 [GameAssetViewerHandoff]（同步、零 IO）；
 * - 虚化背景提前进入 [GaussianBlurBackdropCache]，进页首帧即可绘制；
 * - 动态皮肤同伴目录后台解析，首帧即可交给多图层合成；
 * - 图片型资源按查看器同一内存键预取原图，列表→查看器过渡期间完成大部分解码。
 *
 * 预取失败全部静默：查看器内仍有低清占位图与正常加载路径，不影响打开资源。
 */
object GameAssetPrefetcher {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun prepare(context: Context, asset: GameAssetInfo) {
        GameAssetViewerHandoff.put(asset)
        val app = context.applicationContext

        // Spine：后台解析同伴层目录并预热「混合模式探测」，让 GL 线程拿到图集前
        // 少做一次完整的骨骼解析（Spine4BlendModeProbe 结果带文件指纹缓存）。
        if (asset.isSpine) {
            scope.launch {
                val layers = if (asset.kind == GameAssetKind.DYNAMIC_SKIN) {
                    runCatching { SpineSkinGrouping.companionDirs(asset.dir, asset.id) }
                        .getOrDefault(listOf(asset.dir))
                        .also { GameAssetViewerHandoff.putLayers(asset.kind, asset.id, it) }
                } else {
                    emptyList()
                }
                prewarmBlendModeProbes(asset, layers)
            }
        }

        // 虚化底图只有 80px，预取成本极低；与查看器共用 gate/缓存，不会重复解码。
        GameBackdropResolver.forAsset(asset)?.let { source ->
            scope.launch {
                runCatching { GaussianBlurBackdropCache.load(app, source) }
            }
        }

        // 仅图片型有成品预览文件；Spine 动态皮肤由 GL 加载，使用占位海报过渡。
        if (asset.isImage) {
            val file = asset.previewFile?.takeIf { it.isFile } ?: return
            val viewerKey = asset.viewerPreviewCacheKey ?: return
            val request = ImageRequest.Builder(app)
                .data(file)
                .size(Size.ORIGINAL)
                .memoryCacheKey(viewerKey)
                // 本地已解码过的文件无需在磁盘图片缓存里再存一份原图拷贝
                .diskCachePolicy(CachePolicy.DISABLED)
                .allowRgb565(false)
                .crossfade(false)
                .build()
            runCatching { Coil.imageLoader(app).enqueue(request) }
        }
    }

    /**
     * 提前探测各骨骼是否含 Screen/Additive/Multiply 槽。该探测需要完整解析一次
     * `.skel`，原本串行压在 GL 线程的图集加载之前；点击时在 IO 线程先跑完，
     * GL 线程只需查缓存，直接开始 PNG 解码/上传。
     */
    private fun prewarmBlendModeProbes(asset: GameAssetInfo, layerDirs: List<File>) {
        val primary = asset.primarySkeleton ?: return
        val candidates = if (asset.kind == GameAssetKind.DYNAMIC_SKIN) {
            runCatching {
                SpineLayerComposer.resolve(
                    primaryDirPath = asset.dir.absolutePath,
                    primaryAssetName = primary,
                    extraDirPaths = layerDirs.map { it.absolutePath }
                )
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val skelFiles = if (candidates.isNotEmpty()) {
            candidates.map { File(it.dirPath, "${it.assetName}.skel") }
        } else {
            listOf(File(asset.dir, "$primary.skel"))
        }
        for (skelFile in skelFiles) {
            if (!skelFile.isFile) continue
            val major = runCatching { SpineBinaryHeader.readVersion(skelFile) }
                .getOrNull()
                ?.substringBefore('.')
                ?.toIntOrNull()
            if (major != null && major >= 4) {
                Spine4BlendModeProbe.requiresPremultipliedAlpha(skelFile)
            } else {
                Spine38BlendModeProbe.requiresPremultipliedAlpha(skelFile)
            }
        }
    }
}
