# 第 3 轮 Miuix 细节优化

> 反馈范围：① 船坞分段标签等组件没有玻璃模糊效果；② 看图识舰娘的“获取提示”等按钮和输入框颜色过灰；③ “游戏结算”弹窗信息显示不全 / 被裁切。
> 运行环境：Android 15 / API 35，`127.0.0.1:16480`，720×1280 @ 240dpi（竖屏 480×853dp，横屏 853×480dp）。最终 APK 为 `app-debug.apk`（66 MB，2026-12-27 16:14 构建，已安装验证）。
> 本轮只改 Miuix 分支与 Miuix 适配组件，旧主题路径保持原样；工作区改动未提交。

## 1. 结果速览

| # | 反馈 | 根因 | 本轮修复 | 修复后证据 |
| --- | --- | --- | --- | --- |
| 1 | 船坞顶部分段标签、搜索/筛选未用玻璃 | `GlassSegmentedTabRow(surfaceAlpha = if (isContentScrolled) 1f else 0f)`；搜索/筛选用 `activeBackdrop = backdrop.takeIf { isContentScrolled }`，停在顶部时统一退回实底 | `surfaceAlpha = 1f`；`GalleryHeaderBody` 不再接收 `isContentScrolled`，搜索框/筛选按钮/标签始终传入真实 `backdrop` | [after/gallery_top_light.png](after/gallery_top_light.png)、[after/gallery_scrolled_light.png](after/gallery_scrolled_light.png)、[after/gallery_top_dark.png](after/gallery_top_dark.png)、[after/gallery_scrolled_dark.png](after/gallery_scrolled_dark.png) |
| 2 | “获取提示”、输入框等发灰 | 次级按钮误用 `secondaryContainer / onSecondaryContainer`（浅色主题 `#F0F0F0 / #A9A9A9`），官方默认是 `secondaryVariant / onSecondaryVariant`（`#F0F0F0 / #303030`）；输入框占位同样用了 `onSecondaryContainer` | 次级按钮统一改用 `ButtonDefaults.buttonColors()` 官方默认色；输入框背景用 `secondaryVariant`，标签/占位用 `onSurfaceVariantSummary`，禁用/错误态使用对应语义色 | [after/guess_buttons_light.png](after/guess_buttons_light.png)、[compare_guess_controls.jpg](compare_guess_controls.jpg) |
| 3 | “游戏结算”弹窗只露出半张得分卡 | `BlyyFormDialog` 的 Miuix 分支把内容槽写死为 `heightIn(max = 140.dp)`；旧结算内容本身也过高（64dp 星章 + 纵向堆叠卡片） | 内容槽改为 `weight(1f, fill = false) + verticalScroll`，按钮固定底部；Miuix 结算新增紧凑布局：单行总分卡 + 四格统计 + 一行平均分 | [after/settlement_landscape.png](after/settlement_landscape.png)、[after/settlement_portrait.png](after/settlement_portrait.png)、[compare_settlement.jpg](compare_settlement.jpg) |

## 2. 分项说明

### 2.1 船坞顶栏：玻璃从“滚动后启用”改为“始终启用”

**修复前**（第 2 轮快照见 [before/gallery_topbar_light.png](before/gallery_topbar_light.png)）：

```kotlin
// GalleryHeaderBody
val activeBackdrop = backdrop.takeIf { isContentScrolled }
// ...
GlassSegmentedTabRow(
    // ...
    surfaceAlpha = if (isContentScrolled) 1f else 0f
)
```

内容未滚动时，分段标签把 `surfaceAlpha` 设为 `0` 而不显示玻璃面；搜索框和筛选按钮的 `Backdrop` 也被 `takeIf` 丢弃。用户停在船坞顶部时，看到的只是平铺实底。

**修复后**（`MiuixGalleryTopBar.kt`）：

