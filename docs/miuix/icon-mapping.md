# Miuix 图标迁移映射（旧 Material / 自定义 vector → MiuixIcons.Symbol）

> 只读研究快照：旧图标统计与行号取仓库 `HEAD = 108e317`，未构建、未写业务源码。下表的“未接入”是研究时（129 个旧名 case）的快照；负责人随后已把缺口 18 项全部补入 `MiuixSymbols.kt`（最终 147 个旧名 case，含 3 个业务未使用别名），最终状态以第 4 节之后的“实施后补记”和源码为准。  
> 版本：`gradle/libs.versions.toml:53,112` 固定 `0.9.5-rc06`，`app/build.gradle.kts:281` 已声明 `miuix-icons-symbol`；本地源码为 `.work_tmp/miuix-src`（HEAD `108e317`，提交说明为升级到 0.9.5-rc06）。

## 0. 结论

- **规模**：`app/src/main/java` 的 UI 代码共有 **595 处** `Icons.*` 引用，**160 个全限定符号**，归并 `Rounded/Default/Filled/Outlined/AutoMirrored` 后是 **144 个语义基名**，分布于 **72 个文件**。其中 Miuix 专属文件直接使用 28 处 / 20 个基名；`Screen` 路由再定义 3 个；其余大量图标经 `BlyyIcon as Icon` 等 BLYY 适配入口进入 Miuix。
- **官方能力**：`miuix-icons-symbol` 确有 **580 个** `MiuixIcons.Symbol.<Name>`，按源码 category 为 Core 176、Content 374、Layout 30。不是 Material 的同名镜像；`Warning/Alert/Error/Success/Check/Home/Upload/Heart/Favorite/Star/Done/Close/Trash/List/Grid/Calendar/Clock/Person/User/Account/Bell` 等 Material 名不能直接当 Symbol 名写。
- **映射判定（研究快照）**：144 个 HEAD 基名中，**严格等价 56 个（296 处）**、**非 1:1 的官方最近替代 70 个（275 处）**、**研究时未接入 18 个（24 处）**。研究时已接入 126 个基名 / 571 处；下表保留这 18 项的候选说明。**实施后补记：18 项现已全部命中映射，Miuix 渲染边界的 144 个旧图标名不再走 `else -> icon`。** `等价`指保留核心含义/操作暗示，并非像素一致；`近似`即“无直接 1:1 等价、采用最接近官方 Symbol”。
- **优先处理**：先改 P0 的 Miuix 壳与全局渲染边界（Back/Menu/Search/Close/Return、Empty/Error、设置行、按钮），不要逐页散改。业务层继续持有原 `ImageVector`，只在 Miuix 渲染边界转换，旧两套主题才能零回归。若把 `Screen.icon` 或业务常量直接换成 Symbol，会同时改变旧主题。
- **最该优先验收/补矢量的非 1:1 项**：`Stop`（现 Pause）、`RepeatOne`/`Shuffle`（未接入）、`ArrowUpward`/`SwapVert`（现共用 ArrowDown，方向信息有风险）、`Lightbulb`（现 Flashlight）、`BrokenImage`/`ImageNotSupported`（现 NoContent）、`Bolt`（现 Flashlight）、`CloudSync`（现 AccountsSync）、`SwapHoriz`（现 SwapSmallWindows）。这些是语义质量风险，不等于构建错误；其余近似多可由上下文文案兜底。

## 1. 证据、口径与复现

### 1.1 旧图标统计

在仓库根目录、针对 `HEAD` 执行（工作树已有并行改动时，先以 `git worktree`/`git archive` 固定快照再复跑）：

```bash
git show -s --format='%h %s' HEAD
rg -o --glob '*.kt' 'Icons\.(?:AutoMirrored\.)?(?:Default|Filled|Outlined|Rounded|Sharp|TwoTone)\.[A-Za-z0-9_]+' app/src/main/java | wc -l
rg -o --no-filename --glob '*.kt' 'Icons\.(?:AutoMirrored\.)?(?:Default|Filled|Outlined|Rounded|Sharp|TwoTone)\.[A-Za-z0-9_]+' app/src/main/java | sort -u | wc -l
rg -o --no-filename --glob '*.kt' 'Icons\.(?:AutoMirrored\.)?(?:Default|Filled|Outlined|Rounded|Sharp|TwoTone)\.[A-Za-z0-9_]+' app/src/main/java | sed -E 's/.*\.([A-Za-z0-9_]+)$/\1/' | sort -u | wc -l
rg -o --glob '*.kt' 'Icons\.(?:AutoMirrored\.)?(?:Default|Filled|Outlined|Rounded|Sharp|TwoTone)\.[A-Za-z0-9_]+' app/src/main/java/com/azurlane/blyy/ui/miuix app/src/main/java/com/azurlane/blyy/ui/screens/MiuixSettingsScreen.kt | wc -l
```

上述四个数依次为 **595、160、144、28**。按文本前缀：Rounded 540、AutoMirrored 30、Default 18、Filled 4、Outlined 3。15 个基名存在多风格变体：`Close`、`DeleteSweep`、`Favorite`、`FilterList`、`Home`、`Info`、`List`、`Menu`、`Refresh`、`Search`、`ArrowBack`、`ArrowForward`、`CloudOff`、`OpenInNew`、`SearchOff`。迁移时按语义归并，不保留 Material 的 Rounded/Filled 风格分支。

| 旧入口切片（可重叠） | 处数 | 符号数 | 说明 |
|---|---:|---:|---|
| 全 UI 盘点 | 595 | 160 全限定 / 144 基名 | 72 个 `.kt` 文件 |
| Miuix 专属：`ui/miuix/*` + `MiuixSettingsScreen.kt` | 28 | 20 全限定 | 本轮硬编码最明确的一批 |
| `AppRoot.kt:128-130` 的 `Screen.icon` | 3 | 3 | `Home`、`AutoMirrored.Filled.List`、`Info`，经 `MiuixRootNavigationBar` 进入 `NavigationBarItem` |
| import `...miuix.BlyyIcon as Icon` 的文件 | 445 | 122 全限定 | `BlyyIcon(imageVector=…)` 是共享页面的主入口；其中高频 `Check` 20、`Close` 17、`Image` 16、`Person` 14、`Edit` 14、`Refresh` 13 |

全局适配入口还包括 `BlyyIconButton`（图标作为 content）、`BlyyButton`/`BlyyPrimaryButton`/`BlyySecondaryButton(icon=…)`、`BlyyEmptyState(icon=…)`、`BlyyConfirmDialog(icon=…)`、`BlyyListItem(leadingIcon/trailingIcon)`、`BlyySegmentedControl(options[].icon)`、`BlyySettingsRow(icon=…)`、`BlyySectionPanel(icon=…)`。注意：`BlyySectionPanel(icon=…)` 在 Miuix 分支的 `MiuixSectionPanel` 当前**没有消费 icon**，设置标题/行上的图标是 `MiuixIconBadge(...)` 或 `startAction` 显式传入的；不要只改这个形参就以为标题图标已迁移。

Miuix 专属基线中，只有 `MiuixComponents.kt:103` 的 `MiuixIcons.Symbol.Back` 已在用 Symbol；其余均是 Material `ImageVector`。`MiuixHomeScreen.kt:79` 的 `Favorite` 也仍是旧图标。

### 1.2 Symbol 名称、字重与 `toImageVector` 源码核对

- 名称清点：`.work_tmp/miuix-src/miuix-icons-symbol/src/commonMain/kotlin/top/yukonga/miuix/kmp/icon/symbol/` 下 580 个单图标 `.kt`，每个形如 `val MiuixIcons.Symbol.<Name>: VariableSymbol`；完整名单位于本文件附录 A（按源码 category 分组）。本表所有新 Symbol 名和候选名均已和这 580 个集合做精确字符串校验，未使用 Material 同名猜测。
- 字重：`.../symbol/VariableSymbol.kt:15-25` 实际定义 `Min=150f`、`Light=250f`、`Normal=305f`、`Regular=330f`、`Medium=430f`、`Demibold=500f`、`Max=700f`，不是只有 5 个档；允许连续值并 clamp 到 `[150,700]`。默认字重是各 symbol 的 `defaultWeight`（通常 `Regular=330f`）。
- 静态向量：`.../symbol/Symbol.kt:155-183` 的 `fun VariableSymbol.toImageVector(weight: Float = defaultWeight, defaultSize: Dp = 24.dp): ImageVector` 会 clamp 字重、按 `advanceWidthAt(weight) / emHeight` 生成可变宽 viewport、填 `defaultColor`（无则黑色），且 **`autoMirror = false`**。它只适合需要 `ImageVector` 的 API（`NavigationBarItem`、`GlassNavigationItem`、当前项目的 `BlyyIcon`/`ImageVector` 图标槽等）；不要在每次重组无缓存地调用。
- 动态 painter：`.../symbol/VariableSymbolPainter.kt:99-146` 的 `rememberSymbolPainter(symbol, weight, defaultSize)` 复用单个 Path，支持 tint/alpha；字重动画可用 weight lambda 重载减少重组，再用 Miuix `Icon(painter=…)`。
- 直接渲染：`.../symbol/Symbol.kt:38-81` 的 `Symbol(...)` 默认 `tint=Color.Unspecified`，无 `defaultColor` 的图标此时会画 **Color.Black**，深色主题必须显式传 `MiuixTheme.colorScheme.*` 或使用 `Icon(painter=…)` 继承 `LocalContentColor`。pinned 文档 `docs/guide/icons.md` 与 `docs/demo/.../IconDemo.kt` 的完整调用方式见 §5。

