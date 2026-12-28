package com.azurlane.blyy.util.unity

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * 三次曲线（Unity 流式多项式 → motion3 Bezier）与 PartOpacity 目标输出回归测试。
 */
class Motion3BuilderSplineTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun parse(builder: Motion3Builder) = json.parseToJsonElement(requireNotNull(builder.build())).jsonObject

    private fun curveSegments(curve: kotlinx.serialization.json.JsonObject): List<Float> =
        curve["Segments"]!!.jsonArray.map { it.jsonPrimitive.content.toFloat() }

    /** 与 Cubism 受限 Bezier 求值一致（参数按时间线性、de Casteljau） */
    private fun evalRestrictedBezier(p0: Float, cp1: Float, cp2: Float, p3: Float, u: Float): Float {
        val a = p0 + (cp1 - p0) * u
        val b = cp1 + (cp2 - cp1) * u
        val c = cp2 + (p3 - cp2) * u
        val d = a + (b - a) * u
        val e = b + (c - b) * u
        return d + (e - d) * u
    }

    @Test
    fun `三次多项式关键帧还原为 Bezier 段且中点值与原曲线一致`() {
        // 原多项式 value(x) = ((2x - 3)x + 0)x + 0 = 2x^3 - 3x^2，x∈[0,1]；x=1 时值为 -1
        val keys = listOf(
            MotionCurveKey(0f, 0f, 2f, -3f, 0f),
            MotionCurveKey(1f, -1f, 0f, 0f, 0f)
        )
        val builder = Motion3Builder(duration = 1f, fps = 60f, loop = false)
        assertTrue(builder.addSplineCurve("ParamAngleX", keys, Motion3Builder.TARGET_PARAMETER))
        val root = parse(builder)
        val meta = root["Meta"]!!.jsonObject
        val curve = root["Curves"]!!.jsonArray[0].jsonObject
        assertEquals("Parameter", curve["Target"]!!.jsonPrimitive.content)
        assertEquals("ParamAngleX", curve["Id"]!!.jsonPrimitive.content)
        val segs = curveSegments(curve)
        assertEquals(0f, segs[0]) // 起点时间
        assertEquals(0f, segs[1])
        assertEquals("应生成 Bezier 段", 1f, segs[2])
        // 端点切线：m0=0，m1 = 6*1*1 + 2*(-3)*1 + 0 = 0
        // 控制点：cp1=(1/3, 0)，cp2=(2/3, -1)
        assertEquals(1f / 3f, segs[3], 1e-3f)
        assertEquals(0f, segs[4], 1e-3f)
        assertEquals(2f / 3f, segs[5], 1e-3f)
        assertEquals(-1f, segs[6], 1e-3f)
        assertEquals(1f, segs[7], 1e-3f)
        assertEquals(-1f, segs[8], 1e-3f)
        // 段槽位 1、点数 1 + 3
        assertEquals(1, meta["TotalSegmentCount"]!!.jsonPrimitive.content.toInt())
        assertEquals(4, meta["TotalPointCount"]!!.jsonPrimitive.content.toInt())
        // 与多项式采样值逐点比对
        for (u in listOf(0.1f, 0.25f, 0.5f, 0.75f, 0.9f)) {
            val expected = ((2f * u - 3f) * u + 0f) * u
            val got = evalRestrictedBezier(segs[1], segs[4], segs[6], segs[8], u)
            assertTrue("u=$u expected=$expected got=$got", abs(got - expected) < 5e-3f)
        }
    }

    @Test
    fun `多项式恒定但下一关键帧值不同时输出 Stepped 段`() {
        val keys = listOf(
            MotionCurveKey(0f, 0f, 0f, 0f, 0f),   // 常值 0，直到 t=0.5
            MotionCurveKey(0.5f, 1f, 0f, 0f, 0f), // t=0.5 阶梯跳到 1
            MotionCurveKey(1f, 1f, 0f, 0f, 0f)
        )
        val builder = Motion3Builder(duration = 1f, fps = 60f, loop = false)
        assertTrue(builder.addSplineCurve("ParamEyeSmile", keys))
        val curve = parse(builder)["Curves"]!!.jsonArray[0].jsonObject
        val segs = curveSegments(curve)
        assertEquals(0f, segs[0]) // 起点时间
        assertEquals(0f, segs[1]) // 起点值
        assertEquals("第一段应为 Stepped(2)", 2f, segs[2])
        assertEquals(0.5f, segs[3], 1e-3f)
        assertEquals(1f, segs[4], 1e-3f)
        assertEquals("第二段常值应退化为 Linear(0)", 0f, segs[5])
        assertEquals(1f, segs[6], 1e-3f)
        assertEquals(1f, segs[7], 1e-3f)
        assertEquals(3, parse(builder)["Meta"]!!.jsonObject["TotalPointCount"]!!.jsonPrimitive.content.toInt())
    }

    @Test
    fun `PartOpacity 目标按原样写出`() {
        val builder = Motion3Builder(duration = 2f, fps = 60f, loop = true)
        assertTrue(builder.addConstantCurve("PartArmL1", 1f, Motion3Builder.TARGET_PART_OPACITY))
        assertTrue(builder.addConstantCurve("ParamAngleX", 0f, Motion3Builder.TARGET_PARAMETER))
        val curves = parse(builder)["Curves"]!!.jsonArray
        assertEquals("PartOpacity", curves[0].jsonObject["Target"]!!.jsonPrimitive.content)
        assertEquals("PartArmL1", curves[0].jsonObject["Id"]!!.jsonPrimitive.content)
        assertEquals("Parameter", curves[1].jsonObject["Target"]!!.jsonPrimitive.content)
    }

    @Test
    fun `待机首尾闭合后终点精确等于首帧值且计数自洽`() {
        // 0 → 3 的缓动上升曲线（模拟特效参数首尾差），duration=2
        val keys = listOf(
            MotionCurveKey(0f, 0f, 0f, 0f, 6f), // 线性斜率 6，t=2 自然到 12
            MotionCurveKey(2f, 12f, 0f, 0f, 0f)
        )
        val seamless = Motion3Builder(duration = 2f, fps = 60f, loop = true, loopSeamless = true)
        assertTrue(seamless.addSplineCurve("TX_test", keys))
        val root = parse(seamless)
        val curve = root["Curves"]!!.jsonArray[0].jsonObject
        val segs = curveSegments(curve)
        // 闭合段终点值必须等于首帧值 0
        val lastValue = segs[segs.size - 1]
        assertEquals("首尾必须闭合", 0f, lastValue, 1e-3f)
        // 末端时间等于 duration
        // 最后一段是 Bezier(7 个数) 或 Linear(3 个数) —— 从尾部回溯计算最后段的结束时间
        val lastEndTime = segs[segs.size - 2]
        assertEquals(2f, lastEndTime, 1e-3f)
        // 校验 Meta 计数与解析器消费一致（Bezier 段占 3 点）
        val meta = root["Meta"]!!.jsonObject
        var slots = 0
        var points = 1
        var cursor = 2
        while (cursor < segs.size) {
            when (segs[cursor].toInt()) {
                0, 2, 3 -> {
                    cursor += 3
                    points += 1
                }
                1 -> {
                    cursor += 7
                    points += 3
                }
                else -> throw AssertionError("非法段类型")
            }
            slots++
        }
        assertEquals(segs.size, cursor)
        assertEquals(slots, meta["TotalSegmentCount"]!!.jsonPrimitive.content.toInt())
        assertEquals(points, meta["TotalPointCount"]!!.jsonPrimitive.content.toInt())
    }

    @Test
    fun `非待机组不做首尾闭合`() {
        val keys = listOf(
            MotionCurveKey(0f, 0f, 0f, 0f, 6f),
            MotionCurveKey(2f, 12f, 0f, 0f, 0f)
        )
        val builder = Motion3Builder(duration = 2f, fps = 60f, loop = false, loopSeamless = false)
        assertTrue(builder.addSplineCurve("TX_test", keys))
        val segs = curveSegments(parse(builder)["Curves"]!!.jsonArray[0].jsonObject)
        assertEquals(12f, segs[segs.size - 1], 1e-3f)
    }

    @Test
    fun `单关键帧退化为覆盖全时长的常量曲线`() {
        val builder = Motion3Builder(duration = 1.5f, fps = 60f, loop = false)
        assertTrue(builder.addSplineCurve("ParamBreath", listOf(MotionCurveKey(0.2f, 0.5f, 0f, 0f, 0f))))
        val curve = parse(builder)["Curves"]!!.jsonArray[0].jsonObject
        val segs = curveSegments(curve)
        assertEquals(0f, segs[0])
        assertEquals(0.5f, segs[1], 1e-3f)
        assertEquals(0f, segs[2])
        assertEquals(1.5f, segs[3], 1e-3f)
        assertEquals(0.5f, segs[4], 1e-3f)
    }

    @Test
    fun `运动组名支持主界面多位序号与拖拽变体`() {
        assertEquals("idle", Live2dMotionGroups.of("idle"))
        assertEquals("idle", Live2dMotionGroups.of("idle17"))
        assertEquals("idle", Live2dMotionGroups.of("touch_idle3"))
        assertEquals("touch_head", Live2dMotionGroups.of("touch_head"))
        assertEquals("touch_head", Live2dMotionGroups.of("touch_head_shop_hx"))
        assertEquals("touch_drag", Live2dMotionGroups.of("touch_drag12"))
        assertEquals("main_1", Live2dMotionGroups.of("main_1"))
        assertEquals("main_3", Live2dMotionGroups.of("main_3"))
        assertEquals("main", Live2dMotionGroups.of("main_10"))
        assertEquals("main", Live2dMotionGroups.of("main_4"))
        assertEquals("mission_complete", Live2dMotionGroups.of("mission_complete"))
        assertEquals("mission", Live2dMotionGroups.of("mission"))
        assertEquals("wedding", Live2dMotionGroups.of("wedding"))
        assertNotNull(Live2dMotionGroups.of("unknown_thing"))
    }
}
