package com.azurlane.blyy.ui.components

import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * 互动点提示的静态契约：HTML 浮层、CSS 非拦截层、JS 构建/定位/点按/开关入口必须齐全。
 * 运行期真机截图验证由设备执行，这里防止后续重构误删关键接线。
 */
class Live2dHitHintContractTest {

    private fun asset(name: String): String {
        val file = listOf(
            File("src/main/assets/live2d/$name"),
            File("app/src/main/assets/live2d/$name")
        ).firstOrNull { it.isFile }
        assumeTrue("找不到 assets/live2d/$name，跳过（非本模块工作目录）", file != null)
        return file!!.readText()
    }

    @Test
    fun `页面包含部位互动点浮层并保留通用操作提示`() {
        val html = asset("viewer.html")
        assertTrue(html.contains("""<div id="hitLayer" aria-hidden="true"></div>"""))
        assertTrue(html.contains("点击有惊喜"))
        assertFalse(html.contains("点光点有惊喜"))
    }

    @Test
    fun `提示层不拦截触摸并带脉冲与标签样式`() {
        val css = asset("viewer.css")
        val hitLayerBlock = css.substringAfter("#hitLayer {").substringBefore("}")
        assertTrue(hitLayerBlock.contains("pointer-events: none"))
        assertTrue(css.contains(".hit-point"))
        assertTrue(css.contains(".hit-core"))
        assertTrue(css.contains("@keyframes hitPulse"))
        assertTrue(css.contains(".hit-label"))
        // 第三个提示点标签向上，避免压住底部操作提示
        assertTrue(css.contains(".hit-point:nth-child(3) .hit-label"))
    }

    @Test
    fun `互动点完全来自皮肤 HitAreas 且没有合成默认点`() {
        val js = asset("viewer.js")
        assertTrue(js.contains("getHitAreaDefs"))
        assertTrue(js.contains("getDrawableBounds"))
        assertTrue(js.contains("function buildHitPoints()"))
        assertTrue(js.contains("function hitAt(clientX, clientY)"))
        assertTrue(js.contains("function triggerHitPoint(point)"))
        assertTrue(js.contains("setHitHints: setHitHints"))
        // 必须彻底移除按动作组名 / 固定归一化比例合成的默认点
        assertFalse("不允许合成默认提示点", js.contains("HIT_SYNTHETIC"))
        assertFalse("不允许用固定比例伪造部位位置", js.contains("pickTouchGroup"))
        assertFalse("不允许按包围盒比例摆放互动点", js.contains("point.nx") || js.contains("point.ny"))
        // 皮肤没有 HitAreas / 有效 drawable 时报告不可用，宿主据此隐藏开关
        assertTrue(js.contains("post({ t: 'hitHints', available: points.length > 0 })"))
        assertTrue(js.contains("points.length > 0"))
        // 打开开关后同步标记并允许点按，关闭后隐藏
        assertTrue(js.contains("layer.style.display = hitHints.enabled ? '' : 'none'"))
    }

    @Test
    fun `互动点与游戏内一致：部位判定独立于提示开关且兼容内置触摸区`() {
        val js = asset("viewer.js")
        // 关闭提示点只隐藏浮标，不改变点头部触发摸头的判定
        assertFalse("交互判定不能因提示点关闭而失效", js.contains("if (!hitHints.enabled) return null"))
        assertTrue(js.contains("HIT_GROUP_PRIORITY"))
        assertTrue(js.contains("KNOWN_HIT_AREA_RE"))
        // 旧产物没有 model3 HitAreas 时从 moc3 内置 Touch* drawable 识别
        assertTrue(js.contains("getDrawableIDs"))
        assertTrue(js.contains("function collectHitAreaDefs()"))
        // 每条动作组内多点随机、待机逐圈轮换、原生命名参数别名、口型同步、部件透明度
        assertTrue(js.contains("function pickMotionIndex(group)"))
        assertTrue(js.contains("motion.getLoopDuration"))
        assertTrue(js.contains("setOpacityFromMotion = true"))
        assertTrue(js.contains("function setupParamAliases(m)"))
        assertTrue(js.contains("setSpeaking: setSpeaking"))
        assertTrue(js.contains("PIXI.live2d.CubismEyeBlink.create"))
    }
}
