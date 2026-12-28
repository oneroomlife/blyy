package com.azurlane.blyy.util

import com.azurlane.blyy.data.model.VoiceLine

/**
 * Live2D 动作组 × wiki 语音台词的匹配策略（纯逻辑，可 JVM 单测）。
 *
 * 动作组 → 场景关键词（与碧蓝航线 wiki 台词表头的前缀一致）：
 *  - `touch_head` → 摸头台词；`touch_body`/`touch_drag` → 普通触摸台词；
 *    `touch_special` → 特殊触摸台词
 *  - `main` / `main_1..N` → 主界面台词（第 N 个动作组对齐第 N 句，还原游戏里
 *    「播放主界面动作 1 → 说主界面台词 1」的配对）
 *  - `home` → 回港台词；`login` → 登录台词；`mail` → 邮件提醒；
 *    `mission` → 任务提醒；`mission_complete` → 任务完成；`complete` → 委托完成
 *  - `wedding` → 誓约台词（优先当前皮肤的【誓约】表）
 *
 * 选词优先级：誓约皮肤表（仅 wedding）→ 当前皮肤表 → 默认装扮表 → 全部台词；
 * 先精确场景关键词，全部落空再退回触摸系关键词兜底。
 */
object Live2dVoicePolicy {

    private val GROUP_SCENE_KEYWORDS: Map<String, List<String>> = mapOf(
        "touch_head" to listOf("摸头"),
        // 资源包直读产物里的拖拽反应（touch_dragN）与触摸待机（touch_idleN）
        "touch_drag" to listOf("普通触摸", "触摸"),
        "touch_idle" to listOf("普通触摸", "触摸"),
        "touch_special" to listOf("特殊触摸"),
        "touch_body" to listOf("普通触摸", "触摸"),
        "main" to listOf("主界面", "大厅"),
        "main_1" to listOf("主界面", "大厅"),
        "main_2" to listOf("主界面", "大厅"),
        "main_3" to listOf("主界面", "大厅"),
        "effect" to listOf("特殊触摸", "触摸"),
        "login" to listOf("登录"),
        "wedding" to listOf("誓约"),
        "home" to listOf("回港"),
        "complete" to listOf("委托完成"),
        "mail" to listOf("邮件"),
        "mission" to listOf("任务提醒", "任务"),
        "mission_complete" to listOf("任务完成")
    )

    private val FALLBACK_KEYWORDS = listOf("普通触摸", "触摸")

    /** `main_1` / `main_2` / `main_3`（以及更多主界面动作组）的序号提取 */
    private val MAIN_GROUP_RE = Regex("""^main_(\d+)$""")

    /**
     * 动作组 → 台词场景关键词；非动作组（待机/未知）返回 null。
     * 同时兼容手动模型常见的带后缀组名（`touch_head2` / `main_4` / `login_hx` 等）。
     */
    fun sceneKeywords(group: String?): List<String>? {
        val g = group?.trim()?.lowercase().orEmpty()
        if (g.isEmpty()) return null
        GROUP_SCENE_KEYWORDS[g]?.let { return it }
        return when {
            g.startsWith("touch_head") -> GROUP_SCENE_KEYWORDS["touch_head"]
            g.startsWith("touch_special") -> GROUP_SCENE_KEYWORDS["touch_special"]
            g.startsWith("touch_body") -> GROUP_SCENE_KEYWORDS["touch_body"]
            g.startsWith("touch_drag") -> GROUP_SCENE_KEYWORDS["touch_drag"]
            g.startsWith("touch_idle") -> GROUP_SCENE_KEYWORDS["touch_idle"]
            g.startsWith("main_") -> GROUP_SCENE_KEYWORDS["main"]
            g.startsWith("login") -> GROUP_SCENE_KEYWORDS["login"]
            g.startsWith("wedding") -> GROUP_SCENE_KEYWORDS["wedding"]
            g.startsWith("home") -> GROUP_SCENE_KEYWORDS["home"]
            g.startsWith("mail") -> GROUP_SCENE_KEYWORDS["mail"]
            g.startsWith("mission_complete") -> GROUP_SCENE_KEYWORDS["mission_complete"]
            g.startsWith("mission") -> GROUP_SCENE_KEYWORDS["mission"]
            g.startsWith("complete") -> GROUP_SCENE_KEYWORDS["complete"]
            else -> null
        }
    }

    /**
     * 选择一条台词。
     *
     * @param linesBySkin 按 wiki 表名（真实皮肤名）分组的台词
     * @param allLines 当前舰全部台词（保证顺序与 wiki 页一致，供主界面序号对齐）
     * @param group 动作组名（可为空；为空/无映射时不配音）
     * @param skinIndex 模型目录 `_N` 尾号（null/1 = 默认装扮）
     * @param tables 皮肤表分类（默认/换装序列/誓约/改造）
     * @param lastPlayed 上一条已播放台词（随机时避免连续重复）
     */
    fun pick(
        linesBySkin: Map<String, List<VoiceLine>>,
        allLines: List<VoiceLine>,
        group: String?,
        skinIndex: Int?,
        tables: SkinVoiceIndex.SkinTables,
        lastPlayed: VoiceLine?
    ): VoiceLine? {
        if (allLines.isEmpty()) return null
        val keywords = sceneKeywords(group) ?: return null
        // 资源目录 _N：_1=通常，_2 起对应换装1、换装2…（换装k = 换装序列第 k-2 位）
        val targetSkin = skinIndex?.let { idx ->
            if (idx >= 2) tables.skinSequence.getOrNull(idx - 2) else null
        }
        val oathSkin = if (group?.trim()?.lowercase() == "wedding") {
            tables.oathNames.firstOrNull()
        } else null

        val pools = buildList {
            oathSkin?.let { add(linesBySkin[it].orEmpty()) }
            targetSkin?.let { add(linesBySkin[it].orEmpty()) }
            add(allLines.filter { it.skinName in tables.defaultNames })
            add(allLines)
        }
        val ordinal = mainOrdinal(group)
        for (pool in pools) {
            pickByKeywords(pool, keywords, ordinal, lastPlayed)?.let { return it }
        }
        for (pool in pools) {
            pickByKeywords(pool, FALLBACK_KEYWORDS, null, lastPlayed)?.let { return it }
        }
        return null
    }

    private fun mainOrdinal(group: String?): Int? {
        val match = MAIN_GROUP_RE.matchEntire(group?.trim()?.lowercase() ?: return null) ?: return null
        val n = match.groupValues[1].toIntOrNull() ?: return null
        return if (n >= 1) n - 1 else null
    }

    private fun pickByKeywords(
        pool: List<VoiceLine>,
        keywords: List<String>,
        ordinal: Int?,
        lastPlayed: VoiceLine?
    ): VoiceLine? {
        // 中/日任一侧有音频即可播放（语言开关在播放侧决定优先语种）
        val valid = pool.filter { it.audioUrlCn.isNotBlank() || it.audioUrlJp.isNotBlank() }
        if (valid.isEmpty()) return null
        for (k in keywords) {
            val matched = valid.filter { it.scene.contains(k) }
            if (matched.isEmpty()) continue
            // 主界面动作组 main_N：对齐第 N 句主界面台词；序号越界再走随机不重复
            if (ordinal != null && ordinal in matched.indices) return matched[ordinal]
            val candidates = if (matched.size > 1 && lastPlayed != null) {
                matched.filter { it != lastPlayed }.ifEmpty { matched }
            } else matched
            return candidates.random()
        }
        return null
    }
}
