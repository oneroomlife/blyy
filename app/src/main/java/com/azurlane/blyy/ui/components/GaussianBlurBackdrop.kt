package com.azurlane.blyy.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.azurlane.blyy.util.BlurBackdropSource
import com.azurlane.blyy.util.GaussianBlur
import com.azurlane.blyy.util.calculateBackdropSampleSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.withContext
import kotlin.math.min

/** 背景图淡入时长：只播一次，不影响卡片列表 / 模型渲染的帧预算 */
private const val BackdropFadeInMillis = 220

/**
 * 以游戏资源内容为底图的高斯模糊背景。
 *
 * 分层（自底向上）：
 * 1. 主题渐变兜底（无资源 / 尚在加载 / 解码失败时保持原有观感）；
 * 2. 80×80 预模糊位图，按 [ContentScale.Crop] 居中铺满；
 * 3. 由调用方提供的静态遮罩渐变，保证文字与图标的对比度；
 * 4. 页面内容。
 *
 * 性能约定：
 * - 模糊只在后台线程做一次，产物缓存在 [GaussianBlurBackdropCache]，同一资源
 *   再次进入 / 列表与查看器共用时零解码；
 * - 绘制阶段只做一次小纹理双线性放大 + 一次矩形渐变，不创建 RenderEffect，
 *   不使用每帧动画或 AGSL，滚动列表、播放 Spine / Live2D 时没有额外 GPU 模糊开销；
 * - 加载限定在页面处于 STARTED 生命周期时进行，离开页面自动取消等待。
 *
 * @param source 资源图片；`null` 表示只显示兜底渐变
 * @param fallbackBrush 兜底背景（调用方 remember，避免每次重组新建 ShaderBrush）
 * @param scrimBrush 覆盖在背景图上的提亮/压暗遮罩，可为 null
 * @param imageAlpha 背景图本身的不透明度（0..1）
 */
@Composable
fun GaussianBlurBackdrop(
    source: BlurBackdropSource?,
    fallbackBrush: Brush,
    scrimBrush: Brush? = null,
    modifier: Modifier = Modifier,
    imageAlpha: Float = 1f,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current
    val sourceKey = source?.cacheKey

    // 资源切换时 remember 立即重置：命中的新图同步出现，未命中的先回兜底渐变，
    // 不把上一个资源的模糊底图留在屏幕上造成错配。
    var bitmap by remember(sourceKey) {
        mutableStateOf(source?.let { GaussianBlurBackdropCache.peek(it.cacheKey) })
    }
    LaunchedEffect(sourceKey, lifecycleOwner) {
        val active = source ?: return@LaunchedEffect
        if (bitmap != null) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            if (bitmap == null) {
                bitmap = GaussianBlurBackdropCache.load(context, active)
            }
        }
    }

    // 在 graphicsLayer 的 lambda 里读取动画值：只触发绘制阶段透明度更新，
    // 淡入期间不重组宿主页面。
    val fade = animateFloatAsState(
        targetValue = if (bitmap != null) 1f else 0f,
        animationSpec = tween(durationMillis = BackdropFadeInMillis),
        label = "resourceBackdropFade"
    )

    Box(modifier = modifier.background(fallbackBrush)) {
        val frame = bitmap
        if (frame != null) {
            Image(
                bitmap = frame,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Low,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = fade.value * imageAlpha }
            )
        }
        if (scrimBrush != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind { drawRect(brush = scrimBrush) }
            )
        }
        content()
    }
}

/**
 * 进程内模糊底图缓存。
 *
 * 每张 80×80 ARGB_8888 仅 25KB，1MB 上限可容纳约 40 张，足够覆盖
 * 资源库首屏与查看器来回切换，同时远小于 Coil 的预览图缓存。
 * 同时只允许一个解码/模糊任务占用后台 CPU，避免滚动时多个大图同时
 * 解码抢主线程调度（单张背景图解码像素上限也限制在 192px 内）。
 */
internal object GaussianBlurBackdropCache {
    private const val TAG = "GaussianBlurBackdrop"
    private const val OUTPUT_SIDE = 80
    private const val BLUR_RADIUS = 16
    private const val MAX_DECODE_SIDE = 192
    private const val MAX_CACHE_BYTES = 1024 * 1024

