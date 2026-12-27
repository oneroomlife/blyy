# 船坞顶栏玻璃化与滑动动画修复

> 范围：Miuix（0.9.5-rc06）主题下的船坞/Gallery 顶栏；同时收口这批 WIP 已引入的 Miuix 渐雾顶栏页面骨架（设置、功能中心、后宅、档案切换、备份、成绩、舰娘详情）。
> 基线：`02cbed1` + 交接时未提交的顶栏 WIP。`before/` 是交接时 WIP 的截图快照，**不是** `02cbed1` 的原始状态；`after/` 是第 2 轮交付构建的实机结果。
>
> **第 3 轮后续更新**：顶部静止状态下，船坞分段标签、搜索框与筛选按钮已改为始终玻璃，不再退回实底。本文关于“静止时退回实底”的描述和 `after/` 中的顶部截图是第 2 轮历史记录；最终行为、截图与边界见 [`../round3/README.md`](../round3/README.md)。

## 1. 结论

- **滑动动画丢失已修复**：Miuix 船坞顶栏重新使用 `topBarOffset/topBarAlpha` 驱动整条顶栏上滑、淡出；停止滚动 200ms 后回场。隐藏位移按实测顶栏高度计算，不再使用固定 `-300px`。
- **玻璃化补齐**：顶栏采用官方 `GlassTopAppBar` 渐进模糊底带，搜索框/筛选按钮使用官方 `glassPanel` 薄玻璃材质，档案切换使用 `GlassSegmentedTabRow`；第 2 轮静止在顶部时控件退回 `surfaceContainer` 实底，只有内容滚入顶栏下方才启用玻璃（第 3 轮已按要求改为始终玻璃，见 [`../round3/README.md`](../round3/README.md)）。
- **交互补齐**：Miuix 搜索框接通焦点回传；聚焦时不隐藏顶栏、命中建议时出现可点空白收起的遮罩、点空白/选建议后建议面板消失。建议面板不计入网格顶部内边距，输入时网格不再跳动。
- **大字号适配**：1.3× 保留标题统计副标题；1.5× 及以上只保留标题，避免 Miuix 紧凑顶栏的 52dp 标题区被副标题挤出屏幕顶部。2.0× 已实测标题完整显示。
- **共享骨架回归修复**：后宅 `PullToRefresh` 刷新头从顶栏下方展开；`MiuixGlassScreenScaffold` 只向顶栏子树提供 backdrop/scrollBehavior；通用 `MiuixTopBar` 改用官方默认 `bandBrush`。

## 2. 动画丢失的根因

交接 WIP 在 `GalleryScreen` 的 Miuix 分支做了两件事：

```kotlin
translationY = if (isMiuixGallery) 0f else topBarOffset
alpha = if (isMiuixGallery) 1f else topBarAlpha
```

`isTopBarVisible`、`topBarOffset`、`topBarAlpha` 和 200ms 回场逻辑本身都还在，底部导航也仍随 `onScrollStateChange` 收起；因此不是滚动状态或 spring 失效，而是 Miuix 分支把动画输出强制静音了。顶栏一直停在原位，用户看到的就是“滑动动画丢失”。

修复后（`GalleryScreen.kt:521-529`）：

```kotlin
translationY = topBarOffset
alpha = topBarAlpha
```

Miuix 的隐藏目标改为 `-headerHeightPx`（含状态栏/搜索/标签的实测高度），高密度、横屏或大字体下都能整条移出屏幕。旧两套主题继续使用原 `AppSpacing.TopBar.HideOffsetPx`，路径不变。

## 3. 规范依据与最终设计

### 3.1 官方组件用法

