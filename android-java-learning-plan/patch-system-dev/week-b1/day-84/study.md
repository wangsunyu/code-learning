# day-84（周末）：项目 — 成功构建 E0YFL Debug APK

## 学习目标

1. 能够独立完成 E0YFL 渠道 Debug APK 的完整构建流程。
2. 能够排查并解决构建过程中遇到的常见错误（签名缺失、SO 库缺失、Gradle 版本不匹配等）。
3. 能够验证构建产物（APK 路径、文件大小、版本号）。

## 前置知识

- day-80 中学习的 Gradle 构建系统和 Flavor 机制。
- day-79 中了解的项目模块地图和构建命令。
- Android 开发环境配置（Android Studio、JDK、SDK、NDK）。

## 构建环境准备

### 1. 确认开发环境

在终端执行以下命令，确认环境就绪：

```bash
# Java 版本（推荐 JDK 11 或 17）
java -version

# Gradle 版本
./gradlew --version

# Android SDK 路径
echo $ANDROID_SDK_ROOT
echo $ANDROID_HOME
```

**环境要求**：

| 组件 | 推荐版本 | 说明 |
|------|---------|------|
| JDK | 11 或 17 | Gradle 8.x 兼容 |
| Android SDK | API 33+ | 以项目 build.gradle 为准 |
| Gradle | 8.x | 由项目 wrapper 自动管理 |
| NDK | 项目指定版本 | 如有 JNI 代码需要 |

### 2. 检查项目完整性

```bash
# 进入项目根目录
cd /path/to/aiuiassistant2.0

# 检查关键文件是否存在
ls -la settings.gradle.kts build.gradle.kts gradle.properties
ls -la SpeechHMI/build.gradle.kts
ls -la build-logic/convention/src/main/kotlin/com/iflytek/autofly/buildlogic/Variants.kt

# 检查签名密钥库是否存在（构建 Release 需要）
ls -la SpeechHMI/keystore/
```

### 3. 检查 SO 库和资源文件

```bash
# 检查 E0YFL 渠道的 SO 库
ls -la SpeechHMI/jniLibs/chery_mega_e0yfl_8295/arm64-v8a/

# 检查资源文件
ls -la Res/multi_res_temp/chery_mega_e0yfl_8295/
```

**注意**：如果 SO 库或资源文件缺失，首次构建时会尝试从远程下载。如果无法访问远程仓库，使用 `-PskipResDownload` 跳过。

## 构建步骤

### 步骤 1：同步项目

```bash
# 使用 Gradle wrapper 同步
./gradlew :SpeechHMI:dependencies --configuration chery_mega_e0yfl_8295DebugRuntimeClasspath
```

**目的**：验证所有模块依赖是否能正确解析，提前发现缺失的 AAR/JAR。

### 步骤 2：执行 Settings 校验

```bash
./gradlew :SpeechHMI:checkSettingsBeanConfig
```

**目的**：校验 `SettingsBean` 配置是否正确，这是项目特有的配置检查任务。

### 步骤 3：构建 E0YFL Debug APK

```bash
# 方式 A：带资源下载（需要网络权限和远程仓库访问）
./gradlew assembleChery_mega_e0yfl_8295Debug

# 方式 B：跳过资源下载（纯代码编译，推荐首次尝试）
./gradlew assembleChery_mega_e0yfl_8295Debug -PskipResDownload
```

**构建过程说明**：

1. `preBuild` 阶段：执行 `installGitHooks`，下载远程资源（如未跳过）。
2. `compileChery_mega_e0yfl_8295DebugJavaWithJavac`：编译 Java 源码。
3. `compileChery_mega_e0yfl_8295DebugKotlin`：编译 Kotlin 源码。
4. `mergeChery_mega_e0yfl_8295DebugNativeLibs`：合并 SO 库。
5. `packageChery_mega_e0yfl_8295Debug`：打包 APK。

### 步骤 4：验证构建产物

```bash
# 查看构建输出目录
ls -la SpeechHMI/build/outputs/apk/chery_mega_e0yfl_8295/debug/

# 查看 APK 信息
aapt dump badging SpeechHMI/build/outputs/apk/chery_mega_e0yfl_8295/debug/*.apk

# 或使用 apksigner 查看签名信息
apksigner verify -v SpeechHMI/build/outputs/apk/chery_mega_e0yfl_8295/debug/*.apk
```

