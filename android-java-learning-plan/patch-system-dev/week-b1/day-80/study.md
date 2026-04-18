# day-80：Gradle 构建系统与 Flavor 机制

## 学习目标

1. 能够解释项目自定义 Convention 插件体系（`build-logic/convention/`）的职责划分。
2. 能够说明 `ProductFlavor` 枚举如何绑定签名、platformType、manifestPlaceholders。
3. 能够手动执行 E0YFL 渠道的 Debug/Release 构建命令。

## 前置知识

- Stage A 中学习的 Gradle 基础（`build.gradle`、`settings.gradle`、依赖管理）。
- day-79 中了解的模块地图和渠道概念。
- Android Gradle Plugin 基础（`applicationId`、`sourceSets`、`buildTypes`）。

## 项目文档导读

| 文档路径 | 核心内容 |
|---------|---------|
| `analysis-docs/50-build/50-gradle-build-overview.md` | 根构建配置、Convention 插件体系、APK 输出逻辑、preBuild 资源下载 |
| `analysis-docs/30-adapters/30-flavor-and-variant-mechanism.md` | ProductFlavor 枚举、签名配置、编译期绑定机制、manifestPlaceholders |

建议阅读顺序：先读 `50-gradle-build-overview.md` 的“Convention 插件体系”，再读 `30-flavor-and-variant-mechanism.md` 的“Variant 枚举详解”。

## 核心概念讲解

### 1. 构建系统技术栈

| 技术 | 说明 |
|------|------|
| Gradle | 8.x（推断自 AGP 4.x 和 Kotlin DSL）|
| Kotlin DSL | 构建脚本使用 `.kts` 后缀 |
| Version Catalogs | 依赖管理（`libs.versions.toml`、`convention.versions.toml`）|
| Convention Plugins | 自定义 Gradle 插件（`build-logic/convention/`）|
| Android Gradle Plugin | 4.x/8.x |

### 2. Convention 插件体系

项目使用自定义 Convention 插件封装重复构建逻辑，避免在每个模块重复配置：

| 插件 ID | 实现类 | 职责 |
|---------|--------|------|
| `autofly.android.library` | `AndroidLibraryConventionPlugin` | Library 模块配置 |
| `autofly.android.application` | `AndroidApplicationConventionPlugin` | App 模块配置（签名+flavor+buildType）|
| `autofly.android.application.sysadapter` | `AndroidApplicationSysAdapterConventionPlugin` | 自动注入 sysAdapter/sysPlatform 依赖 |

插件注册文件：`gradle/convention.versions.toml`

```toml
[plugins.autofly]
android-application = { id = "com.autofly.android.application", include = "build-logic/convention" }
android-library = { id = "com.autofly.android.library", include = "build-logic/convention" }
android-application-sysadapter = { id = "com.autofly.android.application.sysadapter", include = "build-logic/convention" }
```

### 3. ProductFlavor 枚举

**文件**：`build-logic/convention/src/main/kotlin/com/iflytek/autofly/buildlogic/Variants.kt`

```kotlin
enum class ProductFlavor(
    val signing: Signing,
    val shortName: String,
    val description: String,
    val platformType: String = "common",
    val buildConfigFields: Map = emptyMap(),
    val manifestPlaceholders: Map = emptyMap(),
) {
    chery_mega_e0yfl_8295(... platformType = "mega8295" ...),
    // ... 其他 17 个渠道
}
```

每个 flavor 绑定：
- **签名配置**（`Signing` 枚举）
- **平台类型**（`platformType`，`common` 或 `mega8295`）
- **manifestPlaceholders**（如 `enableCameraPermission`）
- **BuildConfig 字段**

### 4. 编译期绑定机制

```
SpeechHMI/build.gradle.kts
├── plugins:
│   ├── autofly.android.application          # 配置 KotlinAndroid + Signing + Flavors + BuildTypes
│   └── autofly.android.application.sysadapter # 自动注入 sysAdapter + sysPlatform 依赖
```

**Flavor 依赖自动注入**（`AndroidApplicationSysAdapterConventionPlugin`）：

```kotlin
// 每个 flavor 自动添加：
"${flavorName}Implementation" -> :sysAdapter:${flavorName}
"${flavorName}Implementation" -> :sysPlatform:platform_${platformType}

// 以下两个 flavor 排除 lion_api：
// - chery_visteon_e0v_8397
// - chery_neusoft_t12a_8666
if (flavorName !in listOf("chery_visteon_e0v_8397", "chery_neusoft_t12a_8666")) {
    "${flavorName}Implementation" -> :repos:lion_api
}
```

**SO 库路径注入**：

