# 第四十九天 课后练习

## 练习 1：编码题 — 编写完整的多环境 GitHub Actions Workflow

你所在的新闻客户端项目需要为 Android 工程配置 CI/CD。请编写一套完整的 GitHub Actions workflow 文件（可拆分为多个 yml），满足以下场景：
- 场景 A：开发者提交 Pull Request 时，触发快速检查流水线，包含 Lint、单元测试、Debug APK 构建，要求总耗时控制在 5 分钟以内。
- 场景 B：代码合并到 `main` 分支后，触发完整流水线，除场景 A 的任务外，还需生成 JaCoCo 覆盖率报告并上传到 Codecov，同时将 Debug APK 自动分发到 Firebase App Distribution。
- 场景 C：每晚 02:00 定时触发 Nightly 构建，运行全量 instrumentation 测试（使用 Android 模拟器 action），并将测试报告归档为 artifact。

要求：
1. 必须配置 Gradle 缓存（wrapper + caches + build-cache）。
2. 必须使用 GitHub Secrets 注入 Firebase Token，不得在文件中硬编码任何密钥。
3. Lint 失败时必须阻断后续步骤的执行。

---

## 练习 2：源码阅读题 — Gradle Daemon 与 CI 构建稳定性

阅读 Gradle 官方文档或源码中关于 Gradle Daemon 的章节，回答以下问题：
1. Gradle Daemon 的设计初衷是什么？它通过哪些机制加速本地构建？
2. 为什么在 CI/CD 环境中通常建议关闭 Daemon（`--no-daemon`）？如果不关闭，可能会引发哪些稳定性问题？
3. Gradle 的 Configuration Cache 与 Build Cache 分别缓存了什么？在 CI 中开启它们各自有哪些收益和潜在风险？

---

## 练习 3：设计分析题 — 质量门禁策略设计

假设你是一家中型互联网公司的 Android 技术负责人，团队有 15 名 Android 开发。你计划为新闻客户端项目引入 SonarQube 质量门禁。请设计一份质量门禁策略文档，包含：
1. 门禁指标：至少包含 4 个可量化的指标（如覆盖率、重复率、漏洞数、技术债务）。
2. 渐进式落地计划：考虑到历史代码债务较重，说明如何分阶段推进，避免一次性阻断所有开发。
3. 冲突解决机制：当某条 PR 因门禁失败被阻断时，什么情况下允许"绕过门禁"合并？需要谁审批？

---

## 练习 4：场景思考题 — CI 构建耗时异常排查

某周一早晨，团队发现 CI 构建时间从原来的 4 分钟突然暴涨到 18 分钟。经过初步排查，发现 Gradle 缓存命中正常，网络连接正常，代码变更量也不大。请分析可能导致构建时间暴涨的 5 个原因，并给出对应的排查命令或方法。

---

## 练习 5：项目实战题 — 为新闻客户端配置完整的发布流水线

基于 Day 49 的学习内容，为新闻客户端项目配置一条从代码提交到应用商店上架的完整流水线。要求：
1. 画出流水线的阶段图（可用文字描述或 Mermaid 语法）。
2. 说明每个阶段的输入、输出、关键工具/命令。
3. 针对 Release 构建，说明签名配置、ProGuard mapping 归档、版本号自动递增的实现方案。
4. 说明如何确保 CI 生成的 Release AAB 与本地手动构建的 AAB 在内容上一致（可复现构建）。

---

## 练习 6：编码题 — JaCoCo 覆盖率配置与排除规则

项目中使用了 Room、Hilt 和 DataBinding，生成的代码会严重拉低覆盖率。请编写一段 Gradle 配置（Groovy 或 Kotlin DSL），实现：
1. 生成 Debug 构建的 JaCoCo 覆盖率报告。
2. 排除所有 generated 目录、`*Binding*` 类、`Dagger*` 类、`Hilt_*` 类、`Room*` 类。
3. 设定行覆盖率（line coverage）阈值为 60%，分支覆盖率（branch coverage）阈值为 50%，未达标时阻断构建。

---

## 练习 7：场景思考题 — CI 安全与密钥管理

你的团队目前将 Firebase 服务账号的 JSON 密钥和 release keystore 密码存储在 GitHub Secrets 中。请回答：
1. GitHub Secrets 的加密和访问控制机制是怎样的？哪些角色可以读取 Secrets 的值？
2. 除了 GitHub Secrets，还有哪些更专业的密钥管理方案（如 AWS KMS、HashiCorp Vault、Google Cloud KMS）？它们相比 GitHub Secrets 的优势是什么？
3. 如果一名离职员工曾经拥有仓库的写权限，他需要采取哪些措施才能窃取 Secrets 的值？团队应如何防范？
