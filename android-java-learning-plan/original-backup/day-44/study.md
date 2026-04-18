# 第四十四天：CI/CD 实践 — GitHub Actions / Jenkins 自动构建、签名、分发

## 学习目标

1. 掌握为 Android 项目设计完整 CI/CD 流水线的能力，覆盖环境准备、构建、测试、静态分析、签名、分发五大阶段。
2. 深入理解 GitHub Actions 的 YAML 语法、矩阵构建、缓存策略、Secret 注入与条件执行。
3. 掌握 Jenkins Declarative Pipeline 的语法结构、Docker Agent、凭证管理与产物归档。
4. 理解 Gradle 缓存机制（Wrapper Cache、Dependency Cache、Build Cache）在 CI 环境中的优化策略。
5. 通过源码分析解释 Android Gradle Plugin 的签名任务注入逻辑、Gradle Cache 校验机制与产物保留策略。

## 核心概念

### 一、CI/CD 流水线的五个标准阶段

一个成熟的 Android CI/CD 流水线应包含以下阶段，每个阶段遵循“快速失败（Fail Fast）”原则：

1. **环境准备**：安装 JDK、Android SDK、NDK，配置环境变量（`ANDROID_HOME`、`JAVA_HOME`）。
2. **构建与单元测试**：编译 Debug APK/AAB，运行 JVM 单元测试（`testDebugUnitTest`）和 Lint 检查。
3. **静态分析**：运行 ktlint、Detekt、SonarQube 或自定义 Lint 规则，确保代码质量。
4. **签名与打包**：仅在主分支或 Tag 触发时，解码 release keystore，构建并签名 Release APK/AAB。
5. **分发**：将签名产物上传至 Firebase App Distribution、内部测试平台或应用商店。

### 二、GitHub Actions 深度实践

#### 2.1 工作流结构与触发条件

GitHub Actions 使用 YAML 定义工作流，存放在 `.github/workflows/` 目录。触发条件包括 `push`、`pull_request`、`schedule`（定时）、`workflow_dispatch`（手动）。

```yaml
on:
  push:
    branches: [main]
  pull_request:
    branches: [main]
```

#### 2.2 缓存策略

使用 `gradle/actions/setup-gradle@v3` 可以自动缓存 Gradle Wrapper 和依赖缓存。对于更细粒度的控制，可以手动配置 `actions/cache`：

```yaml
- uses: actions/cache@v4
  with:
    path: |
      ~/.gradle/caches
      ~/.gradle/wrapper
    key: ${{ runner.os }}-gradle-${{ hashFiles('**/*.gradle*', '**/gradle-wrapper.properties') }}
    restore-keys: |
      ${{ runner.os }}-gradle-
```

缓存键的设计至关重要：应包含 `gradle-wrapper.properties` 的哈希和 `build.gradle` 文件的哈希，以确保依赖变更时自动失效缓存。

#### 2.3 Secret 安全与签名注入

永远不要将 keystore 或密码提交到仓库。GitHub Secrets 支持 Repository Secrets 和 Environment Secrets。在 CI 中，通常将 keystore 进行 base64 编码后存入 Secret，工作流中解码为临时文件：

```yaml
- run: echo "${{ secrets.KEYSTORE_B64 }}" | base64 -d > release.keystore
- run: ./gradlew bundleRelease
  env:
    KEYSTORE_PATH: release.keystore
    KEYSTORE_PASSWORD: ${{ secrets.KEYSTORE_PASSWORD }}
```

构建完成后必须删除临时 keystore 文件，防止留在 runner 工作区中。

### 三、Jenkins Declarative Pipeline 深度实践

#### 3.1 基本结构

Jenkins Pipeline 使用 Groovy 编写，Declarative 语法更适合 CI/CD 场景：

```groovy
pipeline {
    agent { docker { image 'android-sdk:34-jdk17' } }
    stages {
        stage('Build & Test') {
            steps {
                sh './gradlew assembleDebug testDebugUnitTest'
            }
        }
    }
    post {
        always {
            archiveArtifacts artifacts: 'app/build/outputs/apk/**/*.apk'
        }
    }
}
```