| 设计点 | 采用的 Miuix 规范/示例 | 代码落点 |
| --- | --- | --- |
| 整条顶栏 | `GlassTopAppBar(expandable = false, progressiveBlur = true)`；底带与按钮材质跟随真实重叠状态 | `MiuixGalleryTopBar.kt:124-152` |
| 重叠状态 | 官方显式 `isContentScrolled` 重载；船坞直接传 `gridState.canScrollBackward` 的 `derivedStateOf`，不依赖 `ScrollBehavior` 是否收到 `nestedScroll` | `GalleryScreen.kt:140-143`、`MiuixGalleryTopBar.kt:127` |
| 顶栏底带 | 官方默认 `GlassTopAppBarDefaults.bandBrush(surface)`：渐隐从底边内侧开始，向顶栏下方延伸 `BandOverhang` | `MiuixComponents.kt:140-160`、`MiuixGalleryTopBar.kt:124-132` |
| 档案标签 | `GlassSegmentedTabRow` 放进 `bottomContent`，继承顶栏采样源；第 2 轮为 `surfaceAlpha = if (isContentScrolled) 1f else 0f`，第 3 轮固定为 `1f` | `MiuixGalleryTopBar.kt:230-238` |
| 搜索框/筛选按钮 | 官方 `Modifier.glassPanel(GlassMaterials.puredThinGlass, GlassEdgeStrokes.Small*, shading = false)`；第 2 轮仅滚动后传入 backdrop，第 3 轮始终传入；无 backdrop/API<33 时回退 `surfaceContainer` | `MiuixGalleryTopBar.kt:381-408` |
| 背景采样 | 内容层用局部 `rememberLayerBackdrop()` 录制；顶栏、玻璃搜索/筛选、标签栏、建议面板都在录制层之外；顶栏不采样自己 | `GalleryScreen.kt:383-390`、`MiuixComponents.kt:266-280` |
| 大标题/标题 | `expandable = false` 保持紧凑标题，不叠加折叠+自建隐藏两套动画 | `MiuixGalleryTopBar.kt:124-132` |

没有手写 AGSL/shader；搜索框与筛选按钮的玻璃外壳只是组合官方 `glassPanel` 材质。

### 3.2 顶栏层级

```text
GalleryScreen
├─ 内容录制层 Box：layerBackdrop(galleryBackdrop) + 背景 surface
│   ├─ LazyVerticalGrid（contentPadding.top = 实测稳定顶栏高 + 8dp）
│   ├─ 空/错/加载态
│   └─ 搜索遮罩（有建议时显示，点击仅清焦点）
└─ 顶栏 Column：graphicsLayer { translationY = topBarOffset; alpha = topBarAlpha }
    └─ GlassTopAppBar（在 backdrop 录制层之外）
        ├─ title / subtitle（官方排版）
        └─ bottomContent
            ├─ 行：玻璃搜索框（weight 1）+ 玻璃筛选按钮
            ├─ GlassSegmentedTabRow（2 个以上档案标签时）
            └─ 建议面板（仅聚焦且有命中时；临时覆盖层）
```

关键点：

- 顶栏与内容层是兄弟节点；顶栏不在 `layerBackdrop` 子树里，不会出现自采样。
- 第 2 轮：`isContentScrolled` 不跟顶栏显隐变化，内容滚到顶栏下方后，顶栏回场时玻璃立即出现；回到列表顶部后底带和玻璃控件淡出回实底。第 3 轮：玻璃控件始终显示，`isContentScrolled` 只影响顶栏底带等滚动相关材质。
- 隐藏期间进度仍由 `LazyGridState` 驱动，不需要额外 `MiuixScrollBehavior` 或 `nestedScroll` 连接；避免与 LazyGrid/PullToRefresh 竞争。
- 内容网格的顶部内边距取“无建议时”的稳定栏高；建议展开不推动网格，只在顶栏内部覆盖并加深色遮罩（见 `after/gallery_search_light.png`）。

### 3.3 搜索交互补齐

- `AdaptiveGalleryTopBar` 现在把 `isSearchFocused / onSearchFocusChange / searchFocusRequester` 转发给 Miuix 顶栏。
- 搜索 `BasicTextField` 挂 `.focusRequester(...).onFocusChanged { ... }`（`MiuixGalleryTopBar.kt:312-319`）。
- 建议面板只在 `isSearchFocused && searchInput.isNotBlank() && suggestions.isNotEmpty()` 时显示；遮罩条件按 Miuix/旧主题分别计算（`GalleryScreen.kt:300-307`），避免“背景变暗但顶栏下没有面板”。
- 点击遮罩 → `clearFocus()` → 建议面板与遮罩一起收起，输入保留、列表保持原位置。
- 搜索聚焦期间原“顶栏不隐藏”的保护重新生效。

### 3.4 大字号

Miuix 紧凑顶栏把标题+副标题整体在 52dp 内居中（上游 `TopAppBar.kt`）。标题 20sp + 副标题 14sp 在 1.3× 时约 53dp，仍可显示；1.5× 起会从顶部溢出。处理（`MiuixGalleryTopBar.kt:95-99`、`MiuixComponents.kt:136-138`）：

```kotlin
val accessibleSubtitle = if (LocalDensity.current.fontScale <= 1.3f) subtitle else ""
```

- 1.0× / 1.3×：保留“共 N 位 · 全部 M 位”并已截图验证。
- 2.0×：只显示标题，标题不再被裁切（`after/gallery_top_light_font20.png`）；搜索、筛选、标签仍随字号放大。

