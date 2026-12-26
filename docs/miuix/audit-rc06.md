# Miuix 0.9.5-rc06 当前主题静态审查

> **快照口径**：2026-12-26 约 19:10（Asia/Shanghai），`git HEAD 108e317`；那是本轮并行实现开始前的 rc06 接入形态。行号均按该快照，不追随后续移动的代码。
> **范围**：`AppRoot.kt` 的 40 个静态 `composable(...)` 入口、Miuix 主题与 `ui/miuix/*`、用户点名的共享组件、设置页，以及经 `LocalUiStyle` / `isMiuixUi` 或统一组件间接接入 Miuix 的页面。
> **方法与限制**：只读静态源码、调用链和 0.9.5-rc06 本地源码核验；**未修改业务源码、未构建、未在模拟器/真机交互**。本文的“会遮挡/仍为 Material”是源码可达性或 API 契约判断；对比度按静态色值计算；不把没有运行测量的性能推测写成已证实问题。
> **与旧文档的关系**：`docs/miuix/inventory.md` 审的是迁移前 `23ccbab`，`docs/miuix/design-spec.md` 固定的是 0.9.0（`.work_tmp/miuix090`）。本报告只回答“升级到 rc06 且已铺了适配层之后，当前 Miuix 分支还剩下什么”，不复用旧清单的泛泛结论或旧行号。
> **并行改动**：审查期间实施者已开始玻璃底栏、Symbol 映射、菜单页/设置页改造；这些新改动不算遗留项，见文末“实施者本次已处理候选项”。最终实现仍需按新 diff 做编译、语义和真机验证。

路径缩写：`APP_UI = app/src/main/java/com/azurlane/blyy/ui`；`RC06 = .work_tmp/miuix-src`。未写目录的组件路径均在 `APP_UI` 下。

---

## 0. 结论先行

1. **P0：当前 Miuix 主题不是“纯 Miuix”。** `Blyy*` alias 只拦截了显式导入适配层的调用点；带 `androidx.compose.material3.*` 的活跃文件与共享 `ShipCard` 仍直接渲染 Material 3 控件。首页、船坞、语音页、两个全屏图集和啾信的部分弹窗都受影响。`Theme.kt:271-273` 的“所有可见组件均由适配层渲染”与实际调用图不符。
2. **P1：适配层本身不能独立解决剩下的问题。** 颜色桥把 `secondary` 与 `secondaryContainer` 建成同值，又以 RGB 相等反查角色（`Theme.kt:223-261` + `MiuixAdapters.kt:158-201`），会丢失角色语义；输入框适配把 `TextFieldValue` 拆成 `String` 后丢光标；搜索栏自造且丢掉 `onSubmitSearch`；Snackbar 自造宿主且没有 `liveRegion`。
3. **P1：设置子页有两组同时生效的副作用。** 父 `SettingsScreen` 与子 `MiuixSettingsScreen` 都收取/清空同一 `diagnosticsMessage`，也都 `refreshDiagnostics()`；Miuix 下会双刷新、双 Toast。并且“清空诊断日志”在 Miuix 版本里没有危险确认、立即执行。
4. **P1：安全区不是由壳层统一结算的。** Miuix 根 `Scaffold` 将 `contentWindowInsets` 设为 0，底栏又随滚动条件性移除；此时设置页、Gallery 网格和绕过 `BlyyScreenScaffold` 的旧页面只靠固定底部留白（20/8/32dp 等），没有 navigationBars/IME 保护。滚动隐藏底栏还会让内容区 inset 突变、网格重排。
5. **已做对、应保留的部分**：单一 `MiuixTheme` 根和 `ThemeController` 的 `remember(darkTheme, useMonet)`；首页的稳定 key、滚动时关闭装饰动画、空/错/加载三态；设置页的 `SmallTitle + Card` 分组方向；`BlyyTextField` 对官方 `TextFieldState` 的新用法；`BlyyConfirmDialog` 的 cancel/confirm 等权与危险色；新 Miuix 原生文件没有 `Color(0x...)`。

建议实施顺序：**P0-01 共享卡片/筛选 → P0-01 语音与全屏图集 → P1-10 啾信 → P1-04 壳层 insets → P1-05/P1-06 输入与搜索 → P1-02/P1-03 设置 → P1-07/P1-01 反馈与主题桥 → 其余 P1/P2**。并行中的底栏、Symbol、菜单/设置改造不要与这批改动争同一文件。

---

## 1. 优先级清单（按影响排序）

严重度：**P0** 阻塞 Miuix 交付（主题合同被破坏）；**P1** 主要流程、明显视觉/交互错误或无障碍缺陷；**P2** 常规一致性、适配债务或需验证的优化。

