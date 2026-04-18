# 第四十四日习题逐题讲解与评分标准

## 评分标准（总分 100 分）

| 评分维度 | 权重 | 说明 |
|---------|------|------|
| GitHub Actions 工作流正确性 | 25% | 触发条件、缓存、条件签名、artifact 上传、keystore 清理均正确 |
| Jenkins Pipeline 结构完整性 | 20% | 阶段划分合理、凭证使用规范、产物归档与失败通知到位 |
| Gradle 版本注入脚本 | 20% | 环境变量读取、Git 回退、BuildConfig 注入、脚本应用方式正确 |
| 源码分析深度 | 20% | 缓存校验、cache cleanup、AGP 签名注入链路的解释符合源码逻辑 |
| CI 安全策略设计 | 15% | 覆盖 keystore、debug/release 隔离、保留策略、追溯机制，表述清晰 |

## 习题一参考答案

### 完整 YAML

```yaml
name: Android CI

on:
  push:
    branches: [main]
  pull_request:
    branches: [main]

jobs:
  build-and-test:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: '17'

      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v3

      - name: Run static analysis and unit tests
        run: ./gradlew ktlintCheck lintDebug testDebugUnitTest

      - name: Decode release keystore
        if: github.ref == 'refs/heads/main'
        run: |
          echo "${{ secrets.KEYSTORE_B64 }}" | base64 -d > ${{ github.workspace }}/release.keystore

      - name: Build signed release AAB
        if: github.ref == 'refs/heads/main'
        run: ./gradlew bundleRelease
        env:
          KEYSTORE_PATH: ${{ github.workspace }}/release.keystore
          KEYSTORE_PASSWORD: ${{ secrets.KEYSTORE_PASSWORD }}
          KEY_ALIAS: ${{ secrets.KEY_ALIAS }}
          KEY_PASSWORD: ${{ secrets.KEY_PASSWORD }}

      - name: Upload release AAB artifact
        if: github.ref == 'refs/heads/main'
        uses: actions/upload-artifact@v4
        with:
          name: release-aab
          path: app/build/outputs/bundle/release/*.aab
          retention-days: 7

      - name: Clean up keystore
        if: github.ref == 'refs/heads/main'
        run: rm -f ${{ github.workspace }}/release.keystore
```

### 为何限制签名步骤
`if: github.ref == 'refs/heads/main'` 确保签名操作仅在 `main` 分支的 push 事件上执行，而不会在 PR 中执行。原因如下：
- **减少密钥暴露面**：PR 可能来自外部贡献者（fork）或不可信分支，如果在 PR 中解码 keystore，密钥有被泄露的风险。
- **防止资源浪费**：Release 构建和签名耗时较长，PR 阶段只需验证代码正确性即可，无需生成 release 产物。
- **安全合规**：许多企业的安全审计要求 release 签名只能在受控的主分支上进行。

### 常见错误提醒
- 忘记在 `upload-artifact` 中设置 `retention-days`，导致默认 90 天保留，浪费存储。
- 在 PR 中执行签名步骤，导致 secrets 无法读取（GitHub 默认不会将 secrets 暴露给 fork 仓库的 PR）。
- 构建完成后未删除 keystore，导致临时文件留在 runner 工作区。

## 习题二参考答案

### 完整 Jenkinsfile