### 1.3 当前实现基准（不是另一套建议）

并行落地的 `ui/miuix/MiuixSymbols.kt`（138 行）以 `icon.name.substringAfterLast('.')` 作为旧基名，在集中函数 `miuixSymbolFor(icon)` 内用 `when` 映射并缓存 `ImageVector`，`else -> icon` 保留旧图标。文件实际读到 **129 个 case 标签**、**103 个不同目标 Symbol**：其中 126 个标签命中 HEAD 的 144 个业务基名，另外 3 个（`Block`、`DriveFileRenameOutline`、`Starred`）当前 HEAD 业务代码没有用到；因此 **126/144 已接入、18/144 未接入**。负责人消息中的“128 个”与实读 129 个标签的差额来自额外 case，本文以文件实际内容为准。全局入口由 `BlyyIcon` 边界调用 `miuixSymbolFor`，其他两套旧主题不经过该换算。

## 2. P0：Miuix 壳/专属视图里直接使用的 Material 图标（先验收这些）

下表行号是 `HEAD` 证据；路径除 `MiuixSettingsScreen.kt` 在 `screens/`、`AppRoot.kt` 在 `ui/` 外，均在 `ui/miuix/`。重复的标题/徽章合并为一行。新 Symbol 是 `MiuixSymbols.kt` 已落地的实际目标，不是本文另拟；判为“近似”的项无直接 1:1 等价。

| 旧图标（HEAD 位置） | 实际新 Symbol | 判定/理由 |
|---|---|---|
| `Icons.Default.Menu`（MiuixComponents.kt:135,588） | `Menu` | 等价；三横线；Rounded/Default/Filled 均归并到此 |
| `Icons.Rounded.Warning`（MiuixComponents.kt:307） | `Error1` | 近似；三角警告 → Error1 圆圈感叹号，错误提示更标准、三角轮廓丢失 |
| `Icons.Rounded.Search`（MiuixComponents.kt:489；MiuixGalleryTopBar.kt:118） | `Search` | 等价； |
| `Icons.Rounded.Close`（MiuixComponents.kt:505） | `Close1` | 等价；通用 ×；Close2 是缺口的圆，Close3 是方框 ×，勿按名字乱选 |
| `Icons.AutoMirrored.Rounded.ArrowForward`（MiuixComponents.kt:663） | `ChevronForward` | 近似；实际以 ChevronForward 折角替带杆箭头；方向一致、轮廓简化，RTL 要镜像 |
| `Icons.Rounded.FilterList`（MiuixGalleryTopBar.kt:87） | `Filter` | 近似；列表筛选与 FilterAlt 均统一用漏斗 Filter，不再区分线形/漏斗 |
| `Icons.Rounded.Favorite`（MiuixHomeScreen.kt:79） | `FavoritesFill` | 等价；已收藏 |
| `Icons.Rounded.Sailing`（MiuixSettingsScreen.kt:106） | `Compass` | 近似；帆船 → Compass 罗盘，保航行探索、丢船体 |
| `Icons.Rounded.AutoMode`（MiuixSettingsScreen.kt:133,153） | `ThemeCategories` | 近似；自动模式 → ThemeCategories 主题分类，自动/循环含义弱化 |
| `Icons.Rounded.Palette`（MiuixSettingsScreen.kt:175） | `Theme` | 近似；调色板 → Theme 主题，保“外观主题”动作；Miuix 的调色板形另叫 Background |
| `Icons.Rounded.Fullscreen`（MiuixSettingsScreen.kt:188） | `FullScreen` | 等价； |
| `Icons.Rounded.SwapHoriz`（MiuixSettingsScreen.kt:195） | `SwapSmallWindows` | 近似；双向切换 → SwapSmallWindows 小窗互换，实际语义是窗口切换，需验收 |
| `Icons.Rounded.CloudSync`（MiuixSettingsScreen.kt:202,210） | `AccountsSync` | 近似；实际用 AccountsSync 联系人同步，和云同步语义有偏差，仅作配置入口需验收 |
| `Icons.Rounded.PersonSearch`（MiuixSettingsScreen.kt:216,222） | `Search` | 近似；人+放大镜 → Search 放大镜，丢“人”的限定 |
| `Icons.Rounded.SmartToy`（MiuixSettingsScreen.kt:229,235） | `Ai` | 近似；机器人轮廓 → Ai 字标，仅保智能助手语义 |
| `Icons.Rounded.AppShortcut`（MiuixSettingsScreen.kt:242,248） | `Widget` | 近似；没有手机+快捷箭头，Widget 只保“桌面组件” |
| `Icons.Rounded.Backup`（MiuixSettingsScreen.kt:255,261） | `Backup` | 等价；层级备份 |
| `Icons.Rounded.BugReport`（MiuixSettingsScreen.kt:274） | `Report` | 近似；虫子 → Report 八角报告，仅保留“报告问题” |
| `Icons.Rounded.FileDownload`（MiuixSettingsScreen.kt:280） | `FileDownloads` | 等价；文件向下箭头 |
| `Icons.Rounded.DeleteSweep`（MiuixSettingsScreen.kt:297） | `Delete` | 近似；扫帚/清理星点 → 普通 Delete，弱化批量清理 |
| `Icons.Default.Home`（AppRoot.kt:128） | `HomeScreen` | 等价；官方示例用 HomeScreen 作为首页导航；HomeButton 是圆角方框，不选 |
| `Icons.AutoMirrored.Filled.List`（AppRoot.kt:129） | `ListView` | 等价；RTL 镜像子弹列 |
| `Icons.Default.Info`（AppRoot.kt:130） | `Info` | 等价；圆圈 i |

## 3. 完整旧 → 新映射表（144 基名，按出现频次降序，实际实现为准）

口径：次数包含同一行的两个图标（如 `if (...) A else B`）；“旧图标”列已归并风格变体，括号内列出该基名实际出现的风格前缀。`入口`列只列高频 3 个文件，非全部调用点；P0 逐行位置见 §2。`实际 Symbol`列与 `MiuixSymbols.kt` 一致；**未接入**表示 `when` 未命中、保留旧 `ImageVector`，其候选仅作后续补齐信息，不是已实现映射。