| ID | 级别 | 可直接落地的问题与证据 | 具体修法 / 落点 |
|---|---|---|---|
| **P0-01** | P0 | **活跃 Miuix 路径仍直接渲染 Material 3。** `ShipCard.kt:23` 是 `material3.*` 通配导入，`:207/244/265` 用 M3 `Text/Surface`，`:317-386` 用 M3 `DropdownMenu/DropdownMenuItem`；它被 `MiuixHomeScreen.kt:145` 和 `GalleryScreen.kt:412` 直接调用。`GalleryScreen.kt:683-713` 的缓存错误条使用 M3 `Surface/TextButton`，`GalleryFilterSheets.kt:253-265` 用 M3 `FilterChip`。`VoiceScreen.kt:476-498` 用 M3 `Scaffold`，`VoicePlayerBar.kt:298-360` 用 M3 `ModalBottomSheet`、`:653-736` 用 M3 `DropdownMenu`；`ShipGalleryScreen.kt:113,187,301,349,451,473`、`StudentGalleryScreen.kt:426,529,687,791,856`、`StudentGalleryOverlays.kt:148,188,207,457,488,522,567` 同样直用 M3。 | **不能只改适配层**：这些调用没有经过 alias。`ShipCard`、Gallery 警告条/筛选 Chip 抽为共享 Miuix 组件（保留立绘/稀有度艺术例外）；Voice、两个图集查看器做各自的 Miuix 页面实现。迁移时把 `material3.*` 从这些活跃文件的 import 中消掉，再由 CI 禁止回流；不要笼统包 `BlyyText` 后继续混用 M3。 |
| **P1-01** | P1 | **Material 桥的颜色角色人为错配，且反查有歧义。** `Theme.kt:226-228` 把 M3 `secondary/onSecondary` 设为 Miuix 的 `secondaryContainer/onSecondaryContainer`，把 `tertiary/onTertiary` 都设为 `onTertiaryContainer`（拿文字色充当强调/容器）；`:240-241,259-260` 的 `inverse*` 也并不是反向角色。`miuixTone()` 在 `MiuixAdapters.kt:165-198` 按 RGB 依次匹配 M3 角色；由于 `m.secondary == m.secondaryContainer` 且先判断 `m.secondary`（`:170-173`），传入 `secondaryContainer` 会被映射成 `c.secondary`。例：`BirthdayCalendarScreen.kt:98` 的 tertiary 进度色经 wrapper 后随该映射变色。 | **仅适配层可先止血**：把 `secondary/onSecondary` 正确映射到 `colors.secondary/onSecondary`；没有对应 M3 role 的，明确选一个成对的 `secondaryContainer/onSecondaryContainer` 或删掉该兼容角色并注明；不要在 `miuixTone` 用值相等猜角色，改为显式语义 token 或让调用点直传 Miuix role。随后移除 `MaterialTheme` 使用，不再把 bridge 当作主题合同。 |
| **P1-02** | P1 | **Miuix 设置页进入时每个诊断副作用执行两遍。** `SettingsScreen.kt:72-86` 在 `if (uiStyle.isMiuix())` 之前就 `collectAsState`、`LaunchedEffect(Unit) { refreshDiagnostics() }`、`LaunchedEffect(diagnosticsMessage)`；再调用 `MiuixSettingsScreen`，子页在 `MiuixSettingsScreen.kt:74-87` 又完整执行一套。同一 `SettingsViewModel` 被两个活跃组合同时消费：一次进入双刷新，同一条消息双 Toast、双 `clearDiagnosticsMessage()`（存在竞态，至少重复反馈）。 | **独立页面（已专页）**：在 `SettingsScreen` 读取 `uiStyle` 后立即分支，诊断收集/副作用只放当前分支；删除父层重复的 `diagnosticsMessage` 收集与 `refreshDiagnostics`。用一次打开设置页的日志/测试断言确认 refresh 只调用一次、Toast 只出现一次。 |
| **P1-03** | P1 | **“清空诊断日志”既无确认又用 Toast。** `MiuixSettingsScreen.kt:292-299` 的 `ArrowPreference` 直接 `onClick = { viewModel.clearDiagnostics() }`；`SettingsViewModel.kt:403-412` 会清崩溃记录与 AppLog。它不可撤销，点击目标却是整行，误触成本高。 | **独立设置页**：复用 `BlyyConfirmDialog(isDestructive = true)`（该包装已有正确 Miuix cancel/confirm 动作，`BlyyDialog.kt:90-155`），文案明确“将删除本机崩溃记录与日志，导出包也会失去历史”；确认后禁用并发并反馈结果。成功提示改用 Miuix Snackbar，不用 Toast。保留“导出诊断包”为安全主操作。 |
| **P1-04** | P1 | **底/IME 安全区无单一所有者，底栏隐藏导致内容重排。** 根 `MiuixScaffold` 在 `AppRoot.kt:1239-1246` 设 `contentWindowInsets=WindowInsets(0,0,0,0)`，`bottomBar` 只在 `showBottomBar && isBottomBarVisible` 时组合。Gallery 的滚动回调在 `AppRoot.kt:491-492` 把它置假，`GalleryScreen.kt:340-344` 只给 `bottom=8.dp`；于是系统手势/三键区不再被根 innerPadding 覆盖，同时整屏 inset 变化造成网格跳动。`BlyyDesignSystem.kt:358-370` 的 Miuix 页壳只加 `floatingBottomInset + 20.dp`，没有 `navigationBars`/`ime`；`AssistantConfigScreen.kt:80-96` 等页面甚至用 `padding(AppSpacing.Screen.Horizontal)` 的旧常量。 | **抽公共组件/壳层**：按“重叠取 max、各边只消费一次”在一个 helper 里结算 root innerPadding = max(navBars/cutout/caption, 底栏 clearance)、IME 底边；不要从底栏是否可见推导安全区。底栏改为常驻 overlay/用 `GlassNavigationBar(visible=...)`（实施中）而不是条件移除。让共享 Miuix 页壳使用官方 `Scaffold` 的 inset 或显式 `navigationBarsPadding()+imePadding()`，并移除页面自己的固定底部避让。验证三键导航、手势、横屏 cutout、键盘弹起/收起。 |
| **P1-05** | P1 | **Miuix 分支的 `StableOutlinedTextField` 丢选区并把光标强制到末尾。** `BlyyTextField.kt:374-389` 用 `TextFieldValue` 保存选区；`:391-399` 进 Miuix 后只把 `newText` 变回 `String`，再构造 `TextFieldValue(newText, TextRange(newText.length))`。任何中间插入/删除、全选替换都会把光标跳到末尾。它用于配置与聊天长文本，例如 `ChatPanels.kt:202`、`ConfigSections.kt:497,513,523,764-765,898`。另外 `BlyyOutlinedTextField`（`MiuixAdapters.kt:980-1068`）是手搭 `BasicTextField`，不是官方 `TextField`，没有官方 label/焦点/错误语义。 | **抽公共输入组件**：统一为官方 `TextField(state=...)`；旧 String 调用方只保留一个受控适配层，内部持有 `TextFieldState`，仅当外部 text 确实改变时用 `edit { replace(...) }` 同步，不能从内部输入重建 `TextFieldValue`。把 `supportingText/isError` 接成语义错误（`semantics { error(...) }`/适当 field role），用官方 label/placeholder；先迁移 Chat/Jiuxin 配置的活跃调用，再替换手搭 field。`BlyyTextField.kt:90-104` 已有的 `TextFieldState` 模式可复用。 |
| **P1-06** | P1 | **画廊搜索栏自造并丢掉提交语义。** `MiuixGalleryTopBar.kt:43` 接收 `onSubmitSearch`，整个文件不再引用它；旧实现 `GalleryTopBar.kt:585-608` 会在 IME 提交时调用。`MiuixComponents.kt:470-510` 自建 `Surface + BasicTextField`，没有 `onSearch`。因此 Miuix 船坞按键盘“搜索”不会 `searchHistory.add`、隐藏键盘或清焦点（`GalleryScreen.kt:513-521` 的回调被丢弃）。 | **抽公共搜索组件 + Gallery 页面**：rc06 已有 `SearchBar` + `SearchBarDefaults.InputField`，`RC06/miuix-ui/.../basic/SearchBar.kt:80,157`（示例 `SearchBarDemo.kt:31-75`）。用 `expanded/onExpandedChange` 管理展开，在 `onSearch` 调原 `onSubmitSearch(query)`，展开内容放历史/建议；不要只给当前 BasicTextField 补一个键盘回调。 |
| **P1-07** | P1 | **播放错误被吞；Snackbar 适配不是官方宿主。** `VoiceScreen.kt:171` 创建 `SnackbarHostState`，`:208-213` 调 `showSnackbar`，但整个 `Scaffold`（`:476-498`）没有 `snackbarHost`，页面也未在别处组合 host；M3 `showSnackbar` 等宿主消费，反馈永不显示，effect 也无法正常在时长后结束。Miuix 适配 `MiuixAdapters.kt:1143-1184,1220-1240` 用 M3 state + 手写 `delay` 和 `MiuixSurface`：没有官方 `SnackbarHost` 的 `liveRegion`、无障碍超时延长、队列/滑动/退出动画。 | **壳层/共享反馈组件 + 适配层**：根 `MiuixScaffold`（`AppRoot.kt:1237-1275`）补 `snackbarHost`，Voice 页也挂自己的宿主；迁移为 rc06 官方 `SnackbarHostState` + `SnackbarHost`（`RC06/.../basic/Snackbar.kt:162,280,393`），删除手写 `delay` 与 M3 state 混用。Voice 的错误显示后要确认 `onClearPlaybackError()` 能继续执行。 |
| **P1-08** | P1 | **稀有度筛选文字对比度不足。** `GalleryFilterSheets.kt:249-260` 选中态把 `AppColors.Rarity` 直接作 `FilterChip` 容器，再把 label 设成 `Color.White`。`theme/Color.kt:239-249` 的图例色经 WCAG 相对亮度计算，白字对比分别约为：海上传奇 `#FFD700` **1.40:1**、决战方案 `#FF6B6B` 2.78:1、超稀有 `#48CAE4` 1.94:1、最高方案 `#60A5FA` 2.54:1、精锐 `#34D399` 1.92:1，均低于普通正文 4.5:1。这里是确认的静态色值问题，不是观感猜测。 | **共享 Chip / Gallery 筛选页**：给每个稀有度定义成对 `container/onContainer`（亮色底用深字，必要时压深容器），不要一律白字；选中不只靠颜色，保留名称和形状/边框状态。迁移为统一 Miuix Chip 封装后只接受成对色，不再允许调用方分别指定任意 `selectedLabelColor`。 |
| **P1-09** | P1 | **icons-symbol 基本未接入。** 快照 `app/build.gradle.kts:281` 已依赖 icons-symbol，但 `git grep MiuixIcons.Symbol` 只有 `MiuixComponents.kt:103` 的 `Back`。Miuix 专用页仍直接用 Material Icons：`MiuixHomeScreen.kt:16-17`、`MiuixSettingsScreen.kt:11-24`、`MiuixGalleryTopBar.kt:13-16`、`MiuixComponents.kt:22-27,585-590`；共享 `drawerMenuItems()` 在 `AppChrome.kt:408-527` 还是整套 M3 图标。 | **优先仅适配层**：建立“语义 icon key → `MiuixIcons.Symbol.<Name>.toImageVector()`”的单一映射，Miuix 边界统一换算并缓存；业务继续保留原 ImageVector 给旧两套主题。菜单/Nav/Preference 的调用点最终改用 Symbol 类型或稳定映射。别用 Material 图标的名字猜 Symbol 名（`Warning/Check/Close/Favorite` 等在 rc06 不存在；已核验可用 `Error1/Ok/Close1/FavoritesFill` 等）。**实施者正在处理这一项。** |
| **P1-10** | P1 | **啾信仍保留非 Miuix 的系统 Dialog 和 JUUS 视觉。** `ChatSheets.kt:470-486,619-640` 的两个消息操作/编辑重发弹窗用 `androidx.compose.ui.window.Dialog`，内部 `JuusPalette`、固定色、`BlyyDragHandle` 直接画，无 `isMiuixUi` 分支；列表/聊天页只局部适配了顶栏/空态/左轨（`ConversationListScreen.kt:473-507`）。 | **独立 Chat 页族**：消息菜单/编辑弹窗优先迁到官方 `OverlayBottomSheet`/`OverlayDialog` 或 `GlassBottomSheet`，以公共 Miuix 按钮/输入/菜单为基元；不要在 Miuix 分支继续扩展 JUUS 固定色。该页族先按功能拆（列表、会话、配置），只共用主题、弹层、输入和媒体预览。 |

