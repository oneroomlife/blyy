# BLYY 架构与开发说明

本文档面向贡献者，说明碧蓝语音（BLYY）的当前技术栈、目录结构、模块职责与扩展方式。使用说明见 [USAGE.md](USAGE.md)，构建与提交规范见 [CONTRIBUTING.md](../CONTRIBUTING.md)，依赖版本以 [gradle/libs.versions.toml](../gradle/libs.versions.toml) 为准。

> 本文档在 2026-12-27 按当前工作树重写，去除了对已删除类（如 `ShipDatabase`、`PlayerViewModel`、`GuessByImageScreen`）与旧 `MainActivity` 导航结构的描述。

## 技术栈

| 技术 | 版本 | 用途 |
|---|---|---|
| Kotlin | 2.5.0 | 开发语言 |
| Android Gradle Plugin / Gradle | 9.5.3 / 9.9.3（wrapper） | 构建 |
| JDK | 21（Gradle toolchain 与 daemon JVM） | 构建与运行 Gradle |
| Android SDK | minSdk 24 / targetSdk 35 / compileSdk 37.2 | 运行与编译 |
| Jetpack Compose（BOM） | 2026.02.00（UI / Animation 解析为 1.13.0，Material3 1.5.0） | 声明式 UI |
| Hilt | 2.61 | 依赖注入 |
| Room | 2.8.4 | 本地数据库（`blhx_db`，schema v10） |
| DataStore Preferences | 1.2.0 | 偏好、凭证、会话与长期记忆 |
| Glance AppWidget | 1.1.1 | 三个桌面小组件 |
| Media3 ExoPlayer / Session | 1.3.1 | 音频播放与 MediaSession |
| Coil | 2.7.0 | 图片与 GIF 加载 |
| OkHttp | 4.12.0 | HTTP 客户端 |
| Jsoup | 1.18.1 | Wiki HTML 解析 |
| kotlinx.serialization | 1.10.0 | JSON 序列化 |
| Miuix | 0.9.5-rc06 | 第三套主题与组件 |
| Shizuku API / Provider | 13.1.5 | 读取游戏私有目录 |
| Spine libGDX | 3.8.99.1 + 本地重定位的 4.3.5 | SD 小人与动态皮肤运行时 |
| libGDX | 1.14.2 | Spine 渲染后端与 native 库 |
| pixi.js / pixi-live2d-display | 6.5.10 / 0.4.0 | WebView 内 Live2D 渲染 |
| pinyin4j | 2.5.1 | 中文名转拼音（名称匹配） |
| compose-shimmer | 1.3.3 | 骨架屏 |
| desugar_jdk_libs | 2.1.5 | minSdk 24 上的 java.time 脱糖 |

- CameraX 已不再使用：水印相机调用系统相机 `ACTION_IMAGE_CAPTURE` + FileProvider；版本目录中遗留的 CameraX 声明未接入 `app/build.gradle.kts`。
- 完整第三方清单与许可风险见 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)。

### 构建配置

- `app/build.gradle.kts` 的 `appVersionName = "3.3.0"` 是版本号唯一来源，`versionCode` 由 `versionName` 计算；关于页直接读取 `BuildConfig.VERSION_NAME`。
- `compileSdk` 使用 API 37 minorApiLevel 2（Miuix 依赖要求），`targetSdk` 保持 35，`minSdk` 24。
- `jvmToolchain(21)`；`gradle/gradle-daemon-jvm.properties` 指定 daemon JVM 21，Gradle wrapper 会在需要时解析/下载 JDK 21。
- Release 签名从根目录 `keystore.properties`（已 gitignore）或环境变量读取；凭据缺失时 CI 产出未签名 release APK。
- `extractGdxNatives` 任务从 `gdx-platform` 的四个 ABI classifier JAR 中解出 `libgdx.so` 到 `generated/jniLibs`。
- CI 由 [.github/workflows/android.yml](../.github/workflows/android.yml) 定义：JDK 17 启动 Gradle，构建 debug / release APK、运行单元测试与 lint；JDK 17 与项目工具链 21 的差异由 Gradle 工具链解析处理，本地建议直接使用 JDK 21。

## 项目结构

