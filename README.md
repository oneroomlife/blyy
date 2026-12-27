# 碧蓝语音（BLYY）

一款开源的 Android 语音播放与图鉴应用，支持碧蓝航线，并内置蔚蓝档案（Blue Archive）与蓝色星原旅谣档案。非官方粉丝作品，与相关游戏公司无隶属或授权关系。

## 截图

| 船坞 | 后宅 | 语音播放 |
|:---:|:---:|:---:|
| ![船坞](docs/screenshots/船坞.png) | ![后宅](docs/screenshots/首页.png) | ![语音播放](docs/screenshots/语音播放.png) |
| **啾信（AI 对话）** | **看图识舰娘** | **听音识舰娘** |
| ![啾信](docs/screenshots/啾信.png) | ![看图识舰娘](docs/screenshots/看图识舰娘.png) | ![听音识舰娘](docs/screenshots/听音识舰娘.png) |

截图位于 [docs/screenshots/](docs/screenshots/)。

## 核心功能

- **语音播放**：中 / 日配音切换、列表 / 单曲 / 随机播放、稍后播放队列、倍速、睡眠定时与会话续播；Media3 ExoPlayer + MediaSession 支持锁屏、通知栏和耳机控制，可生成台词卡分享。
- **多游戏图鉴**：在舰娘 / 学生 / 星原三份档案间切换，支持筛选、搜索、收藏（碧蓝航线为誓约）、站内档案与生日日历；本地头像匹配覆盖 wiki 图鉴 1006 个舰名。
- **桌面与陪伴**：今日推荐舰娘、秘书舰问候、舰娘生日三个 Glance 小组件；可拖动的秘书舰悬浮窗；Live2D 皮肤库、陪伴模式与陀螺仪注视；Spine SD 小人与动态皮肤。
- **游戏资源直读**：通过 Shizuku 或手动选择 `.ys` / `.unity3d` 资源包，提取 Live2D、Spine SD 小人、动态皮肤、静态立绘与过场图，并导出完整 ZIP 或 PNG。
- **助手与 AI**：碧蓝航线助手查询指挥官与建造记录；啾信使用用户自行配置的 OpenAI 兼容接口，支持人格、长期记忆和语音回复。
- **小游戏与工具**：看图 / 听音 / 技能识舰娘、历史记录与本地成绩榜、水印相机、备份与恢复、应用图标与快捷方式，以及 Miuix / 指挥中心 / 经典三套界面主题。

## 快速开始

需要 JDK 21、Android SDK（compileSdk 37.2）和 Android 7.0（API 24）及以上设备。

```bash
git clone https://github.com/oneroomlife/blyy.git
cd blyy
./gradlew :app:installDebug
```

也可以用 Android Studio 打开项目直接运行，或执行 `./gradlew :app:assembleDebug` 仅构建 APK。已发布版本见 [Releases](https://github.com/oneroomlife/blyy/releases)；环境、签名、构建与测试说明见 [CONTRIBUTING.md](CONTRIBUTING.md)。

## 文档

| 文档 | 内容 |
|---|---|
| [使用说明](docs/USAGE.md) | 各功能入口、配置、数据与故障排除 |
| [架构说明](docs/ARCHITECTURE.md) | 技术栈、项目结构、模块分层与扩展指南 |
| [贡献指南](CONTRIBUTING.md) | 开发环境、构建、测试、代码与提交规范 |
| [游戏资源导入](docs/GAME_ASSET_IMPORT.md) | Shizuku、UnityFS 解析与五类资源管线 |
| [Live2D 资源包](docs/LIVE2D_BUNDLE_IMPORT.md) | Live2D 资源包直读技术说明 |
| [蓝色星原适配](docs/AZUR_WIKI_ADAPTER.md) | GameKee v3 档案适配说明 |
| [Miuix 主题升级记录](docs/miuix-redesign.md) | Miuix 迁移、导航改造与验证记录 |
| [安全策略](SECURITY.md) · [行为准则](CODE_OF_CONDUCT.md) | 漏洞报告与社区规范 |
| [更新日志](https://github.com/oneroomlife/blyy/releases) · [问题反馈](https://github.com/oneroomlife/blyy/issues) · [讨论区](https://github.com/oneroomlife/blyy/discussions) | 版本说明与社区支持 |
| [依赖版本](gradle/libs.versions.toml) | 依赖版本的唯一事实来源 |

## 隐私

请阅读 [PRIVACY.md](PRIVACY.md)。应用没有账号、广告或统计 / 崩溃上报 SDK；数据主要保存在本机，但会根据功能向 Wiki、GameKee、Bilibili、GitHub / Gitee / jsDelivr 及你自行配置的 AI 服务发送必要数据。诊断包、系统云备份与删除方式也已在政策中说明。

## 许可证

本项目以 **GPL-3.0-or-later** 发布，版权归 BLYY Contributors，详见 [LICENSE](LICENSE)。游戏素材与第三方组件不在本项目许可范围内，其许可与授权状态见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

<a id="star-history"></a>

## 📈 Star 走势

<p align="center">
  <a href="https://star-history.com/#oneroomlife/blyy">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=oneroomlife/blyy&type=Date&theme=dark" />
      <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/svg?repos=oneroomlife/blyy&type=Date&theme=light" />
      <img alt="Star History Chart" src="https://api.star-history.com/svg?repos=oneroomlife/blyy&type=Date" />
    </picture>
  </a>
</p>

## 致谢

感谢碧蓝航线 Wiki、GameKee、AndroidX、Miuix、Spine、Live2D 等上游项目，以及所有提交 Issue、PR 和反馈的贡献者。完整的第三方依赖、引入或改写的代码及素材来源清单见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