- `GlassSegmentedTabRow` 固定 `surfaceAlpha = 1f`，放进 `GlassTopAppBar` 的 `bottomContent` 后继承顶栏采样源，始终绘制玻璃面、描边与高光。
- `GalleryHeaderBody` 去掉 `isContentScrolled` 参数；`GalleryGlassSearchField`、`GalleryFilterButton`、建议面板直接使用传入的 `backdrop`，不再用 `takeIf`。
- `isContentScrolled` 仍由 `GalleryScreen` 根据 `gridState.canScrollBackward` 派生并传给 `GlassTopAppBar`，只影响官方顶栏的渐进底带等滚动相关表现；不再决定搜索/筛选/标签是否启用玻璃。
- 无 `backdrop` 或设备不支持 RuntimeShader（API<33）时，`GalleryGlassSurface` 仍回退 `surfaceContainer`，这是官方组件与现有封装的降级路径。

实机观察：

- 顶部为纯色背景时，玻璃的视觉差异比较克制（半透底、边缘高光、柔和投影），不会像滚到图片上那样明显；这是“在纯色上做模糊”的物理结果。
- 内容滚到顶栏下方后，`after/gallery_scrolled_light.png` / `after/gallery_scrolled_dark.png` 可以看到卡片画面透入顶栏并被模糊，三段标签、搜索、筛选均为玻璃态。
- 1.0× 浅色/深色、1.3× 竖屏与横屏顶部均确认控件保持玻璃外观，不再退回实底；截图见 [after/gallery_top_light_font13.png](after/gallery_top_light_font13.png)、[after/gallery_top_light_font13_landscape.png](after/gallery_top_light_font13_landscape.png)。
- 第 2 轮修复的顶栏上滑淡出 / 200ms 回场逻辑未改；本轮只改玻璃启用条件。

顶部前后对比（仅裁剪顶栏区域，左：第 2 轮顶部实底；右：第 3 轮顶部玻璃）：

![船坞顶栏前后对比](compare_gallery_topbar.jpg)

### 2.2 次级按钮与输入框：回归 Miuix 官方颜色语义

Miuix `ButtonDefaults.buttonColors()` 的默认值是：

| 状态 | 容器色 | 内容色 |
| --- | --- | --- |
| 启用 | `secondaryVariant` | `onSecondaryVariant` |
| 禁用 | `disabledSecondaryVariant` | `disabledOnSecondaryVariant` |

浅色主题对应 `#F0F0F0 / #303030`，禁用 `#F2F2F2 / #B2B2B2`。此前项目桥接层手写的是 `secondaryContainer / onSecondaryContainer`（`#F0F0F0 / #A9A9A9`），禁用态又用了 `disabledSecondary / disabledOnSecondary`（`#F0F0F0 / #FCFCFC`），所以“获取提示 / 显示答案 / 下一题 / 结算退出 / 退出”都呈现灰字灰底，禁用文字几乎不可见。

改动：

- `MiuixComponents.kt`：`MiuixSecondaryButton` 改用 `ButtonDefaults.buttonColors()`；`MiuixSegmentedControl` 外层改用 `secondaryVariant / onSecondaryVariant`，未选中项文字同步；`MiuixMenuSheet` 的“全部显示”不再手写灰底；主按钮继续用 `buttonColorsPrimary()`。
- `MiuixAdapters.kt`：`MiuixContainerButton` 非主按钮分支、`BlyyOutlinedButton` 的 Miuix 分支改用官方次级按钮色；`FilterChip` 禁用态使用 `disabledSecondaryVariant / disabledOnSecondaryVariant`。
- `BlyyDialog.kt`：`BlyyConfirmDialog` 的取消按钮使用官方次级按钮色，文字显式取 `onSecondaryVariant`。
- `BlyyTextField.kt`：Miuix 输入框背景在启用时用 `secondaryVariant`、禁用时用 `disabledSecondaryVariant`；标签/占位色改为：错误 `error`、禁用 `disabledOnSecondaryVariant`、正常 `onSurfaceVariantSummary`（黑 60%），比原先 `onSecondaryContainer` 的 `#A9A9A9` 清晰。边框仍是错误 `error` / 正常 `primary`。

看图识舰娘页最终效果（1.0× 横屏浅色，滚动到提示与输入区）：`after/guess_buttons_light.png`。与修复前同位置对比（左旧右新）：

