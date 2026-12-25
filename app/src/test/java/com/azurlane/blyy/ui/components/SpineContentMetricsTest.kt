package com.azurlane.blyy.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer

/**
 * [SpineContentMetrics] 纯几何逻辑单测。
 *
 * 覆盖「SD 小人可见内容度量」的关键不变量：
 * - 并集/面积/中心计算正确
 * - 离群修剪保留主体、丢弃远处碎屑（武器光效/边界框占位层）
 * - 凸四边形与三角形命中判定符合点击语义
 */
class SpineContentMetricsTest {

    private fun box(left: Float, bottom: Float, right: Float, top: Float) =
        ContentBox(left = left, bottom = bottom, right = right, top = top)

    @Test
    fun `contentBox basic metrics`() {
        val b = box(10f, 20f, 110f, 220f)
        assertEquals(100f, b.width, 0.001f)
        assertEquals(200f, b.height, 0.001f)
        assertEquals(60f, b.centerX, 0.001f)
        assertEquals(120f, b.centerY, 0.001f)
        assertEquals(0.5f, b.aspect, 0.001f)
        assertTrue(b.isUsable)
    }

    @Test
    fun `contentBox union covers both`() {
        val a = box(0f, 0f, 10f, 10f)
        val b = box(20f, -5f, 30f, 5f)
        val u = a.union(b)
        assertEquals(0f, u.left, 0.001f)
        assertEquals(-5f, u.bottom, 0.001f)
        assertEquals(30f, u.right, 0.001f)
        assertEquals(10f, u.top, 0.001f)
    }

    @Test
    fun `contentBox of returns null for empty and skips degenerate`() {
        assertNull(ContentBox.of(emptyList()))
        assertNull(ContentBox.of(listOf(box(0f, 0f, 0f, 0f))))
        val merged = ContentBox.of(listOf(box(0f, 0f, 10f, 10f), box(0f, 0f, 0f, 0f)))
        assertNotNull(merged)
        assertEquals(10f, merged!!.width, 0.001f)
    }

    @Test
    fun `trimmer drops far small outlier`() {
        // 主体：100×200；离群：8×8 在很远处（模拟特效/武器碎屑）
        val body = WeightedPart(box(-50f, 0f, 50f, 200f), weight = 100f * 200f, slot = 0)
        val outlier = WeightedPart(box(400f, 400f, 408f, 408f), weight = 8f * 8f, slot = 1)
        val trimmed = ContentBoxTrimmer.trim(listOf(body, outlier))
        assertNotNull(trimmed)
        assertEquals(-50f, trimmed!!.left, 0.5f)
        assertEquals(50f, trimmed.right, 0.5f)
        assertEquals(0f, trimmed.bottom, 0.5f)
        assertEquals(200f, trimmed.top, 0.5f)
    }

    @Test
    fun `trimmer keeps large part far from center`() {
        // 大权重部件（披风/翅膀）即使离质心较远也必须保留
        val body = WeightedPart(box(0f, 0f, 60f, 200f), weight = 60f * 200f, slot = 0)
        val wing = WeightedPart(box(120f, 100f, 200f, 180f), weight = 80f * 80f, slot = 1)
        val trimmed = ContentBoxTrimmer.trim(listOf(body, wing))
        assertNotNull(trimmed)
        assertEquals(200f, trimmed!!.right, 0.5f)
    }

    @Test
    fun `trimmer returns null for empty input`() {
        assertNull(ContentBoxTrimmer.trim(emptyList()))
    }

    @Test
    fun `region alpha sub rect flags`() {
        // 全量 UV 也是"可用子矩形"，只是范围等于整张贴图
        assertTrue(RegionAlpha.FULL.hasUsableSubRect)
        assertTrue(RegionAlpha(0.5f).hasUsableSubRect)
        assertTrue(RegionAlpha(1f, 0.1f, 0.9f, 0.1f, 0.9f).hasUsableSubRect)
        // 退化（宽或高为 0）时不可用 → 调用方退回顶点包围盒
        assertFalse(RegionAlpha(1f, 0.5f, 0.5f, 0f, 1f).hasUsableSubRect)
        assertFalse(RegionAlpha(1f, 0f, 1f, 0.5f, 0.5f).hasUsableSubRect)
    }

    @Test
    fun `hit test - point in convex quad`() {
        // 单位正方形（BL, BR, UR, UL 顺序）
        val quad = floatArrayOf(0f, 0f, 10f, 0f, 10f, 10f, 0f, 10f)
        assertTrue(SpineHitTest.pointInConvexQuad(quad, 5f, 5f))
        assertFalse(SpineHitTest.pointInConvexQuad(quad, 15f, 5f))
        assertFalse(SpineHitTest.pointInConvexQuad(quad, -1f, 5f))
    }