    private val cache = object : LruCache<String, ImageBitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            value.width * value.height * 4
    }

    private val gate = Semaphore(permits = 1)

    fun peek(key: String): ImageBitmap? = cache.get(key)

    suspend fun load(context: Context, source: BlurBackdropSource): ImageBitmap? {
        peek(source.cacheKey)?.let { return it }
        gate.acquire()
        try {
            peek(source.cacheKey)?.let { return it }
            val image = try {
                decodeAndBlur(context, source)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "背景图解码失败：${source.cacheKey}", e)
                null
            } ?: return null
            cache.put(source.cacheKey, image)
            return image
        } finally {
            gate.release()
        }
    }

    /** 磁盘/Asset 解码走 IO 线程，纯像素的裁剪缩放与高斯模糊走 CPU 调度线程 */
    private suspend fun decodeAndBlur(
        context: Context,
        source: BlurBackdropSource
    ): ImageBitmap? {
        val decoded = withContext(Dispatchers.IO) {
            decodeDownsampled(context, source)
        } ?: return null
        return withContext(Dispatchers.Default) {
            blurDownsampled(decoded)?.asImageBitmap()
        }
    }

    private fun blurDownsampled(decoded: Bitmap): Bitmap? {
        var cropped: Bitmap? = null
        var scaled: Bitmap? = null
        try {
            // 居中裁成正方形再缩到 80×80：背景最终是 Crop 铺满，先裁后缩只处理
            // 真正会显示的区域，也避免超宽图缩成细条后再放大。
            val side = min(decoded.width, decoded.height)
            cropped = if (decoded.width == side && decoded.height == side) {
                decoded
            } else {
                Bitmap.createBitmap(
                    decoded,
                    (decoded.width - side) / 2,
                    (decoded.height - side) / 2,
                    side,
                    side
                )
            }
            scaled = if (cropped.width == OUTPUT_SIDE && cropped.height == OUTPUT_SIDE) {
                cropped
            } else {
                Bitmap.createScaledBitmap(cropped, OUTPUT_SIDE, OUTPUT_SIDE, true)
            }
            val pixels = IntArray(OUTPUT_SIDE * OUTPUT_SIDE)
            scaled.getPixels(pixels, 0, OUTPUT_SIDE, 0, 0, OUTPUT_SIDE, OUTPUT_SIDE)
            // 用不透明颜色场：透明图集页在模糊后会把资源主色铺满整个背景，
            // 不会因为 alpha 太低而在遮罩下变成一片深色。
            val blurred = GaussianBlur.blurArgbToOpaqueField(
                pixels = pixels,
                width = OUTPUT_SIDE,
                height = OUTPUT_SIDE,
                radius = BLUR_RADIUS
            )
            // 整张图全透明（坏资源 / 空贴图）时不缓存也不绘制，让主题渐变继续兜底。
            if (blurred.none { (it ushr 24) != 0 }) return null
            return Bitmap.createBitmap(blurred, OUTPUT_SIDE, OUTPUT_SIDE, Bitmap.Config.ARGB_8888)
        } finally {
            // 中间位图用完即回收；写入缓存的是最后新建的输出位图，不受影响。
            listOfNotNull(decoded, cropped, scaled).distinct().forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
    }

    /**
     * 只解码一份很小的位图：
     * ① `inSampleSize` 按「短边尽量不低于 80px」降采样；
     * ② 再保证任一边不超过 [MAX_DECODE_SIDE]，防止极端长图解码出上百万像素。
     * 全尺寸 1920×1080 立绘在这里只产出约 120×67（约 32KB），不会整图进内存。
     */
    private fun decodeDownsampled(context: Context, source: BlurBackdropSource): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val file = source.file
        val assetPath = source.assetPath
        when {
            file != null -> {
                if (!file.isFile) return null
                BitmapFactory.decodeFile(file.path, bounds)
            }
            assetPath != null -> {
                runCatching {
                    context.assets.open(assetPath).use {
                        BitmapFactory.decodeStream(it, null, bounds)
                    }
                }.getOrNull() ?: return null
            }
            else -> return null
        }
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateBackdropSampleSize(
                width = width,
                height = height,
                outputSide = OUTPUT_SIDE,
                maxDecodeSide = MAX_DECODE_SIDE
            )
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
            inMutable = false
        }
        return if (file != null) {
            BitmapFactory.decodeFile(file.path, options)
        } else {
            runCatching {
                context.assets.open(assetPath!!).use {
                    BitmapFactory.decodeStream(it, null, options)
                }
            }.getOrNull()
        }
    }

}