### 3.5 共享顶栏骨架与首页刷新

- `MiuixGlassScreenScaffold` 只把 `LocalMiuixTopBarBackdrop/LocalMiuixTopBarScrollBehavior` 包在顶栏子树外（`MiuixComponents.kt:266-280`），页面深层再出现的 `BlyyTopBar` 不会误用同一采样源。
- `MiuixTopBar` 的 `GlassTopAppBar` 改用官方默认底带，不再自造渐变；导航/返回按钮使用 `GlassIconButton`。
- `MiuixHomeScreen` 给 `PullToRefresh` 传 `contentPadding.top = 顶栏高度`（有错误横幅时不重复偏移），刷新头从顶栏下方展开（`MiuixHomeScreen.kt:137-151`，`after/home_pull_refresh_contact.jpg`）。
- 旧主题继续走原 `BlyyScreenScaffold` 分支，不经过这些 Miuix 组件。

## 4. 主要改动文件

| 文件 | 改动 |
| --- | --- |
| `app/src/main/java/com/azurlane/blyy/ui/screens/GalleryScreen.kt` | 恢复顶栏 `translationY/alpha` 动画；按实测高度隐藏；派生 `isContentScrolled`；局部 backdrop；Miuix 建议遮罩条件；移除无效的 nestedScroll 绑定 |
| `app/src/main/java/com/azurlane/blyy/ui/miuix/MiuixGalleryTopBar.kt` | 重写为官方 `GlassTopAppBar` + 玻璃搜索/筛选 + `GlassSegmentedTabRow`；焦点回传；建议稳定高度；大字号副标题守卫 |
| `app/src/main/java/com/azurlane/blyy/ui/screens/gallery/GalleryTopBar.kt` | Miuix 分支转发焦点/滚动参数 |
| `app/src/main/java/com/azurlane/blyy/ui/miuix/MiuixComponents.kt` | 官方默认底带；只向顶栏提供 locals；`MiuixTopBar` 大字号副标题守卫 |
| `app/src/main/java/com/azurlane/blyy/ui/miuix/MiuixHomeScreen.kt` | 刷新头避让覆盖层顶栏 |
| `app/src/main/java/com/azurlane/blyy/ui/components/BlyyDesignSystem.kt`、`MiuixSettingsScreen.kt`、`MiuixMenuScreen.kt`、`MiuixArchiveSwitcherScreen.kt`、`BackupRestoreScreen.kt`、`ShipDetailScreen.kt`、`PersonalScoreScreen.kt` | 交接 WIP 中的 Miuix 玻璃顶栏骨架与内容 padding 适配；本轮保留并验证 |

未接触 `AppRoot` 的底栏采样、主题配色、ViewModel/数据库逻辑。

## 5. 验证

### 5.1 构建

```bash
./gradlew.bat :app:assembleDebug --console=plain
```

最终结果：`BUILD SUCCESSFUL in 44s`（`after/build.log`）。设备安装 debug APK 后完成以下实机验证：

- 设备：`127.0.0.1:16480`，Android 15 / API 35，720×1280 @ 240dpi。
- 应用：`com.azurlane.blyy` 3.2.0 debug，Miuix 主题。
- 字体、深浅色用系统设置切换并重开应用；旋转用 `user_rotation` 锁定后切换 0/1。

### 5.2 视觉与交互

