# blyy Miuix 第三套主题与 UI/UX 优化交付记录

> 状态口径：本文件只把**实际编译、安装、截图检查过**的内容标为“已完成”；未走到的路由、状态和只做静态分析的条目统一放在第 10 节，不写成已完成。
>
> 设备：`adb -s 127.0.0.1:5559`（`adb connect 127.0.0.1:5559` 后可见；全程使用 `-s` 指定，未操作另一台设备）。最终验证版本：`com.azurlane.blyy` 3.2.0 debug，签名未变，安装方式为 `adb install -r`，未清除应用数据。

## 1. 交付摘要

- ✅ 新增第三套主题 `UiStyle.MIUIX`，与 `COMMAND_CENTER`、`CLASSIC` 共用 ViewModel、DataStore、导航和业务代码；仅在 UI 层分流。
- ✅ 固定 Miuix **0.9.0**（`miuix-ui` / `miuix-preference` / `miuix-icons`）。没有升级 Kotlin/AGP；仅将 `compileSdk` 从 36 提到 37（`targetSdk` 仍为 35）。依赖树复核见第 8.1 节。
- ✅ Miuix 根壳改为官方 `Scaffold + NavigationBar + SmallTopAppBar`：三入口底栏（后宅 / 船坞 / 菜单），原左抽屉在 Miuix 下改为 `OverlayBottomSheet` 分组菜单；弹层全部在根 `Scaffold` 的覆盖层宿主内由 `show` 驱动。
- ✅ 主题切换与持久化：旧主题设置页新增“Miuix 主题”入口；Miuix 设置页可在三套主题间切换，并提供“跟随系统 / 浅色 / 深色”三态与 Monet 开关。实测重启后保持；切换不丢业务数据。切换瞬间 NavHost 回到 `home`（Composition 子树切换导致），已在限制中说明。
- ✅ 公共适配层：60 个文件、381 处 Material3 基础组件 import 改由 `ui/miuix/MiuixAdapters.kt` 按 `LocalUiStyle` 分发；旧两套主题继续渲染原 Material3 实现，Miuix 分支渲染 Miuix 组件或 Miuix 风格自封装。
- ✅ 完成代表性页面重构：首页、船坞页、设置页、啾信会话列表/空聊天/顶栏、验证对话框/底部面板、语音播放条；其余页面通过适配层与 `MaterialTheme`→Miuix 颜色/字级桥接获得统一主题。
- ✅ 实机回归（4 个旧主题象限各抽 6 条路由做定量对比，共 42 张回归重拍，另保留完整基线 137 张）：除设置页新增入口行、动态题面/时间等动态内容外，旧两套主题与基线保持像素级一致或差异极小。数值见第 8.3 节。
- ✅ **路由族截图矩阵 40/40 已补齐**：Miuix 浅色默认字号 40/40、深色默认字号 40/40、浅色 1.3× 40/40、深色 1.3× 40/40；四套总览联系表已逐张检查（见第 9 节）。其中 `gameimport/view` 与 `live2d/view` 只覆盖“资源/模型不存在”错误态，学生/星原参数页用占位链接覆盖了加载/错误态，真实在线成功态仍需按第 10 节说明另行验证。
- ⚠️ **尚未覆盖真实在线数据的全部状态**：部分二级页面仍是“旧布局 + Miuix 组件/调色/字级适配”，不是逐页重新排版的设计稿；AI 成功对话、Shizuku 导入成功、真实 Live2D/Spine 查看器、TalkBack/IME/release 等仍未验证，详见第 10 节。

## 2. 技术栈与兼容性决策

### 2.1 现状技术栈

| 维度 | 结论 | 证据 |
|---|---|---|
| UI | 单 Activity、Jetpack Compose；存在 XML 资源/主题但与页面无关；无 View 页面 | `MainActivity.kt`、`AppRoot.kt`、`app/src/main/res/layout` 仅旧资源 |
| Kotlin / AGP / Gradle | AGP **9.1.1**（内置 Kotlin 编译器 2.2.10）、Gradle wrapper **9.8.0**；`libs.versions.toml` 中 compose-compiler 2.1.10，但实际由 AGP 内置 Kotlin 2.2.10 编译 | `gradle/libs.versions.toml`、`gradle/wrapper/gradle-wrapper.properties`、`:app:dependencies` |
| Compose / Material3 | Compose BOM 2026.02.00；改造前 runtime/ui/foundation **1.10.3**、material3 **1.4.0**；改造后 Compose 1.10.5、material3 1.4.0 | `.work_tmp/deps_before.txt` / `deps_after.txt` |
| SDK | minSdk **24**、targetSdk **35**；改造前 compileSdk 36 → 改造后 **37**（Miuix 0.9.0 AAR 元数据硬性要求） | `app/build.gradle.kts` |
| 导航 | Navigation-Compose 2.9.7，单 `NavHost`，40 条 `composable` 路由；无 dialog/bottomSheet 目的地，弹层均为页面内状态 | `ui/AppRoot.kt`、`docs/miuix/inventory.md §1.2` |
| 架构 | Hilt + MVVM（StateFlow）+ Room + DataStore + Coil；`ui/theme` 中有 `AppColors/AppTypography/AppSpacing` 和 `LocalUiStyle/LocalIsDark/LocalIsWatch/LocalSemanticColors` | `ui/theme/*` |
| 旧主题切换 | `UiStyle { COMMAND_CENTER, CLASSIC }` 存 DataStore `ui_style`；`BlyyTheme` 包 `MaterialTheme`；深浅靠 `force_dark_theme` 布尔 + 系统深色；动态取色靠 `dynamic_color_enabled` 布尔 | `UiStyle.kt`、`Theme.kt`、`PlayerSettingsDataStore.kt`、`MainActivity.kt` |