### P2 清单

| ID | 级别 | 问题与证据 | 修法 / 落点 |
|---|---|---|---|
| **P2-01** | P2 | **若隐若现的 Miuix Dialog 生命周期；表单高度写死。** `BlyyDialog`（`BlyyDialog.kt:217-225`）和 `BlyyFormDialog`（`:265-300`）直接 `OverlayDialog(show = true)`，父层只有 `if(show)`；Overlay 在组合前被卸载，退出动画/`onDismissFinished` 无从完成。`BlyyFormDialog` 的 `heightIn(max = 140.dp)`（`:278-285`）在 1.6x/2.0x 字体、横屏、键盘弹出时只给内容 140dp 可视窗。活动调用者包括 `UpdateAvailableDialog`（`AppChrome.kt:918`）、多个配置/命名表单。 | **公共 Dialog 封装**：由封装持有 `visible`、`pendingAction`，保持组合直到 `onDismissFinished`；参考同文件 `BlyyConfirmDialog` 的 `visible/pendingAction` 写法。移除 140dp 常量，用可用窗口高度减去标题/按钮/IME 约束后让内容滚动；在短窗和大字体下验证。 |
| **P2-02** | P2 | **底部弹层双重底/IME inset。** `BlyyDialog.kt:339-352` 的 `OverlayBottomSheet` 使用默认 `defaultWindowInsetsPadding=true`，内容又 `navigationBarsPadding().imePadding()`；`MiuixAdapters.kt:1127-1137` 也是默认 true + `navigationBarsPadding()`。rc06 的默认值本身会处理 ime/nav（`RC06/.../layout/BottomSheetContentLayout.kt:855-874`），会叠加。 | **仅适配层**：二选一。保留官方默认就删内容上的 nav/ime padding；或设 `defaultWindowInsetsPadding=false` 并自行只消费一次。用带三键导航和键盘弹起的表单弹层量测底距，避免只改一个 wrapper。 |
| **P2-03** | P2 | **底栏把“菜单”伪装成导航目的地，且没有宽屏/侧栏路径。** 快照 `MiuixComponents.kt:562-592` 的 `MiuixRootNavigationBar` 只有 2 个真实页面，却加第 3 个 `selected=false` 的 `NavigationBarItem("菜单")` 调起 sheet；它破坏“导航项=目的地”的语义/选中模型，TalkBack 也听不到它和当前页的关系。宽屏也始终底栏，没有 `width >= 840dp`（或 600dp 横屏）到 rail 的切换。 | **壳层**：菜单是独立 action，不应是第三 Tab。采用 rc06 `GlassNavigationBar` 时用 `items=[Home,Gallery]`、`selectedIndex`、`trailingAction` 承载菜单；普通 `NavigationBar` 至少把菜单移到顶栏 action。宽屏用 `NavigationRail`/`GlassNavigationRail`，选择 owner 保持同一份。说明：rc06 普通 `NavigationBar` 仍合法，**玻璃不是 API 强制项**；玻璃化需 backdrop 采样，见下。**实施者正在处理这一项。** |
| **P2-04** | P2 | **共享顶栏是静态 `SmallTopAppBar`；无滚动折叠、无宽屏最大宽度。** `MiuixComponents.kt:94-147` 的 `MiuixTopBar` 不接受 `scrollBehavior`；快照 `git grep MiuixScrollBehavior` 为 0。`BlyyScreenScaffold` 把它放在 `Column` 顶部，与页面滚动 owner 解耦。长列表（设置、配置、图集、猜题）滚动时标题栏不收缩；平板/折叠屏没有居中 max-width 或双栏。 | **共享页面模板**：`MiuixTopBar` 增加可选 `ScrollBehavior`（rc06 `SmallTopAppBar`/`TopAppBar` 都支持；`TopAppBar.kt:114-145,187`），紧凑宽度用 `TopAppBar` 大标题折叠、宽屏 `expandable=false`。共享 `MiuixScrollBehavior` 只挂在一个主滚动 owner（PullToRefresh 场景不要双挂 `nestedScrollConnection`）。`BlyyScreenScaffold` 改成官方 `Scaffold` 或让 content 拿到 scrollBehavior；另在壳层做宽度分档和居中宽度。 |
| **P2-05** | P2 | **dp/圆角散落、适配器丢弃调用方样式、三套“Blyy*”并行。** `MiuixAdapters.kt` 约 78 个、`MiuixComponents.kt` 约 107 个数字 dp 字面量（含必要触控尺寸）；16dp 在 `MiuixAdapters.kt:470,503,589,630,928`、`MiuixComponents.kt:156,378,420,444,480,630` 反复出现，本可直接用 `CardDefaults.CornerRadius`/`ButtonDefaults.CornerRadius` 等。`BlyyCard` 适配器 `MiuixAdapters.kt:442-476` 丢掉传入的 `shape/colors/elevation/border`，`BackupRestoreScreen.kt:228-237` 的 `OverviewCard` 正是传了自定义容器色和圆角；按钮适配器 `:510-640` 同样丢调用方 colors/shape/border。`BlyyButton`、`BlyyCard` 同文件 `BlyyDesignSystem.kt:89-166` 与 `MiuixAdapters.kt:442-533` 是两套签名不同、语义不同的同名组件；Miuix 原生页又直接调 `Miuix*`，迁移难判断走哪条路。 | **公共组件/适配层**：先定一个规则——Miuix 页只用 `MiuixComponents` 公共 API；`MiuixAdapters` 仅做旧页面暂桥且 `internal`；`BlyyDesignSystem` 逐步按调用方迁出。用官方 `*Defaults` 和少量 app 级 metrics（4dp/8dp/12dp gutter、48dp 触控、icon badge 36/20dp）替掉重复字面量；把 `shape/colors/border` 静默丢弃改为显式语义映射或删参数并迁调用方。`MiuixIconBadge` 与菜单里重复的 36dp/11dp badge 实现合并。 |
| **P2-06** | P2 | **若干可访问名称/选择语义缺失。** `MiuixGalleryTopBar.kt:87-96` 有筛选时把“筛选”文字替换成纯数字，按钮的读屏名称只剩计数，不带动作名；应保留可读标签并追加“已启用 N 项”或 `semantics.contentDescription`。`BlyyTextField.kt:142-150` 给可点击尾部 icon 固定 `contentDescription=null`，唯一活跃调用 `GuessGameComponents.kt:422-423` 是清除按钮，TalkBack 听不到用途。`MiuixMenuSheet`（`MiuixComponents.kt:637-671`）当前项只改标题色/图标底，没有 selected/current 语义；`MiuixTopBar` 的“返回/菜单”是硬编码字符串（`:122-136`），应资源化。`MiuixArchiveSwitcherSheet`（`:716-741`）只有 Switch 响应，整行不切换且文字未关联到 Switch。 | **公共组件 + 局部页面**：筛选按钮增加动宾标签与计数状态；`BlyyTextField` 新增 `trailingIconContentDescription`（或在 `BlyySearchField`/通用 clear 中固定给本地化“清除”）；菜单项用 `semantics { selected = ... }` 或导航语义；顶栏 desc 走字符串资源；档案切换直接用 rc06 `SwitchPreference`（整行点击+角色）替代手搭 `Surface+Row+Switch`。装饰性图标继续 `null`，不要机械地全补描述。 |
| **P2-07** | P2 | **Miuix 页面继续用 Toast 做瞬时反馈。** 典型 `MiuixHomeScreen.kt:138-142`（誓约/解约）、`GalleryScreen.kt:422,428`（收藏/誓约）、`MiuixSettingsScreen.kt:84,287`。与 P1-02 的重复 Toast 分开记：即使去重，样式/无障碍/位置都不由 Miuix 壳层管理。 | **壳层接管后逐页迁移**：在 P1-07 的根 Snackbar host 上暴露 `showMessage`，把上述文案改为 Snackbar；持久错误仍保留页面内错误条，不要改成只会消失的 toast。完成前不要新写 Toast。 |
| **P2-08** | P2 | **Monet 可用性文案错误，术语混用。** `MiuixSettingsScreen.kt:164-171` 只看 `dynamicColor` 就宣称“Monet 动态取色”；API < 31 时 `Theme.kt:211-219` 的 `useMonet=false`，实际回退静态配色。标题仍叫“Material You 动态取色”，但切换的是 Miuix `ColorSchemeMode.Monet*`。 | **独立设置页**：把 `Build.VERSION.SDK_INT >= S` 与用户开关合并为 `monetEffective` 传入界面；不可用时禁用或显示“本机不支持壁纸取色，使用官方静态配色”，避免谎报。文案改“Monet 动态取色（跟随壁纸）”。 |
| **P2-09** | P2 | **低成本的重复重组/分配（非性能结论）。** `MiuixMenuSheet` 在 `MiuixComponents.kt:603-604` 每重组调用 `drawerMenuItems()` 返回新 List，又用这个新 List 作 `remember(menuItems)` 的 key，所以 `groupBy` 每次都失效重算；15 行虽小，但完全是可避免的。`MiuixGalleryTopBar` 的建议项用非 lazy `forEach`（`:108-124`）；当前数组小，仅作上限约束。 | **优化候选**：菜单数据在 ViewModel/单例缓存（或 `remember { drawerMenuItems() }` 且不把主题色写进数据项），不要用每次新建 List 当 remember key；建议项限制条数或用 `LazyColumn`。P1-04 底栏高度随滚动变化已是确定的结构性卡顿点，优先修它。其他动画/图片解码问题须用 Macrobenchmark/JankStats 实测，不接受只凭源码宣称 FPS。 |

