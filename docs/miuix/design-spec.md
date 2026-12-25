# Miuix 0.9.0 Android 设计规范与 Blyy 组件迁移映射

> 适用基线：本项目 Kotlin 2.2 工具链固定使用 **Miuix 0.9.0**。本文只以仓库内快照 `.work_tmp/miuix090` 的模块、声明、源码和示例为 API 依据，不采用技能默认的 `0.9.5-rc06` 签名。项目现状取自 `app/src/main/java/com/azurlane/blyy/ui`。这是一份源码核对后的设计与迁移规范，未以编译或真机截图作为完成证明。

## 0. 引用约定与证据优先级

为避免长表重复前缀，本文用以下**相对仓库根目录**的路径别名；冒号后的数字均为该文件的关键行号（范围含首尾）。

| 别名 | 展开后的相对路径 |
|---|---|
| `UI` | `.work_tmp/miuix090/miuix-ui/src/commonMain/kotlin/top/yukonga/miuix/kmp` |
| `UIA` | `.work_tmp/miuix090/miuix-ui/src/androidMain/kotlin/top/yukonga/miuix/kmp` |
| `PREF` | `.work_tmp/miuix090/miuix-preference/src/commonMain/kotlin/top/yukonga/miuix/kmp/preference` |
| `CORE` | `.work_tmp/miuix090/miuix-core/src/commonMain/kotlin/top/yukonga/miuix/kmp` |
| `ICON` | `.work_tmp/miuix090/miuix-icons/src/commonMain/kotlin/top/yukonga/miuix/kmp/icon` |
| `DOC` | `.work_tmp/miuix090/docs` |
| `DEMO` | `.work_tmp/miuix090/docs/demo/src/commonMain/kotlin` |
| `EX` | `.work_tmp/miuix090/example/shared/src/commonMain/kotlin` |
| `APP` | `app/src/main/java/com/azurlane/blyy/ui` |

**证据优先级**：运行行为设计依据 → 0.9.0 源码实现 → 0.9.0 官方示例、demo、docs。源码与文档冲突时以源码为准；本次已发现两处冲突：`docs/guide/colors.md:19` 写暗色 `onError=#FF690005`，但 `UI/theme/Colors.kt:457` 是 `Color.White`；`docs/guide/textstyles.md:8` 写样式颜色由 `onBackground` 注入，但 `UI/theme/TextStyles.kt:146-230` 的样式不带颜色，`UI/basic/Text.kt:74-96` 实际按显式 `color` → `style.color` → `LocalContentColor.current` 解析。

**迁移判定口径**：

- **直接对应**：0.9.0 有职责相同的公开组件，主要为 import、参数与 token 替换，通常不需要为保留原 API 新建包装。
- **需封装**：0.9.0 有基础组件或近邻组件，但现有参数、槽位、复合布局、按压缩放、渐变等需由 app 侧薄包装承接。
- **无对应**：0.9.0 快照没有专责组件或整套图形能力；保留领域自绘，或用现有基础件重新组合。

## 1. 主题、颜色与 Monet

### 1.1 模块与依赖基线

0.9.0 的模块清单是 `miuix-ui`、`miuix-preference`、`miuix-icons`、`miuix-shapes`、`miuix-blur`、`miuix-navigation3-ui`；`miuix-ui` 自动包含 `miuix-core`。Android 产物使用 `-android` 后缀。见 `.work_tmp/miuix090/README.md:27-36,38-61`、`.work_tmp/miuix090/docs/guide/getting-started.md:30-37,61-76`，源码模块列表见 `.work_tmp/miuix090/settings.gradle.kts:42-48`。

本项目的 Android 依赖应从以下 0.9.0 坐标取值（本次仅记录，构建文件保持原样）：

```kotlin
dependencies {
    implementation("top.yukonga.miuix.kmp:miuix-ui-android:0.9.0")
    implementation("top.yukonga.miuix.kmp:miuix-preference-android:0.9.0") // Switch/Checkbox/Radio/Arrow/Dropdown 等
    implementation("top.yukonga.miuix.kmp:miuix-icons-android:0.9.0") // 仅扩展图标需要
}
```

`miuix-shapes` 的功能已随 `miuix-ui` 纳入（`DOC/guide/shapes.md:27-29`），通常不单列；`miuix-blur-android` 的 Android minSdk 要求见 `DOC/guide/getting-started.md:72`。不要从 rc06 技能抄 `miuix-icons-symbol-android`、`miuix-glass-android`、`miuix-material-android` 或 `miuix-nav-android`。

### 1.2 根主题与 ThemeController

**规范**：应用只设一个根 `MiuixTheme`，页面内读取主题对象，不再逐页创建。0.9.0 有两个重载：传 `ThemeController`（动态计算颜色）或直接传 `Colors`（`UI/theme/MiuixTheme.kt:26-79`）。推荐使用 controller 并把所有影响主题的输入放进 `remember` key：上游示例按 `colorMode/keyColor/spec/style` 重建 controller（`EX/ui/Theme.kt:20-48`）。0.9.0 的 `ThemeController` 属性是只读 `val`（`UI/theme/ThemeController.kt:216-232`），切换主题时重建实例，勿仿照可变 JavaBean 写法赋值。

```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.lightColorScheme
import top.yukonga.miuix.kmp.theme.darkColorScheme

@Composable
fun BlyyMiuixTheme(
    darkTheme: Boolean,
    useMonet: Boolean,
    seedColor: Color?,
    content: @Composable () -> Unit,
) {
    val controller = remember(darkTheme, useMonet, seedColor) {
        val mode = when {
            useMonet && darkTheme -> ColorSchemeMode.MonetDark
            useMonet -> ColorSchemeMode.MonetLight
            darkTheme -> ColorSchemeMode.Dark
            else -> ColorSchemeMode.Light
        }
        ThemeController(
            colorSchemeMode = mode,
            // 品牌锁定场景：non-Monet 时直接给两套品牌 Colors，而不是只改 MaterialTheme。
            lightColors = lightColorScheme(primary = Color(0xFF3482FF)),
            darkColors = darkColorScheme(),
            keyColor = seedColor,
        )
    }
    MiuixTheme(controller = controller, content = content)
}
```

**模式语义与源码事实**

| 模式 | 亮暗选择 | 色源 | 依据 |
|---|---|---|---|
| `System` / `Light` / `Dark` | `System` 用 `isDark ?: isSystemInDarkTheme()`；`Light`/`Dark` 强制 | 自定义 `lightColors` / `darkColors`，默认 `lightColorScheme()` / `darkColorScheme()` | `UI/theme/ThemeController.kt:49-56,217-244` |
| `MonetSystem` / `MonetLight` / `MonetDark` | `MonetSystem` 跟随系统并可被 `isDark` 覆盖；后两者强制亮/暗 | `keyColor != null` 时由它生成；`null` 时调用 `platformDynamicColors(dark)` | `UI/theme/ThemeController.kt:245-263` |
| 调色板风格 | `TonalSpot`、`Neutral`、`Vibrant`、`Expressive`、`Rainbow`、`FruitSalad`、`Monochrome`、`Fidelity`、`Content` | 仅随 `keyColor != null` 的 `colorsFromSeed` 路径传入 | `UI/theme/ThemeController.kt:35-46,84-156,247-249` |
| 色规版本 | `Spec2021` 默认；`Spec2025` 只在 `TonalSpot/Neutral/Vibrant/Expressive` 生效，其余回退 `Spec2021` | 同上；`keyColor == null` 时平台的 `platformDynamicColors` 自行决定 | `UI/theme/ThemeController.kt:29-33,65-81,247-249` |

**实现注意**

1. `isDark` 只被 `System` 与 `MonetSystem` 分支读取；在 `Light/Dark/MonetLight/MonetDark` 分支不会推翻强制模式（`UI/theme/ThemeController.kt:234-263`）。UI 层若给用户“跟随系统/浅色/深色”三档，可直接映射到对应 `ColorSchemeMode`。
2. `keyColor == null` 且走 Monet 时，controller 不把自定义 `paletteStyle/colorSpec` 转发给平台；需要稳定可复现的调色板时显式提供 `keyColor`（同上 `247-249`）。
3. Android 平台取色层次：API 33+ 读取 `theme_customization_overlay_packages`，从系统种子、风格生成（API 36+ 用 `Spec2025`）；API 31–32 读取 system accent/neutral 资源；低于 31 回退 `monetSystemColors(dark)`，即 `#FF6750A4` 的 TonalSpot `Spec2021`（`UIA/theme/DynamicColors.android.kt:25-45,47-94`；`UI/theme/ThemeController.kt:189-190`）。因此 `isDynamicColor=true` 只表示当前处于 Monet 模式，不保证设备真的使用壁纸取色（`UI/theme/MiuixTheme.kt:98-107`）。
4. `MiuixTheme` 通过 CompositionLocal 提供 `LocalColors`、`LocalTextStyles`、`LocalIndication`、`LocalColorSchemeMode`、`LocalOverscrollFactory`、`LocalSmoothRounding`（`UI/theme/MiuixTheme.kt:36-44,69-76`）。它不读取 MaterialTheme。当前 `BlyyTheme` 只提供 MaterialTheme（`APP/theme/Theme.kt:188-213`），所以**逐页迁移时必须在 Miuix 子树外再包 MiuixTheme，或把 MiuixTheme 作为根内层统一包住整棵 UI**；Material 和 Miuix 两套组件同时存在时，两套主题上下文要分别维持。
5. 0.9.0 没有显式的 `warning/success/info` 颜色角色；只定义 error 家族。当前 `SemanticColors`/`AppColors` 的业务告警、成功色需作为 app 语义扩展保留，勿挪用 `error`。字段全集以 `UI/theme/Colors.kt:68-122` 的 53 个角色为准。

### 1.3 Colors 全角色表（53 个）

下表 ARGB 来自 `UI/theme/Colors.kt`：参数与 KDoc 在 `68-122`，可变状态属性在 `123-228`，`lightColorScheme()` 默认值在 `341-449`，`darkColorScheme()` 默认值在 `451-559`；同值的角色说明见 `DOC/guide/colors.md:10-66`。每一行的亮/暗值均对应上述两类构造函数的行范围。**暗色 `onError` 以代码 `#FFFFFFFF` 为准，不用文档中的 `#FF690005`。**

| 角色 | Light | Dark | 用途/配对 |
|---|---|---|---|
| `primary` | `#FF3482FF` | `#FF277AF7` | 强调、主按钮、开关已选、Slider、链接（`UI/basic/Text.kt:232-239`） |
| `onPrimary` | `#FFFFFFFF` | `#FFFFFFFF` | primary 上内容 |
| `primaryVariant` | `#FF3482FF` | `#FF0073DD` | primary 的变体；0.9.0 KDoc 标注 Card 用例，但默认 Card 实际用 `surfaceContainer` |
| `onPrimaryVariant` | `#FFAECDFF` | `#FF99C7F1` | primaryVariant 上内容 |
| `error` | `#FFE94634` | `#FFF12522` | 错误、危险确认 |
| `onError` | `#FFFFFFFF` | `#FFFFFFFF` | error 上内容；暗色源码为白 |
| `errorContainer` | `#FFFDF6F4` | `#FF2E0603` | 错误容器 |
| `onErrorContainer` | `#FF410002` | `#FFFFDAD6` | 错误容器前景 |
| `disabledPrimary` | `#FFC2D9FF` | `#FF253E64` | Switch 等禁用 primary |
| `disabledOnPrimary` | `#FFF3F8FF` | `#FF677993` | 禁用 primary 上内容 |
| `disabledPrimaryButton` | `#FFC2D9FF` | `#FF253E64` | Button 禁用容器（与上者独立） |
| `disabledOnPrimaryButton` | `#FFFFFFFF` | `#FF677893` | Button 禁用前景 |
| `disabledPrimarySlider` | `#FFB8CFF5` | `#FF44587C` | Slider 禁用 primary（独立） |
| `primaryContainer` | `#FF5D9BFF` | `#FF338FE4` | 主色容器 |
| `onPrimaryContainer` | `#FFFFFFFF` | `#FFFFFFFF` | 主色容器上内容 |
| `secondary` | `#FFE6E6E6` | `#FF505050` | 次要填充、未选轨道等 |
| `onSecondary` | `#FFFFFFFF` | `#FFFFFFFF` | secondary 上内容 |
| `secondaryVariant` | `#FFF0F0F0` | `#FF434343` | 默认 Button / TextButton 容器 |
| `onSecondaryVariant` | `#FF303030` | `#FFD9D9D9` | secondaryVariant 上内容 |
| `disabledSecondary` | `#FFF0F0F0` | `#FF3F3F3F` | 禁用 secondary |
| `disabledOnSecondary` | `#FFFCFCFC` | `#FF797979` | 禁用 secondary 前景 |
| `disabledSecondaryVariant` | `#FFF2F2F2` | `#FF404040` | 禁用次要按钮容器 |
| `disabledOnSecondaryVariant` | `#FFB2B2B2` | `#FF707170` | 禁用次要按钮前景、部分禁用摘要/箭头 |
| `secondaryContainer` | `#FFF0F0F0` | `#FF434343` | 文本框默认背景；次要容器 |
| `onSecondaryContainer` | `#FFA9A9A9` | `#FF7C7C7C` | TextField 默认标签色；次容器前景 |
| `secondaryContainerVariant` | `#FFF0F0F0` | `#FF4F4F4F` | 次容器变体 |
| `onSecondaryContainerVariant` | `#FFA8A8A8` | `#FF959595` | 次容器变体前景 |
| `tertiaryContainer` | `#FFEAF2FF` | `#FF2B3B54` | 下拉选中容器等 |
| `onTertiaryContainer` | `#FF3482FF` | `#FF4788FF` | tertiaryContainer 前景 |
| `tertiaryContainerVariant` | `#FFEAF2FF` | `#FF505050` | tertiary 变体容器 |
| `background` | `#FFFFFFFF` | `#FF242424` | App/弹窗背景；`DialogDefaults.backgroundColor()`、`BottomSheetDefaults.backgroundColor()` |
| `onBackground` | `#FF000000` | `#E6FFFFFF` | 背景上文字；SmallTitle 默认色是 `onBackgroundVariant` |
| `onBackgroundVariant` | `#FF8C93B0` | `#FF787E96` | SmallTitle 默认标题色 |
| `surface` | `#FFF7F7F7` | `#FF000000` | Scaffold、TopAppBar、NavigationBar、NavigationRail 默认底色 |
| `onSurface` | `#FF000000` | `#FFF2F2F2` | Surface 默认内容色、TopAppBar 标题 |
| `surfaceVariant` | `#FFFFFFFF` | `#FF242424` | surface 变体 |
| `onSurfaceSecondary` | `#CC000000` | `#CCFFFFFF` | Dialog summary 默认色 |
| `onSurfaceVariantSummary` | `#99000000` | `#80FFFFFF` | Preference 摘要、TopAppBar subtitle、BottomSheet 手柄基准 |
| `onSurfaceVariantActions` | `#66000000` | `#66FFFFFF` | Arrow/Dropdown 尾图标、动作色 |
| `disabledOnSurface` | `#FFB2B2B2` | `#FF666666` | 禁用表面文字 |
| `surfaceContainer` | `#FFFFFFFF` | `#FF242424` | Card 默认底、FloatingNavigationBar 默认底、FloatingToolbar 默认底色、ListPopup 底 |
| `onSurfaceContainer` | `#FF000000` | `#E6FFFFFF` | Card 默认内容色；NavigationBar item 基准色 |
| `onSurfaceContainerVariant` | `#FF959595` | `#FF737373` | 容器上的弱文字 |
| `surfaceContainerHigh` | `#FFE8E8E8` | `#FF242424` | SearchBar InputField 胶囊默认底 |
| `onSurfaceContainerHigh` | `#FFA2A2A2` | `#FF666666` | 高容器上图标/文字 |
| `surfaceContainerHighest` | `#FFE8E8E8` | `#FF2D2D2D` | Snackbar 默认底、SearchBar 清除图标色 |
| `onSurfaceContainerHighest` | `#FF000000` | `#FFE9E9E9` | Snackbar 操作/关闭图标 |
| `outline` | `#FFD9D9D9` | `#FF404040` | 结构描边 |
| `dividerLine` | `#FFE0E0E0` | `#FF393939` | HorizontalDivider/VerticalDivider 默认（0.75dp） |
| `windowDimming` | `#4D000000`（黑 30%） | `#99000000`（黑 60%） | Dialog/Sheet/Popup 遮罩 |
| `sliderKeyPoint` | `#4DA3B3CD` | `#4D7A8AA6` | Slider 关键点 |
| `sliderKeyPointForeground` | `#FF6EB5FF` | `#FF5DAAFF` | Slider 关键点前景 |
| `sliderBackground` | `#0F000000` | `#26FFFFFF` | Slider 背景轨道 |