#### 3.2 Docker Agent 与持久化缓存

使用 Docker Agent 可以确保每次构建环境一致。为了加速构建，可以将 Gradle 缓存目录挂载为持久化卷：

```groovy
agent {
    docker {
        image 'android-sdk:34-jdk17'
        args '-v gradle-cache:/root/.gradle/caches'
    }
}
```

相比 GitHub Actions 的 tarball 缓存，Jenkins 的持久化卷支持增量更新，缓存命中率更高，但需要自行维护基础设施。

#### 3.3 凭证管理与签名

Jenkins 的 `withCredentials` 步骤支持文件型凭证（keystore）和字符串型凭证（密码）：

```groovy
withCredentials([
    file(credentialsId: 'release-keystore', variable: 'KS'),
    string(credentialsId: 'keystore-password', variable: 'KSP')
]) {
    sh './gradlew assembleRelease -Pandroid.injected.signing.store.file=$KS -Pandroid.injected.signing.store.password=$KSP'
}
```

### 四、Gradle 版本注入与可追溯性

在 CI 中，版本号（`versionCode` 和 `versionName`）应从环境变量或 Git 标签自动生成，确保每个产物都可追溯到具体的代码提交：

```kotlin
val versionCode = System.getenv("CI_RUN_NUMBER")?.toIntOrNull() ?: 1
val versionName = providers.exec {
    commandLine("git", "describe", "--tags", "--always")
}.standardOutput.asText.get().trim()

android {
    defaultConfig {
        this.versionCode = versionCode
        this.versionName = versionName
        buildConfigField("String", "GIT_SHA", "\"${gitSha()}\"")
        buildConfigField("String", "CI_RUN", "\"${System.getenv("CI_RUN_NUMBER") ?: "local"}\"")
    }
}
```

### 五、Firebase App Distribution 与内测分发

Firebase App Distribution（FAD）允许快速将 APK/AAB 分发给测试人员，无需 Play Store 审核。可以通过 Gradle 插件或 CLI 上传：

```bash
firebase appdistribution:distribute app/build/outputs/apk/release/app-release.apk \
  --app 1:1234567890:android:abc123 \
  --groups "qa-team,stakeholders" \
  --release-notes-file RELEASE_NOTES.txt
```

## 源码分析

### Android Gradle Plugin 签名任务注入

在 `com.android.build.gradle.internal.tasks.FinalizeBundleTask` 和 `SigningConfig` 中，AGP 的签名逻辑被延迟到最终打包任务执行。当 CI 通过 `-Pandroid.injected.signing.store.file` 传递参数时，AGP 在配置阶段将这些属性注入到 `SigningConfig` 中：

```java
// 简化逻辑
String storeFile = project.findProperty("android.injected.signing.store.file");
if (storeFile != null) {
    signingConfig.storeFile = new File(storeFile);
}
```

这种方式避免了在 `build.gradle` 中硬编码签名文件路径，提升了安全性。

### Gradle Cache 校验机制

在 `org.gradle.cache.internal.DefaultCacheFactory` 中，Gradle 通过以下机制验证缓存条目是否有效：
1. **Origin Metadata**：记录缓存条目的创建时间、构建调用 ID、任务输入哈希。
2. **文件校验**：通过 CRC32 或 SHA-256 校验缓存文件内容是否完整。
3. **时间戳比对**：如果缓存条目的依赖文件（如 `build.gradle`）发生变更，时间戳不匹配会触发缓存失效。

当 Gradle Daemon 异常退出时，缓存的锁文件可能未被释放，下一次构建会触发 `cache cleanup` 警告。这是 Gradle 的安全机制，用于防止损坏的缓存被使用。

## 最佳实践