    @Test
    fun `hit test - point in triangle`() {
        assertTrue(SpineHitTest.pointInTriangle(1f, 1f, 0f, 0f, 4f, 0f, 0f, 4f))
        assertFalse(SpineHitTest.pointInTriangle(3f, 3f, 0f, 0f, 4f, 0f, 0f, 4f))
    }

    @Test
    fun `图集加载器同页 alpha 扫描正确处理普通与旋转 region`() {
        val page = 8
        val pixels = ByteBuffer.allocate(page * page * 4)
        fun setAlpha(x: Int, y: Int, alpha: Int) {
            pixels.put((y * page + x) * 4 + 3, alpha.toByte())
        }
        // 普通 region：4x4 中左半 2 列不透明 → opacity = 0.5
        for (y in 0 until 4) for (x in 0 until 2) setAlpha(x, y, 255)
        // 旋转 region（raw width=8,height=4 → 页上占 4x8）：左半 2 列不透明 → 0.5
        for (y in 0 until 8) for (x in 4 until 6) setAlpha(x, y, 255)

        val normal = com.badlogic.gdx.graphics.g2d.TextureAtlas.TextureAtlasData.Region().apply {
            name = "normal"
            left = 0; top = 0; width = 4; height = 4; rotate = false
        }
        val rotated = com.badlogic.gdx.graphics.g2d.TextureAtlas.TextureAtlasData.Region().apply {
            name = "rotated"
            left = 4; top = 0; width = 8; height = 4; rotate = true
        }
        val result = SpineAtlasAlpha.readPage(
            pixels = pixels,
            pageWidth = page,
            pageHeight = page,
            regions = listOf(normal, rotated)
        )
        assertEquals(0.5f, result.getValue("normal").opacity, 0.001f)
        assertEquals(0.5f, result.getValue("rotated").opacity, 0.001f)
        assertTrue("旋转 region 不做子矩形收紧", result.getValue("rotated").hasUsableSubRect)
    }

    @Test
    fun `图集 270 度旋转按真实占位矩形扫描而不是按 rotate 布尔值`() {
        // libgdx 解析 rotate:270 后 rotate=false、degrees=270；页面占位应为 4x8，
        // 而不是未旋转声明的 8x4。若仍按 8x4 扫，opacity 会从 0.5 错成 0.25。
        val pageW = 12
        val pageH = 8
        val pixels = ByteBuffer.allocate(pageW * pageH * 4)
        for (y in 0 until 8) for (x in 4 until 6) {
            pixels.put((y * pageW + x) * 4 + 3, 255.toByte())
        }
        val region = com.badlogic.gdx.graphics.g2d.TextureAtlas.TextureAtlasData.Region().apply {
            name = "mesh270"
            left = 4; top = 0; width = 8; height = 4
            degrees = 270; rotate = false
        }
        val result = SpineAtlasAlpha.readPage(pixels, pageW, pageH, listOf(region))
        assertEquals(0.5f, result.getValue("mesh270").opacity, 0.001f)
        // 旋转 region 只保留 opacity，不把错位的页面矩形当成收紧后的 UV。
        assertEquals(0f, result.getValue("mesh270").u0, 0f)
        assertEquals(1f, result.getValue("mesh270").u1, 1f)
        assertEquals(0f, result.getValue("mesh270").v0, 0f)
        assertEquals(1f, result.getValue("mesh270").v1, 1f)
    }

    @Test
    fun `图集 180 度区域不交换占位轴且不输出错向子矩形`() {
        val page = 8
        val pixels = ByteBuffer.allocate(page * page * 4)
        for (y in 1 until 5) for (x in 1 until 5) {
            pixels.put((y * page + x) * 4 + 3, 255.toByte())
        }
        val region = com.badlogic.gdx.graphics.g2d.TextureAtlas.TextureAtlasData.Region().apply {
            name = "mesh180"
            left = 1; top = 1; width = 4; height = 4
            degrees = 180; rotate = false
        }
        val result = SpineAtlasAlpha.readPage(pixels, page, page, listOf(region))
        assertEquals(1f, result.getValue("mesh180").opacity, 0.001f)
        assertEquals(0f, result.getValue("mesh180").u0, 0f)
        assertEquals(1f, result.getValue("mesh180").u1, 1f)
    }

    @Test
    fun `图集旋转角度统一按 degrees 解析并兼容旧 rotate 布尔值`() {
        assertEquals(90, atlasRotationDegrees(0, true))
        assertEquals(90, atlasRotationDegrees(90, true))
        assertEquals(180, atlasRotationDegrees(180, false))
        assertEquals(270, atlasRotationDegrees(270, false))
        assertEquals(4, atlasPackedWidth(width = 8, height = 4, degrees = 270, legacyRotate = false))
        assertEquals(8, atlasPackedHeight(width = 8, height = 4, degrees = 270, legacyRotate = false))
        assertEquals(8, atlasPackedWidth(width = 8, height = 4, degrees = 180, legacyRotate = false))
        assertEquals(4, atlasPackedHeight(width = 8, height = 4, degrees = 180, legacyRotate = false))
    }
}