**语义用法（组件默认值）**：Scaffold 底色/前景 = `surface` / `onSurface`（`UI/basic/Scaffold.kt:88,99-105`）；TopAppBar 底/标题/副标题 = `surface` / `onSurface` / `onSurfaceVariantSummary`（`UI/basic/TopAppBar.kt:105-110`）；Card = `surfaceContainer` / `onSurfaceContainer`，无默认阴影与描边（`UI/basic/Card.kt:145-193`）；普通 Button = `secondaryVariant` / `onSecondaryVariant`，主 Button = `primary` / `onPrimary`（`UI/basic/Button.kt:163-195`）；TextButton 同样有填充底色，并非透明文字按钮；“primary”文本按钮样式也是 primary 填充（`UI/basic/Button.kt:99-124,215-231`）；TextField 默认底/标签/边框焦点 = `secondaryContainer` / `onSecondaryContainer` / `primary`，正文取最近的 `LocalContentColor`（`UI/basic/TextField.kt:363-388,428-432`）；SearchBar 输入胶囊 = `surfaceContainerHigh`（`UI/basic/SearchBar.kt:173-180,252-259`）。需要文字链接时，普通 `Text` 的 `LinkAnnotation` 自动取 `primary` 加下划线（`UI/basic/Text.kt:232-239`）。

### 1.4 Monet 映射与品牌色风险

Monet 并非把亮/暗表直接换一个 primary。`colorsFromSeed` 把 MaterialKolor 的 MD3 角色裁进 `MonetRoles`，再由 `mapMd3RolesToMiuixColorsCommon` 重映射（`UI/theme/ThemeController.kt:157-186`；`UI/theme/MonetMapping.kt:86-156`）：

- `primaryVariant=primaryFixed`、`onPrimaryVariant=onPrimaryFixed`；`secondary=outlineVariant`、`onSecondary=outline`；`onBackgroundVariant=primary`。
- `surfaceContainer/surfaceContainerHigh/surfaceContainerHighest/outline/dividerLine` 分别取 MD3 同名或 `outlineVariant`；`onSurfaceVariantSummary` 与 `onSurfaceVariantActions` 都映射为 `roles.onSurfaceVariant`，不再保证非 Monet 的 60%/40% 层级差。
- 多个前景先按 alpha 与背景合成，结果改成不透明色：`onSurfaceSecondary` 用 `onSurface@0.8` 压到 `surface`；`onSurfaceContainerHigh` 用 `onSurface@0.8` 压到 `surfaceContainerHigh`；禁用态用 primary@0.38、onPrimary@0.38/0.6、outlineVariant@0.5 等合成（`UI/theme/MonetMapping.kt:86-100`）。不要用“token 名不变”推断 Monet 下仍带透明度。
- `windowDimming` 仍为黑色 30%/60%；`sliderBackground=primary@0.2` 合成到 surface；`disabledOnSurface` 在 Monet 下直接取 `roles.onSurface`（`UI/theme/MonetMapping.kt:142-155`）。

**Blyy 决策规则**：现有主题特意锁定 primary/secondary/tertiary/error 品牌色，只让动态色提供 surface 阶梯（`APP/theme/Theme.kt:152-185`）。Miuix 0.9.0 没有“Monet 表面 + 锁品牌强调色”的现成开关。要求品牌色精确时用 `System/Light/Dark` 并传自定义 `lightColors/darkColors`；允许跟随壁纸时用 `Monet*`，把色相迁移视为设计变化而非无损替换。不要在 Monet 子树硬编码亮色十六进制。

## 2. 文字层级 textStyles

### 2.1 取值与解析规则

0.9.0 共 14 个样式，定义在 `UI/theme/TextStyles.kt:146-230`，`defaultTextStyles(...)` 可按角色覆盖（`114-144`），整个 `TextStyles` 可 `copy`（`81-112`）。**所有默认样式均未硬编码 color**；`Text` 默认 `style=LocalTextStyles.current.main`，颜色依次取显式 `color`、`style.color`、`LocalContentColor.current`（`UI/basic/Text.kt:74-118`；AnnotatedString 重载同理 `163-213`）。`MiuixTheme` 只安装默认 Indication，未提供 `LocalContentColor`；`Surface` 才提供默认 `contentColor=onSurface`（`UI/basic/Surface.kt:45-77`；`UI/theme/ContentColor.kt:19-21`）。因此：Card 内文字通常继承 `onSurfaceContainer`；无 Surface/Card 承载的自定义区域要显式给色。

| 样式 | 字号 | 字重 | 行高 | 建议职责（实现事实+版式约定） | 源码 |
|---|---:|---|---|---|---|
| `title1` | 32sp | Normal | 未指定 | 页面最大标题、`TopAppBar` 展开大标题字号 | `UI/theme/TextStyles.kt:208-212`；`UI/basic/TopAppBar.kt:754-759` |
| `title2` | 24sp | Normal | 未指定 | 二级大标题、空态/模块主标题 | `UI/theme/TextStyles.kt:214-218` |
| `title3` | 20sp | Normal | 未指定 | 三级标题；顶栏小标题取该字号并手动 Medium | `UI/theme/TextStyles.kt:220-224`；`UI/basic/TopAppBar.kt:726-733,980-988` |
| `title4` | 18sp | Normal | 未指定 | 四级标题；Dialog/Sheet 标题取字号并手动 Medium | `UI/theme/TextStyles.kt:226-230`；`UI/layout/DialogContentLayout.kt:345-353`；`UI/layout/BottomSheetContentLayout.kt:738-748` |
| `headline1` | 17sp | Normal | 未指定 | 列表主标题字号；`BasicComponent` 取字号并手动 Medium | `UI/theme/TextStyles.kt:189-193`；`UI/basic/Component.kt:84-90` |
| `headline2` | 16sp | Normal | 未指定 | 次级标题；与 body1 同字号，语义区分 | `UI/theme/TextStyles.kt:195-199` |
| `main` | 17sp | Normal | 未指定 | `Text` 默认正文/单行主文字；SearchBar InputField 合并后 Medium | `UI/theme/TextStyles.kt:146-150`；`UI/basic/Text.kt:93`；`UI/basic/SearchBar.kt:211-215` |
| `paragraph` | 17sp | Normal | 1.2em | 多行段落/说明正文，0.9.0 唯一显式行高 | `UI/theme/TextStyles.kt:152-157` |
| `body1` | 16sp | Normal | 未指定 | 普通正文、Dialog summary 字号 | `UI/theme/TextStyles.kt:159-163`；`UI/layout/DialogContentLayout.kt:355-362` |
| `body2` | 14sp | Normal | 未指定 | 列表摘要、顶栏 subtitle、Snackbar 文本、Dropdown 值 | `UI/theme/TextStyles.kt:165-169`；`UI/basic/Component.kt:92-97`；`UI/basic/Snackbar.kt:344-351` |
| `subtitle` | 14sp | Bold | 未指定 | 分组小标题；`SmallTitle` 完整采用此样式 | `UI/theme/TextStyles.kt:201-206`；`UI/basic/SmallTitle.kt:31-35` |
| `button` | 17sp | Normal | 未指定 | `TextButton` 文本；带图标 Button 可由调用方显式叠字重 | `UI/theme/TextStyles.kt:171-175`；`UI/basic/Button.kt:129-132` |
| `footnote1` | 13sp | Normal | 未指定 | 辅助说明、次要元信息 | `UI/theme/TextStyles.kt:177-181` |
| `footnote2` | 11sp | Normal | 未指定 | 最小辅助信息/标签，谨慎用于长中文正文 | `UI/theme/TextStyles.kt:183-187` |

**落地规则**

1. 页面文本默认用 Miuix `top.yukonga.miuix.kmp.basic.Text`，不要混用 Material3 `Text` 的默认 LocalTextStyle；迁移页的 `AppTypography` 角色需逐项映射，不应假定两套主题自动同步。
2. 0.9.0 的字重常规值是 Compose `TextStyle` 默认 Normal；`subtitle` 明确 Bold；`TopAppBar` 标题为 Medium、`BasicComponent` 标题为 Medium、`Dialog/Sheet` 标题为 Medium。设计交付标注“列表标题 17sp Medium”“页内大标题 32sp Normal”等实际值，避免把 `textStyles.headline1` 直接描绘为粗体。
3. 多行说明用 `paragraph`（17sp / 1.2em）；紧凑列表摘要用 `body2`（14sp）。若直接传 `fontSize` 而不传 lineHeight，其余角色仍采用平台默认行高（源码未指定）。中文项目已有的 `withCjkLinePadding()` 兼容策略需在 QA 中确认与平台默认行高的差异，不把它当作 Miuix 自动行为。

## 3. 圆角、间距、卡片、分组与列表

### 3.1 圆角与 G2 连续性

0.9.0 默认启用 `smoothRounding=true`（`UI/theme/MiuixTheme.kt:26-47`）。自定义容器/背景/描边优先调用 `miuixShape(dp)`、`miuixCapsuleShape()`、`miuixUnevenShape(...)`，它们依据主题开关在 `SmoothRoundedCornerShape`/`RoundedCornerShape` 或 `SmoothCapsuleShape`/`CircleShape` 间切换，并缓存 Outline（`UI/theme/SmoothRounding.kt:23-87`；`DOC/guide/shapes.md:100-125`）。低端设备关闭 G2 时，由根 `MiuixTheme(smoothRounding=false)` 统一降级；不要各组件自建两套。

| 对象 | 默认圆角 | 关键证据 |
|---|---:|---|
| Card | 16dp，四角一致，使用 `miuixShape` 裁切 | `UI/basic/Card.kt:145-166,172-182` |
| Button / TextButton | 16dp | `UI/basic/Button.kt:136-158` |
| TextField | 16dp，聚焦描边 2dp 内绘 | `UI/basic/TextField.kt:474-489,511-529` |
| IconButton | 40dp（40×40 胶囊形，可被 modifier 覆盖尺寸） | `UI/basic/IconButton.kt:55,85-94,97-112` |
| Snackbar | 12dp；外边距水平 12dp、垂直 4dp，内部 minHeight 44dp | `UI/basic/Snackbar.kt:307-342` |
| TabRow / TabRowWithContour | 12dp / 8dp；后者带 5dp 外轮廓内缩 | `UI/basic/TabRow.kt:174-198,413-453` |
| FloatingToolbar / FloatingNavigationBar 默认 | 50dp（NavigationBar 默认取 `FloatingToolbarDefaults.CornerRadius`） | `UI/basic/FloatingToolbar.kt:93-109`；`UI/basic/NavigationBar.kt:279-294` |
| Dialog 内容卡片 | 0.9.0 在 `DialogContent` 内硬编码最大宽 420dp，按设备圆角与窗口形态计算，至少 32dp；不是固定 28dp 参数 | `UI/layout/DialogContentLayout.kt:258-284` |
| BottomSheet | 28dp，仅 topStart/topEnd；最大宽 640dp | `UI/layout/BottomSheetContentLayout.kt:549-555,570-586,800-818` |
| 小标题/分组 | 无独立外框；靠 Card 圆角与间距分组 | `UI/basic/SmallTitle.kt:23-43` |