1. **Fail Fast 原则**：在流水线最前面运行 Lint 和单元测试，只有它们通过后才执行耗时更长的构建和签名任务。
2. **积极使用缓存**：缓存 Gradle Wrapper、依赖缓存和 Build Cache。缓存命中可以将构建时间从 10 分钟缩短到 2 分钟。
3. **分支隔离策略**：Debug 流水线在每次 PR 时触发；Release 流水线仅在 `main` 分支或 Tag 推送时触发，减少签名密钥的暴露面。
4. **版本号来自版本控制**：使用 Git 标签和 CI 运行号生成 `versionName` 和 `versionCode`，确保任何产物都可以追溯到源代码。
5. **失败通知与日志链接**：当 CI 失败时，通过 Slack/Teams/钉钉发送通知，并附带直接链接到失败日志的 URL，缩短问题定位时间。
6. **定期清理旧产物**：Debug 构建的 APK/AAB 保留 7-14 天即可；Release 构建保留 30-90 天，超期自动删除以节省存储成本。
7. **分离 Debug 与 Release Keystore**：Debug 签名密钥可以公开或存储在仓库中（Android 默认行为），但 Release 密钥必须存储在专用的 Secret Manager 或 HSM 中。
8. **使用 Gradle Configuration Cache**：在 Gradle 7.0+ 中启用 `org.gradle.configuration-cache=true`，可以跳过配置阶段，进一步加速 CI 构建。

## 常见坑点

1. **在 `build.gradle` 中硬编码密钥**：即使包裹在 `if (System.getenv(...))` 中，也极易因误操作提交到仓库。应始终使用 CI 注入的 Gradle 属性。
2. **每次 PR 都运行 Instrumentation Test**： emulator 测试通常耗时 20 分钟以上，会严重拖慢 PR 合并速度。应将其移到 nightly build 中。
3. **不设置产物保留策略**：默认 GitHub Artifact 保留 90 天，对于每天产生数十个 Debug 构建的项目，存储成本会迅速增长。
4. **Debug 与 Release 使用同一密钥**：Debug 密钥可能泄露到公开的 CI 日志中，一旦被滥用，攻击者可以用同一密钥签名恶意 APK。
5. **忽略 Lint Baseline 的增长**：如果 CI 中的 Lint 检查总是通过，但 baseline 文件已经膨胀到数千行，说明 Lint 失去了代码质量守门员的作用。应执行“零新增警告”策略。
6. **未清理解码后的 keystore 文件**：GitHub Actions 的 runner 是多租户共享的，如果构建结束后不 `rm` 临时 keystore，可能被后续任务读取。
7. **Gradle Daemon 在 CI 中未正确关闭**：某些 CI 环境不支持常驻 Daemon，应在 CI 中设置 `org.gradle.daemon=false`，避免构建结束后 Daemon 进程残留导致缓存锁定。

## 知识延伸

1. **自托管 Runner 与云 Runner 的权衡**：GitHub Actions 的 `ubuntu-latest` 是免费的云 Runner，但构建大型 Android 项目时可能内存和 CPU 不足。自托管 Runner 可以使用更高配置的机器，并挂载本地 Gradle 缓存，但需要自行维护安全和更新。
2. **Artifact Registry 与 Maven 私服**：除了 Firebase App Distribution，企业级团队通常还会搭建 Nexus 或 Artifactory 作为 AAR/JAR 的私服仓库。CI 流水线可以将模块 AAR 自动上传至私服，供其他团队消费。
3. **SLSA 供应链安全框架**：SLSA（Supply-chain Levels for Software Artifacts）是一套用于保障软件供应链安全的框架。在 Android CI 中，可以通过签名构建产物、记录构建 provenance（来源元数据）、限制 CI 权限等方式逐步达到 SLSA Level 3。
4. **蓝绿发布与灰度分发**：对于日活千万级应用，CI/CD 的终点不仅是生成 APK，还包括将 APK 按百分比灰度推送到线上用户。Google Play 的 Staged Rollout 和国内厂商的应用商店都支持这一能力。
5. **基础设施即代码（IaC）**：Jenkins 的 Job 配置、GitHub Actions 的 Runner 池、SonarQube 的项目配置等，都可以通过 Terraform、Ansible 或 Pulumi 进行代码化管理，确保 CI/CD 基础设施的可复现性和可审计性。