| 旧图标（风格） | 次 | 主要入口（HEAD） | 实际 Symbol | 判定 | 理由 / 未接入候选 |
|---|---:|---|---|---|---|
| `Close（Default/Rounded）` | 26 | ConversationSheets.kt:2、StudentGalleryOverlays.kt:2、ChatPanels.kt:2 | `Close1` | 等价 | 通用 ×；Close2 是缺口的圆，Close3 是方框 ×，勿按名字乱选 |
| `Check` | 22 | ConversationSheets.kt:4、ConfigCards.kt:3、JiuxinShipConfigScreen.kt:2 | `Ok` | 等价 | — |
| `Image` | 20 | SdResourceGalleryScreen.kt:2、ChatSheets.kt:2、ChatTopBar.kt:2 | `Image` | 等价 | — |
| `Person` | 17 | ConversationListScreen.kt:4、JiuxinShipConfigScreen.kt:2、ShipGalleryScreen.kt:2 | `Profile` | 等价 | 个人轮廓 |
| `SmartToy` | 15 | ChatBubbles.kt:4、JiuxinShipConfigScreen.kt:2、MiuixSettingsScreen.kt:2 | `Ai` | 近似 | 机器人轮廓 → Ai 字标，仅保智能助手语义 |
| `Edit` | 14 | ChatSheets.kt:3、ConfigCards.kt:3、GameImportTabs.kt:2 | `Edit` | 等价 | 方形铅笔；语音播放进度中没有单独改动 |
| `Refresh（Filled/Rounded）` | 14 | SdResourceGalleryScreen.kt:2、AboutScreen.kt:1、GalleryScreen.kt:1 | `Refresh` | 等价 | — |
| `BrokenImage` | 13 | ShipGalleryScreen.kt:2、StudentGalleryOverlays.kt:2、StudentGalleryScreen.kt:2 | `NoContent` | 近似 | 坏图 → NoContent 缺角空页，丢“裂开/损坏”的图片语义 |
| `Favorite（Filled/Rounded）` | 13 | ShipCard.kt:3、SecretaryShipModeScreen.kt:2、ShipContextMenuSheet.kt:2 | `FavoritesFill` | 等价 | 已收藏 |
| `DeleteOutline` | 12 | Live2dLibraryScreen.kt:4、GameImportTabs.kt:3、BackupRestoreScreen.kt:2 | `Delete` | 近似 | 轮廓垃圾桶 → 实心 Delete，保留删除动作 |
| `Search（Default/Rounded）` | 11 | AssistantScreen.kt:2、SdResourceGalleryScreen.kt:2、GallerySearchComponents.kt:2 | `Search` | 等价 | — |
| `ChatBubbleOutline` | 10 | ConversationListScreen.kt:4、ChatPanels.kt:3、ChatTopBar.kt:2 | `Messages` | 近似 | 轮廓气泡 → Messages 实心气泡，轮廓差异 |
| `Delete` | 10 | ConfigCards.kt:3、GuessHistoryScreen.kt:2、ChatSheets.kt:2 | `Delete` | 等价 | — |
| `ArrowForward（AutoMirrored.Filled/AutoMirrored.Rounded）` | 9 | SecretaryShipModeScreen.kt:2、AppChrome.kt:1、BlyyListItem.kt:1 | `ChevronForward` | 近似 | 实际以 ChevronForward 折角替带杆箭头；方向一致、轮廓简化，RTL 要镜像 |
| `CheckCircle` | 9 | SdResourceGalleryScreen.kt:2、SecretaryShipSettingsScreen.kt:2、AppChrome.kt:1 | `Ok` | 近似 | 圆形成功徽章 → Ok 裸勾，丢圆形强调 |
| `Key` | 9 | JiuxinShipConfigScreen.kt:3、ConfigSections.kt:3、ConversationSheets.kt:2 | `Key` | 等价 | — |
| `Menu（Default/Filled/Rounded）` | 9 | AppChrome.kt:2、BlyyComponents.kt:2、MiuixComponents.kt:2 | `Menu` | 等价 | 三横线；Rounded/Default/Filled 均归并到此 |
| `Psychology` | 9 | ConversationSheets.kt:3、ConfigSections.kt:3、JiuxinShipConfigScreen.kt:2 | `MindMap` | 近似 | 脑/人格 → MindMap 思维导图，仅“心智/AI 配置”联想 |
| `CloudDownload` | 8 | AppChrome.kt:2、SecretaryShipModeScreen.kt:2、Live2dLibraryScreen.kt:2 | `Download` | 近似 | 云下载 → Download 托盘下箭头，云轮廓丢失 |
| `Add` | 7 | ConversationListScreen.kt:3、ConversationSheets.kt:1、ChatInputBar.kt:1 | `Add` | 等价 | — |
| `Animation` | 7 | SdResourceGalleryScreen.kt:3、GameAssetViewerScreen.kt:1、GameImportTabs.kt:1 | `MotionPhoto` | 近似 | 没有通用动效圆箭头，MotionPhoto 只保“动态内容” |
| `ArrowBack（AutoMirrored.Filled/AutoMirrored.Rounded）` | 7 | BlyyComponents.kt:2、WatermarkCameraScreen.kt:2、ConversationListScreen.kt:1 | `Back` | 等价 | 返回；RTL 镜像 |
| `Bookmark` | 7 | ConfigSections.kt:5、ConversationListScreen.kt:1、ConfigCards.kt:1 | `Bookmarked` | 近似 | 实心书签 → Bookmarked（带勾），保留已收藏语义、轮廓有增笔 |
| `GraphicEq` | 7 | SecretaryShipSettingsScreen.kt:2、VoiceScreen.kt:2、VoiceCardPreviewOverlay.kt:1 | `SoundWave` | 等价 | 音频柱/波形 |
| `OpenInNew（AutoMirrored.Rounded/Rounded）` | 7 | ShipDetailScreen.kt:3、AboutScreen.kt:2、IconSettingsScreen.kt:2 | `OpenWithOtherApp` | 等价 | 外链/另开；RTL 镜像（原 AutoMirrored） |
| `SaveAlt` | 7 | GameImportTabs.kt:2、VoiceCardPreviewOverlay.kt:1、WatermarkEditorScreen.kt:1 | `Save` | 近似 | 另存/保存箭头 → Save 软盘形，保留保存动作 |
| `Star` | 7 | AppChrome.kt:2、GuessChrome.kt:2、GameStyles.kt:2 | `Starred` | 近似 | 实心星 → Starred 星形（描边观感），仍为收藏/评分 |
| `WarningAmber` | 7 | GameImportTabs.kt:4、Live2dLibraryScreen.kt:2、GameAssetViewerScreen.kt:1 | `Error1` | 近似 | 三角琥珀警告 → Error1 圆圈感叹号，三角轮廓丢失 |
| `Backup` | 6 | MiuixSettingsScreen.kt:2、SettingsScreen.kt:2、AppChrome.kt:1 | `Backup` | 等价 | 层级备份 |
| `EmojiEvents` | 6 | PersonalScoreScreen.kt:2、GuessGameComponents.kt:2、AppChrome.kt:1 | `Starred` | 近似 | 奖杯 → Starred 星标，成就/名次语义可读、奖杯轮廓丢失 |
| `Palette` | 6 | SettingsScreen.kt:2、MiuixSettingsScreen.kt:1、SecretaryShipSettingsScreen.kt:1 | `Theme` | 近似 | 调色板 → Theme 主题，保“外观主题”动作；Miuix 的调色板形另叫 Background |
| `Settings` | 6 | ConversationListScreen.kt:2、ChatTopBar.kt:2、AppChrome.kt:1 | `Settings` | 等价 | — |
| `ViewInAr` | 6 | GameImportTabs.kt:3、Live2dLibraryScreen.kt:2、AppChrome.kt:1 | `ViewInDocumentViewer` | 近似 | AR/立方体 → ViewInDocumentViewer 文档查看，只保“查看”泛化 |
| `Visibility` | 6 | SecretaryShipSettingsScreen.kt:2、GuessImageScreen.kt:1、GuessSkillScreen.kt:1 | `Show` | 等价 | 眼睛睁开 |
| `Warning` | 6 | BlyyComponents.kt:1、BlyyDesignSystem.kt:1、MiuixComponents.kt:1 | `Error1` | 近似 | 三角警告 → Error1 圆圈感叹号，错误提示更标准、三角轮廓丢失 |
| `AutoAwesome` | 5 | AppChrome.kt:1、GuessHistoryScreen.kt:1、VoiceScreen.kt:1 | `Ai` | 近似 | 星芒 → Ai 字标，AI 语义近似、闪光图形不同 |
| `Casino` | 5 | SecretaryShipRandomScreen.kt:3、SecretaryShipModeScreen.kt:2 | `GameConsole` | 近似 | 骰子 → GameConsole 手柄，仅保“游戏/随机玩法” |
| `DeleteSweep（Outlined/Rounded）` | 5 | ConfigSections.kt:2、MiuixSettingsScreen.kt:1、SettingsScreen.kt:1 | `Delete` | 近似 | 扫帚/清理星点 → 普通 Delete，弱化批量清理 |
| `Download` | 5 | AboutScreen.kt:1、BackupRestoreScreen.kt:1、ShipGalleryScreen.kt:1 | `Download` | 等价 | — |
| `Lightbulb` | 5 | GuessGameComponents.kt:3、GuessSkillScreen.kt:1、GuessSkillComponents.kt:1 | `Flashlight` | 近似 | 实际用 Flashlight 手电筒，仅形似、非提示灯泡，建议验收/补 |
| `PersonSearch` | 5 | MiuixSettingsScreen.kt:2、SettingsScreen.kt:2、AssistantConfigScreen.kt:1 | `Search` | 近似 | 人+放大镜 → Search 放大镜，丢“人”的限定 |
| `PlayArrow` | 5 | VoicePlayerBar.kt:2、GuessVoiceScreen.kt:1、ChatBubbles.kt:1 | `Play` | 等价 | — |
| `Sailing` | 5 | ShipCard.kt:2、SettingsScreen.kt:2、MiuixSettingsScreen.kt:1 | `Compass` | 近似 | 帆船 → Compass 罗盘，保航行探索、丢船体 |
| `SkipNext` | 5 | GuessImageScreen.kt:1、GuessSkillScreen.kt:1、GuessVoiceScreen.kt:1 | `Next` | 近似 | 媒体下一首三角+竖线 → Next 折角，保留向后/下一项 |
| `SwapHoriz` | 5 | ArchiveSwitcherSettingsDialog.kt:1、MiuixSettingsScreen.kt:1、SettingsScreen.kt:1 | `SwapSmallWindows` | 近似 | 双向切换 → SwapSmallWindows 小窗互换，实际语义是窗口切换，需验收 |
| `AppShortcut` | 4 | MiuixSettingsScreen.kt:2、SettingsScreen.kt:2 | `Widget` | 近似 | 没有手机+快捷箭头，Widget 只保“桌面组件” |
| `AutoMode` | 4 | MiuixSettingsScreen.kt:2、SettingsScreen.kt:2 | `ThemeCategories` | 近似 | 自动模式 → ThemeCategories 主题分类，自动/循环含义弱化 |
| `CloudSync` | 4 | MiuixSettingsScreen.kt:2、SettingsScreen.kt:2 | `AccountsSync` | 近似 | 实际用 AccountsSync 联系人同步，和云同步语义有偏差，仅作配置入口需验收 |
| `Error` | 4 | BlyyTextField.kt:1、AssistantConfigScreen.kt:1、ChatBubbles.kt:1 | `Error1` | 等价 | 圆圈感叹号 |
| `ErrorOutline` | 4 | SecretaryShipSettingsScreen.kt:2、StudentGalleryOverlays.kt:1、Live2dViewerScreen.kt:1 | `Error2` | 近似 | 轮廓错误 → Error2 圆圈感叹号变体，近似 |
| `History` | 4 | AppChrome.kt:1、GuessHistoryScreen.kt:1、GallerySearchComponents.kt:1 | `Recent` | 等价 | 最近记录时钟 |
| `List（AutoMirrored.Filled/AutoMirrored.Rounded）` | 4 | AppRoot.kt:1、JiuxinShipConfigScreen.kt:1、SecretaryShipModeScreen.kt:1 | `ListView` | 等价 | RTL 镜像子弹列 |
| `MusicNote` | 4 | AppChrome.kt:1、GuessHistoryScreen.kt:1、GuessVoiceScreen.kt:1 | `Music1` | 等价 | — |
| `Restore` | 4 | BackupRestoreScreen.kt:3、ShipContextMenuSheet.kt:1 | `BackupData` | 近似 | 恢复 → BackupData 备份数据/回滚形，保备份恢复语义 |
| `SdStorage` | 4 | SdResourceGalleryScreen.kt:2、SecretaryShipSettingsScreen.kt:2 | `AllSdCardData` | 近似 | SD 存储 → AllSdCardData，名称偏“全部SD卡数据”，保外置存储语义 |
| `Storage` | 4 | ConfigSections.kt:4 | `Data` | 近似 | 堆叠存储 → Data，保存储/数据含义 |
| `AddPhotoAlternate` | 3 | ChatSheets.kt:2、IconSettingsScreen.kt:1 | `Photos` | 近似 | 没有带加号的图片，Photos 只保“图片” |
| `BatteryStd` | 3 | Live2dViewerScreen.kt:2、Live2dViewerSheets.kt:1 | `Battery` | 等价 | — |
| `Cake` | 3 | BirthdayCalendarScreen.kt:2、AppChrome.kt:1 | `Gift` | 近似 | 无蛋糕，Gift 礼物只保“庆祝/赠礼” |
| `ChevronRight` | 3 | StudentGalleryScreen.kt:1、ConfigSections.kt:1、VoicePlayerBar.kt:1 | `ChevronForward` | 等价 | RTL 镜像；列表尾部可用 Next |
| `Clear` | 3 | BlyyTextField.kt:1、SecretaryShipSettingsScreen.kt:1、GuessGameComponents.kt:1 | `Clear` | 近似 | 实际用同名的 Miuix Clear（清扫/橡皮形），与 Material 的 × 不如 Close1 直观，需验收 |
| `Explore` | 3 | Live2dViewerSheets.kt:2、Live2dViewerScreen.kt:1 | `Compass` | 等价 | — |
| `FilterList（Default/Rounded）` | 3 | MiuixGalleryTopBar.kt:1、SecretaryShipPickScreen.kt:1、GallerySearchComponents.kt:1 | `Filter` | 近似 | 列表筛选与 FilterAlt 均统一用漏斗 Filter，不再区分线形/漏斗 |
| `Fullscreen` | 3 | GuessImageScreen.kt:1、MiuixSettingsScreen.kt:1、SettingsScreen.kt:1 | `FullScreen` | 等价 | — |
| `Github` | 3 | AppChrome.kt:1、Github.kt:1、AboutScreen.kt:1 | —（未接入） | 未接入 | 候选（未采用）：品牌例外，建议保留原自定义矢量；若必须通用符号：Link、Share、OpenWithOtherApp、HtmlViewer |
| `PhotoCamera` | 3 | AppChrome.kt:1、WatermarkCameraScreen.kt:1、WatermarkEditorScreen.kt:1 | `Camera1` | 等价 | 拍照/相机 |
| `QueueMusic` | 3 | VoicePlayLaterSheet.kt:2、VoiceScreen.kt:1 | —（未接入） | 未接入 | 候选（未采用）：Playlist、Music1、ListView、Notes |
| `Schedule` | 3 | BackupRestoreScreen.kt:2、Live2dViewerSheets.kt:1 | `Schedule` | 等价 | 日历打勾；备选 Timer（沙漏，不选） |
| `SearchOff（Outlined/Rounded）` | 3 | BlyyComponents.kt:1、AvatarFigurePickerScreen.kt:1、GalleryScreen.kt:1 | `SearchBoxClear` | 近似 | 搜索无结果 → SearchBoxClear 搜索清除，缺“放大镜+斜线” |
| `Shield` | 3 | GameImportTabs.kt:2、BackupRestoreScreen.kt:1 | `PrivacySecurity` | 近似 | 通用盾 → PrivacySecurity 隐私盾，安全语义接近但盾形变体 |
| `VisibilityOff` | 3 | GuessSkillScreen.kt:1、GuessVoiceScreen.kt:1、ConfigSections.kt:1 | `Hide` | 等价 | 眼睛斜线 |
| `ArrowDownward` | 2 | GameImportTabs.kt:2 | `ArrowDown` | 等价 | 仅向下箭头；升序见 ArrowUpward 缺口 |
| `ArrowUpward` | 2 | GameImportTabs.kt:2 | `ArrowDown` | 近似 | 实际与 ArrowDownward 共用 ArrowDown：只有向下字面，向上排序方向风险，需优先验收 |
| `Bedtime` | 2 | VoicePlayerBar.kt:2 | —（未接入） | 未接入 | 候选（未采用）：Sleep、QuietMode、AlarmMuted、Alarm |
| `Bolt` | 2 | Live2dViewerScreen.kt:2 | `Flashlight` | 近似 | 实际用 Flashlight 手电筒，仅形似闪电，不能等同充电闪电，优先验收 |
| `BugReport` | 2 | MiuixSettingsScreen.kt:1、SettingsScreen.kt:1 | `Report` | 近似 | 虫子 → Report 八角报告，仅保留“报告问题” |
| `CloudOff（Filled/Rounded）` | 2 | GalleryScreen.kt:2 | `NoNetwork1` | 近似 | 用 NoNetwork1 断网波纹，缺“云+斜线”组合 |
| `Crop` | 2 | GuessImageScreen.kt:2 | `Trim` | 等价 | 裁剪 → 剪刀 |
| `Description` | 2 | VoiceScreen.kt:1、ShipContextMenuSheet.kt:1 | `Notes` | 近似 | 文本文件 → Notes 便笺，保留文字内容语义 |
| `FavoriteBorder` | 2 | VoiceScreen.kt:1、Live2dViewerScreen.kt:1 | `Favorites` | 等价 | 未收藏 |
| `FileDownload` | 2 | MiuixSettingsScreen.kt:1、SettingsScreen.kt:1 | `FileDownloads` | 等价 | 文件向下箭头 |
| `FolderOpen` | 2 | SecretaryShipSettingsScreen.kt:1、Live2dLibraryScreen.kt:1 | `Folder` | 近似 | 打开文件夹 → Folder 普通文件夹轮廓，打开状态丢失 |
| `Headphones` | 2 | GuessVoiceScreen.kt:2 | `Earphones` | 等价 | — |
| `HeartBroken` | 2 | ShipCard.kt:1、ShipContextMenuSheet.kt:1 | `NotInterested` | 近似 | 裂心 → NotInterested（视觉就是裂心），名字不直观 |
| `Home（Default/Rounded）` | 2 | AppRoot.kt:1、SecretaryShipModeScreen.kt:1 | `HomeScreen` | 等价 | 官方示例用 HomeScreen 作为首页导航；HomeButton 是圆角方框，不选 |
| `ImageNotSupported` | 2 | GuessImageScreen.kt:1、StudentGalleryScreen.kt:1 | `NoContent` | 近似 | 图片不可用 → NoContent 缺角空页，原因表达变弱 |
| `Info（Default/Rounded）` | 2 | AppRoot.kt:1、GameImportTabs.kt:1 | `Info` | 等价 | 圆圈 i |
| `KeyboardArrowDown` | 2 | AssistantProfilePanels.kt:1、Live2dViewerScreen.kt:1 | `ExpandMore1` | 近似 | 向下箭头 → ExpandMore1 展开符号，形态以官方为准 |
| `KeyboardArrowUp` | 2 | BuildFilterSheet.kt:1、Live2dViewerScreen.kt:1 | `ExpandLess` | 近似 | 向上箭头 → ExpandLess 收起符号 |
| `Language` | 2 | ShipCard.kt:1、ShipContextMenuSheet.kt:1 | `Translate` | 等价 | 语言 → 翻译字标 |
| `PlayCircle` | 2 | Live2dLibraryScreen.kt:1、VoicePlayLaterSheet.kt:1 | `Play` | 近似 | 圆圈播放 → Play 裸三角，圆环丢失 |
| `RecordVoiceOver` | 2 | GuessVoiceScreen.kt:2 | `Recording` | 近似 | 播报/声波 → Recording 波形圆，保语音语义 |
| `ScreenRotation` | 2 | StudentGalleryOverlays.kt:1、Live2dViewerScreen.kt:1 | `RotateLeft` | 等价 | 旋转箭头 |
| `SelectAll` | 2 | GuessHistoryScreen.kt:1、Live2dLibraryScreen.kt:1 | `SelectAll` | 等价 | 多选全选 |
| `Send` | 2 | ChatInputBar.kt:1、ChatSheets.kt:1 | `Send` | 等价 | RTL 镜像（原 AutoMirrored） |
| `Share` | 2 | VoiceCardPreviewOverlay.kt:1、VoiceScreen.kt:1 | `Share` | 等价 | — |
| `TouchApp` | 2 | SecretaryShipSettingsScreen.kt:1、Live2dViewerScreen.kt:1 | `GesturePassword` | 近似 | 点击手指 → GesturePassword 手势锁，仅“触控/手势”联想 |
| `VideoFile` | 2 | StudentGalleryScreen.kt:2 | —（未接入） | 未接入 | 候选（未采用）：Video、ShortVideo、Movie、File |
| `VolumeUp` | 2 | ConfigSections.kt:1、Live2dViewerScreen.kt:1 | `VolumeUp` | 等价 | — |
| `Archive` | 1 | Live2dLibraryScreen.kt:1 | `File` | 近似 | 没有归档盒，File 只保“文件” |
| `ArrowBackIosNew` | 1 | Live2dViewerScreen.kt:1 | `Back` | 近似 | iOS 细折角改为 Miuix 完整返回箭头 Back |
| `AssignmentTurnedIn` | 1 | AssistantScreen.kt:1 | `Tasks` | 近似 | 剪贴板验收 → Tasks 勾选，丢剪贴板轮廓 |
| `Audiotrack` | 1 | VoiceScreen.kt:1 | —（未接入） | 未接入 | 候选（未采用）：Music1（直接等价）、Music2、SoundWave、Audio |
| `AutoStories` | 1 | ConfigSections.kt:1 | `Book` | 近似 | 故事书本 → 通用 Book，保留阅读语义 |
| `Build` | 1 | AssistantScreen.kt:1 | `Maintenance` | 近似 | 扳手 → Maintenance 维修工具，工具语义相近 |
| `CenterFocusWeak` | 1 | Live2dViewerScreen.kt:1 | `Scan` | 近似 | 弱对焦 → Scan 扫描框，仅保框形 |
| `ChatBubble` | 1 | Live2dViewerScreen.kt:1 | `Messages` | 近似 | 实心聊天气泡 → Messages，形态与对话一致 |
| `Checklist` | 1 | Live2dLibraryScreen.kt:1 | `Tasks` | 近似 | 清单 → Tasks 任务勾选，项目符号细节减少 |
| `ChevronLeft` | 1 | VoicePlayerBar.kt:1 | —（未接入） | 未接入 | 候选（未采用）：ChevronBackward（直接）、Back、JumpPrevious |
| `CloudUpload` | 1 | BackupRestoreScreen.kt:1 | `UploadCloud` | 等价 | — |
| `Code` | 1 | AboutScreen.kt:1 | `HtmlViewer` | 近似 | 尖括号代码 → HtmlViewer 的 </>，语义仍为源码/HTML |
| `ContentCopy` | 1 | AboutScreen.kt:1 | `Copy` | 等价 | — |
| `Deselect` | 1 | Live2dLibraryScreen.kt:1 | `Remove2` | 近似 | 取消勾选 → Remove2 圆减，失去勾选/列表语境 |
| `FilterAlt` | 1 | AssistantScreen.kt:1 | `Filter` | 等价 | 漏斗 |
| `FitScreen` | 1 | GameAssetViewerScreen.kt:1 | `FitToScreen` | 等价 | — |
| `GTranslate` | 1 | VoiceScreen.kt:1 | —（未接入） | 未接入 | 候选（未采用）：Translate（直接）、Google、GlobalVpn |
| `Gavel` | 1 | AboutScreen.kt:1 | `Prohibit` | 近似 | 法槌 → Prohibit 禁止标识，仅“规则/限制”泛化，许可页语境弱 |
| `Inbox` | 1 | BlyyDesignSystem.kt:1 | `Messages` | 近似 | 收件箱 → Messages，聊天/消息而非收件托盘 |
| `Insights` | 1 | PersonalScoreScreen.kt:1 | `DigitalStatistics` | 近似 | 趋势洞察 → DigitalStatistics 柱状统计，保数据含义 |
| `KeyboardArrowLeft` | 1 | BirthdayCalendarScreen.kt:1 | `ChevronBackward` | 等价 | RTL 镜像 |
| `KeyboardArrowRight` | 1 | BirthdayCalendarScreen.kt:1 | `ChevronForward` | 等价 | RTL 镜像 |
| `Mood` | 1 | Live2dViewerScreen.kt:1 | `Smile` | 等价 | — |
| `MoreVert` | 1 | VoicePlayerBar.kt:1 | —（未接入） | 未接入 | 候选（未采用）：More（直接）、MoreCircle、MoreSettings |
| `MusicOff` | 1 | VoiceScreen.kt:1 | —（未接入） | 未接入 | 候选（未采用）：RingtoneMuted、VolumeOff、MediaMuted、Music1 |
| `Pause` | 1 | VoicePlayerBar.kt:1 | —（未接入） | 未接入 | 候选（未采用）：Pause（直接，首选）、PlaybackSpeed、Stopwatch |
| `PhotoLibrary` | 1 | ShipContextMenuSheet.kt:1 | `Photos` | 等价 | 相册 |
| `PlayCircleFilled` | 1 | StudentGalleryScreen.kt:1 | —（未接入） | 未接入 | 候选（未采用）：Start、Play |
| `PlaylistPlay` | 1 | VoicePlayerBar.kt:1 | `Playlist` | 等价 | RTL 镜像 |
| `PushPin` | 1 | VoiceScreen.kt:1 | —（未接入） | 未接入 | 候选（未采用）：Pin（直接）、Location、Unpin |
| `Repeat` | 1 | VoicePlayerBar.kt:1 | —（未接入） | 未接入 | 候选（未采用）：Cycle、Refresh、RotateLeft、Reset |
| `RepeatOne` | 1 | VoicePlayerBar.kt:1 | —（未接入） | 未接入 | 候选（未采用）：Cycle、Reset、RotateLeft、Undo（都不能表达数字 1） |
| `Science` | 1 | AssistantScreen.kt:1 | `EducationTraining` | 近似 | 烧瓶 → EducationTraining 学士帽，仅“学习/助手”泛化 |
| `Shuffle` | 1 | VoicePlayerBar.kt:1 | —（未接入） | 未接入 | 候选（未采用）：Merge、Replace、Cycle、MoreConnections（均非随机） |
| `SkipPrevious` | 1 | VoicePlayerBar.kt:1 | —（未接入） | 未接入 | 候选（未采用）：JumpPrevious、ChevronBackward、Back |
| `StayCurrentPortrait` | 1 | StudentGalleryOverlays.kt:1 | —（未接入） | 未接入 | 候选（未采用）：Portrait、RotateLeft、LockScreen |
| `Stop` | 1 | ChatBubbles.kt:1 | `Pause` | 近似 | 方块停止 → Pause 双竖线，仅保“终止播放”控制、停止≠暂停，优先验收/补 |
| `Support` | 1 | AppChrome.kt:1 | `Help` | 等价 | 圆圈问号 |
| `SwapVert` | 1 | GameImportTabs.kt:1 | `ArrowDown` | 近似 | 上下排序 → 与 ArrowDownward 共用 ArrowDown，双向信息丢失，优先验收/补 |
| `Translate` | 1 | VoiceScreen.kt:1 | —（未接入） | 未接入 | 候选（未采用）：Translate（直接）、Google、GlobalVpn |
| `TrendingUp` | 1 | PersonalScoreScreen.kt:1 | `Financial` | 近似 | 实际用 Financial 财务符号，丢上升曲线；仅数据/成绩语境可暂用 |
| `Tune` | 1 | Live2dViewerScreen.kt:1 | `Tune` | 等价 | 滑杆调节 |
| `Update` | 1 | AboutScreen.kt:1 | `SystemUpdate` | 近似 | 更新 → SystemUpdate 粗下箭头，保更新方向 |
| `VerifiedUser` | 1 | AssistantConfigScreen.kt:1 | `AuthenticityCheck` | 近似 | 盾+勾 → AuthenticityCheck 认证章，保认证、盾形变化 |
| `VolumeOff` | 1 | Live2dViewerScreen.kt:1 | `VolumeOff` | 等价 | — |