---

## 2. 静态可达性：哪些 Material 残留算数

`Theme.kt:207-281` 同时包了 `MiuixTheme` 和 MaterialTheme bridge。`isMiuixUi()`（`MiuixAdapters.kt:155-156`）只是各 wrapper 内部的运行时分支；**直接 import `androidx.compose.material3.*` 的调用不会进 wrapper**。因此必须区分以下三类，避免把死分支/适配器内部再算一遍：

| 文件/路径 | 快照中的状态 | 判定 |
|---|---|---|
| `components/ShipCard.kt:23,207,244,265,317-386` | 共享组件，被 Miuix Home/Gallery 调用（`MiuixHomeScreen.kt:145`、`GalleryScreen.kt:412`） | **活跃 P0**；卡片本身 Miuix 化可以保留领域美术，但 M3 `TextField/Surface/Dropdown` 等控件不能保留。 |
| `screens/GalleryScreen.kt:683-713`、`screens/gallery/GalleryFilterSheets.kt:253-265`、`screens/VoiceScreen.kt:476-498`、`screens/voice/VoicePlayerBar.kt:298-360,653-736`、`screens/voice/VoicePlayLaterSheet.kt:145-174,265-344,426-452` | Miuix 没有整页早退；Gallery 只早退换顶栏，Voice 没有整页变体 | **活跃 P0**；直接 M3 控件与 Miuix 底栏/弹层混搭。 |
| `screens/ShipGalleryScreen.kt`、`screens/StudentGalleryScreen.kt`、`screens/StudentGalleryOverlays.kt` | 共同页面；只经 shared wrapper 换部分控件 | **活跃 P0**；全屏查看器尤其应保留沉浸画面，但顶栏、加载/错误、标签 Surface 应用 Miuix chrome。 |
| `screens/chat/ChatSheets.kt:470-486,619-640` | 啾信页面可达，未按 `isMiuixUi` 分支 | **活跃 P1-10**：平台 `Dialog` + JUUS 固定调色板（不是 M3 控件，但同样不是 Miuix host）。 |
| `screens/gallery/GallerySearchComponents.kt` | 只有旧 `GalleryTopBar` 的 command-center/classic 分支调用；`GalleryTopBar.kt:106-125` 在 Miuix 早退换 `MiuixGalleryTopBar` | **Miuix 下不可达**，不要报成残留；它只是未删除的旧分支代码。 |
| `screens/HomeScreen.kt` 的 M3 `Scaffold/PullToRefreshBox/...` | `HomeScreen.kt:126-137` 在调用任何上述代码前已早退到 `MiuixHomeScreen` | **Miuix 下不可达**；但被调用的 `MiuixHomeScreen` 自己又经 `ShipCard` 引入活跃 M3。 |
| `MiuixAdapters.kt` 的 `androidx.compose.material3.*` | 全部在 `if (!isMiuixUi())` 的旧主题分支 | **适配层预期回退，不是泄漏**；要报的是它导出的 M3 state/color 类型和手写 Miuix 替代品，见 P1-01/P1-05/P1-07。 |