### 2.2 为什么固定 0.9.0 而不是 0.9.5-rc06

用隔离工程 `.work_tmp/compat`（不改本项目依赖）验证了当前 AGP/Gradle 对 Miuix 的编译能力：

| 版本 | 编译探针/依赖结论 | 选用 |
|---|---|---|
| **0.9.0** | Kotlin metadata **2.3.0**，项目内置 Kotlin 2.2.10 可读取；依赖 JetBrains Compose foundation **1.10.3**，与项目原本的 1.10.3 同代；探针 `BUILD SUCCESSFUL` | ✅ **固定为此版** |
| 0.9.1 | 可编译，但把 foundation 抬到 1.11.0，旧主题被动升级面更大 | 未选 |
| 0.9.2 / 0.9.3 / 0.9.4 | POM 为 Kotlin 2.4.x，metadata 高于当前编译器上限（2.3.0） | 不可用 |
| 0.9.5-rc06 | 探针报 `metadata is 2.5.0, expected 2.2.0`（`miuix-core/ui/preference/icons` 全部不兼容）；升级到 Kotlin 2.5 / CMP 1.13 属于重大工具链升级 | 未选，不触发大版本升级门禁 |

**版本与源码证据**：`gradle/libs.versions.toml` 中 `miuix = "0.9.0"`；上游 tag `v0.9.0` 源码解压在 `.work_tmp/miuix090`（不提交），规范与路径/行号见 `docs/miuix/design-spec.md`。0.9.0 的模块名与 API 同 rc06 有差异（如 `miuix-icons` 而非 `miuix-icons-symbol`、无 `MiuixIcons.Symbol`、`miuix-blur/glass/nav` 不存在），本实现全部按 0.9.0 源码编写，未引用 rc06 API。

**兼容性代价**：

1. Miuix 0.9.0 AAR 要求 `compileSdk >= 37`；项目从 36 提到 37，使用已安装的 `android-37.0` 平台，`targetSdk` 仍是 35，不改变运行时 API 契约。不属于大版本工具链升级，故未停下等待确认。
2. Miuix 0.9.0 把项目 Compose runtime/ui/foundation/animation 从 1.10.3 被动解析到 **1.10.5**（patch），`kotlin-stdlib` 从 2.3.0 到 2.3.20；Material3 保持 1.4.0。已按“依赖被动升级后重截图对照”要求做四象限回归（第 8.3 节）。

## 3. 工作清单与进度

| 阶段 | 事项 | 状态 | 说明 |
|---|---|---|---|
| 第一 | 技术栈/导航/主题机制盘点 | ✅ | 见第 2 节 |
| 第一 | 全量页面、弹层、菜单、Toast/Snackbar、启动页、小组件、状态清单 | ✅ | `docs/miuix/inventory.md`（40 路由、58 模态调用点、87 处 Toast、30 个组件文件、28 条诊断） |
| 第一 | 引入依赖前截旧两套主题基线（浅/深） | ✅（部分路由） | `docs/miuix/baseline/` 137 张；28 条安全路由 ×4 象限 + 参数路由/错误态；未含需真实数据的查看器路由，见第 9 节 |
| 第二 | 阅读 0.9.0 README/docs/example/源码并整理规范、映射 | ✅ | `docs/miuix/design-spec.md`（585 行，293 处路径/行号核对） |
| 第三 | 逐页 UI/UX 静态诊断 | ✅ | `docs/miuix/inventory.md §7`（UX-01～28）；修复项见第 7 节 |
| 第四 | 主题定义、三主题切换与持久化 | ✅ | `UiStyle.MIUIX`、`MiuixAppearanceMode`、DataStore key `miuix_appearance_mode` |
| 第四 | 公共组件适配/重构 | ✅（Miuix 分支） | `MiuixAdapters.kt`、`MiuixComponents.kt` 及共享 `Blyy*` 的 MIUIX 分支 |
| 第四 | 代表页面（首页/设置/船坞）实机确认 | ✅ | 浅/深/Monet/切主题/1.3× 截图与 logcat 检查 |
| 第四 | 其余页面走查与修正 | ✅ 路由族覆盖；⚠️ 真实状态部分 | 浅色/深色默认与 1.3× 均为 40/40 路由族截图；缺真实在线/权限成功态；部分页面仅主题化未重新排版 |
| 验收 | debug 编译/安装/无崩溃走查 | ✅（已走查范围） | `assembleDebug` 多次成功；最终 logcat 无应用 FATAL；未跑 release/R8 |
| 验收 | 1.3× 字体全页面无截断/重叠 | ✅ 已走查范围 / ⚠️ 状态有限 | 1.3× 浅/深各 40/40 路由族截图与两套 40 张联系表逐张检查；已覆盖状态未见控件重叠/按钮裁切，滚动视口外内容按正常滚动处理；真实在线成功态未覆盖 |
| 验收 | Miuix UI 层无硬编码颜色 | ✅（新增层） | `ui/miuix/*` 与 `MiuixSettingsScreen.kt` 无 `Color(0x...)`；唯一命中是 `MiuixComponents.kt` 注释；`Theme.kt` 的新分支只取 Miuix 角色 |

## 4. 现状清单摘要

完整清单见 `docs/miuix/inventory.md`，这里只列影响实现的要点：