### 3.2 关键尺寸与间距表

0.9.0 未发布统一的“Spacing”对象；下表是**组件默认值**，与项目自选网格需分开管理。

| 区域 | 默认值与关系 | 源码 |
|---|---|---|
| 小标题 `SmallTitle` | 内容为 `subtitle` 14sp Bold；默认色 `onBackgroundVariant`；内边距 `PaddingValues(28.dp, 8.dp)`（水平 28、垂直 8） | `UI/basic/SmallTitle.kt:23-43` |
| 卡片外 gutter/相邻分组 | 官方 SmallTitle 示例：标题在 Card 外且在其前；Card `padding(horizontal=12.dp).padding(bottom=12.dp)`；集成设置页后续卡片同为水平 12、底部 12，首卡 `padding(12.dp)` | `DOC/components/smalltitle.md:70-89`；`EX/SettingsPage.kt:103-106,244-247,274-277,290-293` |
| 卡片内边距 | `CardDefaults.InsideMargin=PaddingValues(0.dp)`（依赖内容自带边距）；富内容示例显式传 `PaddingValues(16.dp)`，CardDemo 用 16dp | `UI/basic/Card.kt:172-182`；`DEMO/CardDemo.kt:44-65`；`DOC/components/card.md:87-118` |
| 对齐关系（推荐落地） | 分组路径：SmallTitle 自带 28dp 左内边距；卡片外 12dp + Preference 内 16dp = 28dp，文字基线网格一致。若换自定义内容卡，用 `insideMargin=PaddingValues(16.dp)` 维持该关系 | `UI/basic/SmallTitle.kt:42`；`UI/basic/Component.kt:402-407`；`DOC/components/smalltitle.md:73-82` |
| 基础行 `BasicComponent` | 最小高度 56dp、占满宽、内边距 `PaddingValues(16.dp)`；有 start/end 时中间区与两侧各留 8dp；溢出按 2:5:3 权重给 start/center/end 动态分配；底部 `bottomAction` 前另留 8dp | `UI/basic/Component.kt:151-168,203-224,233-245,384-398` |
| 列表主/摘要 | 主文案取 `headline1.fontSize` 17sp 并显式 Medium，颜色默认 `onBackground`；摘要 `body2.fontSize` 14sp，颜色默认 `onSurfaceVariantSummary`；启用态禁用态用各自 disabled 色 | `UI/basic/Component.kt:84-98,402-435` |
| Switch/Checkbox/Radio 偏好行 | 整行点击切换；尾侧额外内容与控件间留 8dp；Switch 尾控件自身仍有 `padding(end=8.dp)`，Arrow 图标 10×16dp 随 RTL 镜像 | `PREF/SwitchPreference.kt:61-91`；`PREF/ArrowPreference.kt:63-110`；`PREF/CheckboxPreference.kt:76-108,127-134`；`PREF/RadioButtonPreference.kt:75-107,125-132` |
| Dropdown 偏好行 | 右侧值用 `body2.fontSize`、右对齐、末端 8dp；值列权重 `1f, fill=false`；点击展开伴随 `ContextClick`，确认选择伴随 `Confirm` 触感；`items` 为空时自动禁用 | `PREF/OverlayDropdownPreference.kt:83-99,104-148,167-193` |
| Divider | 默认厚 0.75dp，色 `dividerLine`；可置于卡片外分隔组，0.9.0 不会在 Preference 间自动加分割线 | `UI/basic/Divider.kt:28-76`；`DOC/components/smalltitle.md:70-90` |
| Button | minWidth 58dp、minHeight 40dp、corner 16dp、insideMargin 水平16dp/垂直13dp；默认文本 17sp | `UI/basic/Button.kt:136-158` |
| TextField | 默认内边距 `DpSize(16.dp,16.dp)`；标签空态 17sp，聚焦上浮缩到 10dp，上移 `-insideMargin.height/2`；焦点描边2dp | `UI/basic/TextField.kt:86-116,474-489,542-558` |
| SearchBar / InputField | 外层 insideMargin `DpSize(12.dp,0.dp)`；输入最小高45dp、字号17sp；默认胶囊底 `surfaceContainerHigh`；默认前置搜索图标左16右8，默认清除图标左8右16 | `UI/basic/SearchBar.kt:80-118,155-212,252-288,308-330` |
| TabRow | 高42dp、最小/最大 tab 宽76/98dp、间距9dp、高亮块圆角12dp；文字横向内边距12dp；指示块移动200ms Linear；TabRowWithContour 高45dp、max84dp、间距5dp、轮廓内缩5dp | `UI/basic/TabRow.kt:70-137,174-262,295-300,413-453` |
| Snackbar | 默认底 `surfaceContainerHighest`，内容 `onSurfaceContainer`，正文 `body2`、最多两行，动作和关闭按钮间距内建；host 自底向上堆叠、入场滑入+淡入、退场滑动+淡出+收缩 | `UI/basic/Snackbar.kt:247-295,307-419` |
| 网格卡片流（项目约定） | 0.9.0 没有网格容器，整个快照也检索不到 `LazyVerticalGrid` 用法；继续用 Compose 的 `LazyVerticalGrid`。Blyy 可统一采用 12dp 列/行间距、12dp 外侧 gutter；这是与 Card gutter 对齐的项目规则，不是库默认。上游 CardDemo 的并列卡仅给出 `Arrangement.spacedBy(16.dp)` 的参考 | `DEMO/CardDemo.kt:66-109`；Card 外 gutter 证据 `EX/SettingsPage.kt:244-247` |

**列表组合规则**：

- 小型设置分组推荐 `SmallTitle -> Card -> 多条 Preference`，让 Preference 自带 56dp 最小行高与 16dp 行内边距；Card 不再额外加内边距，避免变成 28dp/56dp。需要图文卡片内容时，Card 显式 `insideMargin=PaddingValues(16.dp)` 并由内容管理纵向间距。
- 0.9.0 Preference 自身不带底色和圆角，须置于 `Surface`/`Card` 或页面底层。不要将每条设置放进独立 Card，除非设计稿明确选择独立卡片节奏；那会破坏上游分组的连续列表语义。当前 Blyy 的 `asCard`/`separateItems` 双模式（`APP/components/BlyyListItem.kt:53-80,186-194`；`APP/components/BlyyComponents.kt:1110-1191`）迁移时要显式决定保留哪种模式，不应默认照搬。
- 卡片当前默认无阴影、无边框，以 `surface` 与 `surfaceContainer` 的明度差分组（`UI/basic/Card.kt:145-193`）。Blyy 的指挥中心渐变、切角、HDR 光晕与深度阴影不属于 0.9.0 默认 Card；保留它们需使用自定义 `CardDefaults.defaultColors`/外层装饰或继续自绘，属于视觉重设计决策。

## 4. 顶栏、底栏、Scaffold 与 insets

### 4.1 Scaffold 布局与 inset 规约（必须遵守）

`Scaffold` 定义见 `UI/basic/Scaffold.kt:77-126`，核心算法见 `144-357`。

1. 默认 `containerColor=surface`，默认 `contentWindowInsets=WindowInsets.systemBars.union(WindowInsets.displayCutout)`（`88-90`）。Scaffold 监听祖先已消费的 insets，从自己的 `contentWindowInsets` 做差集（`100-103`），避免嵌套重复消费（`UI/basic/Scaffold.kt:372-389`）。
2. `content(PaddingValues)` 的 top：有非空 topBar 时= topBar 实测完整高度，否则= top inset；bottom：有非空 bottomBar 时= bottomBar 实测完整高度，否则= bottom inset；start/end 始终取内容 insets（`286-304`）。空栏以宽、高同时为 0 判定（`254,291-300`）。
3. `Scaffold` 把 topBar 放 y=0、bottomBar 贴底；主内容占满整个容器先绘制，栏覆盖其上；popupHost 最后作为最高层（`306-355`）。因此默认栏需要自绘到系统栏后方并自带安全区 padding；内容区只消费 Scaffold 给的 padding，不再额外补一次状态栏。
4. 内容根用 `Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)`，或页面滚动容器用 `contentPadding=innerPadding`，两种方案二选一。若内容要透到栏后面，用 `LazyColumn` 的 `contentPadding` 而不是在外层先 padding。此行为由 `Scaffold` KDoc 明示（`UI/basic/Scaffold.kt:65-75`）。
5. 主滚动内容须把同一 `MiuixScrollBehavior.nestedScrollConnection` 接到滚动容器上；推荐顺序 `overScrollVertical().nestedScroll(behavior.nestedScrollConnection)`（`DOC/components/topappbar.md:72-95`；`EX/utils/PageUtils.kt:24-32`）。一个页面只留一个滚动所有者，PullToRefresh/列表不要重复挂同一个 connection。
6. `floatingActionButton` 默认距底栏/底安全区 12dp；`FloatingToolbar` 距顶/底再减 4dp；Snackbar 自动排在 FAB 或底栏之上（`UI/basic/Scaffold.kt:249-282,440-443`）。使用 Scaffold 的 `floatingToolbar` 槽位可让 spacing 自动协调。

### 4.2 TopAppBar / SmallTopAppBar

| 项目 | 0.9.0 行为 | 源码 |
|---|---|---|
| `TopAppBar` | 可展开大标题，默认 `largeTitle=title`；收起后显示小标题；大标题32sp Normal，小标题取 title3 20sp Medium；subtitle 用 body2 14sp；默认背景/标题/副标题见前表 | `UI/basic/TopAppBar.kt:102-168,726-783` |
| `SmallTopAppBar` | 固定小标题，始终把 behavior 的 `heightOffsetLimit` 置0，但仍可传 behavior 保证列表滚动不被误消费 | `UI/basic/TopAppBar.kt:192-242,208-212,970-1059` |
| 尺寸默认 | button 收起高度52dp；Small 中心锚50dp；title 水平 padding26dp；导航图标 start16dp；actions end16dp；大标题底4dp/有subtitle底8dp | `UI/basic/TopAppBar.kt:401-423` |
| 布局溢出 | 标题最大宽度=(总宽-导航宽-操作宽)×90%，单行省略；小标题居中并在空间不足时避开两侧；大型顶栏高度在52到展开高度间按滚动 offset 线性插值 | `UI/basic/TopAppBar.kt:806-915` |
| 滚动联动 | `MiuixScrollBehavior()` 生成 ExitUntilCollapsed：上拉消费并以 `heightOffset` 收起，滚到底恢复；松手用衰减+spring 吸附，默认 snap `spring(stiffness=2500f)`、fling `rememberSplineBasedDecay()` | `UI/basic/TopAppBar.kt:263-296,478-601` |
| 顶栏 insets（0.9.0 特性） | **顶部 `systemBars.only(Top)` 的 padding 无条件应用**；`defaultWindowInsetsPadding=true` 时另外加 displayCutout 横向与 navigationBars 横向。把该参数设 `false` 只去掉这两个横向 padding，顶部安全区仍在 | `UI/basic/TopAppBar.kt:790-802,1010-1022` |
| 外观切换 | 大标题透明与小标题显现由滚动比例控制；小标题显示阈值约 collapses ≥1/3 展开高度后独立 spring：显示 `folmeSpring(damping=1f,response=0.3f)`、隐藏 response=0.15；标题颜色切换 tween 50ms | `UI/basic/TopAppBar.kt:662-706` |
| 点击阻挡 | 顶栏整体消费点击，空白区域不穿透滚动内容 | `UI/basic/TopAppBar.kt:803-805,1023-1025` |

**选用规则**：主页/可滚动大型模块用 `TopAppBar`；详情、设置、编辑和相机/媒体工具等需要稳定导航位置的页面用 `SmallTopAppBar`。上游宽屏集成的 `AdaptiveTopAppBar` 在宽窗使用 `SmallTopAppBar`、窄窗使用 `TopAppBar`（`EX/utils/PageUtils.kt:59-92`）。当前 Blyy 的 `BlyyTopBar` 是应用自带标题 + 菜单/返回 + 动作的包装（`APP/components/BlyyComponents.kt:160-262`），且外层 `BlyyScreenScaffold` 已先做 `statusBarsPadding()`（`APP/components/BlyyDesignSystem.kt:326-348`）；迁入 Miuix TopAppBar 时须移除外层重复的状态栏 padding，不是两个一起叠加。

### 4.3 NavigationBar / FloatingNavigationBar / NavigationRail