**旧 Material Icons 仍与 Miuix Symbol 混用**是另一个层：`MiuixComponents.kt:22-27`、`MiuixHomeScreen.kt:16-17`、`MiuixGalleryTopBar.kt:13-16`、`MiuixSettingsScreen.kt:11-24`，以及共享 `drawerMenuItems()`（`AppChrome.kt:408-527`）和 `ShipCard.kt:16-22`。`BlyyIcon` 当前只是把传入 ImageVector 原样交给 `MiuixIcon`（快照 `MiuixAdapters.kt:345-360`），没有 Symbol 换算。该项由实施者正在处理（P1-09）。

**颜色/字体硬编码扫描结果**：五个 Miuix 原生文件（`MiuixAdapters.kt`、`MiuixComponents.kt`、`MiuixGalleryTopBar.kt`、`MiuixHomeScreen.kt`、`MiuixSettingsScreen.kt`）没有 `Color(0x...)`；`Theme.kt` 的两处（`:48,112`）只在旧配色定义里。真正的风险是可见页面仍大量使用 `AppColors.*`、`Color.White/Black`（如 `GalleryFilterSheets.kt:259`、`ShipCard.kt:209,256,271`）和旧 `AppTypography/AppSpacing`。这些可以保留在立绘暗幕/稀有度艺术层，但普通控件、错误反馈、对话框必须回到 `MiuixTheme.colorScheme/textStyles`（P1-08/P2-05）。

---

## 3. 逐页/页面族记录

路由起点为 `AppRoot.kt`（HEAD）行号；共 40 个 `composable(...)`。同一页面函数的多路由合并，但三个语音档案与两个图集入口在路由层都明确保留。

