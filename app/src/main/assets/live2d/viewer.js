/**
 * Live2D 查看器渲染逻辑（运行于 WebView，页面由拦截器以 https://live2d.local 提供）。
 *
 * 职责：
 *  - 加载 Cubism 4 模型（pixi-live2d-display + Cubism Core）
 *  - 手势：单指拖动平移 / 双指捏合缩放 / 双击复位 / 点击随机触摸动作
 *  - 视线跟随指针（model.focus）
 *  - 待机动作自动循环（idle 组由运行时自动接管）
 *  - 模型加载完成后渲染 1024x1024 缩略图并回传宿主保存
 *  - 帧率治理：无交互且仅待机时 GPU 渲染 2:1 抽帧（约 30fps，参数更新仍 60Hz），
 *    交互/非待机动作期间恢复逐帧渲染（省电且帧距恒定无 setTimeout 抖动）
 *  - 待机无缝循环：idle 淡入缩短为 400ms + 剩余 400ms 时预排队下一条交叉淡化
 *  - 陪伴模式：每 N 毫秒随机触发一个非待机动作并通知宿主配语音
 *
 * 与宿主通信：
 *  - JS → Kotlin：window.AndroidBridge.postMessage(JSON)
 *    {t:'ready'} {t:'loaded'} {t:'error',message} {t:'motionStart',group}
 *    {t:'motionFinish'} {t:'thumb',data} {t:'log',message}
 *    {t:'tap',group}（点击模型或命中互动点） {t:'companion',group}（陪伴模式定时触发）
 *  - Kotlin → JS：window.__viewer.playMotion / playExpression / resetView / setPaused /
 *    setCompanion / setGyro（陀螺仪开关与灵敏度） / setGyroTilt（倾斜信号流） /
 *    setHitHints（互动点提示开关）
 *
 * 陀螺仪注视/视差：宿主监听旋转矢量传感器，把"屏幕系重力倾斜"归一化信号
 * （sx, sy ∈ [-1,1]，右倾/后仰为正）经 setGyroTilt 持续下发；渲染端指数平滑后
 * 驱动 model.focus 视线与轻微同向位移（贴纸随重力下垂隐喻）。指针交互期间
 * 陀螺仪让位（指针持有视线 1.5s），倾斜变化期间短时满帧渲染，静止即回落抽帧。
 */
