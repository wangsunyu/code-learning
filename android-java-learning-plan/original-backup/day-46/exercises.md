# 第四十六日课后习题 —— 代码质量、自定义 Lint 与 SonarQube

## 习题一：编码题 —— 自定义 Lint 规则（30 分）

你所在团队决定禁止使用 `android.util.Log`，统一迁移到 `Timber`。请从零编写一个自定义 Android Lint 规则，要求：

1. Detector 实现 `SourceCodeScanner`，匹配所有对 `android.util.Log` 的方法调用（`Log.d`、`Log.e`、`Log.i` 等）。
2. Issue 的 ID 为 `DirectLogUsage`，严重级别 `WARNING`，分类 `CORRECTNESS`。
3. 提供一个 `LintFix`，能够将 `Log.d(TAG, "msg")` 自动替换为 `Timber.d("msg")`（忽略 TAG 参数）。
4. 编写 `IssueRegistry` 并通过 SPI 注册。
5. 写出 `lint-rules` 模块的 `build.gradle.kts` 以及应用模块引入该规则的依赖配置。

请提交完整的 Kotlin 代码和 Gradle 配置。

## 习题二：编码题 —— SonarQube Gradle 配置（20 分）

你的团队正在将新闻客户端接入 SonarQube。请写出 `app/build.gradle.kts` 中的 SonarQube 配置块，要求：

1. 设置 `sonar.projectKey` 为 `com.example.news`，`sonar.host.url` 从环境变量 `SONAR_HOST_URL` 读取，默认值为 `http://localhost:9000`。
2. `sonar.sources` 指向 `src/main/java` 和 `src/main/res`。
3. `sonar.java.binaries` 指向正确的编译产物目录（如 `build/intermediates/javac/debug/classes`）。
4. 导入 Android Lint 报告 `build/reports/lint-results-debug.xml`。
5. 导入 JaCoCo 覆盖率报告 `build/reports/jacoco/jacocoDebugReport/jacocoDebugReport.xml`。
6. 确保 `sonarqube` 任务在执行前自动依赖 `lintDebug` 和 `jacocoDebugReport`。

## 习题三：源码阅读题 —— Lint Driver 与 UAST（20 分）

阅读 Android Lint 源码中的 `com.android.tools.lint.client.api.LintDriver` 和 `com.android.tools.lint.detector.api.Detector`，回答：

1. Lint Driver 如何决定某个 Detector 应该分析哪些文件？Detector 可以通过哪些方法声明自己的兴趣范围？
2. `getApplicableUastTypes()` 返回空列表时，Detector 还能接收到 AST 回调吗？如果 Detector 还想分析 XML 文件，它应该怎么做？
3. 为什么 Lint 使用 UAST 而不是直接使用 Java PSI 或 Kotlin PSI？请从跨语言复用和性能两个角度说明。

## 习题四：设计分析题 —— Code Review 清单（20 分）

假设你是 12 人 Android 团队的技术负责人。请设计一份 **不超过 10 条** 的 Code Review 清单，聚焦 Android 特有的高风险问题。每条必须满足：

1. 具体可执行（reviewer 能在 diff 中直接检查）。
2. 附带一句 "Why" 解释（不超过 30 字）。
3. 覆盖以下至少 4 个领域：生命周期安全、主线程安全、空安全、资源泄漏、权限处理、配置变更、R8/ProGuard 安全。

请用中文列出清单，并说明你会如何向团队推广和执行这份清单。

## 习题五：场景思考题 —— Lint 规则与 Baseline 的平衡（10 分）

你接手了一个已有 3 年历史的 Android 项目，首次运行 Lint 时报告了 800+ 条警告。团队希望在 2 周内将 Lint 接入 CI，但不可能在 2 周内修复所有历史问题。

请设计一个分阶段落地策略：
1. 如何处理这 800+ 条历史警告，使 CI 不会因为它们而失败？
2. 如何确保新增代码不再引入新的 Lint 警告？
3. 如何在后续 3 个月内逐步消减 baseline 中的历史问题？
