# THIRD_PARTY_NOTICES

本文件汇总碧蓝语音（BLYY）使用的第三方依赖、引入或改写的代码及素材。以上内容仅供许可索引与说明，不构成法律意见；各组件和素材的权利仍归其权利人所有。

- **项目**：碧蓝语音（BLYY）3.3.0
- **项目许可证**：GPL-3.0-or-later，完整文本见 [LICENSE](LICENSE)
- **项目版权**：Copyright (C) 2026 BLYY Contributors（沿用 [LICENSE](LICENSE) 中的声明，未改动 LICENSE 原文）
- **整合日期**：2026-12-27

> 本仓库不是 GitHub fork，当前可见历史的首个提交为“重新开源 BLYY”。仓库中未发现其他上游项目的版权声明；`gitee.com/dreamweavers-whisper/blyy` 仅作为读取 `network_drive_links.json` 的备用源出现在网络代码中，未发现证据表明它是本项目的上游。若更早的历史或外部版本另有版权声明，应在发布前补充。

## 1. 运行时依赖

下表列出直接运行时依赖及其解析后的主要版本（Gradle 9.9.3，`debugRuntimeClasspath`，2026-12-27 解析）。完整依赖图可用 `./gradlew :app:dependencies --configuration debugRuntimeClasspath` 重新生成，本次解析共 259 个模块；绝大多数额外模块属于 AndroidX / Jetpack、Kotlin、JetBrains 与 Miuix，均为 Apache-2.0。

