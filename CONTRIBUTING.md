# 贡献指南

感谢你考虑为 BLYY 项目做出贡献！🎉

## 📋 目录

- [行为准则](#行为准则)
- [如何贡献](#如何贡献)
- [开发流程](#开发流程)
  - [环境要求](#环境要求)
  - [测试与 CI](#测试与-ci)
- [代码规范](#代码规范)
- [提交规范](#提交规范)
- [Pull Request 流程](#pull-request-流程)

## 行为准则

本项目采用 [Contributor Covenant](CODE_OF_CONDUCT.md) 行为准则。参与本项目即表示你同意遵守其条款。

## 如何贡献

### 报告 Bug

如果你发现了 bug，请通过 [GitHub Issues](https://github.com/oneroomlife/blyy/issues) 提交报告。提交前请：

1. 搜索现有的 Issues，确认该问题尚未被报告
2. 使用 Bug 报告模板填写详细信息
3. 提供复现步骤、预期行为和实际行为

### 提出新功能

如果你有新功能的想法：

1. 先在 [Discussions](https://github.com/oneroomlife/blyy/discussions) 中讨论
2. 确认功能符合项目定位
3. 创建 Feature Request Issue

### 提交代码

1. Fork 本仓库
2. 创建功能分支 (`git checkout -b feature/amazing-feature`)
3. 进行更改并提交
4. 推送到分支 (`git push origin feature/amazing-feature`)
5. 创建 Pull Request

## 开发流程

### 环境要求

| 工具 | 版本要求 |
|---|---|
| Android Studio | 支持 AGP 9.5.3 / compileSdk 37.2 的最新稳定版 |
| JDK | **21**（`app/build.gradle.kts` 的 `jvmToolchain(21)`；Gradle wrapper 可通过 daemon toolchain 解析 JDK 21） |
| Gradle | 9.9.3（项目自带 wrapper，无需手动安装） |
| Kotlin / AGP | 2.5.0 / 9.5.3（以 `gradle/libs.versions.toml` 为准） |
| Android SDK | minSdk 24 / targetSdk 35 / compileSdk 37.2 |
| 设备 | Android 7.0（API 24）或更高；部分 Miuix 玻璃效果需要更高版本，低版本自动降级 |

> CI 的 [android.yml](.github/workflows/android.yml) 使用 JDK 17 启动 Gradle，并由 Gradle 解析项目要求的 JDK 21 工具链；本地开发建议直接安装 JDK 21。首次构建会下载 Gradle、Android 依赖与 libgdx natives，需要网络连接。

### 环境设置

```bash
# 克隆你的 Fork（有仓库写权限时也可直接克隆主仓库）
git clone https://github.com/your-username/blyy.git
cd blyy

# 添加上游仓库（主仓库）
git remote add upstream https://github.com/oneroomlife/blyy.git

# 同步上游更改
git fetch upstream
git checkout main
git merge upstream/main
```

### 分支命名规范

- `feature/` - 新功能 (例: `feature/add-dark-mode`)
- `fix/` - Bug 修复 (例: `fix/crash-on-rotate`)
- `refactor/` - 代码重构 (例: `refactor/viewmodel`)
- `docs/` - 文档更新 (例: `docs/readme-update`)
- `test/` - 测试相关 (例: `test/unit-tests`)

### 构建项目

```bash
# Debug 构建
./gradlew :app:assembleDebug

# Release 构建（未配置签名时产出 *-unsigned.apk）
./gradlew :app:assembleRelease

# 安装到已连接设备 / 模拟器
./gradlew :app:installDebug

# 代码检查
./gradlew :app:lint
```

Release 签名通过根目录 `keystore.properties`（已 gitignore）或环境变量提供；缺少凭据时 AGP 走未签名路径，CI 不需要签名密钥。

### 测试与 CI

```bash
# 运行全部 JVM 单元测试
./gradlew :app:testDebugUnitTest

# 只运行头像匹配全量回归（1006 个舰名）
./gradlew :app:testDebugUnitTest --tests "com.azurlane.blyy.util.AvatarMatcherTest"

# 只运行某个测试类（示例）
./gradlew :app:testDebugUnitTest --tests "com.azurlane.blyy.util.ShipNameMatcherTest"
```

- 当前源码包含 **78 个带 `@Test` 的测试类、598 条用例**（数量会随开发变化）。部分用例依赖被 `.gitignore` 忽略的 `resource/` 真机夹具，夹具缺失时会自动跳过；夹具的实际内容也会影响断言（例如 `resource/sd/SD/nuomandi/` 同时存在 `default/` 与 `skin2/` 时，`SdResourceLayoutScannerTest` 中“仅 skin2”的预期会失败）。
- 代表性套件：`AvatarMatcherTest`（wiki 图鉴 1006 舰全量命中与零碰撞）、`ShipNameMatcherTest`、`AstcDecoderFixtureTest`（1952 条黄金样本）、`PaintingMeshRealDataTest`、`SpineRotationContractTest`、`Spine4RuntimeTest`、`GameImportIndexTest`、`Live2dSelectionTest`、`BackupValidatorTest`、`GyroTiltMathTest`、`BirthdayCalendarTest`。
- 提交前建议运行 `./gradlew :app:lint`；项目使用 `app/lint-baseline.xml` 作为基线。
- GitHub Actions（[android.yml](.github/workflows/android.yml)）在 push / PR 到 `main` / `develop` 时构建 Debug / Release APK、运行 `test` 与 `lint`（lint 允许失败），并上传 APK、测试与 lint 报告。
- 与权限、网络端点、本地存储或依赖有关的改动，请同步检查 [PRIVACY.md](PRIVACY.md) 与 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

## 代码规范

### Kotlin 代码风格

- 遵循 [Kotlin 官方编码规范](https://kotlinlang.org/docs/coding-conventions.html)
- 使用 4 空格缩进
- 文件名使用 PascalCase
- 变量和函数使用 camelCase
- 常量使用 UPPER_SNAKE_CASE

### Compose 最佳实践

```kotlin
// ✅ 推荐
@Composable
fun ShipCard(
    ship: Ship,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 实现
}

// ❌ 避免
@Composable
fun shipCard(ship: Ship, onClick: () -> Unit) {
    // 实现
}
```

### UI 与设计系统

- UI 代码遵循 `ui/theme` 设计系统：颜色使用 `AppColors` / 语义色板，间距使用 `AppSpacing`（8dp 网格），形状使用 `BlyyShapes`，动画使用 `AppAnimation`（尊重系统“减少动画”），阴影使用 Depth 令牌。
- 优先复用公共组件（`BlyyTopBar`、`BlyySectionPanel`、`BlyyPrimaryButton`、`BlyySecondaryButton`、`BlyyFormDialog` 等），避免在页面内直接写裸 `AlertDialog` 或绕开 Miuix 适配层。
- 当前有三套界面主题（Miuix / 指挥中心 / 经典）；新增或修改页面对三套主题都要做回归，主题差异尽量落在 `ui/theme` 与 `ui/miuix` 适配层。
- 新增舰娘头像资源放入 `app/src/main/assets/blhx_avatar/` 并遵循拼音命名约定，同时运行 `AvatarMatcherTest`；如资源来源/授权不明确，不要提交。
- 当前没有 UI 多语言机制，新增界面文案默认使用简体中文；不要引入未接入统一方案的零散语言开关。

### 命名规范

| 类型 | 命名风格 | 示例 |
|-----|---------|------|
| 类 | PascalCase | `ShipViewModel` |
| 函数 | camelCase | `loadShips()` |
| 变量 | camelCase | `shipList` |
| 常量 | UPPER_SNAKE_CASE | `MAX_RETRY_COUNT` |
| 资源 ID | snake_case | `ic_launcher` |

## 提交规范

我们使用 [Conventional Commits](https://www.conventionalcommits.org/) 规范：

### 格式

```
<type>(<scope>): <description>

[optional body]

[optional footer(s)]
```

### 类型 (type)

| 类型 | 描述 |
|-----|------|
| `feat` | 新功能 |
| `fix` | Bug 修复 |
| `docs` | 文档更新 |
| `style` | 代码格式（不影响功能） |
| `refactor` | 代码重构 |
| `perf` | 性能优化 |
| `test` | 测试相关 |
| `chore` | 构建/工具相关 |
| `ci` | CI 配置相关 |

### 示例

```bash
feat(player): add shuffle play feature

- Add shuffle button to player controls
- Implement random selection algorithm
- Update UI to show shuffle state

Closes #123
```

```bash
fix(repository): handle network timeout correctly

The previous implementation crashed when network
timeout occurred. Now it shows a proper error message.

Fixes #456
```

## Pull Request 流程

### PR 检查清单

- [ ] 代码遵循项目的编码规范
- [ ] 已进行自我代码审查
- [ ] 添加了必要的注释
- [ ] 更新了相关文档
- [ ] 涉及依赖 / 素材 / 网络 / 存储的改动已更新隐私政策或第三方许可清单（如适用）
- [ ] 没有引入新的警告
- [ ] 添加了必要的测试
- [ ] 所有测试通过
- [ ] PR 标题符合提交规范

### PR 标题格式

```
<type>(<scope>): <description>
```

示例：
- `feat(player): add shuffle play feature`
- `fix(ui): correct card aspect ratio`
- `docs: update installation guide`

### 审核流程

1. 提交 PR 后，维护者会进行审核
2. 根据反馈进行必要的修改
3. 至少需要一位维护者的批准
4. 通过 CI 检查后会被合并

### 合并策略

- 使用 "Squash and merge" 保持提交历史整洁
- PR 标题会作为合并提交的信息

## 需要帮助？

如果你有任何问题，可以：

- 在 [Discussions](https://github.com/oneroomlife/blyy/discussions) 中提问
- 查看 [Wiki](https://github.com/oneroomlife/blyy/wiki)
- 联系维护者

---

再次感谢你的贡献！❤️
