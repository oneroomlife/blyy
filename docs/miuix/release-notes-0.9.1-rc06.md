# Miuix 0.9.1 → 0.9.5-rc06 版本与迁移审计（blyy）

> 审计日期：2026-12-26（Asia/Shanghai）。范围：`D:\Android\Project\blyy` 只读审计；本文件是本次唯一新增/修改的文件，未运行 Gradle，也未改动源码、Gradle 文件或 Manifest。
>
> 路径缩写：`M/` = `.work_tmp/miuix-src/`（目标 rc06 快照），`M0/` = `.work_tmp/miuix090/`（0.9.0 对照快照）。行号均为审计时文件的 1-based 行号。
>
> 固定的 rc06 源码：<https://github.com/compose-miuix-ui/miuix/tree/5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e>。下文的 `M/...:行号` 均可按这个 commit 在 GitHub 上打开；主要源码链接已在各节给出。
>
> 项目证据口径：Gradle/Manifest 配置是审计时当前工作树的值，并在审计期间未变。应用代码的调用点行号默认取审计起始的已提交 `HEAD 108e317`（当时工作树 clean）；审计期间同一工作区有并行未提交改动（如 `MiuixComponents.kt`、`AppRoot.kt`、`MiuixAdapters.kt` 等），这些文件的最终行号/使用形态可能继续变化。文中明确写“审计时工作树”的句子只描述该时点观察。

## 0. 结论摘要

- **快照确实是 v0.9.5-rc06。** GitHub tag API 将 tag 指向 commit `5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e`；本地没有 `.git` 元数据，但 `.work_tmp/miuix-rc06.tar.gz` 的顶层目录是 `miuix-0.9.5-rc06/`，且抽取后的 5 个代表性文件的 Git blob SHA-1 与 GitHub tag tree 逐一相同（见 §1）。
- **当前项目的直接 Miuix 依赖全部统一在 `0.9.5-rc06`。** `gradle/libs.versions.toml` 只声明 5 个 Miuix 模块：`miuix-ui`、`miuix-preference`、`miuix-icons-symbol`、`miuix-glass`、`miuix-material`，全部 `version.ref = "miuix"`；`app/build.gradle.kts` 也全部接入。**没有**直接声明 `miuix-nav`、`miuix-blur`、`miuix-squircle`、`miuix-core`、`miuix-window`。
- **工具链静态对齐。** 项目为 AGP `9.5.3`、Kotlin `2.5.0`、Gradle `9.9.3`、compileSdk `37.2`、JDK 21；rc06 源码要求/使用的是 AGP `9.5.3`、Kotlin `2.5.0`、Gradle `9.9.3`、compileSdk `37.2`、JDK 21、全局 minSdk `24`。项目 `minSdk 24` 匹配；`targetSdk 35` 不需要为库改成 37。项目消费 AndroidX Compose BOM `2026.02.00`，不是 JetBrains Compose Multiplatform 工程（库本身用 CMP `1.13.0` 构建）。
- **`miuix-blur` 的 API 33 门槛是真实存在的，且项目已经在 Manifest 处理。** rc06 的 `miuix-blur` AAR/源码声明 minSdk 33；项目通过 `app/src/main/AndroidManifest.xml:4-7` 的 `tools:overrideLibrary="top.yukonga.miuix.kmp.blur"` 放行合并，并在低版本依赖库内 `isRuntimeShaderSupported()` 的运行时守卫走降级。不要删掉这行 override，也不要因为应用 minSdk 24 就认为 blur API 在低版本可用。
- **0.9.0 旧代码不能只改版本号。** 模块/包改名不是“jar 改名”：`miuix-navigation3-ui` → `miuix-nav` 是新的运行时与 API；`miuix-icons` → `miuix-icons-symbol` 是新的 `VariableSymbol` 模型；`miuix-shapes` 被删；`miuix-shader`（0.9.2 才出现）被 `miuix-material` 取代。完整对照见 §4、§5。
- **有若干“不报编译错但外观/手感改变”的点。** 最关键的是：`textureBlur` 的浮点数由 px 变成 dp、`MaxBlurRadius` 400→150→100；Snackbar 默认视觉重做；`TabRow` 未选中描边 + 指示器吸附；0.9.5-rc05 的 Monet 分色重写；按压指示改为主题的弹簧反馈；按钮/卡片等圆角换用 `miuix-squircle`，Checkbox 改为 `CircleShape`。详见 §5。
- **当前工作树已有未提交的 Miuix 玻璃底栏接入**（`MiuixComponents.kt`、`AppRoot.kt`；截至审计时）。因此 `GlassNavigationBar`、`rememberLayerBackdrop`、`miuix-icons-symbol` 的注意事项对本项目是直接可用的接入指导，而不只是可选阅读。本文是源码/文档静态审计，**不代替构建与真机验证**。

## 1. rc06 来源与快照核验

| 核验项 | 结果 |
| --- | --- |
| 官方 tag | `v0.9.5-rc06`，<https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.5-rc06> |
| tag API / commit | <https://api.github.com/repos/compose-miuix-ui/miuix/git/ref/tags/v0.9.5-rc06>：`object.type=commit`，`object.sha=5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e` |
| 本地归档 | `.work_tmp/miuix-rc06.tar.gz`，tar 顶层目录为 `miuix-0.9.5-rc06/` |
| 本地快照 | `.work_tmp/miuix-src/`；目录中**没有 `.git`**，所以“tag/commit”来自上面的官方 API、归档标识与内容哈希，而不是本地 `git describe` |
| 内容校验 | 将 `gradle/libs.versions.toml`、`docs/demo/src/commonMain/kotlin/GlassNavigationBarDemo.kt`、`miuix-nav/build.gradle.kts`、`miuix-material/build.gradle.kts`、`miuix-icons-symbol/build.gradle.kts` 的本地 Git blob SHA-1 与 GitHub tree API (`5c732e…`) 的 `sha` 比较，**5/5 相同**；GitHub tree 为 `truncated=false`、2129 个条目 |
| CHANGELOG | GitHub tree API 中无任何路径包含 `changelog`，`.work_tmp/miuix-src/` 根也没有 `CHANGELOG*`；因此本次逐版读取以 GitHub Releases 的 `body` 为准，仓库自身没有另一个可交叉比对的 CHANGELOG 文件 |
| 其他快照 | `M0/` 为 0.9.0 对照归档（`BuildConfig.LIBRARY_VERSION=0.9.0`，`M0/build-plugins/src/main/kotlin/BuildConfig.kt:5`） |

审计时 GitHub Releases API 返回 53 个 release，目标 15 个版本全部存在，逐个读取 `body`，**全部非空，没有“无 notes”的版本**。下表日期取 `published_at` 的 UTC 日期。

## 2. 逐版 Release Notes（0.9.1 → rc06）