| 路由（`AppRoot.kt` 起点） | 页面/文件 | Miuix 接入形态 | 逐页结论 |
|---|---|---|---|
| `home`（412） | `HomeScreen.kt` → `MiuixHomeScreen.kt` | **整页专用**，复用 `HomeViewModel` 与 `ShipCard` | 三态、下拉刷新、稳定 key 和滚动关闭装饰动画是正面样板。**P0-01**：`ShipCard` 内仍是 M3 `Text/Surface/DropdownMenu`；**P2-07**：长按誓约/解约 Toast；长按直接切誓约不提示（可逆，不列 P1，但建议解约有明确确认/撤销）。不要为了“纯卡片”丢掉舰娘立绘/稀有度美术。 |
| `gallery`（441） | `GalleryScreen.kt` + `MiuixGalleryTopBar.kt` + `GalleryFilterSheets.kt` | 只换**顶栏**为 Miuix，grid/弹层主体保留 command-center | 顶栏搜索/筛选/档案 Tab 的层级清晰，但**P1-06** 提交丢失、**P1-08** 稀有度白字、**P1-04** 滚动隐藏底栏后 8dp 底距与重排、**P0-01** 网格 `ShipCard` 和错误条是 M3。加载使用旧 `ShipCardShimmer`（`GalleryScreen.kt:369`，旧 AppColors 微光）与 Miuix 三态不统一，至少是 P2 视觉待办。 |
| `voice/*`（502/607/670） | `VoiceScreen.kt` + `screens/voice/VoicePlayerBar.kt` + `VoicePlayLaterSheet.kt` | 只有 player 外壳按 `isMiuixUi` 改一个 Surface 色，整页无专用 Miuix 实现 | **P0-01**：M3 Scaffold、ModalBottomSheet、DropdownMenu、Surface、Icon/Text；**P1-07**：出错 Snackbar 无宿主；**P1-04**：播放条/底部 body 的 inset 需要单独核对；顶部 `scrollBehavior` 参数在 `VoiceTopBar` 中未用（`:1307-1321`）。应作为独立媒体页实现，而不是继续给旧页贴分支。 |
| `gallery/{ship}`（539） | `ShipGalleryScreen.kt` | 只有共享错误/空态包装，无页面专用分支 | **P0-01**：`CircularProgressIndicator`、`Surface`、`Button`、`Text` 大量直用；配色依赖固定 `AppColors`/白黑。全屏查看器应有独立 Miuix Viewer chrome（返回/下载/切图），画面内容不套卡片。 |
| `student_gallery/*`、`azur_gallery/*`（642/705） | `StudentGalleryScreen.kt` + `StudentGalleryOverlays.kt` | 同款共享包装；无 m3 alias 保护 | **P0-01**：加载/错误/预览层多处 raw M3 与 `Color.White/Black`。它的重试/加载/空态与 Miuix 全屏版应统一，且保留对网络图/视频的例外。 |
| `avatar_figure/*`、`avatar_crop/*`（564/584） | `AvatarFigurePickerScreen.kt`、`AvatarCropScreen.kt` | 共享 wrapper 适配层，无独立 Miuix 页 | 继续共享（选择/裁切是流程型页面，不值得复制）。重点验证 **P1-04** 底/IME、裁剪手势的返回和照片权限失败反馈；截图裁剪的原始画布可保留自绘。 |
| `guess_image`/`voice`/`skill`/`history`（738/746/755/763） | `Guess*Screen.kt`、`guess/*.kt` | 通过 `BlyyTopBar/BlyyTextField/...` 间接接入 | 大部分已是 adapter 形态；**P2-06**：`GuessGameComponents.kt:422-423` 的清除按钮无可读名称；答案输入用 `BlyyTextField` 而非 `StableOutlinedTextField` 时是官方 state。**P1-04** 卡在各自 Column 的固定 padding；游戏计分牌保留领域样式有理由。 |
| `watermark_camera`、`watermark_editor`（769/780） | `WatermarkCameraScreen.kt`、`WatermarkEditorScreen.kt` | 共享 wrapper；编辑器经 `BlyySnackbarHost` | 相机/图片查看属于系统能力例外。**P1-04**：编辑栏/底栏与 IME 要验证；**P1-07/P2-02** 的 Snackbar/弹层适配器同样影响它的保存失败反馈。不要为了统一 Miuix 把相机 Preview 换掉。 |
| `ship_detail`、`my_scores`、`about`、`backup_restore`（808/867/873/888） | 对应 Screen；`BackupRestoreScreen.kt` 使用 `BlyyCard as Card` | 共享 wrapper；Backup 使用自定义 Card 样式，Miuix 下被丢掉 | 保留共享模板。**P2-05** `BackupRestoreScreen.kt:228-237` 的 shape/colors 在 Miuix 分支不生效；恢复/删除二次确认仍在（`:208-216,401-415`），这是正确做法。**P1-04** 与 **P2-07** Toast 同样适用。 |
| `app_icon_settings`、`image_cropper`（891/901） | `IconSettingsScreen.kt`、`ImageCropperScreen.kt` | 共享 wrapper | 继续共享；不复制页面。验证裁切页的 48dp/横屏与返回；其业务依赖 launcher 能力，不应作 Miuix 组件替换。 |
| `assistant`、`assistant_config`（914/922） | `AssistantScreen.kt`、`AssistantConfigScreen.kt` | 共享 wrapper；Config 绕过 `BlyyScreenScaffold`，直接 `Column + verticalScroll` | **P1-04**：`AssistantConfigScreen.kt:80-96` 没有 bottom/IME inset；字段密集，键盘是最危险场景。保留为共享表单页，但必须换成统一 page template 与输入组件（P1-05）。 |
| `jiuxin_config`、`jiuxin_ship_config`、`jiuxin_chat`、`jiuxin_conversation_list`（927/932/937/944） | `JiuxinConfigScreen.kt`、`JiuxinShipConfigScreen.kt`、`JiuxinChatScreen.kt`、`ConversationListScreen.kt` + `chat/*` + `config/*` | **局部适配**：顶栏/空态/左轨有 Miuix 分支；消息、配置面板、弹窗、输入条仍是 JUUS 旧皮肤 | **应独立成 Miuix 聊天页族**，仅靠 wrapper 不会变成 Miuix：**P1-10** `ChatSheets.kt:470-486,619-640` raw Dialog/固定 JUUS 色；`ConversationListScreen.kt:473-507` 68dp 自绘图标导航条在手机上替代 Miuix 导航；**P1-05** `StableOutlinedTextField` 在配置/输入中丢光标。这是 P1 风格的集中区，不只是 P2。 |
| `secretary_mode`/`settings`/`random`/`pick_home`/`pick_gallery`（951/970/1120/1127/1139） | `SecretaryShip*.kt` + `SecretaryShipPickScreen.kt` | 共享 wrapper，无整页分支 | 继续共享；**P1-04/P2-04** 的固定底距/静态顶栏；个别 `BlyyCard` 样式在 Miuix 下变普通卡（P2-05）。抽卡结果/大量权限与系统能力流程不应为视觉复制一套业务逻辑。 |
| `sd_resource_gallery`、`birthday_calendar`（1010/1019） | `SdResourceGalleryScreen.kt`、`birthday/BirthdayCalendarScreen.kt` | 共享 wrapper | 继续共享。`BirthdayCalendarScreen.kt:98` 的 tertiary 进度色说明 P1-01 bridge 会改变实际色；需要 contrast/状态回归。SD 资源页删除/重命名应延续原确认与失败反馈。 |
| `live2d`、`live2d/view`、`gameimport`、`gameimport/view`（1028/1106/1044/1069） | `Live2d*`、`gameimport/*` | 共享 wrapper；渲染器本体是 GL/WebView/Canvas 例外 | 不应把渲染器塞入 Miuix 卡片；只统一查看器 chrome/返回/状态反馈（P1-04、P2-04）。静态扫描未发现这些文件直接 raw M3 控件，但这不等于它们已成为 Miuix 专用页。 |