| 名称 | 版本 | 链接 | 许可证 | 用途 |
|---|---|---|---|---|
| AndroidX Core KTX | 1.17.0（解析 1.19.0） | [AndroidX Core](https://developer.android.com/jetpack/androidx/releases/core) | Apache-2.0 | 核心 Kotlin 扩展 |
| Material Components for Android | 1.13.0 | [Material Components](https://github.com/material-components/material-components-android) | Apache-2.0 | Material 组件 |
| Kotlin Coroutines Guava | 1.10.2 | [kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines) | Apache-2.0 | 协程与 Guava 桥接 |
| Jetpack Compose BOM | 2026.02.00（UI / Animation / Foundation 解析为 1.13.0） | [Compose BOM](https://developer.android.com/develop/ui/compose/bom/bom-mapping) | Apache-2.0 | Compose 版本对齐 |
| Compose UI、ui-graphics、ui-tooling-preview | 由 BOM 管理（解析 1.13.0） | [Jetpack Compose](https://developer.android.com/jetpack/compose) | Apache-2.0 | 声明式 UI |
| Compose Animation | 由 BOM 管理（解析 1.13.0） | [Compose Animation](https://developer.android.com/jetpack/androidx/releases/compose-animation) | Apache-2.0 | 动画 |
| Compose Material3 | 由 BOM 管理（解析 1.5.0） | [Compose Material3](https://developer.android.com/jetpack/androidx/releases/compose-material3) | Apache-2.0 | Material 3 组件 |
| Compose Material Icons Extended | 1.7.8 | [Material Icons](https://developer.android.com/jetpack/androidx/releases/compose-material) | Apache-2.0 | 扩展图标 |
| AndroidX Activity Compose | 1.12.4 | [Activity](https://developer.android.com/jetpack/androidx/releases/activity) | Apache-2.0 | 组件 Activity 集成 |
| AndroidX Navigation Compose | 2.9.7 | [Navigation](https://developer.android.com/jetpack/androidx/releases/navigation) | Apache-2.0 | 页面导航 |
| AndroidX Lifecycle ViewModel Compose | 2.10.0（解析 2.11.0） | [Lifecycle](https://developer.android.com/jetpack/androidx/releases/lifecycle) | Apache-2.0 | ViewModel 与生命周期 |
| Hilt Android | 2.61 | [Hilt](https://dagger.dev/hilt/) | Apache-2.0 | 依赖注入 |
| Hilt Navigation Compose | 1.3.0 | [Hilt Navigation Compose](https://developer.android.com/jetpack/androidx/releases/hilt) | Apache-2.0 | Compose 与 Hilt 集成 |
| AndroidX Room Runtime / Room KTX | 2.8.4 | [Room](https://developer.android.com/jetpack/androidx/releases/room) | Apache-2.0 | 本地数据库 |
| AndroidX DataStore Preferences | 1.2.0 | [DataStore](https://developer.android.com/jetpack/androidx/releases/datastore) | Apache-2.0 | 偏好设置存储 |
| Jsoup | 1.18.1 | [jsoup](https://jsoup.org/) | MIT | Wiki HTML 解析 |
| kotlinx.serialization JSON | 1.10.0 | [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) | Apache-2.0 | JSON 序列化 |
| OkHttp | 4.12.0 | [OkHttp](https://square.github.io/okhttp/) | Apache-2.0 | HTTP 客户端（同时被 Coil 使用） |
| Coil Compose / Coil GIF | 2.7.0 | [Coil](https://coil-kt.github.io/coil/) | Apache-2.0 | 图片与 GIF 加载 |
| Spine libGDX | 3.8.99.1 | [Spine Runtimes](https://github.com/EsotericSoftware/spine-runtimes) | **Spine Runtime License v2.5**（非 SPDX，自定义许可） | 解析 3.7 / 3.8 的 SD 小人与动态皮肤 |
| Spine libGDX 4（本地重定位 JAR） | 4.3.5（项目重定位为 `spine4.*`） | [Spine Runtimes 4.3](https://github.com/EsotericSoftware/spine-runtimes/tree/4.3)、[重定位说明](tools/spine4/README.md) | **Spine Runtimes License**（非 SPDX，自定义许可） | 解析 4.x 的 SD 小人与动态皮肤 |
| libGDX (`gdx`、`gdx-backend-android`、`gdx-platform` 四个 ABI natives) | 1.14.2 | [libGDX](https://libgdx.com/) | Apache-2.0 | Spine 渲染与 GL20 后端 |
| AndroidX Media3 ExoPlayer / Session / UI | 1.3.1 | [Media3](https://developer.android.com/media/media3) | Apache-2.0 | 音频播放与会话 |
| compose-shimmer | 1.3.3 | [compose-shimmer](https://github.com/valentinilk/compose-shimmer) | Apache-2.0 | 骨架屏动画 |
| Miuix (`miuix-ui`、`miuix-preference`、`miuix-glass`、`miuix-material`、`miuix-blur`、`miuix-icons-symbol`) | 0.9.5-rc06 | [Miuix](https://github.com/compose-miuix-ui/miuix) | Apache-2.0 | Miuix 主题、组件、玻璃与图标；其余同项目传递模块同为该版本 |
| AndroidX Glance AppWidget | 1.1.1 | [Glance](https://developer.android.com/jetpack/androidx/releases/glance) | Apache-2.0 | 三个桌面小组件 |
| desugar_jdk_libs | 2.1.5 | [desugar_jdk_libs](https://github.com/google/desugar_jdk_libs) | GPL-2.0-only WITH Classpath-exception-2.0 | minSdk 24 上的 java.time 脱糖 |
| AndroidX ExifInterface | 1.4.1 | [ExifInterface](https://developer.android.com/jetpack/androidx/releases/exifinterface) | Apache-2.0 | 图片 EXIF 方向处理 |
| pinyin4j | 2.5.1 | [belerweb/pinyin4j](https://github.com/belerweb/pinyin4j) | **信息冲突**：Maven POM 写 BSD；源码文件头写 GPL-2.0-or-later；内含 Sparta 为 LGPL-2.1-or-later（详见第 4 节） | 中文舰名转拼音，匹配 SD 资源目录 |
| Shizuku API / Provider | 13.1.5 | [Shizuku-API](https://github.com/RikkaApps/Shizuku-API) | MIT | 用户授权后读取游戏私有目录 |

**关键传递依赖（随 APK 分发，摘录）**

| 名称 | 版本 | 链接 | 许可证 | 用途 |
|---|---|---|---|---|
| Kotlin stdlib | 2.5.0 | [Kotlin](https://kotlinlang.org/) | Apache-2.0 | Kotlin 运行时 |
| kotlinx-coroutines-core | 1.10.2 | [kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines) | Apache-2.0 | 协程运行时 |
| Okio | 3.9.1 | [Okio](https://github.com/square/okio) | Apache-2.0 | OkHttp I/O |
| Guava | 32.1.3-android | [Guava](https://github.com/google/guava) | Apache-2.0 | 工具集合（随 Miuix 等） |
| AndroidX AppCompat | 1.7.0 | [AppCompat](https://developer.android.com/jetpack/androidx/releases/appcompat) | Apache-2.0 | 兼容组件（传递） |
| AndroidX WorkManager | 2.7.1 | [WorkManager](https://developer.android.com/jetpack/androidx/releases/work) | Apache-2.0 | 由 Glance 传递引入，应用源码未直接使用 |
| AndroidX Glance AppWidget Proto / External Protobuf | 1.1.1 | [Glance](https://developer.android.com/jetpack/androidx/releases/glance) | Apache-2.0 | 小组件数据 |
| material-color-utilities（Miuix 主题传递） | 6.1.0 | [materialkolor](https://github.com/jordond/materialkolor) | MIT（Android 移植）与 Apache-2.0（上游 Material Color Utilities） | 动态配色 |
| Shizuku AIDL / Shared | 13.1.5 | [Shizuku-API](https://github.com/RikkaApps/Shizuku-API) | MIT | Shizuku 通道 |
| JSpecify | 1.0.0 | [JSpecify](https://jspecify.dev/) | Apache-2.0 | 空安全注解 |
| JetBrains Annotations | 23.0.0 | [annotations](https://github.com/JetBrains/java-annotations) | Apache-2.0 | 编译期注解 |
| javax.inject / jakarta.inject-api | 1 / 2.0.1 | [javax.inject](https://github.com/javax-inject/javax-inject)、[Jakarta Inject](https://github.com/jakartaee/inject) | Apache-2.0 | 依赖注入 API |
| Checker Framework Checker Qual | 3.37.0 | [Checker Framework](https://checkerframework.org/) | MIT | 类型注解 |
| JSR 305 | 3.0.2 | [jsr305](https://github.com/google/jsr305) | Apache-2.0 | 注解（Guava 传递） |
| Poko Annotations | 0.23.2 | [Poko](https://github.com/drewhamilton/Poko) | Apache-2.0 | 注解（Miuix 传递） |

> 其余 AndroidX / Compose / Lifecycle / Room / DataStore / Coil / Media3 / Miuix 等传递模块的许可证与其直接依赖一致。完整模块名称与版本以 Gradle 解析结果为准。

## 2. 构建与测试工具（不随 APK 分发）

| 名称 | 版本 | 链接 | 许可证 | 用途 |
|---|---|---|---|---|
| Android Gradle Plugin | 9.5.3 | [AGP](https://developer.android.com/build/releases/gradle-plugin) | Apache-2.0 | Android 构建 |
| Gradle | 9.9.3 | [Gradle](https://gradle.org/) | Apache-2.0 | 构建系统 |
| Kotlin / Compose Compiler / Kotlin Serialization 插件 | 2.5.0 | [Kotlin](https://kotlinlang.org/) | Apache-2.0 | 编译与代码生成 |
| KSP | 2.3.16 | [KSP](https://github.com/google/ksp) | Apache-2.0 | 符号处理（Hilt / Room） |
| Hilt Gradle Plugin | 2.61 | [Hilt](https://dagger.dev/hilt/) | Apache-2.0 | 依赖注入插件 |
| JUnit | 4.13.2 | [JUnit 4](https://junit.org/junit4/) | EPL-1.0 | 单元测试 |
| Mockito / mockito-kotlin | 5.16.0 / 5.4.0 | [Mockito](https://github.com/mockito/mockito)、[mockito-kotlin](https://github.com/mockito/mockito-kotlin) | MIT | 单元测试替身 |
| Turbine | 1.2.0 | [Turbine](https://github.com/cashapp/turbine) | Apache-2.0 | Flow 测试 |
| kotlinx-coroutines-test | 1.10.2 | [kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines) | Apache-2.0 | 协程测试 |
| AndroidX Test Ext JUnit / Espresso | 1.3.0 / 3.7.0 | [AndroidX Test](https://developer.android.com/training/testing) | Apache-2.0 | Android 测试 |
| Foojay Toolchains Resolver Convention | 1.0.0 | [foojay-resolver-convention](https://github.com/gradle/foojay-resolver-convention) | Apache-2.0 | Gradle 工具链解析插件 |

## 3. 引入或改写的代码与内置脚本

| 名称 / 位置 | 上游与版本 | 链接 | 许可证 | 用途与改动 |
|---|---|---|---|---|
| [AstcDecoder.kt](app/src/main/java/com/azurlane/blyy/util/unity/AstcDecoder.kt)、[AstcTables.kt](app/src/main/java/com/azurlane/blyy/util/unity/AstcTables.kt)、[tools/astc_fixture](tools/astc_fixture/README.md) | Texture2DDecoder（Perfare）的 `astc.cpp` / `TritsTable` / `QuintsTable`；仓库经 PyPI `texture2ddecoder`（K0lb3 包装）取得参考实现，未固定上游提交 | [K0lb3/texture2ddecoder](https://github.com/K0lb3/texture2ddecoder)、[PyPI](https://pypi.org/project/texture2ddecoder/) | MIT（包装仓库版权行 Copyright (c) 2020 K0lb3；原始实现署名与当前上游地址需进一步核实） | ASTC 软件解码与测试夹具生成；Kotlin 重写、表压缩、权重夹紧补丁；进入 APK |
| [TypeTree.kt](app/src/main/java/com/azurlane/blyy/util/unity/TypeTree.kt#L157) | AssetStudio `TypeTreeHelper.ReadStringValue` | [Perfare/AssetStudio](https://github.com/Perfare/AssetStudio) | MIT（Copyright (c) 2016 Radu；2016-2020 Perfare） | Kotlin 移植，用于读取 Unity 类型树；进入 APK |
| [AnimationClipDecoder.kt](app/src/main/java/com/azurlane/blyy/util/unity/AnimationClipDecoder.kt#L155) | 仅注明与 AssetStudio `StreamedClip.ReadData` 行为一致 | [AssetStudio](https://github.com/Perfare/AssetStudio) | 若构成改写则为 MIT；**是否复制/改写待确认** | Mecanim 动画解码；进入 APK |
| `app/src/main/assets/live2d/js/pixi.min.js` | pixi.js 6.5.10 | [pixi.js](https://github.com/pixijs/pixijs) | MIT（Copyright (c) 2013-2017 Mathew Groves, Chad Engler；文件头已保留） | Live2D WebView 渲染基础；进入 APK |
| `app/src/main/assets/live2d/js/cubism4.min.js` | pixi-live2d-display 0.4.0（源码内 `VERSION="0.4.0"`） | [pixi-live2d-display](https://github.com/guansss/pixi-live2d-display) | MIT（Copyright (c) 2020 Guan） | Cubism 4 支持层；进入 APK；本地副本无许可证头 |
| `app/src/main/assets/live2d/js/live2dcubismcore.min.js` | Live2D Cubism Core（文件头未标明具体版本） | [Live2D Cubism](https://www.live2d.com/) | **Live2D Proprietary Software License Agreement**（非开源；“Redistributable Code”） | Cubism 4 核心运行时；进入 APK；文件头保留版权与协议链接 |
| `app/src/main/assets/live2d/viewer.js`、`viewer.html` | 项目定制查看器，未发现第三方版权头 | — | 项目自有代码（GPL-3.0-or-later） | WebView 渲染、手势与宿主通信；若曾参考其他实现，需补充声明 |
| `app/src/main/assets/share/voice_card.html` | 项目自研 BLYY VoiceCard | — | 项目自有代码（GPL-3.0-or-later） | 单文件台词语音卡模板；无外部脚本、字体或库 |
| [ui/icons/Github.kt](app/src/main/java/com/azurlane/blyy/ui/icons/Github.kt) | GitHub 图标矢量；来源未注明 | — | **来源/许可待确认** | 设置与更新入口使用；如取自第三方图标库，需补充对应声明 |

## 4. 许可证风险与待确认项

以下问题来自仓库文件与上游许可证文本的客观核对，**本文件只披露，不构成法律意见，也未通过修改依赖或许可证解决**：

1. **Spine Runtimes（3.8.99.1 与 4.3.5）**：两份运行时均采用 Esoteric Software 的自定义许可，不是 OSI 开源许可证。官方 3.8 与 4.3 文本要求：集成者/用户需按 Spine Editor License 取得相应许可（3.8 要求每个用户取得自己的 Spine Editor 许可或集成者满足其第 2 节；4.3 有类似要求），再分发须附带许可证和版权声明。本地重定位的 `app/libs/spine4-libgdx-4.3.5.jar` 内没有 LICENSE 文件。把这两个运行时随 GPL-3.0-or-later APK 一起分发存在明显许可冲突与合规风险，发布前需由权利人或法务确认。链接：[3.8 LICENSE](https://github.com/EsotericSoftware/spine-runtimes/blob/3.8/LICENSE)、[4.3 LICENSE](https://github.com/EsotericSoftware/spine-runtimes/blob/4.3/LICENSE)、[Spine Runtimes License 说明](https://esotericsoftware.com/spine-runtimes-license)。
2. **Live2D Cubism Core**：`live2dcubismcore.min.js` 是 Live2D Inc. 的专有 Redistributable Code，不属于 MIT/Apache，也不在 GPL 许可范围内。当前 APK 直接内置该文件；发布前需确认符合 [Live2D Proprietary Software License Agreement](https://www.live2d.com/eula/live2d-proprietary-software-license-agreement_en.html) 的再分发条件。
3. **pinyin4j 2.5.1**：Maven POM 声明 BSD，但上游 `PinyinHelper.java` 文件头明确写 GPL-2.0-or-later，JAR 内附带的 `com.hp.hpl.sparta.*` 代码为 LGPL-2.1-or-later。三处许可证信息不一致，不能仅按 BSD 处理；需核实上游实际授权，或评估替换。
4. **AssetStudio / Texture2DDecoder**：`AstcDecoder.kt`、`AstcTables.kt`、`TypeTree.kt` 明确为 MIT 代码的移植或改写，但当前仓库没有单独附带 MIT 全文与完整版权声明；`AnimationClipDecoder.kt` 是否构成 AssetStudio 改写尚未确认。README 曾把 Texture2DDecoder 链接指向 AssetStudio，现已在 README 中移除该错误链接，但本清单的链接仍需在发布前复核。
5. **内置 JavaScript 的版本可核实性**：`pixi.min.js` 文件头明确版本与 MIT；`cubism4.min.js` 仅能从源码内版本常量与 README 推定为 0.4.0，且没有许可证头，本地文件与 npm 0.4.0 的大小相差 1 字节，建议在发布前用上游文件校验并补上 MIT 许可文本。
6. **App 自身许可证措辞**：LICENSE 附录写 GPL 第 3 版或更高版本，而 GitHub 自动识别为 `GPL-3.0`；README、关于页和本文件统一写作 `GPL-3.0-or-later`，LICENSE 原文保持不动。LICENSE 附录中的项目副标题仍为 “Azur Lane Ship Recognition Game”，与本项目当前名称不一致，按“不改 LICENSE”的决定保留。

## 5. 素材与数据

以下素材来自游戏、Wiki、GameKee、项目截图或测试夹具，**未发现在仓库中附有独立许可文件，也未发现逐项授权说明**。其版权归各自权利人，不因本项目采用 GPL-3.0-or-later 而被项目重新授权；发布或再分发前需核实授权。

| 名称 / 位置 | 数量 / 版本 | 来源线索 | 许可证状态 | 用途 |
|---|---|---|---|---|
| `app/src/main/assets/blhx_avatar/` | 1124 个 WebP | README 称本地舰娘头像资产；来源指向碧蓝航线 Wiki 与游戏数据；提交 `4c45596` 起加入并多次增补 | 无独立许可文件；逐文件来源未验证；不在 GPL 范围 | 船坞、语音页与分享卡头像；进入 APK |
| `app/src/main/assets/blhx_birthdays.json` | 1 个 JSON | README 称由碧蓝航线 Wiki 聚合生成 | 无独立许可文件；转载授权未验证 | 生日日历；进入 APK |
| `app/src/main/assets/blhx_seed_ships.json` | 1 个 JSON | 首次离线落库使用的种子名录 | 无独立许可文件；逐条来源未验证 | 首次启动填充图鉴名录；进入 APK |
| `app/src/main/assets/photo_frame/` | 30 个 PNG | 2026-09-19 随水印相机功能加入；项目文档未注明作者/来源 | 来源与许可未验证 | 水印相框；进入 APK |
| 应用图标 `app/src/main/res/mipmap-*/cf.jpg`、`cfr.png` 等 | 多密度图标 | 初始提交已存在；README 使用 `cf.jpg` 作为 Logo | 来源与许可未验证 | 启动器图标与 README Logo |
| `app/src/main/assets/share/` | `voice_card.html` | 项目自研模板 | 项目自有代码（GPL-3.0-or-later） | 台词语音卡；进入 APK |
| `docs/screenshots/` | 30 个文件 | 项目界面截图；含游戏角色/美术 | 无独立素材许可；截图中的游戏美术归原权利人 | README 与文档展示 |
| `docs/miuix/` 中的截图与验收资料 | 随主题升级加入的大量文件 | 项目走查与回归截图；含游戏角色/美术 | 无独立素材许可；画面素材归原权利人 | Miuix 迁移记录与验证证据 |
| `tools/astc_fixture/` 生成的测试夹具（`app/src/test/resources/astc/`） | 2 个文本文件 | 由 Texture2DDecoder 参考实现与权重夹紧补丁生成 | 参考实现 MIT；夹具为测试用途，不进入 APK | ASTC 解码回归测试 |
| `app/src/test/resources/gamekee-v3/` | 5 个 JSON/HTML 文件 | 来自 `v3.gamekee.com/azur` 公开接口的裁剪样本；脚本见 `tools/azur-fixtures` | 源站数据许可未验证；不进入 APK | 星原适配器测试 |
| `app/src/test/resources/gameimport/`、`wiki/`、`ship_names.txt`、`avatar_files_snapshot.txt` | 真实资源/Wiki/名录样本 | 来自游戏资源包、Wiki 页面或项目快照 | 许可未验证；不进入 APK | 导入、解析与匹配回归测试 |

## 6. 许可证文本索引

- GPL-3.0-or-later：见本项目 [LICENSE](LICENSE)；GPL-3.0 官方文本：<https://www.gnu.org/licenses/gpl-3.0.html>。
- Apache-2.0：<https://www.apache.org/licenses/LICENSE-2.0>。
- MIT：<https://opensource.org/license/mit>。
- GPL-2.0 WITH Classpath-exception-2.0：<https://openjdk.org/legal/gplv2+ce.html>。
- EPL-1.0：<https://www.eclipse.org/legal/epl-v10.html>。

对于要求随分发附带完整许可证文本的组件（特别是 Spine 与 Live2D Cubism Core），发布 APK 前应将对应许可证与版权声明随安装包或发行说明一并提供；本文件仅作索引，不能替代完整许可文本。安全漏洞与隐私事项请分别按 [SECURITY.md](SECURITY.md) 与 [PRIVACY.md](PRIVACY.md) 处理。
