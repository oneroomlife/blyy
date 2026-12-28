package com.azurlane.blyy.util.unity

import java.io.File
import kotlin.math.abs
import kotlin.math.min

/**
 * 流式片段单条曲线的关键帧（保留 Unity `m_StreamedClip` 的三次多项式系数）。
 *
 * Unity 流式关键帧在区间 `[time, 下一关键帧]` 内以三次多项式
 * `value(x) = ((c0*x + c1)*x + outSlope)*x + value`（`x = t - time`）取值；
 * 用端点值与两端切线转换出的三次 Bezier 段可以精确复现原曲线，避免稀疏关键帧
 * 线性化后动作发硬/丢失缓动。
 */
internal class MotionCurveKey(
    val time: Float,
    val value: Float,
    val c0: Float,
    val c1: Float,
    val outSlope: Float
)

/**
 * `motion3.json` 生成器（Cubism 3/4 动作格式）。
 *
 * ## 曲线段格式
 * `Segments` 是扁平浮点数组：首两个数为起点 `(time, value)`，其后每段是
 * `[类型, …参数]`：Linear / Stepped / InverseStepped 各 3 个数、Bezier 7 个数。
 *
 * ## 与 Cubism 解析器严格对齐的两处坑（都踩过）
 * 1. **只有起点、没有段的曲线仍然会占用一个 `segments` 槽位**：
 *    `CubismMotion.parse` 每轮循环先写 `segments[o].basePointIndex` 再按段类型取值，
 *    循环结束前无条件 `++o`。所以常量曲线若写成 `[0, value]`（0 段），
 *    解析器会写到 `TotalSegmentCount` 之外 → `Cannot set properties of undefined`。
 *    这里给常量曲线补一个覆盖整段时长的 Linear 段，槽位数与计数始终一致。
 * 2. `Meta.TotalSegmentCount` / `TotalPointCount` 必须**精确等于**解析器实际会
 *    消费的槽位/点数（Linear/Stepped 1 点、Bezier 3 点），多一个少一个都会让整条动作
 *    被判为加载失败。
 *
 * ## 三次曲线还原（[addSplineCurve]）
 * 每个关键帧携带 Unity 原生的 `c0/c1/outSlope/value`，相邻关键帧之间按三次 Hermite
 * 转为 Cubism Bezier 段（受限 Bezier 语义下控制点 x 位于 1/3、2/3 处，等价于时间线性
 * 参数化）；多项式恒定但下一帧值不同（阶梯切换）时写 Stepped 段。
 *
 * ## 待机动作的首尾闭合
 * 碧蓝的 idle 剪辑是按「播一次再由游戏交叉淡化到下一段」制作的，直接原地循环会在
 * 接缝处**跳变**：实测 `chaijun_6` 的 82 条 idle 全部存在首尾差（典型是特效/开关类
 * 参数 `TX_...`/`Circle_QTE_...` 从 0 直接跳到满量程，每圈闪一下）。
 * [loopSeamless] = true 时在最后 [SEAM_WINDOW_SEC] 内用三次 Hermite 平滑收敛到首帧值
 * （起点切线承接原曲线、终点切线为 0），使任意 idle 都能被运行时原地无限循环而不露接缝。
 */
private const val SEAM_WINDOW_SEC = 0.35f