- **40 条路由**：主 Tab `home/gallery`；档案详情 `voice/…`、`gallery/{shipName}`、`student_*`、`azur_*`、`ship_detail/…`；游戏化 `guess_*`、`my_scores`；秘书舰 5 页 + SD 资源库；Live2D 库/查看器；游戏资源导入/查看器；啾信 4 页；工具页 About/Settings/Backup/AppIcon/ImageCropper/Assistant*/Watermark*/Birthday。
- **模态**：统一封装 `BlyyConfirmDialog` 18、`BlyyFormDialog` 15、`BlyyBottomSheet` 13；直接 `ModalBottomSheet` 9（Live2D/游戏导入/水印/语音播放器/设置归档等）；直接 `androidx.compose.ui.window.Dialog` 3（Juus 部分面板）。统一封装调用点在 Miuix 下进入 `OverlayDialog` / `OverlayBottomSheet`；直接 `ModalBottomSheet` 经适配层 `BlyyModalBottomSheet` 进入同一宿主。
- **反馈**：Toast 87 处/22 文件；`BlyySnackbarHost` 封装 + WatermarkEditor 原生 SnackbarHost；Media3 前台通知、悬浮窗、3 个 Glance 小组件、启动页继续沿用原业务/系统实现。
- **已有状态**：加载/空/错误/禁用均有，但分散；本次未改业务状态机，只在 Miuix 分支统一了公共 `BlyyLoadingState / BlyyEmptyState / BlyyErrorState / BlyyStateScaffold` 的样式与部分页面外壳。

## 5. Miuix 0.9.0 设计规范摘要

完整表与 0.9.0 源码行号见 `docs/miuix/design-spec.md`。实现采用的核心约束：

| 主题项 | 采用规则 | 0.9.0 依据/落地 |
|---|---|---|
| 颜色 | 静态用官方 `lightColorScheme()` / `darkColorScheme()`；动态取色用 `ThemeController` 的 `MonetLight/MonetDark` 且 `keyColor=null`（系统壁纸），API<31 或关闭开关时回 Light/Dark | `theme/ThemeController.kt`、`theme/Colors.kt`；`ui/theme/Theme.kt` |
| 页面/卡片底色 | 页面/顶栏/底栏用 `surface`（静态亮 #F7F7F7、静态暗 #000），卡片用 `surfaceContainer`（静态亮 #FFF、静态暗 #242424），确保静态配色下也有分组层次 | `Colors.kt`；`MiuixComponents.kt` 的 `MiuixScreenBackground/MiuixTopBar` |
| 字体层级 | `title1 32 / title2 24 / title3 20 / title4 18 / body1 16 / body2 14 / footnote1 13 / footnote2 11 / main 17 / button 17`；旧字号按相近档映射到 Miuix textStyles，行高/字距取 Miuix | `theme/TextStyles.kt`；`MiuixAdapters.kt miuixTextStyle` |
| 圆角/间距 | 卡片 16dp、顶栏/底栏 48dp 触控、大按钮圆角 16dp、弹层 24dp（`OverlayBottomSheet` 0.9.0 默认 28dp，本实现统一设 24dp 对齐页面卡片语言）、页面左右 12dp 组边距、组间 12dp | `basic/Card.kt`、`basic/Button.kt`、`overlay/OverlayBottomSheet.kt`；`MiuixComponents.kt` |
| 分组设置 | `SmallTitle` 在 `Card` 外；`Card` 内用 `SwitchPreference / ArrowPreference / RadioButtonPreference / OverlayDropdownPreference / BasicComponent`；一卡多行，不再「每行一张卡」 | `example/.../SettingsPage.kt`、`miuix-preference/...`；`MiuixSettingsScreen.kt`、`MiuixSectionPanel` |
| 顶栏/底栏/insets | 每页 `SmallTopAppBar`（含状态栏安全区、背景延伸到状态栏）；根 `Scaffold` `contentWindowInsets=0` 只负责底栏占位；底栏 `NavigationBar` 自带导航栏 inset；`Overlay*` 只在根 `Scaffold` 内组合 | `basic/Scaffold.kt`、`basic/TopAppBar.kt`、`basic/NavigationBar.kt`；`AppRoot.kt`、`MiuixComponents.kt` |
| 弹层 | `OverlayDialog(show=…)` / `OverlayBottomSheet(show=…)` 始终以 boolean 驱动，关闭用 `onDismissRequest → show=false → onDismissFinished` 触发回调；不把 `Overlay*` 包进 `if(show)` | `overlay/OverlayDialog.kt`、`overlay/OverlayBottomSheet.kt`；`BlyyDialog.kt`、`MiuixAdapters.kt`、`MiuixComponents.kt` |
| 按压/动效 | 使用 Miuix `MiuixIndication`、`Button`/`Card` 的 Sink 反馈、`MiuixIndication` 替代旧自定义组件的 Material ripple（`blyyRipple` 在 MIUIX 返回 `LocalIndication.current`）；首页 Miuix 去掉旧 AGSL 流体/粒子常驻动画，列表卡用 `decorativeAnimation=false` | `utils/MiuixIndication.kt`、`utils/PressFeedback.kt`；`MiuixAdapters.kt`、`MiuixHomeScreen.kt` |

## 6. 现有组件 → Miuix 0.9.0 映射

（详细全表见 `docs/miuix/design-spec.md §7`；以下为实现实际使用的映射。）