**验证项**：

| 验证项 | 方法 | 预期结果 |
|--------|------|---------|
| APK 存在 | `ls` | 文件存在 |
| 包名 | `aapt dump badging` | `com.iflytek.cutefly.speechclient.hmi` |
| 版本号 | `aapt dump badging` | 与 `gradle.properties` 中一致 |
| 签名状态 | `apksigner verify` | Debug 使用 debug 签名 |
| SO 库包含 | `unzip -l *.apk \| grep .so` | 包含 arm64-v8a 的 SO 文件 |

## 常见问题排查

### 问题 1：构建失败，提示缺少签名密钥库

**错误信息示例**：
```
> Could not read keystore file: .../mega_8295.keystore
```

**解决方案**：
- Debug 构建通常使用自动生成的 debug 签名，不需要密钥库。
- 如果项目配置要求 Release 签名，但你在构建 Debug，检查 `build.gradle.kts` 中 `signingConfigs` 是否错误地应用到了 Debug buildType。
- 临时方案：在 `SpeechHMI/build.gradle.kts` 中注释掉签名配置，或使用 `assembleDebug`（不带 flavor）测试。

### 问题 2：构建失败，提示 SO 库缺失

**错误信息示例**：
```
> Could not find .../jniLibs/chery_mega_e0yfl_8295/arm64-v8a/libxxx.so
```

**解决方案**：
- 使用 `-PskipResDownload` 参数跳过资源下载，但需确保本地已有 SO 库。
- 如果本地也没有 SO 库，需要从同事或构建服务器获取对应渠道的 SO 库包，解压到 `SpeechHMI/jniLibs/{flavor}/arm64-v8a/`。

### 问题 3：Gradle 同步失败，依赖无法解析

**错误信息示例**：
```
> Could not resolve com.xxx:yyy:1.0.0
```

**解决方案**：
- 检查网络连接，确认能否访问 `settings.gradle.kts` 中配置的 Maven 仓库（`depend.iflytek.com`、`artifact.bytedance.com`）。
- 如果无法访问外网，检查是否有内部 Maven 镜像配置，或联系团队获取离线依赖包。
- 检查 `gradle/libs.versions.toml` 中的依赖版本号是否正确。

### 问题 4：Java/Kotlin 编译错误

**错误信息示例**：
```
> Task :SpeechHMI:compileChery_mega_e0yfl_8295DebugJavaWithJavac FAILED
```

**解决方案**：
- 检查 JDK 版本是否与项目要求一致（推荐 JDK 11 或 17）。
- 在 Android Studio 中打开项目，查看具体编译错误位置。
- 常见原因：缺少生成的代码（如 AIDL、DataBinding、KAPT），尝试 `./gradlew clean` 后重新构建。

### 问题 5：构建成功但 APK 无法安装

**解决方案**：
- 检查 APK 是否使用了系统签名（`sharedUserId=android.uid.system`），普通设备无法安装系统级应用。
- 使用 root 设备或模拟器（如 Android Emulator with system image）。
- 或者修改 `AndroidManifest.xml` 临时移除 `sharedUserId`，仅用于本地测试（**不要提交到仓库**）。

## 构建验证清单

完成构建后，逐项勾选：

- [ ] `./gradlew --version` 正常输出
- [ ] `./gradlew :SpeechHMI:checkSettingsBeanConfig` 执行成功
- [ ] `./gradlew assembleChery_mega_e0yfl_8295Debug -PskipResDownload` 构建成功
- [ ] `SpeechHMI/build/outputs/apk/chery_mega_e0yfl_8295/debug/` 目录下存在 APK
- [ ] APK 文件大小合理（通常 50MB~200MB，含 SO 库和资源）
- [ ] `aapt dump badging` 显示包名为 `com.iflytek.cutefly.speechclient.hmi`
- [ ] `aapt dump badging` 显示版本号与预期一致
- [ ] `unzip -l *.apk | grep .so` 显示包含 arm64-v8a SO 库

## 今日作业

→ 见 `exercises.md`