```groovy
pipeline {
    agent {
        docker {
            image 'android-sdk:34-jdk17'
            args '-v gradle-cache:/root/.gradle/caches'
        }
    }
    options {
        buildDiscarder(logRotator(numToKeepStr: '20'))
    }
    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }
        stage('Build & Unit Test') {
            steps {
                sh './gradlew assembleDebug testDebugUnitTest'
            }
        }
        stage('Static Analysis') {
            steps {
                sh './gradlew lintDebug'
            }
        }
        stage('Sign & Package') {
            steps {
                withCredentials([
                    file(credentialsId: 'release-keystore', variable: 'KEYSTORE_FILE'),
                    string(credentialsId: 'keystore-password', variable: 'KEYSTORE_PASSWORD'),
                    string(credentialsId: 'key-alias', variable: 'KEY_ALIAS'),
                    string(credentialsId: 'key-password', variable: 'KEY_PASSWORD')
                ]) {
                    sh '''
                        ./gradlew assembleRelease \
                            -Pandroid.injected.signing.store.file=$KEYSTORE_FILE \
                            -Pandroid.injected.signing.store.password=$KEYSTORE_PASSWORD \
                            -Pandroid.injected.signing.key.alias=$KEY_ALIAS \
                            -Pandroid.injected.signing.key.password=$KEY_PASSWORD
                    '''
                }
            }
        }
        stage('Distribute') {
            steps {
                echo 'firebase appdistribution:distribute app/build/outputs/apk/release/app-release.apk --groups qa-team'
            }
        }
    }
    post {
        always {
            archiveArtifacts artifacts: 'app/build/outputs/apk/**/*.apk,**/lint-results-*.html', allowEmptyArchive: true
        }
        failure {
            echo 'Notify Slack: Build failed. See logs for details.'
        }
    }
}
```

### Docker Agent 与 GitHub Actions 的差异
- **环境一致性**：Docker Agent 使用预构建的镜像，确保每次构建环境完全一致；GitHub Actions 的 `ubuntu-latest` 也是标准化环境，但可能需要每次安装 Android SDK，除非使用预配置 Action。
- **缓存策略**：Jenkins 的 `-v gradle-cache:/root/.gradle/caches` 是持久化卷挂载，支持增量更新，缓存命中率高；GitHub Actions 的 `actions/cache` 是将缓存打包为 tarball 上传/下载，跨 runner 时可能失效，且大缓存 tarball 的解压耗时较长。

### 常见错误提醒
- `withCredentials` 中的变量名与 shell 脚本中的引用不一致。
- `archiveArtifacts` 的路径写错，导致构建成功后找不到产物。
- Docker Agent 未挂载 Gradle 缓存卷，导致每次构建都重新下载依赖。

## 习题三参考答案

### 完整脚本

```kotlin
// version-injection.gradle.kts
import java.io.ByteArrayOutputStream

val ciRunNumber = System.getenv("CI_RUN_NUMBER")?.toIntOrNull()
val versionCode = ciRunNumber ?: 1

val versionName = try {
    val stdout = ByteArrayOutputStream()
    exec {
        commandLine("git", "describe", "--tags", "--always")
        standardOutput = stdout
    }
    stdout.toString().trim()
} catch (_: Exception) {
    "0.0.0-local"
}

fun gitSha(): String {
    return try {
        val stdout = ByteArrayOutputStream()
        exec {
            commandLine("git", "rev-parse", "HEAD")
            standardOutput = stdout
        }
        stdout.toString().trim()
    } catch (_: Exception) {
        "unknown"
    }
}

android {
    defaultConfig {
        this.versionCode = versionCode
        this.versionName = versionName
        buildConfigField("String", "GIT_SHA", "\"${gitSha()}\"")
        buildConfigField("String", "CI_RUN", "\"${System.getenv("CI_RUN_NUMBER") ?: "local"}\"")
    }
}
```

### 应用方式
在 `app/build.gradle.kts` 中添加：

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

apply(from = "version-injection.gradle.kts")