| 现有组件/API | Miuix 0.9.0 实现 | 说明 |
|---|---|---|
| `BlyyScreenScaffold` / 根壳 | `MiuixScreenBackground` + `SmallTopAppBar` + 根 `Scaffold` / `NavigationBar` | insets 由顶栏/底栏处理，根内容不重复 |
| `BlyyTopBar` | `SmallTopAppBar(title, subtitle, navigationIcon, actions)` | 返回/菜单按钮补 48dp；标题居中 |
| `ModernNavigationBar` | `NavigationBar + NavigationBarItem`（后宅/船坞/菜单） | Miuix 下多一个“菜单”入口；旧壳保留 |
| `ModernDrawerSheet` | `OverlayBottomSheet + SmallTitle + Card + BasicComponent` | 共用 `drawerMenuItems()` 数据，不复制菜单定义 |
| `BlyyPanel` / `BlyyCard` | `Surface(shape=16dp, color=surfaceContainer)` / `Card(cornerRadius=16dp, insideMargin)` | 去 HUD 渐变/描边/切角 |
| `BlyyButton` / `BlyyPrimaryButton` / `BlyySecondaryButton` | `Button(buttonColorsPrimary / secondaryContainer, minHeight=48dp, cornerRadius=16dp)` | 文本溢出省略；保留 enabled |
| Material `Button` / `TextButton` / `FilledTonalButton` / `OutlinedButton` | 适配层 `BlyyButton…` → Miuix `Button` | Miuix `TextButton` 仅支持 String，不支持带图标的任意内容；用透明底 `Button` 封装 |
| `IconButton` / `Icon` | Miuix `IconButton`（最小 48dp）/ `Icon` | 图标资产仍用现有 `ImageVector`；Miuix 扩展图标用于返回/菜单/搜索/筛选等 Chrome |
| `Text` | `MiuixText` + `miuixTextStyle/miuixTone` | 保留 maxLines/overflow/对齐；语义色从旧角色映射到 Miuix 当前角色 |
| `Surface` / `Card` | Miuix `Surface` / `Card` | 旧主题仍走 Material3；原 alpha 保留 |
| `Switch` / `Checkbox` / `Slider` | Miuix `Switch` / `Checkbox` / `Slider` | 忽略旧 `SwitchDefaults` 等颜色，统一 Miuix 配色 |
| `CircularProgressIndicator` / `LinearProgressIndicator` | Miuix 同名组件 | 进度/不确定态按 overload 分发 |
| `FilterChip` / `AssistChip` | 自封装 `Surface + Row` 胶囊（48dp 最小高度） | 0.9.0 无 Chip 组件；颜色用 `primary/onPrimary` 或 `surfaceContainerHigh/onSurface` |
| `DropdownMenu` / `DropdownMenuItem` | `OverlayListPopup` + `Surface` + `BasicComponent` | 0.9.0 菜单 API 与 rc06 不同；文字槽位用 composable lambda |
| `AlertDialog` / `BlyyConfirmDialog` / `BlyyFormDialog` / `BlyyDialog` / `BlyyBottomSheet` | `OverlayDialog` / `OverlayBottomSheet` | 统一标题/正文/48dp 按钮；FormDialog 内容区 `heightIn(max=140dp).verticalScroll`，按钮固定底部防横屏裁切 |
| `ModalBottomSheet`（直接调用） | `BlyyModalBottomSheet` 适配层 → `OverlayBottomSheet` | 原 `sheetState` 旧主题沿用；Miuix 不创建 Material 弹层 |
| `OutlinedTextField` / `StableOutlinedTextField` / `BlyyTextField` | `BlyyTextField` 在 Miuix 用官方 `TextField`；带 composable 插槽的 `OutlinedTextField` 用 `BasicTextField + Miuix Surface/颜色/字级/12dp 圆角` 自封装 | 官方 0.9.0 TextField 无 composable label/placeholder 槽；自封装在 `BlyyOutlinedTextField` |
| `SnackbarHost` / `BlyySnackbarHost` | 保留 Material `SnackbarHostState` 作为状态载体，Miuix 分支用 `MiuixSurface` 自绘 Snackbar + 定时/动作分发 | 仅状态类复用，不渲染 Material 组件 |
| `TabRow`（`BlyyTabRow` / 画廊档案切换） | `TabRow(tabs, selectedTabIndex, onTabSelected)` | Miuix 0.9.0 TabRow 只接收 `List<String>` |
| 分段控件 `BlyySegmentedControl` | 自封装 `Surface + Row`（48dp 高、primary 选中、12dp 圆角） | 0.9.0 无 SegmentedButton |
| `BlyySearchBar` / 画廊搜索 | `MiuixSearchBar`（`Surface + BasicTextField + IconButton`） | 建议/历史在 Miuix 画廊搜索框中按文本实时展示建议列表 |
| `BlyySettingsRow` / `BlyyListItem` | `SwitchPreference` / `BasicComponent`（组内无重复卡片；`LocalMiuixGrouped`） | 行高≥56dp，图标徽章 36dp/圆角 11dp |
| 空/错/载/成功 | `MiuixEmptyState / MiuixErrorState / MiuixLoadingState` | 使用 Miuix 图标、颜色、圆角与 48dp 按钮 |
| 自定义领域组件（ShipCard、语音播放条、头像/立绘、Live2D/Spine、聊天气泡等） | 保留自绘；Miuix 下通过颜色桥接/局部改成 `surfaceContainer` 等 | 0.9.0 无对应组件；详见第 10 节未完全重构项 |

## 7. UI/UX 诊断与处理结果

### 7.1 本次已修复/改善（Miuix 主题内，不改变旧主题行为）