```text
app/
├── build.gradle.kts                 # 版本、依赖、AIDL、脱糖、libgdx natives 提取
├── libs/spine4-libgdx-4.3.5.jar     # 重定位到 spine4.* 的 Spine 4.3.5 运行时
├── proguard-rules.pro
├── schemas/                         # Room schema 快照
└── src/
    ├── main/
    │   ├── AndroidManifest.xml      # 权限、服务、Provider、3 个小组件 receiver
    │   ├── aidl/                    # Shizuku UserService 接口
    │   ├── assets/
    │   │   ├── blhx_avatar/         # 本地舰娘头像（1124 个 WebP）
    │   │   ├── blhx_birthdays.json  # 生日静态名单
    │   │   ├── blhx_seed_ships.json # 首次启动图鉴种子
    │   │   ├── live2d/              # Live2D WebView 运行资源
    │   │   ├── photo_frame/         # 水印相框（30 个 PNG）
    │   │   └── share/               # 台词语音卡 HTML 模板
    │   ├── java/com/azurlane/blyy/
    │   │   ├── MainActivity.kt      # 启动、权限请求、宿主 Activity
    │   │   ├── MyApplication.kt     # Hilt 入口、本地日志/崩溃、加密迁移、种子、自动备份
    │   │   ├── SecretaryOverlayService.kt
    │   │   ├── data/
    │   │   │   ├── local/           # Room（AppDatabase v10）、DataStore、DAO、会话存储
    │   │   │   ├── model/           # Ship、ShipCache、GuessHistory、啾信、助手等模型
    │   │   │   ├── repository/      # Ship、ShipDetail、Assistant、JiuxinApi、Azur、成绩仓库
    │   │   │   ├── gamekee/         # GameKee v3 API 与 Web 回退
    │   │   │   ├── backup/          # 备份模型、校验与本地/SAF 恢复
    │   │   │   └── seed/            # 首次启动图鉴种子
    │   │   ├── di/                  # Hilt 模块
    │   │   ├── domain/              # 生日、筛选、成绩榜、选秘书舰、排序等纯逻辑
    │   │   ├── service/             # Media3 PlaybackService
    │   │   ├── widget/              # 三个 Glance 小组件与刷新逻辑
    │   │   ├── ui/
    │   │   │   ├── AppRoot.kt       # 单一 NavHost、底栏、抽屉/功能中心、更新弹窗
    │   │   │   ├── components/      # 公共组件（BlyyTopBar、BlyySectionPanel 等）
    │   │   │   ├── miuix/           # Miuix 适配层（BlyyText/Icon/Surface 等）
    │   │   │   ├── screens/         # 各页面与 assistant/chat/config/gallery/guess/live2d/voice 子包
    │   │   │   ├── icons/           # 项目图标（含 Github.kt）
    │   │   │   └── theme/           # Material 颜色、间距、形状、动效与 UiStyle
    │   │   ├── util/
    │   │   │   ├── unity/           # UnityFS、纹理（ASTC 软件解码）、Spine 解析
    │   │   │   ├── gameimport/      # 扫描、提取、立绘拼装、索引与导出
    │   │   │   ├── shizuku/         # Shizuku 桥与 UserService
    │   │   │   ├── wiki/            # Wiki URL 与解析辅助
    │   │   │   ├── diagnostics/     # AppLog、CrashReporter、诊断包导出
    │   │   │   ├── security/        # SecretCipher（Keystore AES-GCM）
    │   │   │   ├── share/           # 台词语音卡合成与分享
    │   │   │   └── ...              # 匹配、更新、权限、下载、水印等
    │   │   └── viewmodel/           # 27 个 ViewModel
    │   └── res/                     # values / values-night、xml 配置、drawable、mipmap、layout
    └── test/                        # JVM 单元测试（78 个含 @Test 的测试类，598 条用例）
docs/                                # 使用、架构、导入、主题等文档
gradle/libs.versions.toml            # 依赖唯一事实来源
tools/                               # ASTC 夹具、Spine4 重定位、星原夹具脚本
```

> 计数为 2026-12-27 的统计；文件增删后请同步更新。`scripts/` 未纳入版本控制。

## 分层与数据流