internal class Motion3Builder(
    private val duration: Float,
    private val fps: Float,
    private val loop: Boolean,
    /** 待机动作：做首尾闭合，保证原地循环无跳变 */
    private val loopSeamless: Boolean = false
) {
    private sealed class Segment {
        abstract val endTime: Float
        abstract val endValue: Float

        class Linear(override val endTime: Float, override val endValue: Float) : Segment()
        class Stepped(override val endTime: Float, override val endValue: Float) : Segment()
        class Bezier(
            val cp1Time: Float,
            val cp1Value: Float,
            val cp2Time: Float,
            val cp2Value: Float,
            override val endTime: Float,
            override val endValue: Float
        ) : Segment()
    }

    private val body = StringBuilder(4096)
    private var curveCount = 0
    private var segmentSlots = 0
    private var pointCount = 0

    /**
     * 追加一条参数曲线（统一线性段）。
     * @return 是否写入（点数不足 / 全为非法值时返回 false）
     */
    fun addCurve(
        id: String,
        times: FloatArray,
        values: FloatArray,
        target: String = TARGET_PARAMETER
    ): Boolean {
        if (id.isBlank() || times.isEmpty() || times.size != values.size) return false
        val cleaned = sanitize(times, values)
        if (cleaned.isEmpty()) return false
        if (cleaned.size == 1) return addConstantCurve(id, cleaned[0].second, target)
        val points = if (loopSeamless) seamClose(cleaned) else cleaned
        appendCurveHead(id, target)
        // 起点
        body.append('0').append(',').append(fmt(points[0].second))
        var segments = 0
        var pointCount = 1
        var lastTime = points[0].first
        for (i in 1 until points.size) {
            val t = points[i].first
            if (t <= lastTime) continue
            lastTime = t
            body.append(',').append('0').append(',')
                .append(fmt(t)).append(',').append(fmt(points[i].second))
            segments++
            pointCount++
        }
        finishCurve()
        segmentSlots += if (segments > 0) segments else 1
        this.pointCount += pointCount
        return true
    }

    /**
     * 追加一条由 Unity 三次多项式关键帧还原的曲线（精确还原缓动/过冲，阶梯切换用 Stepped）。
     */
    fun addSplineCurve(
        id: String,
        keys: List<MotionCurveKey>,
        target: String = TARGET_PARAMETER
    ): Boolean {
        if (id.isBlank()) return false
        val clean = sanitizeSpline(keys)
        if (clean.isEmpty()) return false
        if (clean.size == 1) return addConstantCurve(id, clean[0].value, target)
        val firstValue = clean.first().value
        val segments = if (loopSeamless) {
            buildSeamClosedSegments(clean, firstValue)
        } else {
            buildPlainSegments(clean)
        }
        if (segments.isEmpty()) return addConstantCurve(id, firstValue, target)
        writeSplineCurve(id, target, clean.first().time, firstValue, segments)
        return true
    }

    /** 追加一条常量曲线（覆盖整段时长的一次 Linear 段） */
    fun addConstantCurve(
        id: String,
        value: Float,
        target: String = TARGET_PARAMETER
    ): Boolean {
        if (id.isBlank() || !value.isFinite()) return false
        appendCurveHead(id, target)
        val end = if (duration > 0.001f) duration else 0.1f
        val v = fmt(value)
        body.append('0').append(',').append(v)
            .append(',').append('0').append(',').append(fmt(end)).append(',').append(v)
        finishCurve()
        segmentSlots += 1
        pointCount += 2
        return true
    }

    /** 组装完整 JSON；没有任何曲线时返回 null（不允许生成空动作） */
    fun build(): String? {
        if (curveCount == 0) return null
        val sb = StringBuilder(body.length + 512)
        sb.append("{\"Version\":3,\"Meta\":{")
        sb.append("\"Duration\":").append(fmt(if (duration > 0.001f) duration else 0.5f))
        sb.append(",\"Fps\":").append(fmt(if (fps > 0f) fps else 60f))
        sb.append(",\"Loop\":").append(loop)
        sb.append(",\"AreBeziersRestricted\":true")
        sb.append(",\"CurveCount\":").append(curveCount)
        sb.append(",\"UserDataCount\":0,\"TotalUserDataSize\":0")
        sb.append(",\"TotalSegmentCount\":").append(segmentSlots)
        sb.append(",\"TotalPointCount\":").append(pointCount)
        sb.append("},\"Curves\":[").append(body).append("]}")
        return sb.toString()
    }

    fun writeTo(file: File) {
        val json = build() ?: error("动作曲线为空")
        file.parentFile?.mkdirs()
        file.writeText(json)
    }

    // ------------------------------------------------------------------ 内部

    private fun appendCurveHead(id: String, target: String) {
        if (curveCount > 0) body.append(',')
        body.append("{\"Target\":\"").append(target).append("\",\"Id\":\"").append(escape(id))
            .append("\",\"FadeInTime\":-1,\"FadeOutTime\":-1,\"Segments\":[")
        curveCount++
    }

    private fun finishCurve() {
        body.append("]}")
    }

    /** 关键帧净化：非有限值丢弃、时间非负且单调、同一时刻后到的关键帧覆盖前者 */
    private fun sanitizeSpline(keys: List<MotionCurveKey>): List<MotionCurveKey> {
        val out = ArrayList<MotionCurveKey>(keys.size)
        for (k in keys) {
            if (!k.time.isFinite() || !k.value.isFinite()) continue
            val t = if (k.time > 0f) k.time else 0f
            val c0 = if (k.c0.isFinite()) k.c0 else 0f
            val c1 = if (k.c1.isFinite()) k.c1 else 0f
            val outSlope = if (k.outSlope.isFinite()) k.outSlope else 0f
            if (out.isNotEmpty() && t <= out.last().time + 1e-5f) {
                // 同一时间（含 -FLT_MAX 归一化到 0 的初始帧）后到的真实帧覆盖前者
                out[out.size - 1] = MotionCurveKey(out.last().time, k.value, c0, c1, outSlope)
            } else {
                out += MotionCurveKey(t, k.value, c0, c1, outSlope)
            }
        }
        // 起点不在 0：补一个保持首值的起始关键帧，避免 Cubism 采样前值悬空；
        // 单关键帧交给 addConstantCurve 铺满整段时长，不补点
        if (out.size > 1 && out.first().time > 1e-4f) {
            out.add(0, MotionCurveKey(0f, out.first().value, 0f, 0f, 0f))
        }
        return out
    }

    private fun evalPoly(k: MotionCurveKey, dx: Float): Float =
        ((k.c0 * dx + k.c1) * dx + k.outSlope) * dx + k.value

    private fun slopePoly(k: MotionCurveKey, dx: Float): Float =
        (3f * k.c0 * dx + 2f * k.c1) * dx + k.outSlope

    private fun buildPlainSegments(clean: List<MotionCurveKey>): List<Segment> {
        val out = ArrayList<Segment>(clean.size)
        for (i in 0 until clean.size - 1) {
            segmentBetween(clean[i], clean[i + 1].time, clean[i + 1].value)?.let { out += it }
        }
        return out
    }

    /**
     * [a] 的三次多项式 → 到 [endTime]/[endValue] 的段。
     * 多项式在该时刻的取值与下一关键帧值相差超过阈值（Unity 阶梯切线）时写 Stepped 段，
     * 保持前一值直到 [endTime] 再跳变。
     */
    private fun segmentBetween(a: MotionCurveKey, endTime: Float, endValue: Float): Segment? {
        val dt = endTime - a.time
        if (!(dt > 1e-5f)) return null
        val rawEnd = evalPoly(a, dt)
        val rawSlope = slopePoly(a, dt)
        if (!rawEnd.isFinite() || !rawSlope.isFinite()) return Segment.Linear(endTime, endValue)
        if (abs(rawEnd - endValue) > 0.02f) return Segment.Stepped(endTime, endValue)
        if (abs(a.c0) < 1e-5f && abs(a.c1) < 1e-5f) return Segment.Linear(endTime, endValue)
        return hermiteSegment(a.time, a.value, a.outSlope, endTime, endValue, rawSlope)
    }

    /** Hermite 端点值/切线 → 三次 Bezier 段（Cubism 受限 Bezier：控制点 x 在 1/3、2/3） */
    private fun hermiteSegment(
        t0: Float,
        v0: Float,
        m0In: Float,
        t1: Float,
        v1: Float,
        m1In: Float
    ): Segment {
        val dt = t1 - t0
        if (!(dt > 1e-5f)) return Segment.Linear(t1, v1)
        val m0 = if (m0In.isFinite()) m0In else 0f
        val m1 = if (m1In.isFinite()) m1In else 0f
        val cp1v = v0 + m0 * dt / 3f
        val cp2v = v1 - m1 * dt / 3f
        if (!cp1v.isFinite() || !cp2v.isFinite()) return Segment.Linear(t1, v1)
        return Segment.Bezier(t0 + dt / 3f, cp1v, t1 - dt / 3f, cp2v, t1, v1)
    }

    /** 采样原曲线在 [at] 处的值与切线（超出末关键帧按保持末值处理） */
    private fun sampleCurve(clean: List<MotionCurveKey>, at: Float): Pair<Float, Float> {
        if (clean.isEmpty() || at <= clean.first().time) return (clean.firstOrNull()?.value ?: 0f) to 0f
        var last: MotionCurveKey = clean.first()
        for (i in 0 until clean.size - 1) {
            val a = clean[i]
            val b = clean[i + 1]
            if (at < b.time) {
                val dx = at - a.time
                val v = evalPoly(a, dx)
                val m = slopePoly(a, dx)
                if (v.isFinite() && m.isFinite()) return v to m
                return b.value to 0f
            }
            last = b
        }
        return last.value to 0f
    }

    /**
     * 待机首尾闭合（三次曲线版）：
     *  - 原曲线段完整保留到 [seamStart]，跨过 seamStart 的区间按原多项式截断；
     *  - [seamStart, duration] 用一段 Hermite 三次曲线收敛到首帧值（终点切线 0），
     *    起点切线承接截断处斜率（限制幅值防过冲）。
     */
    private fun buildSeamClosedSegments(clean: List<MotionCurveKey>, firstValue: Float): List<Segment> {
        val total = if (duration > 0.001f) duration else clean.last().time
        val window = min(SEAM_WINDOW_SEC, total * 0.25f)
        if (window <= 0.01f || clean.isEmpty()) return buildPlainSegments(clean)
        val seamStart = total - window
        val out = ArrayList<Segment>(clean.size + 2)
        var endTime = clean.first().time
        var endValue = clean.first().value

        // 1) 原始曲线：保留完全位于 seamStart 之前的段；跨 seamStart 的区间截断
        for (i in 0 until clean.size - 1) {
            val a = clean[i]
            val b = clean[i + 1]
            if (b.time <= seamStart + 1e-5f) {
                segmentBetween(a, b.time, b.value)?.let {
                    out += it
                    endTime = it.endTime
                    endValue = it.endValue
                }
                continue
            }
            if (a.time < seamStart - 1e-5f) {
                val dt = seamStart - a.time
                val v = evalPoly(a, dt)
                val targetValue = if (v.isFinite()) v else b.value
                if (seamStart > endTime + 1e-5f) {
                    val seg = segmentBetween(a, seamStart, targetValue)
                    if (seg != null) {
                        out += seg
                        endTime = seg.endTime
                        endValue = seg.endValue
                    }
                }
            }
            break
        }
        // 2) 曲线末关键帧早于 seamStart：保持末值到 seamStart
        if (endTime < seamStart - 1e-5f) {
            out += Segment.Linear(seamStart, endValue)
            endTime = seamStart
        }
        // 3) 闭合段：seamStart → duration，终点等于首帧值、末切线 0
        val dtClose = total - endTime
        if (dtClose > 1e-5f) {
            val sampled = sampleCurve(clean, endTime)
            val vStart = endValue
            val mRaw = sampled.second
            if (abs(vStart - firstValue) < 1e-5f && abs(mRaw) < 1e-5f) {
                out += Segment.Linear(total, firstValue)
            } else {
                val maxSlope = 3f * abs(firstValue - vStart) / dtClose
                val m0 = if (maxSlope > 1e-5f && mRaw.isFinite()) {
                    mRaw.coerceIn(-maxSlope, maxSlope)
                } else 0f
                out += hermiteSegment(endTime, vStart, m0, total, firstValue, 0f)
            }
        }
        return out
    }

    private fun writeSplineCurve(
        id: String,
        target: String,
        startTime: Float,
        startValue: Float,
        segments: List<Segment>
    ) {
        appendCurveHead(id, target)
        body.append(fmt(startTime)).append(',').append(fmt(startValue))
        var slots = 0
        var points = 1
        for (seg in segments) {
            when (seg) {
                is Segment.Linear -> {
                    body.append(",0,").append(fmt(seg.endTime)).append(',').append(fmt(seg.endValue))
                    points += 1
                }
                is Segment.Stepped -> {
                    // Cubism Stepped 段：整段保持起点值，到段末时间点后切换为终点值
                    body.append(",2,").append(fmt(seg.endTime)).append(',').append(fmt(seg.endValue))
                    points += 1
                }
                is Segment.Bezier -> {
                    body.append(",1,")
                        .append(fmt(seg.cp1Time)).append(',').append(fmt(seg.cp1Value)).append(',')
                        .append(fmt(seg.cp2Time)).append(',').append(fmt(seg.cp2Value)).append(',')
                        .append(fmt(seg.endTime)).append(',').append(fmt(seg.endValue))
                    points += 3
                }
            }
            slots++
        }
        finishCurve()
        segmentSlots += if (slots > 0) slots else 1
        pointCount += points
    }

    /**
     * 待机动作首尾闭合（线性折线版，保留给 [addCurve] 的调用方）：
     * 最后 [SEAM_WINDOW_SEC] 内把值从「原始曲线」平滑拉到「首帧值」。
     *
     * 权重用 smoothstep（`3p²-2p³`），在窗口起点权重 0（与原曲线 C0/C1 连续）、
     * 终点权重 1（值精确等于首帧值）；再补一个 `t = duration` 的收尾点，
     * 运行时把 startTime 重置回 0 时参数不发生跳变。
     */
    private fun seamClose(points: List<Pair<Float, Float>>): List<Pair<Float, Float>> {
        if (points.size < 2) return points
        val total = if (duration > 0.001f) duration else points.last().first
        val window = min(SEAM_WINDOW_SEC, total * 0.25f)
        if (window <= 0.01f) return points
        val seamStart = total - window
        val firstValue = points.first().second
        val out = ArrayList<Pair<Float, Float>>(points.size + 2)
        for ((t, v) in points) {
            if (t <= seamStart) {
                out += t to v
                continue
            }
            val p = ((t - seamStart) / window).coerceIn(0f, 1f)
            val w = p * p * (3f - 2f * p)      // smoothstep
            if (out.isNotEmpty() && t <= out.last().first) {
                out[out.size - 1] = out.last().first to (v + (firstValue - v) * w)
            } else {
                out += t to (v + (firstValue - v) * w)
            }
        }
        // 收尾点：值精确等于首帧值，保证 t→duration 与 t→0 无差
        if (out.last().first < total - 1e-4f) out += total to firstValue
        else out[out.size - 1] = out.last().first to firstValue
        return out
    }

    /**
     * 时间去重（同帧多值取后者）+ 单调化 + 连续同值压缩（保留首尾）。
     * streamed 片段在同一时间点可能重复记录同一曲线，直接保留会让 Cubism 的
     * 二分查找退化成随机取值。
     */
    private fun sanitize(times: FloatArray, values: FloatArray): List<Pair<Float, Float>> {
        val sorted = ArrayList<Pair<Float, Float>>(times.size)
        for (i in times.indices) {
            val t = times[i]
            val v = values[i]
            if (!t.isFinite() || !v.isFinite()) continue
            val clamped = if (t > 0f) t else 0f
            if (sorted.isNotEmpty() && clamped <= sorted.last().first) {
                sorted[sorted.size - 1] = sorted.last().first to v
            } else {
                sorted += clamped to v
            }
        }
        if (sorted.size <= 2) return sorted
        val out = ArrayList<Pair<Float, Float>>(sorted.size)
        for (i in sorted.indices) {
            val cur = sorted[i]
            if (i > 0 && i < sorted.size - 1) {
                val prev = out.last()
                val next = sorted[i + 1]
                if (abs(cur.second - prev.second) < 1e-4f &&
                    abs(next.second - cur.second) < 1e-4f
                ) {
                    continue
                }
            }
            out += cur
        }
        return out
    }

    /** 定点格式化（4 位小数，去掉尾随 0）：避免 `1.0E-5` 这类科学计数法进 JSON */
    private fun fmt(value: Float): String {
        val scaled = Math.round(value.toDouble() * 10000.0)
        if (scaled == 0L) return "0"
        val neg = scaled < 0
        val abs = kotlin.math.abs(scaled)
        val intPart = abs / 10000
        val frac = abs % 10000
        val sb = StringBuilder(12)
        if (neg) sb.append('-')
        sb.append(intPart)
        if (frac != 0L) {
            var s = frac.toString()
            while (s.length < 4) s = "0$s"
            s = s.trimEnd('0')
            sb.append('.').append(s)
        }
        return sb.toString()
    }

    private fun escape(text: String): String =
        if (text.indexOf('"') < 0 && text.indexOf('\\') < 0) text else text.replace("\\", "\\\\").replace("\"", "\\\"")

    companion object {
        const val TARGET_PARAMETER = "Parameter"
        const val TARGET_PART_OPACITY = "PartOpacity"
    }
}