![按钮与输入框前后对比](compare_guess_controls.jpg)

### 2.3 游戏结算弹窗：内容不再被固定 140dp 裁切

**根因一：共享表单弹窗的硬上限。** `BlyyFormDialog` 的 Miuix 分支此前写的是：

```kotlin
Column(
    modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 140.dp)      // 只允许 140dp 高
        .verticalScroll(rememberScrollState())
) { ... }
```

结算里的总分卡、四格统计、平均分都放在这个内容槽里，超过 140dp 的部分直接不可见。现在改为：

```kotlin
Column(
    modifier = Modifier
        .fillMaxWidth()
        .weight(1f, fill = false)    // 占满按钮之外的剩余高度；内容矮时收缩
        .verticalScroll(rememberScrollState())
) { ... }
```

底部操作按钮保持固定，内容变高时只有内容区滚动。这是共享修复，其他 Miuix 表单弹窗也会受益。

**根因二：旧结算布局本身过高。** 旧布局在一个 480dp 高的横屏窗口里堆叠 64dp 星章、大得分卡、三列统计和平均分，而 Miuix Dialog 会把高度限制在窗口的 2/3，正常字号也放不下。`GuessGameComponents.kt` 的 `GuessSettlementDialog` 增加 `if (isMiuixUi()) { MiuixGuessSettlementDialog(...); return }` 分流，旧主题分支原样保留。新的 `MiuixGuessSettlementDialog`：

- 去掉 64dp 星章，改为总分卡左侧 40dp 圆底星标；
- 总分、满分合并为一行 `primaryContainer` 卡片（总得分大号数字，右侧“满分 / N 分”）；
- 答对、正确率、跳过、提示四格等宽统计；
- 平均得分单独一行；
- “退出”用 Miuix 次级按钮、“继续游戏”用 Miuix 主按钮，固定在弹窗底部。

修复前后对比（1.0× 横屏浅色，左旧右新）：

![游戏结算弹窗前后对比](compare_settlement.jpg)

最终布局验证：

| 场景 | 结果 | 证据 |
| --- | --- | --- |
| 1.0× 横屏浅色 | 总分、满分、四格统计、平均分、退出/继续游戏完整可见 | [after/settlement_landscape.png](after/settlement_landscape.png) |
| 1.0× 竖屏浅色 | 同上；弹窗底部贴合，内容完整 | [after/settlement_portrait.png](after/settlement_portrait.png) |
| 1.3× 横屏浅色 | 同上；单行总分卡与四格统计仍完整，按钮不遮挡平均分 | [after/settlement_landscape_font13.png](after/settlement_landscape_font13.png) |
| 2.0× 横屏浅色 | 超过弹窗最大高度，内容区可滚动：初始可见总分卡和四格标签，上滑后显示四格数值与平均分；退出/继续游戏始终固定可见 | [after/settlement_landscape_font20.png](after/settlement_landscape_font20.png)、[after/settlement_landscape_font20_scrolled.png](after/settlement_landscape_font20_scrolled.png) |

2.0× 是极端字号下的滚动兜底，不是默认/1.3× 场景的显示缺口。

## 3. 构建与回归

```bash
./gradlew.bat :app:assembleDebug --console=plain
# BUILD SUCCESSFUL in 20s（第 2 次构建，最终 APK）
```

- 最终构建日志：[after/build.log](after/build.log)。首次构建亦成功（17s），用于单独验证三项修改；第二次构建加入总分卡/统计格压缩后重新安装并完成最终截图。
- 验证设备：Android 15 / API 35，720×1280 @240dpi；浅色/深色、竖屏/横屏、1.0×/1.3×/2.0× 字体均通过系统设置切换后实机截图。
- 回归范围：船坞顶部/滚动后的浅色与深色、1.3× 竖屏与横屏；看图页按钮/输入框；结算弹窗 1.0× 横竖屏、1.3× 横屏、2.0× 横屏。
- logcat 检查：`adb logcat -d -t 6000 | grep -E "FATAL EXCEPTION|Process: com.azurlane.blyy|ANR in com.azurlane.blyy"` 结果 0 条，记录见 [after/logcat_fatal_check.txt](after/logcat_fatal_check.txt)。
- `git diff --check` 通过。
- 测试结束已恢复设备：`font_scale=1.0`、`accelerometer_rotation=1`、`user_rotation=0`、浅色模式。