- **入口**：[MainActivity.kt](../app/src/main/java/com/azurlane/blyy/MainActivity.kt) 负责宿主与权限请求；[MyApplication.kt](../app/src/main/java/com/azurlane/blyy/MyApplication.kt) 负责 Hilt、日志/崩溃安装、旧明文迁移、种子安装和自动备份；[AppRoot.kt](../app/src/main/java/com/azurlane/blyy/ui/AppRoot.kt) 负责页面导航与应用外壳。
- **UI → ViewModel**：Compose 页面收集 `StateFlow`，通过 Intent 回调更新状态（例如 `GalleryScreen` → `GalleryViewModel`、`VoiceScreen` → `VoiceViewModel`）。
- **ViewModel → Repository / DataStore / 平台服务**：如 `ShipRepository` 抓取并缓存 Wiki/GameKee，`AssistantRepository` 请求 B 站接口，`JiuxinApiRepository` 请求用户配置的 AI 接口。
- **数据层**：Room 保存名录、收藏、成绩、`ship_cache`；DataStore `player_settings` 保存偏好与加密凭证；文件保存头像、Live2D、导入资源、备份、日志与崩溃。
- **共享业务逻辑**：三套主题共用 ViewModel、Repository、Room 与 DataStore，仅 UI 壳层不同。

## 数据与存储

### Room（`blhx_db` v10）

`AppDatabase` 包含三个实体：

- `ships`：图鉴名录与收藏 / 誓约状态；
- `guess_history`：答题历史与成绩；
- `ship_cache`：语音、立绘、档案、详情的抓取缓存。

数据库通过 `DatabaseMigrations` 注册 7→8、8→9、9→10，schema 导出到 `app/schemas/`；只允许降级时破坏性重建。实现见 [AppDatabase.kt](../app/src/main/java/com/azurlane/blyy/data/local/AppDatabase.kt)、[AppModule.kt](../app/src/main/java/com/azurlane/blyy/di/AppModule.kt)。

### DataStore（`player_settings`）

`PlayerSettingsDataStore` 保存播放、主题、档案可见性、Live2D、秘书舰、组件、更新、备份状态，以及啾信 API Key、API 配置、会话列表、用户/舰娘人格、长期记忆等。API Key、API 配置、AI 会话列表 `ai_chat_sessions`（含会话级提示词与 Key 副本）、啾信预设、游戏 UID/服务器通过 `SecretCipher` 使用 Keystore AES-256-GCM 加密；会话正文（`ai_session_msgs_*`）、当前会话 ID/排序、默认提示词（`ai_system_prompt`）、人格配置、长期记忆等仍为明文。详见 [PRIVACY.md](../PRIVACY.md)。

### 备份

`BackupManager` 导出誓约/收藏、成绩与除排除名单外的偏好设置为 JSON；排除名单集中在 `PlayerSettingsDataStore.BACKUP_EXCLUDED_PREFIXES`，导出与恢复两侧都会过滤。备份不包含 AI 凭证、会话列表与正文，但仍会包含昵称、接口地址、提示词、人格配置与长期记忆等偏好。本机自动备份默认开启，保留 5 份；备份未加密。实现见 [BackupManager.kt](../app/src/main/java/com/azurlane/blyy/data/backup/BackupManager.kt)。

## 网络与数据源

- **碧蓝航线 Wiki**：`ShipRepository` 与 `util/wiki` 抓取图鉴、语音、立绘、档案与技能表；`NetworkHelper` 做节流与缓存。
- **GameKee**：学生档案 Fetch 走 WebView 渲染后抓取 DOM（`WebViewHtmlFetcher`）；星原档案走 `data/gamekee/v3` 的 JSON 接口与 Web 回退。
- **碧蓝航线助手**：`AssistantRepository` 请求 `https://le3-api.game.bilibili.com/x/api/azurlane/get`，发送 UID / 服务器 / 分页参数。
- **啾信**：`JiuxinApiRepository` 对用户配置的 OpenAI 兼容端点发起请求，支持多端点回退与模型列表解析。
- **更新**：`AppUpdateChecker` 请求 GitHub Releases；`RemoteConfigFetcher` 从 Gitee、GitHub raw、jsDelivr 获取网盘链接配置，并做 ETag/缓存。
- 端点、传输字段与用户数据边界见 [PRIVACY.md](../PRIVACY.md)。

## 界面层

### 导航

- 单一 `NavHost`（AndroidX Navigation Compose）与共享页面业务由 [AppRoot.kt](../app/src/main/java/com/azurlane/blyy/ui/AppRoot.kt) 管理；没有引入第二套导航 owner。
- 旧主题（指挥中心 / 经典）底栏为后宅、船坞，菜单是抽屉；Miuix 底栏为后宅、船坞、菜单，并新增独立的“功能中心”页面（`MiuixMenuScreen`）与“档案切换按钮”设置页。
- 三套主题的统一入口在 `UiStyle`；Miuix 界面通过 `ui/miuix` 的适配层（`BlyyText`、`BlyyIcon`、`BlyySurface`、`BlyyTopBar`、`BlyySectionPanel` 等）复用业务页面。
- 页面骨架参考 [docs/miuix-redesign.md](miuix-redesign.md) 与 [docs/miuix/design-spec.md](miuix/design-spec.md)。

