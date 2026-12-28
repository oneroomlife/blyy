package com.azurlane.blyy.util.unity

import android.util.Log
import java.util.Locale

/**
 * 资源包内的「绑定路径索引」：把动作曲线的 `path` hash 反查成 moc3 参数 / 部件 id。
 *
 * Live2D 的 Unity 版把每个参数、部件做成一个 GameObject（参数挂在根节点的
 * `Parameters` 下，部件挂在 `Parts` 下，名字就是 moc3 的 id），Mecanim 动作曲线
 * 只记录**完整路径的哈希**与属性哈希（`Animator.StringToHash`）：
 *  - 属性 `Value`（CRC32 3702945584）→ 参数曲线（Target = `Parameter`）
 *  - 属性 `Opacity`（CRC32 2353026298）→ 部件不透明度曲线（Target = `PartOpacity`）
 *
 * 路径写法随动画根节点不同：可能是 `根/Parameters/ParamAngleX`，也可能是动画根
 * 之下的相对路径 `Parameters/ParamAngleX`。这里对每层后缀都建索引，
 * 命中即用（CRC32 撞库概率可忽略）。
 */
internal class Live2dRigIndex(
    /** hash → 参数 id（仅 `Parameters` 子树） */
    private val paramHashes: Map<Long, String>,
    /** hash → 部件 id（仅 `Parts` 子树） */
    private val partHashes: Map<Long, String>,
    /** 资源包里出现的全部参数 id（`Parameters` 子树下的 GameObject 名） */
    val parameterNames: Set<String>,
    /** 资源包里全部 GameObject 名（用于识别内置触摸区网格等） */
    val nodeNames: Set<String> = emptySet()
) {

    enum class TargetKind(val jsonValue: String) {
        PARAMETER("Parameter"),
        PART_OPACITY("PartOpacity")
    }

    /** 绑定解析结果：目标类型 + moc3 id */
    data class MotionTarget(val id: String, val kind: TargetKind) {
        val jsonTarget: String get() = kind.jsonValue
    }

    /**
     * 绑定 → 动作曲线目标。
     * 属性为 `Opacity` 的绑定只命中部件表；其余（`Value` 及未知属性兜底）命中参数表。
     */
    fun resolve(binding: AnimationClipDecoder.Binding): MotionTarget? {
        return if (binding.attribute == ATTRIBUTE_OPACITY) {
            partHashes[binding.pathHash]?.let { MotionTarget(it, TargetKind.PART_OPACITY) }
        } else {
            paramHashes[binding.pathHash]?.let { MotionTarget(it, TargetKind.PARAMETER) }
        }
    }

    /** 绑定 → moc3 参数 id（PartOpacity 等非参数目标返回 null） */
    fun paramOf(binding: AnimationClipDecoder.Binding): String? =
        if (binding.attribute == ATTRIBUTE_OPACITY) null else paramHashes[binding.pathHash]

    /** 绑定 → moc3 部件 id（仅 `Opacity` 属性） */
    fun partOf(binding: AnimationClipDecoder.Binding): String? =
        if (binding.attribute == ATTRIBUTE_OPACITY) partHashes[binding.pathHash] else null

    /**
     * 眨眼组参数：同时兼容标准命名（`ParamEyeLOpen`）与旧版大写命名
     * （`PARAM_EYE_L_OPEN`），按「归一化后仅保留字母数字」比对。
     */
    fun eyeBlinkIds(): List<String> {
        val left = findParam(EYE_LEFT_NORMS) ?: return emptyList()
        val right = findParam(EYE_RIGHT_NORMS) ?: return emptyList()
        return listOf(left, right)
    }

    /** 口型组参数：兼容 `ParamMouthOpenY` / `PARAM_MOUTH_OPEN_Y` / `ParamMouthOpen` */
    fun lipSyncIds(): List<String> {
        findParam(setOf("parammouthopeny"))?.let { return listOf(it) }
        val loose = parameterNames.filter { normParam(it).startsWith("parammouthopen") }
            .sortedWith(paramPreference())
        return loose.take(1)
    }

    /**
     * 识别皮肤自带的触摸区网格（moc3 drawable）：
     *  - AL 游戏包内置：`TouchHead` / `TouchBody` / `TouchSpecial`
     *  - 官方/二创模型常见：`HitAreaHead` / `HitAreaBody` / `HitAreaSpecial`
     * 返回 `drawableId to 语义名`（顺序固定 head → body → special）。
     * 不识别 `TouchIdle*` / `TouchDrag*` 等交互状态辅助网格，避免误当触摸区。
     */
    fun hitAreaIds(): List<Pair<String, String>> {
        if (nodeNames.isEmpty()) return emptyList()
        val out = ArrayList<Pair<String, String>>(3)
        fun pick(pattern: Regex, displayName: String) {
            val hit = nodeNames.filter { pattern.matches(it) }
                .minWithOrNull(compareBy<String> { touchAreaRank(it) }.thenBy { it })
                ?: return
            if (out.none { it.first == hit }) out += hit to displayName
        }
        pick(Regex("""^(?:Touch|HitArea)Head\d*$""", RegexOption.IGNORE_CASE), "Head")
        pick(Regex("""^(?:Touch|HitArea)Body\d*$""", RegexOption.IGNORE_CASE), "Body")
        pick(Regex("""^(?:Touch|HitArea)(?:Special|Chest|Bust)\d*$""", RegexOption.IGNORE_CASE), "Special")
        return out
    }

    private fun touchAreaRank(id: String): Int = when {
        id.startsWith("Touch", ignoreCase = true) -> 0
        id.startsWith("HitArea", ignoreCase = true) -> 1
        else -> 2
    }

    private fun findParam(norms: Set<String>): String? =
        parameterNames.filter { normParam(it) in norms }.minWithOrNull(paramPreference())

    private fun paramPreference(): Comparator<String> =
        compareBy<String> { if (it.startsWith("Param")) 0 else 1 }.thenBy { it }

    companion object {
        private const val TAG = "Live2dRigIndex"

        /** `Animator.StringToHash("Value")` */
        val ATTRIBUTE_VALUE: Long = AnimatorHash.hash("Value")

        /** `Animator.StringToHash("Opacity")` */
        val ATTRIBUTE_OPACITY: Long = AnimatorHash.hash("Opacity")

        private val EYE_LEFT_NORMS = setOf("parameyelopen", "parameyeopenl")
        private val EYE_RIGHT_NORMS = setOf("parameyeropen", "parameyeopenr")

        /** GameObject / Transform 类 ID */
        private const val CLASS_GAME_OBJECT = 1
        private const val CLASS_TRANSFORM = 4

        private const val MAX_DEPTH = 64

        /** 归一化参数 id：仅保留字母数字并小写（`PARAM_EYE_L_OPEN` → `parameyelopen`） */
        private fun normParam(id: String): String =
            id.lowercase(Locale.ROOT).filter { it in 'a'..'z' || it in '0'..'9' }

        fun build(sf: SerializedFile): Live2dRigIndex {
            val names = HashMap<Long, String>(4096)
            for (def in sf.objectsOfClass(CLASS_GAME_OBJECT)) {
                val values = runCatching { sf.readValues(def) }.getOrNull() ?: continue
                val name = values["m_Name"] as? String ?: continue
                names[def.pathID] = name
            }

            // transform pathId → (父 transform, 所属 GameObject)
            val parents = HashMap<Long, Long>(4096)
            val owners = HashMap<Long, Long>(4096)
            for (def in sf.objectsOfClass(CLASS_TRANSFORM)) {
                val values = runCatching { sf.readValues(def) }.getOrNull() ?: continue
                parents[def.pathID] = pptrPathId(values["m_Father"])
                owners[def.pathID] = pptrPathId(values["m_GameObject"])
            }

            val paramHashes = HashMap<Long, String>(8192)
            val partHashes = HashMap<Long, String>(2048)
            val allHashes = HashMap<Long, String>(8192)
            val paramNames = LinkedHashSet<String>(1024)
            val pathCache = HashMap<Long, String>(4096)

            fun pathOf(transformId: Long): String {
                pathCache[transformId]?.let { return it }
                val segments = ArrayList<String>(8)
                var cur = transformId
                var guard = 0
                while (cur != 0L && guard < MAX_DEPTH) {
                    val name = owners[cur]?.let { names[it] }
                    if (name == null) break
                    segments += name
                    cur = parents[cur] ?: 0L
                    guard++
                }
                val path = segments.asReversed().joinToString("/")
                pathCache[transformId] = path
                return path
            }

            fun indexSuffixes(path: String, target: MutableMap<Long, String>, leaf: String) {
                val segments = path.split('/')
                for (k in segments.indices) {
                    val suffix = if (k == 0) path else segments.subList(k, segments.size).joinToString("/")
                    target.putIfAbsent(AnimatorHash.hash(suffix), leaf)
                }
            }

            for (transformId in owners.keys) {
                val path = pathOf(transformId)
                if (path.isEmpty()) continue
                val segments = path.split('/')
                val leaf = segments.last()
                if (leaf.isBlank()) continue
                indexSuffixes(path, allHashes, leaf)
                if ("Parameters" in segments) {
                    paramNames += leaf
                    indexSuffixes(path, paramHashes, leaf)
                } else if ("Parts" in segments) {
                    indexSuffixes(path, partHashes, leaf)
                }
            }
            // 非标准骨架（路径里没有 Parameters 分组）：退回全部节点建参数索引，保持旧行为
            if (paramHashes.isEmpty()) {
                paramHashes.putAll(allHashes)
            }

            val nodeNames = names.values.filter { it.isNotBlank() }.toSet()
            Log.d(TAG, "绑定路径索引：paramHash ${paramHashes.size}, partHash ${partHashes.size}, 参数 ${paramNames.size}")
            return Live2dRigIndex(paramHashes, partHashes, paramNames, nodeNames)
        }

        private fun pptrPathId(raw: Any?): Long {
            val map = raw as? Map<*, *> ?: return 0L
            return (map["m_PathID"] as? Number)?.toLong() ?: 0L
        }
    }
}