| 版本（发布日期） | Notes 要点 | 对本项目的含义 |
| --- | --- | --- |
| [v0.9.1](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.1)（2026-05-14） | CMP 1.11.0；删除 `miuix-shapes`；blur minSdk 31→32，`textureBlur` 半径 unit 从 px 变 dp；`FloatingNavigationBar` 仅图标；Dropdown/Spinner 统一；Cascading popup；大量 Compose stability 优化。 | 0.9.0 直跳首先要处理的形状/模糊/下拉接口。rc06 已没有这些旧入口；当前项目未使用 FloatingNavigationBar。 |
| [v0.9.2](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.2)（2026-06-05） | Kotlin 2.4.0、CMP 1.11.1；新 `miuix-shader`、`miuix-squircle`；`miuix-blur` minSdk 32→33；TextField 颜色合并；TopAppBar 重构；SliderPreference/RangeSliderPreference、Text 的 ColorProducer 重载。 | API 33 门槛与 squircle 从此成型；本项目现有 TextField 已用合并后的 `colors = TextFieldDefaults.textFieldColors(...)`。 |
| [v0.9.3](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.3)（2026-07-04） | 新增 Tooltip、Badge；NavigationRail 展开/收起，移除 display-mode；NavigationBar 移除 TextOnly；**Snackbar 重做**；**TabRow 重做**（未选中描边、指示器吸附）；`TextButton` 插入 `textStyle`；PullToRefresh 以 `isRefreshing` 为双向真源；按压指示改用弹簧；多个 squircle 修复。 | 项目使用的 `PullToRefresh`、`TabRow`、导航条和按压反馈都会受影响；官方 Snackbar 的视觉变化不会自动套到项目自定义的 `BlyySnackbarHost` 上。 |
| [v0.9.4-rc01](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.4-rc01)（2026-08-13） | 新 **`miuix-nav` 取代 `miuix-navigation3-ui`**（不是 drop-in）；Android minSdk 23→24；RadioButtonPreference 颜色合并为 `colors`；`PullToRefreshState` 拆分 progress 并独立 trigger；居中 Dialog 固定 32dp 圆角；progressive blur；BreadcrumbBar。 | 若项目今天仍保留 0.9.0 的 navigation3-ui 需要重写导航；项目若只是“声明了 Miuix 主题但用 AndroidX Navigation”，则没有这一编译阻断。 |
| [v0.9.4](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.4)（2026-09-20） | CMP 1.12.0、Kotlin 2.4.20、Lifecycle 2.11.0、AGP 9.4.1、Gradle 9.7.1；`miuix-nav` 最终化并带 SavedState/ViewModel extras、跨窗口返回；NavigationRail 拆固定/可展开重载；导航项 `colors` 插入 `badge` 前；`InputField.color`、`drawBackdrop.progressiveGradient`；dialog 参数和 Pull 语义继续调整；TabRow 修正横向嵌套滚动。 | 导航、Dialog、PullToRefresh、TabRow 的参数/行为细节；项目用命名参数时大多源码兼容，但视觉/行为并非零差异。 |
| [v0.9.5-beta01](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.5-beta01)（2026-11-17） | 新 **`miuix-glass`、`miuix-glass-icons`、`miuix-material`、`miuix-window`**；`miuix-shader` 被 `miuix-material` 取代，OS3 Highlight 栈移除；Pager 的 iOS-like interception mode 移除；`BlurDefaults.MaxBlurRadius` 降至 100；Kotlin 2.4.21、CMP 1.12.2、AGP 9.5.1、Gradle 9.9.1。 | 从这版起可用官方玻璃组件；shader/RuntimeShader/Tilt 相关 import 全迁到 `material.*`。`miuix-glass-icons` 只是过渡模块，最终不要在 catalog 采用。 |
| [v0.9.5-beta02](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.5-beta02)（2026-11-20） | 新增 GlassTextField/GlassSearchOverlay；`ScrollBar` 改为 `Modifier.Node` + `ScrollIndicatorState`；MiuixWindowProperties 的 callback 移位（Desktop）；CMP 1.13.0-rc01、Gradle 9.9.2。 | 若旧代码用 ScrollBar 的 per-state 适配器会破坏；本项目当前未声明/使用这一组 API。CMP 1.13 要求从 rc 线开始。 |
| [v0.9.5-beta03](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.5-beta03)（2026-11-21） | 修复 GlassTopAppBar 负向 overscroll、GlassTabRow 在列表中的静止透明度/闪烁；减少 blur/glass 重组；AGP 9.5.2。 | 无新 breaking；属于玻璃组件的稳定性修复，升级 rc06 自动包含。 |
| [v0.9.5-beta04](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.5-beta04)（2026-11-24） | 新增 `GlassCard`、弹窗 `horizontalAlignment`；**路由绑定的展开导航**（`navTransitionSource`/expansion）；DialogMotion、SheetMotion；Slider Tap-to-Seek；玻璃图标两个拼写改名。 | 若要做卡片展开到页面的导航有现成 API；拼写改名只针对随后被删除的 `miuix-glass-icons`，最终不要依赖。 |
| [v0.9.5-rc01](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.5-rc01)（2026-11-25） | GlassBottomSheet 渐进模糊 header、headerBottomContent、scrollOffset、GlassHeaderContext；降低 GlassTopAppBar BandOverhang；若干 blur/backdrop 修复。 | 无新 breaking；GlassBottomSheet API 有新增，按 rc06 示例使用。 |
| [v0.9.5-rc02](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.5-rc02)（2026-11-27） | 新 `GlassScrollableTabRow`；Dropdown 滚动指示器；弹窗安全区约束；ProgressiveBlurRadius 降到 32dp、BandOverhang 降到 10dp；GlassBottomSheet `progressiveBlur` 默认 false；AGP 9.5.3。 | 对默认外观有影响（玻璃顶栏/底栏模糊带、BottomSheet 默认行为）；无显式 API 删除。 |
| [v0.9.5-rc03](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.5-rc03)（2026-11-30） | **`miuix-icons-symbol` 取代 `miuix-glass-icons`；`miuix-icons` 被删除**；内置组件图标迁到 symbol 并改 Light 箭头；blur 可见边界裁剪/tile 淘汰；Gradle 9.9.3、material-color 6.1.0。 | 必须删 `miuix-icons` / 临时 glass-icons 依赖，改 `MiuixIcons.Symbol.*`；这是本项目图标适配的直接来源。 |
| [v0.9.5-rc04](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.5-rc04)（2026-12-03） | **Kotlin 2.5.0、CMP 1.13.0**；iOS/macOS/JS/Wasm 改 `.kar.xz`，Android AAR/Desktop JAR 不变；两个 Symbol 去掉重复词；按压/悬停/聚焦反馈按主题分为不同强度；blur/glass 采样修复。 | Kotlin/Compose 版本门槛的最终值；Android 工程不受 `.kar.xz` 影响。若引用被改名的两个 Symbol 需更新。 |
| [v0.9.5-rc05](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.5-rc05)（2026-12-06） | **Monet 动态色重写**（系统色板和 seed 走同一套 Miuix 色角色）；surfaceContainerHigh、BottomSheet/玻璃配色重排；`AddWithCircleBottom` 删除、改 `AddCircle`；`GlassBottomSheetDefaults.ProgressiveBlurRampDistance` 删除；宽屏 GlassDialog 动效；底部 sheet 配色层次。 | 即使无代码改动，颜色也会变；使用 `MiuixTheme.colorScheme` 的所有页面、以及项目把它桥接给 MaterialTheme 的旧组件都会看到变化。 |
| [v0.9.5-rc06](https://github.com/compose-miuix-ui/miuix/releases/tag/v0.9.5-rc06)（2026-12-10） | 统一 fixed/floating 导航栏底部 inset，固定栏大 inset 时缩短项目高度并保留完整安全区；**`rememberLayerBackdrop` 移除 `onDraw`**；overscroll 增加 `clipToBounds`；GlassTabRow 两端阴影；GlassSearchOverlay 短滚动即淡入 header blur；玻璃 dialog 按钮/弹窗项改平滑圆角；**修复 backdrop 采样自身内容**并跳过脱离节点的后台遍历。 | **当前目标版本**。底栏安全区、采样层/自采样、onDraw 移除都是接入 GlassNavigationBar 与自定义玻璃时必须按 rc06 源码处理的点。 |

补充：0.9.1 的 notes 写的是 `gaussianBlur` 改名 `blur`；但 `M0/miuix-blur/.../internal/GaussianBlurEffect.kt:140` 中的 `gaussianBlur` 是 `internal`，0.9.0 的公开示例反而已经写 `blur(...)`。无论历史文案如何，**rc06 实际公开符号是 `M/miuix-blur/src/commonMain/kotlin/top/yukonga/miuix/kmp/blur/BackdropEffects.kt:49` 的 `BackdropEffectScope.blur(...)`**，迁移时以这个为准。

## 3. 工具链与 Gradle 依赖核验（当前工作树）

### 3.1 版本矩阵

| 项目 | 0.9.0 对照快照 `M0/` | rc06 `M/` | blyy 当前 |
| --- | --- | --- | --- |
| Kotlin | 2.3.20 | **2.5.0** | **2.5.0** |
| Compose | CMP 1.10.3 | **CMP 1.13.0** | AndroidX BOM **2026.02.00**（不是 CMP 工程） |
| AGP | 9.1.0 | **9.5.3** | **9.5.3** |
| Gradle wrapper | 9.4.1 | **9.9.3** | **9.9.3** |
| compileSdk | 37（minor 0） | **37（minor 2）** | **release(37), minorApiLevel=2** |
| minSdk（库全局） | 23 | **24** | app **24** |
| minSdk（`miuix-blur`） | 31 | **33** | 通过 Manifest override 放行，运行时降级 |
| Java / JDK | 21 | **21** | `jvmToolchain(21)`，source/target 21 |
| targetSdk（库/应用） | 37 / — | 37 / — | 应用 35（AAR 只约束 compileSdk，不要求把 targetSdk 改到 37） |

依据：

- 0.9.0：`M0/gradle/libs.versions.toml:2-10`、`M0/build-plugins/src/main/kotlin/BuildConfig.kt:11-16`、`M0/gradle/wrapper/gradle-wrapper.properties:3`。
- rc06：`M/gradle/libs.versions.toml:2-15`、`M/build-logic/src/main/kotlin/BuildConfig.kt:11-16`、`M/gradle/wrapper/gradle-wrapper.properties:3`、`M/miuix-blur/build.gradle.kts:30`（`minSdk = 33`）。
- blyy：`gradle/libs.versions.toml:2-3,53,65`、`gradle/wrapper/gradle-wrapper.properties:3`、`app/build.gradle.kts:53-64,107-114,119,209`。
- AAR 交叉核验（2026-12-26 查询 Maven Central）：`miuix-ui-android`、`miuix-preference-android`、`miuix-glass-android`、`miuix-material-android`、`miuix-icons-symbol-android` 的 `META-INF/com/android/build/gradle/aar-metadata.properties` 均为 `minCompileSdk=37`、`minCompileMinorSdk=2`；`miuix-ui-android` 与 `miuix-nav-android` 的 `classes.jar` 首个 class 的 classfile major 为 65（Java 21）。AAR 示例：<https://repo1.maven.org/maven2/top/yukonga/miuix/kmp/miuix-ui-android/0.9.5-rc06/miuix-ui-android-0.9.5-rc06.aar>。

结论：**项目声明与 rc06 的构建要求静态一致**。发布 notes 里的 Compose 1.13.0 是库的 CMP 构建基线；本项目是 Android 应用，只使用 Android AAR，并以 AndroidX Compose BOM 管理 Compose 消费版本，不存在“没有把 CMP 插件设成 1.13.0 就必然失败”的等式。实际依赖解析与编译结果本次按任务要求未运行验证。

### 3.2 所有 Miuix 模块声明

`gradle/libs.versions.toml:53`：`miuix = "0.9.5-rc06"`。

| Catalog alias | Maven 坐标（group `top.yukonga.miuix.kmp`） | 版本 | 是否在 `app/build.gradle.kts` 直接使用 |
| --- | --- | --- | --- |
| `miuix-ui` | `miuix-ui` | 0.9.5-rc06 | 是，`:277` |
| `miuix-preference` | `miuix-preference` | 0.9.5-rc06 | 是，`:278` |
| `miuix-icons-symbol` | `miuix-icons-symbol` | 0.9.5-rc06 | 是，`:281` |
| `miuix-glass` | `miuix-glass` | 0.9.5-rc06 | 是，`:279` |
| `miuix-material` | `miuix-material` | 0.9.5-rc06 | 是，`:280` |

- 以上 5 个 alias 的 `version.ref` 都是 `miuix`（`gradle/libs.versions.toml:109-114`）。**没有其他 Miuix 版本号，也没有偷偷混用 0.9.0/0.9.4 的依赖声明。**
- 未在 catalog 直接声明：`miuix-nav`、`miuix-blur`、`miuix-squircle`、`miuix-core`、`miuix-window`。其中 `miuix-ui` 的 `commonMain` 依赖 `api(miuix-core)`、`api(miuix-squircle)`、`implementation(miuix-icons-symbol)`（`M/miuix-ui/build.gradle.kts:63-70`）；`miuix-glass` 的 `api` 依赖 `miuix-blur`、`miuix-material`、`miuix-ui`（`M/miuix-glass/build.gradle.kts:52-58`）。所以当前从 `miuix-glass` 传递得到 blur 是可行的；但源码若直接 import `top.yukonga.miuix.kmp.blur.*`（审计时 `MiuixComponents.kt`、`AppRoot.kt` 已这么用），**建议在 catalog 增加显式 `miuix-blur` 条目**，避免未来移除 glass 时断依赖。这只是依赖卫生建议，不是当前静态编译错误。
- `miuix-nav` 不需要也不应该靠 `miuix-ui` 带入；它不依赖 `miuix-ui`，也没有 `androidx.navigation3` 依赖（`M/miuix-nav/build.gradle.kts:53-61`，全目录无 `navigation3` import）。若要加，须单独加 alias/依赖。
- 当前应用导航仍是 AndroidX Navigation Compose：`app/src/main/java/com/azurlane/blyy/ui/AppRoot.kt:57,172,350`（审计起始 HEAD 的 `rememberNavController` / `NavHost`，版本 `navigation = "2.9.7"`，`gradle/libs.versions.toml:17`）。它既不是 0.9.0 的 `miuix-navigation3-ui`，也不是 `miuix-nav`；**升 Miuix 不会自动把现有 `NavHost` 换成 Miuix 导航，也没有必须迁移的硬性要求**。
- `miuix-window` 仅在 Desktop JVM 引入，上 Android 不相关。
- 该应用设置页已有 `MiuixTheme` / Monet 分支，默认 API 31+ 开启动态色（`Theme.kt:199,207-221`）；此分支的颜色桥接会把 `MiuixTheme.colorScheme` 传给 `MaterialTheme`（`Theme.kt:223-278`），因此 rc05 的配色重写可能影响“看起来仍是 Material 组件”的旧包装组件。

### 3.3 API 33 与 Manifest 放行（重要）

- rc06 `miuix-blur` AAR 的 `AndroidManifest.xml`（Maven Central）实际有 `<uses-sdk android:minSdkVersion="33" />`；源码 `M/miuix-blur/build.gradle.kts:30` 也是 `minSdk = 33`。
- 应用是 minSdk 24，单靠依赖 `miuix-glass` 会触发 Manifest Merger：低 minSdk 应用合并高 minSdk 库失败。当前仓库已经在应用 Manifest 顶层写入：

  ```xml
  <uses-sdk tools:overrideLibrary="top.yukonga.miuix.kmp.blur" />
  ```

  见 `app/src/main/AndroidManifest.xml:4-7`。这行**是必需的**；注释也说明了低版本走运行时降级。删掉它或换包名都会使合并失败。
- 低版本运行时的安全网来自 `M/miuix-material/src/androidMain/kotlin/top/yukonga/miuix/kmp/material/RuntimeShader.android.kt:18-19`：`isRuntimeShaderSupported()` 仅在 `Build.VERSION.SDK_INT >= TIRAMISU` (33) 返回 true；公共 expect 声明见 `M/miuix-material/src/commonMain/kotlin/top/yukonga/miuix/kmp/material/RuntimeShader.kt:122-123`。`miuix-glass` 的 `glassPanel` 先检查 `backdrop == null || !isRuntimeShaderSupported()` 再走 fallback（`M/miuix-glass/src/commonMain/kotlin/top/yukonga/miuix/kmp/glass/GlassPanel.kt:44-52`），不是只靠 MinSdk 保证不崩。
- 应用已启用预测性返回框架：`app/src/main/AndroidManifest.xml:109` 的 `android:enableOnBackInvokedCallback="true"`。它只满足系统前置条件；当前 AndroidX NavHost 的预测性返回与 `miuix-nav` 的预测性返回实现相互独立。

## 4. 模块与包迁移对照（0.9.0 → rc06）

最终 rc06 的模块清单位于 `M/settings.gradle.kts:45-54`：`miuix-core`、`miuix-ui`、`miuix-preference`、`miuix-material`、`miuix-blur`、`miuix-glass`、`miuix-squircle`、`miuix-icons-symbol`、`miuix-nav`、`miuix-window`。没有 `miuix-shapes`、`miuix-icons`、`miuix-icons-glass` 或 `miuix-shader`。

| 0.9.0 的模块/API | 版本演进 | rc06 的正确落点 |
| --- | --- | --- |
| `miuix-shapes`：`SmoothRoundedCornerShape`、`SmoothCapsuleShape` 等 | **0.9.1 删除**（notes 明说性能成本大于视觉收益）；0.9.2 新增 `miuix-squircle` | 普通非 squircle 形状用 `androidx.compose.foundation.shape.RoundedCornerShape`；圆角背景/裁剪用 `top.yukonga.miuix.kmp.squircle` 的 `Modifier.squircleBackground` / `squircleClip` / `squircleBorder` / `squircleSurface`（`M/miuix-squircle/src/commonMain/kotlin/top/yukonga/miuix/kmp/squircle/SquircleBackground.kt:137-232`）。`MiuixTheme.smoothRounding` 与 `miuixShape(...)` 已在 rc06 删除；关闭 squircle 改用 `CompositionLocalProvider(LocalSquircleEnabled provides false)`。 |
| `miuix-icons`：`MiuixIcons.Basic/Light/Regular/Heavy`，如 `MiuixIcons.Regular.Back` | 0.9.1 重构；0.9.5-beta01 出现临时 `miuix-glass-icons`；**rc03 同时删除 `miuix-icons` 和 `miuix-glass-icons`** | `top.yukonga.miuix.kmp:miuix-icons-symbol`。`MiuixIcons.Symbol.Back` 等为 `VariableSymbol`；用 `toImageVector(weight, defaultSize)` 得到 `ImageVector`，或用 `rememberSymbolPainter(...)` 绘制。旧四档重量改为连续字重轴 `SymbolWeights.Min=150 / Light=250 / Normal=305 / Regular=330 / Medium=430 / Demibold=500 / Max=700`（`M/miuix-icons-symbol/.../symbol/VariableSymbol.kt:15-24`）。 |
| `miuix-navigation3-ui`：package `androidx.navigation3.ui/runtime`，`NavDisplay(entries=…)`、AndroidX `NavKey` | 0.9.4-rc01 引入并改用 `miuix-nav`，0.9.4 正式化；旧模块删除 | **不能只改 artifact**：package 换到 `top.yukonga.miuix.kmp.nav.core`，`NavKey`、`NavBackStack`、`rememberNavBackStack`、`NavController`、`NavDisplay` 都归 Miuix；不再依赖 `androidx.navigation3`。详见 §6.2。 |
| `miuix-shader`（0.9.2 才从 blur 抽出的模块） | **0.9.5-beta01 被 `miuix-material` 取代**；从 0.9.0 直跳时不要把 shader 加回来 | `RuntimeShader`、`RuntimeShaderCache`、`RenderEffect`、`DeviceTilt`/`rememberDeviceTilt`、`TiltLight` 以及 OS3 `EdgeStroke`/`Modifier.edgeStroke`、`GlassStyles`/`GlassMaterials`/`GlassShape`/`GlassShadows` 均在 `top.yukonga.miuix.kmp.material.*`。 |
| `miuix-blur`：`drawBackdrop`、`textureBlur`、`Backdrop`、`LayerBackdrop`、`runtimeShaderEffect`、`Highlight` | 0.9.1 minSdk 32 + dp；0.9.2 minSdk 33；0.9.5-beta01 Highlight 栈移除、`RuntimeShader` 等外移、`MaxBlurRadius` 150→100 | 仍保留 `top.yukonga.miuix.kmp.blur` 的 `Backdrop`/`LayerBackdrop`/`drawBackdrop`/`textureBlur`/`progressiveTextureBlur`；但 `RuntimeShader` 等改从 `material` 导入，`isRenderEffectSupported()` 现在只在 `material`。 |
| 新 `miuix-glass` | beta01 引入；rc06 是稳定候选 | `top.yukonga.miuix.kmp.glass.*`：`GlassNavigationBar`、`GlassNavigationItem`、`GlassIconButton`、`GlassTabRow`、`GlassCard`、`GlassDialog`、`GlassBottomSheet` 等；`GlassStyle`/`GlassMaterial`/`GlassShape`/`GlassShadow` 来自 `material` 包。`miuix-glass-icons` 只存在于 beta 期间，最终不要用。 |
| `miuix-squircle`、`miuix-core` | 0.9.2 新增 squircle；core 一直作为基础依赖 | rc06 由 `miuix-ui` 以 `api` 传递；项目不需要直接写版本就能使用。若修改 `LocalSquircleEnabled`，需 import squircle 包；若依赖 core 的 `MiuixIcons` 对象，当前由 ui 传递可得。 |
| 新 `miuix-window` | beta01 新增 Desktop JVM | 只用于桌面窗口/标题栏，不在 Android 项目中使用。 |

## 5. 0.9.0 旧代码迁移与“能编译但会变”的点

### 5.1 主题、形状与反馈

- 0.9.0 的 `MiuixTheme(controller=..., textStyles=..., smoothRounding=...)` 在 rc06 变成 `MiuixTheme(controller, textStyles, content)`，**没有 `smoothRounding` 参数**（`M/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/theme/MiuixTheme.kt:24-44`；旧签名 `M0/.../MiuixTheme.kt:27-47`）。旧代码若传该参数会编译失败。正确替代是外层 `CompositionLocalProvider(LocalSquircleEnabled provides false)`（`M/miuix-squircle/.../LocalSquircleEnabled.kt:18,25-27`），或调用普通 AndroidX `RoundedCornerShape`。
- rc06 `MiuixTheme` 现在自行安装 `LocalIndication = rememberMiuixIndication(...)`、`LocalOverscrollFactory = MiuixOverscrollFactory`、`ProvideDisplayCutoutFix()` 与 `LocalContentColor`（`M/.../MiuixTheme.kt:29-41`）。所以即使不改 Button/Card 调用，**默认按压指示从 0.9.3 起改用主题的弹簧反馈**（此前是旧的 Miuix 指示实现）；这是正常的主题来源，不应误判为业务 bug。
- API 33 以下，`squircleSurface` 自动退回 `RoundedCornerShape`（`M/miuix-squircle/.../SquircleBackground.kt:228-234`）；这套“squircle→普通圆角”的降级也作用于 Buttons、Cards 等内置组件。不要依赖 `MiuixTheme.smoothRounding` 来控制——这个开关已经不存在。

### 5.2 模糊/背景：单位、最大半径、Backdrop 签名

| 项目 | 0.9.0（实际源码） | rc06（实际源码） | 结果 |
| --- | --- | --- | --- |
| `textureBlur(blurRadius)` | **px**；默认 `BlurRadius=60f`、`MaxBlurRadius=400f`（`M0/.../TextureEffect.kt:21,32`、`M0/.../BlurDefaults.kt:148,154`） | **dp**；默认 `BlurRadius=20f`、`MaxBlurRadius=100f`（`M/.../TextureEffect.kt:18-19,30`、`M/.../BlurDefaults.kt:184,193`） | 同一 Float 数值视觉显著变强；3x 屏上旧 `60f` 是 60px，新 `60f` 约 180px，且会被 clamp 到 100。迁移时按预期 dp 重写（notes 示例：px 60 → dp 20f，3x 屏约 60px）。 |
| `BackdropEffectScope.blur` / `progressiveBlur` | 0.9.0 文档的 low-level 示例已写 `blur(...)`，但 0.9.0 源码内 `gaussianBlur` 是 internal（见 §2 补充） | public `blur(radiusX, radiusY=…)`、`progressiveBlur(...)`；**两个输入仍是像素**，对应 `radius * density`（`M/miuix-blur/.../BackdropEffects.kt:39-49,132-148`） | 不能把 `textureBlur` 的 dp 规则套到 `drawBackdrop` DSL；两者单位不同。 |
| `rememberLayerBackdrop` | `rememberLayerBackdrop(graphicsLayer = ..., onDraw = ...)`（`M0/.../LayerBackdrop.kt:39-43`） | `rememberLayerBackdrop(graphicsLayer=..., backgroundColor=..., onDrawUnderlay=...)`，**没有 `onDraw`**（`M/.../LayerBackdrop.kt:42-46`） | 原显式 `onDraw`/尾随 lambda 编译失败；纯色改用 `backgroundColor`，画在采集内容下方改 `onDrawUnderlay`；自定义背景可同级 `Canvas`/`drawBehind`。 |
| `LayerBackdrop` 自采样 | 0.9.0 的 `LayerBackdrop.drawBackdrop` 没有自采样跳过分支（`M0/.../LayerBackdrop.kt:67-115`） | rc06 `shouldSkipSampling` 在录制中或祖先捕获时跳过并 `println("Miuix: Skipping backdrop self-sampling...")`（`M/.../LayerBackdrop.kt:85-100`） | 不要用“能跑但只是告警”来接受错误层级；把玻璃消费者（底栏）放到采集层外，否则会失去玻璃采样效果。 |
| `RuntimeShader` / `RenderEffect` / `TiltLight` | 0.9.0 在 `top.yukonga.miuix.kmp.blur.*`（`M0/.../RuntimeShader.kt:22` 等） | 仅在 `top.yukonga.miuix.kmp.material.*`；Android 支持判断为 API 33+（`M/miuix-material/.../RuntimeShader.kt:11,123`、`RuntimeShader.android.kt:19`） | import 必须迁移；不要继续从 blur 找 `RuntimeShader`。 |
| OS3 Highlight / `HighlightStyle` | 0.9.0 blur 内有 highlight 相关栈（notes 与历史 API） | beta01 起移除，统一以 `EdgeStroke` / `Modifier.edgeStroke` / `GlassMaterials` 表达（`M/miuix-material/.../EdgeStroke.kt:62`、`EdgeStrokeModifier.kt:27,37`） | 旧的 Highlight API 无兼容保留（notes 明确“Removed”）。 |

> `glassPanel` fallback 与 API 33：`M/miuix-glass/.../GlassPanel.kt:44-52` 如果 `backdrop == null || !isRuntimeShaderSupported()` 就不走 AGSL 路径，只应用 alpha/shadow/fallback；`GlassNavigationBar` 的 fallback 更具体为 `Modifier.clip(shape).background(MiuixTheme.colorScheme.surfaceContainer)`（`M/.../GlassNavigationBar.kt:377-382`）。这段和 §3.3 的 Manifest 放行必须一起看。

### 5.3 Button / TextButton

- **0.9.0 → rc06 的 `Button` 主参数没有改名/重排**：`onClick, modifier, enabled, cornerRadius, minWidth, minHeight, colors, insideMargin, interactionSource, indication, content` 仍在原顺序（对比 `M0/.../basic/Button.kt:47-60` 与 `M/.../basic/Button.kt:50-62`）。`ButtonDefaults.buttonColorsPrimary()`、`textButtonColorsPrimary()` 只是增加了可有默认值的配色参数（rc06 `Button.kt:197-245`）；命名调用源码兼容。
- 但是 **实现不再是 0.9.0 的 `Surface + miuixShape`**：rc06 是 `Box.squircleSurface(...).clickable(...)`，再加 `LocalContentColor`（`M/.../Button.kt:70-91`）。因此外观为 rc06 squircle，按压走主题 `LocalIndication`；不同于从前的 Material/Surface 视觉。
- **`TextButton` 的 0.9.3 签名插入 `textStyle`**：rc06 在 `insideMargin` 与 `interactionSource` 之间多 `textStyle: TextStyle? = null`（`M/.../Button.kt:111-124`），只影响把 `interactionSource`/`indication` 按位置传的旧调用；全部用命名参数则编译不变。另注意 rc06 `TextButton` 的 KDoc/签名是 `text: String`（不能放任意 `RowScope` 内容）；项目 `BlyyTextButton` 已因此用无底色 `MiuixButton` 包 Icon+Text（`MiuixAdapters.kt:604-641`）。这不是 rc06 新回归，而是迁移时常见混用点。
- 从 Material 3 切过来时不要照搬 M3 的 `containerColor` / `contentColor` / `ButtonDefaults.buttonColors(containerColor=…)`；Miuix 用 `colors = ButtonDefaults.buttonColors(color=…, disabledColor=…, contentColor=…, disabledContentColor=…)`。0.9.0 与 rc06 都是这一 Miuix 约定。
- 审计起始 HEAD 的 `MiuixPrimaryButton` / `MiuixSecondaryButton` 使用命名参数和 `ButtonDefaults.buttonColorsPrimary()`/`buttonColors(...)`（`MiuixComponents.kt:165-221`），属于兼容写法。

### 5.4 TextField

- **0.9.0 已经有 `TextField(state: TextFieldState, …)`**（`M0/.../basic/TextField.kt:87-117`），所以“state-based API”本身不是到 rc06 才出现；0.9.5-rc06 把文档/示例统一迁到它，且在 rc06 源码把旧 `value/onValueChange` 重载标为 `@Deprecated`（TextFieldValue 重载的说明 `M/.../TextField.kt:192-205`，String 重载 `:311-324`；新状态版 `:87-118`）。
- **真正的 0.9.0→rc06 编译差异是颜色参数合并**：0.9.0 state 版有 `backgroundColor: Color`、`labelColor: Color`、`borderColor: Color`（`M0/.../TextField.kt:87-104`）；rc06 换成一个 `colors: TextFieldColors = TextFieldDefaults.textFieldColors(...)`（`M/.../TextField.kt:91`，`TextFieldDefaults` `:405-457`）。旧调用若继续写 `backgroundColor=...` 或 `labelColor=...` 将不编译；应改成：

  ```kotlin
  colors = TextFieldDefaults.textFieldColors(
      backgroundColor = …,
      labelColor = …,
      borderColor = …,
  )
  ```

  这对应 0.9.2 notes 的 “consolidate TextField colors and decoration”，不是 rc06 才有。当前项目 `BlyyTextField.kt:90-116` 已迁到 `rememberTextFieldState` + `colors = TextFieldDefaults.textFieldColors(...)`；其对外仍保持 String API，用 `snapshotFlow { state.text }` 回传（`:92-103`）。
- Miuix 没有 Material 3 的 `placeholder`/`isError`/`supportingText` 参数；普通占位可用 `label` + `useLabelAsPlaceholder = true`，错误态用 `colors.borderColor = c.error` 等自绘（项目即如此）。
- 旧 0.9.0 源码的 `cursorBrush` 默认直接引用局部 `borderColor`；rc06 是 `remember(colors.borderColor) { SolidColor(...) }`（`M/.../TextField.kt:111`），颜色 factory 变化后会一并更新。若你显式传 cursor，要自行负责更新。

### 5.5 Checkbox（重要：不要误报成 M3）

- **Miuix 0.9.0 与 rc06 的 Checkbox 签名相同**：`Checkbox(state: ToggleableState, onClick: (() -> Unit)?, modifier, colors, enabled)`（`M0/.../Checkbox.kt:56-63`；rc06 `M/.../Checkbox.kt:59-65`）。0.9.0→rc06 没有 `checked`/`onCheckedChange` 的破坏性升级；`checked/onCheckedChange` 是 **Material 3 Checkbox** 的接口。项目 `BlyyCheckbox` 做了 `ToggleableState(checked)`、`onClick = { cb(!checked) }` 桥接（审计起始 HEAD 的 `MiuixAdapters.kt:662-678`），这正是正确的 Miuix 写法。
- 视觉实现上，0.9.0 用 `miuixCapsuleShape()`，rc06 改为 `CircleShape`（`M0/.../Checkbox.kt:137` → `M/.../Checkbox.kt:140`），同时按压使用 rc06 主题的 `LocalIndication`（`M/.../MiuixTheme.kt:33`）。因为胶囊/圆形在圆角半径等于高度一半时轮廓一样，**一般看不出形状差异**，但按压反馈会随 0.9.3 的弹簧主题变化。
- 所以如果你的“迁移问题”来自把 Material 3 的 `Checkbox(checked=...)` 直接换名成 Miuix，那不是版本升级引入，而是跨库 API 不匹配。本项目的适配层已处理。

### 5.6 Snackbar

- 0.9.3 notes 明说默认视觉重做：light 主题为深色反相条、dark 主题为浅色条、胶囊/按钮改为 filled pill、软阴影、布局驱动叠层动画。源码默认值也变：
  - rc06 `SnackbarDefaults.CornerRadius = 16.dp`、`InsideMargin = PaddingValues(all = 12.dp)`、`OuterPadding = start/end 12.dp, top 8.dp`、`ActionCornerRadius = 50.dp`（`M/.../basic/Snackbar.kt:499-530`）。
  - rc06 `SnackbarColors` 有 **5 个必填构造参数**，新第五个是 `actionContainerColor: Color`（`M/.../Snackbar.kt:488-495`）；直接写 `SnackbarColors(containerColor=…, contentColor=…, actionContentColor=…, dismissActionContentColor=…)` 的旧代码会少参数。用 `SnackbarDefaults.snackbarColors(...)` factory 且不传新参数的调用仍兼容（factory 在 `:516-534`，新参数带默认值）。
  - 默认 `snackbarColors()`：`containerColor=onSecondaryVariant`、`contentColor=secondaryVariant`、`actionContentColor=onPrimary`、`dismissActionContentColor=onSurfaceContainerVariant`、`actionContainerColor=primary`（`:517-522`）——这就是 notes 所称反相视觉的 Miuix 角色表达。
  - `SnackbarHost` 增加 `canSwipeToDismiss=true` 与多 Snackbar 栈/滑动消失；旧 0.9.0 的 host 签名没有这些（rc06 `:280-287`）。
- 0.9.0 旧视觉：`CornerRadius` 直接写死 `12.dp`、默认 margin `horizontal=12, vertical=8`、action 透明底（`M0/.../Snackbar.kt:307-367`）；所以即便不传自定义 `SnackbarColors`，看起来也会有明显变化。
- **审计起始 HEAD 中，本项目不用官方 `Snackbar` 渲染**：`BlyySnackbarHost` 只在 Miuix 分支里自行用 `MiuixSurface` + `MiuixText` 画，状态仍是 Material3 `SnackbarHostState`（`MiuixAdapters.kt:1143-1183,1220-1239`）。因此 0.9.3 的官方 Snackbar 重做不会自动改到当时已有的提示条；但 `MiuixTheme.colorScheme` 的 rc05 配色变化会通过其中用到的 `surfaceContainerHighest` 等角色传导。只有未来改用 `top.yukonga.miuix.kmp.basic.Snackbar`/`SnackbarHost` 时才需要处理新 5 参数/新默认。

### 5.7 TabRow

- 普通 `TabRow` 签名在 0.9.0→rc06 基本保留 `tabs, selectedTabIndex, onTabSelected, modifier, colors, minWidth, maxWidth, height, cornerRadius, itemSpacing, contentAlignment, listState?, interactionSource, indication`。新增 `listState: LazyListState? = null`（rc06 `M/.../TabRow.kt:86-102`，旧 `M0/.../TabRow.kt:71-83` 没有）。新参数位于 `contentAlignment` 与 `interactionSource` 之间，完全按位置的旧调用可能受影响；审计起始 HEAD 的 `MiuixTabRow` 用命名参数（`MiuixComponents.kt:455-467`），静态兼容。
- 0.9.3 重做的是视觉和指示器动画，不只是加参数：rc06 未选中 tab 画 **1dp `colorScheme.outline` 描边**（`M/.../TabRow.kt:340-351`），旧版没有；普通 `TabRow` 指示器直接以 `config.tabPosition(selectedTabIndex)` 定位（`:143`），旧版用 200ms `animateTo`（`M0/.../TabRow.kt:99-104`），因此**现在选中指示器会即时吸附**。`TabRowWithContour` 仍保留自己的 200ms 动画/外轮廓（`M/.../TabRow.kt:225-231`），不要把这部分行为套到普通 TabRow 上。
- 0.9.4 修正了 TabRow 横向嵌套滚动不再传给父 Pager；0.9.5-rc06 还记录 `clipToBounds`、GlassTabRow 阴影等（与普通 TabRow 相关度低）。
- 旧项目若给 `TabRow` 传过 `colors = TabRowDefaults.tabRowColors(...)` 的颜色值，仍支持；不传则外观直接继承 rc06 新描边。

### 5.8 Monet 配色与动态 color

- 0.9.5-rc05 的 breaking 本质是**默认调色算法变化**：`MonetMapping.kt` 在 rc06 用 `primaryPalette/secondaryPalette/tertiaryPalette/neutralPalette/neutralVariantPalette/errorPalette` 逐色阶直接生成完整 `Colors`（`M/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/theme/MonetMapping.kt:9-86`）。0.9.0 则 `colorsFromSeed → MonetRoles → mapMd3RolesToMiuixColorsCommon`（`M0/.../ThemeController.kt:157-186`，映射函数在 `M0/.../MonetMapping.kt:86` 起）。两者都叫 Monet，但输入角色→Miuix 角色的映射不同，视觉不会一致。
- rc06 Android `platformDynamicColors` 在 API 33+ 读取 `theme_customization_overlay_packages` 的 seed + theme style + Spec 选择，用同一 `colorsFromSeed`；不再只在旧 0.9.0 手动读取一次（旧 `M0/.../DynamicColors.android.kt:25-45,198-336`）。rc06 还会通过 `ContentObserver` 监听系统色板变化并重新 resolve（`M/.../DynamicColors.android.kt:34-56,59-72,96-102`）。这意味着用户换壁纸/系统主题时配色会响应式更新。
- rc05 同时调整了 `surfaceContainerHigh`（light/dark）以及 `BreadcrumbBar` 高亮、`Switch` 拇指、disabled `Slider` 关键点、动态色 BottomSheet、玻璃 popup/button/search/text field 的默认配色（见 rc05 notes 的 `19da1585/a109fff2` 等条）。当前项目 `ThemeController` 在 `useMonet && API>=31` 时使用 `MonetLight/MonetDark`（`Theme.kt:207-221`），并把颜色复制到 MaterialTheme（`:223-278`）；因此**即使页面没改一行代码，MIUIX 风格的表面层级/开关/玻璃组件也会换色**。
- rc05 的 `Spec2026` 自动启用仅与 `ThemePaletteStyle.Cmf` 有关；本项目 `ThemeController` 没传 paletteStyle，保持默认 `TonalSpot`，所以不会被自动切到 `Spec2026`（见 `M/.../ThemeController.kt:37-48,78-84,207-214`；`Cmf` 分支自动 Spec2026 是 beta01 功能）。如果后续要自定义 paletteStyle，需要显式传入并了解此规则。

### 5.9 其它会改源码/行为的破坏点（按项目相关度）

- **`PullToRefresh` 行为**：0.9.3 起 `isRefreshing` 是双向真源，设为 true 会主动显示指示器；释放时已在刷新不会重复 `onRefresh`；0.9.4 又把 `refreshThreshold` 与 `visualProgress` 拆开（依据 0.9.3/0.9.4 notes；审计起始 HEAD 的 `MiuixHomeScreen.kt:122-126` 调用使用 `isRefreshing=state.isLoading`）。外观/触发时机可能不同，但无参数破坏。若自定义 indicator 不应再以 `visualProgress==1f` 判定触发，用 `RefreshState.ThresholdReached`（release notes 0.9.4）。
- **`RadioButtonPreference`**：0.9.4-rc01 起移除 `titleColor/selectedTitleColor/summaryColor/selectedSummaryColor` 四个参数，合并为 `colors: RadioButtonPreferenceColors`；`summary` 前移；默认选中标题/摘要 tint 到主题 primary。项目现有调用是命名 `title/summary/selected/onClick`（`MiuixSettingsScreen.kt:109-127`），静态兼容；但选中文字颜色会比旧版更强调。
- **`OverlayDialog` / `WindowDialog`**：0.9.4 起 `maxWidth`、`largeScreen`、`cornerRadius` 可选参数；居中/大屏默认固定 `DialogDefaults.CornerRadius=32.dp`，bottom-attached 继续由屏幕圆角推导且 clamp 32–48dp。项目 `BlyyDialog` 的调用没有传旧位置参数（`BlyyDialog.kt:91-100` 附近）；在平板上居中展示的外观会按新默认 32dp，这是常见“升级后看起来变了”的点。
- **`NavigationBar` / `NavigationRail`**：`NavigationBarDisplayMode.TextOnly`、`NavigationBarDefaults.TextFontSize` 被移除；`FloatingNavigationBar` 的 display-mode enum/参数整个删除，且组件只保留图标；`NavigationRail` 先移除 display-mode，再在 0.9.4 拆成“固定栏 overload（`expanded`）/可展开 overload（非空 `state`）”。固定栏 `NavigationRail(state = null)` 不再是合法写法，应删掉 `state = null` 或改用 `NavigationRail(expanded = true)`。审计起始 HEAD 的 `MiuixRootNavigationBar` 仍包装普通 `NavigationBar`（`MiuixComponents.kt:562-599`）；审计中工作树后来已改用 `GlassNavigationBar`。若其他分支仍存在旧 mode/TextOnly 调用，需按这些替换。
- **导航项 `colors` 插入顺序**：`NavigationBarItem` 与 `FloatingNavigationBarItem` 在 0.9.4 把 `colors: NavigationBarItemColors` 插在 `enabled` 后、`badge` 前；按位置传 `badge` 的调用改命名或尾随 lambda。审计起始 HEAD 的包装器使用命名参数；没有直接调用 `FloatingNavigationBarItem`。
- **`Dropdown/Spinner` 统一**：0.9.1 起 `SpinnerPopup` 等合并入 `OverlayDropdownPopup`，`SpinnerEntry`/`SpinnerColors` 是废弃 typealias，`SpinnerDefaults` 废弃改 `DropdownDefaults`；`DropdownItem.selected/onClick` 支持多选。项目使用 `OverlayDropdownPreference`（`MiuixSettingsScreen.kt:142` 起），参数为 `items: List<String>`，不涉及已删的 SpinnerPopup；若从 0.9.0 的 Spinner 代码迁移，直接改用 Dropdown*。
- **`InputField.color`**：0.9.4 在 `textStyle` 后插入 `color: Color`，按位置传 `leadingIcon` 之后的旧调用会错位；命名调用不受影响。若想 blur 输入胶囊后背景用 `color = Color.Transparent`（notes 0.9.4）。
- **`drawBackdrop.progressiveGradient`**：0.9.4 在 `enabled` 前插入 `progressiveGradient: ProgressiveBlur? = null`；旧代码若把最后的 Boolean 按位置传到 `enabled`，需改为 `enabled = …`。
- **`ScrollBar`**（0.9.5-beta02）：旧 per-state `rememberScrollBarAdapter(ScrollState/LazyListState/... )`、`LazyLineContentAdapter`、旧 drag helper 移除，统一 `ScrollableState.scrollIndicatorState`；`VerticalScrollBar`/`HorizontalScrollBar` 保留且增加 `topAppBarScrollBehavior`。项目当前若没有自行调用旧 adapter 就不受影响；不要从 0.9.0 文档照抄旧签名。
- **`MiuixWindowProperties`/`MiuixWindow` window callbacks**：beta02 只影响 Desktop JVM 的 `miuix-window`；Android 不需要迁移。
- **Symbol 名**：rc04 改 `KeyboardMouseKeyboardMouseSharing`→`KeyboardMouseSharing`、`SusceptibleVerySusceptibleToCold`→`VerySusceptibleToCold`；rc05 删除 `AddWithCircleBottom`（用 `AddCircle`）。如果项目图标映射（`MiuixSymbols.kt`）引用了这些名字，需按最终 symbol 名改；本次检查的当前映射未见这些名字。
- **`GlassBottomSheetDefaults.ProgressiveBlurRampDistance`**：rc05 删除，header blur 改为从内容开始与 header 重叠时淡入；自定义时不可再引用。

## 6. 可直接采用的官方示例与接入要点

### 6.1 GlassNavigationBar：最小官方 Demo

**路径**：`M/docs/demo/src/commonMain/kotlin/GlassNavigationBarDemo.kt`（129 行）；完整示例：`M/example/shared/src/commonMain/kotlin/GlassPage.kt`（964 行）。

关键符号与调用：

- `GlassNavigationBarDemo.kt:41`：`val backdrop = rememberLayerBackdrop()`；
- `:42-48`：`val items = remember { listOf(GlassNavigationItem(MiuixIcons.Symbol.VerticalSplit.toImageVector(), "Home", "Home"), … badge = { Badge { Text("8") } }) }`。`GlassNavigationItem(icon, label, contentDescription, badge)` 的参数见 `M/miuix-glass/.../GlassNavigationBar.kt:118-123`。
- `:52`：`var selectedIndex by remember { mutableIntStateOf(0) }`；`:74-102` 在 `Scaffold(bottomBar = { ... })` 放 `GlassNavigationBar(items, selectedIndex, onSelect = { selectedIndex = it }, backdrop = backdrop, defaultWindowInsetsPadding = false, trailingAction = …)`。因为外层 Card 已有 16dp 内边距，demo 才关闭默认 insets；**真实全屏 shell 通常保留默认 `true`**，让 navBar/displayCutout/caption 的底边与最小 24dp 留白生效。
- `:85-97`：`trailingAction` 传 `GlassIconButton(backdrop=backdrop) { Icon(MiuixIcons.Symbol.Search.toImageVector(), ...) }`；`:105-108` 的内容 Box 才挂 `Modifier.layerBackdrop(backdrop)`。这两个兄弟关系是玻璃采样的关键。
- 真实全屏示例 `GlassPage.kt:286-360` 同样把 `GlassNavigationBar` 放 `Scaffold.bottomBar`，`backdrop` 在更外层记录；`GlassPage.kt:168-186` 展示了多个独立 `rememberLayerBackdrop()` 及一个自定义复合 `Backdrop`（页面 + 主弹层），避免弹层/底栏采到自己。`GlassPage.kt:509` 起是包含背景图/滚动内容的 `layerBackdrop(backdrop)` 包装。真正接入时，**不要把整个 `Scaffold`（包括 bottomBar）挂成 captured layer**。

#### 必看的顶层约束

1. **采样层**：`LayerBackdrop` 只采样挂了 `Modifier.layerBackdrop(backdrop)` 的内容；`GlassNavigationBar(backdrop=…)` 必须是这个 capture 的兄弟/外层，而不是里层。若底栏位于 capture 内，rc06 会命中 `LayerBackdrop.shouldSkipSampling` 并打印 `Miuix: Skipping backdrop self-sampling...`，意思是你把采样对象变成了它自己，应当调整层级而不是忽略告警（`M/.../LayerBackdrop.kt:85-100`）。层级关系是：`[页面内容 Box → layerBackdrop(backdrop)]` **+** `[GlassNavigationBar(backdrop)]` 同级并后绘制/在 Scaffold bar 槽位。
2. **底栏置顶与内容延伸**：把底栏放 `Scaffold.bottomBar`，或在同一 `Box` 里放在 capture Box 之后并 `align(BottomCenter)`，都能让它成为上层。**底栏下方必须仍有可采样的内容**：demo 忽略了 `Scaffold` 的 `paddingValues`（`GlassNavigationBarDemo.kt:103-110`），正是为了让内容全屏延伸到底栏后面；若直接把 `innerPadding` 作为内容容器的整体 padding 裁掉底部，底栏后面只能采到背景纯色，玻璃效果会退化。真实页面只应把底部预留加到 LazyColumn 的 `contentPadding` / clearance（参考 `GlassPage.kt:535` 的 `contentPadding = pageContentPadding(innerPadding, padding)`，而不是把内容 Box 整体缩进去；当前 `AppRoot.kt` 也以 `LocalMiuixBottomClearance` 控制末尾留白）。
3. **底部 inset 的新行为（rc06）**：`GlassNavigationBar` 的 `defaultWindowInsetsPadding=true` 会以 `max(24.dp, navigationBars/displayCutout/captionBar bottom)` 作为底边距（`M/miuix-ui/.../internal/NavigationBarInsets.kt:26,36-57`，bar 在 `GlassNavigationBar.kt:346-351` 应用）；默认 `height=54.dp`，字号≥1.6 时标签用 16dp（`GlassNavigationBar.kt:129-158,258-260`）。全屏 shell 中如果自己又加一份 `navigationBarsPadding()`，会 double padding。要么信任默认，要么关闭默认并自行完整处理 inset。rc06 的固定式普通导航栏还会在底部 inset 很大时缩短 item 高度而保留完整安全区（notes 把 fixed/floating 统一处理）；`GlassNavigationBar` 是浮动胶囊，不要把它当成该 fixed item 高度规则的实现，也不要自己按旧截图硬编码高度。
4. **拖动/选中**：`GlassNavigationBar` 是受控组件：`selectedIndex` 只决定选中，`onSelect(index)` 仅在手指抬起得到最终 index 或键盘/无障碍激活时调用一次，取消手势不调用（KDoc `GlassNavigationBar.kt:205-208`；实现 `:388-464,587-608`）。按住拖动只是预览指示器（`pressedIndexState`），不要在 `onMove` 里频繁改导航栈；把 `onSelect` 接到 `navigateTopLevel` 即可。内部已经处理 RTL、按压/选中透明度和指示器边界。`items` 的元素用 `key(item)` 保持身份，且 `GlassNavigationItem` 的 `badge` 有状态时应像 demo 一样 `remember` 列表（KDoc 明确要求 keep item stable，`:113-115`）；否则 badge 状态可能丢失。空 `items` 直接不绘制（`:253`）。
5. **可见性**：隐藏时不要用 `if (show) GlassNavigationBar(...)` 把它直接移出组合；传入 `visible=false` 才会走缩放/淡出/模糊的退场并保留状态（参数说明 `:216-217`，实现 `:272-283`）。如果只追求立即消失也可条件移除，但 rc06 的失焦/收拢动画不会播放。当前工作树已采用 `visible = showBottomBar && isBottomBarVisible` 的常驻写法。
6. **降级**：`backdrop = null` 或 API < 33（`isRuntimeShaderSupported()` 为 false）时，bar 仍显示可读的 glass 外轮廓，但身体退为 `colorScheme.surfaceContainer` 不透明胶囊并保留设置的 shadow/edge stroke（`GlassNavigationBar.kt:368-383` + `GlassPanel.kt:44-52`）。`material` 参数在这种降级下被忽略。API<33 上也允许使用；需保留 §3.3 的 Manifest `overrideLibrary`，不要期待真实 blur/refraction。`LocalSquircleEnabled=false` 只关 squircle 外形，不是 blur 开关。
7. **预测性返回**：`GlassNavigationBar` 本身只处理 item 选择拖动，**不处理系统 predictive back**；不要在它上面找 `PredictiveBackHandler`。使用 `miuix-nav` 时由 `NavDisplay` 内置驱动；使用当前 AndroidX `NavHost` 时继续由现有 navigation 处理。项目 Manifest 已开 `enableOnBackInvokedCallback`，但这只是系统开关，不会改变底栏的 `onSelect` 行为。

### 6.2 miuix-nav：最小示例与注意点

**官方 demo**：`M/docs/demo/src/commonMain/kotlin/NavExpandDemo.kt`（132 行）适合看“内存栈 + 路由展开”：
- `:32-37` 导入 `top.yukonga.miuix.kmp.nav.core.{NavDisplay, NavKey, navBackStackOf}` 以及 `top.yukonga.miuix.kmp.nav.transition.{NavSwipeDirection, NavTransitions, navTransitionSource}`；
- `:44-46` `private data object ExpandDemoHome : NavKey` / `data class ExpandDemoDetail(val id:Int): NavKey`；
- `:50-53` `val stack = remember { navBackStackOf(ExpandDemoHome) }` + `NavDisplay(stack, transition = NavTransitions.expansion(containerColor)) { entry<ExpandDemoHome> {…}; entry<ExpandDemoDetail>(swipeDismiss = NavSwipeDirection.LeftToRight) { route -> … } }`；
- `:63-66` `Card(Modifier.navTransitionSource(route, CardDefaults.CornerRadius, sourceColor), onClick = { stack.add(route) })`；`swipeDismiss` 只在这个 entry 上显式开启，页面返回按钮用 `stack.removeLastOrNull()`（`:100-104`）。适合不是持久化导航的演示，因为内部 route 没有加 `@Serializable`。

**完整生产示例**：`M/example/shared/src/commonMain/kotlin/AppContent.kt`、`navigation/Route.kt`、`navigation/Navigator.kt`：
- `Route.kt:10-48`：`@Serializable sealed interface Route : NavKey`，每个 `data object/data class` 都标 `@Serializable`（Main、Component、ExpansionDetail…）。
- `AppContent.kt:210-211`：`val backStack = rememberNavBackStack<Route>(Route.Main)` + `val navigator = remember { Navigator(backStack) }`；类型参数**显式写父接口 `Route`**，不要写具体首页类型，否则保存不了 sealed 子类。
- `AppContent.kt:436-446`：`NavDisplay(backStack=…, onBack = { navigator.pop() }, transition=…, effects=…) { entry<Route.Main>(swipeDismiss=…) {…} … }`；`Navigator.kt:13-48` 的 `push` 对重复 key 做去重，并实现 `pop/replace/popUntil`（`NavController.kt:21-54` 也有相同操作）。`MainScreenBackHandler`（`AppContent.kt:1087-1105`）只在一级 main 栈根、主 pager 不在首页时接管一次返回，示范了“先给 NavDisplay 处理导航栈，根页面再处理页面内部 back”的分层。

关键 API（全部在 rc06 源码）：

- `NavKey` 是标记接口；`@Serializable` 是 `rememberNavBackStack` 持久化的硬要求，非 serializable 会在第一次 composition 就抛 `SerializationException`（`M/miuix-nav/src/commonMain/kotlin/top/yukonga/miuix/kmp/nav/core/NavKey.kt:8-26`）。`navBackStackOf(...)` 仅内存、无该要求（`NavBackStack.kt:28`）；`rememberNavBackStack<T>(...)` 内用 `rememberSaveable` 和捕获的 `KSerializer<List<T>>`（`:58-73`）。
- `NavBackStack = SnapshotStateList<NavKey>`（typealias，`NavBackStack.kt:23`）；可 `add/removeLastOrNull`，也可用 `rememberNavController<T>(...)` + `NavController.push/pop/replace/popUntil`（`NavController.kt:21-54,76`）。
- `NavDisplay(backStack: NavBackStack, modifier, onBack = { backStack.removeLastOrNull() }, transition = NavTransitions.MiuixDefault, effects = NavDisplayEffects(), content: NavEntryBuilder.() -> Unit)`（`NavDisplay.kt:1111-1123`）；另有 `NavDisplay(navController, …)`（`:1144-1159`）。`entry<T: NavKey>(transition=…, swipeDismiss=…, contentKey=…, content=…)`（`:150-162`）。
- 默认转场 `NavTransitions.MiuixDefault`、`Modal`、`None`、`Expansion`/`expansion()`（`M/.../nav/transition/NavTransitions.kt:32-131`）。`NavDisplayEffects(enableCornerClip=true, cornerClipRadius=0.dp, dimAmount=0.5f, blockInputDuringTransition=false, backdropColor=Color.Unspecified)`（`NavDisplayEffects.kt:65-71`）；0.9.4 notes 明确默认“转场期间阻断输入”现在是 **off**。
- **预测性返回**：`NavDisplay` 在 `backStack.size > 1` 时自动接入内部 `PredictiveBackHandlerWithSessions`（`NavDisplay.kt:515-612`）；手势期间将 `animatedTop` 与手势进度 1:1 驱动，提交时调用你的 `onBack`，取消时弹回。你只需提供正确的 `onBack`（默认 pop）；不要在 `onBack` 之外再手写系统 back handler 并重复 pop，也不要因为自己用 `entry(swipeDismiss=…)` 就再叠加一个 `predictiveBackHandler`。当栈只剩 1 个（根）时，`NavDisplay` 不抢系统返回，根页面的 pager/抽屉逻辑可像 `MainScreenBackHandler` 那样另行接管。
- **边缘滑动关闭是 opt-in**：所有内置 transition preset 的 `dismissDirection` 默认 `NavSwipeDirection.None`（`M/.../nav/transition/NavTransition.kt:88-95`；`NavTransitions.kt:85-131`）。要滑动返回，`entry(swipeDismiss=NavSwipeDirection.LeftToRight)`，模态/底部页通常 `TopToBottom`；也可给 `NavTransition` 全局指定 `dismissDirection`。`entry` 的值覆盖全局；`None` 可显式禁用。`NavSwipeDirection` 枚举见 `NavTransition.kt:24` 起。
- **不是 AndroidX 的 NavHost**：不要传 route 字符串、不要用 `composable("route")`、不要拿 `androidx.navigation.NavController` 直接当参数。当前项目的 `AppRoot.kt` 目前使用 AndroidX Navigation Compose；若迁移，需要另建 `@Serializable` route 树、用 `NavDisplay` 的 `entry<T>` 重写所有 `composable` 注册，并改调用 `navigator.push`/`pop`。当前已具备 Kotlin serialization 插件（`app/build.gradle.kts:3-9`）和 `kotlinx-serialization` 依赖，但这不等于已有 `miuix-nav` 依赖；要采用需在 catalog 新加 `miuix-nav`，且删除不必要的 AndroidX navigation3 依赖（本来也没有声明 navigation3）。
- **重复 key**：`NavDisplay` 对相同 `contentKey` 的重复活实例会报错；官方示例 `Navigator.push` 只有在 `key !in backStack` 时才 `add`（`example/.../navigator/Navigator.kt:16-21`）。如果业务允许同一页面多实例，route 应用带唯一 id 的 data class，不要用同值 data object。

### 6.3 miuix-icons-symbol：实际符号与导入方式

- 模块内 580 个 `*.kt` 文件均定义 `val MiuixIcons.Symbol.<Name>: VariableSymbol`（`M/miuix-icons-symbol/src/commonMain/kotlin/top/yukonga/miuix/kmp/icon/symbol/`；统计口径：`grep -RIl 'val MiuixIcons.Symbol.'` 得 580）。`MiuixIcons.Symbol` 在 `M/miuix-core/.../icon/MiuixIcons.kt:6-11`，符号本身是扩展 property，不在 `MiuixIcons` 对象里硬编码。
- **必须同时导入 property**：示例 `IconDemo.kt:21-26` 先 `import ...icon.MiuixIcons`，再 `import ...icon.symbol.Contacts` 等每个 symbol，然后才可写 `MiuixIcons.Symbol.Contacts`。在项目里用通配 `import top.yukonga.miuix.kmp.icon.symbol.*` 是合规的（当前 `MiuixSymbols.kt:4-6` 就是这种写法，并额外导入 `top.yukonga.miuix.kmp.symbol.toImageVector`）。只 import `MiuixIcons` 而不 import symbol 名会解析不到扩展属性。
- 两种 API：
  - `MiuixIcons.Symbol.X.toImageVector(weight = …, defaultSize = …)`：`VariableSymbol.toImageVector` 在 `M/.../symbol/Symbol.kt:155-178`，返回静态 `ImageVector` 快照；适合 `GlassNavigationItem.icon`、`NavigationBarItem.icon`、`Icon(imageVector=…)` 这些只收 `ImageVector` 的 API。按需 `remember`/缓存结果，不要在每次 recomposition 重算（demo 把 `GlassNavigationItem` 放在 `remember {}` 中，`GlassNavigationBarDemo.kt:42-48`；`GlassNavigationItem.icon` 要求 `ImageVector`）。
  - `rememberSymbolPainter(MiuixIcons.Symbol.X, weight = …)`：在 `M/.../symbol/VariableSymbolPainter.kt:99-140`，可直接给 `Icon(painter=…)`；有静态 weight 和 `() -> Float` 动态 weight 重载，可做连续字重/动画而不重建 Path。`IconDemo.kt:51-68` 示范了 `rememberSymbolPainter` + `MiuixTheme.colorScheme` tint 的写法。该 Painter 遵循 Compose 的 `tint`（`ColorFilter`）和 `alpha`（`VariableSymbolPainter.kt:33-81`），没有 `overrideColor` 参数。
- 字重：不要再用旧 `MiuixIcons.Light/Regular/Heavy` 四档（旧 `M0/miuix-core/.../icon/MiuixIcons.kt:6-11` 有 Basic/Light/Regular/Heavy 对象；旧 example `Back` 有各重量 `ImageVector`）。rc06 使用 `MiuixIcons.Symbol.Back` 一个符号 + `weight` 连续值；常用预设 `SymbolWeights.Light=250f`、`Regular=330f`、`Medium=430f`、`Demibold=500f`（`VariableSymbol.kt:15-24`）。默认重量为 `defaultWeight`（Back 看不到显式设置时，`VariableSymbol` 默认 `SymbolWeights.Regular=330f`，见 `VariableSymbol.kt:61-84`）。
- 示例：`GlassNavigationBarDemo.kt:31-36,44-46` 展示 `VerticalSplit`/`Contacts`/`Settings`/`Search`；`IconDemo.kt:51-68` 展示 `Contacts/Settings/Edit/Rename` 的 painter；`NavExpandDemo.kt` 使用普通 Compose 形状无 icon。项目 `MiuixSymbols.kt:18-133` 已有从 Material icon 名到 `MiuixIcons.Symbol.*.toImageVector()` 的名称映射，`GlassNavigationBar` 包装可直接复用；它的 `symbolCache` 是不带同步的 mutableMap（`:138`），如只在主线程组合期访问可接受，不要在后台并发写。
- **重命名/删名清单**（见 §5.9）：rc04 的两个重复词改名与 rc05 的 `AddWithCircleBottom` 删除；如果引用 `MiuixIcons.Glass.*`，该图标集随 `miuix-glass-icons` 在 rc03 已移除，最终应全部改用 `MiuixIcons.Symbol.*`。旧 `miuix-icons` 的 155 个源码文件与 rc06 的 580 个 symbol 也不是一一对应；本项目用语义映射覆盖缺口（`MiuixSymbols.kt` 注释 `:8-16`、缺失时回退旧 Material `icon` `:133`），迁移时应逐项 search 最终 symbol 名，不要只看旧 icon 文件名。

## 7. 给 blyy 的实施检查表（研究结论，不含源码改动）

1. **不要改回/新增** `miuix-shapes`、`miuix-icons`、`miuix-glass-icons`、`miuix-shader`；rc06 应只有 5 个直接模块加按需 `miuix-nav`，全部 0.9.5-rc06。
2. **保留** `app/src/main/AndroidManifest.xml:4-7` 的 `uses-sdk tools:overrideLibrary="top.yukonga.miuix.kmp.blur"`；不要把 app minSdk 升到 33 当“解决办法”（会丢掉 24–32 的现有用户）。低版本由 `isRuntimeShaderSupported`/`glassPanel` fallback 保证显示，但视觉是清晰的 surfaceContainer。
3. **工具链别降级**：compileSdk 37.2、Kotlin 2.5.0、JDK21、Gradle9.9.3；targetSdk 35 可继续保持。Miuix AAR 所需 compileSdk 来自 AAR metadata，与项目配置一致。
4. **Theme**：`Theme.kt` 里保留了“Miuix 0.9.0”历史注释（`:208,272`）但实际 catalog 已是 rc06；这不是运行版本。若追加 `smoothRounding=false` 旧参数会编译失败，改 `LocalSquircleEnabled`。Monet 分支默认开启；升级后预期图片/颜色整体变化与 rc05 配色映射一致，不能只按旧截图做逐像素对比。
5. **底栏**：`GlassNavigationBar` 必须拿到真实的内容录制层 `Backdrop`；capture Box 与 bar 是兄弟，内容延伸到胶囊下，底栏用 `visible` 隐藏而不是 `if` 移除（除非接受无动画）；全屏时保留默认 insets，勿 double padding。审计时的工作树 `AppRoot.kt` 约 `:1269-1310` 正按“capture Box 后置 bar overlay + LocalMiuixBottomClearance”实现，符合 rc06 的层级方向；若继续迭代，确保不要将 bar 再包进 `.layerBackdrop(backdrop)`，且 capture root 保留不透明背景。
6. **图标**：对 `GlassNavigationItem` 使用缓存的 `ImageVector`（`.toImageVector()`）；对可动画/可调字重的普通 Icon 优先 `rememberSymbolPainter`；任何 symbol 引用都要有对应的 `icon.symbol.<Name>` import。迁移前检查 §5.9 改名和 `Glass` 图标集删除。
7. **导航**：当前 AndroidX Navigation Compose 正常运行不代表要迁移到 `miuix-nav`。只有要做官方路由展开/统一预测性返回/连续栈动画时才加 `miuix-nav:0.9.5-rc06`；届时按 `AppContent.kt` 的 `@Serializable Route : NavKey` + `rememberNavBackStack<Route>` + `NavDisplay { entry<T> }` 重写，边缘滑动是 opt-in，预测性返回由 `NavDisplay` 自动接管（仅 `backStack.size>1`）。
8. **不要以“无编译错”当作无回归**：按 §5.2–5.8 重点回归模糊半径（dp vs px、max100）、Snackbar 默认、TabRow 新描边/吸附、Monet 色板、squircle 圆角/按压反馈、下拉/导航栏参数顺序、Dialog 32dp 圆角。若有任何 `make`/Gradle 验证环节，需在可运行环境中实际构建与真机/模拟器截图比对；本次审计未构建。

## 8. 主要来源索引

- GitHub Releases（逐版；已读取全部目标 notes）：从 0.9.1 到 rc06 的 15 个链接见 §2 表。
- GitHub tag ref：<https://api.github.com/repos/compose-miuix-ui/miuix/git/ref/tags/v0.9.5-rc06>；固定源码树：<https://github.com/compose-miuix-ui/miuix/tree/5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e>。
- GlassNavigationBar 源：<https://github.com/compose-miuix-ui/miuix/blob/5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e/miuix-glass/src/commonMain/kotlin/top/yukonga/miuix/kmp/glass/GlassNavigationBar.kt>；GlassPanel：<https://github.com/compose-miuix-ui/miuix/blob/5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e/miuix-glass/src/commonMain/kotlin/top/yukonga/miuix/kmp/glass/GlassPanel.kt>；LayerBackdrop：<https://github.com/compose-miuix-ui/miuix/blob/5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e/miuix-blur/src/commonMain/kotlin/top/yukonga/miuix/kmp/blur/LayerBackdrop.kt>。
- nav 源：<https://github.com/compose-miuix-ui/miuix/blob/5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e/miuix-nav/src/commonMain/kotlin/top/yukonga/miuix/kmp/nav/core/NavDisplay.kt>；`NavBackStack.kt`、`NavKey.kt` 同目录。
- icon 源：<https://github.com/compose-miuix-ui/miuix/tree/5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e/miuix-icons-symbol/src/commonMain/kotlin/top/yukonga/miuix/kmp/icon/symbol>；核心 API：<https://github.com/compose-miuix-ui/miuix/blob/5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e/miuix-icons-symbol/src/commonMain/kotlin/top/yukonga/miuix/kmp/symbol/Symbol.kt>。
- 主题/颜色：<https://github.com/compose-miuix-ui/miuix/blob/5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp/theme/ThemeController.kt>；`MonetMapping.kt`、`DynamicColors.android.kt` 同目录或 androidMain。
- 项目文件：`gradle/libs.versions.toml`、`app/build.gradle.kts`、`app/src/main/AndroidManifest.xml`、`app/src/main/java/com/azurlane/blyy/ui/theme/Theme.kt`、`app/src/main/java/com/azurlane/blyy/ui/miuix/MiuixComponents.kt`、`app/src/main/java/com/azurlane/blyy/ui/miuix/MiuixSymbols.kt`、`app/src/main/java/com/azurlane/blyy/ui/miuix/MiuixAdapters.kt`（均为当前工作树路径；工作树中其他 agent 的未提交改动不改变 rc06 的库 API 结论）。
