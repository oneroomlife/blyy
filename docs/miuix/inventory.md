# blyy 迁移前 UI/UX 现状清单与静态诊断

> 审计日期：2026-12-25  
> 审计对象：`D:\Android\Project\blyy` **迁移前基线源码**（`git HEAD 23ccbab`，开始审计时工作树仅有未跟踪的 `docs/miuix/`；单 Activity、Jetpack Compose、Material 3）。审计进行中其他成员已开始并行改动源码/依赖，故本文行号以基线为准；实现阶段需按最终 diff 重新核对。  
> 目标基线：后续迁往 **Miuix 0.9.0**。本文是迁移前现状清单；建议只描述组件职责与布局策略，不引用 Miuix 0.9.5-rc06 专属 API。  
> 取证方式：仅静态读源码与构建配置，未编译、未运行、未做截图复核。每条均重新对照当前文件行号；旧审计仅作线索，不直接沿用结论。  
> 基线依赖事实：`app/build.gradle.kts:190-204` 仍只声明 Compose BOM `2026.02.00` / Material 3 / Material Icons / Navigation 等；`gradle/libs.versions.toml` 与 `app/build.gradle.kts` 中未发现 Miuix 依赖。因此本文的页面、主题与直接 Material 3 清单都是“未接入 Miuix 的迁移前实现”。

## 0. 读法与结论摘要

- **路线与体量**：`AppRoot.kt` 中静态 `composable()` 共 **40** 条（NavHost 405–1145），不是旧审计的 35 条；新增了 `guess_skill`、`azur_voice`、`azur_gallery`、`ship_detail`、`my_scores`、`backup_restore`。三档案共用页面类型，但入口/路由/字段/取消态并不完全同构。  
- **壳层**：一个 Activity；根为 `ModalNavigationDrawer`（15 个菜单项、4 组）+ `NavHost` + 底部 2 个 Tab；无 `NavDisplay`、无平板/折叠屏宽度档、无导航栏/侧栏自适应切换。  
- **弹层**：窗口级模态调用点 **58** 个：统一封装 46（Confirm 18、Form 15、BottomSheet 13）+ 原生逃逸 12（`ModalBottomSheet` 9、`androidx.compose.ui.window.Dialog` 3，均不含本就不适用弹层的地点）。另有全屏自绘层（语音卡、学生图画廊、资源查看器、悬浮 GL 等）。  
- **反馈**：`Toast.makeText` **87 处 / 22 文件**；实际挂载的显式 Snackbar 只有 `WatermarkEditorScreen` 1 处；`VoiceScreen` 调用了 `showSnackbar` 却**没有把宿主挂进 Scaffold**，播放错误提示实际被吞；`BlyySnackbarHost` 0 调用。  
- **主题**：当前是 **指挥中心（COMMAND_CENTER）/ 经典（CLASSIC）× 日/夜**，外加“Material You 动态取色”这一第三重可切换输入；并非 Miuix 主题。M3 仍深度渗透：壳层、弹层、按钮、输入框、菜单、进度条、Surface/Text/Icon 都有直接使用点，清单见 §5。  
- **最需要先处理的现状问题**：① 大多数页面的 `BlyyTopBar` 不消费状态栏 inset；② `isWatchScreen()` 把 360dp 普通手机判成手表，直接缩小点击区与布局；③ 语音播放错误未挂 SnackbarHost；④ 学生图画廊/星原图集的“重试”绑定成返回；⑤ 多处核心控件的点击区只有 32/40/44dp；⑥ 猜题/配置页没有 IME inset；⑦ 多个不可逆删除直接执行；⑧ 多处加载/错误状态有数据但 UI 不消费。

严重度约定：**P1** 高（主要流程/明显错误/阻断可达性或反馈）；**P2** 中（常规可用性/一致性/无障碍缺陷）；**P3** 细节或迁移债。  
归类约定：**A. Miuix UI 层可改**（页面/组件/主题/insets/文案/交互编排可独立完成）；**B. 业务功能 bug 只记录不修**（需要改 ViewModel/状态/回调语义，不属纯 UI 迁移）；**C. 迁移架构项**（换宿主/组件体系时一并解决）。

---

## 1. 全量页面、路由与信息架构

### 1.1 根壳与导航归属

- 根入口：`MainActivity.kt:91-92` `enableEdgeToEdge()` → `BlyyTheme`（114–156）→ `AppContent`（`AppRoot.kt:164`）。
- 根组合顺序：`SharedTransitionLayout` → 自动更新弹窗 → `ModalNavigationDrawer` → `Box`[NavHost + 全局应用内秘书舰悬浮层 + 底部导航]（`AppRoot.kt:254-1227`）。悬浮层在 NavHost 之后、底栏之前绘制（1177–1225）。  
- 底栏只有 `Home("home","后宅")`、`Gallery("gallery","船坞")`（`AppRoot.kt:120-124,166`）；其余被一长串路由白名单排除（173–204），`showBottomBar` 同时要求底栏可见性变量为真。Gallery 的底栏文案由 `ArchiveType.navLabel` 动态改为「船坞/成员/星原」（`AppRoot.kt:448-451,1215`；数据源 `PlayerSettingsDataStore` 的 `ui_style` 在 395–398、628）。  
- 「后宅」= Room 里 DOCK 收藏（誓约）舰；`Gallery` 是一个页面容器，内部通过 `GalleryViewModel.state.archiveType` 在三套档案间切换（`ArchiveType.DOCK/STUDENT/AZUR`）。档案按钮可在设置中逐项隐藏；全部关闭后整个切换器隐藏（`AppRoot.kt:445-451,488`；`GalleryScreen.kt:118,527-528`；`AppRoot.kt:872-879` 的入口与 `ArchiveSwitcherSettingsDialog.kt`）。  
- 抽屉菜单 15 项 / 4 组（`AppChrome.kt:418-538`）：娱乐 4（今日秘书舰、Live2D 皮肤、游戏资源导入、生日日历）、挑战 5（看图/听音/技能识舰娘、历史记录、我的成绩榜）、工具 3（助手、啾信、水印相机）、系统 3（设置、备份与恢复、关于）。抽屉宽度普通 85%、“手表”95%（`AppChrome.kt:543-544`），关闭按钮 48dp（647–650）。  
- 外部入口：`blyy://voice/{shipName}?avatarUrl={avatarUrl}` 唯一 deepLink（`AppRoot.kt:507-509`；Manifest `blyy` scheme 需运行时验证）；小组件用 `MainActivity.EXTRA_NAV_ROUTE` → `pendingNavRoute` → `AppRoot.kt:221-227`；桌面点语音/日历/每日/换人等由 `WidgetActions.kt` 发起。  
- 无 dialog/bottomSheet 型导航目的地；全部模态在页面内或根层状态中。  
- Manifest：单 Activity exported、`enableOnBackInvokedCallback="true"`（`AndroidManifest.xml:104`）、`windowSoftInputMode="adjustResize"`（121）、无固定 orientation。预测性返回、IME 与真实边缘手势需要实机验证。

### 1.2 40 条路由总表

| # | 路由（`AppRoot.kt` 声明行） | 页面/宿主 | 层级/入口 | 关键参数与变体 |
|---|---|---|---|---|
| 1 | `home`（405） | `HomeScreen` | 一级底栏，起点 | 无参 |
| 2 | `gallery`（435） | `GalleryScreen` | 一级底栏；抽屉不列 | 运行时 `archiveType∈{DOCK,STUDENT,AZUR}`，顶栏切换器可隐藏 |
| 3 | `voice/{shipName}?avatarUrl={avatarUrl}`（496） | `VoiceScreen` | 二级；Home/Gallery/生日/小组件 | DOCK 语音；deepLink（507–509） |
| 4 | `gallery/{shipName}?avatarUrl={avatarUrl}`（533） | `ShipGalleryScreen` | 二级；Home/Gallery | DOCK 皮肤立绘；`avatarUrl` 必填（537） |
| 5 | `avatar_figure/{shipName}`（558） | `AvatarFigurePickerScreen` | 三级；仅 DOCK 画廊菜菜单 | 选立绘作为头像源；无 query |
| 6 | `avatar_crop/{archiveType}/{shipName}?source={source}&label={label}`（578） | `AvatarCropScreen` | 三/四级；Gallery 选图或立绘页 | `archiveType` 可为 DOCK/STUDENT/AZUR；`source` 可为 `file://`、`content://`、`http(s)` |
| 7 | `student_voice/{studentName}?avatarUrl={avatarUrl}&studentLink={studentLink}`（601） | `VoiceScreen` | 二级；学生档案/详情页 | STUDENT 语音；`studentLink` 为空时 VM 回库补齐（614–621） |
| 8 | `student_gallery/{studentName}?avatarUrl={avatarUrl}&studentLink={studentLink}`（636） | `StudentGalleryScreen` | 二级；学生档案 | STUDENT 图集/视频；`studentLink` 为空回库 |
| 9 | `azur_voice/{name}?avatarUrl={avatarUrl}&entryUrl={entryUrl}`（664） | `VoiceScreen` | 二级；星原档案/详情页 | AZUR 语音；`entryUrl` 空时 VM 回库补齐（680–684） |
| 10 | `azur_gallery/{name}?avatarUrl={avatarUrl}&entryUrl={entryUrl}`（699） | `StudentGalleryScreen` | 二级；星原档案/详情页 | AZUR 图集；`subtitle="星原图集"`、导出目录 `AzurGallery`（722–730） |
| 11 | `guess_image`（732） | `GuessByImageScreen` | 二级；抽屉 | 本地题库 + 图片/提示网络；共享 `GuessShipViewModel` |
| 12 | `guess_voice`（740） | `GuessByVoiceScreen` | 二级；抽屉 | 音频题面；需要语音 URL 可播；与 PlayerViewModel 共用 |
| 13 | `guess_skill`（749） | `GuessBySkillScreen` | 二级；抽屉 | 技能图标题面（网络）；独立技能判分 |
| 14 | `guess_history`（757） | `GuessHistoryScreen` | 二级；抽屉/三个猜题页/成绩榜 | 本地 Room；可进 `my_scores` |
| 15 | `watermark_camera`（763） | `WatermarkCameraScreen` | 二级；抽屉 | 系统相机/相册，无 CAMERA 权限；携带 `watermarkId` 进编辑器 |
| 16 | `watermark_editor?uri={uri}&wid={wid}`（774） | `WatermarkEditorScreen` | 二级/三级；相机/相册 | `uri`、`wid` 均可缺省；重拍会尝试 pop 回相机 |
| 17 | `ship_detail/{shipName}?archiveType={archiveType}`（802） | `ShipDetailScreen` | 二/三级；Voice 顶栏头像旁入口；Gallery 长按菜单 | `archiveType` 默认 DOCK，实际三档案均可；AZUR 隐藏装备、改「资料/故事」 |
| 18 | `my_scores`（861） | `PersonalScoreScreen` | 二级；抽屉/历史页 | 纯本地个人成绩榜；无全服/无网络 |
| 19 | `about`（867） | `AboutScreen` | 二级；抽屉 | 应用信息、开源、渠道、手动更新/变更日志 |
| 20 | `settings`（872） | `SettingsScreen` | 二级；抽屉/助手缺配置跳转 | 主题、显示、更新、快捷方式、诊断；子页入口 |
| 21 | `backup_restore`（882） | `BackupRestoreScreen` | 二级；抽屉/设置 | SAF 备份/恢复 + 本机滚动备份；需 SAF |
| 22 | `app_icon_settings`（885） | `IconSettingsScreen` | 二级/三级；设置 | 启动器快捷图标；能力依赖 launcher/ROM |
| 23 | `image_cropper/{imageUri}`（895） | `ImageCropperScreen` | 四级；图标设置选图 | URI 已编码；432×432 固定输出；依赖 launcher 快捷方式能力 |
| 24 | `assistant`（908） | `AssistantScreen` | 二级；抽屉 | UID+服务器配置查询；需网络，无需 API Key |
| 25 | `assistant_config`（916） | `AssistantConfigScreen` | 三级；仅设置里的助手配置 | 玩家验证需网络；昵称本地成绩用 |
| 26 | `jiuxin_config`（921） | `JiuxinConfigScreen` | 三级；抽屉啾信→/设置/聊天/会话列表 | 主菜单+内部 `activeSection` 子页；模型/连接测试需 API Key+URL |
| 27 | `jiuxin_ship_config`（926） | `JiuxinShipConfigScreen` | 三级；聊天顶栏设置（私聊） | 单舰娘人格、语音/贴纸、模型下拉、连接测试；写 DataStore |
| 28 | `jiuxin_chat`（931） | `JiuxinChatScreen` | 三级；会话列表/新建 | AI 对话；需 API URL+Key+Model；长噪声与聊天背景 |
| 29 | `jiuxin_conversation_list`（938） | `ConversationListScreen` | 二级；抽屉 | 本地会话排序/编辑；新建需配置；群聊需至少 2 成员 |
| 30 | `secretary_mode`（945） | `SecretaryShipModeScreen` | 二级；抽屉 | 当前秘书、翻牌/后宅/船坞入口、SD 资源下载链接 |
| 31 | `secretary_settings`（964） | `SecretaryShipSettingsScreen` | 三级；秘书舰模式 | 悬浮窗权限+触摸穿透/帧率/大小/语音；SD 整理访问 SAF |
| 32 | `sd_resource_gallery`（1004） | `SdResourceGalleryScreen` | 四级；秘书舰设置 | 本地 SD 资源发现/选择；删除、重命名自定义资源 |
| 33 | `birthday_calendar`（1013） | `BirthdayCalendarScreen` | 二级；抽屉/小组件 | Room DOCK 生日字段；进入时回填名单 |
| 34 | `live2d`（1022） | `Live2dLibraryScreen` | 二级；抽屉 | 本地模型库；导入目录/ZIP/游戏包；可多选删除 |
| 35 | `gameimport?kind={kind}`（1039） | `GameImportScreen` | 二级；抽屉/Live2D 库 | **Shizuku 必需**；资源包扫描/导入/已导入库；导出/删除/重命名/设为秘书 |
| 36 | `gameimport/view/{kind}/{assetId}?name={name}`（1063） | `GameAssetViewerScreen` | 三级；导入页 | 图片/Spine/静态预览、导出；本地文件+glView 退场编排 |
| 37 | `live2d/view/{modelId}?name={name}`（1100） | `Live2dViewerScreen` | 三级；库/游戏包直达 | WebView+PIXI 模型；动作/表情/伙伴/陀螺仪/导出；本地模型 |
| 38 | `secretary_random`（1114） | `SecretaryShipRandomScreen` | 三级；秘书舰模式 | 本地库存抽卡；确认回 home（popUpTo secretary_mode inclusive，1118） |
| 39 | `secretary_pick_home`（1121） | `SecretaryShipPickFromHomeScreen` | 三级；秘书舰模式 | 传 `homeVm.state.favoriteShips`；确认写秘书回 home（1128–1129） |
| 40 | `secretary_pick_gallery`（1133） | `SecretaryShipPickFromGalleryScreen` | 三级；秘书舰模式 | 传 `GalleryViewModel.filteredShips`；确认写秘书回 home（1140–1141） |

> 层级深度：设置→图标设置→裁剪 3 层；秘书→设置→SD 资源 3 层（若从会话/详情进则更深）。底栏只活跃在 1/2 两级根页，三级页靠顶栏返回；从抽屉所有二级项进入后返回行为依赖 NavController 栈。

---

## 2. 弹窗、底部面板、菜单、反馈与特殊界面全量清单

### 2.1 统一封装与逃逸

- 定义（`ui/components/BlyyDialog.kt`）：`BlyyConfirmDialog`（62，包装 M3 `AlertDialog` 于 75）、`BlyyDialog`（133，包装 `BasicAlertDialog` 于 139，**0 调用**）、`BlyyFormDialog`（177，包装 `AlertDialog` 于 188）、`BlyyBottomSheet`（219，包装 `ModalBottomSheet` 于 239）、`BlyyDragHandle`（256）。  
- 原生 `ModalBottomSheet` **9 个逃逸调用点**：`GameImportScreen.kt:362`、`Live2dLibraryScreen.kt:462,519`、`Live2dViewerScreen.kt:1034,1093`、`Live2dViewerSheets.kt:175,298`、`VoicePlayerBar.kt:290`、`WatermarkCameraScreen.kt:325`。  
- 原生 `androidx.compose.ui.window.Dialog` **3 个**：`GameExportProgressDialog.kt:48`、`ChatSheets.kt:470,619`。  
- 统一封装调用：BlyyConfirmDialog 18 个、BlyyFormDialog 15 个、BlyyBottomSheet 13 个。  

### 2.2 模态/半模态调用点逐页索引