| 场景 | 结果 | 证据 |
| --- | --- | --- |
| 浅色、列表顶部（第 2 轮） | 标题/统计、实底搜索+筛选、分段标签；内容从顶栏下方开始。第 3 轮顶部控件改为玻璃：`../round3/after/gallery_top_light.png` | `after/gallery_top_light.png` |
| 浅色、滚动后停手 | 顶栏回场；渐进模糊带 + 玻璃搜索/筛选 + 玻璃标签；标题/统计可读。第 3 轮滚动后：`../round3/after/gallery_scrolled_light.png` | `after/gallery_scrolled_light.png` |
| 深色、顶部/滚动后 | 黑底、深色玻璃控件与模糊底带正常，无白块/低对比。第 3 轮顶部/滚动后：`../round3/after/gallery_top_dark.png`、`../round3/after/gallery_scrolled_dark.png` | `after/gallery_top_dark.png`、`after/gallery_scrolled_dark.png` |
| 1.3× 字体 | 标题+统计完整，搜索/标签不挤压；滚动后标题不被裁切。第 3 轮顶部玻璃：`../round3/after/gallery_top_light_font13.png`、横屏 `../round3/after/gallery_top_light_font13_landscape.png` | `after/gallery_top_light_font13.png`、`after/gallery_scrolled_light_font13.png` |
| 2.0× 字体 | 自动隐藏统计副标题，标题完整显示；搜索/标签仍可读 | `after/gallery_top_light_font20.png` |
| 横屏 853×480dp | 顶栏仍居中、三档案标签等宽显示、横向无双重 inset | `after/gallery_top_light_landscape.png`、`after/gallery_scrolled_light_landscape.png` |
| 搜索建议 | 输入 `U` 出现 5 条建议；遮罩生效；下方网格保持在原位置，只在面板下方露出 | `after/gallery_search_light.png` |
| 点空白收起 | 网格回到顶部位置，输入 `U` 保留，面板/遮罩消失 | `after/gallery_search_dismissed_light.png` |
| 选建议 | 点 `U-2501` 后输入变为 `U-2501`，列表过滤为 1 位，焦点清空 | 实机验证（未单独归档截图） |
| 筛选 / 档案切换 | 筛选面板正常打开；切到“学生”后标题/统计/标签/底栏“成员”同步，选中态可辨 | 实机验证 |
| 通用页面滚动 | 菜单、设置的标题/返回玻璃按钮/渐雾底带正常；页面可滚动，返回可用 | `after/menu_scrolled_light.png`、`after/settings_scrolled_light.png` |
| 首页下拉刷新 | 刷新头从顶栏下方展开并完成刷新（临时添加 U-2501 誓约用于触发，测试后已解除） | `after/home_pull_refresh_contact.jpg` |

### 5.3 滑动动画

- 录屏：`after/gallery_scroll.mp4`（6 秒，720×1280）。
- 抽帧联系表：`after/gallery_scroll_contact.jpg`。可看到顶栏整体上移淡出 → 内容满屏继续滚动 → 停手后整条顶栏回场并呈现玻璃底带/玻璃控件。
- 与 `before/gallery_scrolled_light.png` 对照：修复前滚完顶栏仍在原位、搜索/筛选/标签是不透明实底；修复后顶栏有完整隐藏/回场动画，且控件为玻璃态。
- 回场逻辑保持：`isScrollInProgress` 为真且离开顶部（index=0 / offset<50）时隐藏；停手 200ms 后恢复；搜索聚焦期间不隐藏。

### 5.4 稳定性

```bash
adb -s 127.0.0.1:16480 logcat -d -t 4000 | grep -E "FATAL EXCEPTION|Process: com.azurlane.blyy|ANR in com.azurlane.blyy"
```

结果 0 条（`after/logcat_fatal_check.txt`）。测试结束已还原：`font_scale=1.0`、浅色、自动旋转；临时誓约已解除。

## 6. 已知边界

1. **API<33 未在本轮低版本设备实机运行**：`GlassTopAppBar`、`GlassSegmentedTabRow`、`glassPanel` 内部均会在不支持 RuntimeShader 时回退（实底/静止轨道），代码按官方 API 使用；现有 debug 降级开关只覆盖底栏玻璃，未覆盖页面顶栏，因此本轮只做了静态核对。
2. **未做帧耗时/Perfetto 结论**：玻璃顶栏会同时用到内容录制、顶栏渐进模糊和控件玻璃层；视觉/交互已实测，但没有宣称帧率或中低端机性能达标。
3. **Miuix 内联搜索仍只显示名称建议**：旧主题的历史词条面板没有迁入 Miuix 顶栏；本轮补齐了焦点、遮罩、建议与提交链路，未扩展历史面板。
4. **旧两套主题未做本轮四象限回归**：`GalleryScreen` 的动画/隐藏位移改动是按 `isMiuixGallery` 条件分支，旧主题路径仍用原常量与原 `windowInsetsPadding`；本轮截图与动画证据均为 Miuix。
5. **通用页面 caller actions 未统一玻璃化**：`MiuixTopBar` 的返回/菜单已使用 `GlassIconButton`；调用方自己传入的 `actions` 保持原组件，未在本轮逐个改造（例如舰娘详情的操作按钮）。

## 7. 证据目录

```text
docs/miuix/redesign/topbar/
├─ README.md
├─ compare_scrolled_light.jpg  修复前（WIP，左）与修复后（右）滚动停手后的并排示意
│                              （左图当时仅启用 2 个档案标签，右图启用 3 个；非逐像素对照）
├─ before/  交接 WIP 的 16 张旧截图（含动画缺失时的船坞、通用顶栏页面与 scaffold 联系表）
└─ after/   第 2 轮交付构建的截图、录屏、抽帧、构建日志、logcat 检查（顶部实底为该轮行为）
```
