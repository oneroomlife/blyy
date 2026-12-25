package com.azurlane.blyy.util.unity

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Arrays
import kotlin.math.max

/**
 * 旧贴图的**隐式预乘 alpha（PMA）检测与还原为直通 alpha**。
 *
 * 实测旧版动态皮肤图集页（`aerbien_4` / `adaerbote_4` / `aersasi`）的 PNG 没有
 * `pma: true` 声明，但半透明边缘的 RGB 已被 alpha 乘过（亮色边的 `max(RGB)/A`
 * 中位数只有 0.2~0.5）。按直通 alpha 渲染时这些像素会被再乘一次 alpha：
 * 轮廓发黑、半透明过渡变透明，用户看到的就是「透明接缝」。
 *
 * 注意不能按整体 `RGB<=A` 的比例判断：黑色线稿天然 RGB≈0，哪怕直通图也会
 * 大部分满足 `RGB<=A`。这里只看**有颜色的半透明像素**（`maxRGB >= 24`）：
 * - 预乘图：`maxRGB` 基本不会超过 `A`（留 3 级舍入误差），且 `maxRGB/A` 中位数 <= 0.95；
 * - 直通图：亮的抗锯齿边大量 `RGB > A`，`okFraction` 明显低于 0.98 或中位数接近 1。
 *
 * 判定成功后按 `RGB' = clamp(RGB * 255 / A)` 还原为直通色，alpha 保持不变。
 * 纯 Kotlin，可直接单测；像素缓冲为 RGBA8888 字节（与 `Pixmap.getPixels()` 一致）。
 */
internal object PremultipliedAlpha {

    private const val MIN_ALPHA = 16
    private const val MAX_ALPHA = 235
    private const val COLORED_THRESHOLD = 24
    private const val ROUNDING_TOLERANCE = 3
    private const val MIN_SAMPLES = 32
    private const val OK_FRACTION = 0.98f
    private const val MAX_MEDIAN_RATIO = 0.95f
    private const val SAMPLE_GRID = 512

    /**
     * 分块处理的像素数（64K 像素 = 256KB IntArray）。
     *
     * DirectByteBuffer/IntBuffer 的单像素 get/put 每次都要跨 JNI 边界：4096×2704
     * 图集约 1100 万像素，逐像素访问会花近 1 秒。改为按块 bulk get 到堆数组、
     * 在普通 IntArray 上批量变换、再 bulk put 回去，同时只占 256KB 临时内存。
     */
    private const val CHUNK_PIXELS = 1 shl 16

    data class Detection(
        val premultiplied: Boolean,
        val coloredSamples: Int,
        val okFraction: Float,
        val medianRatio: Float
    )