| 所属页/组件 | 弹层（名称；实现方式；行号） |
|---|---|
| App 根 | 自动更新 `UpdateAvailableDialog`（`BlyyFormDialog`，`AppRoot.kt:265` → `AppChrome.kt:885,915`）；渠道选项直呼按钮（1075–1095） |
| 设置 | 档案切换按钮选择 `ArchiveSwitcherSettingsDialog`（Form，`SettingsScreen.kt:313`；定义 `ArchiveSwitcherSettingsDialog.kt:50,58`） |
| 助手 | 属性筛选 `BuildFilterSheet`（BottomSheet，`AssistantScreen.kt:256`；定义 `BuildFilterSheet.kt:66,78`） |
| 备份恢复 | 本机备份删除确认（Confirm，`BackupRestoreScreen.kt:208`）；文件/本机导入预览后的恢复确认（Confirm，200、404）；成功/失败 Toast（105–108） |
| 猜题（图/音/技能） | 结算 `GuessSettlementDialog`（Form，定义 `GuessGameComponents.kt:634,640`；调用图 `GuessImageScreen.kt:132`、音 `GuessVoiceScreen.kt:135`、技能 `GuessSkillScreen.kt:108`）；退出二次确认（Confirm，图145、音148、技能120） |
| 猜题历史 | 详情 `HistoryDetailDialog`（Form，`GuessHistoryScreen.kt:193`；定义427）；无删除确认（见 §7 UX-07） |
| 啾信聊天配置子表单 | `UserConfigDialog`（Form，`ChatPanels.kt:165,177`；由 `JiuxinChatScreen.kt:584` 打开）；历史面板 `HistoryPanel`（BS，ChatPanels:299）；群成员面板 `GroupMemberPanel`（BS，ChatPanels:400） |
| 啾信聊天消息/背景 | 头像 `AvatarPickerSheet`（BS，`ChatSheets.kt:166,184`；实际调用 `ChatPanels.kt:220` 的用户配置弹层、`JiuxinConfigScreen.kt:342`、`JiuxinShipConfigScreen.kt:526`，聊天主页本身不直接调）；背景 `BackgroundPickerSheet`（BS，ChatSheets:305；调用 `JiuxinChatScreen.kt:701`）；消息长按 `MessageActionSheet`（原生 Dialog，ChatSheets:470；调用655）；重发编辑 `MessageEditSheet`（原生 Dialog，ChatSheets:619；调用672）；删除确认 `JiuxinChatScreen.kt:605`；重命名 Form `625`；API 缺失 Confirm `687` |
| 啾信会话列表 | 新建私聊 `JuusNewChatSheet`（BS，`ConversationSheets.kt:104,123`；调用 `ConversationListScreen.kt:359`）；新建群聊 `JuusNewGroupSheet`（BS，ConversationSheets:572；调用387）；删除整位舰娘会话确认（Confirm，413）；API 缺失确认（Confirm，430） |
| 啾信配置主/子页 | 头像选择（`JiuxinConfigScreen.kt:342`）；保存预设 Form 351；删预设 Confirm 431；保存 API 配置 Form 449；删 API 配置 Confirm 529；保存人格 Form 546；删人格 Confirm 619；清空当前配置 Confirm 634；编辑记忆 Form 649；清空长期记忆 Confirm 685；语音舰娘选择 `VoiceShipPickerSheet`（BS，`ConfigDialogs.kt:120,129`；调用700）；模型下拉 `DropdownMenu`（`ConfigSections.kt:540`）；API Key 显隐图标（`ConfigSections.kt` 内） |
| 单舰娘配置 | 头像选择（`JiuxinShipConfigScreen.kt:526`）；语音舰娘选择（538）；模型 `DropdownMenu`（304）；其他开关/滑块直接写 VM |
| 画廊/筛选 | 现代筛选 BS（`GalleryFilterSheets.kt:72,106`；调用 `GalleryScreen.kt:555`）；学生/星原多面筛选 BS（GalleryFilterSheets:291,305；调用540）；长按菜单 `ShipContextMenuSheet`（BS，定义 `ShipContextMenuSheet.kt:78,103`；调用 `GalleryScreen.kt:572`） |
| 语音 | 每行长按 `DropdownMenu`（`VoiceScreen.kt:1156`，7 项含收藏/稍后/下载/复制链接/HTML 卡片等）；语音卡预览全屏层 `VoiceCardPreviewOverlay`（`VoiceScreen.kt:692`；组件 `VoiceCardPreviewOverlay.kt:78`）；播放器稍后列表 BS（`VoicePlayLaterSheet.kt:101,114`；调用 `VoicePlayerBar.kt:247`）；睡眠定时 BS（`VoicePlayerBar.kt:284,290`；调用266）；播放器溢出 `DropdownMenu`（632） |
| 每日秘书/设置 | 清除当前秘书（`SecretaryShipModeScreen.kt:245-246`，无确认）；SD 资源下载卡内联错误/重试（280–360）；选船筛选/搜索面板 `FilterBottomSheet`（BS，`SecretaryShipPickScreen.kt:309,321`；调用201）；设置内直接滑块/开关；SD 整理过程卡；`SdResourceGalleryEntry` 的“清除选择”只清当前选择、不删文件（`SecretaryShipSettingsScreen.kt:615`）；清理已整理资源目录无确认（见 §7 UX-07） |
| SD 资源库 | 预览/操作 `SdResourcePreviewDialog`（Form，`SdResourceGalleryScreen.kt:546,554`；调用257）；删除 Form 279；重命名 Form 320；操作结果 Toast 301/303/348/350 |
| Live2D 库 | 导入方式原始 M3 BS（`Live2dLibraryScreen.kt:462`）；模型详情原始 BS（519，内容 `ModelDetailSheet`、查看、重命名/删除入口）；删除多选 Confirm（542）；单删 Confirm（559）；重命名 Form（576）；导入/删除结果内联 Banner（334–360）；导入/删除结果文字由 state 驱动 |
| Live2D 查看器 | 动作原始 BS（`Live2dViewerScreen.kt:1034`）；表情原始 BS（1093）；伙伴设置原始 BS（`Live2dViewerSheets.kt:166,175`；调用 `Live2dViewerScreen.kt:1127`）；陀螺仪设置原始 BS（ViewerSheets:291,298；调用1159）；加载失败自绘错误态带重试/返回（990–1028）；导出结果 Toast（380） |
| 游戏资源导入 | 导出进度 `GameExportProgressDialog`（原生 Dialog，`GameImportScreen.kt:354` → `GameExportProgressDialog.kt:48`）；资源详情原始 BS（362，内容 `AssetDetailSheet` 1503）；删除 Confirm（392）；重命名 Form（409）；批量/单条确认（`GameImportTabs.kt:888`）；导入/导出/结果/设备提示内联横幅（`GameImportTabs.kt:1360` 注释与 1368 等） |
| 游戏资源查看器 | 无模态；加载胶囊 `LoadingStatusPill`（`GameAssetViewerScreen.kt:267`）；错误态 269–287；Skeleton 选择行 458–484；导出结果 Toast（124–127） |
| 水印相机 | 水印选择原始 M3 BS（`WatermarkCameraScreen.kt:325`） |
| 水印编辑器 | 无模态；错误态 218–233；`SnackbarHost`（192–195）保存/权限反馈；保存权限系统弹窗（139） |
| 学生图画廊 | 无 Modal；全屏 `ImageViewerOverlay`（`StudentGalleryScreen.kt:382`，定义 `StudentGalleryOverlays.kt:103`）；全屏 `VideoPlayerOverlay`（393，定义250）；图片/视频下载结果 Toast（`StudentGalleryScreen.kt:242-250`） |
| 关于 | 无弹层；更新结果内联卡片与变更日志限高滚动（`AboutScreen.kt:350-517`）；3 处 Toast 外链/复制失败反馈 |
| 我的成绩榜 | 无弹层；删除图标直接执行（见 §7 UX-07） |
| 自定义图标/裁剪 | 无弹层；系统相册选择器（`IconSettingsScreen.kt:96-103`）；切换图标/NeedSettings/Error 状态页内卡与 Toast（109–120，149–161） |

### 2.3 菜单与锚定浮层

- `DropdownMenu` 共 6 个直接调用：`ShipCard.kt:317`（仅 Home 这类未传 `onRequestContextMenu` 时走内置菜单）、`ConfigSections.kt:540`、`ConversationListScreen.kt:622`（“+”新建）、`JiuxinShipConfigScreen.kt:304`（模型）、`VoicePlayerBar.kt:632`（清空/稍后/睡眠等溢出口）、`VoiceScreen.kt:1156`（语音行 7 项）。  
- 画廊搜索不是 `DropdownMenu`：`GallerySearchComponents.kt:191-305` 自绘 `SearchDropdownPanel`，在 `GallerySearchComponents.kt` 内部用 `Surface`/遮罩，建议/历史条目 306–400；在 `GalleryScreen.kt` 由 `isDropdownVisible`（279–281）控制显隐。  
- `ShipCard` 的 `onRequestContextMenu` 与旧 `DropdownMenu` 二选一（`ShipCard.kt:56-61,132-140,297-302`）。  
- 快捷操作菜单语义：语音行长按同时也可点击播放（`VoiceScreen.kt:1126-1148`）；画廊卡片长按委托菜单（`GalleryScreen.kt:408-426`）。  

### 2.4 Toast、Snackbar、通知

**Toast：87 次，22 文件。** 统计（不含纯 import/注释；含组件内包装单次调用）：  

| 文件 | 次数 | 触发域 |
|---|---:|---|
| `VoiceScreen.kt` | 19 | 下载/保存/复制链接/台词卡生成与分享成败/收藏/稍后播放等 |
| `JiuxinConfigScreen.kt` | 18 | 预设/API/人格应用与增删、校验、记忆保存/清空 |
| `GalleryScreen.kt` | 6 | 相册读取失败、收藏/解约、自定义头像失败/无数据、恢复默认 |
| `chat/ChatSheets.kt` | 6 | 背景设置/加载失败/重置/全局默认 |
| `MainActivity.kt` | 5 | 悬浮窗权限/启动失败/开启/关闭 |
| `ConversationListScreen.kt` | 4 | 应用预设、群聊创建成败、删除会话 |
| `SdResourceGalleryScreen.kt` | 4 | 删除/重命名成败 |
| `AppRoot.kt` | 3 | 打不开浏览器、网盘链接失败 |
| `AboutScreen.kt` | 3 | 复制成功、外链打不开 |
| `ShipGalleryScreen.kt` | 3 | 切换立绘、保存成功/下载失败 |
| `AvatarCropScreen.kt` | 2 | 应用头像成功/失败 |
| `IconSettingsScreen.kt` | 2 | 图标切换结果（Success/Error） |
| `SettingsScreen.kt` | 2 | 诊断导出/清空结果反馈、无分享应用 |
| `StudentGalleryScreen.kt` | 2 | 图片/视频下载成功/失败 |
| 单次调用文件（8 个） | 8 | `HomeScreen.kt:276`（誓约切换）、`BackupRestoreScreen.kt:107`、`SecretaryShipModeScreen.kt:305`、`WatermarkCameraScreen.kt:153`、`WatermarkEditorScreen.kt:118`、`GameAssetViewerScreen.kt:125`、`Live2dViewerScreen.kt:380`、`WidgetActions.kt:70` |

> 合计验算：19+18+6+6+5+4+4+3+3+3+2+2+2+2+8 = **87**，正好 22 个文件（按 `Toast.makeText` 源码行逐行统计，排除 import 与注释行）。

**Snackbar**：  
- `VoiceScreen.kt:171` 建 `SnackbarHostState`，`209-214` 监听 `playbackError` 并 `showSnackbar`，但 `Scaffold`（476–502）**未传入 `snackbarHost`**；全文件无 `SnackbarHost` composable 调用，故错误反馈实际不可见。  
- `WatermarkEditorScreen.kt:104` 建 state，`192-195` 挂默认 M3 `SnackbarHost` 在根 Box 底部居中，未预留底部面板高度/inset；`105-143` 消费保存/权限结果。  
- 统一封装 `BlyySnackbarHost`（`BlyyListItem.kt:208-234`，M3 `SnackbarHost` + 主题描边）**0 调用**。  

**通知/前台服务**：  
- 媒体播放：`service/PlaybackService.kt:77-95` 建低重要度渠道 + Media3 `DefaultMediaNotificationProvider`（通知栏/媒体控件由系统渲染，不在 Compose 层）。  
- 桌面悬浮：`SecretaryOverlayService.kt:1410-1457` 建 `secretary_overlay_channel`（低重要度），`setContentTitle("秘书舰陪伴中")`、`setContentText(...)`、`setSmallIcon(android.R.drawable.ic_dialog_info)`，常驻通知带“关闭悬浮窗”action（1445–1449），点击通知回 `MainActivity`；Android 14 用 `SPECIAL_USE`。  
- 权限请求：`MainActivity.kt:94-96` 在 Android 13+ `onCreate` 立即请求 `POST_NOTIFICATIONS`，早于任何播放/悬浮行动；属于启动即弹权限的 UX 债（见 §7 UX-24）。  

### 2.5 启动页、桌面小组件、悬浮窗

- **启动**：`AndroidManifest.xml:99,122` 用 `Theme.Blyy`，`res/values/themes.xml:3-8` 只是 `Theme.Material3.DayNight.NoActionBar`，无 `windowSplashScreenBackground/AnimatedIcon`；Android 12+ 使用系统默认启动画面。`MainActivity.kt:91-156` 开启 edge-to-edge；`uiStyleReady` 在 `uiStyle` 首次发射前不渲染 `AppContent`（118–121,153–155），没有自定义启动加载画面；隐藏状态栏在主题外观生效前/后由 `DisposableEffect` 设置（140–150）。  
- **小组件 3 个**（Glance 1.1.1；Manifest receiver 注册）：  
  1. `BirthdayWidget`（`widget/BirthdayWidget.kt:59-92`）：读 Room DOCK 生日 + `LocalAvatarResolver`，头像并行限时加载，DB/异常回退 `BirthdayWidgetData.empty()` 空态（64–75），整卡点击→生日日历（103–105），条目点击→该舰语音页（`WidgetActions.kt:248-256`）。  
  2. `DailyShipWidget`（`DailyShipWidget.kt:45-63`）：优先收藏 DOCK，否则全量 DOCK，按日期种子选一位（51–56）；读失败 `ship=null`，展示“图鉴暂无数据，打开应用同步后使用”（158–171）；整卡点击→语音页（`WidgetActions.kt:226-256`）。  
  3. `SecretaryGreetingWidget`（`SecretaryGreetingWidget.kt:49-91`）：读 `widgetShipName/widgetShipAvatarUrl/secretaryWidgetLine/secretaryWidgetLineAt`；真实台词 3 天内优先，否则按小时时段问候；状态读取失败有占位文案（77–79）；“换人/语音”ActionCallback（`WidgetActions.kt:162-223`），后台更新由 `WidgetSync.updateAll` 触发，跨零点/时区由 `WidgetDateChangeReceiver`（277–289）。  
- **桌面悬浮窗**：`SecretaryOverlayService`（Supervisor/前台服务）使用 `TYPE_APPLICATION_OVERLAY`（Android 8+；旧版回退 `TYPE_PHONE`，577–597）主窗 + 独立辅助气泡窗（1163–1197）；触摸穿透同时用窗口标志 `FLAG_NOT_TOUCHABLE` + 透明 alpha + 视图命中判断（355–388、908–928）；启动/恢复权限在 `MainActivity.kt:163-234`。  
- **应用内悬浮秘书**：`SecretaryChibiOverlay` 在根 Box 覆盖 NavHost（`AppRoot.kt:1177-1201`），Spine GL/静态图/网页图三回退；`touchPassthrough` 设置明确只在系统悬浮窗生效，应用内始终可交互（组件注释 664–667）；触摸区按可见图形收敛，但仍可能盖住页面内容（见 §7 UX-17）。  

---

## 3. 自定义组件全量盘点

### 3.1 `ui/components`（30 个文件）