| 编号 | 位置/问题 | 处理 |
|---|---|---|
| M-01 | 原抽屉只能从左边缘滑出，且 Home 顶栏菜单入口在船坞页不可达 | Miuix 底栏改为后宅/船坞/菜单两项+菜单入口；菜单用分组 `OverlayBottomSheet`，从首页和船坞都可达 |
| M-02 | 原顶栏未统一消费状态栏 inset；全屏/切页时易与系统栏重叠（inventory UX-01） | Miuix 每页 `SmallTopAppBar` 负责状态栏；根 Scaffold 清零 inset，避免重复；`BlyyScreenScaffold` 不再手动 `statusBarsPadding` |
| M-03 | 旧 Home/Gallery 网格被底栏遮挡（inventory UX-02 / 旧审计 P1-01、P2-07） | 根 Scaffold 用 `innerPadding` 为底栏预留高度；Miuix Gallery 底 padding 8dp；Home 空态/CTA 在底栏上方完整可见 |
| M-04 | 旧设置页 HUD 多卡片、主题选择只有二选一开关 | Miuix 设置页重排为 `SmallTitle + 分组 Card + Preference`；三主题单选 + 三态深浅色下拉 + Monet/Switch；48dp 触控；1.3× 自动换行 |
| M-05 | 旧 10～12sp 文案在 Miuix 中对比/层级弱 | 适配字级映射：正文≥14sp/脚注 13sp、最小 11sp；列表/设置行标题 17sp Miuix `headline1`（Medium），可换行 |
| M-06 | 旧自定义组件仍用 Material ripple；Miuix 下混入旧反馈 | `blyyRipple()`：MIUIX 返回 Miuix 注入的 `LocalIndication`，旧主题保留 Material ripple |
| M-07 | 船坞 6 列横屏下标签竖排换行（旧审计 P3-11） | Miuix 普通字号 5 列（min 148dp）；1.3× 自动降 4 列（min 172dp），长舰名完整显示；测试截图见 `miuix_light_font13_gallery.png` |
| M-08 | 船坞筛选是否激活只看数字颜色，触控 40dp 左右 | 改为 48dp 高 Miuix Surface 筛选按钮；未激活显示“筛选”，激活显示计数且用 primary/onPrimary 对比 |
| M-09 | 档案切换表单在横屏被弹窗裁切，底部按钮不可见（本次实机发现） | `ArchiveSwitcherSettingsDialog` Miuix 改为 `MiuixArchiveSwitcherSheet` 底部面板（3 行+按钮全显示）；通用 `BlyyFormDialog` 增加可滚动内容区+固定按钮，避免再次裁切 |
| M-10 | 语音播放条浅色/深色下背景为旧半透明玻璃，歌词透出导致文字重叠（实机发现 `voice_qiye`） | Miuix 下 `ExpandedPlayerBar` 使用不透明 `surfaceContainer` + `onSurfaceContainer` + 8dp 阴影；重拍浅/深语音页确认无透字 |
| M-11 | 啾信会话列表整屏亮青渐变+56dp 旧风格侧栏，与其余 Miuix 页割裂 | 保留 ViewModel/操作，Miuix 分支改为纯色背景、68dp 导航 rail、Miuix `BlyyTopBar`、Miuix 空态；空聊天页与聊天顶栏同步适配 |
| M-12 | 首页 HUD 空态动画叠四层+CTA 进入底栏 | Miuix 首页移除 AGSL/粒子运行时常驻，使用 Miuix 空态/下拉刷新/错误条；CTA 完整可点 |
| M-13 | Miuix 静态配色下白卡片落在白背景上，分组不可辨（实机发现） | 页面/顶栏/底栏改用 `surface`，卡片用 `surfaceContainer`；弹层背景改 `surface`；静态亮/暗与 Monet 下都能看出卡片边界 |
| M-14 | 旧设置页无法进入第三主题 | 旧两套设置页“界面风格”分区新增一张“Miuix 主题”卡片入口（旧主题唯一主动外观改动，也是基线差异来源） |
| M-15 | 主题模式只有“强制深色 / 跟随系统”，无法显式浅色 | Miuix 新偏好 `MiuixAppearanceMode { SYSTEM, LIGHT, DARK }` + DataStore key；Miuix 设置下拉三选；实测系统深色下选浅色仍保持浅色、跟随系统能随系统切换 |
| M-16 | Miuix 调色桥把旧 `colorScheme.tertiary` 映射到浅色 `tertiaryContainer`，导致啾信配置统计/图标（“0 预设”“舰娘预设”等）在 1.3× 浅色下近乎不可见 | 颜色桥与 `miuixTone` 将旧 `tertiary` 映射为 `onTertiaryContainer`（可见强调色），`tertiaryContainer` 保持容器色；重拍 1.3× `jiuxin_config` 后统计胶囊和图标对比清晰（`docs/miuix/shots/font13/miuix_light_font13_jiuxin_config.png`） |
| M-17 | 深色 Monet 下 `MiuixErrorState` 的警告图标用 `error`（偏暗红），落在深红错误卡片上辨识度低 | 错误卡片内图标统一改 `onErrorContainer`，与正文同色；重拍深色语音/图集错误态（默认与 1.3×） |

### 7.2 已记录、未顺手修复的功能性问题（按约束只报告）

来自 `docs/miuix/inventory.md §7`（本次未修改其业务逻辑）：

