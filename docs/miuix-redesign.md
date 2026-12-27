# blyy Miuix 主题升级与 UI/UX 优化交付记录

> 更新：2026-12-26。设备：`adb connect 127.0.0.1:5559` 后的 `127.0.0.1:5559`（`ro.build.version.sdk=35`，API 35；未使用另一台设备）。所有 adb 命令都用 `-s 127.0.0.1:5559`，安装始终 `install -r`，未卸载/未清除应用数据。
>
> **口径**：只有实际编译、安装、截图或运行过的内容才标“已验证”。“部分完成/未验证”的项目明确列在第 8、9 节，不拿静态检查代替运行结论。旧版 `docs/miuix/design-spec.md` / `inventory.md` 是 0.9.0 历史资料；本轮以 rc06 源码、`docs/miuix/release-notes-0.9.1-rc06.md`、`docs/miuix/audit-rc06.md` 和最终源码为准。

## 1. 结论摘要

- **版本**：Maven Central `maven-metadata.xml` 与 GitHub Releases 均显示最新为 **0.9.5-rc06**（2026-12-10 发布；`latest=0.9.5-rc06`、`release=0.9.5-rc06`），**0.9.5 正式版尚未发布**。因此按要求固定最新 RC，而不是正式版。
- 所有直接使用的 Miuix 模块统一是 **`0.9.5-rc06`**：`miuix-ui`、`miuix-preference`、`miuix-glass`、`miuix-material`、`miuix-icons-symbol`、`miuix-blur`（第六项本轮改为显式声明，因为 AppRoot 直接 import `blur.*`）。`version.ref = "miuix"` 是唯一版本源，没有动态版本。
- **升级适配已作为独立提交保存**：`108e317 build(miuix): 升级 Miuix 0.9.5-rc06 与工具链（Kotlin 2.5.0 / AGP 9.5.3 / Gradle 9.9.3 / JDK 21 / compileSdk 37.2）`。本轮所有 UI 优化在其后，未把版本升级和视觉改造混成一个提交。
- **本轮已实现**：官方 `miuix-glass` 的 `GlassNavigationBar` 悬浮底栏；`layerBackdrop` 录制页面内容、底栏放在录制层外；真实可滚动的“功能中心”由底部 sheet 提升为一级页面；设置页重排与危险操作确认；“档案切换按钮”提升为独立页面；全链路 `MiuixIcons.Symbol` 语义映射；搜索提交/筛选计数无障碍/诊断副作用修复；**共享 ShipCard、Gallery 筛选、Voice/播放器/稍后播放、ShipGallery/StudentGallery/Overlays 的 M3 控件已迁到适配层或状态化 Miuix 组件**；StableOutlinedTextField 非 mask 字段改为 TextFieldState，修复中间输入跳光标；Voice 页补挂 SnackbarHost，播放错误不再被吞；API<33/`backdrop=null` 降级分支在 API 35 模拟器用 debug 开关实际跑过。
- **验证范围**：最终 APK 构建成功、安装成功；截图矩阵覆盖 **40 条路由**（包含学生/星原/avatar/crop 与 FileProvider `image_cropper` fixture；浅/深 × 默认/1.3× 共 160 张），另有核心页面与状态截图；底栏拖动录屏并抽帧检查；API 35 的玻璃与降级分支均截图。真实在线成功态、全量交互状态与老主题完整像素回归仍未完成，见第 8、9 节。

## 2. 版本确定与逐版变更阅读

### 2.1 目标版本