/**
 * 单个 AnimationClip → motion3.json 的完整编码（抽取器与单测共用同一路径）。
 */
internal object Live2dMotionEncoder {

    fun encode(
        clip: AnimationClipDecoder.Clip,
        rig: Live2dRigIndex,
        loopSeamless: Boolean
    ): String? {
        val builder = Motion3Builder(
            duration = clip.duration,
            fps = clip.fps,
            loop = clip.loop,
            loopSeamless = loopSeamless
        )
        var curveCount = 0
        for (ci in clip.bindings.indices) {
            val target = rig.resolve(clip.bindings[ci]) ?: continue
            if (ci < clip.streamedCurveCount) {
                val keys = AnimationClipDecoder.trackKeys(clip, ci)
                if (keys.isEmpty()) continue
                if (keys.size == 1) {
                    if (builder.addConstantCurve(target.id, keys[0].value, target.jsonTarget)) curveCount++
                } else if (builder.addSplineCurve(target.id, keys, target.jsonTarget)) {
                    curveCount++
                }
            } else {
                val value = AnimationClipDecoder.constantOf(clip, ci) ?: continue
                if (builder.addConstantCurve(target.id, value, target.jsonTarget)) curveCount++
            }
        }
        if (curveCount == 0) return null
        return builder.build()
    }
}