- **P1** `StudentGalleryScreen` 错误态 `onRetry = onBack`：学生/星原图集加载失败点“重试”实际返回上一页。
- **P1** `VoiceScreen` 创建了 `SnackbarHostState` 并调用 `showSnackbar`，但 `Scaffold` 未传 `snackbarHost`，播放错误反馈被吞。
- **P2** `JiuxinConfigScreen` 分区详情是页面内状态切换，系统返回直接退出整页而非回主菜单。
- **P2** 个人成绩/历史记录清空、SD 资源清空、诊断日志清空等危险操作缺少统一确认（其中清空诊断日志本次未改业务）。
- **P2** `AssistantScreen` 缺配置时“去设置”只去通用设置页，不直达 `assistant_config`。
- **健壮性（本次 Probe 发现）** `ImageCropperScreen` 在 `LaunchedEffect` 里调用 `contentResolver.openInputStream(imageUri)` 解码尺寸时没有捕获异常；本次用缺失的 FileProvider URI 探针触发了未捕获 `SecurityException`（FATAL）。正常相册选择/立绘源会带临时读取授权，补上有效 fixture 后页面工作正常；该异常捕获未改，按约束只记录。
- 其他 UX-01～28 明细与“静态/需在线/API Key/Shizuku 无法实机验证”清单继续保留在 `docs/miuix/inventory.md`，实施时未改其业务代码。

### 7.3 发现但本次未完成的 UI/UX 项（不写成已完成）

- `SecretaryChibiOverlay` 的台词气泡靠右时可在横屏右缘被裁切（`miuix_dark_final_voice_qiye.png` 重拍前的即时截图中可见）；Miuix 播放条已修复，但小人气泡定位未改。
- 啾信消息气泡、配置分区内部、部分卡片仍使用 `JuusColors/JuusPalette` 固定蓝/粉强调色；Miuix 下仅顶栏/会话列表/空态/通用输入与弹层切换为 Miuix 风格。
- 多数二级工具页（About/Backup/Assistant/GameImport/Secretary*/Birthday/Guess*/Watermark*）的布局仍是旧自定义结构，通过适配层和颜色/字级桥获得 Miuix 配色/控件，但没有逐页做 Miuix 信息架构重排。
- 无障碍：已把主要按钮/图标触控补到 48dp，但未做 TalkBack 逐页焦点走查，也未全量补 `contentDescription`。

## 8. 验证记录

### 8.1 构建与依赖

- 最终命令：`./gradlew.bat :app:assembleDebug --console=plain` → **BUILD SUCCESSFUL**（`build17.log`，2026-12-25）。
- 安装：`adb -s 127.0.0.1:5559 install -r app/build/outputs/apk/debug/app-debug.apk` → Success；未卸载、未清数据。
- 依赖树前后保存在 `.work_tmp/deps_before.txt` / `.work_tmp/deps_after.txt`。根级变化：
  - 新增 `top.yukonga.miuix.kmp:miuix-ui:0.9.0`、`miuix-preference:0.9.0`、`miuix-icons:0.9.0`；
  - `androidx.compose.ui/ui-graphics/animation/ui-tooling-preview` 1.10.3→1.10.5（foundation/runtime 同步被动 1.10.5）；
  - `org.jetbrains.kotlin:kotlin-stdlib` 2.3.0→2.3.20；
  - `material3` 仍为 1.4.0；Navigation 2.9.7、Activity 1.12.4、Lifecycle 2.10.0、Hilt 2.59.2、Room 2.8.4 不变。
- 基线截图在引入 Miuix 依赖 **之前** 完成（`baseline/` 时间 19:44～19:48，依赖/适配层修改从 ~19:54 之后开始）。

### 8.2 实机日志与主题行为

- 每次截图批次后检查 `adb -s 127.0.0.1:5559 logcat -d | grep -E 'FATAL EXCEPTION|AndroidRuntime: Process: com.azurlane.blyy'`：最终矩阵批次无应用崩溃记录；未捕获到应用 ANR。过程里仅一次无效 URI 探针触发上述 ImageCropper 未捕获 `SecurityException`（见 7.2），改用有效 fixture 后清日志重测正常。
- 主题持久化：切到 Miuix 后多次 `force-stop`/重装 `-r` 仍为 Miuix；切到深色/浅色、关闭再开启 Monet 后重装/重启状态保持。
- 三态验证：系统 `cmd uimode night yes` 时选“浅色”界面保持浅色；选“跟随系统”随系统深浅切换；选“深色”在系统浅色下保持深色（截图 `miuix_settings_dark.png` 等）。
- 模式验证：Monet 开/关均实机看过；关闭时（`settings_now.png`/`miuix_light_final_settings.png` 前一轮）页面为 Miuix 静态蓝白；开启时遵循壁纸色板。
- 1.3× 字体矩阵：`settings put system font_scale 1.3` 后分别在浅色、深色下走完 40 条路由族（`docs/miuix/shots/font13/` 与 `font13_dark/` 各 40 张，另有 `overview_light_font13.jpg`、`overview_dark_font13.jpg` 联系表）；Home 空态、Settings 卡片、Gallery 4 列（长舰名完整）、详情/配置/编辑器/工具页均逐张或联系表检查，未发现控件重叠、文字互相覆盖或按钮被裁；超出首屏的列表/表单卡片属于正常滚动。测试中发现的啾信配置低对比（M-16）、深色错误图标对比（M-17）已修复并重拍。测完已恢复 `font_scale=1.0`。
- **系统设置已还原**：`accelerometer_rotation=1`、`user_rotation=0`、`wm user-rotation free`、`font_scale=1.0`、`cmd uimode night no`；最终应用停在 Miuix / 跟随系统 / 浅色 / Monet 开启。

### 8.3 旧两套主题回归（与 baseline 像素对比）

使用 Pillow 对同尺寸 PNG 计算 RGB 平均绝对差（0～255，越小越一致）。`bbox=None` 表示逐像素完全一致。`after/` 下另保留完整对照截图。