### 设计系统

- 颜色与语义色：`ui/theme/Color.kt`；间距：`Spacing.kt`；形状：`Shape.kt`；动效：`Animation.kt`；排版：`Type.kt`；主题桥接：`Theme.kt`。
- UI 代码应优先使用共享组件（`BlyyTopBar`、`BlyySectionPanel`、`BlyyPrimaryButton`、`BlyySecondaryButton`、`BlyyPanel` 等）与令牌，避免绕过 `Blyy*` 适配层直接写死 Material3 控件或颜色。
- 三套主题的差异应落在主题 / 适配层；不要在业务页面里增加新的主题判断，除非确有必要。
- 全应用只有简体中文界面；没有 `values-<locale>`、`localeConfig` 或应用内语言切换，语音语言（中/日）是独立设置，不是 UI 语言。

## 资源管线

- **UnityFS**：`util/unity` 解析资源包、LZ4 块、纹理（ASTC 软件解码）、网格与动画片段；ASTC 解码是对 Texture2DDecoder 的 Kotlin 重写。
- **游戏资源导入**：`util/gameimport` 负责扫描 / 探测、提取、立绘拼装、索引、缩略图与 ZIP/PNG 导出；入口见 [GAME_ASSET_IMPORT.md](GAME_ASSET_IMPORT.md)。
- **Live2D**：资源包直读与导入由 `util/Live2d*` 与 `Live2dWebViewClient` 完成；WebView 使用虚拟域名 `https://live2d.local` 从 assets / 本地模型目录提供页面，不访问外网。
- **SD 小人**：`SDResourceManager`、`LocalSdResolver`、`SdResourceOrganizer` 统一三类来源（本地、导入、自定义）；Spine 3.8 与 4.x 分别由两套运行时解析。
- **名称匹配**：`ShipNameMatcher` 为头像、SD、Live2D 与游戏资源显示名共用；细节见 [GAME_ASSET_IMPORT.md §5.7](GAME_ASSET_IMPORT.md)。

## 后台与平台能力

- **播放**：`PlaybackService` 为 Media3 `MediaSessionService`，前台通知由 `MainActivity` 启动；播放列表、模式、倍速、睡眠定时在 `VoicePlayerBar` / `VoiceViewModel` 中协调。
- **秘书舰**：`SecretaryOverlayService` 使用 `SYSTEM_ALERT_WINDOW` 前台服务显示悬浮窗；位置与外观保存在 DataStore。
- **桌面小组件**：`widget/` 下三个 Glance receiver。
- **Shizuku**：`util/shizuku` 通过 AIDL UserService 以 shell 身份列出并复制游戏私有资源；授权由用户手动完成。
- **诊断**：`AppLog` / `CrashReporter` 只写本地；`DiagnosticsExporter` 仅在用户主动导出时生成 ZIP。设置快照只按字段名关键词与值长度裁剪，短的明文字符串可能包含用户内容，详见 [PRIVACY.md](../PRIVACY.md) 第 3 节。

## 测试与质量

```bash
# 运行全部 JVM 单元测试
./gradlew :app:testDebugUnitTest

# 运行单个测试类（示例：头像匹配全量回归）
./gradlew :app:testDebugUnitTest --tests "com.azurlane.blyy.util.AvatarMatcherTest"

# Lint（项目带 lint-baseline.xml）
./gradlew :app:lint
```

- 当前测试规模：源码 79 个 Kotlin 测试文件，其中 78 个含 `@Test`，共 **598 条用例**。部分用例依赖被 `.gitignore` 忽略的 `resource/` 真机夹具：夹具缺失时自动跳过，夹具内容也会影响断言（例如 `SdResourceLayoutScannerTest` 要求本地 nuomandi 目录仅有 `skin2/`，若该夹具同时含 `default/` 与 `skin2/` 则失败）。
- 代表性套件：
  - `AvatarMatcherTest`：wiki 图鉴 1006 个舰名全量命中与零碰撞审计；
  - `ShipNameMatcherTest`：匹配策略单点语义；
  - `AstcDecoderFixtureTest`：1952 条块级黄金样本；
  - `PaintingMeshRealDataTest` / `PaintingMeshAlphaRealDataTest`：真实资源端到端还原；
  - `SpineRotationContractTest`、`Spine4RuntimeTest`：Spine 图集语义与双运行时；
  - `GameImportIndexTest`、`Live2dSelectionTest`、`BackupValidatorTest`、`PersonalScoreBoardTest` 等。