| 文件 | 主要公开入口/角色 | 现状备注 |
|---|---|---|
| `AppChrome.kt` | `ModernNavigationBar`(182)、`ModernDrawerSheet`(407)、`UpdateAvailableDialog`(885) | 壳层；底栏 72dp/选中呼吸光；抽屉 85%；更新弹窗用统一 Form |
| `BlyyComponents.kt` | `AdaptiveScreenBackground`(95)、`CommandCenterBackground`(115)、`BlyyTopBar`(161)、`ClassicTopBar`(265)、`BlyyPanel`(351)、`BlyyPrimaryButton`(482)、`BlyySecondaryButton`(629)、`BlyyChip`(699)、`BlyyEmptyState`(837)、`BlyyErrorState`(926)、`BlyyLoadingState`(969)、`BlyySettingsRow`(1003)、`BlyySectionPanel`(1111)、`BlyySpeechBubble`(1207)、`adaptiveGlassSurface/Border/CardShape`(782–836) | 所有双主题主视觉；TopBar 没有状态栏 padding（见 §7 UX-01） |
| `BlyyDesignSystem.kt` | `BlyyButton`(84)、`BlyyCard`(103)、`BlyyMetricCard`(152)、`BlyyTabRow`(188)、`BlyySearchBar`(237)、`BlyyScreenScaffold`(327)、`BlyyAnimatedEmptyState`(351)、`BlyySuccessBanner`(391)、`BlyyStateScaffold`(448)、`BlyySegmentedControl`(581) | `BlyyMetricCard`、`BlyySuccessBanner` **0 调用**；StateScaffold 仅 GuessHistory 1 处；ScreenScaffold 仅 4 屏；SegmentedControl 仅 GuessHistory 1 处 |
| `BlyyDialog.kt` | Confirm/Form/BottomSheet/通用 Dialog、DragHandle | 双风格对话框/Sheet 外观统一入口；通用 BlyyDialog 0 调用 |
| `BlyyEntrance.kt` | `BlyyEntrance`(30) | 入场错峰；接 reducedMotion（`rememberReducedMotion`） |
| `BlyyHaptics.kt` | `rememberBlyyHaptics`、`BlyyHaptic` 枚举 | Tick/LongPress/Confirm/Heavy 原生震动反馈 |
| `BlyyListItem.kt` | `BlyyListItem`(72)、`BlyySnackbarHost`(208) | 固定 64dp 双行、单行省略；Snackbar 0 调用 |
| `BlyySkeleton.kt` | `BlyyShimmerBlock`(41)、`SkeletonList`(67)、`SkeletonGrid`(112) | 使用 `compose-shimmer` 库；不读 reducedMotion |
| `BlyyTextField.kt` | `BlyyTextField`(60)、`BlyySearchField`(217)、`StableOutlinedTextField`(260) | SearchField 0 调用；Stable 用于配置/聊天等防回环 |
| `ShipCard.kt` | `ShipCard`(48) + `ShipCardDropdownMenu`、`RarityGlow`、`OathSpecialEffect`、`FavoriteBadge`、`OathStaticBorder` 等私有 | 卡片点击/长按、稀有度光效/誓约粒子/收藏动画；三段式菜单由外部宿主决定 |
| `ShipCardShimmer.kt` | `ShipCardShimmer`(13) | Home/Gallery 首载网格骨架 |
| `RobustAvatar.kt` | `RobustAvatar`(195) | URL 解码失败回退、首字母/占位图；跨页头像 |
| `ZoomableImage.kt` | `ZoomableImage`(42) | 双指/双击缩放与边界；单指未缩放时消费条件为 `isZooming`（见 175–219），不再无条件抢 Pager |
| `SecretaryChibiOverlay.kt` | `SecretaryChibiOverlay`(160)、`SecretaryOverlayAuxiliaryContent`(838)、静态图交互/锚点拖拽私有 | 应用内与系统悬浮共用；Spine GL/静态/网图回退；`InAppChibiPositionAnchor` 持久位置 |
| `VoiceCardPreviewOverlay.kt` | `VoiceCardPreviewOverlay`(78) | 非 Dialog 全屏浮层；试听/保存/分享，BackHandler 自管 |
| `WatermarkPicker.kt` | `WatermarkPickerRow`(62)、内部 `WatermarkAssetImage`/`WatermarkThumbCard` | 横排 60dp 缩略图选择 |
| `GaussianBlurBackdrop.kt` | `GaussianBlurBackdrop`(67) | 背景高斯模糊/Gift；Android 兜底需看实现，非业务对话框 |
| `OverlayGeometry.kt` / `OverlayGestureHandler.kt` | 纯 Kotlin/Android 命中与位置计算、手势分派 | 悬浮窗主/辅窗定位、边界 clamp、点击/拖阈值 |
| `GameAssetPrefetcher.kt` | 非 UI 的预取器 | 资源查看器预载 |
| `SpineSdView.kt` / `Spine4SdView.kt` | 可见入口分别为 112 / 91 | GL Spine 渲染；大量 metrics/framing/policy 辅助文件（`Spine*Metrics/Framing/Sampler/Policy/Composition/AtlasRepair/BlendModeProbe`）非 Compose 控件但共同决定显示 |

> 未单列但被使用：`ui/icons/Github.kt`（自绘矢量图标）。`BlyyMetricCard/BlyySearchField/BlyySuccessBanner/BlyySnackbarHost/BlyyDialog` 在当前源码均无外部调用（以调用点检索验证），迁移前先删或明确保留用途，避免把死组件带进 Miuix 层。

### 3.2 页面级共享组件（不重复造轮子清单）

- 猜题：`screens/guess/GuessChrome.kt`（`GuessTopBar`、`GuessIconAction`、`GuessScoreChip`、`GuessMetaBar`、`GuessMetaTag`、`GuessQuestionFrame`、`GuessFrameBadge`）；`GuessGameComponents.kt`（`GuessErrorBanner`、`GuessDifficultySegment`、`GuessHintsSection`、`GuessHintButton`、`GuessActionButton`、`GuessInputField`、`GuessCorrectCard`、`GuessAnswerCard`、`GuessWrongCard`、`GuessRewardImage`、`GuessSettlementDialog`、`GuessStatItem`）；`GuessSkillComponents.kt`（`GuessSkillQuestionCard`、`SkillIconRow`、`SkillDescriptionBlock`、`SkillIconImage`、`GuessSkillAnswerCard`、`SkillDetailList`、`GuessSkillReveal`、`GuessCheckingBanner`）。  
- 语音/播放器：`voice/VoicePlayerBar.kt`（`GlassPlayerControlBar`、`SleepTimerSheet`、`CollapsedPlayerBar`、`ExpandedPlayerBar`、`PlayerOverflowMenu`、`SpeedChoiceChip`、`PlayModeButton`、`ModernControlButton`、`ModernPlayButton`、`ModernPlayerSlider`）；`VoiceScreen.kt`（`VoiceLanguageSwitch`、`AnimatedBackground`、`ShipHeader`、`SkinHeader`、`VoiceItemRow`、`DraggableFigure`）；`voice/VoicePlayLaterSheet.kt`（`PlayLaterBottomSheet`、队列行）。  
- 画廊：`gallery/AdaptiveGalleryTopBar`、`MergedCcGalleryHeader`、`GallerySearchFieldContent`、`ClassicGallerySearchBar`、`ArchiveSwitcherSlot`、`rememberSearchHistory`；`SearchToggleButton`/`ModernFilterButton`/`SearchDropdownPanel`/`HistoryItem`/`SuggestionItem`；`ModernFilterBottomSheet`/`FacetFilterBottomSheet`/`ShipContextMenuSheet`；`GalleryErrorState`/`RefreshWarningChip`；`ShipGalleryScreen` 的 `FigureDisplayPanel`/`SpeechBubble`/`ChibiFlipImage`/`TopBar`；`StudentGalleryOverlays` 的 `ImageViewerOverlay`/`VideoPlayerOverlay`；`StudentGalleryScreen` 的 `GalleryTabSwitcher`/`GalleryTabItem`/`ImageGridContent`/`GalleryImageItem`/`VideoTabContent`/`VideoItemCard`。  
- AI/配置：`assistant/*`（`AssistantCard`、`AssistantProfileHeader`、`ProfileAvatar`、`ProfileLabel`、`LevelTag`、`ServerTag`、`AssistantStatsGrid`、`StatCell`、`AssistantSectionBanner`、`StripeDecoration`、`AssistantProgressCard`、`ProgressMetric`、`CategoryTag`、`AssistantReadinessCard`、`ReadinessCell`、`ChallengeChip`）；`BuildFilterSheet` 的 `FilterSheetTitle/SectionLabel/FilterPill`；`screens/config/*`（`PresetCard`、`ApiConfigCard`、`PersonaConfigCard`、`ConfigMainMenu`、`ConfigStatPill`、`ConfigSectionCard`、`ConfigDialogs`/`VoiceShipPickerSheet`）；`screens/chat/ChatTopBar`、`ChatInputBar`、`ChatBubbles`（`TypingIndicator`、`TypingDots`、`MessageBubble`）、`ChatPanels`、`ChatSheets`、`ChatCommon`；`ConversationSheets` 的 `JuusNewChatSheet/NewGroupSheet/EmptyState` 等。  
- 游戏资源/导入：`gameimport/GameImportTabs.kt`（`GameImportStatusBar`、`BundlesTab`、`ShellStateCard`、`DeviceNoticeCard`、`SortOrderRow/SortFieldChip/KindFilterRow`、`BundleEntryCard`、`LibraryTab`、`LibrarySelectionBar`、`SelectionActionButton`、`AssetCard`、`MessageBanner`、`ImportProgressCard`、`KindBadge`、`AssetDetailSheet`）；`GameExportProgressDialog`；`GameAssetViewerScreen` 的 `SpineLoadingPosterOverlay/LoadingStatusPill/SkeletonSelectorRow`。  
- 其他：`live2d` 的 `Live2dModelCard/ImportProgressCard/ImportResultBanner/DeleteResultBanner/ImportOptionCard/ModelDetailSheet`、`CompanionSettingsSheet/GyroSettingsSheet`；`SdResourceGallery` 的 `SdResourceCard/SdResourcePreviewDialog/SdInfoRow/SdLoadingState/SdErrorState/SdEmptyState/SdSearchEmptyState`；`SecretaryShipMode` 的 `ResourceDownloadCard/SettingsEntryCard/SecretarySection/ModeOptionCard/SubOptionCard`；`SecretaryShipSettings` 的 `SdScaleSlider/SdFrameRateSelector/SdSkinSelector/SdResourceGalleryEntry/SdResourceManagement/OrganizeProgressCard/OrganizeResultCard`；`SecretaryShipPickScreen` 的 `SearchAndFilterBar/FilterBottomSheet/FilterChipRow`；`SecretaryShipRandomScreen` 的 `FlipCardAnimation/RevealedShipCard`；`WatermarkCameraScreen` 的 `CameraContent/FloatingControl/ShutterButton/CameraUnavailableGuide/IconButtonCircle`；`WatermarkEditorScreen` 的 `EditorPreviewArea/WatermarkPreview/EditorBottomPanel`；`theme/GameStyles.kt` 的 `GameScoreChip/GameScoreBanner/GameHintBanner/GameResultCard/GameWrongCard/GameButton/GameStatItem/GameGlassCard/GameIconBadge`。

---

## 4. 当前两套主题机制与设计令牌

### 4.1 机制 A：COMMAND_CENTER（默认）

- 入口：设置「指挥中心 UI」开关（`SettingsScreen.kt:109-123`）写 DataStore；`PlayerSettingsDataStore.kt:395-398,628`；`MainActivity.kt:114-137` 收集 → `BlyyTheme(uiStyle=...)`。默认 `COMMAND_CENTER`。  
- `Theme.kt:189-212`：`resolveColorScheme` 选择主题色板 → `CompositionLocalProvider` 注入 `LocalUiStyle` / `LocalIsDark` / `LocalIsWatch` / `LocalSemanticColors` → `MaterialTheme(colorScheme, typography=CommandCenterTypography, shapes=blyyMaterialShapes(uiStyle))`。  
- 色板：`Theme.kt:16-78` 的 `CommandCenterDark/LightScheme` 映射 `AppColors`：Primary `#0096C7/#48CAE4`、背景 `#D4E8F5/#0A1628`、Surface 阶梯与 Error/Warning 语义；`Color.kt:6-137`。  
- 形态：`Shape.kt:79-99` 用 CutCorner 家族（extraSmall 8、small 8、medium 10、large 12、extraLarge 20）；`BlyyPanel` 用 12dp 切角/渐变填充/角标/阴影；HUD 渐变背景 `BlyyComponents.kt:115-155`；首页有 AGSL 流体 + 誓约氛围 + 粒子（`HomeScreen.kt:153-220,457-610`）。  
- 表面特例：JUUS（`ConversationListScreen`/`JiuxinChatScreen`/聊天组件）有独立 `JuusPalette/JuusColors`（`Color.kt:615` 起）整套白/蓝/粉视觉，基本不读 `LocalUiStyle`；属于有意的子品牌语言，但与非 JUUS 弹窗/组件同屏时割裂。  

### 4.2 机制 B：CLASSIC

- `UiStyle.CLASSIC` → `ClassicColors`（`Color.kt:503-547`，Primary `#7C3AED/#A78BFA`、浅/深底色）→ `ClassicLight/DarkScheme`（`Theme.kt:80-141`）→ `ClassicTypography` + `blyyMaterialShapes` 圆角家族（extraSmall 8、small 12、medium 16、large 20、extraLarge 28，`Shape.kt:91-97`）→ `ClassicTopBar`（`BlyyComponents.kt:265-320`）与 `BlyyPanel` 圆角分支。  
- 仍有 CC 专属令牌泄漏：`HomeScreen.kt:731-736` 空态标题固定用 `AppColors.Gradient.MetallicText*`；`HomeScreen.kt:910-980` 空态 CTA 渐变取 `AppColors.PrimaryDeepLight/PrimaryLight`（938–939）；收藏背景固定 `AppColors.Favorite.Pink`（`HomeScreen.kt:206`）。经典主题下这些位置不会变为紫色/经典色。  

### 4.3 叠加机制：动态取色、强制深色、系统栏与字体

- **Material You**：`Theme.kt:152-185` 在 API 31+ 且开关为真时用 `dynamicLight/DarkColorScheme`，只覆写 primary/secondary/tertiary/error 组，保留壁纸派生的 `surface*/onSurface*/onBackground/outline`；`BlyyTheme` 默认 `dynamicColor = SDK>=S`（192），`MainActivity.kt:126-128` 默认开，设置可关（`SettingsScreen.kt:142-153`）。这与大量固定的 `AppColors.Panel`/自定义背景混用（见 §7 UX-14/UX-10）。  
- **深色**：只有“始终深色模式”开关（`MainActivity.kt:123-135`）；关则完全跟系统。没有独立“强制浅色”。`LocalIsDark` 由此传入；`SemanticColors` 仅按 `darkTheme` 取（`Theme.kt:198`，`SemanticColors.kt:42-71`）。  
- **字体**：`Type.kt` 自定义 `AppTypography`（24 个语义样式：Display/Headline/Title/Body/Label/Caption/Empty/Card/Numeric；如 TitleLarge 22/28、BodySmall 12/16、EmptyDescription 14/26 Light，`Type.kt:88-220`），`CommandCenterTypography` 与 `ClassicTypography` 在 `Theme.kt:196` 选择；页面仍有大量直接 `sp` 值（如 `BirthdayCalendarScreen`、`WatermarkEditor`、Live2D 台词气泡）。无自定义字体文件，所有中文由系统字体渲染。  
- **窗口/系统栏**：`enableEdgeToEdge()`；`hideStatusBar` 默认 true 时 `WindowInsetsControllerCompat.hide(statusBars)`（`MainActivity.kt:129-149`）；隐藏后手势上滑可暂时呼出。`BlyyTopBar` 自身不处理状态栏 padding。  
- **小屏判定**：`ScreenAdaptive.kt:17-20` `isWatchScreen() = min(screenWidthDp, screenHeightDp) <= 360`；普通 360×640dp 手机以及 640×360dp 横屏都会为 true。`BlyyTheme` 注入 `LocalIsWatch`（197,203），但多处仍直接调 `isWatchScreen()`（如 `AppChrome.kt:189,280,413,781`）。  

---

## 5. Material 3 直接使用清单（当前源码）

> 说明：以下是“直接 import/调用 `androidx.compose.material3.*`”的文件与符号（含自定义封装内部；`androidx.compose.material.icons.*` 仅是 Material 图标，不在下表）。`Text`/`Icon` 属基础视觉原语，数量多，不逐行列出；其它直接影响布局/交互/主题的组件单列。行号来自本次静态调用扫描，完整逐行清单可用相同的 grep 复核。

### 5.1 根与外壳/组件封装

