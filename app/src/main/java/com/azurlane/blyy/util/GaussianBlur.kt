package com.azurlane.blyy.util

import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * 可分离高斯模糊（纯 Kotlin / ARGB_8888 IntArray）。
 *
 * 背景图不需要大尺寸：调用方先将资源内容降采样到几十像素见方，
 * 再在这里横向、纵向各卷积一次，最后交还给 GPU 做双线性放大。
 * 这样既得到真正的高斯分布（而不是简单叠几层缩放），又不需要
 * `Modifier.blur` / RenderEffect（API 31+）或 RenderScript（已废弃），
 * 全版本走同一条低开销路径。
 *
 * **alpha 必须按预乘通道参与卷积**：透明 PNG（Spine 图集页、带透明留白的
 * 立绘）若直接平均直通 RGB，透明像素里隐藏的黑色会把轮廓染成一圈黑边。
 * 这里先乘 alpha，卷积后再按模糊后的 alpha 还原。
 */
object GaussianBlur {

    /**
     * 对 [pixels] 做高斯模糊。
     *
     * @param pixels 行优先 ARGB（非预乘），长度必须等于 `width * height`
     * @param radius 卷积半径（像素）；核宽 `2 * radius + 1`，sigma 取 `radius / 2.5`
     * @return 新的 ARGB 数组；`radius <= 0` 时返回副本
     */
    fun blurArgb(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray {
        return blurInternal(pixels, width, height, radius, opaqueColorField = false)
    }

    /**
     * 与 [blurArgb] 同一套高斯卷积，但把结果输出为**不透明的颜色场**。
     *
     * 专供全屏背景：Spine 图集页、带透明留白的立绘有大量 alpha=0 的像素。
     * 若直接保留模糊后的 alpha，这些区域透出底图后几乎看不到内容色彩；这里在
     * 预乘空间卷积后按「模糊 alpha 归一化」还原每个像素的颜色，alpha 覆盖为
     * 255；完全没有内容贡献的像素取整张图的 alpha 加权平均色。效果相当于把
     * 资源的主色平滑外推到透明区域，既有明显的内容色彩，又不会出现黑边。
     *
     * 全透明输入（没有任何可见像素）返回全 0，交给调用方继续显示兜底渐变。
     */
    fun blurArgbToOpaqueField(pixels: IntArray, width: Int, height: Int, radius: Int): IntArray {
        return blurInternal(pixels, width, height, radius, opaqueColorField = true)
    }

    private fun blurInternal(
        pixels: IntArray,
        width: Int,
        height: Int,
        radius: Int,
        opaqueColorField: Boolean
    ): IntArray {
        require(width > 0 && height > 0) { "width/height 必须为正数" }
        require(pixels.size == width * height) { "pixels 长度与宽高不匹配" }
        if (radius <= 0) return pixels.copyOf()

        val count = width * height
        val kernel = buildKernel(radius)

        // 预乘 alpha：RGB = straightRGB * a，alpha 独立参与卷积。
        val r = FloatArray(count)
        val g = FloatArray(count)
        val b = FloatArray(count)
        val a = FloatArray(count)
        var totalA = 0f
        var totalR = 0f
        var totalG = 0f
        var totalB = 0f
        for (i in 0 until count) {
            val c = pixels[i]
            val alpha = (c ushr 24) and 0xFF
            if (alpha == 0) continue
            val f = alpha / 255f
            val pr = ((c ushr 16) and 0xFF) * f
            val pg = ((c ushr 8) and 0xFF) * f
            val pb = (c and 0xFF) * f
            r[i] = pr
            g[i] = pg
            b[i] = pb
            a[i] = alpha.toFloat()
            if (opaqueColorField) {
                totalR += pr
                totalG += pg
                totalB += pb
                totalA += alpha
            }
        }
        if (opaqueColorField && totalA <= 0f) return IntArray(count)
        // 预乘通道的 alpha 是 0..255 标度，归一化时必须乘回 255（否则颜色会缩成 1/255）
        val avgR = if (opaqueColorField) totalR * 255f / totalA else 0f
        val avgG = if (opaqueColorField) totalG * 255f / totalA else 0f
        val avgB = if (opaqueColorField) totalB * 255f / totalA else 0f

        // 横向卷积：r/g/b/a -> tr/tg/tb/ta。
        val tr = FloatArray(count)
        val tg = FloatArray(count)
        val tb = FloatArray(count)
        val ta = FloatArray(count)
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                var sr = 0f
                var sg = 0f
                var sb = 0f
                var sa = 0f
                for (k in -radius..radius) {
                    val sx = (x + k).coerceIn(0, width - 1)
                    val w = kernel[k + radius]
                    val idx = row + sx
                    sr += r[idx] * w
                    sg += g[idx] * w
                    sb += b[idx] * w
                    sa += a[idx] * w
                }
                val dst = row + x
                tr[dst] = sr
                tg[dst] = sg
                tb[dst] = sb
                ta[dst] = sa
            }
        }

        // 纵向卷积 + 反预乘，直接输出 ARGB。
        val out = IntArray(count)
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                var sr = 0f
                var sg = 0f
                var sb = 0f
                var sa = 0f
                for (k in -radius..radius) {
                    val sy = (y + k).coerceIn(0, height - 1)
                    val w = kernel[k + radius]
                    val idx = sy * width + x
                    sr += tr[idx] * w
                    sg += tg[idx] * w
                    sb += tb[idx] * w
                    sa += ta[idx] * w
                }
                if (opaqueColorField) {
                    // 模糊 alpha 是权重而不是最终透明度：按它归一化得到内容颜色；
                    // 无内容贡献的位置用全图平均色填充，避免透明区域发黑。
                    val r8 = (if (sa > 0.0001f) sr * 255f / sa else avgR).roundToInt().coerceIn(0, 255)
                    val g8 = (if (sa > 0.0001f) sg * 255f / sa else avgG).roundToInt().coerceIn(0, 255)
                    val b8 = (if (sa > 0.0001f) sb * 255f / sa else avgB).roundToInt().coerceIn(0, 255)
                    out[row + x] = (0xFF shl 24) or (r8 shl 16) or (g8 shl 8) or b8
                    continue
                }
                val alpha = sa.coerceIn(0f, 255f)
                val a8 = alpha.roundToInt().coerceIn(0, 255)
                if (a8 == 0) continue
                val inv = 255f / alpha
                val r8 = (sr * inv).roundToInt().coerceIn(0, 255)
                val g8 = (sg * inv).roundToInt().coerceIn(0, 255)
                val b8 = (sb * inv).roundToInt().coerceIn(0, 255)
                out[row + x] = (a8 shl 24) or (r8 shl 16) or (g8 shl 8) or b8
            }
        }
        return out
    }

    private fun buildKernel(radius: Int): FloatArray {
        val size = radius * 2 + 1
        val sigma = radius / 2.5f
        val twoSigmaSq = 2f * sigma * sigma
        val kernel = FloatArray(size)
        var sum = 0f
        for (i in -radius..radius) {
            val v = exp(-(i * i) / twoSigmaSq)
            kernel[i + radius] = v
            sum += v
        }
        val inv = 1f / sum
        for (i in kernel.indices) kernel[i] *= inv
        return kernel
    }
}