- **用途**：0.9.0 文档规定 `NavigationBar` 与 `FloatingNavigationBar` 面向2–5个项；`NavigationRail` 面向宽屏。这里的“2–5”是组件说明约束，不是编译器 `require`；源码没有运行时拦截（`UI/basic/NavigationBar.kt:62-79,265-290`；`UI/basic/NavigationRail.kt:51-71`）。
- **`NavigationBar`**：默认 `color=surface`、`showDivider=true`、`defaultWindowInsetsPadding=true`、`mode=IconAndText`。顶部先画 `HorizontalDivider`，再排 items，再补底部 spacer：高度=`navigationBars.bottom + captionBar.bottom` 动画值（caption 变化 tween300）。默认 spacing 由 `Arrangement.SpaceBetween` 分配，每 item `weight(1f)`。见 `UI/basic/NavigationBar.kt:72-123,165-169`。
- **`NavigationBarItem`**：Android `ItemHeight=64dp`，图标26dp，标签12sp，顶部图标 padding8dp、底部标签 padding8dp；选中粗体且 `onSurfaceContainer` 全量 alpha，未选 alpha 0.4；按下选中 alpha 0.5、未选 0.6。它用 pointer press 状态，不是 MiuixIndication 矩形覆盖。仅接受 `ImageVector`。见 `UI/basic/NavigationBar.kt:135-263,492-520`。
- **`FloatingNavigationBar`**：默认 `color=surfaceContainer`、圆角50dp、默认 `mode=IconOnly`、默认中心对齐、`showDivider=false`、`shadowElevation=1dp`。外侧水平默认36dp（仅 start/end 对齐时应用 padding，居中由父 Row 对齐），内侧水平12dp、项间距12dp。底部基础留白：Android 检测到 nav bar 时 `8dp+navBarBottom`，没有时36dp；再受 `defaultWindowInsetsPadding` 的 statusBars.bottom/captionBar/navigationBars padding 影响。见 `UI/basic/NavigationBar.kt:279-369,523-568`。注意默认 IconOnly 仍需给每项传 label 作为无障碍描述（`427-432,480-486`）。
- **`FloatingNavigationBarItem`**：IconAndText 图标24dp/标签12sp/垂直 padding6dp；TextOnly 14sp/垂直16/水平2；IconOnly 图标28dp/四周10dp；同一选中/按下 alpha 规则。见 `UI/basic/NavigationBar.kt:381-490,523-568`。
- **`NavigationRail`**：minWidth 80dp、内容垂直 padding24dp、header 后间距24dp、图标28dp、图标文字间距4dp、item 垂直 padding12dp、标签12sp；默认自带 `verticalScroll`、右侧 Divider、`showDivider=true`、默认 `IconAndText`。默认 insets 加在 statusBars vertical、displayCutout start、navigationBars start（`UI/basic/NavigationRail.kt:62-109,229-266`）。
- **路由语义（应用决策）**：底部/侧栏的点击只更新当前 peer destination，不向路由栈重复 push。0.9.0 示例直接改 selectedIndex 展示对应页（`DEMO/NavigationBarDemo.kt:57-124`），集成示例用应用自己的 `PagerState.animateToPage(index)`（`EX/AppContent.kt:405-416,556-577`）。0.9.0 没有内建的 SelectionCoordinator；本项目的 Navigation Compose 路由继续由现有导航层负责，Miuix 只替换导航栏视图。

### 4.4 可直接落地示例：设置页（顶栏 + 滚动 + 分组卡）

```kotlin
@Composable
fun MiuixSettingsExample() {
    var notifications by remember { mutableStateOf(true) }
    var tab by remember { mutableIntStateOf(0) }
    val behavior = MiuixScrollBehavior()

    Scaffold(
        topBar = {
            TopAppBar(
                title = "设置",
                subtitle = "Miuix 0.9.0",
                scrollBehavior = behavior,
                navigationIcon = {
                    IconButton(onClick = { /* navigate back */ }) {
                        Icon(MiuixIcons.Back, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { /* more */ }) {
                        Icon(MiuixIcons.More, contentDescription = "更多")
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                listOf("概览" to MiuixIcons.VerticalSplit, "设置" to MiuixIcons.Settings)
                    .forEachIndexed { index, (label, icon) ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = icon,
                            label = label,
                        )
                    }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .overScrollVertical()
                .nestedScroll(behavior.nestedScrollConnection),
            contentPadding = innerPadding,
        ) {
            item(key = "general-title") { SmallTitle("通用") }
            item(key = "general-card") {
                Card(
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    SwitchPreference(checked = notifications, onCheckedChange = { notifications = it }, title = "通知")
                    ArrowPreference(title = "关于", summary = "版本与许可", onClick = { /* push route */ })
                }
            }
            item(key = "tail") { Spacer(Modifier.height(12.dp)) }
        }
    }
}
```

关键点：顶栏/底栏各自处理安全区；`LazyColumn` 直接使用 Scaffold 的 `contentPadding=innerPadding`，不再在它外层加同一个 padding；Card 不设 `insideMargin`，由 Preference 的16dp内边距与外层12dp一起对齐 SmallTitle 的28dp文字起点；behavior 只挂到列表一次。对应源码/示例：`UI/basic/Scaffold.kt:286-355`、`UI/basic/Component.kt:402-407`、`EX/SettingsPage.kt:92-106`、`DEMO/TopAppBarDemo.kt:58-106`、`DOC/components/smalltitle.md:73-89`。示例中省略业务回调和 import；所有符号均来自0.9.0。

### 4.5 宽屏/多栏与 IME

- 集成的宽屏示例：外层 `Scaffold` 管理 snackbar；实际宽屏内容在 `Row` 中左侧放 `NavigationRail`，右侧再放一个嵌套 `Scaffold`，其 `contentWindowInsets` 用 `systemBars.union(displayCutout.exclude(displayCutout.only(Start)))` 避开 rail 已消费的 start cutout；滚区外侧 `imePadding()`（`EX/AppContent.kt:238-328`）。窄屏布局则在 `bottomBar` 放 NavigationBar，内容侧 `padding(outer top/start/end)` 后 `imePadding()`（`EX/AppContent.kt:330-375`）。宽屏阈值示例为 `width>=840dp || (width>=600dp && height/width<1.2)`（`EX/utils/AdaptiveUtils.kt:12-20`），这是 example 的策略，不是核心库强制断点。
- 底部悬浮栏在全宽 Scaffold 的 `bottomBar` 中使用时，不要再套现版本的 `navigationBarsPadding()`：`ModernNavigationBar` 当前已手动加 nav bar padding（`APP/components/AppChrome.kt:194-199`），Miuix `FloatingNavigationBar` 默认又自带安全区处理。迁移时保留一处 owners。相机、相册全屏预览、Live2D 等自绘沉浸界面可继续用现有 WindowInsets 策略，不强制改 Miuix Scaffold。
- 键盘场景在内容根统一 `imePadding()`；Dialog 默认内部自带 `imePadding()`、导航栏与 caption padding（`UI/layout/DialogContentLayout.kt:321-340`），BottomSheet 的边界行为见下节。

## 5. Overlay*、Window*：宿主、生命周期与示例

### 5.1 选型与宿主约束

| 家族 | 0.9.0 组件 | 宿主约束 | 作用域/适用场景 |
|---|---|---|---|
| Scaffold-hosted | `top.yukonga.miuix.kmp.overlay.OverlayDialog`、`OverlayBottomSheet`、`OverlayListPopup` | 必须有祖先 Miuix `Scaffold`。`Scaffold` 默认在最高层提供 `MiuixPopupHost()`，并隔离当前/根弹层队列；缺少宿主时弹层不会显示 | 同页或应用根级弹层；`renderInRootScaffold=true`（默认）挂最外层 Scaffold 状态，`false` 挂当前 Scaffold 的边界，适合分栏内局部弹层 |
| Window-level | `top.yukonga.miuix.kmp.window.WindowDialog`、`WindowBottomSheet`、`WindowListPopup` | 不要求 Scaffold；内部用平台 Compose `Dialog`，脱离当前布局树绘制 | 全局对话框、跨路由保留、Activity 级入口、无 Miuix Scaffold 的场景 |
| 低层/偏好 | `PREF.OverlayDropdownPreference`、`OverlaySpinnerPreference`、`WindowDropdownPreference`、`WindowSpinnerPreference` | Overlay 版依赖 Scaffold host；Window 版不依赖 | 设置项内联选择；普通独立菜单可用 `OverlayListPopup`/`WindowListPopup` + `ListPopupColumn` + `DropdownImpl` |

证据：Scaffold 的弹层存储/默认 host 在 `UI/basic/Scaffold.kt:92-123`；MiuixPopupUtils 根/当前队列选择在 `UI/utils/MiuixPopupUtils.kt:184-188,265-269,543-583`；`OverlayDialog`/`OverlayBottomSheet` 的 `renderInRootScaffold` 声明在 `UI/overlay/OverlayDialog.kt:34-37,54,64-76`、`UI/overlay/OverlayBottomSheet.kt:40-43,64,75-87`；Window 版“无需 Scaffold”的 KDoc 在 `UI/window/WindowDialog.kt:25-27`、`UI/window/WindowBottomSheet.kt:26-29`、`UI/window/WindowListPopup.kt:21-25`；文档元数据见 `DOC/components/overlaydialog.md:1-10,20-22`、`DOC/components/windowdialog.md:1-8`、`DOC/components/overlaybottomsheet.md:1-10`。**Overlay 子树会随所属页面卸载；跨路由全局弹层应把 show 状态与 Overlay 调用放在仍存活的根级容器中，例如单一根 Scaffold 内、路由目的地之外。**

### 5.2 `show` 生命周期：必须保持组合挂载

1. **始终调用** `OverlayDialog(show = uiState.showDialog, ...)` 或 `WindowBottomSheet(show = ...)`，由 `show` 控制可见性；不要写成 `if (showDialog) OverlayDialog(...)`、`when` 分支内、`AnimatedVisibility` 内容或会滚出组合的 lazy item。`show=false` 的首帧没有可见内容，但 composable 必须留在组合树里才能接收下一次打开和完成退出动画。
2. `onDismissRequest` 是“用户请求关闭”的回调，不是组件自行帮你把外部状态置 false。外部点击、系统返回、拖拽/点击关闭均调用它；业务代码应在其中写 `show=false`。`onDismissFinished` 在关闭动画完全结束、内部可见状态落为 false 后调用；适合清空草稿/释放一次性资源，不适合替代 `show=false`。若退出途中重新把 `show` 改 true，`LaunchedEffect(show)` 会取消旧退出并回到打开动画，旧退出完成回调不会触发（`UI/layout/DialogContentLayout.kt:110-148`；`UI/layout/BottomSheetContentLayout.kt:131-161`）。
3. `OverlayDialog`/`OverlayBottomSheet` 使用内部 `internalVisible` 过渡：`show=true` 异步置 true、注册宿主；`show=false` 先播退出，再置 `internalVisible=false`、调用 `onDismissFinished`（同上）。外层通过 `DialogLayout(visible=...)`/`PopupLayout(visible=...)` 把内容交给 Scaffold host（`UI/overlay/OverlayDialog.kt:57-86`；`UI/overlay/OverlayBottomSheet.kt:67-100`；`UI/utils/MiuixPopupUtils.kt:165-232,248-309`）。提前移除组合会跳过退出后续，并让宿主状态被清理。
4. `Window*` 同样用共享 `DialogContentLayout`/`BottomSheetContentLayout` 播入场/退场；只是其 `popupHost` 在 `visible` 时额外创建平台 `Dialog`，并在内部应用 `RemovePlatformDialogDefaultEffects()`（`UI/window/WindowDialog.kt:71-106`；`UI/window/WindowBottomSheet.kt:80-123`）。保持挂载的理由相同。平台 Dialog 的 back 回调也调用外部 `onDismissRequest`。
5. 所有六类弹层（两种 Dialog、两种 BottomSheet、两种 ListPopup）都在内容/动作槽提供 `LocalDismissState: (() -> Unit)?`，调用它等于发出关闭请求，所以 `onDismissRequest` 仍需把 `show` 置 false（`UI/theme/DismissState.kt:14-25`；BottomSheet 对 `startAction/endAction/content` 全部提供见 `UI/layout/BottomSheetContentLayout.kt:280-290`；Window Dialog 内容见 `UI/window/WindowDialog.kt:97-105`）。示例中可直接赋值 `show=false`，更直观。

### 5.3 `OverlayDialog` 与 `WindowDialog`

- **签名**：`show: Boolean`、`modifier`、`title: String?`、`summary: String?`、对应颜色、`backgroundColor`、`enableWindowDim=true`、`onDismissRequest/onDismissFinished`、`outsideMargin=DpSize(12dp,12dp)`、`insideMargin=DpSize(24dp,24dp)`、`defaultWindowInsetsPadding=true`、`content`。仅 Overlay 版多 `renderInRootScaffold=true`。**没有 `confirmButton/dismissButton` 参数**，按钮放 content；也**没有 rc06 技能的 `largeScreen`、`motion`、`surface` 参数**。见 `UI/overlay/OverlayDialog.kt:39-87`、`UI/window/WindowDialog.kt:45-107`、`UI/layout/DialogContentLayout.kt:369-405`。
- **颜色与排版**：默认背景 `background`、标题 `onBackground`（18sp Medium、居中、下距12dp）、summary `onSurfaceSecondary`（16sp、居中、下距12dp）。内容容器宽最多420dp；`defaultWindowInsetsPadding=true` 时外围加 IME、导航栏、caption bar padding，并另算 `max(statusBars,captionBar,displayCutout)` 顶部 inset（`UI/layout/DialogContentLayout.kt:273-367`）。
- **自适应形态**：以窗口容器 `height>=480dp && width>=840dp` 判定 large。小屏内容靠底、从窗口底部滑入；大屏居中、fade+scale（0.8→1）；不是固定居中卡片。源码中 `DialogDefaults.isLargeScreen()` 内部私有化判定（`UI/layout/DialogContentLayout.kt:260-270,369-376`）。0.9.0 的 Android 小屏底部形态会按设备圆角计算内容剪切，四角统一 `miuixShape(bottomCornerRadius)`，最小32dp（`258-270,317-319`）。
- **遮罩/交互**：`enableWindowDim=true` 用 `windowDimming`；Overlay 版外层 `DialogLayout` 显式传 `enableWindowDim=false`、`EnableAutoLargeScreen=false`、无外层 transition，实际 dim 与动画在 `DialogContentLayout` 内统一处理（`UI/overlay/OverlayDialog.kt:64-77`；`UI/layout/DialogContentLayout.kt:193-236`）。外点调用 dismiss request，内容消费点击不穿透；系统返回使用 `NavigationBackHandler`，预测返回期间 dim alpha 与位移/缩放跟随（`UI/layout/DialogContentLayout.kt:159-202`）。
- **动效**：遮罩入300ms/出250ms `tween(DecelerateEasing(1.5f))`；内容入场小屏 `spring(dampingRatio=0.88f, stiffness=450f)`，大屏 `folmeSpring(damping=0.9f,response=0.3f)`；退出 `tween(260, DecelerateEasing(1.5f))`（`UI/layout/DialogContentLayout.kt:120-145,204-236`）。
- **WindowDialog 额外要点**：平台 Dialog 只做容器，沿用当前主题环境；`WindowDialog` 仍要处于 MiuixTheme 下才能读取当前色调；它把 `LocalDismissState.current` 接到 `onDismissRequest`（`UI/window/WindowDialog.kt:78-106`）。0.9.0 无 `WindowNavigationEventScope` 或 `WindowComponentFrame` 公共包装；back 由内容 `NavigationBackHandler` + 平台 Dialog 回调承接。

