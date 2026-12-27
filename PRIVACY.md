# BLYY 隐私政策

- **生效日期**：2026-12-27
- **适用对象**：碧蓝语音（BLYY）Android 应用及本仓库
- **维护者**：oneroomlife（[GitHub](https://github.com/oneroomlife)）
- **版权人**：BLYY Contributors
- **联系方式**：[GitHub Issues](https://github.com/oneroomlife/blyy/issues) 或 [oneroomlife@users.noreply.github.com](mailto:oneroomlife@users.noreply.github.com)（邮箱取自 [SECURITY.md](SECURITY.md)）

本政策说明当前版本实际如何处理数据。应用没有账号系统，也没有开发者运营的后端服务器；大部分数据保存在用户设备上，但部分功能会直接请求第三方服务，用户主动导出或系统云备份也可能使数据离开设备。以下每类数据均给出对应代码位置。

## 1. 我们不收集什么

- 应用不需要注册、登录或绑定账号，未申请账号、联系人、电话、定位、麦克风、日历等权限（完整权限见 [AndroidManifest.xml](app/src/main/AndroidManifest.xml#L9-L31)）。
- 应用未集成广告平台、统计分析 SDK 或远程崩溃上报 SDK；启动时只安装本地日志与本地崩溃记录（[MyApplication.kt:72–74](app/src/main/java/com/azurlane/blyy/MyApplication.kt#L72-L74)、[AppLog.kt:10–16](app/src/main/java/com/azurlane/blyy/util/diagnostics/AppLog.kt#L10-L16)），依赖清单见 [app/build.gradle.kts:203–319](app/build.gradle.kts#L203-L319)。
- 未发现读取 IMEI、Android ID、OAID、广告 ID、MAC 地址或 SIM 序列号的代码；本地生成的 UUID 只用作会话/消息标识。崩溃记录中的设备型号、厂商、ABI、语言与时区仅写入本机 `files/crashes/`（[CrashReporter.kt:70–88](app/src/main/java/com/azurlane/blyy/util/diagnostics/CrashReporter.kt#L70-L88)）。
- 当前源码中的网络请求均指向第三方公开站点、代码托管源或用户自行填写的 AI 接口，未发现指向开发者自有后端的请求（见第 5 节）。

## 2. 保存在设备上的数据

| 数据 | 具体内容 | 存储位置 | 用途 | 代码依据 |
|---|---|---|---|---|
| 图鉴、收藏与成绩 | 舰娘 / 学生 / 星原名录缓存、誓约或收藏状态、猜舰娘成绩与历史、语音/立绘/档案缓存 | Room 数据库 `blhx_db`（版本 10） | 展示图鉴、后宅、个人成绩榜与离线缓存 | [AppDatabase.kt:23](app/src/main/java/com/azurlane/blyy/data/local/AppDatabase.kt#L23)、[AppModule.kt:29–36](app/src/main/java/com/azurlane/blyy/di/AppModule.kt#L29-L36) |
| 偏好设置 | 播放模式、稍后播放队列、界面主题、Live2D/秘书舰/小组件设置、应用图标设置等 | DataStore `player_settings` | 记住用户选择 | [PlayerSettingsDataStore.kt:53–264](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L53-L264) |
| 游戏身份与助手配置 | 游戏 UID、服务器、昵称（若用户填写） | DataStore `player_settings` | 查询指挥官档案与建造记录 | [PlayerSettingsDataStore.kt:161–169](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L161-L169)、[PlayerSettingsDataStore.kt:864–884](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L864-L884) |
| 啾信配置与对话 | API 地址、模型、人格设定、提示词、会话元数据、会话正文、长期记忆摘要、用户昵称与头像地址 | DataStore `player_settings` | 进行 AI 角色扮演、记忆与配置 | [PlayerSettingsDataStore.kt:171–205](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L171-L205)、[PlayerSettingsDataStore.kt:945–988](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L945-L988)、[PlayerSettingsDataStore.kt:1093–1117](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L1093-L1117) |
| 用户选择的图片 | 自定义舰娘头像、啾信头像与聊天背景（从相册/文件选择） | `files/custom_avatars/`、`files/avatars/`、`files/backgrounds/` | 自定义显示 | [CustomAvatarManager.kt:22–24](app/src/main/java/com/azurlane/blyy/util/CustomAvatarManager.kt#L22-L24)、[JiuxinViewModel.kt:660–682](app/src/main/java/com/azurlane/blyy/viewmodel/JiuxinViewModel.kt#L660-L682)、[JiuxinViewModel.kt:748–766](app/src/main/java/com/azurlane/blyy/viewmodel/JiuxinViewModel.kt#L748-L766) |
| 导入的模型与游戏资源 | Live2D 模型、Spine SD 小人、动态皮肤、立绘、过场图及相关索引 | 应用专属外部目录 `live2d/`、`game_assets/`、`blhx_sd/` 与 `files/game_import_index.json` | 本地浏览、陪伴与资源导出 | [Live2dLibrary.kt:42–54](app/src/main/java/com/azurlane/blyy/util/Live2dLibrary.kt#L42-L54)、[GameAssetLibrary.kt:20–45](app/src/main/java/com/azurlane/blyy/util/gameimport/GameAssetLibrary.kt#L20-L45)、[GameImportIndex.kt:101–109](app/src/main/java/com/azurlane/blyy/util/gameimport/GameImportIndex.kt#L101-L109) |
| 备份与诊断 | 本地备份 JSON、运行日志、崩溃文件 | `files/backups/`、`files/logs/`、`files/crashes/` | 迁移恢复与问题排查 | [BackupManager.kt:112–126](app/src/main/java/com/azurlane/blyy/data/backup/BackupManager.kt#L112-L126)、[AppLog.kt:54–59](app/src/main/java/com/azurlane/blyy/util/diagnostics/AppLog.kt#L54-L59)、[CrashReporter.kt:52–53](app/src/main/java/com/azurlane/blyy/util/diagnostics/CrashReporter.kt#L52-L53) |
| 搜索与目录授权 | 图鉴搜索历史（最多 10 条）、用户授权的 SAF 源目录 URI | SharedPreferences `gallery_search`、`sd_storage_prefs` | 恢复搜索与读取用户选择的 SD 资源目录 | [GalleryTopBar.kt:891–939](app/src/main/java/com/azurlane/blyy/ui/screens/gallery/GalleryTopBar.kt#L891-L939)、[StoragePermissionHelper.kt:32–36](app/src/main/java/com/azurlane/blyy/util/StoragePermissionHelper.kt#L32-L36) |

应用内“备份与恢复”导出的 JSON 包含：誓约/收藏、答题成绩，以及除排除名单外的偏好设置。明确不包含 AI API Key、AI API 配置、AI 会话列表与消息正文、啾信预设、游戏 UID/服务器、应用图标路径、链接/档案缓存及备份状态；但**当前会话 ID 与会话排序、AI 接口地址、默认提示词、长期记忆摘要、人格配置、昵称等仍会包含在偏好设置中**。备份是未加密 JSON（[BackupModels.kt:18–46](app/src/main/java/com/azurlane/blyy/data/backup/BackupModels.kt#L18-L46)、[PlayerSettingsDataStore.kt:236–246](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L236-L246)、[PlayerSettingsDataStore.kt:1255–1274](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L1255-L1274)）。

## 3. 加密与本地安全现状

- AI API Key、AI API 配置、AI 会话列表 `ai_chat_sessions`（含会话级系统提示词与 API Key 副本）、啾信预设、游戏 UID/服务器会使用 Android Keystore 中的 AES-256-GCM 密钥加密后写入 DataStore（[SecretCipher.kt:18–48](app/src/main/java/com/azurlane/blyy/util/security/SecretCipher.kt#L18-L48)、[PlayerSettingsDataStore.kt:905–928](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L905-L928)、[PlayerSettingsDataStore.kt:945–966](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L945-L966)、[PlayerSettingsDataStore.kt:992–1016](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L992-L1016)）。
- **会话正文 `ai_session_msgs_*`、长期记忆 `ai_persona_memories`、人格配置 `ai_persona_configs`、旧版 `ai_chat_history`、默认系统提示词 `ai_system_prompt`、AI 接口地址/模型、当前会话 ID 与会话排序、昵称、聊天背景 URL 和播放会话是明文存储**（[PlayerSettingsDataStore.kt:168–205](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L168-L205)、[PlayerSettingsDataStore.kt:905–931](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L905-L931)、[PlayerSettingsDataStore.kt:973–988](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L973-L988)、[PlayerSettingsDataStore.kt:1020–1035](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L1020-L1035)、[PlayerSettingsDataStore.kt:1064–1086](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L1064-L1086)、[PlayerSettingsDataStore.kt:1091–1118](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L1091-L1118)）。
- 加密是“尽量保护”而非强制保障：Keystore 不可用或加密异常时，`SecretCipher` 会回退为明文写入（[SecretCipher.kt:25–28](app/src/main/java/com/azurlane/blyy/util/security/SecretCipher.kt#L25-L28)、[SecretCipher.kt:68–96](app/src/main/java/com/azurlane/blyy/util/security/SecretCipher.kt#L68-L96)）。
- 本机自动备份默认开启，冷启动触发、24 小时一次，保留最近 5 份（[PlayerSettingsDataStore.kt:1234](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L1234)、[MyApplication.kt:92–95](app/src/main/java/com/azurlane/blyy/MyApplication.kt#L92-L95)、[BackupManager.kt:51–53](app/src/main/java/com/azurlane/blyy/data/backup/BackupManager.kt#L51-L53)）。该备份不加密。
- 运行日志由应用本地写入，凭证脱敏只覆盖 `api_key/token/key=`、`Bearer …`、`sk-…` 三类形态（[AppLog.kt:36–45](app/src/main/java/com/azurlane/blyy/util/diagnostics/AppLog.kt#L36-L45)、[AppLog.kt:131–137](app/src/main/java/com/azurlane/blyy/util/diagnostics/AppLog.kt#L131-L137)）。“导出诊断包”仅在用户主动点击后生成并交给系统分享，包含设备型号/厂商/ABI/语言时区、日志、崩溃文件和按固定规则裁剪的设置快照（[DiagnosticsExporter.kt:36–56](app/src/main/java/com/azurlane/blyy/util/diagnostics/DiagnosticsExporter.kt#L36-L56)）；不会自动上传。
- **诊断包不是完整脱敏的**：`settings.txt` 会列出所有偏好键名；字段名包含 `api_key`、`apikey`、`token`、`secret`、`password`、`passwd`、`uid`、`server`、`auth` 的值显示为 `<redacted>`，`enc1:` 密文只显示长度；其余字符串值在 120 字符以内时原样写入，超过 120 字符只显示长度，非字符串值直接转为文本（[SecretCipher.kt:151–163](app/src/main/java/com/azurlane/blyy/util/security/SecretCipher.kt#L151-L163)、[PlayerSettingsDataStore.kt:1333–1355](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L1333-L1355)）。因此，昵称、人格配置、长期记忆摘要、提示词、接口地址，以及序列化后不超过 120 字符的极短会话正文（例如只含一条很短消息的会话）都可能出现在 `settings.txt`；若 Keystore 不可用导致凭证以短明文落盘，也可能被带入。请只把诊断包分享给可信对象，并在分享前检查内容。

## 4. Android 系统云备份与设备迁移

当前 Manifest 设置 `android:allowBackup="true"`（[AndroidManifest.xml:97–99](app/src/main/AndroidManifest.xml#L97-L99)），旧版备份规则与 Android 12+ 数据提取规则都**只排除 DataStore 的 `player_settings.preferences_pb`**（[backup_rules.xml:9–11](app/src/main/res/xml/backup_rules.xml#L9-L11)、[data_extraction_rules.xml:9–16](app/src/main/res/xml/data_extraction_rules.xml#L9-L16)）。因此以下数据不在应用自身的排除范围内，可能由 Android 系统云备份或设备迁移携带，具体取决于用户设备、系统备份开关、厂商实现与备份配额：

- Room 数据库 `blhx_db`（收藏、成绩、图鉴缓存）；
- SharedPreferences（搜索历史、SAF 目录 URI）；
- `filesDir` 下的自定义头像、啾信头像/背景、应用图标、本地备份、导入索引、日志与崩溃记录；
- 应用专属外部目录中的 Live2D、游戏导入资源与 SD 资源（按系统对 `external` 域的处理规则）。

这些系统备份由设备系统或所选云服务提供方处理，不经过开发者服务器，并受相应平台的隐私政策约束。卸载应用不会自动删除已产生的系统云备份副本；需要在系统的备份管理中删除。上述范围为依据 Manifest/XML 规则与存储位置推导，未在真机验证具体备份内容。

## 5. 何时向第三方发送数据

| 接收方 | 触发场景 | 发送的数据 | 用途与代码依据 |
|---|---|---|---|
| `wiki.biligame.com`、`patchwiki.biligame.com` 及图片 CDN（如 `hdslb.com`） | 加载碧蓝航线图鉴、档案、立绘、语音、表情 | 舰名/页面 URL、资源 URL；接收方还会看到 IP、时间、User-Agent、Referer 等网络信息 | 图鉴与语音展示（[WikiUrls.kt](app/src/main/java/com/azurlane/blyy/util/wiki/WikiUrls.kt)、[RefererResolver.kt](app/src/main/java/com/azurlane/blyy/util/RefererResolver.kt)、[ShipRepository.kt:186–187](app/src/main/java/com/azurlane/blyy/data/repository/ShipRepository.kt#L186-L187)） |
| `www.gamekee.com`（WebView 页面）及 `cdnimg-v2.gamekee.com` 等图片 CDN | 浏览蔚蓝档案学生档案、语音与图集 | 条目页面 URL、页面子资源请求及图片请求；页面 JS 由站点提供 | 学生档案抓取（[ShipRepository.kt:105–106](app/src/main/java/com/azurlane/blyy/data/repository/ShipRepository.kt#L105-L106)、[WebViewHtmlFetcher.kt:150–215](app/src/main/java/com/azurlane/blyy/util/WebViewHtmlFetcher.kt#L150-L215)） |
| `v3.gamekee.com` 及 `cdnimg-v2.gamekee.com` 等图片 CDN | 浏览蓝色星原旅谣图鉴、详情与语音 | 条目 ID / 路径、`Accept-Language`、Referer、UA；图片另从接口给出的 CDN 地址加载 | 星原档案抓取（[GamekeeV3Api.kt:48–121](app/src/main/java/com/azurlane/blyy/data/gamekee/v3/GamekeeV3Api.kt#L48-L121)、[AzurRepository.kt:27–41](app/src/main/java/com/azurlane/blyy/data/repository/AzurRepository.kt#L27-L41)） |
| `le3-api.game.bilibili.com` | 用户主动查询玩家或建造记录 | 游戏 UID（`role_id`）、服务器 ID、`game_id=182`，建造记录另含分页参数 | 碧蓝航线助手查询（[AssistantRepository.kt:34–56](app/src/main/java/com/azurlane/blyy/data/repository/AssistantRepository.kt#L34-L56)、[AssistantRepository.kt:94–101](app/src/main/java/com/azurlane/blyy/data/repository/AssistantRepository.kt#L94-L101)） |
| 用户自行配置的 AI 接口 | 发送啾信消息、总结记忆、拉取模型列表 | 请求体中的模型、系统提示词、长期记忆摘要、最近对话消息与最大输出参数；请求头含 `Authorization: Bearer <API Key>`；拉取模型列表时还发送 `x-api-key` | 用户主动使用 AI 功能（[JiuxinApiRepository.kt:195–213](app/src/main/java/com/azurlane/blyy/data/repository/JiuxinApiRepository.kt#L195-L213)、[JiuxinApiRepository.kt:311–332](app/src/main/java/com/azurlane/blyy/data/repository/JiuxinApiRepository.kt#L311-L332)、[JiuxinViewModel.kt:2997–3043](app/src/main/java/com/azurlane/blyy/viewmodel/JiuxinViewModel.kt#L2997-L3043)） |
| `api.github.com`、`github.com` | 自动检查更新（默认开启，可在设置关闭）或手动检查更新、打开下载页 | 版本名 User-Agent；接收方还会看到 IP 与访问时间 | 版本更新（[AppUpdateChecker.kt:115–117](app/src/main/java/com/azurlane/blyy/util/AppUpdateChecker.kt#L115-L117)、[AppUpdateChecker.kt:365–377](app/src/main/java/com/azurlane/blyy/util/AppUpdateChecker.kt#L365-L377)、[PlayerSettingsDataStore.kt:498](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L498)） |
| `raw.githubusercontent.com`、`cdn.jsdelivr.net`、`gitee.com/dreamweavers-whisper/blyy` | 获取/刷新网盘备用链接配置 | 普通 HTTP 请求头（UA、Accept-Language；Gitee 额外带 Referer、ETag）；不含用户身份 | 读取公开的 `network_drive_links.json`（[RemoteConfigFetcher.kt:71–103](app/src/main/java/com/azurlane/blyy/util/RemoteConfigFetcher.kt#L71-L103)） |
| 用户自行填写的图片 URL | 渲染用户配置的头像、聊天背景等 | 图片 GET 请求；目标主机可见 IP、UA 等 | 用户自定义头像/背景（[PlayerSettingsDataStore.kt:196](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L196)、[MyApplication.kt:106–150](app/src/main/java/com/azurlane/blyy/MyApplication.kt#L106-L150)） |
| 夸克网盘等外部页面 | 仅在用户点击“通过网盘更新”等外链时由系统浏览器打开 | 由用户浏览器按目标站点规则处理，应用内不发请求 | [network_drive_links.json](network_drive_links.json)、[AppRoot.kt:298–315](app/src/main/java/com/azurlane/blyy/ui/AppRoot.kt#L298-L315) |

补充说明：

- 上述请求会由接收方按互联网通信常规看到 IP 地址、请求时间、User-Agent、Referer 等网络层信息；应用未额外附加设备唯一标识。
- 啾信请求体不包含代码注入的设备 ID、游戏 UID 或统计标识，但**用户输入的消息可能自行包含个人信息**，这些内容会原样发给用户选择的 AI 服务商；API Key 也会发送给该服务商。该服务商的数据处理遵循其自身隐私政策，开发者不经手这些请求。
- GameKee 页面通过 WebView 执行站点自身 JavaScript；站点可能加载自身统计、广告或 CDN 脚本，本应用无法控制其数据处理，使用前请阅读对应站点政策（[WebViewHtmlFetcher.kt:150–215](app/src/main/java/com/azurlane/blyy/util/WebViewHtmlFetcher.kt#L150-L215)）。
- 当前没有把图鉴、成绩、语音等本地数据上传到开发者服务器的功能，也没有向第三方出售数据的代码路径。

## 6. 权限及用途

| 权限/能力 | 用途 | 依据 |
|---|---|---|
| `INTERNET` | 访问 Wiki、GameKee、Bilibili、GitHub/Gitee、用户配置的 AI 接口 | [AndroidManifest.xml:9](app/src/main/AndroidManifest.xml#L9) |
| `POST_NOTIFICATIONS` | 播放通知、媒体控制与秘书舰前台服务通知；Android 13+ 在冷启动时请求 | [AndroidManifest.xml:14](app/src/main/AndroidManifest.xml#L14)、[MainActivity.kt:95–97](app/src/main/java/com/azurlane/blyy/MainActivity.kt#L95-L97) |
| `SYSTEM_ALERT_WINDOW` | 秘书舰悬浮窗；由用户手动授权 | [AndroidManifest.xml:13](app/src/main/AndroidManifest.xml#L13)、[OverlayPermissionHelper.kt:23–47](app/src/main/java/com/azurlane/blyy/util/OverlayPermissionHelper.kt#L23-L47) |
| `FOREGROUND_SERVICE` 及媒体播放/特殊用途类型 | 后台播放与秘书舰常驻服务 | [AndroidManifest.xml:10–16](app/src/main/AndroidManifest.xml#L10-L16)、[AndroidManifest.xml:144–175](app/src/main/AndroidManifest.xml#L144-L175) |
| `READ_EXTERNAL_STORAGE`（API ≤ 32）、`WRITE_EXTERNAL_STORAGE`（API ≤ 28） | 兼容旧版公共 Download 中的 SD 资源与旧版保存水印图；新系统改用 SAF / MediaStore | [AndroidManifest.xml:19–31](app/src/main/AndroidManifest.xml#L19-L31)、[WatermarkComposer.kt:570–601](app/src/main/java/com/azurlane/blyy/util/WatermarkComposer.kt#L570-L601) |
| Shizuku 授权 | 用户授权后读取游戏私有目录中的资源包，不上传 | [AndroidManifest.xml:112–119](app/src/main/AndroidManifest.xml#L112-L119)、[ShizukuBridge.kt:22–49](app/src/main/java/com/azurlane/blyy/util/shizuku/ShizukuBridge.kt#L22-L49) |
| 系统相机 / 相册选择器（无 `CAMERA` 权限） | 水印相机拍照与选图；通过 `ACTION_IMAGE_CAPTURE`、Photo Picker 或 SAF 由系统组件完成 | [AndroidManifest.xml:24–27](app/src/main/AndroidManifest.xml#L24-L27)、[WatermarkCameraScreen.kt:72–111](app/src/main/java/com/azurlane/blyy/ui/screens/WatermarkCameraScreen.kt#L72-L111) |

## 7. 数据保留与删除

应用没有账号，因此没有“账号删除”流程。当前版本提供以下删除方式：

- **啾信会话与消息**：在对话页“删除对话”确认后删除该会话及其消息（[JiuxinChatScreen.kt:606–611](app/src/main/java/com/azurlane/blyy/ui/screens/JiuxinChatScreen.kt#L606-L611)、[JiuxinViewModel.kt:1581–1594](app/src/main/java/com/azurlane/blyy/viewmodel/JiuxinViewModel.kt#L1581-L1594)）；会话列表可按舰娘删除全部相关会话（[ConversationListScreen.kt:431–440](app/src/main/java/com/azurlane/blyy/ui/screens/ConversationListScreen.kt#L431-L440)、[JiuxinViewModel.kt:1690–1704](app/src/main/java/com/azurlane/blyy/viewmodel/JiuxinViewModel.kt#L1690-L1704)）；长期记忆需在人格/记忆设置中单独“清空记忆”，删除会话不会自动删除长期记忆（[ConfigSections.kt:852](app/src/main/java/com/azurlane/blyy/ui/screens/config/ConfigSections.kt#L852)、[JiuxinViewModel.kt:345](app/src/main/java/com/azurlane/blyy/viewmodel/JiuxinViewModel.kt#L345)）。
- **自定义头像**：船坞长按 →“恢复默认头像”会删除该头像文件（[CustomAvatarManager.kt:221–228](app/src/main/java/com/azurlane/blyy/util/CustomAvatarManager.kt#L221-L228)）。
- **Live2D / 游戏导入资源**：在对应列表内单删、多选或全部删除（[Live2dLibrary.kt:117–154](app/src/main/java/com/azurlane/blyy/util/Live2dLibrary.kt#L117-L154)、[GameAssetLibrary.kt:176–180](app/src/main/java/com/azurlane/blyy/util/gameimport/GameAssetLibrary.kt#L176-L180)）。
- **答题成绩**：历史记录页提供单条、多选与全部删除（[GuessHistoryScreen.kt:168–186](app/src/main/java/com/azurlane/blyy/ui/screens/GuessHistoryScreen.kt#L168-L186)、[GuessHistoryViewModel.kt:202–225](app/src/main/java/com/azurlane/blyy/viewmodel/GuessHistoryViewModel.kt#L202-L225)）。
- **本机备份**：在备份列表删除，接口会限制只能删除 `files/backups/` 内的文件（[BackupManager.kt:292–298](app/src/main/java/com/azurlane/blyy/data/backup/BackupManager.kt#L292-L298)）；通过 SAF 导出到下载目录、网盘或数据线的副本需用户在对应位置自行删除。
- **诊断日志与崩溃**：设置 → 诊断与反馈 →“清空诊断日志”（[SettingsViewModel.kt:403–412](app/src/main/java/com/azurlane/blyy/viewmodel/SettingsViewModel.kt#L403-L412)）。
- **完整清除**：应用未提供“一键清空所有数据”或“清除缓存”按钮；可在系统设置中对本应用“清除存储空间”，或卸载应用，以移除应用内部存储、数据库、偏好和应用专属外部目录（[AndroidManifest.xml:97–99](app/src/main/AndroidManifest.xml#L97-L99) 之外无其他清理入口；系统行为）。

卸载或清除数据后的已知残留与限制：

- 导出到公共 `Download/BLYY/**` 的语音、台词卡、立绘、过场图与资源 ZIP，以及 `Pictures/水印相机/` 下的水印图片不会被自动删除（[MediaDownloader.kt:32–36](app/src/main/java/com/azurlane/blyy/util/MediaDownloader.kt#L32-L36)、[GameAssetExporter.kt:22–32](app/src/main/java/com/azurlane/blyy/util/gameimport/GameAssetExporter.kt#L22-L32)、[WatermarkComposer.kt:99–103](app/src/main/java/com/azurlane/blyy/util/WatermarkComposer.kt#L99-L103)）。
- 啾信头像与聊天背景的“清除/恢复默认”操作目前只清除 DataStore 引用，未发现删除 `files/avatars/`、`files/backgrounds/` 中旧图片文件的逻辑（[PlayerSettingsDataStore.kt:196–205](app/src/main/java/com/azurlane/blyy/data/local/PlayerSettingsDataStore.kt#L196-L205)、[JiuxinViewModel.kt:660–682](app/src/main/java/com/azurlane/blyy/viewmodel/JiuxinViewModel.kt#L660-L682)）。
- 系统云备份副本、用户通过系统分享发给他人的文件与用户上传到网盘的内容，不随本应用卸载而删除。

## 8. 第三方链接

应用内“打开仓库”“隐私政策”“第三方许可”“官方 Wiki / 网盘”等按钮会在系统浏览器或对应应用中打开第三方页面。第三方页面的数据处理受其各自隐私政策约束，本政策不适用于这些页面。

## 9. 政策变更

本政策随应用版本和仓库代码更新。每次修改会在本文件中更新内容；生效日期变更时会同步更新顶部日期。历史版本可通过仓库提交记录查看。

## 10. 联系我们

如对本政策或数据处理有疑问、需要删除数据或行使其他权利，请通过 [GitHub Issues](https://github.com/oneroomlife/blyy/issues) 或邮箱 [oneroomlife@users.noreply.github.com](mailto:oneroomlife@users.noreply.github.com) 联系维护者。请勿在公开 Issue 中粘贴 API Key、UID、聊天内容或其他敏感信息；安全漏洞请按 [SECURITY.md](SECURITY.md) 报告。
