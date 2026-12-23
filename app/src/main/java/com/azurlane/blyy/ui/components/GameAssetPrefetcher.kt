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
import com.azurlane.blyy.util.gameimport.SpineSkinGrouping
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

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

        if (asset.kind == GameAssetKind.DYNAMIC_SKIN) {
            scope.launch {
                val layers = runCatching {
                    SpineSkinGrouping.companionDirs(asset.dir, asset.id)
                }.getOrDefault(listOf(asset.dir))
                GameAssetViewerHandoff.putLayers(asset.kind, asset.id, layers)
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
}