(function () {
    'use strict';

    var bridge = window.AndroidBridge || null;
    function post(msg) {
        try {
            if (bridge) bridge.postMessage(JSON.stringify(msg));
        } catch (e) { /* 桥不可用时静默 */ }
    }
    function postError(message) { post({ t: 'error', message: String(message) }); }
    function postLog(message) { post({ t: 'log', message: String(message) }); }

    window.addEventListener('error', function (e) {
        postError(e.message || '脚本错误');
    });
    window.addEventListener('unhandledrejection', function (e) {
        var reason = e.reason;
        postError((reason && (reason.message || reason)) || '未处理的异步错误');
    });

    var params = new URLSearchParams(location.search);
    var modelId = params.get('model') || '';
    var BASE = 'https://live2d.local/models/' + encodeURIComponent(modelId) + '/';

    // 调试通道：宿主在 debug 包里带 ?debug=1，渲染端把加载各阶段回传 logcat
    // （正常包不带，零额外开销；排障时 `adb logcat -s Live2dViewer` 即可看到）
    var DEBUG = params.get('debug') === '1';
    function dbg(message) {
        if (DEBUG) postLog(message);
    }

    var app = null;
    var model = null;

    // ---------- 待机循环无缝化（必须在任何模型构造之前生效） ----------
    // 库默认 idleMotionFadingDuration=2000：待机动作的淡入/淡出被烙成 2s（AL 模型
    // motion3.json 均不声明 Fade 时间，走该默认值）。上一条待机结束→参数冻结一帧→
    // 新待机以 2s 缓慢淡入接管，前 ~0.5s 权重趋零 → 观感即"卡一下再慢慢苏醒"。
    // 缩短为 400ms：结束姿态迅速交棒；同时给预排队交叉淡化提供合理淡出时长。
    // 注意淡入时长在动作"创建时"烙进缓存，此覆盖必须先于 Live2DModel.from 执行。
    try {
        if (window.PIXI && PIXI.live2d && PIXI.live2d.config) {
            PIXI.live2d.config.idleMotionFadingDuration = 400;
        }
        // PartOpacity 曲线（部件显隐/换嘴型/换手臂等开关）默认被运行时忽略，
        // 碧蓝动作里大量用 0/1 部件不透明度切换姿态，必须打开该开关才对得上游戏画面
        if (window.PIXI && PIXI.live2d && PIXI.live2d.CubismConfig) {
            PIXI.live2d.CubismConfig.setOpacityFromMotion = true;
        }
    } catch (e) { /* config 不可达则退回库默认 */ }

    var fitScale = 1;
    var userScale = 1, userX = 0, userY = 0;
    var MIN_SCALE = 0.25, MAX_SCALE = 8;
    var transformAnim = null;   // 统一的变换动画（复位/旋转重适配共用）
    var appliedW = 0, appliedH = 0; // 已应用的画布尺寸（修正旋转竞态用）
    var thumbSent = false;

    /** 非待机组首帧预载条数（资源包直读模型单组可能上百条，全量解析会卡首帧） */
    var PRELOAD_PER_GROUP = 6;

    /** 点击模型时的候选动作组（碧蓝航线触摸/主界面系动作，按优先级排列） */
    var TOUCH_GROUPS = ['touch_body', 'main_1', 'main_2', 'main_3', 'main', 'touch_head', 'touch_special'];

    // 手势指针表（模块级：陪伴调度器需要感知"用户正在交互"以顺延触发）
    var pointers = new Map();

    // ---------- 帧率治理 v2（渲染抽帧） ----------
    // 不用 PIXI ticker.maxFPS 限帧：其实现是 rAF + setTimeout 补时，WebView 的
    // setTimeout 有 4~15ms 调度漂移 → 30fps 限帧帧距忽长忽短，动作衔接处呈
    // 周期性顿挫。改为：ticker 全速 rAF（参数更新/视线跟随 60Hz 均匀采样），
    // GPU 渲染按 2:1 抽帧（渲染是功耗大头，省一半），帧距恒定 33.3ms 零抖动。
    var BOOST_MS = 2500;            // 最近一次交互后的满帧渲染保持时长
    var boostUntil = 0;             // 满帧渲染保持到的时刻（交互 2500ms / 陀螺仪倾斜 600ms）
    var lastMotionStartAt = 0;      // 动作开始/结束时间戳（判"非待机动作在播"）
    var lastMotionFinishAt = 0;
    var renderEvery2Frames = false; // true = 空闲态，渲染抽帧
    var frameParity = 0;

    /** 交互后保持满帧渲染；ms 缺省 = 完整 BOOST_MS，陀螺仪等持续信号源用短时长 */
    function boostFrames(ms) {
        boostUntil = performance.now() + (ms || BOOST_MS);
    }

    function currentMotionGroup() {
        try {
            return model.internalModel.motionManager.state.currentGroup || null;
        } catch (e) { return null; }
    }

    /**
     * 待机组名解析。
     *
     * pixi-live2d-display 的 Cubism4MotionManager 把待机组名**硬编码**为 `groups = {idle: 'Idle'}`，
     * 而模型 model3.json 里的组名通常是 `idle`（碧蓝的资源包直读产物也是小写）。
     * 运行时在动作队列清空后会用 `startRandomMotion('Idle', IDLE)` 自动接待机 —— 名字对不上
     * 时是静默 no-op，待机就此定格。这里按「运行时声明名 → 定义表里大小写不敏感匹配」解析，
     * 返回实际存在的组名列表（首个优先）。
     */
    function idleGroupNames() {
        var out = [];
        try {
            var mg = model.internalModel.motionManager;
            var defs = mg.definitions || {};
            // 先按模型定义表找真实的待机组（大小写不敏感，碧蓝模型通常是小写 idle）；
            // 不能把运行时硬编码的默认名 "Idle" 排在前面，否则 load 时接线的仍是
            // 不存在的 "Idle" → 待机永远起不来（动作播完定格）。
            Object.keys(defs).forEach(function (g) {
                if (g.toLowerCase() === 'idle' && out.indexOf(g) < 0) out.push(g);
            });
            if (mg.groups && mg.groups.idle && out.indexOf(mg.groups.idle) < 0) {
                out.push(mg.groups.idle);
            }
        } catch (e) { /* 忽略，退回默认名 */ }
        if (!out.length) out.push('idle');
        return out;
    }

    /** 判定某个动作组是否属于待机组（大小写不敏感） */
    function isIdleGroup(group) {
        if (!group) return false;
        return String(group).toLowerCase() === 'idle';
    }

    function applyFpsGovernor() {
        if (!app) return;
        var g = currentMotionGroup();
        // 动作已结束（finish 晚于 start）且没有新动作接续 → 不算"在播"，
        // 覆盖无 idle 组的模型：播完一个动作后不应永远保持满帧渲染
        var running = lastMotionStartAt > lastMotionFinishAt;
        var active = (performance.now() < boostUntil) ||
            (running && g && !isIdleGroup(g));
        renderEvery2Frames = !active;
    }

    // ---------- 陪伴模式调度 ----------
    // 计时挂在 ticker 上（deltaMS 累计）：宿主暂停 ticker（退后台）即自动暂停，
    // 恢复后从剩余时长继续；间隔变更由宿主重推 setCompanion 即时生效。
    var companion = { on: false, intervalMs: 180000, acc: 0, lastGroup: null };

    /** 模型实际拥有的动作组（≥1 条动作） */
    function availableGroups() {
        try {
            var defs = model.internalModel.motionManager.definitions;
            return Object.keys(defs).filter(function (g) { return defs[g] && defs[g].length; });
        } catch (e) { return []; }
    }

    /** 陪伴触发候选：全部非待机组（拖拽反应只由手势触发，不参与随机）；连发避免与上次同组 */
    function pickCompanionGroup() {
        var groups = availableGroups().filter(function (g) {
            return g !== 'idle' && g !== 'touch_drag';
        });
        if (!groups.length) return null;
        if (groups.length > 1 && companion.lastGroup) {
            var filtered = groups.filter(function (g) { return g !== companion.lastGroup; });
            if (filtered.length) groups = filtered;
        }
        return groups[Math.floor(Math.random() * groups.length)];
    }

    function triggerCompanionMotion() {
        var g = pickCompanionGroup();
        if (!g) return;
        companion.lastGroup = g;
        var count = 1;
        try { count = model.internalModel.motionManager.definitions[g].length || 1; } catch (e) { /* 保守取 0 号 */ }
        var idx = count > 1 ? Math.floor(Math.random() * count) : 0;
        post({ t: 'companion', group: g });
        playMotion(g, idx);
    }

    function companionTick() {
        if (!companion.on || !model) return;
        companion.acc += app.ticker.deltaMS;
        if (companion.acc < companion.intervalMs) return;
        // 用户正在拖动/捏合：本次顺延到抬手后触发，避免打断手势
        if (pointers.size > 0) { companion.acc = companion.intervalMs; return; }
        companion.acc = 0;
        triggerCompanionMotion();
        kickIdleIfNeeded(false);
    }

    // ---------- 陀螺仪注视/视差 ----------
    // 宿主以 ~16Hz 下发"屏幕系重力倾斜"归一化信号（右倾/后仰为正），
    // 此处指数平滑（τ=120ms）后每帧驱动 model.focus 视线与轻微同向位移。
    // 模型隐喻：贴在屏幕玻璃上的存在随重力轻微下垂——位移与视线同向。
    var gyro = {
        enabled: false,
        gain: 1,
        tx: 0, ty: 0,           // 宿主最新目标（-1..1）
        sx: 0, sy: 0,           // 平滑后的当前值（驱动视线/位移）
        ox: 0, oy: 0            // 当前视差位移（px，随 sx/sy 派生）
    };
    var GYRO_SMOOTH_TAU_MS = 120;   // 指数平滑时间常数：响应跟手且无抖动
    var GYRO_BOOST_MS = 600;        // 倾斜变化期间的满帧保持（静止后迅速回落抽帧省电）
    var GYRO_POINTER_OWNER_MS = 1500; // 指针移动后接管视线的时长
    var lastPointerFocusAt = -1e9;  // 最近一次指针视线跟随时间戳

    /** 宿主下发开关与灵敏度（percent 40..220，缺省 100） */
    function setGyro(enabled, gainPercent) {
        gyro.enabled = !!enabled;
        var percent = typeof gainPercent === 'number' ? gainPercent : 100;
        gyro.gain = clamp(percent / 100, 0.4, 2.2);
        // 关闭即目标归零：平滑回中，不突跳
        if (!gyro.enabled) {
            gyro.tx = 0;
            gyro.ty = 0;
        }
    }

    /** 宿主倾斜信号流（-1..1）；未启用时忽略 */
    function setGyroTilt(x, y) {
        if (!gyro.enabled || typeof x !== 'number' || typeof y !== 'number') return;
        gyro.tx = clamp(x, -1, 1);
        gyro.ty = clamp(y, -1, 1);
    }

    /** 每帧驱动：平滑 → 视线（指针优先）→ 视差位移 → 变化期间短时满帧 */
    function gyroTick(deltaMS) {
        if (!model) return;
        var now = performance.now();
        // 指数平滑（帧率归一）
        var k = 1 - Math.exp(-deltaMS / GYRO_SMOOTH_TAU_MS);
        gyro.sx += (gyro.tx - gyro.sx) * k;
        gyro.sy += (gyro.ty - gyro.sy) * k;
        var moving = Math.abs(gyro.tx - gyro.sx) + Math.abs(gyro.ty - gyro.sy) > 0.01;
        if (moving) boostFrames(GYRO_BOOST_MS);

        // 视线：指针交互期间让位（避免陀螺仪与指针互相拉扯）
        var pointerOwns = pointers.size > 0 || (now - lastPointerFocusAt < GYRO_POINTER_OWNER_MS);
        if (gyro.enabled && !pointerOwns) {
            // 焦点绕画面上部（脸部区域）随倾斜偏移，纵向幅度略小
            try {
                model.focus(
                    window.innerWidth / 2 + gyro.sx * window.innerWidth * 0.42,
                    window.innerHeight * 0.42 + gyro.sy * window.innerHeight * 0.38
                );
            } catch (err) { /* focus 不可用时仅视差降级 */ }
        }

        // 视差位移：满偏 ≈ 画面短边 1.2%（纵向再收 40%，只做"轻微位移"）
        var amp = 0.012 * Math.min(window.innerWidth, window.innerHeight);
        gyro.ox = gyro.sx * amp;
        gyro.oy = gyro.sy * amp * 0.6;
        // 变换动画（复位/旋转重适配）期间不直接写 position（动画目标已含视差），
        // 否则会与 animateTransformTo 的逐帧插值互相覆盖
        if (!transformAnim) {
            applyTransform();
        }
    }

    // ---------- 陪伴模式待机接管 ----------
    // 运行时在动作队列清空时会自动请求待机（startRandomMotion(groups.idle, IDLE)），
    // 但 groups.idle 名字与模型定义不匹配时是 no-op → 动作播完模型定格。
    // 陪伴模式下显式兜底：宽限 250ms 后按"运行时配置组 → idle → 首个组"接续待机。
    var lastIdleKickAt = 0;

    /** 随机播一条待机动作；找不到可用待机组返回 false */
    function startIdleMotion() {
        if (!model) return false;
        try {
            var mg = model.internalModel.motionManager;
            var candidates = idleGroupNames().concat(availableGroups());
            for (var i = 0; i < candidates.length; i++) {
                if (groupMotionCount(candidates[i]) > 0) {
                    // priority 1 = IDLE：不抢占更高优先级动作，仅填充空闲
                    Promise.resolve(mg.startRandomMotion(candidates[i], 1))
                        .catch(function () { /* 待机失败静默 */ });
                    return true;
                }
            }
        } catch (e) {
            postLog('待机接续失败: ' + ((e && e.message) || e));
        }
        return false;
    }

    /**
     * 待机循环守护：队列空闲时保证待机在播（无缝衔接）。
     * 运行时在每个 update 帧同步重启待机（同帧无间隙）；仅在运行时接不上
     * （groups.idle 组名不匹配等）时兜底介入。判定顺序：
     *   动作结束宽限 250ms（让运行时先接）→ 队列必须空闲 →
     *   运行时未预订待机（reserved* 已置位 = 待机文件加载中，绝不双发）。
     */
    function kickIdleIfNeeded(force) {
        if (!companion.on || !model) return;
        var now = performance.now();
        if (!force && now - lastIdleKickAt < 1000) return;
        if (now - lastMotionFinishAt < 250) return;
        try {
            var mg = model.internalModel.motionManager;
            if (!mg.isFinished()) return;
            var st = mg.state;
            if (st) {
                if (st.currentGroup !== undefined) return;
                if (st.reservedGroup !== undefined || st.reservedIdleGroup !== undefined) return;
            }
        } catch (e) { return; }
        lastIdleKickAt = now;
        startIdleMotion();
    }

    // ---------- 待机随机切换（每圈换一条待机动作，贴近游戏表现） ----------
    // 待机动作被置为循环态后 getDuration() 恒为 -1，旧实现据此判断剩余时间永远不会触发，
    // 结果同一条待机无限原地循环。改为在当前待机播到剩余 <400ms 时提前启动同组下一条
    // （startRandomMotion 天然排除当前条目）：
    //  - 必须用 FORCE(3)：首次切换后新待机优先级就是 2，NORMAL(2) 的 2<=2 门控会拒绝后续切换；
    //    只有 idle 组会走到这里，且 FORCE 仍会被用户新触发的同优先级动作抢占；
    //  - 旧条目被立即停下、新条目从当前冻结姿态 400ms 淡入接管（无结束空档帧）；
    //  - 多条待机轮换随机，不会反复播同一条；
    //  - 单动作待机组无可切条目，退回循环态原地续播。
    var idlePrequeued = false;

    function prequeueNextIdle() {
        if (!model || idlePrequeued || lastMotionStartAt === 0) return;
        var mg, group, index, motion;
        try {
            mg = model.internalModel.motionManager;
            group = mg.state.currentGroup;
            index = mg.state.currentIndex;
            if (group === undefined || index === undefined) return;
            motion = mg.motionGroups[group] && mg.motionGroups[group][index];
        } catch (e) { return; }
        if (!motion) return;
        // 仅对"正在播的确实是待机组"预排队（非待机动作交给结束后的接续逻辑）
        var idleNames = idleGroupNames();
        if (idleNames.indexOf(group) < 0) return;
        var duration = -1;
        // 待机动作已置循环态：getDuration() 对循环动作恒返回 -1，
        // 必须取 getLoopDuration()（原始单圈时长）才能正确判断剩余时间
        try {
            duration = motion.getLoopDuration ? motion.getLoopDuration() : motion.getDuration();
        } catch (e) { return; }
        if (!(duration > 0)) return;
        var remaining = duration - (performance.now() - lastMotionStartAt) / 1000;
        // 极短待机（<0.4s）按比例提前切换，避免剩余时间一开始就落入门限导致逐帧抖动切换
        var lead = Math.min(0.4, duration * 0.35);
        if (!(remaining > 0) || remaining > lead) return;
        if (groupMotionCount(group) < 2) return; // 单条待机：无可切，原地循环兜底
        idlePrequeued = true;
        dbg('idle prequeue: ' + group + ' (remaining=' + remaining.toFixed(2) + 's)');
        try {
            Promise.resolve(mg.startRandomMotion(group, 3)).then(function (started) {
                if (!started) idlePrequeued = false;
            }).catch(function () { idlePrequeued = false; });
        } catch (e) {
            idlePrequeued = false;
        }
    }

    function clamp(v, lo, hi) { return v < lo ? lo : (v > hi ? hi : v); }

    function applyTransform() {
        if (!model) return;
        model.scale.set(fitScale * userScale);
        // 陀螺仪视差位移叠加在用户平移之上（贴纸随重力轻微下垂）
        model.position.set(
            window.innerWidth / 2 + userX + gyro.ox,
            window.innerHeight * 0.52 + userY + gyro.oy
        );
    }

    function computeFit() {
        if (!model) return;
        var W = window.innerWidth, H = window.innerHeight;
        // ⚠️ 必须用 internalModel 的原始尺寸：model.width 是含当前 scale 的
        // 实时宽度，用它重算适配会在每次 resize 时复利放大（旋转比例失真根因）
        var mw = (model.internalModel && model.internalModel.width) || model.width;
        var mh = (model.internalModel && model.internalModel.height) || model.height;
        fitScale = Math.min((W * 0.92) / mw, (H * 0.86) / mh);
        fitScale = Math.min(fitScale, 4); // 防止贴图极小的模型被放大过头
    }

    // ---------- 黑屏自愈守卫（正片叠底覆盖层） ----------
    // 部分皮肤的 moc3 里带一层 Cubism 4.2+ 的**正片叠底**（Multiplicative，constantFlags
    // bit1）整场景覆盖网格。这类网格本身完全合法：4 顶点、覆盖整个美术区、UV 只取图集里
    // 一条几十像素宽的窄带（美术作者常拿一像素高的渐变条拉满一个四边形）。问题出在数据
    // 不自洽时：窄带落在图集的不透明纯黑区，乘算公式 dst*src + dst*(1-srcAlpha) 会把整帧
    // 乘成不透明黑 —— 表现就是「打开皮肤黑屏」，且日志里没有任何错误。
    //   wuqi_3（吾妻·心向何方的指导课）#859 ArtMesh766 就是这一类：几何 384.7x439.7 模型
    //   单位（画布才 28.6x16.9），UV u[0.9562,0.9852] v[0.3082,0.3100] ≈ 60x4 texel 的窄带，
    //   乘算后整屏 (0,0,0,255)。
    // 这类图层没法从数据上和正常图层区分（面积、UV、混合模式都合法），只能用**渲染结果**
    // 判定：先渲染一帧，若几乎全暗且几乎没有亮部，就逐个跳过「乘算 + 大覆盖」的网格，
    // 能恢复就保留。健康的模型（wuqi_2 dark=0.02、jinshi_2 dark=0.001）不会触发。
    var GUARD_DARK_RATIO = 0.9;
    var GUARD_BRIGHT_RATIO = 0.02;
    var GUARD_CANDIDATE_AREA = 0.3;

    /** 取一帧像素；scale<1 时先尝试降分辨率（不同 pixi 版本签名不同，逐个试，失败回落全尺寸） */
    function extractFrame(scale) {
        var extract = app.renderer.extract;
        var attempts = [];
        if (scale && scale < 1) {
            attempts.push(function () { return extract.pixels(app.stage, null, scale); });
            attempts.push(function () { return extract.pixels({ target: app.stage, resolution: scale }); });
        }
        attempts.push(function () { return extract.pixels(app.stage); });
        for (var i = 0; i < attempts.length; i++) {
            try {
                var px = attempts[i]();
                if (px && px.length) return px;
            } catch (e) { /* 换下一种签名 */ }
        }
        return null;
    }

    /** 采样当前画面（跳过透明像素），返回 { dark, bright } 比例 */
    function frameDarkness(scale) {
        try {
            var px = extractFrame(scale);
            if (!px || !px.length) return null;
            var step = 4 * 17;
            var dark = 0, bright = 0, sampled = 0, opaque = 0;
            for (var i = 0; i < px.length; i += step) {
                sampled++;
                if (px[i + 3] <= 8) continue;
                opaque++;
                var l = 0.299 * px[i] + 0.587 * px[i + 1] + 0.114 * px[i + 2];
                if (l < 24) dark++;
                if (l > 60) bright++;
            }
            // 全透明说明这一帧没读到模型（拿错缓冲区），当作测量失败
            if (!sampled || !opaque) return null;
            return { dark: dark / sampled, bright: bright / sampled };
        } catch (e) {
            dbg('guard measure failed: ' + e);
            return null;
        }
    }

    /** 网格包围盒面积与画布面积之比 */
    function drawableAreaRatio(core, index, ppu, canvasArea) {
        var vp = null;
        try { vp = core.getDrawableVertexPositions(index); } catch (e) { return 0; }
        if (!vp || vp.length < 4 || !canvasArea) return 0;
        var minX = Infinity, minY = Infinity, maxX = -Infinity, maxY = -Infinity;
        for (var k = 0; k < vp.length; k += 2) {
            if (vp[k] < minX) minX = vp[k];
            if (vp[k] > maxX) maxX = vp[k];
            if (vp[k + 1] < minY) minY = vp[k + 1];
            if (vp[k + 1] > maxY) maxY = vp[k + 1];
        }
        return ((maxX - minX) * ppu * (maxY - minY) * ppu) / canvasArea;
    }

    /** 按覆盖面积从大到小列出「正片叠底 + 大覆盖 + 当前可见」的网格索引 */
    function blackGuardCandidates(m) {
        var utils = window.Live2DCubismCore && window.Live2DCubismCore.Utils;
        if (!utils || !utils.hasBlendMultiplicativeBit) return [];
        var core = m.internalModel.coreModel;
        var d = core.getModel().drawables;
        var ppu = m.internalModel.pixelsPerUnit || 1;
        var canvasArea = (m.internalModel.width || 1) * (m.internalModel.height || 1);
        var out = [];
        for (var i = 0; i < d.count; i++) {
            if (!utils.hasBlendMultiplicativeBit(d.constantFlags[i])) continue;
            var area = drawableAreaRatio(core, i, ppu, canvasArea);
            if (area < GUARD_CANDIDATE_AREA) continue;
            try { if (!core.getDrawableDynamicFlagIsVisible(i)) continue; } catch (e) { continue; }
            out.push({ index: i, area: area });
        }
        out.sort(function (a, b) { return b.area - a.area; });
        return out;
    }

    /**
     * 黑屏自愈：画面完全不透明 + 全暗时，跳过破坏性的正片叠底覆盖层。
     * 只在「暗比例 > 0.9 且亮比例 < 0.02」时介入，命中后永久跳过该网格。
     */
    function applyBlackGuard(m) {
        if (!m || !m.internalModel) return;
        // 先做零开销的数据筛查：没有「正片叠底 + 大覆盖」网格的模型直接返回，
        // 连一帧都不测量 —— 健康模型因此没有任何额外开销。
        var candidates = blackGuardCandidates(m);
        if (!candidates.length) return;
        var before = frameDarkness(0.25) || frameDarkness();
        if (!before) return;
        dbg('guard before dark=' + before.dark.toFixed(3) + ' bright=' + before.bright.toFixed(3));
        if (before.dark < GUARD_DARK_RATIO || before.bright > GUARD_BRIGHT_RATIO) return;
        var core = m.internalModel.coreModel;
        var original = core.getDrawableDynamicFlagIsVisible;
        var hidden = {};
        var override = function (index) {
            return hidden[index] ? false : original.call(core, index);
        };
        for (var c = 0; c < candidates.length; c++) {
            hidden = {};
            hidden[candidates[c].index] = true;
            core.getDrawableDynamicFlagIsVisible = override;
            try { m.update(0.016); } catch (e) { /* 单帧更新失败不致命 */ }
            var after = frameDarkness(0.25) || frameDarkness();
            dbg('guard try #' + candidates[c].index + ' area=' + candidates[c].area.toFixed(1)
                + 'x -> dark=' + (after ? after.dark.toFixed(3) : 'n/a')
                + ' bright=' + (after ? after.bright.toFixed(3) : 'n/a'));
            if (after && after.dark < 0.5) {
                dbg('guard fixed by skipping drawable #' + candidates[c].index
                    + ' (multiplicative overlay)');
                return;
            }
        }
        // 逐个跳过都救不回来 → 还原，保持原状交给上游
        core.getDrawableDynamicFlagIsVisible = original;
        hidden = {};
        dbg('guard gave up');
    }

    function cancelTransformAnim() {
        if (transformAnim) {
            cancelAnimationFrame(transformAnim.raf);
            transformAnim = null;
        }
    }

    /**
     * 把模型的缩放/位置平滑过渡到目标值（easeOutCubic）。
     * 复位与旋转重适配共用，动画期间手势会取消它。
     */
    function animateTransformTo(targetScale, tx, ty, duration) {
        if (!model) return;
        cancelTransformAnim();
        var from = { s: model.scale.x, x: model.x, y: model.y };
        var t0 = performance.now();
        function step(now) {
            if (!model) return;
            var p = clamp((now - t0) / duration, 0, 1);
            var ease = 1 - Math.pow(1 - p, 3);
            model.scale.set(from.s + (targetScale - from.s) * ease);
            model.position.set(
                from.x + (tx - from.x) * ease,
                from.y + (ty - from.y) * ease
            );
            if (p < 1) {
                transformAnim.raf = requestAnimationFrame(step);
            } else {
                transformAnim = null;
            }
        }
        transformAnim = { raf: requestAnimationFrame(step) };
    }

    /** 按当前 user* 参数平滑滑向适配布局（目标含陀螺仪视差，动画结束无跳变） */
    function animateToCurrentFit(duration) {
        animateTransformTo(
            fitScale * userScale,
            window.innerWidth / 2 + userX + gyro.ox,
            window.innerHeight * 0.52 + userY + gyro.oy,
            duration
        );
    }

    /** 双击复位：回正缩放与平移，平滑过渡 */
    function animateReset() {
        if (!model) return;
        userScale = 1;
        userX = 0;
        userY = 0;
        animateToCurrentFit(280);
    }

    /**
     * 视口尺寸确定后的重布局：
     *  - 手动兜底 renderer.resize（修正 PIXI resizeTo 在旋转过程中的竞态，
     *    旋转中 resizeTo 可能拿到中间尺寸，画布比例随之失真）
     *  - 旧方向下的平移量已无意义，回正 user 变换
     *  - 以动画滑向新方向的居中适配，避免跳变
     */
    function layoutForSize(animate) {
        var W = window.innerWidth, H = window.innerHeight;
        if (W <= 0 || H <= 0 || !app) return;
        if (W !== appliedW || H !== appliedH) {
            appliedW = W;
            appliedH = H;
            app.renderer.resize(W, H);
        }
        if (!model) return;
        computeFit();
        userScale = 1;
        userX = 0;
        userY = 0;
        if (animate) {
            animateToCurrentFit(340);
        } else {
            cancelTransformAnim();
            applyTransform();
        }
    }

    /** 动作组在模型里的条数（拿不到定义表时返回 1，保持旧行为不拦截） */
    function groupMotionCount(group) {
        try {
            var defs = model.internalModel.motionManager.definitions[group];
            return defs ? defs.length : 0;
        } catch (e) { return 1; }
    }

    function playMotion(group, index) {
        if (!model) return;
        // 组不存在时静默跳过且不发 motionStart，宿主"动作"选中态才不会悬挂
        if (groupMotionCount(group) === 0) {
            postLog('动作组不存在，跳过: ' + group);
            return;
        }
        boostFrames();
        // 宿主发起的动作无需等运行时事件即可判"在播"（事件兜底失效时帧率治理仍正确）
        lastMotionStartAt = performance.now();
        post({ t: 'motionStart', group: group });
        try {
            // MotionPriority.FORCE = 3：手动指定的动作必须立即抢占待机动作
            Promise.resolve(model.motion(group, index, 3)).catch(function (e) {
                postError('动作播放失败: ' + ((e && e.message) || e));
            });
        } catch (e) {
            postError('动作播放失败: ' + ((e && e.message) || e));
        }
    }

    function playExpression(index) {
        if (!model) return;
        boostFrames();
        try {
            model.expression(index);
        } catch (e) {
            postError('表情切换失败: ' + ((e && e.message) || e));
        }
    }

    // ---------- 手势 ----------

    // 单击/双击消歧：单击动作延迟触发，双击窗口内第二指落下则取消。
    // 窗口(300ms)必须小于延迟(320ms)，否则单击已发射、双击复位仍会撞上触摸动作。
    var TAP_DOUBLE_MS = 300, TAP_SINGLE_DELAY = 320;
    var singleTapTimer = 0;

    // 触摸上报节流：拖拽等连续手势没有新的按下，1.5s 心跳上报避免宿主 10s 计时误收界面
    var lastTouchPostAt = 0;
    function maybePostTouch(force) {
        var now = performance.now();
        if (force || now - lastTouchPostAt > 1500) {
            lastTouchPostAt = now;
            post({ t: 'touch' });
        }
    }

    function cancelPendingTap() {
        if (singleTapTimer) {
            clearTimeout(singleTapTimer);
            singleTapTimer = 0;
        }
    }

    /** 组内动作随机序号：多条时避免连续两次抽到同一条（贴合游戏内随机动作观感） */
    var lastMotionIndexByGroup = {};
    function pickMotionIndex(group) {
        var count = groupMotionCount(group);
        if (count <= 1) return 0;
        var prev = lastMotionIndexByGroup[group];
        var candidates = [];
        for (var i = 0; i < count; i++) {
            if (i !== prev) candidates.push(i);
        }
        var idx = candidates.length ? candidates[Math.floor(Math.random() * candidates.length)] : 0;
        lastMotionIndexByGroup[group] = idx;
        return idx;
    }

    /**
     * 点击互动：优先普通触摸组（touch_body），没有时从主界面/其他触摸组里随机；
     * 组内多条动作随机取序号（不再永远播 0 号）。
     */
    function fireTapInteraction() {
        var all = availableGroups();
        var group = null;
        if (all.indexOf('touch_body') >= 0) {
            group = 'touch_body';
        } else {
            var pool = TOUCH_GROUPS.filter(function (g) {
                return g !== 'touch_body' && all.indexOf(g) >= 0;
            });
            if (!pool.length) {
                pool = all.filter(function (g) { return g !== 'idle' && g !== 'touch_drag'; });
            }
            if (!pool.length) return;
            group = pool[Math.floor(Math.random() * pool.length)];
        }
        post({ t: 'tap', group: group });
        playMotion(group, pickMotionIndex(group));
    }

    // ---------- 部位互动点提示 ----------
    // 互动区来自皮肤自身的触摸区网格：model3.json 的 HitAreas（getHitAreaDefs），
    // 旧产物/手动模型没有 HitAreas 时退回 moc3 内置的 TouchHead/TouchBody/TouchSpecial
    // drawable（与游戏内判定同一套网格），不按动作组名、模型包围盒或固定比例伪造。
    // 提示层是 pointer-events:none 的 DOM 浮层；点按判定用部位网格的实时屏幕包围盒，
    // 重叠区域按 特殊 > 头部 > 身体 的优先级裁决，点其他区域保持原有随机互动。
    var hitHints = { enabled: true, points: [], radius: 28 };
    var HIT_LABELS = { touch_head: '摸头', touch_body: '身体', touch_special: '特殊' };
    var HIT_GROUP_PRIORITY = { touch_special: 3, touch_head: 2, touch_body: 1 };
    var KNOWN_HIT_AREA_RE = /^(?:Touch|HitArea)(?:Head|Body|Special|Chest|Bust|Face)\d*$/i;

    function hitAreaGroup(def, avail) {
        var key = String((def && (def.name || def.id)) || '').toLowerCase();
        if (/head|face|头/.test(key) && avail.indexOf('touch_head') >= 0) return 'touch_head';
        if (/special|特殊/.test(key) && avail.indexOf('touch_special') >= 0) return 'touch_special';
        if (/body|chest|bust|身体/.test(key) && avail.indexOf('touch_body') >= 0) return 'touch_body';
        return null;
    }

    /** 标签优先用皮肤 HitArea 自带名称；纯默认名（HitArea/HitArea2）显示通用“互动” */
    function hitAreaLabel(def, group) {
        if (HIT_LABELS[group]) return HIT_LABELS[group];
        var raw = String((def && (def.name || def.id)) || '').trim();
        if (!raw || /^hit[_-]?area\d*$/i.test(raw) || /^hit[_-]?\d+$/i.test(raw)) return '互动';
        return raw.length > 10 ? raw.slice(0, 10) : raw;
    }

    function modelPointToGlobal(mx, my) {
        var local = model.internalModel.localTransform.apply({ x: mx, y: my }, { x: 0, y: 0 });
        return model.transform.worldTransform.apply(local, { x: 0, y: 0 });
    }

    /** 取皮肤的触摸区定义：优先 model3 HitAreas，缺省时识别 moc3 内置 Touch* drawable */
    function collectHitAreaDefs() {
        var defs = [];
        try {
            var internal = model.internalModel;
            if (internal && typeof internal.getHitAreaDefs === 'function') {
                defs = internal.getHitAreaDefs() || [];
            }
        } catch (e) { defs = []; }
        defs = defs.filter(function (d) { return d && d.index >= 0; });
        if (defs.length) return defs;
        try {
            var internal2 = model.internalModel;
            var ids = internal2 && internal2.getDrawableIDs ? internal2.getDrawableIDs() : [];
            var seen = {};
            for (var i = 0; i < ids.length; i++) {
                var id = String(ids[i] || '');
                if (!KNOWN_HIT_AREA_RE.test(id) || seen[id]) continue;
                seen[id] = true;
                defs.push({ id: id, name: id, index: i });
            }
        } catch (e) { /* 识别失败按无互动区处理 */ }
        return defs;
    }

    /** 触摸区网格当前帧的屏幕包围盒（模型缩放平移到屏幕后的矩形 + 面积） */
    function hitAreaScreenRect(index) {
        var b = null;
        try { b = model.internalModel.getDrawableBounds(index); } catch (e) { b = null; }
        if (!b || !(b.width > 0) || !(b.height > 0)) return null;
        var p1 = modelPointToGlobal(b.x, b.y);
        var p2 = modelPointToGlobal(b.x + b.width, b.y + b.height);
        if (!p1 || !p2) return null;
        var minX = Math.min(p1.x, p2.x), maxX = Math.max(p1.x, p2.x);
        var minY = Math.min(p1.y, p2.y), maxY = Math.max(p1.y, p2.y);
        return { minX: minX, maxX: maxX, minY: minY, maxY: maxY, area: (maxX - minX) * (maxY - minY) };
    }

    function buildHitPoints() {
        var layer = document.getElementById('hitLayer');
        hitHints.points = [];
        if (!layer || !model) return;
        layer.innerHTML = '';

        var avail = availableGroups();
        var points = [];
        var defs = collectHitAreaDefs();

        // 位置每帧按部位 drawable 实时包围盒中心重算（跟随动作/呼吸移动），
        // 这里只校验初始帧有效并建 DOM 节点。
        for (var i = 0; i < defs.length; i++) {
            var idx = defs[i].index;
            var rect = null;
            try { rect = model.internalModel.getDrawableBounds(idx); } catch (e) { rect = null; }
            if (!rect || !(rect.width > 0) || !(rect.height > 0)) continue;
            var areaGroup = hitAreaGroup(defs[i], avail);
            points.push({
                group: areaGroup,
                label: hitAreaLabel(defs[i], areaGroup),
                index: idx
            });
        }

        points.forEach(function (point) {
            var el = document.createElement('div');
            el.className = 'hit-point';
            var core = document.createElement('span');
            core.className = 'hit-core';
            var label = document.createElement('span');
            label.className = 'hit-label';
            label.textContent = point.label;
            el.appendChild(core);
            el.appendChild(label);
            layer.appendChild(el);
            point.node = el;
            point.x = -999;
            point.y = -999;
        });
        hitHints.points = points;
        layer.style.display = (hitHints.enabled && points.length > 0) ? '' : 'none';
        // 告知宿主：只有当前皮肤真的带触摸区时才显示「互动点」开关
        post({ t: 'hitHints', available: points.length > 0 });
        updateHitHints(true);
    }

    function updateHitHints(force) {
        if (!model || !hitHints.enabled || !hitHints.points.length) return;
        for (var i = 0; i < hitHints.points.length; i++) {
            var point = hitHints.points[i];
            var g = null;
            try {
                var b = model.internalModel.getDrawableBounds(point.index);
                if (b && (b.width > 0) && (b.height > 0)) {
                    g = modelPointToGlobal(b.x + b.width / 2, b.y + b.height / 2);
                }
            } catch (e) {
                g = null;
            }
            if (!g) {
                if (point.node) point.node.style.opacity = '0';
                continue;
            }
            var x = g.x;
            var y = g.y;
            if (!force && point.node && Math.abs(point.x - x) < 0.4 && Math.abs(point.y - y) < 0.4) {
                continue;
            }
            point.x = x;
            point.y = y;
            if (point.node) {
                point.node.style.transform =
                    'translate3d(' + x.toFixed(1) + 'px,' + y.toFixed(1) + 'px,0)';
                var inView = x > -36 && x < window.innerWidth + 36 &&
                    y > -36 && y < window.innerHeight + 36;
                point.node.style.opacity = inView ? '0.95' : '0';
            }
        }
    }

    /**
     * 点按命中测试（与「互动点」显示开关解耦：关掉提示点只隐藏浮标，
     * 点头部仍触发摸头——游戏内同样没有提示点）。
     */
    function hitAt(clientX, clientY) {
        if (!model || !hitHints.points.length) return null;
        var best = null;
        var bestPriority = -1;
        var bestArea = Number.POSITIVE_INFINITY;
        for (var i = 0; i < hitHints.points.length; i++) {
            var point = hitHints.points[i];
            var rect = hitAreaScreenRect(point.index);
            if (!rect) continue;
            if (clientX < rect.minX || clientX > rect.maxX ||
                clientY < rect.minY || clientY > rect.maxY) continue;
            var priority = HIT_GROUP_PRIORITY[point.group] != null
                ? HIT_GROUP_PRIORITY[point.group] : 0;
            if (priority > bestPriority || (priority === bestPriority && rect.area < bestArea)) {
                best = point;
                bestPriority = priority;
                bestArea = rect.area;
            }
        }
        if (best) return best;
        // 兜底：包围盒退化/过小时按中心点 28px 半径判定
        var bestDist = hitHints.radius * hitHints.radius;
        for (var j = 0; j < hitHints.points.length; j++) {
            var pt = hitHints.points[j];
            var r2 = hitAreaScreenRect(pt.index);
            if (!r2) continue;
            var cx = (r2.minX + r2.maxX) / 2;
            var cy = (r2.minY + r2.maxY) / 2;
            var dx = cx - clientX;
            var dy = cy - clientY;
            var dist = dx * dx + dy * dy;
            if (dist <= bestDist) {
                bestDist = dist;
                best = pt;
            }
        }
        return best;
    }

    function triggerHitPoint(point) {
        if (!point) return;
        var group = point.group;
        if (!group || groupMotionCount(group) <= 0) {
            fireTapInteraction();
            return;
        }
        post({ t: 'tap', group: group });
        playMotion(group, pickMotionIndex(group));
    }

    function setHitHints(enabled) {
        hitHints.enabled = !!enabled;
        var layer = document.getElementById('hitLayer');
        if (layer) layer.style.display = hitHints.enabled ? '' : 'none';
        if (hitHints.enabled) updateHitHints(true);
    }

    function bindGestures(canvas) {
        var pinchDist = 0;
        var drag = null;        // {x, y, moved, time, onModel}
        var lastTapAt = 0;
        var lastDragMotionAt = 0; // 拖拽反应动作（touch_drag）节流：两次之间至少间隔 1.4s

        canvas.addEventListener('pointerdown', function (e) {
            try { canvas.setPointerCapture(e.pointerId); } catch (err) { /* 忽略 */ }
            cancelPendingTap(); // 新手势开始，上一拍的单击判定作废
            boostFrames();
            // 通知宿主"用户触摸了画布"：陪伴沉浸模式下用于恢复界面显示
            maybePostTouch(true);
            pointers.set(e.pointerId, { x: e.clientX, y: e.clientY });
            if (pointers.size === 1) {
                // 从角色部位上起手拖动才算「拖拽互动」（空白处拖动只是平移视角）
                drag = {
                    x: e.clientX, y: e.clientY, moved: false,
                    time: performance.now(), onModel: !!hitAt(e.clientX, e.clientY)
                };
            } else if (pointers.size === 2) {
                var pts = Array.from(pointers.values());
                pinchDist = Math.hypot(pts[0].x - pts[1].x, pts[0].y - pts[1].y);
                drag = null; // 进入捏合即取消拖动
            }
        });

        canvas.addEventListener('pointermove', function (e) {
            // 视线跟随：无论是否按住，指针移动都会吸引模型视线；
            // 同时记录接管时间戳，1.5s 内陀螺仪注视让位（避免两者互相拉扯）
            boostFrames();
            lastPointerFocusAt = performance.now();
            maybePostTouch(false); // 长按拖拽期间心跳上报，维持宿主界面显示
            if (model) {
                try { model.focus(e.clientX, e.clientY); } catch (err) { /* 忽略 */ }
            }
            if (!pointers.has(e.pointerId)) return;
            var prev = pointers.get(e.pointerId);
            var dx = e.clientX - prev.x, dy = e.clientY - prev.y;
            pointers.set(e.pointerId, { x: e.clientX, y: e.clientY });

            if (pointers.size === 1 && drag) {
                if (!drag.moved && Math.hypot(e.clientX - drag.x, e.clientY - drag.y) > 8) {
                    drag.moved = true;
                }
                if (drag.moved) {
                    // 拖拽角色部位时触发 touch_drag 反应动作（每手势一次，1.4s 冷却；不配语音）
                    if (drag.onModel && performance.now() - lastDragMotionAt > 1400 &&
                        groupMotionCount('touch_drag') > 0) {
                        lastDragMotionAt = performance.now();
                        playMotion('touch_drag', pickMotionIndex('touch_drag'));
                    }
                    userX += dx;
                    userY += dy;
                    cancelTransformAnim();
                    applyTransform();
                }
            } else if (pointers.size === 2 && pinchDist > 0) {
                var pts = Array.from(pointers.values());
                var dist = Math.hypot(pts[0].x - pts[1].x, pts[0].y - pts[1].y);
                if (dist > 0 && pinchDist > 0) {
                    userScale = clamp(userScale * (dist / pinchDist), MIN_SCALE, MAX_SCALE);
                    cancelTransformAnim();
                    applyTransform();
                }
                pinchDist = dist;
            }
        });

        function onUp(e) {
            if (!pointers.has(e.pointerId)) return;
            var upX = e.clientX, upY = e.clientY;
            pointers.delete(e.pointerId);
            if (pointers.size < 2) pinchDist = 0;
            if (drag && pointers.size === 0) {
                var now = performance.now();
                if (!drag.moved && now - drag.time < 600) {
                    if (now - lastTapAt < TAP_DOUBLE_MS) {
                        // 双击：复位视角（并取消已在等待的单击动作）
                        lastTapAt = 0;
                        cancelPendingTap();
                        animateReset();
                    } else {
                        var marker = hitAt(upX, upY);
                        if (marker) {
                            // 命中提示点：立即播放对应动作组，无需等待单击/双击消歧延迟
                            lastTapAt = now;
                            cancelPendingTap();
                            triggerHitPoint(marker);
                        } else {
                            lastTapAt = now;
                            // 单击：延迟触发随机触摸动作，等待双击窗口关闭
                            cancelPendingTap();
                            singleTapTimer = setTimeout(function () {
                                singleTapTimer = 0;
                                fireTapInteraction();
                            }, TAP_SINGLE_DELAY);
                        }
                    }
                }
                drag = null;
            }
        }
        canvas.addEventListener('pointerup', onUp);
        canvas.addEventListener('pointercancel', onUp);
    }

    // ---------- 缩略图 ----------

    /**
     * 渲染 1024x1024 缩略图并回传。
     * 通过独立 RenderTexture 渲染整个舞台，尺寸与屏幕无关，结果稳定。
     */
    function captureThumb() {
        if (!model || !app || thumbSent) return;
        try {
            var SIZE = 1024, PAD = 48;
            var b = model.getLocalBounds();
            var bw = Math.max(b.width, 1), bh = Math.max(b.height, 1);
            var scale = Math.min((SIZE - PAD * 2) / bw, (SIZE - PAD * 2) / bh);

            var saved = { x: model.x, y: model.y, sx: model.scale.x, sy: model.scale.y, ax: model.anchor.x, ay: model.anchor.y, a: model.alpha };
            model.alpha = 1;
            model.anchor.set(0, 0);
            model.scale.set(scale);
            model.position.set(
                SIZE / 2 - (b.x + bw / 2) * scale,
                SIZE / 2 - (b.y + bh / 2) * scale
            );

            var rt = PIXI.RenderTexture.create({ width: SIZE, height: SIZE, resolution: 1 });
            app.renderer.render(app.stage, { renderTexture: rt, clear: true });
            var canvas = app.renderer.plugins.extract.canvas(rt);
            var data = canvas.toDataURL('image/jpeg', 0.82);
            rt.destroy(true);

            model.anchor.set(saved.ax, saved.ay);
            model.scale.set(saved.sx, saved.sy);
            model.position.set(saved.x, saved.y);
            model.alpha = saved.a;

            thumbSent = true;
            post({ t: 'thumb', data: data });
        } catch (e) {
            postLog('缩略图生成失败: ' + ((e && e.message) || e));
        }
    }

    // ---------- 参数别名 + 口型同步 ----------
    // 碧蓝老皮肤部分参数沿用大写旧命名（PARAM_EYE_L_OPEN / PARAM_MOUTH_OPEN_Y /
    // PARAM_ANGLE_Z / PARAM_BREATH ...）：运行时自带的注视、呼吸、眨眼逻辑只认
    // ParamXxx 标准名，这里在加载后按归一化名重绑到模型实际参数 id，并补建缺失的
    // 眨眼驱动器；同时解析口型参数 id 供互动语音口型同步使用。
    var lipSyncParamId = null;
    var lipSync = { speaking: false, value: 0, t: 0, seed: 0, lastAt: 0 };

    function normParamId(id) {
        return String(id || '').toLowerCase().replace(/[^a-z0-9]/g, '');
    }

    function setupParamAliases(m) {
        try {
            var im = m.internalModel;
            var core = im && im.coreModel;
            var coreModel = core && core.getModel ? core.getModel() : null;
            var params = coreModel && coreModel.parameters ? coreModel.parameters.ids : null;
            if (!params) return;
            var index = {};
            var normalized = {};
            for (var i = 0; i < params.length; i++) {
                var id = String(params[i]);
                index[id] = true;
                var key = normParamId(id);
                if (!(key in normalized) || (/^Param/.test(id) && !/^Param/.test(normalized[key]))) {
                    normalized[key] = id;
                }
            }
            function findParam(candidates) {
                for (var a = 0; a < candidates.length; a++) {
                    if (index[candidates[a]]) return candidates[a];
                }
                for (var b = 0; b < candidates.length; b++) {
                    var hit = normalized[normParamId(candidates[b])];
                    if (hit) return hit;
                }
                return null;
            }
            function alias(prop, candidates) {
                var found = findParam(candidates);
                if (found) im[prop] = found;
            }
            alias('idParamAngleX', ['ParamAngleX']);
            alias('idParamAngleY', ['ParamAngleY']);
            alias('idParamAngleZ', ['ParamAngleZ']);
            alias('idParamEyeBallX', ['ParamEyeBallX']);
            alias('idParamEyeBallY', ['ParamEyeBallY']);
            alias('idParamBodyAngleX', ['ParamBodyAngleX']);
            alias('idParamBreath', ['ParamBreath']);
            // 呼吸默认参数表也写死了标准名，逐个重绑到模型实际参数 id
            try {
                var bps = im.breath && im.breath.getParameters ? im.breath.getParameters() : [];
                for (var bi = 0; bi < bps.length; bi++) {
                    var mapped = findParam([bps[bi].parameterId]);
                    if (mapped) bps[bi].parameterId = mapped;
                }
            } catch (e2) { /* 忽略 */ }
            // 眨眼：模型没声明 EyeBlink 组但存在旧命名开眼参数时，补建驱动器
            var eyeL = findParam(['ParamEyeLOpen']);
            var eyeR = findParam(['ParamEyeROpen']);
            if (eyeL && eyeR) {
                try {
                    var mg = im.motionManager;
                    if (mg && mg.eyeBlinkIds && !mg.eyeBlinkIds.length) mg.eyeBlinkIds = [eyeL, eyeR];
                    if (!im.eyeBlink && PIXI.live2d.CubismEyeBlink) {
                        var blink = PIXI.live2d.CubismEyeBlink.create({
                            getEyeBlinkParameters: function () { return [eyeL, eyeR]; }
                        });
                        if (blink) im.eyeBlink = blink;
                    }
                } catch (e3) { /* 忽略 */ }
            }
            // 口型参数：优先模型 Groups.LipSync，其次标准名/旧命名兜底
            var mouth = null;
            try {
                var g = im.settings && im.settings.getLipSyncParameters
                    ? im.settings.getLipSyncParameters() : null;
                if (g && g.length) mouth = g[0];
            } catch (e4) { /* 忽略 */ }
            if (!mouth) mouth = findParam(['ParamMouthOpenY', 'ParamMouthOpen']);
            lipSyncParamId = mouth || null;
            if (mouth) {
                try {
                    var mg2 = im.motionManager;
                    if (mg2 && mg2.lipSyncIds && !mg2.lipSyncIds.length) mg2.lipSyncIds = [mouth];
                } catch (e5) { /* 忽略 */ }
            }
            dbg('params alias: gaze=' + [im.idParamAngleX, im.idParamAngleY, im.idParamAngleZ].join(',')
                + ' blink=' + eyeL + ',' + eyeR + ' lip=' + lipSyncParamId);
        } catch (e) { dbg('param alias failed: ' + e); }
    }

    /** 宿主下发「互动语音正在播放」：驱动嘴型张合（音节包络 + 指数平滑，停播后自然闭合） */
    function setSpeaking(on) {
        var next = !!on;
        if (next && !lipSync.speaking) {
            lipSync.t = 0;
            lipSync.seed = Math.random() * 10;
        }
        lipSync.speaking = next;
    }

    /** 在 coreModel.update() 之前写入口型参数（此时 motion/表情/眨眼都已算完） */
    function applyLipSync() {
        if (!model || !lipSyncParamId) return;
        var now = performance.now();
        var dt = lipSync.lastAt > 0 ? (now - lipSync.lastAt) / 1000 : 0.016;
        lipSync.lastAt = now;
        if (dt < 0) dt = 0;
        if (dt > 0.1) dt = 0.1;
        // 未发声且嘴已闭合：不再写参数，避免压掉动作/表情自带的嘴型曲线
        if (!lipSync.speaking && lipSync.value <= 0.01) return;
        var target = 0;
        if (lipSync.speaking) {
            lipSync.t += dt;
            var t = lipSync.t;
            var a = Math.abs(Math.sin(t * 5.2 + lipSync.seed));
            var b = Math.abs(Math.sin(t * 3.07 + lipSync.seed * 1.7 + 0.7));
            var slow = 0.6 + 0.4 * Math.sin(t * 1.6 + lipSync.seed * 0.9);
            target = Math.min(1, (0.22 + 0.62 * (a * 0.62 + b * 0.38)) * slow);
        }
        var tau = lipSync.speaking ? 0.03 : 0.07;
        var k = 1 - Math.exp(-dt / tau);
        lipSync.value += (target - lipSync.value) * k;
        if (lipSync.value < 0.005 && !lipSync.speaking) lipSync.value = 0;
        try {
            model.internalModel.coreModel.setParameterValueById(lipSyncParamId, lipSync.value, 1);
        } catch (e) { /* 参数不可写时静默 */ }
    }

    // ---------- 启动 ----------

    function setupApp() {
        var canvas = document.getElementById('stage');
        app = new PIXI.Application({
            view: canvas,
            resizeTo: window,
            backgroundAlpha: 0,
            antialias: true,
            // 独占性能模式对单模型查看无必要，低功耗偏好让系统优先省电 GPU
            powerPreference: 'low-power',
            resolution: Math.min(window.devicePixelRatio || 1, 2),
            autoDensity: true
        });
        appliedW = window.innerWidth;
        appliedH = window.innerHeight;
        bindGestures(canvas);
        // 摘掉 Application 自带的整帧渲染，改为治理器控制的抽帧渲染
        //（LOW 优先级 = 在动作/参数更新监听之后执行，抽帧不影响参数采样）
        app.ticker.remove(app.render, app);
        app.ticker.add(
            function () {
                if (!renderEvery2Frames || (frameParity ^= 1) === 0) {
                    app.render();
                    updateHitHints(false);
                }
            },
            undefined,
            PIXI.UPDATE_PRIORITY.LOW
        );
        // 每帧驱动：帧率治理 + 陪伴调度 + 陀螺仪注视 + 待机守护/预排队（ticker 停止时全部自动冻结）
        app.ticker.add(function () {
            applyFpsGovernor();
            companionTick();
            gyroTick(app.ticker.deltaMS);
            kickIdleIfNeeded(false);
            prequeueNextIdle();
        });
        document.addEventListener('visibilitychange', function () {
            if (!app) return;
            if (document.hidden) {
                app.ticker.stop();
            } else {
                app.ticker.start();
            }
        });
        // 视口尺寸变化（旋转横竖屏等）：等尺寸稳定后再重布局，
        // Android WebView 旋转过程中 innerWidth/innerHeight 会分多帧变化，
        // 直接用单次 resize 回调会拿到中间尺寸导致画布比例错误。
        function onViewportChanged() {
            var lastW = window.innerWidth, lastH = window.innerHeight;
            var stableFrames = 0;
            function check() {
                var W = window.innerWidth, H = window.innerHeight;
                if (W === lastW && H === lastH) {
                    stableFrames++;
                    if (stableFrames >= 3) {
                        layoutForSize(true);
                        return;
                    }
                } else {
                    lastW = W;
                    lastH = H;
                    stableFrames = 0;
                }
                requestAnimationFrame(check);
            }
            requestAnimationFrame(check);
        }
        window.addEventListener('resize', onViewportChanged);
        window.addEventListener('orientationchange', onViewportChanged);
        if (window.visualViewport) {
            window.visualViewport.addEventListener('resize', onViewportChanged);
        }
        if (window.screen && screen.orientation && screen.orientation.addEventListener) {
            screen.orientation.addEventListener('change', onViewportChanged);
        }
    }


    /**
     * 只读探针：确认贴图是否真的上传并绑定到了渲染器。
     * 未绑定的采样在 WebGL 里恒返回 (0,0,0,1)，正好是「整块不透明黑」的成因，
     * 所以这里只读不写，用来区分「没绑上」和「绑上了但采样黑」。
     */


    /**
     * 临时实验（仅 ?debug=1）：把模型贴图换成高对比棋盘格。
     * 用来区分「UV / 采样链路坏了」和「采样到图集里的黑色区域」——
     * 换图后若出现棋盘则采样正常，画面全黑则问题在着色/底色链路。
     */


    /**
     * 临时实验（仅 ?debug=1）：每帧渲染完把帧缓冲与视口复位到 PIXI 的主画布。
     * 怀疑蒙版通道绘制把 WebGL 状态留在了 256x256 的 mask FBO 上，
     * 导致后续批次都画进了蒙版缓冲区（画面上看到的就是通道色）。
     */


    /**
     * 只读探针：看裁剪（蒙版）缓冲区的实际状态。
     * 若 mask FBO 不完整或尺寸非法，SetupMask 的绘制会直接落到画布上，
     * 用户看到的就是整块「通道色」（黑/红/绿/蓝）而不是角色。
     */


    /**
     * 临时实验（仅 ?debug=1）：跳过「几乎铺满画布」的网格，验证黑屏是否由这类
     * 全屏片（场景背景/蒙版残留件）造成。
     */

    function loadModel() {
        if (!window.Live2DCubismCore) {
            postError('Cubism Core 加载失败');
            return;
        }
        if (!window.PIXI || !PIXI.live2d) {
            postError('Live2D 运行时加载失败');
            return;
        }
        var manifestUrl = BASE + '__l2d_manifest__.json';
        try {
            dbg('core=' + (window.Live2DCubismCore.Version
                ? window.Live2DCubismCore.Version.csmGetVersion() : 'n/a')
                + ' pixi=' + PIXI.VERSION + ' manifest=' + manifestUrl);
        } catch (e) { /* 版本号拿不到不影响加载 */ }
        fetch(manifestUrl)
            .then(function (res) {
                if (!res.ok) throw new Error('读取模型清单失败 HTTP ' + res.status);
                return res.json();
            })
            .then(function (manifest) {
                if (!manifest || !manifest.model3) throw new Error('模型清单缺少 model3 字段');
                var rel = String(manifest.model3).split('/').map(encodeURIComponent).join('/');
                dbg('model3=' + rel + ' files=' + (manifest.files ? manifest.files.length : 'n/a'));
                dbg('from start');
                // autoInteract=false：视线跟随/点击互动统一由下方自定义手势处理，
                // 避免 PIXI 交互系统在每次指针移动时重复 focus 与额外命中计算
                return PIXI.live2d.Live2DModel.from(BASE + rel, {
                    autoInteract: false,
                    autoUpdate: true
                });
            })
            .then(function (m) {
                dbg('from resolved');
                model = m;
                try {
                    var im0 = m.internalModel;
                    dbg('model ' + im0.width + 'x' + im0.height
                        + ' screen=' + window.innerWidth + 'x' + window.innerHeight
                        + ' textures=' + ((im0.textures && im0.textures.length) || 0)
                        + ' scale=' + m.scale.x + ' pos=' + m.x + ',' + m.y);
                    var dbgIds = typeof im0.getDrawableIDs === 'function' ? im0.getDrawableIDs() : [];
                    dbg('hitAreas=' + JSON.stringify((im0.settings && im0.settings.hitAreas) || [])
                        + ' drawables=' + dbgIds.slice(0, 8).join(','));
                } catch (e) { dbg('probe failed: ' + e); }
                // 锚点居中：position 直接表示模型中心的屏幕位置
                m.anchor.set(0.5, 0.5);
                app.stage.addChild(m);
                // 参数别名（旧命名眨眼/口型/注视/呼吸）+ 口型同步挂钩
                setupParamAliases(m);
                try {
                    m.internalModel.on('beforeModelUpdate', applyLipSync);
                } catch (err) { /* 事件不可用则仅无口型同步 */ }
                computeFit();
                applyTransform();
                dbg('fitted scale=' + m.scale.x + ' pos=' + m.x + ',' + m.y
                    + ' fit=' + fitScale + ' ticker=' + app.ticker.started
                    + ' renderer=' + app.renderer.width + 'x' + app.renderer.height);

                // 黑屏自愈：跳过会把整帧乘成黑色的正片叠底覆盖层（wuqi_3 等）
                applyBlackGuard(m);
                buildHitPoints();

                // ---------- 待机循环接线（关键） ----------
                // 运行时（pixi-live2d-display 0.4.0）把待机组名**硬编码**为 `{idle:'Idle'}`：
                // 动作队列清空后会 `startRandomMotion('Idle', IDLE)` 自动接待机，名字对不上
                // 就是静默 no-op → 待机播完永久定格。这里把运行时的待机组名接到模型实际
                // 拥有的待机组（通常是 `idle`），自动重启才真正生效。
                var idleNames = idleGroupNames();
                try {
                    var mgInit = m.internalModel.motionManager;
                    if (mgInit.groups && idleNames.length) mgInit.groups.idle = idleNames[0];
                } catch (err) { /* 接线失败退回兜底逻辑 */ }
                // 待机动作原地循环：运行时 `CubismMotion.parse` 只把 JSON 的 Loop 写进
                // `_motionData.loop`，而 doUpdateParameters 判断的是 `_isLoop` 成员
                //（setIsLoop 从未被调用）→ 所有动作都被当成一次性播完。待机组必须显式
                // setIsLoop(true)：时间到 duration 时运行时会把 startTime 重置为当前时刻，
                // 动作原地续播，队列永不清空 → 没有"播完→空档→重新淡入"的卡顿。
                var applyIdleLoop = function (group, index) {
                    if (!isIdleGroup(group)) return;
                    try {
                        var arr = mgInit.motionGroups[group];
                        var motion = arr && arr[index];
                        if (motion && motion.setIsLoop && !motion.isLoop()) motion.setIsLoop(true);
                    } catch (err) { /* 单条失败不影响渲染 */ }
                };
                // motionLoaded 事件在 loadMotion 完成时触发 → 待机组每条加载完立刻标记循环
                try {
                    mgInit.on('motionLoaded', function (g, i, motion) {
                        if (!isIdleGroup(g) || !motion || !motion.setIsLoop) return;
                        try { if (!motion.isLoop()) motion.setIsLoop(true); } catch (err) { /* 忽略 */ }
                    });
                } catch (err) { /* 事件不可用则靠预载阶段补标 */ }

                // 动作结束通知宿主（非待机动作播完 → 宿主复位控制条选中态）；
                // start/finish 时间戳同时供帧率治理判断"非待机动作是否在播"
                try {
                    var mg = m.internalModel.motionManager;
                    var markStart = function () {
                        lastMotionStartAt = performance.now();
                        idlePrequeued = false; // 新动作已接棒，待机预排队周期复位
                    };
                    var markFinish = function () {
                        lastMotionFinishAt = performance.now();
                        // 陪伴模式：动作结束后短暂宽限即检查待机是否接上
                        //（运行时同帧自动接；接不上（组名不匹配）时 280ms 兜底，肉眼无定格）
                        setTimeout(function () { kickIdleIfNeeded(true); }, 280);
                    };
                    mg.on('motionFinish', function () {
                        markFinish();
                        post({ t: 'motionFinish' });
                    });
                    // motionStart 事件由 MotionState 发出，MotionManager 是否转发依版本而异 → 两处都挂
                    mg.on('motionStart', function (group, index) {
                        markStart();
                        dbg('motionStart ' + group + '[' + index + ']');
                    });
                    if (mg.state && mg.state.on) mg.state.on('motionStart', markStart);
                } catch (err) { /* 事件不可用不影响渲染（帧率治理退化为仅交互升频） */ }

                // 入场淡入
                m.alpha = 0;
                var t0 = performance.now();
                (function fade() {
                    if (!model) return;
                    var p = clamp((performance.now() - t0) / 400, 0, 1);
                    model.alpha = p;
                    if (p < 1) requestAnimationFrame(fade);
                })();

                post({ t: 'loaded' });
                // 预载动作（本地虚拟域、几 KB~几十 KB 级）：运行时默认只预载待机组，
                // 陪伴兜底选中的其他组首播会有一帧加载间隙——预载后全程无缝。
                // 资源包直读产物一个模型可能有 100+ 条动作（chaijun_6 = 113 条），
                // 一次性全解析会占几十 MB 并把首帧卡住，因此分两档：
                //  1) 待机组全量 + 其余组前 6 条 —— 点击互动与待机衔接立刻可用；
                //  2) 入场动画结束后分批（每批 8 条）后台补齐，用户无感。
                try {
                    var mgPreload = m.internalModel.motionManager;
                    var defs = mgPreload.definitions;
                    var pendingPreload = [];
                    Object.keys(defs).forEach(function (g) {
                        if (!defs[g] || !defs[g].length) return;
                        for (var i = 0; i < defs[g].length; i++) {
                            if (isIdleGroup(g) || i < PRELOAD_PER_GROUP) {
                                try {
                                    // 待机组：加载完成后立刻标记为循环，避免首轮播完定格
                                    Promise.resolve(mgPreload.loadMotion(g, i)).then(function () {
                                        applyIdleLoop(g, i);
                                    }).catch(function () { /* 忽略 */ });
                                } catch (err) { /* 单条失败不影响 */ }
                            } else {
                                pendingPreload.push([g, i]);
                            }
                        }
                    });
                    if (pendingPreload.length) {
                        var cursor = 0;
                        var step = function () {
                            if (!model || cursor >= pendingPreload.length) return;
                            var slice = pendingPreload.slice(cursor, cursor + 8);
                            cursor += 8;
                            for (var k = 0; k < slice.length; k++) {
                                (function (g, i) {
                                    try {
                                        Promise.resolve(mgPreload.loadMotion(g, i)).then(function () {
                                            applyIdleLoop(g, i);
                                        }).catch(function () { /* 忽略 */ });
                                    } catch (err) { /* 忽略 */ }
                                })(slice[k][0], slice[k][1]);
                            }
                            setTimeout(step, 120);
                        };
                        setTimeout(step, 2500);
                    }
                } catch (err) { /* 预载不可用不影响渲染 */ }
                // 等待待机动作把模型摆出姿势后再截缩略图
                setTimeout(captureThumb, 1400);
                setTimeout(function () {
                    var hint = document.getElementById('hint');
                    if (hint) hint.classList.add('hide');
                }, 5000);
            })
            .catch(function (e) {
                dbg('load failed: ' + ((e && (e.stack || e.message)) || e));
                postError((e && e.message) || '模型加载失败');
            });
    }


    // 宿主遥控入口
    window.__viewer = {
        playMotion: playMotion,
        playExpression: playExpression,
        resetView: function () { animateReset(); },
        setPaused: function (paused) {
            if (!app) return;
            if (paused) { app.ticker.stop(); } else { app.ticker.start(); }
        },
        /** 陪伴模式开关与触发间隔（毫秒）；间隔变更即时生效（重新计帧） */
        setCompanion: function (enabled, intervalMs) {
            companion.on = !!enabled;
            companion.intervalMs = Math.max(5000, intervalMs | 0);
            companion.acc = 0;
            // 开启即接管待机：静态定格的模型立刻进入待机循环
            if (companion.on) {
                lastIdleKickAt = 0;
                kickIdleIfNeeded(true);
            }
        },
        /** 陀螺仪注视/视差：开关 + 灵敏度（百分比 40..220，缺省 100） */
        setGyro: setGyro,
        /** 陀螺仪倾斜信号流（-1..1，右倾/后仰为正；宿主 ~16Hz 持续下发） */
        setGyroTilt: setGyroTilt,
        /** 互动点提示开关（关闭后仅隐藏浮标，部位点按判定仍按皮肤触摸区生效） */
        setHitHints: setHitHints,
        /** 口型同步开关（宿主在互动语音实际播放期间置 true） */
        setSpeaking: setSpeaking
    };

    post({ t: 'ready' });
    try {
        setupApp();
        loadModel();
    } catch (e) {
        postError('初始化失败: ' + ((e && e.message) || e));
    }
})();
