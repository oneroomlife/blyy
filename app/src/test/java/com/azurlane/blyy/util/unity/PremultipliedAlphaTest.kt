package com.azurlane.blyy.util.unity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer

/**
 * 隐式 PMA 检测：区分「旧动态皮肤被 alpha 乘过的边」与「直通图里的黑色线稿边」。
 *
 * 上一版按全部半透明像素 RGB<=A 比例判断，黑色线稿会大量满足 RGB<=A，
 * 导致直通 SD 图被误判；现在只看有颜色的半透明像素。
 */
class PremultipliedAlphaTest {

    private fun rgbaBuffer(
        w: Int,
        h: Int,
        pixel: (i: Int) -> IntArray
    ): ByteBuffer {
        val buf = ByteBuffer.allocate(w * h * 4)
        for (i in 0 until w * h) {
            val c = pixel(i)
            buf.put(i * 4, c[0].toByte())
            buf.put(i * 4 + 1, c[1].toByte())
            buf.put(i * 4 + 2, c[2].toByte())
            buf.put(i * 4 + 3, c[3].toByte())
        }
        buf.clear()
        return buf
    }

    @Test
    fun `隐式预乘的半透明彩边被识别并还原为直通`() {
        // 直通色 (240,160,80)，alpha 在 40..200 间变化；预乘存为 RGB*A/255
        val w = 96
        val h = 96
        val buf = rgbaBuffer(w, h) { i ->
            val a = 40 + (i % 161)
            intArrayOf((240 * a + 127) / 255, (160 * a + 127) / 255, (80 * a + 127) / 255, a)
        }
        val d = PremultipliedAlpha.detectRgba(buf, w, h)
        assertTrue("PMA 应被识别：$d", d.premultiplied)
        assertTrue("有颜色样本足够：$d", d.coloredSamples > 1000)

        PremultipliedAlpha.unpremultiplyInPlace(buf, w, h)
        // 抽一个 alpha=120 的像素：还原后应接近 (240,160,80)
        val idx = 80
        val a = 120
        val at = idx * 4
        val r = buf.get(at).toInt() and 0xFF
        val g = buf.get(at + 1).toInt() and 0xFF
        val b = buf.get(at + 2).toInt() and 0xFF
        assertEquals(120, buf.get(at + 3).toInt() and 0xFF)
        assertTrue(kotlin.math.abs(240 - r) <= 2)
        assertTrue(kotlin.math.abs(160 - g) <= 2)
        assertTrue(kotlin.math.abs(80 - b) <= 2)
        assertFalse("直通化后不应再被识别为 PMA", PremultipliedAlpha.detectRgba(buf, w, h).premultiplied)
        assertTrue(a in 1..254)
    }

    @Test
    fun `直通亮色抗锯齿边不被误判`() {
        val w = 64
        val h = 64
        val buf = rgbaBuffer(w, h) { i ->
            val a = 48 + (i % 150)
            intArrayOf(240, 200, 180, a) // 直通：RGB 不随 alpha 缩放
        }
        val before = ByteArray(buf.capacity()); buf.duplicate().get(before)
        val d = PremultipliedAlpha.detectRgba(buf, w, h)
        assertFalse("直通图不应判为 PMA：$d", d.premultiplied)
        val after = ByteArray(buf.capacity()); buf.duplicate().get(after)
        org.junit.Assert.assertArrayEquals("检测不应改写缓冲", before, after)
    }

    @Test
    fun `黑色线稿边加少量亮边仍按直通处理`() {
        // 模拟正常 SD：大量半透明黑线稿 RGB=0，只有少数亮色抗锯齿边 RGB>A
        val w = 96
        val h = 96
        val buf = rgbaBuffer(w, h) { i ->
            val a = 40 + (i % 160)
            if (i % 10 == 0) intArrayOf(245, 210, 190, a) // 10% 亮边
            else intArrayOf(0, 0, 0, a) // 90% 黑线稿，maxRGB=0 不参与统计
        }
        val d = PremultipliedAlpha.detectRgba(buf, w, h)
        assertFalse("黑线稿不应把直通图拉成 PMA：$d", d.premultiplied)
    }