/** 碧蓝航线动作片段名 → 查看器动作组（与语音场景表 key 保持一字不差） */
internal object Live2dMotionGroups {

    /** 待机组名（运行时按名字大小写不敏感匹配；此处统一小写） */
    const val IDLE = "idle"

    /** 单独成组的语义动作（顺序即查看器展示顺序的优先级） */
    private val NAMED = listOf(
        "touch_head", "touch_body", "touch_special", "touch_drag",
        "main_1", "main_2", "main_3", "login", "home", "mail",
        "mission_complete", "mission", "complete", "effect", "wedding"
    )

    /** `main_<序号>`（含 `main_10` 等两位序号，避免被 `main_1` 前缀吃掉） */
    private val MAIN_NUMBERED = Regex("""^main_(\d+)(?:_|$)""")

    fun of(clipName: String): String {
        // touch_idle 与 idle 都是待机环：游戏里按权重随机播放，合并成 idle 组
        if (clipName == IDLE || clipName.startsWith("idle") || clipName.startsWith("touch_idle")) {
            return IDLE
        }
        // main_N：仅 1/2/3 单独成组（对应主界面 1~3 句台词动作），其余序号归入 main
        val mainMatch = MAIN_NUMBERED.find(clipName)
        if (mainMatch != null) {
            val n = mainMatch.groupValues[1]
            return if (n == "1" || n == "2" || n == "3") "main_$n" else "main"
        }
        for (g in NAMED) {
            // 前缀匹配即可覆盖 touch_drag12 / touch_head_shop_hx / mission_complete 这类带后缀名字；
            // NAMED 的顺序保证 mission_complete 先于 mission 命中
            if (clipName.startsWith(g)) return g
        }
        return clipName.substringBefore('_').ifBlank { "idle" }
    }
}