## 4. 非 1:1 缺口、语义风险与补矢量清单

> **实施后补记（最终工作树）**：`Github→Link`、`QueueMusic→Playlist`、`Bedtime→Sleep`、`VideoFile→Video`、`Audiotrack→Music1`、`ChevronLeft→ChevronBackward`、`GTranslate/Translate→Translate`、`MoreVert→More`、`MusicOff→RingtoneMuted`、`Pause→Pause`、`PlayCircleFilled→Play`、`PushPin→Pin`、`Repeat/RepeatOne→Cycle`、`Shuffle→Merge`、`SkipPrevious→JumpPrevious`、`StayCurrentPortrait→Portrait` 已补入 `MiuixSymbols.kt`。这些是官方最近语义替代，不是手绘新矢量；其中 `RepeatOne`（缺数字 1 的循环）、`Shuffle`（双箭头语义弱）、`Stop→Pause` 仍列为下一轮补矢量优先级。下表“未接入”仅描述研究时快照。

### 4.1 计数口径

按工作树 `MiuixSymbols.kt` 的 `when` 实际读取：**126 个 HEAD 业务基名被映射到官方 Symbol，18 个没有命中而 `else -> icon` 保留旧 Material `ImageVector`**。126 个已接入项中，56 个为严格等价（296 处），**70 个为“无直接 1:1 等价、采用最接近官方 Symbol”**（275 处）。因此若把“缺口”专指后者，数量是 **70**；若把完全未接入也算入非等价，则合计 **88 个基名（70 近似 + 18 未接入）**。§3 的 144 行逐项已写明实际 Symbol 与理由，以下只列需要优先验收/补矢量的部分，不另起一套映射。