## 4. 改动文件

| 文件 | 改动 |
| --- | --- |
| `app/src/main/java/com/azurlane/blyy/ui/miuix/MiuixGalleryTopBar.kt` | 标签 `surfaceAlpha = 1f`；`GalleryHeaderBody` 移除 `isContentScrolled`，搜索/筛选/建议面板始终使用 `backdrop`；同步注释 |
| `app/src/main/java/com/azurlane/blyy/ui/miuix/MiuixComponents.kt` | 次级按钮用官方默认色；分段控件外层/未选中文字改 `secondaryVariant` 系；菜单面板按钮改官方色 |
| `app/src/main/java/com/azurlane/blyy/ui/miuix/MiuixAdapters.kt` | 桥接的次级按钮、描边按钮、禁用态 FilterChip 改用官方 token |
| `app/src/main/java/com/azurlane/blyy/ui/components/BlyyDialog.kt` | 取消按钮改用官方次级按钮色；表单内容槽移除 `140dp` 上限，改为自适应剩余高度滚动 |
| `app/src/main/java/com/azurlane/blyy/ui/components/BlyyTextField.kt` | 输入框背景、占位/标签、禁用态颜色按 Miuix 语义调整 |
| `app/src/main/java/com/azurlane/blyy/ui/screens/guess/GuessGameComponents.kt` | 新增 `MiuixGuessSettlementDialog` / `MiuixSettlementStat`，Miuix 分支早退；旧主题结算代码保留 |

未改 ViewModel、数据库、游戏计分逻辑；未提交 Git。

## 5. 已知边界

1. **API<33 未实机验证**：玻璃在无 RuntimeShader 时由官方组件/现有 `GalleryGlassSurface` 回退实底；本轮设备为 API 35，低版本只做代码路径核对。
2. **2.0× 结算需滚动**：横屏 480dp 窗口里无法在 2/3 高度内同时放下 2.0× 字号的完整结算内容，已确认可滑动查看全部数值且操作按钮固定；默认与 1.3× 字号可一屏完整显示。2.0× 下其他页面的顶栏/标题不在本轮反馈范围。
3. **共享颜色改动未逐页截图**：次级按钮/分段控件/输入框的 token 修正会作用于所有 Miuix 页面；本轮仅针对反馈的看图识舰娘页截图，菜单、设置等其他页面的按钮观感未逐页验收。
4. **其他表单弹窗未逐个回归**：移除 `BlyyFormDialog` 的 `140dp` 上限后，其他 Miuix 表单弹窗内容区可占用更多剩余高度、超出时滚动；逻辑上只会更宽松，但本轮只对游戏结算弹窗做了视觉验证。
5. **旧两套主题未做本轮回归**：改动都位于 `isMiuixUi()` 分支或 Miuix 适配器内；旧主题的结算分支、按钮与输入框实现未被替换。
6. **顶部玻璃在纯色背景上的观感**：顶部控件已始终使用官方玻璃材质，但纯色背景下模糊本身没有可感知的内容；只有滚动后图片进入顶栏下方时，模糊效果才明显。

## 6. 证据目录

```text
docs/miuix/redesign/round3/
├─ README.md
├─ compare_gallery_topbar.jpg        船坞顶栏（裁剪）前后对比：第 2 轮实底 vs 第 3 轮玻璃
├─ compare_guess_controls.jpg        看图页按钮/输入框前后对比
├─ compare_settlement.jpg            游戏结算弹窗前后对比
├─ before/
│  ├─ gallery_topbar_light.png       第 2 轮船坞顶部（仅顶栏裁剪）
│  ├─ guess_buttons.png              第 3 轮修改前，看图页提示/输入区域
│  └─ settlement_landscape.png       第 3 轮修改前，结算弹窗裁切
└─ after/                            最终 APK 实机截图、2.0× 滚动兜底、构建日志、logcat 检查
```