### 5.4 `OverlayBottomSheet` 与 `WindowBottomSheet`

- **参数/默认**：`title?`、`startAction?`、`endAction?`、`backgroundColor=background`、`enableWindowDim=true`、`cornerRadius=28dp`、`sheetMaxWidth=640dp`、`outsideMargin=DpSize(0,0)`、`insideMargin=DpSize(24dp,0dp)`、`defaultWindowInsetsPadding=true`、`dragHandleColor=onSurfaceVariantSummary.copy(alpha=0.2f)`、`allowDismiss=true`、`enableNestedScroll=true`、`onDismissRequest/onDismissFinished`、`content`；Overlay 版另有 `renderInRootScaffold=true`（`UI/overlay/OverlayBottomSheet.kt:45-101`；`UI/window/WindowBottomSheet.kt:50-124`；`UI/layout/BottomSheetContentLayout.kt:786-819`）。默认背景为 `background`，标题文字色 `onSurface`、18sp Medium（`UI/layout/BottomSheetContentLayout.kt:738-747`）。
- **实际内边距与底部安全区（重要）**：`BottomSheetColumn` 实际只应用 `outsideMargin.width` 与 `insideMargin.width` 为左右 padding，底部只吃 `insideMargin.height`；`outsideMargin.height` 与 `insideMargin` 的纵向 top 值不参与上下排布。源码 imports 与实现均没有 `navigationBarsPadding`；`defaultWindowInsetsPadding=true` 只决定是否应用 `imePadding()`（`UI/layout/BottomSheetContentLayout.kt:570-586`）。为贴合 edge-to-edge 手势条，在 content 底部加 `Modifier.navigationBarsPadding()`，或把导航栏底部安全高度并入 `insideMargin` 的 height；默认 0 时底部可能贴系统手势区。窗口高度上限为 `windowHeight - topInset`，`topInset=max(statusBars,captionBar,displayCutout)`，不会覆盖状态栏区域（`329-336,570-577`）。
- **头部空间**：`BottomSheetColumn` **无条件**先放24dp高的 `DragHandleArea`，再放 `TitleAndActionsRow`；标题行固定 `padding(top=6dp,bottom=12dp)`，在 startAction/title/endAction 皆缺省时保留空白，不会在0.9.0中折叠头部。见 `UI/layout/BottomSheetContentLayout.kt:588-604,609-755`。`startAction/endAction` 居中对齐于两端，标题居中；它们与 content 都自动获得 `LocalDismissState`。拖拽手柄可见条静止45×4dp、圆角2dp，按压/拖动时宽到55、纵向 scale1.15（100ms tween），释放150ms回到45与1，绘制 alpha 在0.2与0.35间插值（`609-720`）。
- **拖拽/关闭**：只有一个滚动所有者由 `enableNestedScroll` 决定是否接 nestedScroll；`allowDismiss=false` 时下拖阻力约0.1且返回只复位，不允许拖拽/返回/外点关闭。settle 向下超过150dp，或向下速度超过 `800.dp.toPx()` 时关闭；回弹 `folmeSpring(damping=0.85f,response=0.4f)`；上拖过量与 `allowDismiss=false` 下拖均阻尼0.1（`UI/layout/BottomSheetContentLayout.kt:338-376,377-414,419-520`）。从按钮/直接 show=false 关闭与拖拽甩出关闭路径不同，但最终都调用外部 `onDismissRequest`/`show=false`，退出另由 `show=false` 驱动。退出已有 dragOffset 时直接 snap 到0并结束（`UI/layout/BottomSheetContentLayout.kt:134-159`）。
- **动效**：入/退 default `folmeSpring(damping=0.9f,response=0.38f)`，由自身高度向下偏移到0/0回到自身高度并配合 dim（`UI/layout/BottomSheetContentLayout.kt:131-159,225-256`）。Window 版与 Overlay 版共享相同 sheet 内容、尺寸与动画；Window 版用平台 Dialog，Overlay 版享受 `renderInRootScaffold`（`UI/window/WindowBottomSheet.kt:71-123`；`UI/overlay/OverlayBottomSheet.kt:67-100`）。
- **ListPopup**：`OverlayListPopup`/`WindowListPopup` 需搭配 `ListPopupColumn`，默认最小宽200dp，内容列按最多前8个子项的固有宽度量宽并钳制在200–288dp；默认 `DropdownImpl` 行水平 padding20dp，首项上/末项下20dp，其余纵向12dp，选中内容与勾选图标由 Dropdown token 控制（`UI/basic/ListPopup.kt:72-147`；`UI/basic/Dropdown.kt:61-116`；`UI/overlay/OverlayListPopup.kt:37-76`；`UI/window/WindowListPopup.kt:37-83`）。

### 5.5 宿主/关闭示例（只展示 0.9.0 API）

```kotlin
@Composable
fun MiuixOverlayExample() {
    var confirm by remember { mutableStateOf(false) }
    var actions by remember { mutableStateOf(false) }

    Scaffold { inner ->
        Column(Modifier.fillMaxSize().padding(inner).padding(16.dp)) {
            Button(onClick = { confirm = true }) { Text("删除", style = MiuixTheme.textStyles.button) }
            TextButton(text = "更多操作", onClick = { actions = true })
        }

        // 在固定父组合中始终保留调用；不要包在 if (confirm) / if (actions) 中。
        OverlayDialog(
            show = confirm,
            title = "确认删除？",
            summary = "删除后需要重新导入。",
            onDismissRequest = { confirm = false },
            onDismissFinished = { /* 此时退出动画与清除均结束 */ },
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(text = "取消", onClick = { confirm = false }, modifier = Modifier.weight(1f))
                TextButton(
                    text = "删除",
                    onClick = { /* 执行删除 */; confirm = false },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }

        OverlayBottomSheet(
            show = actions,
            title = "选择操作",
            onDismissRequest = { actions = false },
        ) {
            // v0.9.0 的 sheet 未替内容补 navigationBars 底部安全区。
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp)) {
                TextButton(text = "复制", onClick = { /* 执行 */; actions = false }, modifier = Modifier.fillMaxWidth())
                TextButton(text = "取消", onClick = { actions = false }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
```

`Overlay*` 版本可把 `renderInRootScaffold=false` 用于分栏中的局部 Dialog，此时应在该分栏自己的 `Scaffold` 内调用/保持其组合；应用级确认框保持默认 `true`，并放在根 Scaffold 内。与此等价的“无 Scaffold”版本只改两个 import/名字：`top.yukonga.miuix.kmp.window.WindowDialog`、`WindowBottomSheet`；调用参数与 `show` 生命周期不变，内容中可用 `val dismiss = LocalDismissState.current` 发关闭请求（`DEMO/WindowDialogDemo.kt:43-61`；`DEMO/WindowBottomSheetDemo.kt:45-88`；最小 Scaffold demo 见 `DEMO/SuperDialogDemo.kt:44-62`、`DEMO/SuperBottomSheetDemo.kt:44-61`）。

**Blyy 迁移提示**：现有 `BlyyConfirmDialog`、`BlyyDialog`、`BlyyFormDialog`、`BlyyBottomSheet` 的参数没有 `show`（`APP/components/BlyyDialog.kt:61-70,131-136,176-184,217-222`），调用点通常按需组合。替换成 Miuix 时先把“是否显示”状态提升并让 overlay 恒在组合树中；否则最明显的回归是关闭动画消失、`onDismissFinished`不执行、重开卡顿或弹层不出现。全局确认/更新提示优先 `WindowDialog`，因为其脱离页面 `Scaffold`；若全应用统一到根 Miuix Scaffold，也可用根级 `OverlayDialog`，但要保证根容器位于路由切换之外。

## 6. 按压反馈与动效

### 6.1 默认 press indication：矩形叠加，不是 Material ripple

- `MiuixTheme` 以 `onBackground` 为颜色安装 `MiuixIndication` 到 `LocalIndication`（`UI/theme/MiuixTheme.kt:33-44,67-76`）。`MiuixIndication` 在内容之上 `drawRect`：hover alpha +0.06、focus +0.08、press +0.10、holdDown +0.10，可叠加；动画统一120ms Linear（`UI/utils/MiuixIndication.kt:26-30,63-92,127-132`）。它不是圆形 ripple，不会跟随触摸点扩散；形状依赖外层是否 `clip`（例如 `Surface` 先裁切，`Button` 的 Surface 有 shape）。迁移时去掉 Material `ripple(...)`/`collectIsPressedAsState` 的自定义缩放，否则会出现双反馈或水波纹风格混杂。
- 普通 `Button`/`TextButton` 使用 `Surface(onClick)`，默认 `indication=LocalIndication.current`，无内建按压缩放；`IconButton` 用 `Modifier.clickable` 同样吃默认 indication；`BasicComponent`/Preference 也用默认 `clickable`（`UI/basic/Button.kt:47-79`；`UI/basic/Surface.kt:95-138`；`UI/basic/IconButton.kt:72-90`；`UI/basic/Component.kt:151-168`）。Preference 的 `holdDownState` 用来在菜单展开期间维持 HoldDown 高亮，不等同于普通按下反馈（`UI/basic/Component.kt:133-149`；`PREF/OverlayDropdownPreference.kt:92-101,145-146`）。
- 导航栏项是自有 press alpha 逻辑（选中 0.5、未选 0.6），非上面的几何 overlay（`UI/basic/NavigationBar.kt:150-180,394-421`）。

### 6.2 Sink / Tilt 卡片反馈

`Card` 的交互重载只有在传 `onClick` 时才走交互路径；默认 `pressFeedbackType=PressFeedbackType.None`、`showIndication=false`。静态 Card 重载没有 onClick 参数（`UI/basic/Card.kt:49-134`）。可选反馈定义在 `UI/utils/PressFeedback.kt`：

- `SinkFeedback(sinkAmount=0.94f, animationSpec=spring(dampingRatio=0.8f, stiffness=600f))`：Press 缩到0.94，Release/Cancel 回1（`30-74`）。
- `TiltFeedback(tiltAmount=8f, animationSpec=spring(dampingRatio=0.6f, stiffness=400f))`：以按下位置旁的对角为 pivot，rotationX/Y 约±8°，cameraDistance=12*density，松开回零（`76-157`）。
- 枚举值为 `None/Sink/Tilt`（`159-171`）。推荐只给真正可点击的整卡启用 `pressFeedbackType=PressFeedbackType.Sink`；若希望同时保留主题叠加，用 `Card(onClick=..., showIndication=true)`，不要再在外层叠加 `.clickable`。当前 Blyy 卡片/按钮自定义的0.94/0.97/0.96缩放和渐变高光（`APP/theme/Animation.kt:142-163`；`APP/components/BlyyComponents.kt:481-598`）并非 Miuix Stock Button 动效；保留它们是产品皮肤选择，需单独设计且避免与默认 indication 双重叠加。

### 6.3 组件内部动效参数

