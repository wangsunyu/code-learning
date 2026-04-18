# 第四十四日课后习题 —— CI/CD 实践

## 习题一：编码题 —— GitHub Actions 工作流设计（25 分）

你负责为一个 Android 新闻客户端配置 GitHub Actions CI。要求写出完整的 `.github/workflows/android-ci.yml`，满足以下条件：

1. 触发条件：对 `main` 分支的 `push` 和 `pull_request` 均触发。
2. 运行环境：`ubuntu-latest`，JDK 17（Temurin 发行版）。
3. 使用 `gradle/actions/setup-gradle@v3` 自动缓存 Gradle 依赖。
4. 执行 `ktlintCheck`、`lintDebug`、`testDebugUnitTest`，这三步必须在签名打包之前完成。
5. 仅在 `main` 分支 push 时，解码 base64 编码的 release keystore，构建 signed release AAB，并将 AAB 作为 artifact 上传（保留 7 天）。
6. 构建完成后删除临时 keystore 文件。

请写出完整 YAML，并解释：为何使用 `if: github.ref == 'refs/heads/main'` 限制签名步骤？如果去掉这个条件会有什么安全风险？

## 习题二：编码题 —— Jenkins Declarative Pipeline（20 分）

你的团队使用 Jenkins 搭建私有 CI 环境。请写出完整的 `Jenkinsfile`，满足：

1. 使用 Docker Agent，镜像为 `android-sdk:34-jdk17`，并将 Gradle 缓存目录挂载为持久化卷。
2. 包含五个 stage：`Checkout`、`Build & Unit Test`、`Static Analysis`、`Sign & Package`、`Distribute`。
3. `Sign & Package` 阶段使用 Jenkins Credentials 读取 release keystore 文件和密码字符串。
4. `Distribute` 阶段模拟调用 Firebase App Distribution CLI 上传 APK（用 `echo` 模拟即可）。
5. 构建失败时发送 Slack 通知（用 `echo` 模拟）；无论成败，均归档 APK 和 Lint HTML 报告。

请写出完整 `Jenkinsfile`，并比较 Docker Agent 与 GitHub Actions 的 `ubuntu-latest` 在环境一致性和缓存策略上的差异。

## 习题三：编码题 —— Gradle 版本注入脚本（20 分）

请用 Kotlin DSL 写一个可复用的 Gradle 脚本（如 `version-injection.gradle.kts`），实现以下功能：

1. `versionCode` 从环境变量 `CI_RUN_NUMBER` 读取，若不存在则回退到 `1`。
2. `versionName` 通过执行 `git describe --tags --always` 获取，若 Git 不可用则回退到 `"0.0.0-local"`。
3. 在 `defaultConfig` 中同时注入两个 `buildConfigField`：`GIT_SHA`（当前提交 SHA）和 `CI_RUN`（CI 运行号或 `"local"`）。
4. 将该脚本应用到 `app/build.gradle.kts` 中（写出 `apply(from = ...)` 或 `plugins` 方式）。

请写出完整脚本，并解释：为什么将版本号与 Git/CI 绑定，比手动维护 `versionName` 更有利于问题追溯？

## 习题四：源码阅读题 —— Gradle 缓存与 AGP 签名任务（20 分）

阅读 Gradle 源码 `org.gradle.cache.internal.DefaultCacheFactory` 和 AGP 源码 `com.android.build.gradle.internal.tasks.FinalizeBundleTask`（或相关类），回答：

1. Gradle 如何判断一个 transform output cache 条目是否仍然有效？请从 origin metadata 和文件校验两个角度说明。
2. 当 Gradle Daemon 异常退出时，为什么下一次构建可能会看到 "cache cleanup" 的警告日志？这个机制是为了防止什么问题？
3. AGP 的签名任务是如何处理 `-Pandroid.injected.signing.store.file` 这类 CI 注入参数的？请描述从命令行参数到最终 `jarsigner` 调用的简要链路。

## 习题五：场景思考题 —— CI 安全策略设计（15 分）

你是一家金融科技公司 Android 团队的负责人，应用涉及用户资金和敏感数据。请设计一份 CI 安全策略文档（300 字左右），必须覆盖以下四点：

1. Release keystore 的存储位置、访问权限、如何进入 CI 环境。
2. 如何确保 Debug keystore 永远不会被误用于 Release 构建。
3. 签名产物（APK/AAB）的保留期限、存储位置、过期清理机制。
4. 当线上出现崩溃时，你如何根据 APK 的 `versionName` 和 `BuildConfig.GIT_SHA` 在 5 分钟内定位到对应的源代码提交和 CI 构建记录。