- 具体环境、提交规范与 CI 说明见 [CONTRIBUTING.md](../CONTRIBUTING.md)。

## 扩展指南

### 新增页面 / 功能入口

1. 在 `ui/screens/` 创建页面（复杂功能可建子包）并在 `viewmodel/` 添加对应 ViewModel（如需要）。
2. 在 `AppRoot.kt` 的 `NavHost` 注册 `composable(route)`，并把回调传给页面。
3. 在 `AppChrome.kt` 的 `drawerMenuItems()` 添加菜单项：Miuix 的“功能中心”与旧主题抽屉共用这一份列表。
4. 为 Miuix 页面复用 `BlyyTopBar` / `BlyySectionPanel` / `Blyy*` 组件；确需 Miuix 专属组件时放入 `ui/miuix/` 并提供旧主题回退。
5. 补充正文、路由和必要的单元测试；文档同步更新 [USAGE.md](USAGE.md) 与本文件。

### 新增档案数据源

1. 在 `data/model/ArchiveType.kt` 的枚举中添加类型、标题、导航标签、收藏文案与 `sourceSite`。
2. 在 `ShipRepository` / `ShipDetailRepository` 中接入抓取与缓存；若为 GameKee v3 风格，可参考 `data/gamekee/v3`。
3. 更新 `GalleryScreen` / `VoiceScreen` 及对应子页面的档案分派；在 `AppRoot` 中补齐路由与档案切换。
4. 同步修改 `ArchiveType` 的切换器归一化逻辑、测试与隐私政策（新增第三方接收方时）。

### 新增游戏资源类型

- 在 `util/gameimport/GameAssetKind.kt` 增加类型与识别规则；
- 在 `util/unity` 增加解析 / 提取逻辑，并在 `GameAssetLibrary` / `GameImportIndex` 中持久化；
- 查看器、导出与测试同步更新，并在 [GAME_ASSET_IMPORT.md](GAME_ASSET_IMPORT.md) 记录格式结论。

### 修改依赖或引入第三方代码

1. 在 `gradle/libs.versions.toml` 增加版本与库；
2. 在 `app/build.gradle.kts` 声明依赖并确认打入 APK 的范围；
3. 更新 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)，核对许可证、版权声明与再分发条件；
4. 如涉及凭证、网络端点、权限或本地新数据，同步更新 [PRIVACY.md](../PRIVACY.md)，并在 `AndroidManifest.xml` 说明权限用途。

## 已知约束与技术债

- 三套主题并存：旧主题（指挥中心 / 经典）与 Miuix 的页面分支和适配层增加维护成本，新页面必须三套都回归。
- 无 UI 国际化机制，新增文案默认简体中文；需要多语言时应先设计统一的资源方案，而不是继续散落硬编码字符串。
- `PlayerSettingsDataStore` 与 `BackupManager` 的排除名单是隐私边界，新增敏感键时必须同时更新两处并补充测试。
- Spine、Live2D Cubism Core、pinyin4j 的许可风险与素材来源待确认，见 [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)。
- 部分外围文档（长期路线、审计报告）为历史记录，实际行为以当前源码与 [USAGE.md](USAGE.md) 为准。

## 相关文档

- [USAGE.md](USAGE.md) · 使用说明
- [GAME_ASSET_IMPORT.md](GAME_ASSET_IMPORT.md) · 游戏资源导入
- [LIVE2D_BUNDLE_IMPORT.md](LIVE2D_BUNDLE_IMPORT.md) · Live2D 资源包
- [AZUR_WIKI_ADAPTER.md](AZUR_WIKI_ADAPTER.md) · 蓝色星原适配
- [miuix-redesign.md](miuix-redesign.md) · Miuix 主题升级记录
- [PRIVACY.md](../PRIVACY.md) · 隐私政策
- [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md) · 第三方许可
- [CONTRIBUTING.md](../CONTRIBUTING.md) · 贡献指南