| 场景 | 0.9.0 参数/行为 | 源码 |
|---|---|---|
| `folmeSpring(damping,response)` | stiffness=`(2π/response)^2`，`spring(dampingRatio=damping,stiffness=stiffness)`；response 单位秒，越小越快 | `UI/anim/MiuixEasing.kt:10-23` |
| 缓动函数 | `DecelerateEasing(f)` = `1-(1-x)^(2f)`；`AccelerateEasing(f)` = `x^(2f)`；`SinOutEasing(x)=sin(x*π/2)` | `UI/anim/DecelerateEasing.kt:18-26`；`UI/anim/AccelerateEasing.kt:18-29`；`UI/anim/SinOutEasing.kt:10-12` |
| Dialog | 入 dim300 Decelerate1.5、出250；内容入小屏 spring(.88,450)，大屏 folmeSpring(.9,.3)，出260 Decelerate1.5 | `UI/layout/DialogContentLayout.kt:120-146` |
| BottomSheet | 入/退 folmeSpring(.9,.38)；回弹 folmeSpring(.85,.4)；手柄按下100ms/释放150ms tween；拖拽阈值150dp或800dp/s | `UI/layout/BottomSheetContentLayout.kt:131-159,367-414,633-698` |
| 默认主弹层队列（低层 DialogLayout） | dim 入300 `DecelerateEasing(1.5)` / 出250；默认 dialog 入大屏 spring(.9,438.6)+scale.8，小屏 spring(.88,450)上滑；出200 Decelerate1.5。OverlayDialog 自身传 Enter/Exit.None 避免双层，实际用上一条 | `UI/utils/MiuixPopupUtils.kt:93-145,311-427`；`UI/overlay/OverlayDialog.kt:67-75` |
| Popup dim/list | popup dim 入300 SinOut/出150；列表菜单的 fraction spring(.82,362.5)，alpha 入200/出150，内容圆角16dp；scale从0.15成长到1并裁切 Reveal | `UI/utils/MiuixPopupUtils.kt:98-101,137-145`；`UI/basic/ListPopup.kt:188-195,512-587` |
| TabRow | 选中指示块位置 tween200 Linear，滚动居中；无 spring 回弹 | `UI/basic/TabRow.kt:102-111,208-217` |
| Checkbox | 颜色300ms FastOutSlowIn；勾 alpha 入10ms/出150ms；勾 Stroke 200/300ms；按压 Sink 0.85 + spring(.99,986.96) | `UI/basic/Checkbox.kt:67-139` |
| Switch | 拇指位移 spring(.7,987)；按压/拖动/hover 时 scale到1.127，spring(.6,987)；轨道色 spring(.99,438.6)；并带开关触感反馈 | `UI/basic/Switch.kt:81-129` |
| TextField | 聚焦边框宽度 0→2dp 与颜色 animated；浮标签位移/字号 animated | `UI/basic/TextField.kt:113-140,252-277` |
| TopAppBar | 默认吸附 spring(stiffness2500)；小标题显示/隐藏 folmeSpring damping1 response.3/.15；颜色 tween50；具体交叉阈值见4.2 | `UI/basic/TopAppBar.kt:263-277,662-706` |

**减动效风险**：在 0.9.0 `miuix-ui/src` 中检索不到 `MotionDurationScale/areAnimationsEnabled/ReducedMotion` 的显式适配分支；库内动效主要用 Compose Animation API。当前项目已有 `rememberReducedMotion()` 用于 `BlyyEntrance`、`BlyyAnimatedEmptyState`（`APP/components/BlyyEntrance.kt:29-49`；`APP/components/BlyyDesignSystem.kt:350-388`）。迁移时保留 app 自绘动效的减动效开关，并在设备开启“移除动画/时长缩放0”时单独实测 Miuix 的 Dialog/Sheet/Scroll，不以源码推断其完全合规。

## 7. 现有组件 → Miuix 0.9.0 映射

### 7.1 通用设计系统、应用外壳与基础设施清单

清单来自 `APP` 目录公开/内部可复用 Composable 的源码扫描，行号为声明行。`APP/theme/Theme.kt:189` 的 `BlyyTheme` 与 `APP/theme/GameStyles.kt:128-364` 的游戏组件同属 UI 基础层，一并纳入。

| 现有组件（APP 路径:行） | 现有职责 | Miuix 0.9.0 目标 | 判定 | 迁移要点与 0.9.0 依据 |
|---|---|---|---|---|
| `components/BlyyDesignSystem.kt:84` `BlyyButton`（`Primary/Secondary/Tertiary/Text`） | 四变体统一按钮，带可选 icon | `basic.Button` + `ButtonDefaults.buttonColorsPrimary()/buttonColors()`；纯文字用 `TextButton` | 需封装 | 保留 enum API 的薄包装；Primary 粗体/渐变/流光与 Stock 的 overlay 反馈不同。`UI/basic/Button.kt:47-134,136-231` |
| `components/BlyyDesignSystem.kt:103` `BlyyCard` | 三级 elevation、圆角/切角、玻璃色、可选描边 | `basic.Card` + `CardDefaults.defaultColors()` | 需封装 | Stock 无 elevation 枚举、无边框，默认圆角16dp、内容列 insideMargin0；命令中心切角须自绘外层。`UI/basic/Card.kt:49-193` |
| `components/BlyyDesignSystem.kt:152` `BlyyMetricCard` | 标签/值/副值的指标卡 | `Card` + `Column` + `Text` | 需封装 | 保留领域复合布局，内部改 Miuix 排版与容器 token。`UI/basic/Card.kt:49-68`；`UI/basic/Text.kt:74-119` |
| `components/BlyyDesignSystem.kt:188` `BlyyTabRow` | `ScrollableTabRow` 文本 tab + indicator | `basic.TabRow`（或 `TabRowWithContour`） | 直接对应 | 签名同为 tabs/selectedIndex/onTabSelected；Stock 自带 LazyRow 横向滚动与高亮块，不再需要 Material `Tab`/`TabIndicatorOffset`。`UI/basic/TabRow.kt:70-155` |
| `components/BlyyDesignSystem.kt:237` `BlyySearchBar` | 搜索框、占位、清空按钮、聚焦描边 | `basic.SearchBar` + `InputField` | 需封装 | SearchBar 只负责展开/结果槽，输入胶囊由 InputField；Stock `InputField` 自己管理默认占位 label 与清除图标，清空与收起行为见 `UI/basic/SearchBar.kt:80-128,155-213,290-305` |
| `components/BlyyDesignSystem.kt:327` `BlyyScreenScaffold` | `Column` + 顶栏 `statusBarsPadding` + 内容 padding | `basic.Scaffold` + `TopAppBar`/`SmallTopAppBar` | 需封装 | 改为按页 Scaffold；`floatingBottomInset` 改由 bottomBar/Scaffold padding 统一管理，移除重复 top 安全区。`UI/basic/Scaffold.kt:77-123,286-304` |
| `components/BlyyDesignSystem.kt:351` `BlyyAnimatedEmptyState` | 空态淡入/缩放、减动效直切 | 无聚合组件；`Text`/`Icon`/`Button` 自建 | 无对应 | 保留聚合空态与减动效；仅换内部基元，0.9.0无空态组件。 |
| `components/BlyyDesignSystem.kt:391` `BlyySuccessBanner` | 成功色横幅 | 无 Banner；`Surface`/`Card` + `Text` | 无对应 | 保留应用 success 语义色；Miuix 只定义 error 家族。`UI/theme/Colors.kt:68-122` |
| `components/BlyyDesignSystem.kt:448` `BlyyStateScaffold` | loading/error/empty/data 状态编排、缓存旧数据错误条 | 无对应聚合 | 无对应 | 继续保留状态机；加载原子可换 `CircularProgressIndicator`，重试用 `TextButton`。`UI/basic/ProgressIndicator.kt:124-207` |
| `components/BlyyDesignSystem.kt:581` `BlyySegmentedControl` | 泛型选项、图标、选中渐变/按压 | `basic.TabRow` / `TabRowWithContour`（文本） | 需封装 | 0.9.0无泛型 SegmentedControl；需保留 app 泛型/图标包装，底层可用 Tab 风格或自绘。`UI/basic/TabRow.kt:70-267` |
| `components/BlyyComponents.kt:95` `AdaptiveScreenBackground`、`:115` `CommandCenterBackground` | 品牌渐变/光晕画布 | `Scaffold(containerColor=...)` / `Surface` 作为底；自绘保留 | 需封装 | Miuix 默认纯色 surface；保留装饰需自绘背景并按 Miuix 色板调整。`UI/basic/Scaffold.kt:88-105`；`UI/basic/Surface.kt:45-77` |
| `components/BlyyComponents.kt:161` `BlyyTopBar`、`:265` `ClassicTopBar` | 标题/副标题、返回/菜单二选一、动作、表头装饰 | `TopAppBar`（可收起）或 `SmallTopAppBar`（固定） | 需封装 | 将 onBack/onMenu 合成 navigationIcon slot，actions slot；去掉外层状态栏 padding；若需保留 HUD 玻璃渐变，则不可直接使用默认顶栏。`UI/basic/TopAppBar.kt:102-243` |
| `components/BlyyComponents.kt:351` `BlyyPanel` | 经典圆角/指挥切角面板、光源装饰、边框 | `Card` | 需封装 | 默认内容容器用 Card；HUD 切角/L 角标保留自定义 draw，通过 `CardDefaults.defaultColors` 或 Outer Surface。`UI/basic/Card.kt:49-68,145-193` |
| `components/BlyyComponents.kt:482` `BlyyPrimaryButton` | 三段渐变、顶部高光、主色辉光、按压流光/阴影回落 | `Button` + `ButtonDefaults.buttonColorsPrimary()` | 需封装 | 保留品牌主按钮时留自绘，不要叠 Material ripple；纯 Miuix 版改 Stock Button。`UI/basic/Button.kt:45-79,178-195` |
| `components/BlyyComponents.kt:629` `BlyySecondaryButton` | 描边次要按钮、可按压缩放 | `Button` 默认 colors 或 `TextButton` | 需封装 | 原描边/辉光无内建，使用默认 secondaryVariant 填充是视觉改动。`UI/basic/Button.kt:160-176,200-213` |
| `components/BlyyComponents.kt:699` `BlyyChip` | 筛选标签、选中渐变、最小触控尺寸 | 无 Chip；可用 `Button`/`TabRow` 自建 | 无对应 | 保留 app Chip 包装，换 Miuix 色/形状与默认 indication；注意 Material `minimumInteractiveComponentSize` 不继承。 |
| `components/BlyyComponents.kt:837` `BlyyEmptyState`、`:926` `BlyyErrorState`、`:969` `BlyyLoadingState` | 空/错/载入展示 | 前两者无聚合；加载可用 `CircularProgressIndicator`/`LinearProgressIndicator` | 无对应 | 保留业务聚合；error 可用 Miuix error 色，加载的36dp/3dp等自选参数显式保留。`UI/basic/ProgressIndicator.kt:48-207` |
| `components/BlyyComponents.kt:1003` `BlyySettingsRow` | 图标+标题+描述+Switch、asCard | `SwitchPreference` | 需封装 | description→summary、icon→startAction、checked/onCheckedChange 同名；外壳 asCard 由 Card 或直接扁平行决定。`PREF/SwitchPreference.kt:44-92` |
| `components/BlyyComponents.kt:1111` `BlyySectionPanel` | 图标分组头、可选独立子卡 | `SmallTitle` + `Card` 组合 | 需封装 | 图标徽章与装饰线自绘；标准文字版直接 SmallTitle 外置、Card 内收敛。`UI/basic/SmallTitle.kt:23-43`；`DOC/components/smalltitle.md:70-89` |
| `components/BlyyComponents.kt:1207` `BlyySpeechBubble` | 有尾尖/紧凑对话气泡 | 无气泡组件；`Surface` + 自绘三角 | 无对应 | 保留聊天领域组件，只有边色/字色需适配主题。 |
| `components/AppChrome.kt:182` `ModernNavigationBar` | 玻璃胶囊底栏、多路由高亮、触感、脉冲选中 | `FloatingNavigationBar` + `FloatingNavigationBarItem`；常规可用 `NavigationBar` | 需封装 | 保留 screens/currentDestination/onNavigate API；去掉外层 `navigationBarsPadding` 双安全区，选中反馈改内置 alpha/粗体，默认 IconOnly 需显式设 label 用途与 icon ImageVector。`UI/basic/NavigationBar.kt:72-123,279-490` |
| `components/AppChrome.kt:407` `ModernDrawerSheet` | `ModalNavigationDrawer` 侧栏、分组菜单 | 无 Drawer/NavigationDrawer 组件 | 无对应 | 继续用现有侧栏容器，菜单行可改 `ArrowPreference` 放 Card，或另用 WindowBottomSheet 作底部菜单（形态改变）；0.9.0无 ModalDrawerSheet 对应。 |
| `components/AppChrome.kt:885` `UpdateAvailableDialog` | 更新 dialog 复杂内容与渠道卡片 | `OverlayDialog` 或 `WindowDialog` + `Card`/`Button` | 需封装 | 去掉 M3 AlertDialog，提升 show 并恒挂载；原 icon/title/text 槽映射到 Overlay content，强确认按钮用 TextButton primary；渠道卡片用 Card/自定义。`UI/overlay/OverlayDialog.kt:39-87`；`UI/window/WindowDialog.kt:45-107` |
| `components/BlyyDialog.kt:62` `BlyyConfirmDialog` | 确认/危险操作 dialog | `OverlayDialog`（根 host）或 `WindowDialog` | 需封装 | 保留 title/message/confirmText/dismissText/enum 回调，内部改为 show-driven；危险色用 error token 明确指定按钮。`UI/layout/DialogContentLayout.kt:369-405` |
| `components/BlyyDialog.kt:133` `BlyyDialog` | 任意内容弹窗外壳 | `OverlayDialog(title=null,summary=null)` / `WindowDialog` | 需封装 | 原 content-only 可映射到无标题 Overlay；需接管显示状态与恒挂载。`UI/overlay/OverlayDialog.kt:39-87` |
| `components/BlyyDialog.kt:177` `BlyyFormDialog` | 标题、任意表单、confirm/dismiss 槽 | `OverlayDialog`/`WindowDialog` + `TextField` | 需封装 | 表单内容放 content；按钮槽改 Row+Button；保留可选 icon 作为自定义头内容。 |
| `components/BlyyDialog.kt:219` `BlyyBottomSheet` | M3 ModalBottomSheet + 材质面板 | `OverlayBottomSheet`/`WindowBottomSheet` | 需封装 | 改为显式 show；跨页面 default 选 WindowBottomSheet，不复制外部 M3 `sheetState`；0.9.0 无 `skipPartiallyExpanded`，高度随内容受窗口上限，手柄与头部内建。`UI/window/WindowBottomSheet.kt:50-124` |
| `components/BlyyDialog.kt:256` `BlyyDragHandle` | 独立40×4dp拖拽手柄 | BottomSheet 内置手柄，无独立公开组件 | 无对应 | 不再用于 Miuix Sheet；Stock 手柄45×4、按压变形，并非同尺寸原组件替代。`UI/layout/BottomSheetContentLayout.kt:609-720` |
| `components/BlyyEntrance.kt:30` `BlyyEntrance` | 错峰淡入上移、减动效 | 无入场组件 | 无对应 | 保留 app 动效包装或按新动效规范重写；0.9.0 无 reduced-motion 专用包装。`APP/components/BlyyEntrance.kt:29-57` |
| `components/BlyyListItem.kt:72` `BlyyListItem` | 64dp列表行、图标/副标题/尾图/可按压、asCard | `ArrowPreference`（可点）或 `BasicComponent` + `ArrowRight`/自定义尾槽 | 需封装 | summary 对齐 subtitle；leadingIcon 放 startAction；onClick=null 时 Stock 无点击态；高度从64→56需设计确认。`PREF/ArrowPreference.kt:49-111`；`UI/basic/Component.kt:117-168` |
| `components/BlyyListItem.kt:208` `BlyySnackbarHost` | Material3 SnackbarHost 包装 | `basic.SnackbarHost` + `basic.SnackbarHostState` | 需封装 | 状态类型完全不同，需要统一调用点；Miuix `SnackbarHostState.showSnackbar` 返回自身 `SnackbarResult`，时长 Short默认4s、Long10s、Custom、Indefinite，系统无障碍时延长（`UI/basic/Snackbar.kt:125-238`）。 |
| `components/BlyySkeleton.kt:41` `BlyyShimmerBlock`、`:67` `BlyySkeletonList`、`:112` `BlyySkeletonGrid` | Shimmer 占位块/列表/网格 | 无 Skeleton/Shimmer 组件 | 无对应 | 保留现有 shimmer（第三方修饰符）并只换主题色或改用 Miuix `ProgressIndicator`；普通 Lazy 网格布局可继续。`UI/basic/ProgressIndicator.kt:48-207` |
| `components/BlyyTextField.kt:60` `BlyyTextField` | 56dp、label/placeholder、前后icon、errorMessage、键盘/变换 | `basic.TextField(value:String,onValueChange:String)` | 需封装 | 0.9.0有 String/TextFieldValue/TextFieldState 三覆盖；无 `placeholder/isError/supportingText` 参数。保留 wrapper 参数，label/icon 用官方槽位，错误文案在下方单独 Text；corner16、insideMargin16等按3.2。`UI/basic/TextField.kt:87-111,225-250,363-388,474-489` |
| `components/BlyyTextField.kt:217` `BlyySearchField` | 带清空图标的轻量搜索输入 | `SearchBar` + `InputField` | 需封装 | 可取代双击清空手势；需接入 expanded/onExpandedChange 结果槽协议。`UI/basic/SearchBar.kt:79-128,155-168` |
| `components/BlyyTextField.kt:260` `StableOutlinedTextField` | 本地 TextFieldValue 保光标，接 StateFlow String | `TextField(value:String)` 或 `TextField(value:TextFieldValue)` | 需封装 | 现有 API 有多个 Material 专属槽（supportingText/colors/shape/readOnly）；用包装保持调用点，不一定再需要自维护本地光标逻辑，须用聊天长文本做实测确认。`UI/basic/TextField.kt:225-330,362-460` |
| `theme/Theme.kt:189` `BlyyTheme` | Material3 颜色/字体/形状 + 动态色锁品牌 | `MiuixTheme(controller/colors/textStyles/smoothRounding)` | 需封装 | 双主题并行桥接；0.9.0 MiuixTheme 不读取 MaterialTheme，动态色彩策略如1.4；不要一次性删 MaterialTheme 影响未迁移组件。`UI/theme/MiuixTheme.kt:26-79`；`EX/ui/Theme.kt:20-48` |
| `theme/GameStyles.kt:128` `GameScoreChip`、`:159` `GameScoreBanner`、`:191` `GameHintBanner` | 游戏信息标签/横幅 | 无同类聚合；内部可换 `Text`/`Surface`/`Card` | 无对应 | 保留领域视觉与游戏状态语义。`UI/basic/Text.kt:74-119`；`UI/basic/Card.kt:49-68` |
| `theme/GameStyles.kt:223` `GameResultCard`、`:274` `GameWrongCard`、`:335` `GameGlassCard` | 游戏结果/答错/玻璃卡 | `Card` 仅作基础容器；玻璃与状态图无对应 | 无对应 | 保留自绘或逐步以 Card 壳替换；0.9.0无 GlassCard。 |
| `theme/GameStyles.kt:291` `GameButton` | 游戏主操作渐变按钮 | `Button` + primary colors | 需封装 | 保留游戏动效/图标槽，去除 Material ripple，按需叠加 Miuix indication。`UI/basic/Button.kt:45-79,178-195` |
| `theme/GameStyles.kt:310` `GameStatItem`、`:364` `GameIconBadge` | 统计项/图标徽章 | `Text`/`Icon` + 自定义容器 | 无对应 | 领域自绘保留，颜色可映射 Miuix token。 |
| `components/ShipCard.kt:48` `ShipCard` | 舰船图鉴卡片/收藏/立绘 | 无对应 | 无对应 | 保留复杂图片/收藏/领域布局；外层若用 Miuix 仅替换壳与按压 indication。 |
| `components/ShipCardShimmer.kt:13`、`components/ZoomableImage.kt:42`、`components/RobustAvatar.kt:195`、`components/GaussianBlurBackdrop.kt:67`、`components/WatermarkPicker.kt:62,102` `WatermarkPickerRow`/`WatermarkAssetImage`、`components/SecretaryChibiOverlay.kt:160,838` `SecretaryChibiOverlay`/`SecretaryOverlayAuxiliaryContent`、`components/VoiceCardPreviewOverlay.kt:78`、`components/Spine4SdView.kt:91`、`components/SpineSdView.kt:112` | 图像缩放、头像、模糊、水印、桌面宠物、语音卡预览、Spine 渲染 | 无对应 | 无对应 | 领域/媒体基础能力，不属于 Miuix 0.9.0；保持原组件与手势，仅作容器/主题适配。 |