android {
    namespace = "com.example.news"
    compileSdk = 34
    // ...
}
```

### 为何绑定 Git/CI
将 `versionName` 与 Git 标签绑定、`versionCode` 与 CI 运行号绑定，可以确保：
- **唯一可追溯性**：任何一个 APK 的 `versionName` 都直接对应一个 Git 标签或提交，`GIT_SHA` 更是精确到单个 commit。
- **快速问题定位**：线上崩溃时，根据 `versionName` 和 `GIT_SHA` 可以在版本控制系统中秒级定位源代码；根据 `CI_RUN` 可以在 CI 平台中找到对应的构建日志和产物。
- **避免人为错误**：手动维护版本号容易出错（如忘记升级、重复版本号），自动化注入消除了这一风险。

### 常见错误提醒
- 使用 `System.getenv("CI_RUN_NUMBER")` 时未做 null 处理，导致本地构建失败。
- `git describe --tags --always` 在 shallow clone 的 CI 环境中可能失败，应确保 CI 配置为 full clone 或设置 `fetch-depth: 0`。

## 习题四参考答案

### Gradle Cache 校验机制
1. **Origin Metadata**：Gradle 在写入缓存条目时，会记录创建该条目的构建调用 ID、任务输入哈希、依赖版本等信息。下次读取时，Gradle 会比对当前任务的输入哈希与缓存中的 origin metadata 是否一致。如果不一致，缓存条目失效。
2. **文件校验**：Gradle 还会对缓存文件本身进行 CRC32 或 SHA 校验，确保文件在磁盘上未被损坏或篡改。

### Cache Cleanup 警告的原因
当 Gradle Daemon 异常退出（如被系统 kill、OOM 崩溃）时，缓存目录的锁文件（lock file）可能未被正常释放。下一次 Gradle 启动时，会检测到残留的锁文件，触发 `cache cleanup` 警告并自动清理可能损坏的缓存条目。这一机制是为了防止：
- 损坏的缓存被后续构建误用，导致编译产物异常。
- 锁文件永久占用缓存目录，阻止其他 Gradle 进程正常写入。

### AGP 签名注入链路
1. CI 通过命令行传递 `-Pandroid.injected.signing.store.file=/path/to/keystore`。
2. AGP 在配置阶段读取该 Gradle 属性（`project.findProperty(...)`）。
3. AGP 将属性值注入到 `SigningConfig` 对象中（覆盖 `build.gradle` 中的默认值或 null 值）。
4. 在 `FinalizeBundleTask` 或 `PackageApplication` 任务执行时，AGP 调用 `jarsigner` 或 `apksigner`，将 `SigningConfig` 中的 keystore 路径、密码、别名传递给签名工具。
5. 签名完成后，生成 signed APK/AAB。

### 常见错误提醒
- 认为 `-P` 参数会在运行时动态注入，实际上它们是在 Gradle 配置阶段解析的。
- 在 `build.gradle` 中同时硬编码了 `signingConfig`，导致 CI 注入的参数被覆盖。

## 习题五参考答案

### CI 安全策略文档

**1. Release Keystore 管理**
Release keystore 存储在公司内部的 HashiCorp Vault 中，仅限安全团队和 Android 技术负责人访问。CI 构建时，由 Vault 自动将 base64 编码的 keystore 注入为 GitHub Secret / Jenkins Credential，构建结束后临时文件立即删除。任何人对 keystore 的访问都会被 Vault 审计日志记录。

**2. Debug/Release 签名隔离**
在 `build.gradle` 中，Release 构建的 `signingConfig` 必须显式指向 release 配置。CI Pipeline 中，Release 签名步骤仅在 `main` 分支触发，且通过环境变量注入。Debug keystore 使用 Android 默认的 `~/.android/debug.keystore`，任何尝试在 Release 构建中使用 Debug keystore 的行为都会因环境变量缺失而构建失败。

**3. 产物保留与清理**
Debug APK/AAB 上传至内部 Artifact Registry，保留 14 天后自动清理。Release 签名产物保留 90 天，并同步上传至异地备份存储。超过保留期的产物由定时任务自动删除，以符合数据最小化原则。

**4. 线上问题追溯机制**
每个 Release APK 的 `versionName` 包含 Git 标签（如 `v2.3.1`），`BuildConfig.GIT_SHA` 包含精确的 40 位 commit SHA，`BuildConfig.CI_RUN` 包含 CI 构建编号。线上崩溃时，通过 `versionName` 定位到 Git 标签，通过 `GIT_SHA` 在 5 秒内定位到源代码提交，通过 `CI_RUN` 在 CI 平台中检索构建日志、Lint 报告、测试覆盖率报告和 mapping.txt。

### 常见错误提醒
- 将 keystore 存储在普通网盘或邮件中，缺乏访问审计。
- 未对 CI Secret 设置轮换策略，keystore 密码长期不变。
- 产物保留策略过于宽松，导致存储成本失控和合规风险。
