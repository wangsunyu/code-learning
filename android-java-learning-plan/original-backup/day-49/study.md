# 第四十九天：周末项目 — 为新闻客户端搭建完整 CI/CD + 质量门禁流水线

## 学习目标

1. 掌握为 Android 项目搭建持续集成/持续交付（CI/CD）流水线的完整流程，覆盖代码检出、环境准备、构建、测试、分析、分发全链路。
2. 理解质量门禁（Quality Gate）的设计思想，能够配置 Lint、单元测试、代码覆盖率、SonarQube 等多重门禁。
3. 学会使用 GitHub Actions（或 Jenkins/GitLab CI）编写可维护的 workflow，并针对 Gradle 构建做深度缓存优化。
4. 掌握 APK/AAB 的自动分发策略，包括 Firebase App Distribution、内测平台（蒲公英/Fir.im）以及 Google Play Internal Testing。
5. 理解 CI/CD 安全实践，避免密钥、签名、Token 泄露到代码仓库。

---

## 核心概念一：CI/CD 流水线架构设计

### 1.1 流水线阶段划分

一条完整的 Android CI/CD 流水线通常划分为以下阶段：

- **检出（Checkout）**：拉取源码，建议开启 shallow clone（`fetch-depth: 0` 用于 SonarQube 分析，否则可用 `fetch-depth: 1` 加速）。
- **环境准备（Setup）**：安装 JDK（推荐 17）、Android SDK、NDK（如有需要）、配置环境变量。
- **依赖恢复（Cache Restore）**：从缓存中恢复 Gradle wrapper、依赖缓存、Android build-cache，显著缩短构建时间。
- **静态分析（Static Analysis）**：运行 Lint、KtLint、Checkstyle、Detekt 等工具，拦截代码风格问题和潜在缺陷。
- **单元测试（Unit Test）**：运行 JVM 单元测试（`testDebugUnitTest`），生成测试报告和覆盖率数据。
- **构建打包（Assemble）**：编译 Debug APK 供测试，或编译 Release AAB 供上架。
- **产物上传（Artifact Upload）**：将 APK/AAB、测试报告、覆盖率报告、Lint 报告上传至 CI 产物仓库或云存储。
- **自动分发（Distribute）**：将 Debug APK 自动推送到测试团队，或将 Release AAB 推送到 Google Play 内部测试轨道。

### 1.2 多环境流水线分离

实际项目中，单一 workflow 无法满足所有场景，建议拆分为：

- **PR Workflow**：在每次 Pull Request 时触发，执行 Lint + Unit Test + Debug Assemble，快速反馈（目标 < 5 分钟）。
- **Merge Workflow**：在代码合并到 `main` 分支后触发，除 PR 阶段任务外，增加集成测试、覆盖率上报、APK 分发。
- **Nightly Workflow**：定时触发（如每天凌晨 2 点），运行全量 instrumentation 测试、性能基准测试、安全扫描。
- **Release Workflow**：手动触发或基于 tag 触发，执行 Release 构建、签名、AAB 生成、Google Play 上传。

---

## 核心概念二：Gradle 缓存与构建加速

### 2.1 缓存策略

Gradle 构建的耗时主要集中在依赖下载和任务执行。通过以下策略可将构建时间从 10 分钟以上压缩到 2-3 分钟：

- **Wrapper 缓存**：缓存 `~/.gradle/wrapper`，避免每次下载 Gradle 发行包。
- **依赖缓存**：缓存 `~/.gradle/caches`，包含所有 Maven/Gradle 依赖的 jar/aar。
- **Build Cache**：启用 Gradle Build Cache（`org.gradle.caching=true`），缓存任务输出。
- **Android Build Cache**：缓存 `~/.android/build-cache`（旧版）或 Gradle build cache（新版 Android Gradle Plugin 已统一）。
- **Configuration Cache**：在 Gradle 7.0+ 中启用 `org.gradle.configuration-cache=true`，缓存配置阶段结果。

### 2.2 GitHub Actions 缓存示例

```yaml
- uses: actions/cache@v4
  with:
    path: |
      ~/.gradle/caches
      ~/.gradle/wrapper
      ~/.android/build-cache
    key: ${{ runner.os }}-gradle-${{ hashFiles('**/*.gradle*', '**/gradle-wrapper.properties') }}
    restore-keys: |
      ${{ runner.os }}-gradle-
```

---

## 核心概念三：质量门禁体系

### 3.1 Lint 门禁

Android Lint 能够检测出性能、安全、可用性、版本兼容性等多类问题。质量门禁要求：

- **零致命错误（Fatal）**：任何 fatal 级别的 Lint 错误必须阻断合并。
- **警告数不增加**：通过基线（baseline）机制管理历史遗留警告，新代码不得引入新的警告。
- **自定义规则**：针对项目特点编写自定义 Lint 规则（如禁止直接调用 `Toast.makeText`，必须使用封装类）。

### 3.2 单元测试门禁

