package com.azurlane.blyy.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 预模糊背景的像素算法测试：均匀色不变、能量守恒、对称、alpha 不产生黑边。
 */
class GaussianBlurTest {

    @Test
    fun `radius 为零时原样返回副本`() {
        val input = intArrayOf(0xFF123456.toInt(), 0x80ABCDEF.toInt())
        val output = GaussianBlur.blurArgb(input, width = 2, height = 1, radius = 0)
        assertTrue(input.contentEquals(output))
        assertTrue(input !== output)
    }

    @Test
    fun `不透明纯色模糊后保持原色`() {
        val w = 17
        val h = 11
        val color = 0xFF3A7BC8.toInt()
        val output = GaussianBlur.blurArgb(IntArray(w * h) { color }, w, h, radius = 6)
        output.forEach { pixel ->
            val a = (pixel ushr 24) and 0xFF
            val r = (pixel ushr 16) and 0xFF
            val g = (pixel ushr 8) and 0xFF
            val b = pixel and 0xFF
            assertEquals(255, a)
            assertEquals("red", 0x3A, r)
            assertEquals("green", 0x7B, g)
            assertEquals("blue", 0xC8, b)
        }
    }

    @Test
    fun `透明像素保持全透明`() {
        val output = GaussianBlur.blurArgb(IntArray(15) { 0 }, 5, 3, radius = 3)
        assertTrue(output.all { it == 0 })
    }

    @Test
    fun `冲激响应上下左右对称且总亮度守恒`() {
        val w = 15
        val h = 15
        val cx = w / 2
        val cy = h / 2
        // 不透明黑底 + 中心白色冲激：alpha 全程 255，可直接检查亮度守恒与对称性
        val input = IntArray(w * h) { 0xFF000000.toInt() }
        input[cy * w + cx] = 0xFFFFFFFF.toInt()
        val output = GaussianBlur.blurArgb(input, w, h, radius = 4)

        for (y in 0 until h) {
            for (x in 0 until w) {
                val p = output[y * w + x]
                assertEquals(p, output[y * w + (w - 1 - x)])
                assertEquals(p, output[(h - 1 - y) * w + x])
                assertEquals(255, (p ushr 24) and 0xFF)
            }
        }

        val total = output.sumOf { it and 0xFF }
        assertTrue("总亮度应守恒，实际 $total", kotlin.math.abs(total - 255) <= 8)
        val center = output[cy * w + cx] and 0xFF
        val edge = output[0] and 0xFF
        assertTrue("中心应最亮：center=$center edge=$edge", center > edge)
    }

    @Test
    fun `预乘 alpha 后红色光点扩散不会产生黑边`() {
        val w = 9
        val h = 9
        val input = IntArray(w * h)
        input[4 * w + 4] = 0xFFFF0000.toInt()
        val output = GaussianBlur.blurArgb(input, w, h, radius = 2)

        // 中心周围的半透明像素仍应是纯红（直通平均会把这些像素的 RGB 拉暗）
        for (dy in -1..1) {
            for (dx in -1..1) {
                if (dx == 0 && dy == 0) continue
                val p = output[(4 + dy) * w + (4 + dx)]
                val a = (p ushr 24) and 0xFF
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                assertTrue("相邻像素应收到 alpha，实际 $a", a > 0)
                assertTrue("RGB 应保持红色，实际 r=$r g=$g b=$b", r >= 245 && g <= 10 && b <= 10)
            }
        }
    }

    @Test
    fun `非正方形输入输出尺寸一致且数值在合法范围内`() {
        val w = 13
        val h = 7
        val input = IntArray(w * h) { i ->
            val a = 40 + (i * 29) % 216
            ((a shl 24) or ((i * 37) % 256 shl 16) or ((i * 53) % 256 shl 8) or ((i * 71) % 256))
        }
        val output = GaussianBlur.blurArgb(input, w, h, radius = 5)
        assertEquals(w * h, output.size)
        output.forEach { pixel ->
            val a = (pixel ushr 24) and 0xFF
            val r = (pixel ushr 16) and 0xFF
            val g = (pixel ushr 8) and 0xFF
            val b = pixel and 0xFF
            assertTrue(a in 0..255 && r in 0..255 && g in 0..255 && b in 0..255)
            if (a == 0) assertEquals(0, pixel)
        }
    }

    @Test
    fun `不透明颜色场把透明区域的背景铺满资源主色`() {
        val w = 9
        val h = 9
        val input = IntArray(w * h)
        input[0] = 0xFFFF0000.toInt() // 左上红
        input[(h - 1) * w + (w - 1)] = 0xFF0000FF.toInt() // 右下蓝
        val output = GaussianBlur.blurArgbToOpaqueField(input, w, h, radius = 3)

        // 即使边角远离有色像素，也必须是完全不透明的平滑颜色
        output.forEach { p -> assertEquals(255, (p ushr 24) and 0xFF) }
        val topLeft = output[0]
        val bottomRight = output[w * h - 1]
        val redTopLeft = (topLeft ushr 16) and 0xFF
        val blueTopLeft = topLeft and 0xFF
        val redBottomRight = (bottomRight ushr 16) and 0xFF
        val blueBottomRight = bottomRight and 0xFF
        assertTrue("左上应偏红，实际 red=$redTopLeft blue=$blueTopLeft", redTopLeft > blueTopLeft)
        assertTrue("右下应偏蓝，实际 red=$redBottomRight blue=$blueBottomRight", blueBottomRight > redBottomRight)
        // alpha 是 0..255 标度：归一化后主通道必须回到 200+（防止漏乘 255 全变黑）
        assertTrue("左上应有明亮红色，实际 red=$redTopLeft", redTopLeft > 200)
        assertTrue("右下应有明亮蓝色，实际 blue=$blueBottomRight", blueBottomRight > 200)
    }

    @Test
    fun `全透明图不生成不透明色场`() {
        val output = GaussianBlur.blurArgbToOpaqueField(IntArray(25), 5, 5, radius = 2)
        assertTrue(output.all { it == 0 })
    }

    @Test
    fun `不透明输入的颜色场与普通模糊一致`() {
        val w = 11
        val h = 8
        val input = IntArray(w * h) { i ->
            0xFF000000.toInt() or ((i * 41) % 256 shl 16) or ((i * 73) % 256 shl 8) or ((i * 19) % 256)
        }
        val normal = GaussianBlur.blurArgb(input, w, h, radius = 4)
        val field = GaussianBlur.blurArgbToOpaqueField(input, w, h, radius = 4)
        for (i in normal.indices) {
            val a = (normal[i] ushr 24) and 0xFF
            val b = (field[i] ushr 24) and 0xFF
            if (a == 0x00 && b == 0xFF) continue // 容错：极小 alpha 舍入后普通路径输出 0
            assertEquals("alpha @$i", 255, b)
            val dr = kotlin.math.abs(((normal[i] ushr 16) and 0xFF) - ((field[i] ushr 16) and 0xFF))
            assertTrue("颜色通道差应不超过 2（下标 $i，实际 $dr）", dr <= 2)
        }
    }
}