| 文件 | 直接 M3 使用的组件（关键行） |
|---|---|
| `AppRoot.kt` | `ModalNavigationDrawer`(315) |
| `components/AppChrome.kt` | `ModalDrawerSheet`(543)、`Surface`(194,313,744,787,946,1138)、`IconButton`(647)、`TextButton`(1099)、`CircularProgressIndicator`(1171) + `Text`/`Icon` |
| `components/BlyyComponents.kt` | `Surface`(1231,1264)、`IconButton`(213,218,292,297)、`Switch`(1085)、`CircularProgressIndicator`(980) + Text/Icon |
| `components/BlyyDesignSystem.kt` | `Surface`(118,402,487)、`ScrollableTabRow`(195)、`Tab`(213)、`TextButton`(513)、`BasicTextField` + Text/Icon |
| `components/BlyyDialog.kt` | `AlertDialog`(75,188)、`BasicAlertDialog`(139)、`ModalBottomSheet`(239)、`TextButton` + Text/Icon |
| `components/BlyyListItem.kt` | `SnackbarHost`(212)、`Snackbar`(217) + Text/Icon |
| `components/BlyyTextField.kt` | `BasicTextField` + `IconButton`(171)、Text/Icon |
| `components/SecretaryChibiOverlay.kt` | `Surface`(807,852)、`Text`(814,857) |
| `components/ShipCard.kt` | `DropdownMenu`(317) + `DropdownMenuItem`、`Surface` + Text/Icon（内置菜单） |
| `components/VoiceCardPreviewOverlay.kt` | `Surface`(101)、`Button`(228)、`OutlinedButton`(203)、`IconButton`(184)、`CircularProgressIndicator`(213) + Text/Icon |
| `components/WatermarkPicker.kt` | `Text`(197)、`Icon`(187) |
| `theme/GameStyles.kt` | `Surface`(133,197,231,275,316 等)、`Icon`/`Text`（Game* 游戏样式组件仍自绘 M3 Surface） |
| `theme/Theme.kt` | `MaterialTheme`(206)、`darkColorScheme/lightColorScheme/dynamic*`(16–141,167)、`Shapes`(Shape.kt:6,79–98) |

### 5.2 页面/页面子组件

| 文件 | 直接 M3 使用的组件（关键行） |
|---|---|
| `screens/AboutScreen.kt` | `Surface`(612)、`CircularProgressIndicator`(390) + Text/Icon |
| `screens/ArchiveSwitcherSettingsDialog.kt` | `Switch`(145)、`TextButton`(89,97) + Text/Icon |
| `screens/AssistantConfigScreen.kt` | `FilledTonalButton`(146)、`OutlinedTextField`(319,334)、`CircularProgressIndicator`(153) + Text/Icon |
| `screens/AssistantScreen.kt` | `OutlinedTextField`(811,831) + Text/Icon |
| `screens/AvatarCropScreen.kt` | `CircularProgressIndicator`(168) + Text |
| `screens/AvatarFigurePickerScreen.kt` | `CircularProgressIndicator`(86) + Text |
| `screens/BackupRestoreScreen.kt` | `Card`(229)、`LinearProgressIndicator`(128)、`IconButton`(375)、`TextButton`(374) + Text/Icon |
| `screens/birthday/BirthdayCalendarScreen.kt` | `Surface`(236,248,497,517)、`CircularProgressIndicator`(98)、`IconButton`(306,309)、`TextButton`(305) + Text/Icon |
| `screens/chat/ChatBubbles.kt` | `CircularProgressIndicator`(337) + Text/Icon |
| `screens/chat/ChatInputBar.kt` | `Text`/`Icon`（视觉输入框是自绘 BasicTextField，输入栏布局非 M3 OutlinedTextField） |
| `screens/chat/ChatPanels.kt` | `TextButton`(212,215,441)、`IconButton`(308,311,362,365,409) + Text/Icon |
| `screens/chat/ChatSheets.kt` | `TextButton`(221,522,703)、`IconButton`(188,316) + Text/Icon；原生 `androidx.compose.ui.window.Dialog`(470,619) |
| `screens/chat/ChatTopBar.kt` | `IconButton`(196,228,236,244) + Text/Icon |
| `screens/chat/ChatCommon.kt` | 无直接 M3 调用（颜色/样式公用） |
| `screens/config/ConfigCards.kt` | `IconButton`(185,193,201,302,310,318,424,432,…) + Text/Icon |
| `screens/config/ConfigDialogs.kt` | `IconButton`(150) + Text/Icon |
| `screens/config/ConfigSections.kt` | `DropdownMenu`(540) + `DropdownMenuItem`、`TextButton`(771,837,846)、`Switch`(869,930)、`Slider`(897,934)、`CircularProgressIndicator`(550)、`IconButton`(517,529,532) + Text/Icon |
| `screens/ConversationListScreen.kt` | `DropdownMenu`(622) + `DropdownMenuItem`、`IconButton`(614,673) + Text/Icon（其余自绘 `clickable`） |
| `screens/ConversationSheets.kt` | `IconButton`(144,593) + Text/Icon |
| `screens/gallery/GalleryFilterSheets.kt` | `Surface` + `FilterChip` + Text/Icon |
| `screens/gallery/GallerySearchComponents.kt` | `Surface`(91,135,165,215) + `IconButton`(333) + Text/Icon（自绘 `clickable` 历史/建议行 306–400） |
| `screens/gallery/GalleryTopBar.kt` | `Surface`(267,539,771,992)、`LinearProgressIndicator`(193)、`BasicTextField`(675) + Text/Icon |
| `screens/gallery/ShipContextMenuSheet.kt` | `Surface`(286,327,382) + Text/Icon |
| `screens/GalleryScreen.kt` | `Surface`(672)、`TextButton`(697) + Text/Icon（错误/警告自绘；无 M3 Button） |
| `screens/gameimport/GameAssetViewerScreen.kt` | `Surface`(431)、`FilterChip`(478)、`CircularProgressIndicator`(214,442)、`IconButton`(207,234) + Text/Icon |
| `screens/gameimport/GameExportProgressDialog.kt` | `LinearProgressIndicator`(100)、`Surface`(55,70)、`TextButton`(128) + Text/Icon；`Dialog`(48) |
| `screens/gameimport/GameImportScreen.kt` | `ModalBottomSheet`(362)、`OutlinedTextField`(421)、`TextButton`(430,439)、`IconButton`(267) + Text/Icon |
| `screens/gameimport/GameImportTabs.kt` | `Surface`(423,632,663,1012,1165,1257,1274,1368)、`FilterChip`(548,579,596)、`FilledTonalButton`(1130)、`LinearProgressIndicator`(1463)、`CircularProgressIndicator`(287)、`TextButton`(398,402,461,516,749,951,1048,1407)、`IconButton`(1058,1422) + Text/Icon |
| `screens/guess/GuessChrome.kt` | `Surface`(278,381) + Text/Icon（自绘 40dp `clickable`） |
| `screens/guess/GuessGameComponents.kt` | `Surface`(110,297,438,520,572,673,728,771) + Text/Icon（无 M3 Button；统一走 Blyy 按钮） |
| `screens/guess/GuessSkillComponents.kt` | `Surface`(203,242,374,503,522,568)、`TextButton`(343)、`CircularProgressIndicator`(142,325,578) + Text/Icon |
| `screens/GuessHistoryScreen.kt` | `Card`(215)、`Surface`(382)、`HorizontalDivider`(441,446)、`TextButton`(401,406,411,454)、`IconButton`(104,362) + Text/Icon |
| `screens/GuessImageScreen.kt` | `Surface`(369)、`CircularProgressIndicator`(479) + Text/Icon |
| `screens/GuessVoiceScreen.kt` | `Surface`(468) + Text/Icon |
| `screens/IconSettingsScreen.kt` | `CircularProgressIndicator`(328) + Text/Icon |
| `screens/JiuxinChatScreen.kt` | `TextButton`(639,647) + Text（主界面为自绘 JUUS） |
| `screens/JiuxinConfigScreen.kt` | `TextButton`(8 处) + Text（主界面为自绘配置） |
| `screens/JiuxinShipConfigScreen.kt` | `DropdownMenu`(304) + `DropdownMenuItem`、`Switch`(449,464)、`Slider`(472,508)、`CircularProgressIndicator`(315) + Text/Icon |
| `screens/live2d/Live2dLibraryScreen.kt` | `ModalBottomSheet`(462,519)、`OutlinedTextField`(588)、`LinearProgressIndicator`(815,832)、`CircularProgressIndicator`(368)、`Surface`(648,730,786,846,916,967,986)、`TextButton`(597,606,812)、`IconButton`(8 处) + Text/Icon |
| `screens/live2d/Live2dViewerScreen.kt` | `ModalBottomSheet`(1034,1093)、`AssistChip`(1060,1112)、`CircularProgressIndicator`(607,949,967)、`Surface`(666,848,936,1242)、`TextButton`(1015,1025)、`IconButton`(556,599) + Text/Icon |
| `screens/live2d/Live2dViewerSheets.kt` | `ModalBottomSheet`(175,298)、`AssistChip`(217,347)、`Switch`(271) + Text/Icon |
| `screens/PersonalScoreScreen.kt` | `Card`(180,279,343,480)、`FilledTonalButton`(640,666)、`IconButton`(576) + Text/Icon |
| `screens/SdResourceGalleryScreen.kt` | `OutlinedTextField`(179,324)、`Surface`(443,474,494)、`TextButton`(289,313,334,358,621,641,650,661)、`IconButton`(159,200) + Text/Icon |
| `screens/SecretaryShipModeScreen.kt` | `CircularProgressIndicator`(324)、`IconButton`(364) + Text/Icon（卡内 `clickable` 自绘） |
| `screens/SecretaryShipPickScreen.kt` | `Surface`(226,285)、`FilterChip`(393)、`IconButton`(271) + Text/Icon |
| `screens/SecretaryShipRandomScreen.kt` | `CircularProgressIndicator`(116)、`FilledTonalButton`(145) + Text/Icon |
| `screens/SecretaryShipSettingsScreen.kt` | `Button`(767)、`OutlinedButton`(582)、`Slider`(268,334)、`LinearProgressIndicator`(886,910)、`CircularProgressIndicator`(855)、`TextButton`(450,794) + Text/Icon |
| `screens/ShipDetailScreen.kt` | `Card`(195,389,469)、`LinearProgressIndicator`(131)、`FilledTonalButton`(4 处)、`IconButton`(105,112) + Text/Icon |
| `screens/ShipGalleryScreen.kt` | `Button`(349)、`Surface`(187,301,385,451,473) + `CircularProgressIndicator`(113) + Text/Icon |
| `screens/StudentGalleryOverlays.kt` | `Surface`(188,207,488,522,567) + `CircularProgressIndicator` + Text/Icon（ExoPlayer `PlayerView` 为 Android View） |
| `screens/StudentGalleryScreen.kt` | `Surface`(426,529,791)、`CircularProgressIndicator` + Text/Icon |
| `screens/voice/VoicePlayerBar.kt` | `ModalBottomSheet`(290)、`DropdownMenu`(632)+`DropdownMenuItem`、`FilledIconButton`、`Slider`、`HorizontalDivider`、`Surface`、`TextButton` + Text/Icon |
| `screens/voice/VoicePlayLaterSheet.kt` | `Surface`、`TextButton`、`IconButton`、`FilledTonalButton` + Text/Icon |
| `screens/VoiceScreen.kt` | `Scaffold`(476)、`DropdownMenu`(1156)+`DropdownMenuItem`、`Surface`、`IconButton` + Text/Icon |
| `screens/WatermarkCameraScreen.kt` | `ModalBottomSheet`(325)、`CircularProgressIndicator`(168) + Text/Icon |
| `screens/WatermarkEditorScreen.kt` | `SnackbarHost`(192)、`CircularProgressIndicator`(216)、`IconButton`(157,165) + Text/Icon |

**结论**：当前不是“少量 Material3 组件待替换”，而是 **Material3 是实际渲染底座**；Miuix 迁移需要按“根主题/宿主 → 导航壳层 → 通用反馈/弹层 → 页面控件 → 自绘 Canvas/WebView/GL 例外”分层收口，而不是仅替换几个 Button。`Text`/`Icon`、`Surface` 等语义原语可在 Miuix 体系内逐一映射；`ModalBottomSheet`、`AlertDialog`、`DropdownMenu`、`Scaffold`、`OutlinedTextField`、`Slider`、`Switch` 是最需要优先验证契约差异的直接组件。  

---

## 6. 每页状态与数据来源矩阵（静态）

图例：`网络`=需联网；`Key`=需 API URL/Key/Model；`Shizuku`=需服务+授权；`SAF`=系统文件选择器；`—`=该状态在源码中无独立分支/由相邻态覆盖。  
“禁用”列只记源状态/代码中明确的 enabled 门控；未列=无显式禁用态或由 VM 守卫生效。所有需在线/API Key/Shizuku 的状态均**无法在离线静态环境实测**，需真机/模拟器在对应前置下验证。