- **通过率 100%**：任何失败的单元测试必须阻断合并。
- **覆盖率阈值**：使用 JaCoCo 生成覆盖率报告，设定行覆盖率（Line Coverage）和分支覆盖率（Branch Coverage）阈值，如 60% 或 70%。

### 3.3 SonarQube 质量门禁（可选）

SonarQube 提供代码异味（Code Smell）、漏洞（Vulnerability）、重复率（Duplication）等维度的量化评分。可配置：

- 新增代码覆盖率 >= 60%
- 新增代码无严重/阻断级问题
- 技术债务比率 < 5%

---

## 核心概念四：自动分发与上架

### 4.1 Debug APK 自动分发

测试团队需要快速获取最新构建的 APK。常用方案：

- **Firebase App Distribution**：Google 官方方案，支持邮件邀请、版本管理、崩溃收集。
- **蒲公英 / Fir.im**：国内常用的内测分发平台，支持二维码下载、版本历史、下载统计。
- **企业自研平台**：通过 CI 调用内部 API 上传 APK 并推送企业微信/钉钉通知。

### 4.2 Release AAB 上架

Google Play 要求上传 AAB（Android App Bundle）而非 APK。CI 中可使用 `gradle-play-publisher` 插件或 Fastlane 实现自动上传：

```groovy
plugins {
    id 'com.github.triplet.play' version '3.8.4'
}
```

---

## 源码分析/实战分析

### GitHub Actions Runner 执行模型

GitHub Actions 采用事件驱动模型。当 `on.push` 或 `on.pull_request` 事件发生时，GitHub 调度一个虚拟机（Runner）执行 workflow。每个 job 在独立的 Runner 上运行，job 之间通过 `needs` 声明依赖关系。`actions/cache` 通过 REST API 将压缩后的缓存文件上传到 GitHub 的缓存服务，key 匹配成功后下载并解压到指定路径。

### Gradle Daemon 在 CI 中的行为

Gradle Daemon 是一个后台进程，用于加速后续构建。但在 CI 环境中，Runner 通常是临时的，Daemon 的复用价值有限，反而可能因进程残留导致构建不稳定。因此建议在 CI 中禁用 Daemon：

```bash
./gradlew --no-daemon lintDebug testDebugUnitTest assembleDebug
```

---

## 最佳实践

1. **密钥绝不入仓**：签名密码、Firebase Token、API Key 必须通过 GitHub Secrets、环境变量或外部密钥管理服务注入。
2. **Lint 基线渐进式治理**：首次接入 Lint 时生成 `lint-baseline.xml`，后续新代码不得突破基线。
3. **CI 构建与本地构建一致性**：CI 使用的 Gradle 版本、JDK 版本、SDK 版本必须与本地开发环境保持一致，避免"在我机器上能跑"。
4. **产物保留策略**：APK/AAB 和测试报告至少保留 30 天，便于后续追溯和问题定位。
5. **构建失败快速反馈**：将耗时短的检查（Lint、Unit Test）放在前面，耗时长的检查（Instrumentation Test）放在后面或夜间运行。
6. **并行化任务**：将 Lint、Unit Test、Debug Build 拆分为独立的 job 并行执行，进一步缩短总耗时。
7. **监控构建耗时趋势**：记录每次 CI 构建的耗时，绘制趋势图，及时发现构建退化。

---

## 常见坑点

1. **未缓存 Gradle wrapper**：每次构建都重新下载 Gradle，导致 CI 时间增加 1-2 分钟。
2. **在 PR workflow 中运行 instrumentation test**：模拟器启动和测试执行通常需要 15-30 分钟，严重拖慢 PR 合并效率。
3. **Lint 警告未分类处理**：历史遗留的大量警告导致新警告被淹没，开发者逐渐无视 Lint 报告。
4. **JaCoCo 报告未排除 generated 目录**：DataBinding、Room、Hilt 生成的代码会严重拉低覆盖率，需配置排除规则。
5. **Firebase App Distribution 的 group 配置错误**：未正确配置测试人员组，导致上传成功但测试人员收不到邮件通知。
6. **Release keystore 密码硬编码在 build.gradle**：密码随代码提交到仓库，存在严重安全隐患。
7. **CI 中未配置 `ANDROID_HOME` 或 `ANDROID_SDK_ROOT`**：导致 `sdkmanager` 或 Gradle 无法找到 SDK 路径，构建失败。

---

## 知识延伸

- **Bazel / Buck 构建系统**：对于超大型项目（如 Facebook、Uber），Gradle 的构建速度可能成为瓶颈，可探索 Bazel 的增量构建和远程缓存能力。
- **自托管 Runner**：GitHub 提供免费的公共 Runner，但对于私有仓库或需要特定硬件（如 Mac 用于 iOS 构建）的场景，可配置自托管 Runner。
- **SLSA 供应链安全**：CI/CD 流水线本身也是供应链攻击的目标，了解 SLSA（Supply-chain Levels for Software Artifacts）框架，通过签名、溯源、隔离提升构建安全性。