| 取证渠道 | 结果 |
|---|---|
| Maven Central `top.yukonga.miuix.kmp:miuix-ui` [maven-metadata.xml](https://repo1.maven.org/maven2/top/yukonga/miuix/kmp/miuix-ui/maven-metadata.xml) | `<latest>0.9.5-rc06</latest>`、`<release>0.9.5-rc06</release>`；版本序列到 rc06 为止 |
| GitHub [Releases](https://github.com/compose-miuix-ui/miuix/releases) API（前 8 条） | 最新 `v0.9.5-rc06`，`published_at=2026-12-10`，`prerelease=false`（项目仍将 RC 作为预发布语义，不当作正式版） |
| 本地上游源码 | `.work_tmp/miuix-src`，tag `v0.9.5-rc06` / commit `5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e`；5 个代表文件 Git blob SHA-1 与 GitHub tag tree 一致（见版本审计文档） |

### 2.2 从 0.9.1 到 rc06 对本项目有影响的变更

完整逐版 15 个版本、证据链接与源码行号见 [`docs/miuix/release-notes-0.9.1-rc06.md`](miuix/release-notes-0.9.1-rc06.md)。本轮实现实际用到的影响项：

- **0.9.1**：`miuix-shapes` 删除；`miuix-blur` 的 `textureBlur` 半径由 px 改成 dp（本项目未写自定义 blur 半径，无迁移）；`miuix-navigation3-ui` 后续演化成新运行时，不是 drop-in。
- **0.9.2 / 0.9.3**：`miuix-blur` 的 minSdk 抬到 33（必须 `tools:overrideLibrary` + 运行时判断）；Snackbar 重做、TabRow 未选中描边/指示器吸附、按压改弹簧反馈——即使旧调用能编译，视觉也会变。本项目继续用 Miuix 组件自身的 rc06 版本；未继续维护 0.9.0 的旧 `MiuixIcons`/旧 shape 写法。
- **0.9.4-rc01 / 0.9.4**：`miuix-nav` 取代旧 navigation3-ui（新 `NavKey`/`NavDisplay`/`rememberNavBackStack`，不是替换 artifact 即可）；`miuix-nav` 要求 JVM 21（本项目已设）。
- **0.9.5-beta01**：新增 `miuix-glass`/`miuix-material`；`miuix-shader` 等移到 `material`，`miuix-glass-icons` 只是过渡模块；`MaxBlurRadius` 降为 100。
- **0.9.5-rc03**：`miuix-icons-symbol` 取代过渡图标模块，**`miuix-icons` 删除**；必须换 `MiuixIcons.Symbol.*`。
- **0.9.5-rc04**：Kotlin 2.5.0 / CMP 1.13.0 门槛定稿；按压/悬停/聚焦反馈强度分化。
- **0.9.5-rc05**：Monet 动态色重写、surfaceContainerHigh/玻璃配色重排；即使不改代码，`MiuixTheme.colorScheme` 的颜色也会变，这是“能编译但外观改变”的一项，需重拍浅/深色对照。
- **0.9.5-rc06**：统一 fixed/floating 导航栏底边距；`rememberLayerBackdrop` 移除 `onDraw`；修复 backdrop 采样到自身内容——直接影响玻璃底栏：必须把页面录制层与底栏分成兄弟节点，底栏不能放进 `.layerBackdrop`。

## 3. 升级与适配清单

| 项 | 升级前（0.9.0 基线） | 当前（已验证） |
|---|---|---|
| Miuix | 0.9.0，`miuix-ui/preference/icons` | **0.9.5-rc06**，六个显式模块同版本（见上） |
| Kotlin | 2.3.x / 旧 toolchain | **2.5.0**（`libs.versions.toml`；app `jvmToolchain(21)`） |
| AGP / Gradle | 旧版（基线报告 9.1.x / 9.8） | **AGP 9.5.3 / Gradle 9.9.3** |
| compileSdk | 36→37 基线 | **37.2**（`release(37)` + `minorApiLevel=2`）；targetSdk 仍 **35**，**minSdk 仍 24，未提高** |
| JDK | 旧 | 生成/消费字节码均 **21**（本机 PATH 的 java 17 由 Gradle toolchain 覆盖） |
| miuix-blur | 传递依赖、未显式声明 | **显式 `miuix-blur:0.9.5-rc06`** |
| Manifest | 旧无 override 会合并失败 | `uses-sdk tools:overrideLibrary="top.yukonga.miuix.kmp.blur"`；`enableOnBackInvokedCallback="true"` |
| 图标 | `miuix-icons`（旧四档） | `miuix-icons-symbol`，`MiuixIcons.Symbol` + `toImageVector()` |
| 模糊 | 旧 blur API | `miuix-glass` `GlassNavigationBar` + `miuix-blur` `rememberLayerBackdrop/layerBackdrop` |
| 模块改名 | navigation3-ui / shader 等 | 项目导航本来就用 AndroidX Navigation，无旧 navigation3-ui import；本项目未直接 import shader，glass/material 已按 rc06 用 |

依赖升级带来、不能只靠“编译通过”忽略的差异：Snackbar/TabRow 的视觉参数、Monet 分色、文本/按钮/Checkbox 形状与按压反馈；本轮没有看到崩溃，但 **未做全状态视觉/功能等价比对**，详见第 9 节。升级后首个基础构建验证已在本轮之前提交并保留，当前最终 APK 再次编译成功；最终日志见 `.work_tmp/round2_build2.log` / `docs/miuix/redesign/final/build.log`（BUILD SUCCESSFUL，增量；代码进一步重构后 `:app:compileDebugKotlin` 也多次独立成功；全量构建 `redesign_build3.log` 8m20s 成功）。

## 4. Miuix 主题结构与导航改造

### 4.1 一级页面结构

改造前：底栏为 `NavigationBar`（默认 Miuix 普通底栏），只有“后宅/船坞”两个真实路由 + 一个 `selected=false` 的“菜单”伪 Nav 项打开可滚动的 `MiuixMenuSheet` 底部面板；采样层不存在，底栏占 Scaffold bottomBar。

改造后（**仅 Miuix 分支**）：

```text
MiuixScaffold (contentWindowInsets=0，只作 overlay host)
└─ Box(fillMaxSize)
   ├─ Box(layerBackdrop(backdrop).background(surface))        ← 内容层/采样源
   │   └─ shellBody(): NavHost + 共享页面业务
   ├─ LocalMiuixBottomClearance（仅显示底栏的页面）
   └─ MiuixRootNavigationBar = GlassNavigationBar               ← 兄弟节点，不进入采样层
       ├─ 后宅 (home)   ── GlassNavigationItem[0]
       ├─ 船坞 (gallery) ── GlassNavigationItem[1]（label 随档案类型变化）
       └─ 菜单 (miuix_menu) ── GlassNavigationItem[2]（真实一级路由）
```

- 三个入口**都是真实路由**，`selectedIndex` 由当前路由算出；`navigateTopLevel` 统一 `popUpTo(start) + launchSingleTop + restoreState`，菜单不再是“选中永远 false 的按钮”。
- 新文件 `ui/screens/MiuixMenuScreen.kt`：`BlyyScreenScaffold + LazyColumn + SmallTitle + Card + BasicComponent`，保留原 `drawerMenuItems()` 数据（娱乐/挑战/工具/系统四组全部 15 项），新增底部留白消费 `LocalMiuixBottomClearance`。旧 `MiuixMenuSheet` 函数保留在 `MiuixComponents.kt` 中供旧实现/审计参考，但 AppRoot 在 Miuix 下不再调用它；旧两套主题的 `ModernDrawerSheet` 原样保留。
- 新文件 `ui/screens/MiuixArchiveSwitcherScreen.kt`：原 3 个自定义 `Surface+Row+Switch` 的 `MiuixArchiveSwitcherSheet` 独立成路由 `miuix_archive_switcher`，改用官方 `SwitchPreference`、复用同一 `SettingsViewModel` 的 `visibleArchiveTabs/setArchiveTabVisible/showAllArchiveTabs`；设置页入口改为导航回调。旧两套主题原来的 `ArchiveSwitcherSettingsDialog` 分支不动。
- 页面统一同一个 `NavHost`/`NavController`，Manifest 已开启 `enableOnBackInvokedCallback`，返回/预测性返回由 AndroidX Navigation 统一处理；未再引入第二套导航 owner。**没有采用 miuix-nav 的理由**：当前 40 条 AndroidX 路由同时承载 Hilt scoped ViewModel、40 组参数、旧两套主题共享过渡和外部 `pendingNavRoute` 桥；`miuix-nav` 是另一套 `NavKey/NavBackStack` 单栈运行时，无法 drop-in，整树替换会影响另外两套主题并带来大面积回归。优先级放在底栏采样层/真实页面结构，导航 owner 暂保留 AndroidX；此项为取舍，不是声称 miuix-nav 不需要迁移成本。

### 4.2 玻璃底栏细节

- 使用官方 **`top.yukonga.miuix.kmp.glass.GlassNavigationBar`** 与 `GlassNavigationItem`，不手写 shader/折射。默认材质 `GlassNavigationBarDefaults.material()`、边框、阴影、指示器颜色均随 Miuix 浅/深/主题色。
- **采样层正确**：`val backdrop = rememberLayerBackdrop()`；内容 `Box(Modifier.fillMaxSize().layerBackdrop(backdrop).background(MiuixTheme.colorScheme.surface)) { shellBody() }`；`GlassNavigationBar` 是同一个 Box 的下一个子节点（上层 overlay），不在录制层内。`backdrop` 只包含页面内容，不含底栏自己。
- **内容延伸**：bottom bar 不再放 Scaffold `bottomBar` 槽，不把 `innerPadding` 应用到根内容；`Home`/`Gallery`/`Menu` 绘制到胶囊后方（`Gallery` 截图可见多列舰娘卡片从胶囊后透出并被折射、模糊）。底栏最大宽度 `420dp`、两边 24dp 内距、`defaultWindowInsetsPadding=true`，在 720p 横屏上形成悬浮胶囊，不是贴底整条。
- **弹性 / 拖动 / 按压**：全部用官方 `GlassNavigationBar` 内置：选中指示器弹簧、`onSelect` 仅在抬起/键盘/无障碍激活触发，拖动只预览；按压时目标区域变暗、指示器变 pressedColor。实机从“后宅”横向拖到“菜单”700ms：录屏 `docs/miuix/redesign/glass_drag.mp4`，抽帧 `drag_frames/` 可见指示器从后宅位置移动、按压态、最终菜单选中并打开功能中心页面；未自写手势。
- **避让**：新增 `LocalMiuixBottomClearance = 54dp + max(navigationBars inset, 24dp) + 16dp`；`MiuixHomeScreen` 网格 `contentPadding.bottom` / 空错载状态、`GalleryScreen` 网格/空错载 padding、`MiuixMenuScreen` 列表 bottom padding 消费。其他二级路由 `showBottomBar=false`，该值 0。底栏在 Gallery 滚动时仍用官方 `visible=false` 做收拢/模糊退场，不用 if 从组合树移除。
- **API 33 降级**：manifest 保留 `overrideLibrary`；`AppRoot` 中 `glassBackdrop = if (SDK>=33 && !forceLegacy) backdrop else null`。API 35 模拟器将 debug-only `Settings.Global` 键 `blyy_debug_force_legacy_glass=1` 后强制走 `backdrop=null`，实机截图见 `docs/miuix/redesign/fallback/fallback_gallery_light.png`：胶囊变成不透明 `surfaceContainer` 实底、文字/图标清晰，无玻璃折射；真实 API<33 未额外启动低版本模拟器（本机只要求使用 5559，API 35），代码路径与官方 fallback 同一分支。
- 底栏覆盖页无 FAB；Home/Gallery/Menu 无 Snackbar/FAB 遮挡风险。Voice/WatermarkEditor 的 Snackbar 只在其页面出现，而这些路由已隐藏底栏；未在这两个页面实际触发保存/播放错误验证 Snackbar 显示。

## 5. 图标统一为 miuix-icons-symbol

- 新增 `ui/miuix/MiuixSymbols.kt`：在 Miuix 渲染边界提供单一 `miuixSymbolFor(ImageVector)`，读取 `ImageVector.name` 的最后一段，`when` 到 `MiuixIcons.Symbol.<Name>.toImageVector()` 并缓存；**业务层/旧两套主题继续持有原 ImageVector，旧主题不经过该换算**。
- 全量覆盖原 72 个文件、144 个语义图标基名（595 处引用）：本轮最后补齐 `Github、QueueMusic、Bedtime、VideoFile、Audiotrack、ChevronLeft、GTranslate、Translate、MoreVert、MusicOff、Pause、PlayCircleFilled、PushPin、Repeat、RepeatOne、Shuffle、SkipPrevious、StayCurrentPortrait` 等 18 个研究时未命中项，最终 `when` 147 个标签（含未使用别名）无重复；Miuix 渲染边界不再因已知旧图标走 `else -> icon`。
- Miuix 专属文件直接引用清除：`MiuixComponents/Home/GalleryTopBar/Settings/Menu` 现仅用 `MiuixIcons.Symbol`；旧 Material icon import 仅存在于业务数据/旧主题层（如 `drawerMenuItems` 的定义），被适配边界消费时不直接渲染。
- 无直接 1:1 等价的官方替代（**不手绘山寨矢量**）：`Stop→Pause`、`RepeatOne→Cycle`、`Shuffle→Merge`、`ArrowUpward/SwapVert→ArrowDown`、`Lightbulb/Bolt→Flashlight`、`CloudSync→AccountsSync`、`SwapHoriz→SwapSmallWindows`、`BrokenImage/ImageNotSupported→NoContent`、`BugReport→Report`、`Gavel/Block→Prohibit` 等。完整表、次数、入口、理由与下一轮需补矢量的优先项见 [`docs/miuix/icon-mapping.md`](miuix/icon-mapping.md)；文首“未接入 18”是研究快照，补记说明最终全部命中。
- 纯图标按钮：`MiuixTopBar` 返回=“返回”、菜单=“菜单”；筛选按钮有“筛选/筛选，已启用 N 项”语义；搜索清除有“清除”描述；玻璃底栏每项有 label/contentDescription。装饰性图标仍 `contentDescription=null`；未做 TalkBack 全量焦点走查。

### 5.1 图标二次去重（2026-12-27）

在首轮 144 个旧图标全量接入 Symbol 后，进一步逐文件检查“同页不同功能共用同一图标”：

- 修复 `GameImportTabs` 排序按钮/升序/降序全为 `ArrowDown`：`SwapVert→Sort1`、`ArrowUpward→PageUp`、`ArrowDownward` 保持 `ArrowDown`。
- 修复语音播放器 `Repeat` 与 `RepeatOne` 同为 `Cycle`：`Repeat→Cycle`、`RepeatOne→Redo`；实机连续切 4 个播放模式，确认顺序循环/单曲循环/随机/单次的图标分别为 Cycle/Redo/Merge/Play，互不重复。
- 修复功能中心 `AutoAwesome`（技能识舰娘）与 `SmartToy`（啾信）同为 `Ai`：分别 `AiScan`/`Ai`；在最终浅/深截图确认技能页图标为扫描框、与啾信机器人不同。
- 修复成绩榜 `EmojiEvents` 与普通 `Star` 同图；`EmojiEvents→Starred`，普通 `Star→BookmarkSelected`。实际试过 `CreditSelection` 实机是圆圈勾选，不像奖杯，已撤回。
- 其他语义错配：`Bolt→BatteryNew100Charging`（充电），`Lightbulb→Help`（提示），`Gavel→Privacy`，`Stop→MediaMuted`；同时拆分 `Messages/NewMessage/Email`、`Play/Start`、`Photos/TakePhoto`、`Playlist/Music2`、`Audiotrack→Audio`、`Download/CloudFill`、`CheckCircle→AuthenticityCheck`、`VerifiedUser→SecurityStatus` 等同义/误配组合。
- 映射统计（基于 `MiuixSymbols.kt` 实际 when）：147 个标签对应目标 Symbol 从 114 个提升到 **137 个**，重复组从 25 降到 **10 个**（全是 ArrowBack 变体、填充/描边、FilterAlt/FilterList 等同义词）；业务实际使用的目标重复组 9 个，**同一文件内不同语义撞图标为 0 处**。旧主题绕过该映射，图标不变。
- 记录/原因/完整调整表见 [`docs/miuix/icon-mapping.md`](miuix/icon-mapping.md) §6；实机确认：`docs/miuix/redesign/icons/menu_light_final.png`、`menu_dark_final.png`、`voice_mode_0..3.png`、`voice_modes.jpg`。

## 6. 审查问题及处理结果

完整静态审查（115 处 file:line，快照 19:10，早于本轮改动）见 [`docs/miuix/audit-rc06.md`](miuix/audit-rc06.md)。本轮可验证的处理如下：

| 编号/来源 | 问题 | 处理状态 |
|---|---|---|
| P2-03 / P1-04 | 底栏“菜单”伪目的地、非真实采样、滚动隐藏导致重排 | **已改并实测**：GlassNavigationBar + 3 真实路由 + `miuix_menu` 新页面 + backdrop 兄弟层 + visible 动画 + 页面底部 clearance |
| P1-02 | Miuix 设置页进入时诊断 refresh/Toast 双执行 | **已改**：`SettingsScreen` 拿到 uiStyle 后对 Miuix 早退，父层不再收集 diagnostics；`MiuixSettingsScreen` 独立执行一次 refresh/消息消费。未写单元测试计数，静态路径确认 |
| P1-03 | 清空诊断日志无确认 | **已改**：`ArrowPreference` 只打开 `BlyyConfirmDialog`，破坏色、取消/清空双按钮，确认才调用原 `viewModel.clearDiagnostics()`；业务结果不变。实机未触发清空以保护已有数据 |
| P2-08 | Monet 文案在低版本说谎 | **已改**：`monetSupported = SDK>=31`；标题改“Monet 动态取色”，不支持时禁用并显示官方静态配色说明。API 35 上实机开关/截图已见 |
| P2-06 | 筛选按钮只剩数字，读屏没有动作；搜索提交回调丢失 | **已改**：筛选文案保留“筛选 N”并增加 `semantics.contentDescription`；`MiuixSearchBar` 加 `ImeAction.Search/onSearch` 并接回 Gallery `onSubmitSearch`（键盘提交路径静态实现；未用真实 IME 按键做日志断言） |
| P1-09 | 旧图标/旧模块 | **已改**：图标映射全量覆盖 144 基名，Miuix 专属文件直接 Symbol；构建通过。语义替代 gap 见上 |
| P0-01 共享/媒体/图集 raw M3 | ShipCard 的 Text/Surface/Dropdown、Gallery 错误条和 FilterChip、Voice Scaffold/播放条/稍后播放、ShipGallery/StudentGallery/Overlays 的 Surface/Text/Icon/Button/Progress | **已改**：全部走 `Blyy*` 适配层或 Miuix 状态化组件；旧主题分支仍调用原 M3；Final APK 实机打开 Gallery/Filter/Voice/ShipGallery/StudentGallery 无 FATAL。剩余 Chat 的 JUUS/平台 Dialog 见下一行 |
| P1-05 | StableOutlinedTextField 在 Miuix 把 TextFieldValue 降成 String 后丢选区、只跳末尾 | **已改（非 mask 字段）**：新增 `BlyyStatefulMiuixOutlinedTextField`，由 `TextFieldState` 持有编辑/选区，仅外部值变化才 `edit replace`；密码等 `VisualTransformation != None` 字段仍走兼容值输入（未宣称全部 mask 字段光标问题修复） |
| P1-08 | 稀有度 chip 用亮色作底叠白字，最低 1.40:1 | **Miuix 已改**：GalleryFilterSheets 改用 `BlyyFilterChip`，Miuix 分支固定 primary/onPrimary 成对色 + 选中边框，不再使用调用方传入的亮底白字；旧主题继续原样传 M3 colors。实机打开筛选面板验证（默认“全部”选中态可读）；全部稀有度项未逐项截图量测 |
| P1-10 / P1-01 | 啾信仍用系统 Dialog/JUUS 固定色；Material→Miuix 颜色桥角色歧义 | **未在本轮完成**：`ChatSheets`/JUUS 视觉没重写，`Theme.kt` 桥仍被旧自定义组件消费。输入框 mask 仍待修，见 6.2 |
| P1-07 | Voice 播放错误 Snackbar 无宿主，`showSnackbar` 被吞 | **已修宿主挂载**：`BlyyScaffold` 增 `snackbarHost` 参数并传到 Miuix/M3 Scaffold；Voice 传入 `BlyySnackbarHost(hostState)`。M3 分支仍用原 M3 SnackbarHost；Miuix 分支仍是基于 M3 state 的适配器 host（非官方 `SnackbarHostState` 全量迁移），已不再吞消息（源码路径及编译/实机 Voice 页运行通过；未专门构造播放错误观察弹条显示） |
| P1-06 官方 SearchBar | 自造搜索栏 vs 官方 `SearchBar/InputField` | **部分**：官方 InputField 自身也以兼容 BasicTextField 实现；本轮修了提交语义/清除按钮描述但保留自造胶囊。未迁官方 SearchBar，避免其 `expanded=false` 自动清空 query 改变 Gallery 结果 |
| P2-07 | Toast 反馈仍散落 | **未全改**：Miuix Home/Gallery/设置仍用 Toast（业务结果与原主题一致），未建立根 Snackbar 全局服务 |
| P2-01/P2-02 | Dialog 生命周期/140dp 限高、底/IME inset 双重消费 | **仅部分**：本轮新增确认弹窗继续用已有 `BlyyConfirmDialog`（show/pending/onDismissFinished 正确）；旧 FormDialog 限高与通用 sheet 双 inset 未重写 |
| P2-04/P2-05 | 顶栏静态、无宽屏 rail、dp/颜色字面量四处重复 | **未完成**：本轮只在 Miuix 层新增 12dp gutter/48dp touch/54dp bar 等少量命名常量，尚未抽完整 metrics；宽屏仍是居中玻璃胶囊，无 rail |
| P0-01（剩余） | 活跃 Miuix 路径仍直用 raw Material3 | **大部分已改**：审计列出的 ShipCard、GalleryScreen/GalleryFilterSheets、VoiceScreen/VoicePlayerBar/VoicePlayLaterSheet、ShipGallery/StudentGallery/Overlays 不再直接渲染这些 M3 控件；仅 `ChatSheets` 的平台 Dialog 与 JUUS 固定色、以及部分仅旧主题 branch 的 M3 helper/类型仍在。不能声称全项目无 M3 类型 import，但 Miuix 主体页面控件已基本收口 |
| 硬编码颜色 | Miuix 新增层无 `Color(0x...)`，但 ShipCard 立绘暗幕/誓约粉/稀有度渐变等保留 `AppColors`/`Color.White`；`GalleryFilterSheets` 的旧主题 white-label 路径仍在非 Miuix 分支 | **部分完成**：Miuix 可见普通控件用 `MiuixTheme.colorScheme`；卡片美术层保留领域色（真实舰娘立绘上必须保对比），所以“Miuix 主题内零硬编码颜色”仍不能严格宣称。Gallery 稀有度选中文本对比已通过适配器修复 |

### 6.1 本轮新增/改动的功能安全点

- 清空诊断日志加确认，文案明确只删除崩溃记录/日志，不删除誓约、成绩、设置。
- 新 `miuix_menu`、`miuix_archive_switcher` 只被 Miuix 调用；旧两套主题仍走原 drawer / archive sheet。
- 显式新增 `miuix-blur` 版本约束，不抬高 minSdk。
- `LocalMiuixBottomClearance` 仅在 Miuix 根壳提供，旧主题默认 0dp，不改变旧布局。
- `VoiceScreen` 的错误 Snackbar host 已挂载（`BlyyScaffold` + `BlyySnackbarHost`）。
- `ImageCropperScreen` 的仅供调试的 bounds 解码加 `runCatching + Log.w`：授权失效/缓存 fixture 被清理时不再 FATAL；正常裁剪与 ViewModel 结果不变。已实测移除 fixture 后页面显示空白裁剪框、无崩溃，再以有效 fixture 重拍四模式。

### 6.2 尚未修复、仅报告的功能性 bug

1. `StudentGalleryScreen` 错误态 `onRetry = onBack`（学生/星原图集加载失败点重试返回上一页）——本轮未动业务。
2. Voice 播放错误 Snackbar 宿主已在 Miuix/旧 Scaffold 都挂载（见 P1-07）；仍使用 M3 `SnackbarHostState` + `BlyySnackbarHost` 适配器，没有迁移到官方 Miuix SnackbarHostState/队列，未构造真实播放失败验证弹条外观与时长。
3. `StableOutlinedTextField` 的 Miuix **非 mask** 分支已改用 `TextFieldState` 持有选区，原“中间插入/替换被强制跳末尾”问题已修；但带 `VisualTransformation` 的密码/mask 字段仍走兼容值输入路径，仍有光标末位风险，未作完整验证。算不上全部修复，不写全量已修。
5. `JiuxinConfigScreen` 分区详情为页内状态，系统返回直接退出整页——未改。
6. 个人成绩/SD 资源/诊断日志等危险操作原先缺少统一确认：仅本轮给 Miuix 诊断日志加确认，其余未改。

## 7. 截图、录屏与证据索引

目录：`docs/miuix/redesign/`

| 路径 | 内容 | 是否实测 |
|---|---|---|
| `before/light/*.png`, `before/dark/*.png` | Miuix 浅/深基线 **40 条路由各一份**：大多数为本轮 rc06 改造前重拍；六条 fixture 路由、`image_cropper` 用上一轮 0.9.0 有效 Fixture 最终截图；`before/light/gallery` 也取上一轮有数据状态（本轮 rc06 首拍在加载骨架期），统一对比状态 | 是（来源已在表说明） |
| `after/light/*.png`, `after/dark/*.png` | **最终 APK** **40 条路由**浅/深色截图（含用正确 quoting 后的学生/星原/avatar/crop 与 FileProvider URI `image_cropper`） | 是；详见第 8 节矩阵与日志 |
| `after/light_font13/*.png`, `after/dark_font13/*.png` | 同一最终 APK 在 `font_scale=1.3` 的浅/深色 40 路由矩阵 | 是；`redesign_after_light_font13_sheet.jpg` / `redesign_after_dark_font13_sheet.jpg` 联系表做逐张总览 |
| `final/` | 最终安装后核心页面/状态：home/gallery/settings/menu/archive_switcher 浅/深/1.3，gallery/menu 滚动到底，fallback，弹窗等 | 是 |
| `fallback/fallback_gallery_light.png` | debug-only 强制无 backdrop 的 API 35 降级分支 | 是（不等同真实 API<33 emulator UI，见 9） |
| `glass_drag.mp4`, `drag_frames/*.jpg` | 玻璃底栏按压拖动 700ms 录屏与 2fps 抽帧（原速 60fps 1.45s） | 是；指示器移动/按压/最终选中已人工看帧 |
| `*.jpg` 对比/联系表 | 改前改后并排或矩阵缩略图 | 是（由原始 PNG 生成） |
| `oldtheme/` | Command Center / Classic 旧主题回归抽拍（浅色 home/gallery/settings，深色 home/settings）与 prior 并排图 | 是（部分回归，见 8.4） |
| `docs/miuix/audit-rc06.md` | 115 处 file:line 静态审查 | 是（只读静态） |
| `docs/miuix/icon-mapping.md` | 144 图标完整映射/缺口/候选/补记 | 是（研究+代码映射） |

> 截图矩阵中的 `live2d_view_missing`、`gameimport_view_missing`、`student_*` 占位链接等只代表**错误态/占位加载态**，不是真实在线成功态。`image_cropper` 未纳入本轮自动矩阵（需要使用自有 FileProvider URI 的 fixture）。

## 8. 本轮实际验证

### 8.1 构建、安装、运行

- 命令：`./gradlew.bat :app:assembleDebug --console=plain` → **BUILD SUCCESSFUL**（最终含 ImageCropper guard 的构建 `round4_build.log` 已复制为 `docs/miuix/redesign/final/build.log`；此前多次增量/全量 `redesign_build3.log` 也成功）。
- 最终 APK：`app/build/outputs/apk/debug/app-debug.apk`；`adb -s 127.0.0.1:5559 install -r ...` → Success；未卸载、未清数据。
- 设备：API **35**（Android 15），型号 `24031PN0DC`，1280×720，density 240，`adb connect 127.0.0.1:5559` 后实际设备序列号 `127.0.0.1:5559`（`emulator-5560` 也在列表但未操作）。
- logcat：修完 ImageCropper guard 后清空日志，最终有效 fixture 矩阵重拍/页面回访后检索 `FATAL EXCEPTION|AndroidRuntime: Process: com.azurlane.blyy|ANR in`，结果 **0 行**。**最终构建有效流程无应用 FATAL/ANR**。必须记录此前一次真实复现：矩阵重跑时临时 fixture 被 `watermark_camera` 清理，ImageCropper 旧代码因此抛出 `FileNotFoundException` FATAL；本轮已给 bounds 调试解码加 guard，并在**移除 fixture 的情况下**实际复测页面可停留（空白裁剪框）、无 FATAL，再重新注入 fixture 重拍 `image_cropper` 四模式。force-stop 的 `libc Shutdown thread SIGSEGV` 是系统终止日志，不误报为 app FATAL。最终 clean log 证据见 `docs/miuix/redesign/final/logcat_fatal_check.txt`，构建日志见 `docs/miuix/redesign/final/build.log`。

### 8.2 手动走查

- **Home（浅/深/1.3）**：空态、CTA、玻璃底栏三入口、选中后宅；无遮挡；1.3 字号标题/正文不截断。
- **Gallery（浅/深/1.3）**：1018 位数据、搜索/筛选/Tab、卡片延伸至玻璃底栏后并被折射；底栏选中船坞；1.3 下按钮文案完整；滚动到底/末项测试见下。
- **Settings（浅/深/1.3）**：Miuix 分组卡、RadioButtonPreference、OverlayDropdownPreference、SwitchPreference、ArrowPreference；1.3 正常换行；无 bar（二级页）；Monet 开关在 API35 可用。
- **Menu（新页面，浅/深/1.3）**：4 组、15 项完整；底部滚动至“关于”卡片完整在胶囊上方；ChevronForward 箭头替代旧的方框箭头。
- **Archive Switcher（新页面，浅/深/1.3）**：3 个 SwitchPreference，说明/批量/完成；1.3 页面可滚动，按钮可达；UI dump 显示“全部显示”enabled=true 当星原未选，且 Switch 为 checkable/checked 正确。
- **列表尾部**：在最终构建将 Gallery 滚动到 1018 位数据的最后一行，末行 3 张卡完整位于胶囊上方；Menu 滚到底“关于”完整位于胶囊上方，见 `final/gallery_bottom.png`、`final/menu_bottom.png`。
- **扩展页实机验证**：打开 Gallery 筛选面板（Miuix Chip 适配）、`voice_qiye` 播放器页、`gallery_qiye` 图集、`ship_detail_qiye`、`avatar_figure_qiye`、`student_voice_yihua`、`student_gallery_yihua`、`azur_voice_peipei`、`azur_gallery_peipei`、`avatar_crop_qiye` 与有效 FileProvider fixture 的 `image_cropper`；均正常停留目标页（占位/错误态为原业务网络请求结果）、无应用 FATAL/ANR。上述验证使用第二轮最终 APK，见 `round2_test` 过程记录已并入截图矩阵。
- **玻璃拖动**：从后宅按压拖到菜单，录屏抽帧确认按下变暗、指示器弹性跟随、抬起后选中菜单并打开 `miuix_menu` 页面；未产生额外崩溃。
- **深浅色**：系统 `cmd uimode night yes/no` 切换（Miuix 外观=跟随系统）；浅色表面/深色纯黑底、卡片与玻璃材质自动适配；Monet 开启状态来自已持久化数据，静态/动态角色用 `MiuixTheme.colorScheme` 不自写颜色。
- **字体**：`settings put system font_scale 1.3`；结束后恢复 `1.0`。矩阵为浅/深各 40 张；见第 7 节。
- **系统设置还原**：最终脚本恢复 `font_scale=1.0`、`cmd uimode night no`、`blyy_debug_force_legacy_glass=0`；当前模拟器停在浅色非 night。未改其他系统设置。

### 8.3 最终截图矩阵结果

- 自动矩阵脚本：`.work_tmp/capture_redesign.py` + `.work_tmp/redesign_routes.json`；**40 条路由 × 浅/深/1.3浅/1.3深 = 160 张**，每个模式 40 张。
- 上一轮看似 6 条路由“停在上页”，根因是测试命令通过 `adb shell` 传递带 `&` 的 query 时被设备 shell 当作后台符截断；最终脚本对整条 `NAV_ROUTE` 加单引号 quoting 后，6 条全部正常进入目标页（`dumpsys window` focus 均 `com.azurlane.blyy/.MainActivity`）。这属于测试注入问题，已更正，不当作应用业务 bug。
- `image_cropper` 使用有效 fixture：将 PNG 写入 app cache/watermark_camera，通过自有 `FileProvider` 的 encoded content URI 启动。矩阵重跑中临时 fixture 被清理曾复现旧 FATAL；加 guard 后移除 fixture 实测无崩溃（`final/image_cropper_missing_fixture.png`），重新注入 fixture 后重拍有效页面（`after/*/image_cropper.png`）并通过 focus 检查。
- 全部 160 张均通过 focus 检查且无应用 FATAL/ANR；截图文件见 `after/{light,dark,light_font13,dark_font13}/manifest.json`。

### 8.4 另外两套主题回归（部分）

因为本轮主要改 Miuix 分支，但仍做了可执行的旧主题实测：在**第二轮最终 APK** 上分别切到 **Command Center / Classic**，浅色下截取 home/gallery/settings，深色下截取 home/settings，再切回 Miuix；结果保存在 `docs/miuix/redesign/oldtheme/`，并生成 `compare_light.jpg` / `compare_dark.jpg` 与上一轮 `docs/miuix/after` 的 0.9.0 基线并排。可见布局、HUD/经典卡片、底部导航与设置分区保持原样；差异集中在空态心形/光晕动画的瞬时帧、可切换的偏好开关状态以及首次加载内容，不是布局改版。全屏 RGB 平均绝对差（0–255，越小越接近）：Command light home 2.009/settings 0.660，Classic light home 4.362/settings 5.303；Command dark home 1.180/settings 0.791，Classic dark home 5.499/settings 7.025。**这些不是逐像素一致**；Classic 设置页差异包含 Dynamic/ForceDark 开关状态与渐变帧。Gallery dark 未截，未做全 40 路由四象限回归。切换完成后已恢复 Miuix / 浅色 / 1.0 字体，应用停在 home。

## 9. 未完成 / 未验证 / 已知限制

1. **老两套主题只完成了核心部分回归**：已实拍 Command/Classic 浅色 home/gallery/settings 与深色 home/settings，并和上一轮 `docs/miuix/after` 并排检查（见 8.4）；布局/导航/配色结构一致，但画面有动态空态帧和偏好状态差异，**没有做全 40 路由×浅深四象限逐像素回归**，也没有验证旧主题全部交互。不能把“核心页面目视一致”写成全量一致。旧主题路径继续走同一批 Material3 实现；本轮新增的文字/输入适配仅在 Miuix 分支改变渲染。
2. **仍有部分 raw/旧视觉（审计 P1-10 等）**：`ChatSheets` 仍用平台 `androidx.compose.ui.window.Dialog` 与 JUUS 固定调色板；啾信消息气泡/部分配置内部未重排。`Theme.kt` 的颜色桥角色仍被旧自定义组件消费，`miuixTone` 反查歧义未重构。审计 P0-01 列举的 ShipCard、Gallery 错误条/FilterChip、VoiceScreen/VoicePlayerBar/VoicePlayLaterSheet、ShipGallery/StudentGallery/Overlays 的 raw M3 控件已迁走（旧主题 branch 仍保留 M3 原组件）；不能说整个代码库无 M3 import。
3. **硬编码颜色**：Miuix 新增文件未新增 `Color(0x...)`，但 ShipCard 的立绘暗幕/誓约粉/稀有度渐变、部分领域组件仍用 `AppColors/Color.White`；未清零，不能声称“Miuix 主题内无硬编码颜色”严格达成。正常 Text/Surface/Button/FilterChip 已使用主题角色。
4. **敏感/真实状态未覆盖**：AI 对话（API Key/流式/错误）、Shizuku 导入、真实在线成功态、Live2D WebView/Spine GL 查看器、图片水印真实编辑/保存、SAF 备份恢复、相机/相册、快捷方式/小组件/通知/悬浮窗、IME、TalkBack、横竖屏所有组合、平板/折叠屏、RTL、release/R8。
5. **1.3 字号结论仅限自动矩阵与核心页**：40 条路由联系表目视未见控件重叠/截断（滚动视口外内容自然滚动）；真实长文案/在线数据/键盘弹起未测。
6. **三键导航未实测**：本次模拟器处于手势导航（默认 bottom inset 已进 clearance 计算）；未切换 `navigation_mode` 到三键再截图，也未实际压测 cutout/caption。公式用 max(navInset,24dp)+54dp+16dp，但三键下仍需实测后才能宣称通过。
7. **真实 API<33 设备未跑**：只跑了 API35 + debug 强制 `backdrop=null` 的同一降级分支，未启动 API24/31/32 模拟器；不能宣称低版本真机实测。
8. **miuix-nav 未采用**：采用 AndroidX NavHost 统一方案并启用系统预测性返回；迁移理由见 4.1。未验证 miiuix-nav 路径（项目没引入）。预测性返回手势未逐页录屏。
9. **弃用 API 未全清零（Miuix 路径已明显收敛）**：Miuix 的 `StableOutlinedTextField` 非 mask 分支已迁到 `BasicTextField(state)`，`MiuixSearchBar` 的旧调用与官方 InputField 同类并用 `@Suppress` 标注；仍有 `MiuixAdapters` 的 legacy-only `M3Slider`/`rememberModalBottomSheetState`、VoiceScreen 的 `LocalClipboardManager` 与旧 `QueueMusic`、ChatInputBar 的旧 BasicTextField 等告警，其中部分只在非 Miuix 兼容分支。未全量迁移，不能写“没有遗留弃用 API”已达成。
10. **升级回归清单**：升级提交只做了编译与部分启动验证，未完成全量业务功能逐项对照；Snackbar/TabRow/Monet 观感差异（rc03/rc05）未逐一建立验收截图。本轮对比的是 rc06 改前 vs 改后，不能把 0.9.0→rc06 的视觉差异说成已逐项验过。

## 10. 关键文件索引

- 版本/构建：`gradle/libs.versions.toml`（`miuix=0.9.5-rc06`，miuix-blur 显式）、`app/build.gradle.kts`、`gradle/wrapper/gradle-wrapper.properties`、`app/src/main/AndroidManifest.xml`
- 根壳/采样层/底栏：`app/src/main/java/com/azurlane/blyy/ui/AppRoot.kt`、`ui/miuix/MiuixComponents.kt`（`LocalMiuixBottomClearance`/`MiuixRootNavigationBar`）、`ui/miuix/MiuixHomeScreen.kt`、`ui/screens/GalleryScreen.kt`、`ui/miuix/MiuixGalleryTopBar.kt`
- 新页面：`ui/screens/MiuixMenuScreen.kt`、`ui/screens/MiuixArchiveSwitcherScreen.kt`
- 设置/偏好：`ui/screens/MiuixSettingsScreen.kt`、`ui/screens/SettingsScreen.kt`
- 图标映射：`ui/miuix/MiuixSymbols.kt`、`ui/miuix/MiuixAdapters.kt`（`BlyyIcon` 边界）
- 研究/报告：`docs/miuix/release-notes-0.9.1-rc06.md`、`docs/miuix/audit-rc06.md`、`docs/miuix/icon-mapping.md`
- 截图/录屏：`docs/miuix/redesign/`（before / after / final / fallback / glass_drag.mp4 / drag_frames / 对比联系表）

## 11. 复现命令

```powershell
adb connect 127.0.0.1:5559
adb -s 127.0.0.1:5559 shell getprop ro.build.version.sdk
./gradlew.bat :app:assembleDebug --console=plain
adb -s 127.0.0.1:5559 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s 127.0.0.1:5559 shell am start -n com.azurlane.blyy/.MainActivity --es blyy.extra.NAV_ROUTE settings
adb -s 127.0.0.1:5559 exec-out screencap -p > miuix-after.png
adb -s 127.0.0.1:5559 logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime: Process: com.azurlane.blyy|ANR in"
```

> 截图/矩阵/抽取脚本只在 `.work_tmp/` 或 `docs/miuix/redesign/`；默认不推送，不清理用户数据。

## 12. 后续迭代：船坞顶栏玻璃与滑动动画（2026-12-27）

在 rc06 首轮交付之后，船坞顶栏又经历了“渐进玻璃顶栏”改造：交接 WIP 曾把 Miuix 分支的 `translationY/alpha` 强制为 0/1，导致顶栏滚动隐藏动画丢失。本轮已恢复整条顶栏的上滑淡出与 200ms 回场，并按实测高度隐藏；同时接入官方 `GlassTopAppBar` 渐进模糊带、`GlassSegmentedTabRow`、玻璃搜索/筛选控件，补齐搜索焦点回传、建议遮罩与稳定栏高，修复 2.0× 字号标题裁切和首页下拉刷新头遮挡。

本轮改动、截图/录屏证据与未验证边界见 [`docs/miuix/redesign/topbar/README.md`](miuix/redesign/topbar/README.md)。首轮交付记录（第 1–11 节）保留原样，不代称本轮已重跑全量 40 路由回归。

## 13. 后续迭代：Miuix 组件玻璃常驻与颜色/结算弹窗修复（2026-12-27）

在第 2 轮顶栏玻璃化之后，又按反馈修复了三处细节：① 船坞顶部的分段标签、搜索与筛选改为始终玻璃，不再在静止时退回实底；② 看图识舰娘的次级按钮、输入框及共享 Miuix 次级控件回归官方颜色语义（`secondaryVariant / onSecondaryVariant` 及其禁用色，替代低对比的 `secondaryContainer / onSecondaryContainer`）；③ 移除共享表单弹窗 140dp 的内容高度上限，并新增紧凑的 Miuix 游戏结算布局，修复横屏下总分/统计/平均分被裁切。

本轮改动、前后对比、实机验证、截图与未覆盖边界见 [`docs/miuix/redesign/round3/README.md`](miuix/redesign/round3/README.md)。第 2 轮顶栏记录保留在 [`docs/miuix/redesign/topbar/README.md`](miuix/redesign/topbar/README.md)，其中顶部实底行为与顶部截图已由第 3 轮更新覆盖。