### 7.2 页面级/领域组件分组清单

以下为其余由扫描识别的公开 Composable 家族。它们不是可一键替换的库组件：外层通用控件按7.1映射，领域内容按其职责判定。判定针对“整个现有组件由 Miuix 替代”的可行性。

| 家族与现有声明（APP 路径:行） | Miuix 0.9.0 可复用部分 | 判定 | 实施边界 |
|---|---|---|---|
| 页面与状态：`AppRoot.kt:164` `AppContent`；`screens/AboutScreen.kt:93`、`BackupRestoreScreen.kt:78`、`BirthdayCalendarScreen.kt:78`、`IconSettingsScreen.kt:83`、`GuessHistoryScreen.kt:88`、`PersonalScoreScreen.kt:78`、`SettingsScreen.kt:51`、`ShipDetailScreen.kt:79`、`ShipGalleryScreen.kt:50`、`ArchiveSwitcherSettingsDialog.kt:50` `ArchiveSwitcherSettingsDialog`、`SecretaryShipPickScreen.kt:60,75` `SecretaryShipPickFromHomeScreen`/`SecretaryShipPickFromGalleryScreen`、`SecretaryShipSettingsScreen.kt:123`、各类 `SecretaryShip*`、`Jiuxin*`、`Watermark*`、`ImageCropperScreen.kt:62`、`Avatar*Screen.kt`、`GalleryScreen.kt:98`、`SdResourceGalleryScreen.kt:94`、`StudentGalleryScreen.kt:201`、`VoiceScreen.kt:126,156,751` `VoiceScreen`/`VoiceScreenContent`/`LanguageButton` | `MiuixTheme`、`Scaffold`、`TopAppBar`/`SmallTopAppBar`、`Card`、`Button`、`Text` | 需封装 | 逐页迁外壳与通用基元；`ArchiveSwitcherSettingsDialog` 用 show-driven Dialog 包装；相机/裁剪/游戏/Live2D/图库网格保留领域实现与自绘 WindowInsets。 |
| `screens/HomeScreen.kt:114,683,882` `HomeScreen`/`EmptyFavoritesView`/`PremiumInteractiveButton`；`screens/GuessImageScreen.kt:99` `GuessByImageScreen`、`GuessSkillScreen.kt:83` `GuessBySkillScreen`、`GuessVoiceScreen.kt:95` `GuessByVoiceScreen`；`screens/AssistantScreen.kt:94`、`AssistantConfigScreen.kt:66`；`screens/config/BuildFilterSheet.kt:66` `BuildFilterSheet`；`screens/assistant/AssistantProfilePanels.kt:126,304,375,439,539` `AssistantProfileHeader`/`AssistantStatsGrid`/`AssistantSectionBanner`/`AssistantProgressCard`/`AssistantReadinessCard` | Scaffold/TopBar/Button/Card/TextField/Snackbar/底部 Sheet | 需封装 | 高级 HUD 主按钮仍走 `BlyyPrimaryButton` 自绘分支；普通按钮与表单可替换；BuildFilterSheet 改 show-driven BottomSheet，助理统计/进度卡保留复合布局、进度原子可换 `LinearProgressIndicator`。 |
| `screens/chat/ChatTopBar.kt:164` `JuusChatTopBar`；`ChatInputBar.kt:164`；`ChatPanels.kt:165,238,289,385` `UserConfigDialog`/`EmptyChatState`/`HistoryPanel`/`GroupMemberPanel`；`ChatBubbles.kt:169,257` `TypingIndicator`/`MessageBubble`；`ChatSheets.kt:166,259,456,605` `AvatarPickerSheet`/`BackgroundPickerSheet`/`MessageActionSheet`/`MessageEditSheet`；`JiuxinChatScreen.kt:178` | TopAppBar/TextField/Button/OverlaySheet；气泡/打字指示无对应 | 需封装 | 保留聊天输入、IM 面板与动作表业务；`UserConfigDialog`转 WindowDialog/OverlayDialog，各 Sheet 转 WindowBottomSheet/OverlayBottomSheet并恒挂载；气泡/打字动画保持领域自绘。 |
| `screens/config/ConfigCards.kt:123,218,335` `PresetCard`/`ApiConfigCard`/`PersonaConfigCard`；`ConfigDialogs.kt:120` `VoiceShipPickerSheet`；`ConfigSections.kt:171,248,275,353,461,705` `ConfigMainMenu`/`ConfigStatPill`/`ConfigSectionCard`/`PresetsSection`/`ApiSection`/`PersonaSection`；`AssistantProfilePanels.kt:126,304,375,439,539` | Card/SmallTitle/Text/TextField/Switch/Button/OverlayBottomSheet | 需封装 | 配置卡保留业务表单；设置行用 SwitchPreference/ArrowPreference 包装；picker sheet 改 show-driven；`ConfigStatPill`/Banner等无直接对应。 |
| `screens/ConversationListScreen.kt:109`；`ConversationSheets.kt:104,552` `JuusNewChatSheet`/`JuusNewGroupSheet`；`AssistantProfilePanels` 中列表/卡片；`screens/AssistantConfigScreen.kt:66` 等 | Miuix TextField/Button/ArrowPreference/OverlayBottomSheet/WindowBottomSheet | 需封装 | M3 `DropdownMenu` 改 `OverlayDropdownPreference`/`OverlayListPopup` 或 Window 版；新建会话表单纯内容迁移，状态由上层持有。 |
| `screens/gallery/GalleryFilterSheets.kt:86,291` `ModernFilterBottomSheet`/`FacetFilterBottomSheet`；`GallerySearchComponents.kt:72,114,191` `SearchToggleButton`/`ModernFilterButton`/`SearchDropdownPanel`；`GalleryTopBar.kt:74` `AdaptiveGalleryTopBar`；`ShipContextMenuSheet.kt:78`；`GalleryScreen.kt:98` | TopAppBar/SearchBar/InputField/Button/Card/OverlaySheet/ListPopup | 需封装 | 搜索框可用 SearchBar+InputField，筛选/上下文表用 WindowBottomSheet/OverlayBottomSheet；搜索建议下拉可 ListPopupColumn，但多选/筛选状态自持；顶部多动作、玻璃/渐变动效保留 app 容器。 |
| `screens/gameimport/GameAssetViewerScreen.kt:100`、`GameExportProgressDialog.kt:43`、`GameImportScreen.kt:126`、`GameImportTabs.kt:132,179,773,1503` `GameImportStatusBar`/`BundlesTab`/`LibraryTab`/`AssetDetailSheet` | `LinearProgressIndicator`/`CircularProgressIndicator`、Dialog/WindowBottomSheet、Card/Button/TabRow | 需封装 | 导出Dialog改 WindowDialog/OverlayDialog 并保持 show；导入标签可用 TabRow；资产卡片/预览与状态条保留游戏导入业务。 |
| `screens/guess/GuessChrome.kt:76,106,155,234,309` `GuessTopBar`/`GuessIconAction`/`GuessScoreChip`/`GuessMetaBar`/`GuessQuestionFrame`；`GuessGameComponents.kt:100,155,294,353,378,408,431,515,571,609,634` `GuessErrorBanner`/`GuessDifficultySelector`/`GuessHintsSection`/`GuessHintButton`/`GuessActionButton`/`GuessInputField`/`GuessCorrectCard`/`GuessAnswerCard`/`GuessWrongCard`/`GuessRewardImage`/`GuessSettlementDialog`；`GuessSkillComponents.kt:83,172,293,367,497,562` `GuessSkillQuestionCard`/`SkillIconRow`/`SkillIconImage`/`GuessSkillAnswerCard`/`GuessSkillReveal`/`GuessCheckingBanner` | TopAppBar/Button/TextField/Card/Text/OverlayDialog；专属卡片与动效无对应 | 需封装 | 外壳与结算 Dialog可替换；答案卡/正确/错误高亮、奖励图、技能图标与游戏动效仍为领域组件；难度选择器保留或重构到自建分段组件。 |
| `screens/live2d/Live2dLibraryScreen.kt:114`、`Live2dViewerScreen.kt:257`、`Live2dViewerSheets.kt:166,291` `CompanionSettingsSheet`/`GyroSettingsSheet` | WindowBottomSheet/OverlayBottomSheet + SwitchPreference/ArrowPreference/Button | 需封装 | Live2D 舞台、触控、渲染管线无对应；设置表仅换弹层宿主与设置行，保留陀螺/Live2D状态回调。 |
| `screens/voice/VoicePlayerBar.kt:105,370,502` `GlassPlayerControlBar`/`CollapsedPlayerBar`/`ExpandedPlayerBar`；`VoicePlayLaterSheet.kt:101` `PlayLaterBottomSheet`；`VoiceScreen.kt:126,156,751` | Sheet/IconButton/Button/Text；播放器控制栏无对应 | 需封装 | 播放器自绘控制条与进度/队列动效保留；稍后播放表改 WindowBottomSheet/OverlayBottomSheet并保留业务 state。 |
| `screens/StudentGalleryOverlays.kt:103,250` `ImageViewerOverlay`/`VideoPlayerOverlay`；`screens/ImageCropperScreen.kt:62`、`AvatarCropScreen.kt:87`、`AvatarFigurePickerScreen.kt:61`、`WatermarkCameraScreen.kt:83`、`WatermarkEditorScreen.kt:95`；`screens/SecretaryShipPickScreen.kt:60,75`、`SecretaryShipRandomScreen.kt:75`、`SecretaryShipModeScreen.kt:107`、`JiuxinConfigScreen.kt:127`、`JiuxinShipConfigScreen.kt:87`；`screens/guess/...` 的答案图与 `HomeScreen` 动效 | 通用按钮/文字/Sheet可复用；媒体覆盖层、裁剪、相机水印、角色选择随机动画无对应 | 无对应 | 保留全屏媒体交互与自绘 overlay，避免 Miuix Scaffold/默认 insets 干预手势；仅迁平面 UI 控件。 |
| `screens/birthday/BirthdayCalendarScreen.kt:78`、`gallery/ShipContextMenuSheet.kt:78`、`screens/gallery/GallerySearchComponents.kt:72,114,191`、`screens/guess/GuessGameComponents.kt` 各项等 domain-specific 视图 | 可用 Card/Text/Button/TabRow 重建外观，但无同名专用库组件 | 无对应 | 继续保留业务组件，按第1–3章 token 校准视觉；不要为每个领域卡向 core 库找同名 API。 |