| 象限 | 路由 | 平均差（0-255） | 结论 |
|---|---|---|---|
| Command Center / 浅色 | backup_restore、assistant、secretary_mode、birthday_calendar、live2d、guess_image | **0.000** | 完全一致 |
| Command Center / 浅色 | about 0.002、gameimport 0.009、secretary_settings 0.015、assistant_config 0.020、gallery 0.028、guess_voice 0.835、home 2.011 | ≤2.011 | 动态内容/头像加载/粒子帧差；视觉一致 |
| Command Center / 浅色 | settings | — | 唯一布局改动：新增“Miuix 主题”入口卡片；原控制项逻辑与外观保留 |
| Classic / 浅色 | backup_restore、assistant、secretary_mode、birthday_calendar、live2d、about 0.002、gallery 0.007、gameimport 0.011、secretary_settings 0.018、assistant_config 0.028、home 0.041 | 0～0.041 | 几乎逐像素一致（home 仅误约 0.041，来自动态图标）；guess_image 差异来自题图加载状态 |
| Classic / 浅色 | settings | — | 新增 Miuix 入口卡片（平均差 4.407，集中在新增行） |
| Classic / 深色 | home、backup_restore、assistant | **0.000** | 完全一致；about 0.005、gallery 0.080；settings 仅新增入口 |
| Command Center / 深色 | backup_restore、assistant | **0.000** | 完全一致；about 0.005、home 0.086、gallery 0.116；settings 仅新增入口（6.265） |

说明：`guess_skill / guess_history / my_scores` 的改造前 baseline 因设备旋转为 720×1280 竖屏，而 after 为 1280×720 横屏，**未用于像素差计算**；仅确认可正常渲染。

### 8.4 编译/运行中发现并修复的问题

1. Miuix 0.9.0 要求 `compileSdk 37`（`checkDebugAarMetadata` 失败 → 调整为 37 后通过）。
2. 适配层对 Material3 1.4.0 的 API 名称差异（`MenuItemColors`、`SelectableChipElevation/Colors`、`ButtonDefaults.textButtonColors`、Material3 `IconButton` 内容槽、`DropdownMenuItem` 的 composable `text` 槽、`ModalBottomSheetDefaults` 不再暴露旧形状/颜色常量）逐项按 jar 签名修正。
3. `BlyyFormDialog` 在横屏下被 `OverlayDialog` 高度槽裁切（档案切换弹窗按钮不可见）→ 通用滚动内容区 + 档案切换改底部面板，重拍 `miuix_archive_sheet.png` 三行+按钮全部可见。
4. 静态配色页面/卡片同色导致分组不可辨 → `surface` / `surfaceContainer` 分层。
5. 语音播放条透字 → 不透明 `surfaceContainer`。

## 9. 截图索引与覆盖

全部截图位于 `docs/miuix/`：

| 目录/文件 | 内容 |
|---|---|
| `docs/miuix/baseline/` | **137 张**引入依赖前基线：`command_{light,dark}_*`、`classic_{light,dark}_*` 安全路由 26 条 + 参数路由；另有 `current_*`、`sweep_*.json` 记录（部分动态最早帧已用稳定热启动重拍） |
| `docs/miuix/shots/miuix_light_final_*.png` | **40 张**最终 Miuix 浅色（Monet 开启，跟随系统=浅色），覆盖全部 40 路由族；包括修复播放条后的 `voice_qiye`（含播放控制条）、Fixtures 生成的 `avatar_crop_qiye`/`image_cropper`、错误态 `gameimport_view_missing`/`live2d_view_missing`/`student_gallery_yihua`、占位链接的 `student_voice_yihua`/`azur_voice_peipei`/`azur_gallery_peipei` |
| `docs/miuix/shots/miuix_dark_final_*.png` | **40 张**最终 Miuix 深色，覆盖全部 40 路由族（另有 1 张 `settings_top` 过程图） |
| `docs/miuix/shots/font13/`、`font13_dark/` | 最终构建、**1.3× 字号**浅色 40 张 / 深色 40 张；各自带 `overview_*_font13.jpg` 联系表；另有 `docs/miuix/shots/miuix_light_font13_{home,settings,gallery}.png` 三张主屏单独保留 |
| `docs/miuix/shots/overview_light_final.jpg` / `overview_dark_final.jpg` | 最终浅/深各 40 张的带标签联系表 |
| `docs/miuix/shots/miuix_archive_sheet.png`、`miuix_dialog_archive.png` | 档案切换底部面板（最终）与旧窄弹窗对比（过程证据） |
| `docs/miuix/compare_home_light.png`、`compare_settings_light.png`、`compare_settings_dark.png` | 改造前后并排对比图 |
| `docs/miuix/after/after_{command,classic}_{light,dark}_*.png`、`sweep_*.json` | 旧主题回归重拍（42 张） |

**Miuix 最终覆盖：**