### 组件层速记

- `MiuixScreenBackground`、`MiuixPanel`、`MiuixSectionPanel`、`MiuixSettingsRow`、`MiuixListItem`：分组方向和 0.9.5 的风格大体一致；Section/Card 交给设置页 12dp gutter，未发现重复外壳的严重问题。`MiuixSectionPanel` 的 `icon` 参数在实现中未使用（`MiuixComponents.kt:429-452`），调用方传的图标都不可见，应删除参数或真正显示。
- `MiuixTopBar`：状态栏覆盖做对了（`SmallTopAppBar` 默认 inset）；缺滚动行为/宽度适配（P2-04）。返回/菜单描述硬编码（P2-06）。
- `MiuixSearchBar`：P1-06；`MiuixRootNavigationBar`：P2-03；`MiuixMenuSheet`：分组合理，P2-06/P2-09；`MiuixArchiveSwitcherSheet`：P2-06。
- `MiuixAdapters`：P1-01/P1-05/P1-07、P2-02/P2-05 的中心；其 M3 fallback 是旧主题必要的，不要在清理 Miuix 时顺手删掉旧主题分支。
- `BlyyCard`/`BlyyButton`（`BlyyDesignSystem` 与 `MiuixAdapters` 的同名重载）：P2-05；先治理入口，不然任何“我改了 Miuix 卡片”都可能改到未被目标页面使用的那个。

---

## 4. rc06 官方 API 核验与取舍

所有 API 以 `RC06`（v0.9.5-rc06，commit `5c732e1181e5d7d1d19b36fcd1c93fdc6cc5014e`）本地源码为准，不引用 0.9.0 文档。

| API | 核验到的 rc06 契约 | 本项目适配判断 |
|---|---|---|
| `TextField` | `basic/TextField.kt:87` 接收 `TextFieldState`，支持 `label/readOnly/lineLimits/leadingIcon/trailingIcon`。 | `BlyyTextField.kt:90-157` 已接对；`BlyyOutlinedTextField` 仍手搭 BasicTextField，`StableOutlinedTextField` 断掉选区（P1-05）。 |
| `SearchBar` / `InputField` | `basic/SearchBar.kt:80,157`；InputField 有 `onSearch`、`expanded/onExpandedChange`、`trailingIcon`，`SearchBar` 有返回折叠的 `NavigationBackHandler`。 | 用官方实现替 `MiuixSearchBar`，并接回 `onSubmitSearch`（P1-06）；它是“官方已有却自造”的明确一例。 |
| `SnackbarHostState` / `SnackbarHost` / `Snackbar` | `basic/Snackbar.kt:162,280,393`；自带多 snackbar 队列、触摸滑动退出、无障碍时长和 `liveRegion`。 | 替换 `MiuixAdapters` 的 M3 state + 手写 delay（P1-07）。目前根 Miuix Scaffold 无 `snackbarHost`，应补。 |
| `OverlayBottomSheet` / `OverlayDialog` | `overlay/OverlayBottomSheet.kt:56`、`OverlayDialog.kt:55`；均有 `show:Boolean`、`onDismissFinished`、默认 inset padding；不传 `if(show)` 包裹。 | `BlyyConfirmDialog` 的 state 思路正确；`BlyyFormDialog/BlyyDialog` 应迁到同样生命周期（P2-01）；不要再套自己的 nav/ime padding（P2-02）。 |
| `GlassNavigationBar` / `GlassNavigationItem` | `miuix-glass/.../GlassNavigationBar.kt:118,232`：items/selectedIndex/onSelect/backdrop/trailingAction/visible；`backdrop=null` 时禁用采样退回 surfaceContainer，不是“玻璃开关”；需用 `rememberLayerBackdrop()` 记录背景、底栏放在记录层之外。 | **可选增强，不是普通 `NavigationBar` 已废弃**。若上玻璃底栏，把 menu 放 `trailingAction`，用 `visible` 做隐藏动画，并解决 backdrop 记录/排除宿主；实施中。 |
| `MiuixIcons.Symbol.*` | `miuix-icons-symbol/.../icon/symbol/*.kt` + `toImageVector()`；`Warning/Check/Close/Favorite` 等名字不存在，需 `Error1/Ok/Close1/FavoritesFill` 等已核验名称。 | 当前只有 `Back`；使用统一 Symbol 映射或直接 Symbol（P1-09，实施中）。不要让业务层同时依赖两套视觉类型。 |
| `NavDisplay` / `rememberNavBackStack` | `miuix-nav/.../NavDisplay.kt:1111,1144`；需 `@Serializable NavKey`、可选 JVM21 的 `miuix-nav` 模块；当前 `app/build.gradle.kts` 没有声明它。 | **P2 架构机会，不建议本迭代大爆炸替换**。当前 AndroidX `NavHost`（`AppRoot.kt:350` 起）和共享过渡承担 40 路由；`NavDisplay` 不会自动解决页面内 M3，迁移前先修 P0/P1。若试点，先单条无共享元素的全屏子栈，并保留 back/state 所有者。 |

其他 rc06 变更评估：当前快照**没有** rc06 的 `OverscrollFactory.clipToBounds` 或 `rememberLayerBackdrop(onDraw=...)` 旧写法，因此不产生 RC06 迁移破坏；普通 `NavigationBar` 没有手写 64dp 高度，统一底部 inset 的 56dp 收益可随组件自动得到（但根壳层自己的条件隐藏是另一问题，见 P1-04）。

---

## 5. 落地拆分：哪些只改适配层，哪些抽公共组件，哪些独立页面

### 仅适配层（先止血，不复制页面）

- **P1-01**：`Theme.kt` + `MiuixAdapters.miuixTone` 的颜色桥、旧 M3 role 映射。
- **P1-09**：图标 Symbol 的单一语义映射；旧业务 ImageVector 不变。实施中。
- **P1-07 的 adapter 部分 / P2-02**：Snackbar、BottomSheet 的 inset/state 接口，把官方契约接上，而不是另写视觉。
- **P2-05 的保真部分**：适配器对 `colors/shape/border/disabled` 的语义映射或显式拒绝；不要把被丢的样式静默当成“Miuix 风格”。