### 4.2 已接入但必须做视觉/语义验收的近似项

| 风险组 | 实际映射（基名 → 实际 Symbol） | 理由与验收意见 |
|---|---|---|
| 排序方向 | `ArrowUpward` → `ArrowDown`；`SwapVert` → `ArrowDown` | **高风险**：`ArrowUpward` 与 `ArrowDownward` 现在同形，升序按钮会与向下箭头混淆；`SwapVert` 的上下双向信息完全丢失。必须验收排序按钮或补一对同风格上下/双向排列矢量。 |
| 播放控制 | `Stop` → `Pause`；`RepeatOne` 与 `Shuffle` 未接入 | `Stop` 是“结束/停止”，`Pause` 是“暂停”，语义不等价；`RepeatOne` 无法用 `Cycle` 表达数字 1，`Shuffle` 无官方随机双箭头。音频/朗读控件是用户可感知的高频缺口。 |
| 充电/提示 | `Bolt` → `Flashlight`；`Lightbulb` → `Flashlight` | 手电筒轮廓虽形似闪电/灯泡，含义分别是照明，不是充电或猜题提示。至少优先给 `Lightbulb`、`Bolt` 验收；若上下文没有文字说明，应补矢量。 |
| 图像失败 | `BrokenImage`、`ImageNotSupported` → `NoContent` | `NoContent` 是缺角空文档，丢“坏图/不支持图片”的原因；看图/图库场景容易让用户误认为是空数据。适合补一个裂图或斜线图片家族，或保证旁边有明确失败文案。 |
| 云/切换 | `CloudSync` → `AccountsSync`；`SwapHoriz` → `SwapSmallWindows` | `AccountsSync` 是联系人同步、`SwapSmallWindows` 是窗口互换；只保留近似的“同步/切换”含义。设置行上下文尚可，按钮化或仅图标时必须补文案/矢量。 |
| 清除/返回造型 | `Clear` → `Clear`；`ArrowForward` → `ChevronForward`；`FilterList` → `Filter` | `Clear` 按基名直配但图形是 Miuix 清扫/橡皮形，不等于 Material ×；`ArrowForward` 从带杆箭头变折角；`FilterList` 统一成漏斗。属造型简化，建议与设计验收，不必阻塞。 |
| 其他语义近邻 | `Warning`/`WarningAmber` → `Error1`；`EmojiEvents` → `Starred`；`TrendingUp` → `Financial`；`Science` → `EducationTraining`；`Gavel` → `Prohibit`；`SmartToy` → `Ai`；`Inbox` → `Messages` 等 | 其余近似项（本表及 §3 合计 70 个）均属“含义可借上下文推断、轮廓不同”，逐项理由见 §3。多数有文字标签/行标题兜底，不建议第一轮全部造图。 |

