package com.azurlane.blyy.util

import com.azurlane.blyy.data.model.VoiceLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** 动作组 × 台词场景匹配与皮肤对齐策略测试 */
class Live2dVoicePolicyTest {

    private fun line(
        skin: String = "默认装扮",
        scene: String,
        dialogue: String = scene,
        cn: String = "https://cdn/$scene.mp3",
        jp: String = ""
    ) = VoiceLine(skin, scene, dialogue, cn, jp)

    @Test
    fun `主界面动作组按序号对齐主界面台词`() {
        val lines = listOf(
            line(scene = "主界面", dialogue = "主界面一"),
            line(scene = "主界面", dialogue = "主界面二"),
            line(scene = "主界面", dialogue = "主界面三")
        )
        val tables = SkinVoiceIndex.classify(lines.map { it.skinName })
        val bySkin = lines.groupBy { it.skinName }
        assertEquals(
            "主界面一",
            Live2dVoicePolicy.pick(bySkin, lines, "main_1", null, tables, null)?.dialogue
        )
        assertEquals(
            "主界面二",
            Live2dVoicePolicy.pick(bySkin, lines, "main_2", null, tables, null)?.dialogue
        )
        assertEquals(
            "主界面三",
            Live2dVoicePolicy.pick(bySkin, lines, "main_3", null, tables, null)?.dialogue
        )
    }

    @Test
    fun `主界面动作组序号越界时退回随机候选`() {
        val lines = listOf(line(scene = "主界面", dialogue = "唯一一句主界面"))
        val tables = SkinVoiceIndex.classify(lines.map { it.skinName })
        val bySkin = lines.groupBy { it.skinName }
        assertNotNull(Live2dVoicePolicy.pick(bySkin, lines, "main_3", null, tables, null))
    }

    @Test
    fun `各动作组映射到对应场景关键词`() {
        val lines = listOf(
            line(scene = "摸头台词", dialogue = "摸头"),
            line(scene = "特殊触摸台词", dialogue = "特殊触摸"),
            line(scene = "普通触摸台词", dialogue = "普通触摸"),
            line(scene = "回港台词", dialogue = "回港"),
            line(scene = "登录台词", dialogue = "登录"),
            line(scene = "邮件提醒台词", dialogue = "邮件"),
            line(scene = "任务提醒台词", dialogue = "任务提醒"),
            line(scene = "任务完成台词", dialogue = "任务完成"),
            line(scene = "委托完成台词", dialogue = "委托完成"),
            line(scene = "誓约台词", dialogue = "誓约")
        )
        val tables = SkinVoiceIndex.classify(lines.map { it.skinName })
        val bySkin = lines.groupBy { it.skinName }
        fun pick(group: String) = Live2dVoicePolicy.pick(bySkin, lines, group, null, tables, null)?.dialogue
        assertEquals("摸头", pick("touch_head"))
        assertEquals("特殊触摸", pick("touch_special"))
        assertEquals("普通触摸", pick("touch_body"))
        assertEquals("普通触摸", pick("touch_drag"))
        assertEquals("回港", pick("home"))
        assertEquals("登录", pick("login"))
        assertEquals("邮件", pick("mail"))
        assertEquals("任务提醒", pick("mission"))
        assertEquals("任务完成", pick("mission_complete"))
        assertEquals("委托完成", pick("complete"))
        assertEquals("誓约", pick("wedding"))
    }

    @Test
    fun `未知动作组与空组不配音`() {
        val lines = listOf(line(scene = "摸头台词"), line(scene = "普通触摸台词"))
        val tables = SkinVoiceIndex.classify(lines.map { it.skinName })
        val bySkin = lines.groupBy { it.skinName }
        assertNull(Live2dVoicePolicy.pick(bySkin, lines, "idle", null, tables, null))
        assertNull(Live2dVoicePolicy.pick(bySkin, lines, "unknown_group", null, tables, null))
        assertNull(Live2dVoicePolicy.pick(bySkin, lines, null, null, tables, null))
    }

    @Test
    fun `当前皮肤优先于默认装扮，缺场景时退回默认装扮`() {
        val lines = listOf(
            line(skin = "默认装扮", scene = "普通触摸台词", dialogue = "默认触摸"),
            line(skin = "默认装扮", scene = "摸头台词", dialogue = "默认摸头"),
            line(skin = "换装皮肤", scene = "普通触摸台词", dialogue = "换装触摸")
        )
        val tables = SkinVoiceIndex.classify(lines.map { it.skinName })
        val bySkin = lines.groupBy { it.skinName }
        // 换装1 = 换装序列第 0 位；模型 _2 对应换装1
        assertEquals(
            "换装触摸",
            Live2dVoicePolicy.pick(bySkin, lines, "touch_body", 2, tables, null)?.dialogue
        )
        // 换装皮肤没有摸头台词 → 退回默认装扮的摸头台词
        assertEquals(
            "默认摸头",
            Live2dVoicePolicy.pick(bySkin, lines, "touch_head", 2, tables, null)?.dialogue
        )
    }

    @Test
    fun `只有日文音频的台词也可被选中`() {
        val lines = listOf(line(scene = "摸头台词", dialogue = "只有日文", cn = "", jp = "https://cdn/jp.mp3"))
        val tables = SkinVoiceIndex.classify(lines.map { it.skinName })
        val bySkin = lines.groupBy { it.skinName }
        assertEquals(
            "只有日文",
            Live2dVoicePolicy.pick(bySkin, lines, "touch_head", null, tables, null)?.dialogue
        )
    }

    @Test
    fun `动作组前缀兼容带后缀的手动模型组名`() {
        assertEquals(listOf("摸头"), Live2dVoicePolicy.sceneKeywords("touch_head2"))
        assertEquals(listOf("主界面", "大厅"), Live2dVoicePolicy.sceneKeywords("main_4"))
        assertEquals(listOf("普通触摸", "触摸"), Live2dVoicePolicy.sceneKeywords("touch_drag12"))
        assertNull(Live2dVoicePolicy.sceneKeywords("idle"))
    }
}