### 应抽/收口公共组件

- **`MiuixPageTemplate`/`MiuixTopBar`**：唯一安全区结算、唯一 `MiuixScrollBehavior`、紧凑/宽屏标题策略；替代 `BlyyScreenScaffold` 固定 20dp 和页面里的固定 `AppSpacing` 底距（P1-04、P2-04）。这是多个页面共享，绝不该逐页复制。
- **输入/搜索**：官方 `TextField(state)` 的 String 兼容层（P1-05）、官方 `SearchBar/InputField` 封装（P1-06）；覆盖配置、聊天、表单。
- **反馈/弹层**：根 `SnackbarHost` + 页面 slot（P1-07）、稳定保活的 Dialog/Sheet 封装（P2-01/P2-02）；替换现在 `MiuixAdapters` 和 `BlyyDialog` 的两套生命周期/inset 逻辑。
- **共享卡片与导航 chrome**：`ShipCard` 的控件层（P0 共享部分）、筛选 Chip + 成对颜色（P1-08）、底栏/rail/菜单 action（P2-03）、`MiuixIconBadge` 合并与 metrics（P2-05）。
- **不要**为 Backup、About、AssistantConfig、IconSettings、Birthday、GuessHistory、PersonalScore、ShipDetail、SdResource、Secretary picker 复制整页；它们继续复用上面的模板和控件。

### 适合独立页面（保留单页业务/状态，重做渲染树）

1. **Settings**（已经是 `MiuixSettingsScreen`）：P1-02/P1-03/P2-08 在这里一次解决；不要再加第三个设置页，只清理父级重复 effect。
2. **Gallery**：顶栏已专用但 grid、筛选 sheet、错误条未完成。三档案/历史/筛选/大字体让它不适合只靠通用列表模板；由 Gallery owner 保留状态，页面内完成 Miuix 内容。
3. **Voice 族**（三个路由共用一个 `VoiceScreen`）：播放器、底栏、切歌、睡眠定时、分享、错误重试是高耦合媒体流；适合专用 Miuix 媒体页和专用底部 sheet，复用公共主题与反馈，不套通用设置模板。
4. **ShipGallery + StudentGallery/Overlays**：全屏查看、缩放、下载、换立绘/视频；共享同一个 Viewer chrome 设计，但页面渲染独立于普通表单。
5. **啾信/聊天族**（Chat + ConversationList + 配置的聊天部分）：气泡、左轨、附件、历史、编辑重发等是独立信息架构；目前 partial branch 造成的视觉混杂最多，应做独立 Miuix Chat 页族，公共的只留输入/弹层/菜单。
6. **首页已专用**：保留。把 `ShipCard` 的控件层拆成共享组件，避免下载/立绘/卡片各自演化。

### 推荐批次（每批可单独验证）

1. **批次 A（P0 共享）**：`ShipCard` 去 M3 控件、Gallery 错误条/FilterChip。验收：Miuix Home/Gallery 源码不再有活跃 `material3.*` import；截图 dark/light 无 Material ripple/菜单。
2. **批次 B（P0 专用页 + 啾信 P1-10）**：Voice + ShipGallery/StudentGallery 的 raw M3，以及 ChatSheets 的平台 Dialog。验收：每个路由真实可达处不再直用 M3/平台 Dialog，复测返回/键盘/大字体。
3. **批次 C（P1 基础）**：P1-04 壳层 insets 与底栏常驻、P1-05 输入、P1-06 搜索；验收：三键/手势/IME、配置中间插入文字光标不跳、IME 提交回调计数。
4. **批次 D（P1 设置/反馈/颜色）**：P1-02、P1-03、P1-07、P1-01；验收：设置诊断 refresh 1 次/Toast 1 次、清空先确认、Voice 错误可见且 effect 结束、M3 bridge 不再能被随便使用。
5. **批次 E（P1/P2 一致性）**：P1-08/P1-09/P2-01~09；验收：TalkBack 标签/选中、对比度、弹层底距、静态/宽屏截图。

---

## 6. 需实测的边界（源代码不能替代）

- **无障碍**：`MiuixTopBar`/`MiuixMenuSheet`/筛选按钮的纯数字标签、`BlyyTextField` clear、Archive SwitchPreference 走 TalkBack（焦点顺序、选中、错误播报）；fontScale 1.3/1.6/2.0、横屏、窄屏(360dp)与平板(>=840dp)，RTL。
- **Insets**：`enableEdgeToEdge`（`MainActivity.kt:93`）下三键导航、手势、displayCutout、横屏、键盘弹起；尤其是 Gallery 滚动隐藏/回弹、Voice 底部播放器、设置诊断尾项、AssistantConfig 表单、Dialog/Sheet 双重 inset。
- **输入**：中间插入/删除、全选替换、程序化清空/切会话、密码/验证码 transformation、IME action（P1-05/P1-06）；不要只测“能输入”。
- **反馈/返回**：Voice 错误 Snackbar 的可达性；popBackStack 后底栏/弹层状态；编辑模式返回（ConversationList 的 BackHandler）、选择/弹窗取消不清草稿。
- **主题**：dynamicColor on/off × dark/light/system、API<31 回退、Monet 色变化后所有 raw M3 页面和 bridge 的对比度；MiuixTheme 重建不应丢滚动/输入状态。
- **性能**：只有 P1-04 的“底栏显隐导致内容 inset/重排”可由结构确定；其余（重组、阴影、grid 首屏、菜单）用 baseline/Macrobenchmark 或 JankStats 实测后再定优先级。本报告没有运行数据，不声称 FPS 数值。

---

## 7. 实施者本次已处理候选项（不计作遗留）

以下是对快照后并行改动的记录，**不属于本审计要求继续实施的遗留项**；最终是否完成以新 diff + 编译/真机验证为准，本报告不对其新增代码做质量结论：

- **玻璃底栏/backdrop**：`MiuixComponents.kt` 引入 `GlassNavigationBar`/`GlassNavigationItem` 方向与 `LocalMiuixBottomClearance`（对应原 P2-03，并承接 P1-04 的底栏隐藏动画部分）。
- **icons-symbol**：新增 `MiuixSymbols.kt` 语义映射，`BlyyIcon` 与部分 `MiuixComponents` 图标改接官方 Symbol（对应 P1-09）。
- **菜单页/设置页改造**：实施者已声明在并行处理（对应原 P2-09 及 P1-02/P1-03/P2-08 的候选范围）。

本审查仅新建了本文件，未修改上述源码；快照后的新文件/新行号没有回填进上面的证据引用。