> 备注：`Warning`/`WarningAmber` 选 `Error1` 是已在代码中采用的语义口径（错误优先于三角轮廓）；官方另有 `HighRiskCall` 为三角感叹号，仅作未来需要强调警告三角时的信息记录，不是本轮要求改映射。`Home` 实际已改为 `HomeScreen`，与官方 example 一致。`SwapHoriz` 实际是 `SwapSmallWindows`；`SwapSmallWindows` 是当前实现值，不是建议值。

### 4.3 需优先补矢量的应用私有清单（先清单，不写矢量代码）

按用户可见风险排序：**`Stop`、`ArrowUpward`、`SwapVert`、`Lightbulb`、`Bolt`、`BrokenImage`、`ImageNotSupported`、`RepeatOne`、`Shuffle`**（9 个）。这些对应当前已采用近似或未接入的控制，补完后可在 `miuixSymbolFor` 中替换对应结果，而不是改官方 Symbol 源或复制伪官方命名。次级可补：`CloudSync`、`SwapHoriz`、`CloudOff`、`SearchOff`、`PersonSearch`、`SmartToy`、`BugReport`、`Gavel`、`Science`、`MusicOff`、`QueueMusic`、`ViewInAr`（仍有官方近邻，先验收文本上下文）。

风格约束（实施清单）：单色、tint 可着色；线条/圆角/视觉面积与相邻官方 Symbol 在 20–24dp 一致；至少验证 `SymbolWeights.Regular=330f` 与 `Medium=430f` 的字面尺寸；以应用私有类型/命名空间维护，不冒充 `MiuixIcons.Symbol` 的依赖命名空间。**品牌例外**：`ui/icons/Github.kt` 的 `Icons.Rounded.Github` 是自绘 GitHub 品牌标志，官方没有等价品牌 symbol；建议保留其品牌矢量作为明确例外并接入同一 Miuix 边界，不要用 `Link`/`HtmlViewer` 丢掉品牌识别。本任务未写任何矢量路径代码。

### 4.4 当前未接入的 18 个（保持旧图标；候选仅登记，不改现有主表）

| 性质 | 未接入基名（官方候选，未采用） |
|---|---|
| 有直接官方候选，仅 `when` 尚未覆盖（7） | `Audiotrack`（Music1）、`ChevronLeft`（ChevronBackward）、`GTranslate`（Translate）、`MoreVert`（More）、`Pause`（Pause）、`PushPin`（Pin）、`Translate`（Translate） |
| 只有最近语义候选（10） | `Bedtime`（Sleep）、`MusicOff`（RingtoneMuted）、`PlayCircleFilled`（Start/Play）、`QueueMusic`（Playlist）、`Repeat`（Cycle）、`RepeatOne`（Cycle）、`Shuffle`（Merge）、`SkipPrevious`（JumpPrevious/ChevronBackward）、`StayCurrentPortrait`（Portrait）、`VideoFile`（Video） |
| 品牌保留（1） | `Github`（保留自定义品牌矢量；仅供交互语义的通用备选是 Link / HtmlViewer / Share） |

上表只是按工作树缺口列出的官方候选，当前实现仍未使用；`else -> icon` 会继续保留原 Material/自定义 vector。候选全部已对照官方 580 个 Symbol 名称。负责人可决定是否把 7 个“有直接候选”先接入，再决定 10 个近邻是否接入；这属于补齐当前实现，不是替代其已有映射。


## 5. 调用方式、统一尺寸/字重与无障碍实施建议

### 5.1 推荐调用方式（官方 API，均已按 pinned 源码核对）

依赖已经是 `implementation(libs.miuix.icons.symbol)`（`app/build.gradle.kts:281`，版本 `gradle/libs.versions.toml:53`）。官方提供三条渲染路径；本项目的共享业务层继续暴露 `ImageVector` 时用第 1 条，Miuix 原生布局需要自适应 tint 时用第 2 条，直接写新 Miuix UI 可用第 3 条。

```kotlin
// 1) ImageVector 槽（本项目 BLYYIcon / NavigationBarItem）：缓存，不要每次重组重建
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector

val searchIcon = remember {
    MiuixIcons.Symbol.Search.toImageVector(
        weight = SymbolWeights.Regular,
        defaultSize = 24.dp,
    )
}
// 交给现有 ImageVector 图标槽；Miuix Icon 的 tint 会覆盖黑色填充

// 2) Miuix 原生 Icon + painter：继承 LocalContentColor/tint/alpha，复用 Path
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
val painter = rememberSymbolPainter(
    symbol = MiuixIcons.Symbol.Search,
    weight = SymbolWeights.Medium,
    defaultSize = 20.dp,
)
Icon(painter = painter, contentDescription = null, modifier = Modifier.size(20.dp))

// 3) 直接 Symbol：无 defaultColor 的单色图标必须显式传主题 tint
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
Symbol(
    symbol = MiuixIcons.Symbol.Search,
    contentDescription = "搜索",
    weight = SymbolWeights.Regular,
    tint = MiuixTheme.colorScheme.onSurface,
    modifier = Modifier.size(24.dp),
)
```

- 导入按 per-symbol（`...icon.symbol.Search`）即可 DCE 友好的单图标属性；不要把 Material 名称当 Symbol 名，例如 `Check`/`Close`/`Home` 要分别写 `Ok`/`Close1`/`HomeScreen`。当前实现用 `icon.name.substringAfterLast('.')` 作键，天然把 `Rounded.Close`/`Default.Close` 归并；新增自定义图标若同名但语义不同，必须改用显式 key/白名单，避免误映射。
- `toImageVector(weight, defaultSize)` 的参数名和默认值以源码为准；它是静态 `ImageVector`，更改 `weight` 需要重新生成并缓存。当前 `miuixSymbolFor` 用 map 缓存默认 weight 的 `ImageVector`，在共享 `BlyyIcon` 边界一次性换算最省；不要将 `toImageVector()` 放到滚动列表每项重组里。
- `autoMirror = false` 是源码事实。迁移前依赖 `AutoMirrored` 的旧符号（本仓库有 `ArrowBack`、`ArrowForward`、`List`、`OpenInNew`、`PlaylistPlay`、`Send`、`KeyboardArrowLeft/Right`）在新 Symbol 路径上不会自动翻转。对有方向的导航/返回/列表尾箭头，按 `LocalLayoutDirection` 决定是否水平镜像；播放器跳转、音量、播放、相机等物理方向不要盲目镜像。RTL 需真机或 screenshot 验收，原 `Rounded` 非 AutoMirrored 的 `OpenInNew` 也不应无条件翻转。
- `Symbol(tint=Color.Unspecified)` 单色图默认黑色；`Miuix Icon(imageVector=...)` / `BlyyIcon` 自带 LocalContentColor/tint 处理。不要直接把 `toImageVector()` 结果交给不设 colorFilter 的原始 `Image`，否则深色模式可能黑图；若必须用原始绘制，给 `colorFilter=ColorFilter.tint(themeTint)`。
- `miuixSymbolFor` 建议对未命中 `when` 保留旧图标并记录一次调试日志/清单（新 icon 名）；不要静默替换为不相关官方图标。工作树实现已用 `else -> icon`，这和 18 个未接入清单相符。

### 5.2 统一尺寸/字重建议

建议以 **视觉高度 dp** 为准，不按笔画数硬编码；下表参考 HEAD 已有布局与 Miuix 组件默认值。字重使用官方令牌，不写 420 等散值。

| 场景 | 视觉图标高度 | 建议 weight（静态 toImageVector 用）/ 说明 |
|---|---:|---|
| TopAppBar 返回/菜单、顶部大图标 | 24dp | `Regular=330f`；选中/强调可按组件约定 `Medium=430f`，不要超过 `Demibold` |
| 底部 `NavigationBarItem` | 组件固定 26dp（`NavigationBarDefaults.IconSize`，源码 `NavigationBar.kt:437`） | 用组件尺寸，别强行压到 24；默认 `Regular=330f`；选中由组件 tint/文字权重表达，若改图重需生成选中缓存 |
| 搜索框前置/清空小图标 | 20dp | 前置 `Regular/Medium`，清空可用 `Medium`；保留 48dp IconButton 命中层 |
| 按钮带图标（Primary/Secondary） | 20dp | `Medium=430f`；与 17sp 按钮文字并排时略加粗避免轻飘 |
| MiuixIconBadge / 设置行/列表行图标 | 20dp（36dp 容器中央） | `Medium=430f` 推荐；目前代码硬编码 20dp，保持容器圆角 11dp 不放大图标 |
| 列表尾箭头/分段控件 icon | 18–20dp | 18dp 用 `Medium=430f`（例如 GalleryTopBar 当前 18dp）；尾箭头必须跟随组件 active tint |
| 空态图标 | 30dp（64dp 圆容器中央） | `Regular=330f`；空态是装饰，沿标题/描述即可，颜色用 `primary`/容器色 |
| 错误态/确认对话框图标 | 28dp | `Medium=430f`，使用 `onErrorContainer`/`error` 语义色，保持文字对比 |