| #/路由 | 数据来源 / 前置 | 加载 | 空 | 错误 | 禁用 / 忙碌（可见门控） |
|---|---|---|---|---|---|
| 1 home | Room `ships(DOCK).isFavorite`；刷新走 wiki 网络；跨页返回后 Flow | `isLoading && favorites.isEmpty` → 10 个 `ShipCardShimmer`（`HomeScreen.kt:238-249`）；有数据刷新时 `PullToRefreshBox`（226–232）+顶部横幅（301–309） | `EmptyFavoritesView`（250–260,683–770） | `error!=null && empty` → `HomeErrorState` 重试（252–256,632–657）；有旧数据时 `HomeErrorBanner` 可点重试（661–679） | 无刷新按钮禁用；下拉可重复触发；长按卡片切换收藏无确认 |
| 2 gallery | Room `ships` × `ArchiveType`；DOCK wiki / STUDENT Gamekee 抓取 / AZUR v3 接口；搜索/筛选本地 | 首载空 → 10 shimmer（`GalleryScreen.kt:344-359`）；后台刷新顶栏进度/提示（447–465） | 无数据 + 搜索/筛选 → `BlyyEmptyState` 带“刷新”（372–379）；另 `GalleryErrorState`/`RefreshWarningChip`（362–370,447） | 空 + error → 全屏 `GalleryErrorState`；有数据刷新失败 → `RefreshWarningChip`（`GalleryViewModel.kt:325-388`；`GalleryScreen.kt:447,613-666`） | 档案按钮全隐藏时顶栏不显示切换器；输入防抖 150ms；切档案清搜索；首载无显式禁用筛选 |
| 3/7/9 voice（三档案） | `VoiceViewModel`：DOCK wiki、STUDENT Gamekee（WebView DOM，最多重试 3 次）、AZUR codex；Room 补链接；Media3 播放+下载/生成卡 | `isLoading && voices.isEmpty` → 8 行骨架 + “正在重试(n/3)”/“从缓存加载”（`VoiceScreen.kt:564-593`） | `emptyResult` 且空 → “暂无语音资料”+刷新（531–563）；否则空列表落内容分支 | error + 空 → `BlyyErrorState`，按档案类型重新 Load（504–530）；播放错误写 `playbackError` 但 Snackbar 宿主缺失（§7 UX-03） | 首载无底播放条；收藏/下载/生成卡忙碌有 Toast，卡预览 busy 时按钮禁用；无设置禁用 |
| 4 gallery/{ship} | `ShipGalleryViewModel.loadGallery` → `shipRepository.fetchShipGallery(shipName)`（`ShipGalleryViewModel.kt:33-37`）；立绘经 wiki 图库网络，所选立绘存 DataStore | 居中 `CircularProgressIndicator`（`ShipGalleryScreen.kt:108-114`） | `illustrations.isEmpty()` → `BlyyEmptyState` 仅“返回”（123–132） | `BlyyErrorState` 真重试 `loadGallery`（115–122） | 下载/保存/切皮肤结果只走 Toast，VM/UI 无下载中或分享中的禁用 gate（`ShipGalleryScreen.kt:80-102`） |
| 5 avatar_figure | 复用 `ShipGalleryViewModel` 立绘列表；仅 DOCK | 居中转圈（`AvatarFigurePickerScreen.kt:84-88`） | 空列表 → `BlyyEmptyState`（97–107） | `BlyyErrorState`（89–96） | 点击缩略项直接进裁切；无选择禁用 |
| 6 avatar_crop | 参数 `source`（file/content/http）→ `CropSourceState`：IO 物化/下载/探测 | `CropSourceState.Loading` → 转圈（`AvatarCropScreen.kt:167-168`） | 源为空即 `Failed`（`AvatarCropScreen.kt:114-121`） | `Failed` 显示原因+返回（169–178）；无重试按钮 | `isApplying` 时按钮文字处理中/禁用（`AvatarCropScreen.kt:311-316` 附近；结果 Toast 277–282） |
| 8 student_gallery | `StudentGalleryViewModel`：旧站 SPA WebView 渲染抓 DOM + 图集；Room 补 `studentLink` | `BlyySkeletonGrid`（`StudentGalleryScreen.kt:267-275`） | `gallery == null` 或 `tabs.isEmpty` → `BlyyEmptyState`（291–304）；空分类单独空态（334–346） | `BlyyErrorState` **重试按钮实为 `onBack`**（277–289） | 图片/视频下载只有 Toast，无进度禁用；全屏查看器接管系统返回由 overlay 自管 |
| 10 azur_gallery | `loadAzurGallery` v3 接口，空 tabs 转 error | 同上 | 同上（文案“分类下暂无内容”） | 同上 `onBack` bug（`StudentGalleryViewModel.kt:108-116` 产生 `"该条目暂无图集资源"` 作为 error） | 同上 |
| 11 guess_image | Room DOCK 题库 + `refreshShipsFromWiki`；图片/提示走网络；Room 历史 | 题面无图/无题卡显示题面 loading（`GuessImageScreen.kt:261-269` 传 `isLoadingHint/errorMessage`）；无全局骨架 | 题面未生成→占位卡；无历史另页 | `GuessErrorBanner` + card 内 error（`GuessImageScreen.kt:267,285,449-463`）；同步中文本也会借用同一 errorMessage（`GuessShipViewModel.kt:317-331`） | 答后输入禁用、显示答案隐藏、提交禁用（317–352）；历史/下一题始终可用 |
| 12 guess_voice | 词条语音 URL；`PlayerViewModel` 播放；题库同 | 题面无 voice 时播放卡空态/准备态（`GuessVoiceScreen.kt:230-276`） | 无题库占位卡 | `GuessErrorBanner`（282） | 答后输入禁用（314–322）；无语音时回放按钮 `enabled=hasVoice`（460–461） |
| 13 guess_skill | 技能图标/技能描述网络；题库 Room；判分 VM | `GuessSkillQuestionCard` 的图标 loading/错误/重试（`GuessSkillScreen.kt:224-226`；`GuessSkillComponents.kt:83-170`） | 无当前技能同 loading/错误路径 | 同上 + `GuessErrorBanner`（243） | `isChecking` 时输入/提交/显示答案禁用（176,287–322） |
| 14 guess_history | Room `guess_history` 全量 + 模式筛选；无网络 | `BlyyStateScaffold(isLoading)`（`GuessHistoryScreen.kt:133-140`） | “暂无历史记录”（137–139） | 无网络错误态（本地库合理省略；DB 异常无兜底 UI） | 多选模式切换；删除无确认 |
| 15 watermark_camera | `WatermarkAssets.load` 本地；系统相机/PhotoPicker；无需 CAMERA | `!cameraChecked` → 转圈（`WatermarkCameraScreen.kt:163-168`） | 无可用相机 → `CameraUnavailableGuide` 引导图库/返回（170–173,417–458）；无水印时选无水印 | 启动/拍照失败/空文件→`onCaptureError`→Toast（112–151；VM message）；无相机不是 error | `isCapturing` 时禁用快门/相关控件（`WatermarkCameraScreen.kt:284,393-409`）；系统相机/图库取消静默 |
| 16 watermark_editor | `uri/wid` 参数 → 本地位图 IO、水印 assets | `isLoading` 或 `sourceUri==null&&!sourceError` → 转圈（`WatermarkEditorScreen.kt:214-217`） | 无源且非 error 走 loading；无水印=仅保存原图 | `sourceError` → “图片读取失败或已失效”无重试（218–233）；保存/权限走 Snackbar（127–143） | `isSaving` 时“换图片/保存”禁用；无源或加载中保存禁用（539–550） |
| 17 ship_detail | Room + `ShipDetailRepository`：wiki/Gamekee/Azur，网络；VM 返回缓存/详情 | `isLoading` 顶进度 + “正在读取档案…”（`ShipDetailScreen.kt:130-132,159-160`）；刷新 `isRefreshing` 顶进度 | 各 tab 独立 `EmptyHint`（250 左右,341–342,377–378,449–450,572–574,629–631,669）；stats/skills/equip/profile 分段空 | VM 有 `error` 但 Screen 未消费（`ShipDetailViewModel.kt:36,113` 搜不到 UI 引用）；用户只见空提示 | 刷新 IconButton `enabled=!isRefreshing`（105）；进度中详情按钮仍可点（无 loading 禁用） |
| 18 my_scores | Room 历史成绩 + DataStore 昵称；全本地 | **无**：VM 初始 `loaded=false,totalRuns=0`，UI 忽略 `loaded` → 先显示空态/零统计，再热更新（`PersonalScoreViewModel.kt:63-81`；`PersonalScoreScreen.kt:86-171`） | `isEmpty` → EmptyBlock+开始游戏；筛选清空 → FilteredEmptyBlock+重置，但摘要/趋势/记录条/筛选仍全部先渲染（109–148） | 无错误态（本地 Room） | 删除 IconButton 直接 call；无忙碌/禁用 |
| 19 about | `AboutViewModel`：GitHub API/多源更新检查、下载链接、网盘；DataStore 更新渠道 | `isCheckingUpdate` 按钮内转圈 + 状态卡（`AboutScreen.kt:360-424`） | 更新结果 `UpToDate/UpdateAvailable/Error` 分支（428–516）；无“当前无更新”即 UpToDate | Error 分支文案（497–515）；外链失败 Toast 470/490 | 检查中按钮禁用；下载外链无禁用；更新弹窗网盘刷新有 loading（`AppRoot.kt:260-310`） |
| 20 settings | DataStore 全本地；诊断文件 IO；应用快捷方式能力（`IconSettings`） | 无页面骨架；DataStore 首值直接默认，根 `uiStyleReady` 只管主题；诊断读取异步值默认 0（`SettingsScreen.kt:59-83`） | —（设置项全静态） | 诊断导出/切图标失败 Toast（77–82；`SettingsScreen.kt:288-292`）；无页面级错误卡 | 导出诊断仅回调内 `if (!exportingDiagnostics)` 防连点，视觉无禁用（280–296）；其余开关即时写 |
| 21 backup_restore | SAF 文件 + 应用私有备份目录 + DataStore；`BackupRestoreViewModel` | 初始 `loading=true` **UI 未消费**；`busy` 时顶部 `LinearProgressIndicator`（`BackupRestoreScreen.kt:127-129`） | 本地备份空 → “暂无本机备份”提示（`LocalBackupsSection:319-333`） | 结果 `message` 只 Toast（105–109）；无内联错误/失败重试 UI | `busy` 置进度条并禁用本机列表项（187–191）；SAF 选择/恢复/自动备份控件无按 busy 的全局禁用 |
| 22 app_icon_settings | 设备 launcher 能力（`isSupported`）+ DataStore 当前图标/自定义文件；系统相册选择器 | 无页面骨架；操作中 `isProcessing` 卡片覆盖 loading（`IconSettingsScreen.kt:105,141-146,222+`） | 无自定义图标时预览默认；不支持的 ROM 显示 `UnsupportedHintCard`（149–151） | `IconSwitchState.Error`/`NeedSettings` → Toast 或系统设置引导卡（109–120,153–161） | 处理中 ActionSection 主按钮 `enabled=!isProcessing && isSupported`（469–481）；返回/相册选择器仍可操作（97–103） |
| 23 image_cropper | 参数 URI 的本地图；Coil 缩放；SettingsViewModel 写自定义图标 | **无**图片加载 spinner；`decodeStream` 结果仅探测 bounds，未用于状态（`ImageCropperScreen.kt:80-88`） | URI 失效时预览空白，无错误占位 | **无**加载失败 UI；`AsyncImage` 未给 placeholder/error | `isProcessing` → “处理中...”/禁用应用（169–181）；取消始终可用 |
| 24 assistant | UID+服务器 DataStore → `AssistantRepository` 网络 `le3-api.game.bilibili.com`；查询模式/筛选本地 | `isLoading` → `BlyyLoadingState` + 按钮文案“查询中…”（`AssistantScreen.kt:150-206`） | 未配 UID/服务器 → `ConfigMissingHint`（126–129）并禁用主按钮；已配但未查询 → 结果区空白（无引导空态） | `state.error` → `BlyyErrorState` 可重试（208–229） | `!isLoading && canQuery` 才 enabled（151–180）；数量输入非法回落 10 |
| 25 assistant_config | DataStore UID/服务器/昵称 + 网络验证玩家 | 验证中按钮文案 `验证中…` + 转圈、结果 banner 不显示加载中（`AssistantConfigScreen.kt:145-170,211-234`） | 空 UID/服务器无静态空态；点击验证后 VM 置 Failed(“请先填写 UID 和服务器”)（`SettingsViewModel.kt:165-170`） | 失败 `VerifyResultBanner` 使用 errorContainer 并提示可继续用 UID 查询（`AssistantConfigScreen.kt:223-231`） | 验证按钮仅按 `verifyState !is Loading` 禁用，空输入仍可点击并由 VM 校验（146–149）；无 Switch |
| 26 jiuxin_config | DataStore（API URL/Key/model/persona/presets/记忆/语音贴纸）+ `fetchModels`/测试连接网络，**需 Key** | 模型拉取状态在 `DropdownMenu`（`ConfigSections.kt:540-560`）；连接测试中 `connectionState`（`JiuxinShipConfigScreen.kt:388-395`）；主配置无全局 loading | 预设/API/人格空列表显示空态/添加入口（`ConfigSections.kt` 各空态）；模型 `Empty` 下拉项 | `ModelListState.Error`/连接 `Error` 红样式（`ConfigSections.kt`; `JiuxinShipConfigScreen:411-425`）；保存校验 Toast | 预设/API/人格删除确认后执行；Key 显隐；无 Key 时保存？VM 校验；模型/测试按钮 loading/Testing 禁用部分 |
| 27 jiuxin_ship_config | DataStore 单舰娘配置 + 模型列表/连接测试网络；**需 Key** | 模型加载在 DropdownMenu；测试中按钮文案“测试中...” | 模型空 → “暂无模型”/下拉提示（`JiuxinShipConfigScreen.kt:304-380`） | 连接错误红色 `BlyyPanel`（411–425）；模型获取失败在菜单项（327–335） | 测试 `enabled = connectionState !is Testing`（388–395）；其余即时保存；头像/语音选择由弹层 |
| 28 jiuxin_chat | DataStore 持久消息/人格/背景/记忆 + 网络 AI 流式回复，**需 Key** | `isLoading` 时显示 `TypingIndicator`（`JiuxinChatScreen.kt:447-468`）；**无首屏骨架** | `currentSessionId.isBlank()` → `EmptyChatState`（288–294）；已有空会话只有 LazyColumn 底 spacer，无居中引导 | `chatState.error` → 顶部内联错误条（470–490）；流式/HTTP 错误靠消息级 `ChatMessage` 状态（`ChatBubbles`） | 发送 `enabled = !chatState.isLoading`（497–510）；输入空不可发送由 `ChatInputBar` canSend（184）；配置缺失弹确认去配置，群聊/私聊判定 |
| 29 jiuxin_conversation_list | DataStore `ChatSession`、804 个一舰娘会话聚合、预设列表本地；**新建需 Key** | 无显式 loading（DataStore 首帧空态） | `conversations.isEmpty()` → 自绘图标+文案（`ConversationListScreen.kt:189-215`） | 创建校验失败/群成员不足 Toast（404 等）；API 缺失弹 Confirm（429–439） | 编辑模式：BackHandler 退出（144）；长按拖拽排序 haptic；删除确认（413）；无网络禁用（本地） |
| 30 secretary_mode | `SecretaryShipState`（Room/DataStore 的当前秘书、语音/立绘按需取）+ `SdResourceLinkProvider` 远程三级缓存 | 资源下载卡有转圈/“正在获取下载链接…”（`SecretaryShipModeScreen.kt:280-359`）；选中秘书本身无 loading 骨架 | 未选秘书 → 只显示主操作入口；SD 链接失败卡内文案“下载链接获取失败”+刷新按钮 | 下载链接失败内联；未找到浏览器 Toast（305）；`SecretaryShipState` 没有 error 字段，语音加载失败不进入本页错误态 | 资源卡 `clickable(enabled = sdResourceLink != null && !isRefreshing)`（298）；其他模式卡始终可点；清空秘书无确认 |
| 31 secretary_settings | SecretaryManager/DataStore + 系统悬浮窗权限 + 本地 SD 文件扫描/SAF 整理 | 初始读取无骨架；SD 整理时 `OrganizeProgressCard` 进度（`SecretaryShipSettingsScreen.kt:762-764,832+`） | 未导入 SD → 0 个/入口卡；无皮肤资源 → 对应选项空 | 悬浮窗权限失败在 `MainActivity` Toast；整理失败 `OrganizeResultCard`；清理目录失败直接无提示（796–800） | Trace/滑块即时更新；`isOrganizing` 时只显示进度卡（不显示导入按钮）；清空资源目录按钮始终可点（无确认） |
| 32 sd_resource_gallery | `SDResourceManager.listAll` 本地文件发现；自定义资源文件操作 | `SdLoadingState` 骨架 + “扫描资源中…”（`SdResourceGalleryScreen.kt:219-226,690-707`） | 无资源 → `SdEmptyState`；搜索空 → `SdSearchEmptyState`（227–228,768-851） | `SdErrorState` 原因+重试（222–225,711-765）；删除/重命名 Toast 成败 | `isBusy` 禁用删除/重命名确认（289–311,334-355）；选择资源可用；删除/重命名需自定义源 |
| 33 birthday_calendar | Room DOCK `ships.birthday`；进入时 `seedDockBirthdaysAndSyncWidgets`（`BirthdayCalendarViewModel.kt:110-115`） | `state.loading` → 居中转圈（`BirthdayCalendarScreen.kt:96-100`；VM 初始 `loading=true`，首次 Flow 到后 false） | `totalCount==0` → `EmptyBirthdayHint` 说明静态名单/刷新（103–106,177+） | 无 error 态；seed 用 `runCatching` 吞错（VM 112–114），用户无反馈 | 月份切换/今日/日期格/船条可点；无禁用；列表 outlets |
| 34 live2d | `Live2dViewModel`：本地模型库扫描、目录/ZIP/游戏资源导入；GameBundle/资产库；**无网络** | `state.loading && models.isEmpty()` → 转圈（`Live2dLibraryScreen.kt:366-370`）；importProgress → `ImportProgressCard` 可取消（326–331,781+） | `models.isEmpty` → `BlyyAnimatedEmptyState` “还没有 Live2D 模型”+导入（394–411）；筛选无结果显示对应空态 | `scanError && empty` → 文案错误，无内联重试（372–390，但顶栏刷新可用）；导入/删除结果 Banner（334–360） | 导入中 `ImportOptionCard enabled=false`（485,496,507）；选择模式删除按钮 `enabled=selectedIds.isNotEmpty()`（225–239）；批量操作确认；无逐卡禁用 |
| 35 gameimport | **Shizuku 必需**（`SHIZUKU`/权限/服务/通道）；扫描游戏包目录；已导入库本地；SAF？ | `ShellState` 卡片+授权/连接步骤（`GameImportTabs.kt:342-420`）；`state.scanning` → `GameImportStatusBar`/扫描文本（`GameImportScreen.kt:181-195`；Tabs:278-299）；导入进度卡（1438） | 无包 → 空态说明先连 Shizuku/在游戏内下载资源（Tabs:302-322）；库空 → LibraryTab 空态+去导入 | `state.error` / `DeviceNoticeCard` / 扫描/授权失败原因文案（`GameImportViewModel.kt:384,1037-1154`；Tabs 横幅）；导入/导出结果 banner | 扫描/进度中 busy 禁刷新/导入/选择；`ImportOptionCard` 等由 busy；单个卡 `state` 决定按钮；Shizuku 未连接时需先授权（无法离线验证） |
| 36 gameimport/view | Room/文件传给 `GameAssetViewerViewModel`；GL/图片/静态；导出写 Download | `state.loading` → `LoadingStatusPill("正在读取资源…")`（`GameAssetViewerScreen.kt:262-268`）；Spine 加载海报 overlay（380+） | 资源被删/不存在 → error 文案（269–287；VM `122`） | 无资源同上；导出 Toast 成败（VM 163–204）；退场动画被 BackHandler 接管（164–166） | 导出按钮 `enabled=!state.exporting`（207–211）；无资产时顶栏导出按钮仍在但 onClick 检查 asset；重置视角 |
| 37 live2d/view | 本地模型 id → `Live2dViewModel.findById`；WebView+PIXI（虚拟域）；语音/贴纸/伙伴偏好 DataStore | `ViewerPhase.LOADING` 与 WebView 初始化；顶部信息先显示 state；导出转圈（606–610） | 无模型 → `state.error="模型不存在或已损坏"` 转 ERROR 页 | `ViewerPhase.ERROR` 显示 bridgeError/VM error + “重试”重载 WebView / “返回”（`Live2dViewerScreen.kt:990-1028`）；VM 设置 error (216–222) | `controlsGate = READY && info!=null`（655）；导出 `enabled=!exporting`（604）；RELOAD/RETRY 用 `reloadToken` 重建；伙伴模式可隐藏控制 |
| 38 secretary_random | `SecretaryShipViewModel`（Activity/根 scope）+ 本地秘书记录 + Room 库存 | 翻牌无限旋转至 `onFlipComplete` 回调，1500ms 后触发 SelectRandom；确认前 `isLoadingVoices` → 转圈“正在加载秘书舰…”（`SecretaryShipRandomScreen.kt:103-119,166-220`） | 无“空”分支：`flipRevealedShip==null && !isFlipping` 进入初始“点击下方按钮随机抽取”态（129–158） | 无可视 error 分支；VM `selectRandom()` 返回 null 时仅 `isFlipping=false` 回到初始，无 Toast/空态原因（`SecretaryShipViewModel.kt:202-211`） | 初始按钮始终可用（点击直接 StartFlipAnimation，无 `isFlipping` 前置禁用）；确认后自动导航 |
| 39 secretary_pick_home | `HomeViewModel.state.favoriteShips`（Room）；本地名搜索+阵营/类型/稀有度过滤 | **无 loading**：Home VM 初值空即显示空提示（`AppRoot.kt:1121-1131`；`SecretaryShipPickScreen.kt:60-72,124-175`） | `ships.isEmpty` → “后宅空荡荡的，先与舰娘誓约吧”；有列表但过滤空 → “没有找到匹配的舰娘”（162–175） | 无错误态/刷新 | 无禁用；选中立即写秘书并导航 home；搜索/筛选本地 |
| 40 secretary_pick_gallery | `GalleryViewModel.filteredShips`（**已应用搜索/筛选**、且为独立 nav scope 的 VM 实例）；Room 首次异步 | **无 loading/error 入参**，初值空先显示“船坞暂无舰娘数据”（`AppRoot.kt:1133-1143`；`SecretaryShipPickScreen.kt:74-86,124-175`） | 同上，但空可能只是加载中或继承筛选；无重置前页筛选提示 | 无错误态 | 同上；确认写入秘书并导航 home |