### 7.3 迁移顺序与集成风险（针对 Blyy）

1. **先并存主题再换控件**：保留 `MaterialTheme` 供未迁页面/第三方控件；同时在 Miuix 子树安装 MiuixTheme。动态色需两套独立策略，Miuix 的 Monet 会重映射 primary 等；若要品牌锁定，使用自定义 `Colors` 非 Monet 路径。
2. **原语先行、复合包装跟上**：Text/Button/Card/Preference/TabRow/TextField/Snackbar 的基元替换先通过薄包装完成；保留业务 enum 与回调，避免一次牵动全部 screens。领域自绘先只改颜色 token，不强行改成 Stock Miuix 外观。
3. **外壳逐页替换并清理 inset owner**：当前 `BlyyScreenScaffold`、`ModernNavigationBar` 已有手动系统栏 padding；Miuix TopAppBar/NavigationBar 默认也处理，迁移时两套只留一套。`AppRoot` 的 Navigation Compose 路由管理与页面内弹层状态要协调。
4. **最后迁移弹层生命周期**：先改公共 dialog/sheet 包装和调用点，统一提升 `show`、外部 `onDismissRequest`、恒挂载；跨路由使用 Window 版或根级宿主。该阶段需要专门回归：系统返回、连续开关、退出中重开、键盘、横竖屏、手势导航条、嵌套 Scaffold/分栏。
5. **验证分层**：本文只完成源码/文档核对；后续实现需分别记录编译验证、Android runtime/visual 验证。重点截图矩阵：浅/深/自定义 seed Monet，手机/≥840×480 大屏，字体放大，开启/关闭 G2 corners，三键/手势导航、IME 弹起，API<31/31-32/33+ 的色源差异。

## 8. 0.9.0 与 0.9.5-rc06 技能的 API 漂移警示

以下“rc06 侧”指本次加载的 `miuix-components`/`miuix-guidelines` 技能及其参考文件默认描述的版本；请勿把其中未在本快照出现的声明写入 Blyy 代码。0.9.0 侧均以本快照源码核验。

| 风险点 | rc06 技能常见写法/默认 | 0.9.0 快照的准确事实与处理 | 0.9.0 证据 |
|---|---|---|---|
| 版本与 Android 坐标 | 默认 `0.9.5-rc06`；推荐 `miuix-ui-android:0.9.5-rc06` 等 | 本项目固定 `0.9.0`；按1.1的0.9.0坐标。不要用 rc06 的编译版本/编译器假设处理本项目 | `.work_tmp/miuix090/README.md:27-36`；`.work_tmp/miuix090/docs/guide/getting-started.md:63-76` |
| 图标模块与类型 | `miuix-icons-symbol-android`、`MiuixIcons.Symbol.*.toImageVector()`、`rememberSymbolPainter` | 0.9.0 是 `miuix-icons`；核心只有 `MiuixIcons.Basic` 几个箭头/勾/搜索，扩展图标在 `top.yukonga.miuix.kmp.icon.extended`，全是 `ImageVector` 扩展属性；顶层 `MiuixIcons.Ok/Back/Settings` 直接传 `icon`，无 Symbol/painter 转换。`icons.md` 顶部的 `icon.icons.Ok` 示例也旧于源码/demo；以 `IconDemo` 和生成源码为准 | `CORE/icon/MiuixIcons.kt:6-11`；`UI/icon/basic/ArrowRight.kt:4-17`；`ICON/extended/Back.kt:4-15`；`DEMO/IconDemo.kt:20-64`；`.work_tmp/miuix090/settings.gradle.kts:42-48` |
| 扩展生态模块/菜单 | `miuix-glass-android`、`miuix-material-android`、`miuix-nav-android`；`GlassDialog`/`GlassBottomSheet`、`OverlayIconDropdownMenu`/`WindowDropdownMenu`、`miuix-nav` transition/coordinator | 0.9.0 无这些模块与组件；相关枚举列表只有 `.preference` 的8类 Preference，对应8个源码文件（Switch/Checkbox/Radio/Arrow + Overlay/Window Dropdown/Spinner）。上述清单之外的 Glass/material/nav API 不应出现在 0.9.0 路径；模糊仅单独的 `miuix-blur`，形状是 `miuix-shapes`，导航 UI 是 `miuix-navigation3-ui` | `.work_tmp/miuix090/README.md:27-36`；`.work_tmp/miuix090/settings.gradle.kts:42-48`；`PREF/` 源码目录；`UI/overlay/`、`UI/window/`源码目录 |
| ThemeController / MiuixTheme | rc06 setup 声称主题还提供 `ProvideDisplayCutoutFix`；未强调 `isDark` 分支与 keyColor 限制 | 0.9.0 `MiuixTheme` 只注入 Colors/TextStyles/Indication/ColorSchemeMode/OverscrollFactory/SmoothRounding，无 cutout fix；`ThemeController` 只读属性、按构造参数与 key 重建；`isDark` 仅对 System/MonetSystem 生效；Monet `keyColor=null` 时不转发自定义 style/spec | `UI/theme/MiuixTheme.kt:33-45,67-78`；`UI/theme/ThemeController.kt:216-263` |
| 文字颜色与 Defaults | 技能/文档概括为样式色默认 `onBackground`；误用 `TextButtonDefaults` | 0.9.0 文字角色无颜色，取 `LocalContentColor`；调用方需在无 Surface 的自绘区域显式给色。`ButtonDefaults` 同时拥有 Button/TextButton 四类 colors 工厂，无 `TextButtonDefaults`；`TextButton` 是带填充容器而非透明文本按钮 | `UI/theme/TextStyles.kt:146-230`；`UI/basic/Text.kt:93-96`；`UI/basic/Button.kt:136-231` |
| TextField 重载 | rc06 高频陷阱表只列 `TextField(state=rememberTextFieldState(), label=...)` | 0.9.0 同时有 `TextField(state:TextFieldState)`、`TextField(value:TextFieldValue,onValueChange)`、`TextField(value:String,onValueChange)`。现有 `BlyyTextField` 不必先全改 State；三版均无 `placeholder/isError/supportingText`，用 `label/useLabelAsPlaceholder/borderColor/labelColor/leadingIcon/trailingIcon` 与外部错误文本承载。`rememberTextFieldState` 来自 foundation，不在 Miuix | `UI/basic/TextField.kt:86-111,224-250,362-388`；`EX/component/TextFieldSection.kt:10,29` |
| Overlay 新参数/新动作预设 | rc06 有 `DialogMotion/SheetMotion`、typed glass surface、`largeScreen:Boolean?` 等；有的示例按新签名写 `motion=...`、`surface=...` | 0.9.0 `OverlayDialog/OverlayBottomSheet` 无 motion、surface/glass槽、largeScreen 参数或 DialogDefaults.MaxWidth 参数；只用 `backgroundColor`、`enableWindowDim`、固定外边距/填充。大屏形态由内部 840×480 自动判定，背景/缩放/spring 写死在内容布局。Overlay 版独有 `renderInRootScaffold` | `UI/overlay/OverlayDialog.kt:39-87`；`UI/overlay/OverlayBottomSheet.kt:45-101`；`UI/layout/DialogContentLayout.kt:258-270,369-405`；`UI/layout/BottomSheetContentLayout.kt:786-819` |
| Window* 宿主与包装 | rc06 有 `WindowComponentFrame/LocalWindowComponentFrame`、`WindowNavigationEventScope`、Glass wrappers | 0.9.0 `Window*` 无 ComponentFrame/NavigationEventScope 公共包装；三者在内容内用 `NavigationBackHandler`/平台 Dialog 回调与 `LocalDismissState`。Window* 仍无 `renderInRootScaffold`，不依赖 Scaffold；自身仍须 Theme 上下文且 show-driven 恒挂载 | `UI/window/WindowDialog.kt:45-107`；`UI/window/WindowBottomSheet.kt:50-124`；`UI/window/WindowListPopup.kt:37-83`；`UI/theme/DismissState.kt:14-25` |
| Sheet 头部条件与维度 | rc06 陷阱称任一 title/startAction/endAction 非空才预留头部；常见默认宽度/内边距假设按 rc06 | 0.9.0 始终放24dp DragHandleArea + 固定顶部6/底部12的标题行动画区，空标题仍占位；默认 maxWidth640dp、corner28dp、outside(0,0)、inside(宽24,高0)，底部只加 inside.height与可选 IME，无内建 navigationBars 底 padding。不可照抄 rc06 的“header 三槽全空自动折叠”假设 | `UI/layout/BottomSheetContentLayout.kt:549-604,609-755,786-819` |
| 导航栏默认尺寸 | rc06 迁移摘要明确 `NavigationBarDefaults.ItemHeight` 从64dp改56dp，并统一底部 insets 计算 | 0.9.0 `ItemHeight=64dp`（iOS 48dp）；底部规则是 `navigationBars+captionBar` 的独立 spacer；`FloatingNavigationBar` 是另一套 bottomPaddingValue（8+nav或36）与默认 IconOnly。不要按 rc06 的56dp/统一24dp下限设死高度或做视觉验收 | `UI/basic/NavigationBar.kt:73-122,279-369,492-568` |
| 偏好/菜单符号 | rc06 目录含 `OverlayCascadingListPopup`、Windows Cascading、Overlay/Window DropdownMenu/Icon菜单、`*IconDropdownMenu` | 0.9.0 仅有 Overlay/Window DropdownPreference 与 SpinnerPreference（各两种，共8个preference文件）；没有级联菜单/图标菜单类。用普通 `OverlayListPopup/WindowListPopup` + `ListPopupColumn/DropdownImpl` 或两版 DropdownPreference。`WindowDropdownPreference` 仍依赖 `WindowListPopup`，内部用 LocalDismissState关闭 | `PREF/` 8文件；`PREF/WindowDropdownPreference.kt:23-35`；`UI/basic/ListPopup.kt:79-147`；`UI/basic/Dropdown.kt:61-116` |
| 文档自身漂移 | 同一 0.9.0 快照 docs 中 `colors.md` 的 dark onError、`textstyles.md` 颜色、`icons.md` 导入、`scaffold.md` 部分 NavigationBar 示例都有旧内容 | 逐项以源码为准：dark onError白；Text 取 LocalContentColor；icons导入 `icon.extended` 且直接 ImageVector；Scaffold文档里 `NavigationBar(items=...,selected=...)` 不是当前声明，当前 `NavigationBar` 只接 RowScope content 子项（`UI/basic/NavigationBar.kt:72-80`）。复制示例后须先对照本章签名表 | `UI/theme/Colors.kt:451-458`；`UI/basic/Text.kt:93-96`；`ICON/extended/Back.kt:4-15`；`UI/basic/NavigationBar.kt:72-80`；`DOC/components/scaffold.md:109-121` |

**最终原则**：所有迁移代码先按 0.9.0 声明表/源码核对名称、参数、宿主与生命周期；rc06 技能只作审查问题清单与设计提示，不可作为本项目的编译依据。本文未列出的 rc06 新增强调色/动效/Glass/Nav API 一律不带入 0.9.0，除非回到 `.work_tmp/miuix090` 找到对应公开声明。
