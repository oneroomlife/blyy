package com.azurlane.blyy.util

import com.azurlane.blyy.util.gameimport.GameAssetInfo
import java.io.File

/**
 * 高斯模糊背景的图片来源。
 *
 * 只描述「从哪读」与「缓存键」，不持有任何 Bitmap —— 便于在组合层按稳定
 * key 做 remember，也便于将解码/模糊全部放到 IO + Default 线程。
 */
data class BlurBackdropSource(
    /** 应用可读的本地文件（导入资源、Live2D 缩略图） */
    val file: File? = null,
    /** APK 内置 assets 路径（舰娘头像兜底） */
    val assetPath: String? = null,
    /** 内存缓存唯一键：路径 + 内容版本 + 算法版本 */
    val cacheKey: String
) {
    init {
        require((file != null) != (assetPath != null)) {
            "BlurBackdropSource 必须且只能指定 file 或 assetPath"
        }
    }
}

/**
 * 游戏资源 → 模糊背景来源。
 *
 * 优先级：
 * 1. [GameAssetInfo.backdropFile]：立绘成品 / Spine 图集页 / Live2D 缩略图；
 * 2. [GameAssetInfo.previewFile]：兼容未写 backdropFile 的历史调用方；
 * 3. 舰娘头像：仅有资源目录、尚未生成缩略图时的视觉兜底。
 *
 * 返回 `null` 表示连兜底图都没有，调用方继续使用主题渐变。
 */
object GameBackdropResolver {

    /** 算法 / 采样尺寸变化时必须递增：内存缓存键随之前进（进程内缓存，不落盘） */
    private const val SCHEMA_VERSION = "blur80-v2"

    fun forAsset(asset: GameAssetInfo): BlurBackdropSource? {
        val content = asset.backdropFile?.takeIf { it.isFile }
            ?: asset.previewFile?.takeIf { it.isFile }
        if (content != null) {
            val base = forFile(content)
            // 导入管线按整目录重建：目录 mtime / 资源体积也纳入键，重新导入即便覆盖成
            // 同 mtime 同长度的文件，也不会命中旧的背景缓存。
            return base.copy(
                cacheKey = "${base.cacheKey}#asset-${asset.modifiedAt}-${asset.sizeBytes}"
            )
        }
        val avatar = asset.avatarAsset?.takeIf { it.isNotBlank() } ?: return null
        return forPackAsset("blhx_avatar/$avatar")
    }

    fun forFile(file: File): BlurBackdropSource = BlurBackdropSource(
        file = file,
        cacheKey = "file:${file.absolutePath}#${file.lastModified()}#${file.length()}@$SCHEMA_VERSION"
    )

    fun forPackAsset(assetPath: String): BlurBackdropSource = BlurBackdropSource(
        assetPath = assetPath,
        cacheKey = "asset:$assetPath@$SCHEMA_VERSION"
    )
}

/**
 * 背景采样的 BitmapFactory 降采样率。
 *
 * 目标：先把短边尽量保在 [outputSide] 以上，再把任意边压到 [maxDecodeSide] 以内，
 * 使全尺寸 1920×1080 立绘只解码约 120×67，而极端长图也不会解出百万像素。
 * 返回 2 的幂（BitmapFactory.inSampleSize 的推荐取值）。
 */
internal fun calculateBackdropSampleSize(
    width: Int,
    height: Int,
    outputSide: Int = 80,
    maxDecodeSide: Int = 192
): Int {
    if (width <= 0 || height <= 0) return 1
    var sample = 1
    while (minOf(width, height) / (sample * 2) >= outputSide) sample *= 2
    while (maxOf(width, height) / sample > maxDecodeSide) sample *= 2
    return sample
}