> 状态覆盖小结：真正“加载/空/错误/禁用”完整分层的只有 Home/Gallery/Voice/SD/Live2D 查看器等少数；大量页面是“无错误态的本地数据页”（可合理）或“有状态但 UI 没消费”（PersonalScore、BackupRestore、ShipDetail、ImageCropper、secretary_pick_*、Live2d scan error 无按钮）。具体问题见 §7。

---

## 7. 逐页 UI/UX 诊断（按严重度）

> 每条均给出当前源码位置；“归类”按 §0 约定。建议针对 Miuix 0.9.0 迁移阶段先解决 P1/P2 的 UI 层问题；归类 B 的仅记录，不随视觉迁移顺带改业务。

### 逐页问题索引（先看这里定位）

| 页面/路由组 | 本页命中的问题编号（详见下方） |
|---|---|
| Home（1） | UX-02、05、10、14、17、19、23 |
| Gallery（2） | UX-05、16、17、19、23、26 |
| Voice / student_voice / azur_voice（3/7/9） | UX-03、05、15、16（VoiceCard 浮层不走统一层）、17、22、23、27 |
| ShipGallery gallery/{ship}（4） | UX-01、05、17、22、28 |
| AvatarFigurePicker（5） | UX-01、17、19 |
| AvatarCrop（6） | UX-01、05、17、19、22 |
| StudentGallery / azur_gallery（8/10） | UX-04、05、17、22、26、28 |
| GuessImage / GuessVoice / GuessSkill（11/12/13） | UX-05、06、17、22、23、26 |
| GuessHistory（14） | UX-07、22、23、26（本地库无 error 态可接受） |
| WatermarkCamera（15） | UX-05、16、17、28（系统相机/无权限异常需实测） |
| WatermarkEditor（16） | UX-01、15（Snackbar 位置）、18（源图错误无重试）、22 |
| ShipDetail（17） | UX-18、22、26（各 tab 空态弱）、27 |
| PersonalScore（18） | UX-07、18、21、22 |
| About（19） | UX-01、15、17、22 |
| Settings（20） | UX-01（Scaffold 自身安全，但内嵌 `BlyyListItem`/弹层除外）、07、08、15、17、19、20、22 |
| BackupRestore（21） | UX-08、17、18、20（独立卡片节奏）、22 |
| IconSettings / ImageCropper（22/23） | UX-01、15、18、19、22 |
| Assistant（24） | UX-01、11、17、22、26 |
| AssistantConfig（25） | UX-06、22、26（成功/失败状态已有，视觉可统一） |
| JiuxinConfig（26） | UX-01（子区顶栏/弹层）、06、12、15、16、19、22、27 |
| JiuxinShipConfig（27） | UX-01、06、15、16、22、27 |
| JiuxinChat（28） | UX-01、06、15、16、17、18（仅空会话无引导）、22、27 |
| ConversationList（29） | UX-01、05、15、16、23、27 |
| SecretaryMode（30） | UX-01、17、19、22 |
| SecretarySettings（31） | UX-01、07（清空 SD 资源无确认）、08、17、20、22 |
| SdResourceGallery（32） | UX-01、09、16、26（错误/空态自绘重复）、27 |
| BirthdayCalendar（33） | UX-01、17、19、22 |
| Live2dLibrary（34） | UX-01、15（Toast 导出）、16、19、22、26（扫描错误无内联重试） |
| GameImport（35） | UX-01、16（原生 Sheet/Dialog）、19、26（Shizuku 前置说明长） |
| GameAssetViewer（36） | UX-17（根悬浮层已遮蔽）、22、28（GL 退场/自定义/Toast） |
| Live2dViewer（37） | UX-16、17（被遮蔽）、19、22、28（整屏手势排除）、27（沉浸层裸色/小字） |
| SecretaryRandom（38） | UX-01、17、19、22、23（翻牌无限动画未接减动效） |
| SecretaryPickHome / PickGallery（39/40） | UX-01、13、17、18、19 |

### P1

**UX-01｜多数页面顶栏不处理状态栏，开启“显示状态栏”或系统临时呼出时内容被系统栏覆盖｜P1｜A/C**  
- 位置：`MainActivity.kt:91-92,129-149`（edge-to-edge；隐藏状态栏是默认，但设置允许关：`SettingsScreen.kt:155-162`）；`BlyyComponents.kt:161-262`（`BlyyTopBar` 全函数只有 padding/边饰，无 `statusBarsPadding`/`windowInsetsPadding`）；对照 `BlyyDesignSystem.kt:327-345` 的 `BlyyScreenScaffold` 才显式 `Modifier.statusBarsPadding()`；`HomeScreen.kt:367`、`GalleryScreen.kt:476`、`Live2dViewerScreen.kt:552`、`WatermarkCameraScreen.kt:256` 等自行处理。典型受影响页：`AssistantScreen.kt:110-116`、`AboutScreen.kt:101-113`；`SettingsScreen`/`BackupRestoreScreen`/`PersonalScoreScreen`/`ShipDetailScreen` 用了 `BlyyScreenScaffold`（安全），但 `JiuxinChatScreen.kt:270-286`（`JuusChatTopBar` 只有普通 padding 193，不读状态栏）、`ConversationListScreen.kt:157-187`、`ShipGalleryScreen.kt:243-260` 的自绘 TopBar、`AvatarCropScreen.kt:146-152`、`AvatarFigurePickerScreen.kt:76` 等。  
- 现象：`enableEdgeToEdge` 后状态栏透明覆盖内容；`BlyyTopBar` 不避让，标题/返回键与时钟、信号、电量重叠。关闭“沉浸式状态栏”或从顶部下滑呼出状态栏时必现风险。  
- 建议：把状态栏 / 手势栏 inset 统一交给每个页面唯一 host：标准页用统一 Scaffold/顶栏容器消费顶部 inset 一次；沉浸查看器/相机继续自管；`BlyyTopBar` 不可依赖“默认隐藏状态栏”。Miuix 迁移时以 root→page 单点 inset 所有权检查为准。  

**UX-02｜390dp 以下/横屏的 Home 空态与底栏争抢空间；Home 网格底边未给底栏预留｜P1｜A**  
- 位置：`AppRoot.kt:1203-1225`（底栏叠在内容后的 `Box`，不通过 Scaffold bottomBar 提供 padding）；`HomeScreen.kt:238-267`（两个 `LazyVerticalGrid` 的 `contentPadding` 只有 `PaddingValues(AppSpacing.Screen.Horizontal)`，无 bottom）；`HomeScreen.kt:691-769`（`EmptyFavoritesView` `fillMaxSize()` 居中列，无滚动/无底栏 inset）；`AppChrome.kt:194-217`（底栏可视高度 = 72dp + 竖屏内边距，外加 `navigationBarsPadding`）。  
- 现象：滚动到末行，卡片下部被底栏压住；空态在短横屏（如 640×360dp）或 1.3× 字体的窄手机上，按钮/说明可能落到 72dp 底栏带内或被裁切。列内 `Spacer(48.dp)` 和描述 `lineHeight = fontSize * 1.5` 在字体放大后继续撑高。  
- 建议：内容 padding-bottom 显式包含底栏高度 + 手势 inset（或改用 Scaffold 自动消费）；空态增加 `verticalScroll` 或按可用高度+底栏 inset 收缩，横屏可改为横向图文布局；在 1.3×/2.0×/横竖屏实机复核。  

**UX-03｜`VoiceScreen` 播放错误永远不显示：创建了 SnackbarHostState 却未挂 SnackbarHost｜P1｜A（状态反馈接线）**  
- 位置：`VoiceScreen.kt:171`（`remember { SnackbarHostState() }`），`209-214`（`playbackError` → `showSnackbar`），`476-502`（`Scaffold` 只有 containerColor/contentWindowInsets/topBar/bottomBar，**没有 `snackbarHost = { ... }`**）；全文件唯一 `SnackbarHostState`/无 `SnackbarHost` 调用；`SnackbarHostState.showSnackbar` 在无宿主时只挂起/不显示。  
- 现象：音频加载失败/解码失败/网络断流时，`onClearPlaybackError()` 在 showSnackbar 返回前不会执行？实际 `showSnackbar` 挂起等待宿主 → 协程悬挂，`playbackError` 永不清空、后续错误也不消费；用户看不到任何错误。  
- 建议：在 Scaffold 的 `snackbarHost` 接入能响应 Miuix 主题的 Snackbar host（注意位于 `bottomBar` 上方），或先消费错误并展示内联 Banner；错误文案须保留可读。归 UI 层可改，但会影响播放器错误状态语义，迁移前先修。  

**UX-04｜学生图画廊/星原图集错误态的“重试”实际执行返回｜P1｜B（功能 bug 只记录）**  
- 位置：`StudentGalleryScreen.kt:277-289`：`BlyyErrorState(message = state.error, onRetry = onBack)`。VM 真正的加载入口是 `StudentGalleryViewModel.loadGallery(studentName, studentLink)`（49）与 `loadAzurGallery(shipName, rawEntryUrl)`（88）；`StudentGalleryScreen` 顶层只接收 `viewModel` 未接 archive 分支如何重载。`StudentGalleryViewModel.kt:61-65,99-103` 会把缺链接/无图集构造成 error，尤其需要可重试。  
- 建议：记录为业务层修复：把“retry”回调从宿主传入，根据当前路由/档案调用对应 load；UI 层只负责空/错/重试三态展示。不要仅改文案为“返回”掩盖。  

### P2

**UX-05｜大量可点控件小于 48dp：统一顶栏 40dp/“手表”32dp、画册搜索/筛选 40dp、猜题历史 40dp、相机返回 40dp、侧栏 44dp、睡眠选项约 44dp｜P2｜A**  
- 位置：`BlyyComponents.kt:213,218,292,297`（`IconButton(... size(if (isWatch) 32.dp else 40.dp))`，IconButton 自带最小交互尺寸被外层强制 `.size(40)` 截断为 40；普通 360dp 设备还会被判成 watch→32）；`GuessChrome.kt:123-143`（自绘 `Box.size(40.dp).clickable`，无 `minimumInteractiveComponentSize`）；`GallerySearchComponents.kt:91-97,135-145`（`Surface.onClick` 的 `size(40.dp)`/watch 36）；`ConversationListScreen.kt:481-485,508-512`（`size(44.dp).clickable(onClick)`）；`WatermarkCameraScreen.kt:462-471`（`IconButtonCircle` 的 `size(40.dp)`）；`VoicePlayerBar.kt:316-343`（Surface 行仅 vertical padding 12 + 单行文字，约 44dp，无 minimum）；`HomeScreen.kt:661-678`（可点击重试横幅整体约 24–32dp 高）。  
- 现象：单指/大指/老人模式/1.3× 字号下命中面积不稳定，尤其顶栏 32dp 在 360dp 手机（见 UX-19）大面积发生。  
- 建议：可点击控件至少 48×48dp 的**命中层**；视觉 icon 可维持 20–24dp，但不要用 `.size()` 缩小 IconButton；自绘 `Box/Surface.clickable` 统一加 `minimumInteractiveComponentSize()` 或最小 48dp 的最小尺寸容器。Miuix 迁移后逐控件做 hitbox 检查（含 icon button / 菜单行 / 搜索清除 / 滑块拇指）。  

**UX-06｜键盘与 IME：仅聊天输入栏接 `imePadding`；猜题三页与多数配置/表单页未消费 IME inset｜P2｜A**  
- 位置：`AndroidManifest.xml:121`（`adjustResize`）；`MainActivity.kt:92`（edge-to-edge）；`ChatInputBar.kt:215-220` 有 `.imePadding().navigationBarsPadding()`；`ConversationListScreen.kt:170` 有 `.imePadding()`。对照：`GuessImageScreen.kt:211-226,317-359`（根 Column/滚动列无 IME inset，输入框+显示答案+提交+结算按钮在列底）；`GuessVoiceScreen.kt:213-233`、`GuessSkillScreen.kt:171-193` 同样；`AssistantConfigScreen.kt:66-87`（仅 verticalScroll）；`JiuxinConfigScreen.kt:203-230`（顶部 Column 不处理 IME；子区 `ConfigSections.kt:185,369,489,741` 只 verticalScroll）；`JiuxinShipConfigScreen.kt:149` 只 verticalScroll；`AssistantScreen.kt:118-250`（结果区 weight(1f)，无 ime）。  
- 现象：全屏 edge-to-edge 下 `adjustResize` 不会自动为 Compose 内容留 IME 空间；弹键盘后底部“提交答案/显示答案/保存表单/API 测试”按钮被键盘遮住，或 soft input 只"pan"造成顶部标题半遮。需在实际 IME 动画/不同输入法实测。  
- 建议：表单/猜题页在滚动容器或 Scaffold 的 content 上统一 `imePadding()`，并把被键盘遮挡的主操作固定在可见底栏/使用 `BringIntoViewRequester`；键盘收起后恢复；聊天页已做的处理保留为参照。迁移 Miuix 后不要丢掉此行为。  

**UX-07｜不可逆/高风险操作缺少统一确认：个人成绩单删、成绩历史单删/批量删、SD 已整理资源清空、设置清空诊断日志｜P2｜A（UI 层补确认；不改变删除逻辑）**  
- 位置：① `PersonalScoreScreen.kt:159-162` 的 `onDelete { haptic(Tick); viewModel.deleteRun(id) }`，最终 `PersonalScoreViewModel.kt:108-111` → `repository.deleteRun`；`RankRow` 删除图标（576 附近）直接执行，无确认。② `GuessHistoryScreen.kt:168` `onDelete={viewModel.deleteRecord(id)}` 与 `183-188` 多选 bar `onDelete=viewModel::deleteSelected`；`GuessHistoryViewModel.kt:203-216` 直接 DAO delete。③ `SecretaryShipSettingsScreen.kt:791-812` “清空已整理资源” `TextButton` 直接 `SdResourceOrganizer.clearAppSdDir`，无确认。④ `SettingsScreen.kt:298-303` “清空诊断日志”直接 `viewModel.clearDiagnostics()`；`SettingsViewModel.kt:394-403` 立即 `CrashReporter.clear/AppLog.clear`。  
- 对照已有良好范例：`BackupRestoreScreen.kt:208-220` 本机备份删除 Confirm；`ConversationListScreen.kt:410-426` 删除全部该舰娘会话 Confirm；`GameImportScreen.kt:390-405` 资源永久删除 Confirm；`SdResourceGalleryScreen.kt:279-313` 单资源删除 Form。  
- 建议：为以上 4 类补统一危险确认（标题明确对象/范围/不可撤销后果，confirm 用 error 语义，默认焦点安全）；对“多选删除”显示将删除 N 条；删除成功用统一 Snackbar/反馈并保留重试/撤销入口（若业务可提供）。仅加 UI 确认，不改删除实现。  