- 浅色默认字号：**40/40** 路由族；深色默认字号：**40/40**；浅色 1.3×：**40/40**；深色 1.3×：**40/40**。
- 三条曾缺的路由已用本地 Fixture 补齐：`image_cropper/{imageUri}` 与 `avatar_crop/...` 使用写入应用 `cache/watermark_camera` 的本地 PNG（经自有 FileProvider content URI 传入，截图后已删除 fixture）；`gameimport/view/painting/test?name=test` 覆盖“资源不存在或已被删除”错误态；`live2d/view/missing_model?name=missing` 覆盖“模型加载失败”错误态。它们**未覆盖真实资源/模型成功态**。
- 档案 `gallery` 的 Student/Azur 切换态：最终矩阵只截默认 DOCK 列表；学生/星原的语音/图集参数路由用 `x` 占位链接，分别覆盖了加载空态或“加载失败/图集加载失败”错误态，不是正常在线数据成功态。
- 1.3× 联系表检查结论：覆盖的 40 路由族内未见文字互相覆盖/按钮裁切；Gallery 自动 4 列保证长舰名完整；部分页面的次要文本在窄屏仍会自然换行（如 Settings 说明、卡片角色标签），属可读换行；长列表超出首屏后滚动。真实在线/鉴权成功态未包含在该结论内。
- 弹窗：实机覆盖了 Miuix 画廊筛选底部面板、玩法菜单底部面板、档案切换底部面板、模式选择下拉、确认/表单弹层、模式选择等；未逐一打开其余 70+ 调用点。
- 未覆盖的需真实数据/权限/外部能力状态见第 10 节及 `docs/miuix/inventory.md §8.2`。

## 10. 未完成、未验证与已知限制

1. **路由族截图矩阵已补齐，但状态维度未穷尽**：40 路由族 × 浅/深 × 默认/1.3× 已有 160 张最终证据（+联系表），但每条路由只覆盖一个代表性状态；在线成功态、鉴权失败、权限拒绝、导入中/导出中/取消、真实相机/相册、Shizuku 多阶段、AI 流式/群聊/记忆编辑、水印真实保存、备份恢复等状态未逐一拍照验证。`gameimport/view` 与 `live2d/view` 只有错误态截图。
2. **部分页面只是“Miuix 化”而非重排**：About/Backup/Assistant/GameImport/Secretary*/Birthday/Guess*/Watermark*/MyScores 等沿用旧布局，经适配层渲染 Miuix 控件与 Miuix 静态/Monet 调色/字级；JUUS 消息气泡与配置内部仍保留部分固定蓝/粉色强调，非完全 Miuix 原生设计。1.3× 联系表中部分卡片标题/说明出现自然换行与滚动，不等同于每个真实数据长度都验证无省略。
4. **未修复的功能性问题**：见第 7.2 节；按约束只报告不修改业务。其中旧 `VoiceScreen` Snackbar 未挂载、学生图集重试返回等仍可在旧主题或对应数据路径复现。
5. **未实机验证的状态**：需 API Key/网络的 Ai 对话（消息气泡、流式、模型拉取、连接测试、错误重试）、Shizuku 扫描/导入/取消/导出、Live2D WebView/Spine GL 查看器、真实图片水印编辑/保存、SAF 备份恢复、系统相机/相册、启动器快捷方式/图标裁剪、通知/桌面小组件/悬浮窗跨应用行为、各输入法 IME、横竖屏所有组合、平板/折叠屏、TalkBack。
6. **未跑 release/R8、单元测试/ lint 全套**；只验证了 `assembleDebug`、安装、inspect logcat 与截图。最终提交前建议跑 `:app:assembleRelease` 与 `:app:testDebugUnitTest`。
7. **导航状态保持限制**：切换主题时因 `BlyyTheme` 的 Composition 树在旧/Miuix Provider 间切换，`rememberNavController` 重建，界面回到 `home`；ViewModel/DataStore/Room 数据不丢。若需保持当前子路由，需要在 Activity 层 hoist NavController 或统一根 Provider 形状，本次未做。
8. **`docs/miuix/design-spec.md` / `inventory.md` 的引用基准**：来自并行静态审计，行号对应开始改造时的 `HEAD 23ccbab`；改造后的文件行号有位移，但结论已按最终源码复核。Miuix 源码检查在 `.work_tmp/miuix090` 本地副本，未提交上游源码。

## 11. 关键文件索引

- 依赖/版本：`gradle/libs.versions.toml`、`app/build.gradle.kts`
- 主题与偏好：`ui/theme/UiStyle.kt`、`ui/theme/Theme.kt`、`MainActivity.kt`、`data/local/PlayerSettingsDataStore.kt`、`viewmodel/SettingsViewModel.kt`
- Miuix 层：`ui/miuix/MiuixAdapters.kt`、`MiuixComponents.kt`、`MiuixHomeScreen.kt`、`MiuixGalleryTopBar.kt`、`ui/screens/MiuixSettingsScreen.kt`
- 壳层/页面接入：`ui/AppRoot.kt`、`ui/components/AppChrome.kt`、`BlyyComponents.kt`、`BlyyDesignSystem.kt`、`BlyyDialog.kt`、`BlyyListItem.kt`、`BlyyTextField.kt`、`ui/screens/SettingsScreen.kt`、`HomeScreen.kt`、`GalleryScreen.kt`、`gallery/GalleryTopBar.kt`、`ConversationListScreen.kt`、`screens/chat/ChatTopBar.kt`、`ChatPanels.kt`、`voice/VoicePlayerBar.kt`
- 研究/审计：`docs/miuix/design-spec.md`、`docs/miuix/inventory.md`

## 12. 复现验证命令

```powershell
adb connect 127.0.0.1:5559
adb -s 127.0.0.1:5559 devices
./gradlew.bat :app:assembleDebug --console=plain
adb -s 127.0.0.1:5559 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s 127.0.0.1:5559 shell am start -n com.azurlane.blyy/.MainActivity --es blyy.extra.NAV_ROUTE settings
adb -s 127.0.0.1:5559 exec-out screencap -p > miuix.png
adb -s 127.0.0.1:5559 logcat -d | Select-String -Pattern "FATAL EXCEPTION|AndroidRuntime: Process: com.azurlane.blyy"
```

> 截图脚本/临时探针只在 `.work_tmp/`；默认不向 git 提交、不推送。