- 尺寸令牌优先级：`NavigationBarDefaults.IconSize`/组件默认 > 现有组件硬编码（20/24/28/30dp）> 上游 Material 的 24dp 默认。不要通过 `Modifier.size` 放大点击区域；24dp 视觉图标放在 48dp `IconButton`/触控目标中央。`BlyyIconButton` 已有 `sizeIn(minWidth=48.dp,minHeight=48.dp)`，保留。
- `Symbol` 是可变宽设计（advance width 随权重变化）；布局用高度约束/允许固有宽度，别把图标 `Modifier.width(24.dp)` 压扁。若必须在方形 ImageVector API（如 `NavigationBarItem`）中使用，传 `defaultSize` 并让 `toImageVector` 生成宽高比，不手改 viewport。
- 字重比尺寸更能解决“20dp 看不清”：小尺寸统一 `Medium=430f`，大尺寸 `Regular=330f`；全项目先区分普通/强调两档即可，不必为每 icon 设不同数值。官方 `Normal=305f` 可作为更轻的基线，但不可用非官方动态 `wght` 声称已通过真机。

### 5.3 无障碍与状态

- **纯图标按钮必须保留/设置动作 `contentDescription`**：例如 TopBar 返回“返回”、搜索清除“清除”、仅图标删除“删除”、仅图标收藏“收藏/取消收藏”；`MiuixIconButton` 的 `Icon` 设文案。已有 `contentDescription=null` 的正确场景（旁边已有文本的按钮图标、设置行徽章、导航项标签、空/错态标题、菜单行图标）继续 null，避免 TalkBack 重复朗读。
- 导航 `NavigationBarItem` 已把标签作为语义（source `NavigationBar.kt` 内以相邻 label 命名、图标 contentDescription=null、role=Tab）；不要在图标上再套一个同名 description。
- 动态图标同时提供状态：`Favorite↔FavoriteBorder`、`Visibility↔VisibilityOff`、`Warning/Error` 不只靠红/黄颜色；颜色对比至少遵循非文本 3:1、文本 4.5:1。Miuix 的 `onSurfaceVariantActions` 在浅色仅 40% 黑时尤其要检查，不要把 `.copy(alpha=0.3f)` 再用于信息性图标。
- 点击层用 `IconButton`/`MiuixIconButton`，不要 `Modifier.clickable` 直接挂 `Icon`；会破坏语义角色、最小触控区和水波纹/按压反馈。禁用态通过组件 `enabled` 传色，不只降低 alpha。
- `Symbol(contentDescription != null)` 会在内部 `semantics { contentDescription; role=Role.Image }`；`rememberSymbolPainter` 仅负责画，语义仍由外层 `Icon`/`IconButton` 决定。使用 painter 时的文案放在 `Icon` 的 contentDescription 参数上，不要额外加一层 semantics 造成重复。



## 附录 A：`miuix-icons-symbol` 580 个 Symbol 全量名称（源码逐文件核对）

来源：`.work_tmp/miuix-src/miuix-icons-symbol/src/commonMain/kotlin/top/yukonga/miuix/kmp/icon/symbol/*.kt`。每个文件定义且仅定义一个 `val MiuixIcons.Symbol.<Name>: VariableSymbol`；共 580 个（Core 176 / Content 374 / Layout 30），与 `.work_tmp/miuix-src` 的 580 个 `.kt` 文件一一对应。使用方式不是 `MiuixIcons.Symbol.<Name>` 直接属性访问而没有 import：Kotlin 需要导入对应 per-symbol 扩展属性（如 `import top.yukonga.miuix.kmp.icon.symbol.Search`），再调用 `toImageVector()` 或 `rememberSymbolPainter`。

### Core（176）

```text
Add AddBookmark AddCircle AddFolder AiScan Alarm Album1 All Answer AppRecording Back Background Backup BankCards
Blocklist Book CallRecording Carrier ChevronBackward ChevronForward Child Clear Close1 Close2 CloudFill Community
Contacts ContactsBook ContactsCircle ConvertFile Copy Coupon Create Cut Delete Download Edit Email ExpandLess
ExpandMore1 Favorites FavoritesFill File FileDownloads Filter Folder FolderFill Forward Gift GridView Help Hide
HorizontalSplit Image Import Info InsufficientCloudStorageSpace Layers Link ListView Location Lock MapAlbum
MarkAllAsRead MarkAsRead MarkAsUnread MemoryFunction Menu Merge Messages Mic MicSlash MindMap MiniDrama Months More
MoreCircle MoveFile Movie Music1 Notes NotesFill Notifications Ok Paste Pause Phone Photos Pin Play Playlist
Promotions Read Recent Recording RecordingTape Redo Refresh Remove1 RemoveContact Rename Replace Reply ReplyAll Report
Reset Rocket RotateLeft Save Scan ScreenCapture ScreenMirroring Search SearchDevice SelectAll Send Settings Share
ShortVideo Show Sidebar Sort1 Starred Stopwatch Store Tasks Th1 Th10 Th11 Th12 Th13 Th14 Th15 Th16 Th17 Th18 Th19 Th2
Th20 Th21 Th22 Th23 Th24 Th25 Th26 Th27 Th28 Th29 Th3 Th30 Th31 Th4 Th5 Th6 Th7 Th8 Th9 Theme Timer TopDownloads
Translate Trim Tune Undo Unlock Unpin Unstar Update UploadCloud VerticalSplit VolumeOff VolumeUp Weeks WorldClock
Years ZoomOut
```

### Content（374）

```text
AccessControl Activity AddMarker AddWindow Address AfterSalesPolicy Ai AiCall AiWriting AlarmMuted AllSdCardData
Annotation AnnotationSettings AppData AppSettings AreaConversion Audio AuthenticityCheck BackupData BankCard Battery
BatteryNew100Charging BatteryNew100Normal BatteryNew10Charging BatteryNew10Normal BatteryNew20Charging
BatteryNew20Normal BatteryNew30Charging BatteryNew30Normal BatteryNew40Charging BatteryNew40Normal
BatteryNew50Charging BatteryNew50Normal BatteryNew60Charging BatteryNew60Normal BatteryNew70Charging
BatteryNew70Normal BatteryNew80Charging BatteryNew80Normal BatteryNew90Charging BatteryNew90Normal BeastMode Blacklist
BlinkingPrompt BluetoothHeadphones BluetoothMediaDevice BmiCalculator BookCourseSchedule Bookmark BookmarkSelected
Bookmarked BorderlessCanvas BottomSplitScreen1 BottomSplitScreen2 BurstShot Calculator Calories Camera1 Camera2
CameraPhone Car Card12 Card1SelectedPlus Card22 Card2SelectedPlus ChargingCase ChildSafetyMode CinematicEffect Close3
CollapseList Compress Computer ComputerBackupRestore ConnectionSpeed ControlCenter ConvertToGif CoolFeatures
CoolingFan CopyEditPoint CoverDisplay CreditSelection Currency CurrencyConversion Custom Cutout Cycle Data Date
DecorationMaintenance Desktop Device Dialer DigitalStatistics Discount DislikeSelected DisplayBrightness Document
DoodlePen DrawerListHandle ECard Earphones EarphonesDisabled EarphonesWithMicrophone EditSelection EditSubtitle
EducationTraining Error1 Error2 EvenNumberLicensePlateRestriction ExpandList ExpandMore2 ExpressDeliveryTakeout
Extract EyeProtection Face Feedback1 Feedback2 Financial FingerprintFacePassword FitToScreen Flashlight FlipPhone
FlipRight FoldingScreenMyDevice FreezePanes FrequentlyUsed FullScreen GameConsole GeneratePdf GesturePassword Gif
Glasses GlobalVpn Google GoogleLens HandwritingCalculator HangUp HapticIntensity Hd HealthyPhoneUsage HearingAid
HideSpeakerLabel HighRiskCall HighlighterPen HomeButton HomeScreen Hotspot HtmlViewer HybridPasswordWithFrame
IcMultiSplitScreen IcReference IcSmallWindow IcSmallWindowLandscape IcSplitScreenHorizontal IcSplitScreenVertical
IdCard IndoorSports Install InsuranceFinance IpAddress Iphone Item JumpNext JumpPrevious JumpToRecording Key Keyboard
KeyboardMouseSharing KeyboardStylus LargeScreenZone LeftEarbud LeftSplitScreen1 LeftSplitScreen2 LeicaMoment
LengthConversion LikeSelected LoanPromotion LockScreen Log1 Log2 MagicClone Maintenance MediaMuted MiHome Microphone
MobileNetwork MoreConnections MortgageCalculator MotionPhoto Mouse MultiScreen MultiSelect MultiSplitScreen Music2
MyDevice MyFeedback MyServices NameCalculation NewMessage NewWindow NoCardSelected NoContent NoDrivingRestrictions
NoNetwork1 NoNetwork2 NoOperation NoSunProtectionNeeded NotInterested NotSuitableForCarWash NotSusceptibleToCold
NotificationMuted NotificationReminders NotificationsStatusBar NumeralSystemConversion NumericPasswordWithFrame
OddNumberLicensePlateRestriction OpenWithOtherApp OutdoorSports OuterScreenApps OverseasMusic PadDevice PadMyDevice
PageDown PageUp Panorama PaperTexture PasteEditPoint PenPouch PersonalIncomeTaxCalculator Pet PhoneBackupRestore
PhoneIcon PlaybackSpeed Portrait Power Ppt PptNotes Print Printer Privacy PrivacyProtectionWatermark PrivacySecurity
Processor Prohibit QuickNotes QuietMode QuotationMarks Ram Raw RealEstateAgency RearScreen RecentTasks Remove2 Repair1
Repair2 RepairMode RepairPricing Resolution Restricted0 Restricted1 Restricted16 Restricted2 Restricted27 Restricted3
Restricted38 Restricted4 Restricted49 Restricted5 Restricted50 Restricted6 Restricted7 Restricted8 Restricted9
RightEarbud RightSplitScreen1 RightSplitScreen2 RingtoneMuted Router Satellite Schedule ScheduleManagement
ScreenCasting ScreenRecording ScreenSize Security1 Security2 SecurityEmergency SecurityStatus SelfieLine1
SharedMembers ShowSpeakerLabel SignalStrength Sleep Slideshow SlowMotion SmallWindow SmallWindowFold
SmartSpeakerWithScreen Smile Sort2 SoundVibration SoundWave Speaker SpeedConversion SpeedPlayback0Point5x
SpeedPlayback1x Start Steps StereoSpeaker Stylus SubnetMask SuitableForCarWash SuitableForHeavyJacket
SuitableForLightJacket SuitableForLongSleeves SuitableForShortSleeves SuitableForWindbreaker SunProtectionAdvised
SuperXiaoai SuperXiaoaiMuted Surround SwapSmallWindows Tags TakePhoto Talkback TemperatureConversion
ThirdPartyAppsData Thumbnail TimeLapse ToggleControlShortcut TopSplitScreen1 TopSplitScreen2 Tv TvSoundbar TvStereo
UmbrellaNeeded UmbrellaNotNeeded Underline UniversalRemote UppercaseNumerals UsageExperienceEvaluation UsageHelp Usb
UsbDriveBackupRestore VerySusceptibleToCold Video Videography ViewInDocumentViewer ViewWatchOnWrist Vlog
VolumeConversion Vr Waiting Wallet Wallpaper WearableUniversal WeatherForecastPlay Webcam WeightConversion
WholeHouseAudio Widget Wifi63Bars Wifi73Bars WiredHdmi Wlan WlanTechnicalStandard Xiaomi XiaomiCard XiaomiListen
XiaomiOneFingerLink XiaomiSmartBand XiaomiWatchRound XiaomiWatchSquare ZoomRing
```