**UX-08｜`BlyySettingsRow` 只有右侧 Switch 可点，整行（标题/描述/左侧图标）点击不生效｜P2｜A**  
- 位置：`BlyyComponents.kt:1003-1101`：Row 只做布局 + padding，没有 `toggleable/clickable`；只有 1085–1092 的 `Switch(onCheckedChange=...)` 响应；行内整块不是按钮。用于 `SettingsScreen.kt:109-186`（主题/深色/动态色/状态栏/自动更新）、`BackupRestoreScreen.kt:155-165`（自动备份）、`SecretaryShipSettingsScreen.kt:241-246` 等。  
- 现象：用户点“始终深色模式”文字区域无反应，只点小开关才响应；TalkBack 焦点也只落到 Switch，行标题/状态未合并语义为可切换项。  
- 建议：整行 `toggleable(value=checked, role=Role.Switch)`，Switch `onCheckedChange=null` 展示同步；保持 48dp 命中；合入 Miuix Preference 前先统一此交互契约。  

**UX-09｜1.3× 字体与长文本：`BlyyListItem` 固定 64dp+双行单行省略、SD 信息行无权重、SD 预览弹窗三按钮硬排一行｜P2/P3｜A**  
- 位置：`BlyyListItem.kt:94-98`（`.height(AppSpacing.Height.ListItem)` =64dp，`Spacing.kt:145`），155–171（标题与副标题均 `maxLines=1, overflow=Ellipsis`）。具体超长文案例：`SettingsScreen.kt:280-284` 导出诊断包副标题“日志 + 崩溃现场 + 设备信息（API Key/UID 等已打码）”；`BackupRestoreScreen.kt:143-145,176-180` 备份/恢复说明；`AppChrome` 抽屉说明在 846–850 不截断而自动换行（高度长，1.3 下需滚动，`LazyColumn` 可滚）。  
- 另：`SdResourceGalleryScreen.kt:668-686` `SdInfoRow` 左右两个无 `weight`/`maxLines` 的 Text，长资源 id/路径在窄屏或 1.3× 会相撞/越界；`SdResourceGalleryScreen.kt:637-662` 在 `AlertDialog.dismissButton` 槽里塞 `Row { 重命名, 删除, 关闭 }`，窄屏/1.3× 下三枚 TextButton 横向溢出或挤压，M3 AlertDialog 的按钮槽不保证横向滚动。  
- 建议：列表项由固定高度改为 `heightIn(min=64dp)`，标题/副标题允许 2 行并保留关键信息完整；超长隐私说明可放详细页/点击展开。`SdInfoRow` 用 label 定宽/权重 + value `Modifier.weight(1f)` 允许换行；SD 预览将次要操作移入溢出菜单或纵向排列，Miuix 弹层内提供可滚动内容与自适应动作区。  

**UX-10｜透明文字/图标叠加后对比度不足（浅色空态说明约 2.8:1、抽屉说明约 2.55:1、未选中底栏图标约 2.64:1，均 <4.5/3:1）｜P2｜A**  
- 位置/算法：`HomeScreen.kt:747-752` 描述用 `onSurfaceVariant.copy(alpha=0.65f)`、`AppTypography.EmptyDescription`（14sp Light，`Type.kt:217-223`）落在 `BackgroundLight #D4E8F5`；`colorScheme.onSurfaceVariant` 浅色为 `#3D5A73`（`Color.kt:64`）。按 sRGB alpha 合成到该背景得 **2.80:1**；深色 `#94A8BE@.65` 叠 `#0A1628` 得 **3.84:1**，均不满足正文 4.5:1。  
- `AppChrome.kt:846-850` 抽屉说明 `onSurfaceVariant.copy(alpha=0.60f)`（深色面板上更暗，浅色 `#3D5A73` 对 `#D4E8F5` 合成 **2.55:1**）；`AppChrome.kt:295` 底栏未选中图标 `onSurfaceVariant.copy(alpha=0.62f)`（对浅背景 **2.64:1**，图标 3:1 不足）。  
- 注：这是按主题实色底做的最坏/代表值静态计算；实际页面有渐变、玻璃与动态取色，纯像素对比度需截图/仪器复核。  
- 建议：不要再对 `onSurfaceVariant` 做 0.6–0.65 alpha；直接用主题 `onSurfaceVariant` 或选专门的低强调色并达到 4.5:1（正文） / 3:1（大图标/大字号）；在 `BlyyComponents`、底栏、抽屉、空态统一走 semantic text roles。Miuix 的颜色角色按 `MiuixTheme.colorScheme` 对齐，移除散落 `.copy(alpha=...)`。  

**UX-11｜助手“去设置”跳到通用设置页，再找“助手配置”，多一步认知且易迷路｜P2｜A（导航回调）**  
- 位置：`AssistantScreen.kt:126-129` 缺配置时 `ConfigMissingHint`；`328-380` 的 CTA “去设置”调用 `onNavigateToSettings`；`AppRoot.kt:908-914` 将 `assistant` 的 `onNavigateToSettings` 绑定为 `navController.navigate("settings")`。真正配置页是 `assistant_config`，仅由 `SettingsScreen.kt:195-205` 卡片进入（`AppRoot.kt:875,916-919`）。  
- 建议：把助手缺配置 CTA 直连 `assistant_config`（并保留返回后回助手）；设置内入口继续存在；若需一键返回，可从 config 完成时 pop。属于 UI 导航契约，不改查询业务。  

**UX-12｜啾信配置的内嵌子页没有接管系统返回：顶栏返回回分区首页，系统返回/预测返回直接退整页｜P2｜A（导航状态）**  
- 位置：`JiuxinConfigScreen.kt:191-192` `activeSection` 本地 state；205–211 仅 `BlyyTopBar.onBackClick` 判断 `activeSection!=null` 时置 null，否则 `onBack()`；214–229 用本地 state 切换主菜单/详情；全文件无 `BackHandler`（同批仅 `ConversationListScreen.kt:144`、`GameAssetViewerScreen.kt:166` 等有）。  
- 建议：`BackHandler(enabled = activeSection != null)` 先关闭子区；可选将子区提升为真实路由。迁移 Miuix 导航后按同一“返回只退一层”语义验收，并开启 predictive back 实测。  

**UX-13｜“从船坞选择”秘书舰只吃 `GalleryViewModel.filteredShips`，没有 loading/error，继承前页筛选；首进或前页有筛选时给出错误空态｜P2｜B/A（状态接线属业务，UI 可先显示 loading/提示）**  
- 位置：`AppRoot.kt:1133-1143`（只传 `filteredShips`）；`GalleryViewModel.kt:167-182`（filteredShips 是搜索+全部筛选后的结果，init 异步加载，初始空列表）；`SecretaryShipPickScreen.kt:60-86,124-175`（只接收 `ships:List<Ship>`，无 loading/error/reset 回调；空文案“船坞暂无舰娘数据”）。  
- 现象：用户在 Gallery 先筛选“白鹰/驱逐”，再让秘书舰从船坞选 → 选择器只显示白鹰驱逐且无任何筛选回显/清除入口；冷启动进入而 Room/同步未回时短暂显示“船坞暂无舰娘数据”；出错也无重试。  
- 建议：记录为业务状态不经透：选择器应接全量 DOCK（或明确显示并允许清除继承筛选）、把 `isLoading/error` 和 reload 传入 UI；在仅 UI 改造时至少补加载占位和筛选说明。  

**UX-14｜两套品牌主题被“动态取色”和硬编码 AppColors 撕开：壁纸色 surface 与固定面板/渐变混用，Classic 空态仍显示 CC 青蓝徽章｜P2｜C（主题契约）**  
- 位置：`Theme.kt:152-185,192-196,206-209`（动态色只覆写 primary/secondary/tertiary/error；surface*/on* 保留动态）；`MainActivity.kt:123-136`（默认开）；但 `BlyyComponents.kt:183,385`、`BlyyDialog.kt:233-236`、`HomeScreen.kt:163,203-207,734-735,938-939` 多处直接 `AppColors.Panel.Fill*`、`AppColors.Gradient`、`AppColors.Primary*`。`HomeScreen.kt:731-736` Classic 空态标题 brush 恒为 CC 金属渐变；938–939 CTA 恒为 CC 渐变。  
- 现象：动态取色开启后，M3 原生组件（Card/Button/Surface/Text）拿到壁纸的 `onSurface/surface`，自绘面板却固定海里蓝/白渐变 → 同屏两种底色与文字对比关系不可控；Classic 下首页空态仍是 CC 主题色，用户会觉得切主题“没切干净”。  
- 建议：建立唯一主题语义契约：Miuix 主题内所有 surface/text/primary/error 都通过 theme roles 输出；品牌渐变若需保留仅作为“明确局部品牌装饰”，在 Classic 也提供对应版本，不再让业务页面直接取 `AppColors.Primary*`。动态取色如保留，需将背景/面板映射到同一色板或明确作为独立主题模式。  

**UX-15｜反馈通道碎片化：87 处 Toast、仅 WatermarkEditor 实际挂载 Snackbar、统一组件无人用，长消息/表格态错误只闪一下｜P2｜A**  
- 位置：§2.4 全表；`BlyyListItem.kt:208-234` 的 `BlyySnackbarHost` 0 调用；`WatermarkEditor` 使用默认 Snackbar 宿主，`VoiceScreen` 建了 state 但未挂载宿主（UX-03）；`JiuxinConfig` 18 处 Toast（验证/增删/应用全走系统短/长 toast）；`ChatSheets` 6 处；`GalleryScreen` 6 处。  
- 现象：系统 Toast 不受 Miuix 主题、不提供 action/撤销、在低版本/部分 ROM 样式不一，长操作路径/错误只能在 2–3 秒内读完；保存成败/删除/校验与网络失败都混在同一通道，无统一排队或可访问性 live region。  
- 建议：迁移到 Miuix 时建立唯一页面级反馈宿主：轻量操作成功用短 Toast/轻提示统一归口；可撤销/需行动/错误结果优先进页内 Banner 或统一 Snackbar，并预留 bottom bar/IME inset。先修 UX-03，再按页面迁移；不要将 87 处逐一“换 API”而是按层级收口。  

**UX-16｜弹层实现分裂：12 个原始模态逃逸 + 统一封装内部也仍是 M3 AlertDialog/ModalBottomSheet，Miuix 迁移时会出现三套外观与大小屏行为｜P2｜C**  
- 位置：§2.1–2.2：统一封装 `BlyyDialog.kt:75,139,188,239` 直接调 M3；9 个页面原生 `ModalBottomSheet`（`Live2dLibraryScreen.kt:462,519`、`Live2dViewerScreen.kt:1034,1093`、`Live2dViewerSheets.kt:175,298`、`GameImportScreen.kt:362`、`VoicePlayerBar.kt:290`、`WatermarkCameraScreen.kt:325`）多数未走统一 `BlyyDragHandle`/主题 shape/inset；3 个原生 `Dialog`（`ChatSheets.kt:470,619`、`GameExportProgressDialog.kt:48`）为 JUUS 自绘或进度容器，完全绕开根主题宿主。  
- 现象：即使只换外层 `BlyyBottomSheet`，原生 sheet 仍是 M3 形状/拖拽/窗口 inset（与 Miuix 的 `Dialog/ModalBottomSheet` 宿主模型不同）；沉浸式状态栏/手势栏下，观察到的状态栏重现/IME 高度/边缘拖拽冲突风险高。统一层内也仅为 M3，不是真统一。  
- 建议：将全应用弹层收口为单一覆盖宿主（根层 Host + 页面级声明式 Overlay/Surfaces 约定按 Miuix 0.9.0 实际 API 落地），逐个取代 9+3 逃逸点与匿名 `Dialog`；`WatermarkEditor` 的 Snackbar、错误/全屏层另归页面级。每个弹层分别验收：insets、键盘、返回、遮罩、底栏、1.3× 字体、横屏。  

**UX-17｜应用内秘书舰浮层可能盖住页面控件/文字（可拖动但无避让，且始终接收触摸）；设置中“触摸穿透”文案范围易误解｜P2｜A/C**  
- 位置：`AppRoot.kt:1177-1200` 全局挂 `SecretaryChibiOverlay(fillMaxSize)`；`SecretaryChibiOverlay.kt:620-687`（根 `fillMaxSize`，子层 offset 居中；`touchEnabled=true`；应用内仍交互）；`SecretaryChibiOverlay.kt:563-564` 默认锚点在右侧中部；`AppRoot.kt:1194-1199` 明确不把“穿透”设置传入应用内层；`SecretaryShipSettingsScreen.kt:211-224` 将其描述为“在其他应用上显示”相关。  
- 现象：默认右侧中部 + 记住上次拖拽位置，可能挡住列表卡片、筛选项、设置 Switch 等；点击可见秘书图形会被拦截，不能穿透到下方；收起/隐藏入口只有拖走或设置，用户看不出可以长按拖。  
- 建议：迁移前为浮层提供“自动避让主操作/可折叠把手/一键暂时隐藏（如双击隐藏 5 秒）/半透明拖动中”等低风险选项；在涉及密集表单/弹层的页面自动降透明或隐藏；清楚区分应用内/系统悬浮窗的触摸穿透设置说明。GL Surface 命中逻辑保留。  

**UX-18｜状态“有定义但 UI 不消费”或缺失：PersonalScore/Backup 忽略 loaded，ShipDetail 不展示 error，ImageCropper 无图片失败态，WatermarkEditor 坏图无重试，秘书选船不接 loading/error｜P2｜A（UI 状态层）**  
- 位置：  
  - `PersonalScoreViewModel.kt:34` 初始 `loaded=false`；`PersonalScoreModel` 的初始总览/记录，`PersonalScoreScreen.kt:86-171` 未使用 `state.loaded` → 先闪“暂无记录/0 统计”，再跳真实数据；筛选空态前仍画零值摘要/趋势/记录条（109–139）。  
  - `BackupRestoreScreen.kt:82-131` 未消费 `state.loading`（VM `BackupRestoreUiState.loading=true`），首屏直接显示“从未备份/0 字节”直到读取完成；只有 `busy` 进度条。  
  - `ShipDetailViewModel.kt:36,113` 产出 `error`，`ShipDetailScreen.kt` 全文无 `state.error` 引用；解析失败只显示各 tab 的空提示（341–342 等），用户不知道是加载失败 vs 资料本无。  
  - `ImageCropperScreen.kt:80-88,142-154` 只有 Coil `AsyncImage` 没有 loading/error/placeholder；URI 失效或解码失败时裁剪框空白，但“应用”按钮仍可用（仅 `isProcessing` 禁用，169–181）。  
  - `WatermarkEditorScreen.kt:218-233` 源图失败只显示“图片读取失败或已失效”，无重试按钮（可用顶栏重选/重拍，但无明确恢复动作）；`AppRoot.kt:1121-1143` → `SecretaryShipPickFromHome/GalleryScreen` 只收 `ships:List<Ship>`，`SecretaryShipPickScreen.kt:60-86,124-175` 无 loading/error/重试入参，首值空即显示“暂无舰娘”。  
- 建议：为这些页面补明确的首载 skeleton/加载条，错误+重试，空态与失败区分；在 Miuix 层用统一状态容器，业务 VM 已提供状态字段的优先接上。  

**UX-19｜“手表/小屏”判定把普通 360dp 手机和 640×360 横屏都缩小成手表布局｜P2｜C（adaptation）**  
- 位置：`ScreenAdaptive.kt:17-20`（`minOf(screenWidthDp, screenHeightDp) <= 360`）；`MainActivity`/`BlyyTheme` 注入 `LocalIsWatch`（`Theme.kt:197,203`），但组件直接调 `isWatchScreen()`（`AppChrome.kt:189,413,544,596,650,806`；`BlyyComponents.kt:190,213 等`；`BlyyListItem`、`Guess…`、`Live2d…`）。`360×640` 普通竖屏 `min=360` → true；任何高度 360 的手机横屏也 true。  
- 现象：在大量市售 360dp 宽设备上，TopBar 返回键变成 32dp、Drawer 95%、底部栏 48dp、行图标/文字/composable 尺寸缩小，触控两步恶化（UX-05）；平板/折叠屏没有 medium/expanded 档、底栏/抽屉不切换（`AppChrome.kt:544`，Live2D 网格固定 2 列 `Live2dLibraryScreen.kt:416`；StudentGallery 虽有宽度分档但阈值 600dp 且按屏幕宽/横屏特殊写死，`StudentGalleryScreen.kt:356-361`）。  
- 建议：迁移时用窗口尺寸等级/折叠态而不是“minSide≤360=手表”；手表单独设备类别，compact/medium/expanded 分别定义顶栏、导航 rail、双列/多列内容；先修普通手机误触发的 32dp。属于 Miuix 自适应壳层改造核心。  