```kotlin
sourceSets {
    ProductFlavor.values().forEach {
        getByName(it.name) {
            jniLibs.srcDirs("jniLibs/${it.name}")
        }
    }
}
```

每个 flavor 的 SO 库存放在 `SpeechHMI/jniLibs/{flavorName}/arm64-v8a/`。

### 5. 签名配置

**文件**：`build-logic/convention/src/main/kotlin/com/iflytek/autofly/buildlogic/Signing.kt`

| Signing 枚举 | 用途 | keyAlias | 密钥库文件 |
|-------------|------|----------|----------|
| `Chery` | 通用德赛/立讯/伟世通 | chery700 | chery.keystore |
| `Mega8295` | E0YFL-8295 | chery | mega_8295.keystore |
| `Mega8155` | 镁佳 8155 | megaPlatform | mega_8155.keystore |
| `Desaysv8155` | 德赛 8155 | cherry | desaysv_8155.keystore |
| `NeuSoft` | 东软 8666 | androiddebugkey | neusoft_8666_debug.jks |
| `Visteon8397` | 伟世通 8397 | chery1997 | platforme0v.keystore |

### 6. preBuild 资源下载

`SpeechHMI/build.gradle.kts` 中 `preBuild.doFirst`：

1. 读取 `multi_res.properties`
2. 检查远程资源版本（`iflytek_buildversions.txt` MD5）
3. 若不匹配：下载 `Android_arm_64.zip`
4. 解压：`Lib/` -> `jniLibs/{flavor}/arm64-v8a/`，`Res/` -> `Res/multi_res_temp/{flavor}/res/`
5. 写入 `version.txt`

**跳过方式**：
- 命令行参数 `-PskipResDownload`
- 环境变量 `BUILD_ID` 存在且 `jniLibs/{flavor}` 非空

## 项目源码对照

请打开项目源码，定位以下关键文件：

1. **Convention 插件源码**：`build-logic/convention/src/main/kotlin/com/iflytek/autofly/buildlogic/Variants.kt`
   - 找到 `ProductFlavor` 枚举，确认 E0YFL 的 `platformType` 值。

2. **签名配置**：`build-logic/convention/src/main/kotlin/com/iflytek/autofly/buildlogic/Signing.kt`
   - 确认 `Mega8295` 对应的密钥库文件名。

3. **App 构建配置**：`SpeechHMI/build.gradle.kts`
   - 查看 `plugins {}` 块中应用了哪些 Convention 插件。
   - 查看 `configureOutputs()` 的 APK 输出路径。

4. **全局属性**：`gradle.properties`
   - 查看 `VERSION_SPEECHSDK` 等 SDK 版本号。
   - 查看 `org.gradle.jvmargs` 内存配置。

## 代码示例

### 构建命令

```bash
# E0YFL 渠道 Debug
./gradlew assembleChery_mega_e0yfl_8295Debug

# E0YFL 渠道 Release
./gradlew assembleChery_mega_e0yfl_8295Release

# 所有渠道 Debug
./gradlew assembleDebug

# 跳过资源下载（纯代码编译）
./gradlew assembleChery_mega_e0yfl_8295Debug -PskipResDownload

# Settings 校验
./gradlew :SpeechHMI:checkSettingsBeanConfig
```

### APK 输出配置

```kotlin
// SpeechHMI/build.gradle.kts
configureOutputs(
    "${project.rootDir}/deploy/app",
    { variant -> variant.buildType.name in listOf("release", "minify") },
    { variant, _ -> "IflytekSpeechClient_${variant.versionName}.apk" }
)
// 最终输出：deploy/app/IflytekSpeechClient_{versionName}.apk
```

### manifestPlaceholders 示例

```kotlin
// Variants.kt 中
manifestPlaceholders = mapOf(
    MANIFEST_PLACEHOLDER_KEY_ENABLE_CAMERA_PERMISSION to true
)

// AndroidManifest.xml 中
<uses-permission android:name="android.permission.CAMERA"
    tools:node="remove"
    android:required="${enableCameraPermission}" />
```

## 常见错误

1. **混淆 flavor 和 buildType**：`chery_mega_e0yfl_8295` 是 flavor，`Debug`/`Release`/`minify` 是 buildType，组合成 variant。
2. **手动在 `build.gradle.kts` 中添加 sysAdapter 依赖**：实际上由 `AndroidApplicationSysAdapterConventionPlugin` 自动注入，无需手动添加。
3. **构建时忘记跳过资源下载**：首次编译如果没有网络或远程资源权限，应使用 `-PskipResDownload`。

## 今日作业

→ 见 `exercises.md`