    @Test
    fun `ARGB 数组路径与字节缓冲一致`() {
        val w = 64
        val h = 64
        val pixels = IntArray(w * h) { i ->
            val a = 40 + (i % 161)
            val r = (240 * a + 127) / 255
            val g = (160 * a + 127) / 255
            val b = (80 * a + 127) / 255
            (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        assertTrue(PremultipliedAlpha.detectArgb(pixels, w, h).premultiplied)
        PremultipliedAlpha.unpremultiplyInPlace(pixels, w, h)
        val p = pixels[80]
        val a = (p ushr 24) and 0xFF
        assertTrue(kotlin.math.abs(240 - ((p ushr 16) and 0xFF)) <= 2)
        assertTrue(kotlin.math.abs(160 - ((p ushr 8) and 0xFF)) <= 2)
        assertTrue(kotlin.math.abs(80 - (p and 0xFF)) <= 2)
        assertTrue(a in 1..254)
    }

    @Test
    fun `直通缓冲原地预乘供 Screen Additive 使用`() {
        val w = 3
        val h = 1
        val buf = rgbaBuffer(w, h) { i ->
            when (i) {
                0 -> intArrayOf(240, 200, 100, 128)
                1 -> intArrayOf(240, 200, 100, 0)
                else -> intArrayOf(240, 200, 100, 255)
            }
        }
        PremultipliedAlpha.premultiplyInPlace(buf, w, h)
        assertEquals(120, buf.get(0).toInt() and 0xFF)
        assertEquals(100, buf.get(1).toInt() and 0xFF)
        assertEquals(50, buf.get(2).toInt() and 0xFF)
        assertEquals(128, buf.get(3).toInt() and 0xFF)
        assertEquals(0, buf.get(4).toInt() and 0xFF)
        assertEquals(0, buf.get(5).toInt() and 0xFF)
        assertEquals(0, buf.get(6).toInt() and 0xFF)
        assertEquals(0, buf.get(7).toInt() and 0xFF)
        // alpha=255 的像素保持不变
        assertEquals(240, buf.get(8).toInt() and 0xFF)
        assertEquals(200, buf.get(9).toInt() and 0xFF)
        assertEquals(100, buf.get(10).toInt() and 0xFF)
        assertEquals(255, buf.get(11).toInt() and 0xFF)
    }

    @Test
    fun `超过单处理块大小后跨块像素仍逐像素转换`() {
        // w*h = 90,000 > CHUNK_PIXELS(65,536)，覆盖两个块及块边界两侧
        val w = 300
        val h = 300
        val total = w * h
        val marked = mapOf(
            0 to intArrayOf(240, 200, 100, 128),
            65_535 to intArrayOf(200, 100, 50, 64),
            65_536 to intArrayOf(100, 50, 25, 32),
            total - 1 to intArrayOf(80, 40, 20, 0)
        )
        val buf = rgbaBuffer(w, h) { i ->
            marked[i] ?: intArrayOf(10, 20, 30, 255)
        }
        PremultipliedAlpha.premultiplyInPlace(buf, w, h)
        // 块尾 65,535 与下一块头 65,536 都必须正确预乘
        assertEquals(50, buf.get(65_535 * 4).toInt() and 0xFF)
        assertEquals(32, buf.get(65_536 * 4 + 3).toInt() and 0xFF)
        assertEquals(13, buf.get(65_536 * 4).toInt() and 0xFF)
        assertEquals(6, buf.get(65_536 * 4 + 1).toInt() and 0xFF)
        assertEquals(0, buf.get((total - 1) * 4 + 3).toInt() and 0xFF)
        assertEquals(0, buf.get((total - 1) * 4).toInt() and 0xFF)

        // 还原后应回到原色（±2 量化误差），且跨块边界不受影响
        PremultipliedAlpha.unpremultiplyInPlace(buf, w, h)
        for ((idx, expect) in listOf(
            0 to intArrayOf(240, 200, 100, 128),
            65_535 to intArrayOf(200, 100, 50, 64),
            65_536 to intArrayOf(100, 50, 25, 32)
        )) {
            // 低 alpha 的预乘再还原存在量化误差（8bit 存储），容差随 alpha 放宽
            val tolerance = kotlin.math.ceil(127.5 / expect[3]).toInt() + 2
            for (c in 0..2) {
                val got = buf.get(idx * 4 + c).toInt() and 0xFF
                assertTrue(
                    "像素 $idx 通道 $c 期望 ${expect[c]} 实际 $got（容差 $tolerance）",
                    kotlin.math.abs(got - expect[c]) <= tolerance
                )
            }
        }
        assertEquals(255, buf.get(1 * 4 + 3).toInt() and 0xFF)
        assertEquals(10, buf.get(1 * 4).toInt() and 0xFF)
    }
}