    /** RGBA8888 字节缓冲（每像素 R,G,B,A）。不改变 position/limit。 */
    fun detectRgba(rgba: ByteBuffer, width: Int, height: Int): Detection {
        if (width <= 0 || height <= 0) return Detection(false, 0, 1f, 0f)
        val step = sampleStep(width, height)
        val ratios = FloatArray(sampleCapacity(width, height, step))
        // 大端视图：[R,G,B,A] → R<<24 | G<<16 | B<<8 | A，一次读取拿到整像素，
        // 避免旧实现每样本 4 次 DirectByteBuffer 访问 + Pair 装箱分配（大图约十几万次）。
        val pixels = rgba.duplicate().apply { rewind() }.order(ByteOrder.BIG_ENDIAN).asIntBuffer()
        var count = 0
        var ok = 0
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val p = pixels.get(y * width + x)
                val a = p and 0xFF
                if (a in MIN_ALPHA..MAX_ALPHA) {
                    val rgb = max(
                        (p ushr 24) and 0xFF,
                        max((p ushr 16) and 0xFF, (p ushr 8) and 0xFF)
                    )
                    if (rgb >= COLORED_THRESHOLD) {
                        if (rgb <= a + ROUNDING_TOLERANCE) ok++
                        ratios[count++] = rgb.toFloat() / a
                    }
                }
                x += step
            }
            y += step
        }
        return decide(ratios, count, ok)
    }

    /** ARGB 像素数组（Alpha 在最高字节）。 */
    fun detectArgb(pixels: IntArray, width: Int, height: Int): Detection {
        if (width <= 0 || height <= 0) return Detection(false, 0, 1f, 0f)
        val step = sampleStep(width, height)
        val ratios = FloatArray(sampleCapacity(width, height, step))
        var count = 0
        var ok = 0
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val p = pixels[y * width + x]
                val a = (p ushr 24) and 0xFF
                if (a in MIN_ALPHA..MAX_ALPHA) {
                    val rgb = max((p ushr 16) and 0xFF, max((p ushr 8) and 0xFF, p and 0xFF))
                    if (rgb >= COLORED_THRESHOLD) {
                        if (rgb <= a + ROUNDING_TOLERANCE) ok++
                        ratios[count++] = rgb.toFloat() / a
                    }
                }
                x += step
            }
            y += step
        }
        return decide(ratios, count, ok)
    }

    private fun sampleStep(width: Int, height: Int): Int =
        max(1, max(width, height) / SAMPLE_GRID)

    private fun sampleCapacity(width: Int, height: Int, step: Int): Int {
        val cols = (width + step - 1) / step
        val rows = (height + step - 1) / step
        return cols * rows
    }

    private fun decide(ratios: FloatArray, count: Int, ok: Int): Detection {
        if (count < MIN_SAMPLES) return Detection(false, count, 1f, 0f)
        Arrays.sort(ratios, 0, count)
        val median = ratios[count / 2]
        val fraction = ok.toFloat() / count.toFloat()
        return Detection(
            premultiplied = fraction >= OK_FRACTION && median <= MAX_MEDIAN_RATIO,
            coloredSamples = count,
            okFraction = fraction,
            medianRatio = median
        )
    }

    fun looksPremultiplied(rgba: ByteBuffer, width: Int, height: Int): Boolean =
        detectRgba(rgba, width, height).premultiplied

    fun looksPremultiplied(pixels: IntArray, width: Int, height: Int): Boolean =
        detectArgb(pixels, width, height).premultiplied

    /** RGBA8888 字节缓冲原地非预乘（alpha 不变；A=0 的像素保持全透明）。 */
    fun unpremultiplyInPlace(rgba: ByteBuffer, width: Int, height: Int): Int {
        if (width <= 0 || height <= 0) return 0
        val buffer = rgba.duplicate()
        val total = width.toLong() * height.toLong()
        val capacity = buffer.capacity().toLong()
        if (total * 4L > capacity) throw IllegalArgumentException("RGBA buffer too small")
        // big-endian int 视图（R<<24|G<<16|B<<8|A）；按块 bulk 拷贝，避免逐像素 JNI 访问
        val pixels = buffer.apply { rewind() }.order(ByteOrder.BIG_ENDIAN).asIntBuffer()
        val count = width * height
        val chunk = IntArray(minOf(CHUNK_PIXELS, count))
        var changed = 0
        var offset = 0
        while (offset < count) {
            val n = minOf(chunk.size, count - offset)
            pixels.position(offset)
            pixels.get(chunk, 0, n)
            for (i in 0 until n) {
                val c = chunk[i]
                val a = c and 0xFF
                if (a == 0 || a == 255) continue
                val r = ((((c ushr 24) and 0xFF) * 255 + a / 2) / a).coerceIn(0, 255)
                val g = ((((c ushr 16) and 0xFF) * 255 + a / 2) / a).coerceIn(0, 255)
                val b = ((((c ushr 8) and 0xFF) * 255 + a / 2) / a).coerceIn(0, 255)
                chunk[i] = (r shl 24) or (g shl 16) or (b shl 8) or a
                changed++
            }
            pixels.position(offset)
            pixels.put(chunk, 0, n)
            offset += n
        }
        return changed
    }

    /**
     * RGBA8888 字节缓冲原地预乘（alpha 不变）。用于含 screen/additive 等非 normal
     * 混合模式槽的直通图集：Spine 的这些混合模式按 PMA 语义设计，不做预乘会把
     * alpha 蒙版下的 RGB（如柔光贴图）整块显示出来。
     */
    fun premultiplyInPlace(rgba: ByteBuffer, width: Int, height: Int): Int {
        if (width <= 0 || height <= 0) return 0
        val buffer = rgba.duplicate()
        val total = width.toLong() * height.toLong()
        if (total * 4L > buffer.capacity().toLong()) throw IllegalArgumentException("RGBA buffer too small")
        val pixels = buffer.apply { rewind() }.order(ByteOrder.BIG_ENDIAN).asIntBuffer()
        val count = width * height
        val chunk = IntArray(minOf(CHUNK_PIXELS, count))
        var changed = 0
        var offset = 0
        while (offset < count) {
            val n = minOf(chunk.size, count - offset)
            pixels.position(offset)
            pixels.get(chunk, 0, n)
            for (i in 0 until n) {
                val c = chunk[i]
                val a = c and 0xFF
                if (a == 255) continue
                if (a == 0) {
                    if ((c ushr 8) != 0) {
                        chunk[i] = 0
                        changed++
                    }
                    continue
                }
                val r = ((((c ushr 24) and 0xFF) * a + 127) / 255).coerceIn(0, 255)
                val g = ((((c ushr 16) and 0xFF) * a + 127) / 255).coerceIn(0, 255)
                val b = ((((c ushr 8) and 0xFF) * a + 127) / 255).coerceIn(0, 255)
                chunk[i] = (r shl 24) or (g shl 16) or (b shl 8) or a
                changed++
            }
            pixels.position(offset)
            pixels.put(chunk, 0, n)
            offset += n
        }
        return changed
    }

    /** ARGB 数组原地非预乘（alpha 不变；A=0 的像素清为全透明）。 */
    fun unpremultiplyInPlace(pixels: IntArray, width: Int, height: Int): Int {
        if (width <= 0 || height <= 0) return 0
        val count = (width * height).coerceAtMost(pixels.size)
        var changed = 0
        for (i in 0 until count) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            if (a == 0) {
                if (p != 0) {
                    pixels[i] = 0
                    changed++
                }
                continue
            }
            if (a == 255) continue
            val r = ((((p ushr 16) and 0xFF) * 255 + a / 2) / a).coerceIn(0, 255)
            val g = ((((p ushr 8) and 0xFF) * 255 + a / 2) / a).coerceIn(0, 255)
            val b = (((p and 0xFF) * 255 + a / 2) / a).coerceIn(0, 255)
            pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
            changed++
        }
        return changed
    }
}