**UX-20｜设置页视觉语言过于装饰化/分组卡片粒度碎：8 个区块各自彩色描边标题，且每行都是独立面板；与 Miuix 的安静分组偏好冲突｜P2/P3｜A（Miuix UI 层）**  
- 位置：`SettingsScreen.kt:101-307`：`BlyySectionPanel` 的 8 个 `accentColor` 依次使用 primary/secondary/tertiary/error 等（103–124,129–173,176–188,191–207,…274–278）；`separateItems=true` + `BlyySettingsRow` 默认 `asCard=true`（`BlyyComponents.kt:1003,1096-1100`）使每行独立 `BlyyPanel`（`BlyyComponents.kt:351-447`）；`BlyySectionPanel`（1111–1192）标题右侧渐变装饰线（1161–1175），每区有图标圆徽章（1128–1155）；`SettingsScreen.kt:98` 整页 `BlyyEntrance` 逐区块入场。  
- 现象：高信息密度设置页里，主色描边、彩色区块标题、独立卡片边框、角标、入场动画同时竞争；8 个区块差异主要靠颜色/渐变，而不是内容分组层级；与 Miuix “中性分组标题 + 一个 Card 容纳多行 + 12dp 外边距”的节奏相比视觉噪声高，滚动更长。  
- 建议：Miuix 层将设置页收敛为中性 `SmallTitle`（必要时保留小图标无彩色徽章）+ 单 Card 多 Preference 行，Card 间 12dp 外边距、内部用 divider 或段落；强调色仅用于值控件/开关/危险项。可按同样模式处理 `SecretaryShipSettings`/`BackupRestore`。  

**UX-21｜我的成绩榜空态前仍渲染大堆零值卡片/筛选器；无数据时信息优先级倒置｜P2｜A**  
- 位置：`PersonalScoreScreen.kt:109-148`：不论 `isEmpty`，`SummaryCard`（109–111）、趋势（若 size≥2，113–119）、`RecordStripCard`（122–124）、`FilterSection`（126–139）都先渲染，最后才 `EmptyBlock` 或 `FilteredEmptyBlock`。`isEmpty` 时显示全 0 摘要/无记录的筛选器，把用户真正需要的“开始游戏”CTA 推到屏幕下方；1.3× 字体更明显。  
- 建议：空态优先：首载（`loaded` 前）显示骨架；`isEmpty` 只保留标题+空态插画+开始游戏 CTA（或把 0 统计压缩成一行非交互说明）；有数据但筛选空时保留摘要/筛选器，只在列表区显示“清空筛选”提示。  

**UX-22｜Miuix/系统组件契约迁移债：自绘控件过多，直接使用 `Surface/Text/Icon`；设计令牌三套并存｜P2｜C（迁移工程）**  
- 位置：§5 显示 M3 深入各屏；主题/组件层又有 `AppTypography`（24 样式，`Type.kt:40-280`）、`AppSpacing`（`Spacing.kt:140-208`）、`AppSpacing.Elevation`（0/2/4/8/12/16dp，`Spacing.kt:123-130`）、`AppElevation`（0/1/3/6/12/16dp，`Elevation.kt:10-28`）、`DepthLayer`（0/4/8/12dp，`Depth.kt:18-29`）及 `BlyyShapes`/`M3 Shapes` 两套；`BlyyComponents.kt:95-155` 与 `BlyySectionPanel`/`BlyyPanel`/`GameStyles` 多重自绘背景/阴影；`ModernNavigationItem`/`GuessIconAction` 等用 `Box/Surface + clickable` 重造按钮。  
- 现象：仅“改 Theme 颜色”不会让页面变成 Miuix：M3 MaterialTheme 只提供色/字/形状，不约束组件默认圆角、触控、Snackbar、Preference 行、Overlay Host；自绘 `BlyyPanel` 的渐变/描边/阴影不随 Miuix 表面角色，动态色时更割裂；现有 3 套 elevation 值（`Elevation.kt` vs `Spacing.kt:???` AppSpacing.Elevation vs `DepthLayer`）导致迁移对照成本。  
- 建议：先做组件—角色映射表（保留/替换/新增），统一 surface/text/action/destructive roles；对 Miuix 0.9.0 中选择/开关/输入/菜单/弹层的公开组件逐一确认接口后再编码；保留 Canvas（Home AGSL、Live2D WebView、Spine GL、水印画布、资源查看器）作为明确例外而非全部重写。  

**UX-23｜无障碍：选中状态仅颜色/边框；底部导航/抽屉项无 selected 语义，部分自绘 clickable 无 Role/合并语义；减动效只覆盖 2 处｜P2｜A**  
- 位置：`AppChrome.kt:313-367`（ModernNavigationItem `Surface(onClick)` 选中仅用 glow/圆环/颜色，`contentDescription` 只有 `displayLabel`；无 `selected`/`stateDescription` semantics）；`AppChrome.kt:787-796,840-864`（抽屉项选中仅背景/边框/3dp竖条，无 `semantics { selected=true }`）；`ModernDrawerItem` 内图标 null 装饰没问题，但未合并行文本语义。`GalleryScreen.kt:400-432` cursor?卡片自绘 combinedClickable（`ShipCard.kt:125-145`）未传 role/语义 label 除子内容；`HomeScreen.kt:897` 等持续动画。  
- 减动效：全仓 `rememberReducedMotion` 仅 `BlyyDesignSystem.kt:361`、`BlyyEntrance.kt:35` 2 个消费点；`AppRoot.kt:347-403` 转场、`HomeScreen.kt:457-610,775+,897+` 常驻动画、`AppChrome.kt:303,901` 呼吸/更新脉冲、`SecretaryShipRandomScreen.kt:167` 翻牌、`ShipCard.kt:487,545,701` 光效均未门控；系统“移除动画”不自动关闭 Compose 这些无限 animation。  
- 建议：Miuix 组件自带的选中语义要保留；自绘列表/底栏/抽屉补 `selected`/role；重要动态效果同时用图标/文字/形状表达（不仅颜色）；把 reducedMotion 接进主题/全局 animation policy，对无限动效降级为静态，对翻牌/转场降为淡入或即时。TalkBack 焦点序、文本朗读、Switch 行需真机验证。  

**UX-24｜启动即请求通知权限（`POST_NOTIFICATIONS`），无任何前置、解释或稍后入口｜P2｜A（权限 UX）**  
- 位置：`MainActivity.kt:94-96` 在 `onCreate` 无条件 `requestPermissionLauncher.launch(POST_NOTIFICATIONS)`；真正需要通知的 `PlaybackService` 只是无条件 `startService`（98–100），没有针对播放/悬浮窗的上下文请求。Manifest 有权限声明。  
- 现象：用户首次打开应用就被系统权限弹窗打断；若拒绝，后续播放控制媒体通知/悬浮窗通知会静默失去，且无页面内说明；Android 13+ 的首次权限体验与 UI 无关却先于主题加载/首页。  
- 建议：按需请求并解释（首次开始播放/开启悬浮窗/开启自动更新提醒时）；被拒时在对应页给“通知已关闭，影响锁屏播放控制”的说明与去设置入口。迁移时不要继续在启动根路径硬请求。  

### P3

**UX-25｜抽屉/导航反馈缺位：15 项抽屉既不列一级 Tab，也用精确 route 匹配，首页打开时无任何选中项；详情页也无 breadcrumb｜P3｜A**  
- 位置：`AppChrome.kt:418-538` 菜单只有 15 个二级入口；`AppRoot.kt:322-324` 交给抽屉的是 `currentDestination?.route`（模式串如 `voice/{shipName}?...`）；`AppChrome.kt:735` `isSelected = currentRoute == item.route` 精确匹配；首页/船坞无对应菜单项，`secretary_settings`/`voice`/`setting` 等子页也不命中父项。  
- 建议：抽屉可选加“后宅/船坞”一级总览，或至少用 `startsWith`/父子路由表高亮所属模块；详情页返回/标题保持一致；Miuix 壳层可用 Tab/rail 时减少重复菜单。  

**UX-26｜加载/错误视觉语言不统一、少数错误的“重试”弱化｜P3｜A**  
- 位置：`Live2dLibraryScreen.kt:372-390` 扫描错误只有图标+文字，HTTP/扫描重试要回顶栏找刷新图标；`HomeScreen.kt:632-657` 自绘错误、`GalleryScreen.kt:613-666` `GalleryErrorState` 自绘、`SdResourceGalleryScreen.kt:711-765` SdErrorState 自绘、`GuessGameComponents.kt:98-136` 红色横幅复用于“同步中”提示（`GuessShipViewModel.kt:331`），与统一 `BlyyErrorState` 的 4 种排布/语义混用；`ShipDetailScreen` 全部细分空态只有一行小字，缺少主 CTA。  
- 建议：整理为“首载骨架 / 有数据刷新 / 空（首次/筛选） / 错误（可重试） / 无权限/缺失配置”明确定义；错误与中性同步状态用不同语义色/图标；统一可重试按钮落点与 48dp 命中。  

**UX-27｜文本/主题 token 不一致：局部 10sp 小字、硬编码颜色与 0.6 alpha，命令中心/经典/JUUS 共同叠层｜P3｜C/A**  
- 位置：`Type.kt:150-185`（LabelSmall 11、Caption 10–11sp）与各处裸 `sp`/`.dp`（如 `Live2dViewerScreen` 顶部说明 `CaptionSmall` + alpha，`WatermarkEditorScreen.kt:822-823` 手写 `lineHeight=16.sp`、`SecretaryShipSettings` 的多个字级）；`JuusPalette`/`JuusColors` 自绘色在 `ChatTopBar`、`ChatInputBar`、`ChatBubbles`、`ConversationListScreen` 固定白/蓝/粉，只有 `isDark` 分支不跟 `uiStyle`；`CommandCenter` 的 `AppColors` 直用。  
- 建议：Miuix 迁移只保留一组正文/次级/标签/标题角色；JUUS 如需保留品牌感，映射到 Miuix 颜色角色子集并建立组件适配层，避免它与非 JUUS 的弹层/顶栏混用两套字体与圆角。  

**UX-28｜全屏/沉浸例外与手势：Live2D 查看器整屏 `systemGestureExclusion` 是有意例外，但需记录可达返回路径；StudentGallery 视频依赖 PlayerView 控制器，不在 Compose 语义树内｜P3｜A**  
- 位置：`Live2dViewerScreen.kt:486-489` WebView 全屏 `.systemGestureExclusion()`（注释为避免平移模型误触返回）；`AppRoot.kt:319-320` 对 `live2d/view` 与 `gameimport/view` 关闭抽屉边缘手势；`ImageViewerOverlay`（`StudentGalleryOverlays.kt:103-238`）顶栏 44dp 关闭/下载按钮（<48，归 UX-05）；视频 `VideoPlayerOverlay` 用 AndroidView `PlayerView`（394–450），其控制条不可由 Compose 主题/语义接管。  
- 判断：沉浸查看器禁边缘返回是合理平台冲突例外，但应保证顶栏/悬浮按钮返回始终可见且 ≥48dp；视频播放器如需 TalkBack 字幕/自定义主题，需单独给 Media3 控制器或外层 Compose 控制。  

---

## 8. 迁移建议与静态不可验证项

### 8.1 最小风险改造顺序（不新增业务功能）

1. **先修反馈与状态接线**：VoiceScreen SnackbarHost（UX-03）、PersonalScore/Backup loading、ShipDetail error、assistant CTA、secretary_pick 全量列表/状态（UX-11/13/18）、StudentGallery reload（UX-04 业务侧）。这些是纯状态/回调/宿主改动，与主题无关但必须在 Miuix 迁移验收前基线。  
2. **统一根层 block**：状态栏/导航栏/IME inset 的页面唯一 host（UX-01/06/02）；把 `isWatchScreen≤360` 误判修正成窗口等级/设备类型（UX-19）；这两项会连带修掉一批 32dp 命中与小屏错布局。  
3. **交互骨架统一**：48dp 命中（UX-05）、整行 toggle（UX-08）、长文本/1.3× 约束（UX-09）、危险确认（UX-07）、对比度 token（UX-10）。在引入 Miuix 前先把“可点/可切/可撤销/可读”达到不依赖主题的底线。  
4. **再迁移主题与组件**：建立 MiuixTheme 根（只照 0.9.0 公开 API）+ 统一 overlay host + Snackbar/Toast 策略 + 自适应导航（UX-14/15/16/19/20/22）；逐条替换 M3 直接依赖，保留 Canvas/WebView/GL/相机/视频/水印合成等明确不可替换区域。  
5. **最后清理死组件/重复令牌**：`BlyyDialog/BlyyMetricCard/BlyySearchField/BlyySuccessBanner/BlyySnackbarHost` 0 调用；两套 shape/elevation/typography 合并到 Miuix roles 与必要品牌扩展；所有页面在双主题 × 2×字体 × 横竖屏 × 键盘/弹层下做截图矩阵。  

### 8.2 静态审计明确无法实机验证的状态

| 类别 | 具体状态/验证项 | 为什么需要运行时 |
|---|---|---|
| 在线网络 | Voice（DOCK/STUDENT/AZUR）加载/重试 3 次/缓存命中/空结果/错误；Gallery 三档案刷新/预载/刷新 warning；ShipDetail 各 Wiki/Gamekee/Azur 解析失败；Student/Azur Gallery 成功/失败/重试；Guess 图片/音频/技能图标提示失败、断网自动同步；About 更新各结果/网盘链接刷新 | 依赖真实站点/接口可达性、返回结构、缓存时效；静态只能确认分支存在 |
| API Key / AI | `jiuxin_config` 拉模型、连接测试成功/失败/空模型/超时；`jiuxin_ship_config` 模型下拉/连接错误；`jiuxin_chat` 流式 SSE、无 Key 弹窗、网络错误/重试/长消息滚动跟随、群聊 typing；`jiuxin_conversation_list` 新建/群聊校验 | 需合法 API URL/Key/Model 和网络；不同供应商的流式/错误语义不同 |
| Shizuku / 文件权限 | `gameimport` 全部：未安装 Shizuku、未授权、服务未跑、通道失败、扫描/无游戏目录、已授权但资源为空、导入进度/取消、导出、设备解码能力提示 | 需 Shizuku 服务、授权弹窗及游戏数据；模拟器通常不具备真实环境 |
| 系统相机/SAF/权限 | 水印相机可用/无相机/拍照取消/空文件；水印编辑器相册换图/保存到图库 Android 版本权限；备份 SAF 创建/打开/无应用；自定义图标 launcher 能力/NeedSettings/失败；悬浮窗权限授予/撤销、FCM? 通知权限 ASK/拒绝/永久拒绝 | 需真实系统弹窗、不同 Android/ROM/launcher 与权限状态 |
| 后台/服务/小组件 | 3 个 Glance 小组件各尺寸/刷新失败/头像占位/点击路线/跨零点；悬浮窗 TYPE_APPLICATION_OVERLAY、触摸穿透、跨应用行为、位置持久化/转屏/锁屏恢复/看门狗；通知渠道/媒体控件；应用退后台/进程重建恢复 `pendingNavRoute` | 静态只能确认代码与权限声明；必须真机/模拟器安装 widget、启动 service、切后台 |
| 渲染/性能/手势 | Live2D WebView 加载/错误重试/伙伴模式/陀螺仪/退出恢复；Spine GL 资源查看器/秘书舰/粒子/低端机性能；AGSL 需 API 33+；`systemGestureExclusion`/预测性返回；双击/双指/长按/拖拽/滚动冲突；USB/触摸屏 | 依赖 GPU/WebView/传感器/SurfaceFlinger，静态只确认调用与守卫 |
| 无障碍/输入 | TalkBack 朗读、焦点顺序、Switch 行/导航 selected 语义；1.3× 与 2.0× 字体实际截断/换行；各输入法 IME 展开/收起/切换；横竖屏/折叠屏/平板/手表真实尺寸；对比度实际像素值（尤其动态取色/渐变/玻璃背景） | 需设备/无障碍服务/截图与像素测量；本文的对比度是在固定色底上的静态计算，不能代替验收 |
| 数据边界态 | Room 空库/旧版迁移；DataStore 首值；“已导入资源被删后查看器”“同名/重复文件”“无网+缓存命中”；大量会话/历史/模型时滚动和删除确认 | 需构造测试数据；本文只确认对应分支代码 |

### 8.3 本次审计的边界与证据口径

- 未修改任何业务源码或资源；仅新增本文。  
- 未把旧审计的截图结论直接当当前事实：旧审计中的“35 路由、名单 13 项、手势冲突、玻璃底栏末行遮挡、Generic M3 计数”等均已重新核对；本清单以当前 40 路由、15 抽屉项、当前组件行为为准。  
- 行号以 2026-12-25 当前工作区版本为准；后续代码变更需重新对照。  
- 组件/API 迁移的最终符号、默认值与参数兼容性要以锁定 **Miuix 0.9.0** 的源码/编译验证为准；本文不列任何 0.9.5-rc06 专属 API 为迁移前提。  