### Layout（30）

```text
AccountsSync AddSetCircleBottom Album2 ArrowDown BatteryPowerSavingMode Bluetooth CallOutMenu CloseSetCircleBottom
Compass DailySelection DeletedApps ErrorCorrection ExpandSetCircleBottom Level Moments MoreSettings Next NextForward
NextSetCircleBottom OnThisDay Profile SearchBoxClear SidebarCollapse SidebarExpand SimilarFilter
SubtractSetCircleBottom SystemPersonalization SystemUpdate ThemeCategories TopNavigation
```

---

## 6. 2026-12-27 二次优化：语义匹配与去重

本轮针对实际 Miuix 渲染结果复查了「同页不同功能却同一图标」的问题，并利用官方 580 个 Symbol 中尚未使用的语义近邻重新分配。所有替换仍以 `MiuixIcons.Symbol.<Name>.toImageVector()` 为准，没有新增手绘矢量，也没有改业务层的 Material vector，旧主题渲染不变。

### 6.1 调整表

| 旧 Material 图标 | 调整前 Symbol | 调整后 Symbol | 选择理由 / 使用场景 |
|---|---|---|---|
| `ArrowForward` | ChevronForward | **NextForward** | 通用前进用独立箭头，避免与列表 Chevron 混淆 |
| `ArrowUpward` | ArrowDown | **PageUp** | GameImportTabs 升序；不能再向下 |
| `SwapVert` | ArrowDown | **Sort1** | 排序触发按钮用排序图标，与升/降箭头分离 |
| `DeleteSweep` | Delete | **DeletedApps** | 批量清理/清空，与单条删除区分 |
| `Warning`, `WarningAmber` | Error1 | **HighRiskCall** | 警告三角语义从错误圆分离；Error 仍 Error1 |
| `ChatBubbleOutline` | Messages | **NewMessage** | 与实心 ChatBubble 区分（Live2D 气泡开关 filled/outline） |
| `Inbox` | Messages | **Email** | 收件箱/空态与聊天气泡分离 |
| `PlayCircle`, `PlayCircleFilled` | Play | **Start** | 圆形播放入口与三角 PlayArrow 区分 |
| `AutoAwesome` | Ai | **AiScan** | 技能识舰娘（图像/技能识别）与啾信 AI 机器人 `Ai` 区分 |
| `Star` | Starred | **BookmarkSelected** | 普通收藏/关于星标与成绩榜奖杯分离；成绩榜保持 `Starred` |
| `Bolt` | Flashlight | **BatteryNew100Charging** | Live2D 状态“充电中”，手电筒语义错误 |
| `Lightbulb` | Flashlight | **Help** | 猜题/语音页“提示”，手电筒语义不符 |
| `Audiotrack` | Music1 | **Audio** | 音轨与一般音符合并改为独立 Audio |
| `ImageNotSupported` | NoContent | **ErrorCorrection** | 与 BrokenImage 的 NoContent 区分 |
| `AddPhotoAlternate` | Photos | **TakePhoto** | 添加图片动作与相册图库 Photos 区分 |
| `Gavel` | Prohibit | **Privacy** | 关于页许可/隐私语境，不再用禁止标志 |
| `Support` | Help | **MyServices** | 客服/助手入口，让 Help 专用于“提示” |
| `GTranslate` | Translate | **Google** | 翻译渠道标识，同时保留 Translate 给通用翻译 |
| `PersonSearch` | Search | **SearchDevice** | 人员/助手搜索与普通搜索分离 |
| `QueueMusic` | Playlist | **Music2** | 稍后播放队列与播放列表 Playlist 分离 |
| `RepeatOne` | Cycle | **Redo** | 单曲循环与顺序循环 Cycle 区分（官方无带数字 1 的循环） |
| `Sailing` | Compass | **MapAlbum** | 舰船/立绘占位与 Explore 罗盘分离 |
| `Stop` | Pause | **MediaMuted** | 聊天语音停止播放与播放器 Pause 区分 |
| `CloudDownload` | Download | **CloudFill** | 云下载入口与本地 Download 区分 |
| `CheckCircle` | Ok | **AuthenticityCheck** | 勾选圆与普通 Check/Ok 区分 |
| `VerifiedUser` | AuthenticityCheck | **SecurityStatus** | 认证用户盾牌与 CheckCircle 分离；Shield 保持 PrivacySecurity |

### 6.2 去重结果

按 `MiuixSymbols.kt` 的实际 `when` 统计（147 个旧名标签，其中业务实际引用 144 个）：

| 指标 | 调整前 | 调整后 |
|---|---:|---:|
| 147 个标签对应的目标 Symbol 数 | 114 | **137** |
| 目标 Symbol 重复组 | 25 | **10**（均为同义词/填充-描边变体） |
| 业务实际使用的重复目标组 | 见下说明 | **9 组、全部是同义词** |
| 同一文件内不同语义却撞图标 | 7 处 | **0 处** |

调整后仍共享同一官方 Symbol 的 10 组：`ArrowBack/ArrowBackIosNew`、`KeyboardArrowLeft/ChevronLeft`、`KeyboardArrowRight/ChevronRight`、`Delete/DeleteOutline`、`FilterList/FilterAlt`、`Warning/WarningAmber`、`Starred/EmojiEvents`（未用的旧别名与成绩榜）、`PlayCircle/PlayCircleFilled`、`AssignmentTurnedIn/Checklist`、`Language/Translate`。它们本来就是同义词或 filled/outline 双态，不造成同一页功能歧义。

### 6.3 实机检查

- 最终 APK `assembleDebug`、安装成功。
- 浅/深色功能中心页：`技能识舰娘` 改为 `AiScan`，`我的成绩榜` 为 `Starred`，与其余图标不再撞形。截图：`docs/miuix/redesign/icons/menu_light_final.png`、`menu_dark_final.png`。
- 语音页：进入播放条后连续点播放模式按钮 4 次，分别捕获单次/单曲循环/顺序循环/随机图标，显示为 Play、Redo、Cycle、Merge 四种不同形态；循环回原模式。截图：`docs/miuix/redesign/icons/voice_mode_0..3.png`、`voice_modes.jpg`。
- 最终构建编译与安装后 logcat 无应用 FATAL/ANR。
- 旧主题不经过 `miuixSymbolFor`，图标仍为业务层原 Material vector；本次只改 Miuix 渲染边界映射表。

> 备注：`CreditSelection` 曾在“我的成绩榜”试映射，实机显示为圆圈勾选、不象奖杯，已撤回并改用 `BookmarkSelected`（普通 Star）/`Starred`（EmojiEvents），避免为了去重牺牲语义；原 `MiuixSymbols.kt` 中 `Star` 的最终目标是 `BookmarkSelected`。
