# Day 65：Gradle Convention 插件

## 学习目标

1. 理解 Convention 插件的设计意图，能用 `build-logic` 模块抽取公共构建配置。
2. 掌握自定义 Gradle Plugin 的基本写法（Kotlin DSL），能编写一个简单的 Android Convention 插件。
3. 能在多模块项目中应用 Convention 插件，统一 compileSdk、依赖版本等配置。

## 前置知识

- Day 62：多模块项目结构与模块间依赖。
- Day 13：单模块 build.gradle 基础配置。
- 了解 Kotlin 基础语法（会读即可，不需要熟练编写）。

---

## 1. 核心概念讲解

### 1.1 为什么需要 Convention 插件

在多模块项目中，每个模块的 `build.gradle` 有大量重复配置：

```gradle
android {
    compileSdk 34
    defaultConfig {
        minSdk 24
        targetSdk 34
    }
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}
```

如果有 100 个模块，修改 `compileSdk` 就要改 100 个文件。**Convention 插件** 就是用来解决这个问题的：把公共配置抽取到插件中，模块只需要 `id 'my.convention.android'` 即可。

> aiuiassistant2.0 使用 `build-logic/convention/` 模块管理所有 Convention 插件，包括 `android-application.gradle.kts`、`android-library.gradle.kts`、`signing.gradle.kts` 等。

---

### 1.2 buildSrc vs build-logic

Gradle 提供两种方式编写自定义插件：

| 方式 | 路径 | 特点 |
|------|------|------|
| **buildSrc** | `buildSrc/` | 传统方式，Gradle 自动识别，但无法被其他项目复用 |
| **build-logic** | `build-logic/` | 推荐方式，作为独立 included build，可被其他项目引用 |

**build-logic 的目录结构**：

```
build-logic/
├── settings.gradle.kts
├── build.gradle.kts
└── convention/
    └── src/main/kotlin/
        ├── AndroidApplicationConventionPlugin.kt
        ├── AndroidLibraryConventionPlugin.kt
        └── Extensions.kt
```

在项目根目录的 `settings.gradle` 中引入：

```gradle
pluginManagement {
    includeBuild('build-logic')
}
```

---

### 1.3 编写一个简单的 Convention 插件

**步骤 1**：创建 `build-logic/settings.gradle.kts`

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "build-logic"
include("convention")
```

**步骤 2**：创建 `build-logic/convention/build.gradle.kts`

```kotlin
plugins {
    `kotlin-dsl`
}

group = "com.example.buildlogic"

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "my.convention.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "my.convention.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
    }
}
```

**步骤 3**：编写插件实现类

文件路径：`build-logic/convention/src/main/kotlin/AndroidApplicationConventionPlugin.kt`

```kotlin
import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")

            extensions.configure<ApplicationExtension> {
                compileSdk = 34

                defaultConfig {
                    minSdk = 24
                    targetSdk = 34
                }

                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
            }
        }
    }
}
```

**步骤 4**：在模块中应用

```gradle
plugins {
    id 'my.convention.android.application'
}

android {
    namespace 'com.example.myapp'
    defaultConfig {
        applicationId "com.example.myapp"
        versionCode 1
        versionName "1.0"
    }
}
```

这样 `compileSdk`、`minSdk`、`compileOptions` 等公共配置就不需要在每个模块中重复写了。

---

### 1.4 更复杂的 Convention 插件示例

aiuiassistant2.0 中的典型 Convention 插件会同时处理：

- 统一 SDK 版本和 Java 版本
- 自动配置签名（`Signing.kt`）
- 自动配置 BuildType（`debug`、`release`、`staging`）
- 自动注入公共依赖（如 `appcompat`、`material`）
- 自动配置 ProGuard

```kotlin
// 简化的 signing convention 示例
class SigningConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            extensions.configure<ApplicationExtension> {
                signingConfigs {
                    create("release") {
                        storeFile = file("release.keystore")
                        storePassword = System.getenv("STORE_PASSWORD")
                        keyAlias = "release"
                        keyPassword = System.getenv("KEY_PASSWORD")
                    }
                }
                buildTypes {
                    getByName("release") {
                        signingConfig = signingConfigs.getByName("release")
                        isMinifyEnabled = true
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                            "proguard-rules.pro"
                        )
                    }
                }
            }
        }
    }
}
```

---

## 2. 与 Swift / JS 的对比

### 对比 1：构建配置复用

| 维度 | Gradle Convention 插件 | Swift Package Manager | npm / JS  monorepo |
|------|------------------------|----------------------|--------------------|
| 配置复用方式 | 自定义 Plugin（Kotlin/Groovy） | `Package.swift` 中定义 target 模板 | 根目录共享配置 + 工具链（Turborepo、Nx） |
| 多模块统一版本 | Convention 插件中硬编码或读取版本文件 | `package` 级别的 `platforms` 和依赖版本 | 根目录 `package.json` 的 `devDependencies` |
| 配置覆盖能力 | 模块级 build.gradle 可覆盖 Plugin 默认值 | Target 级别可覆盖 | 子包可覆盖 |
| 学习曲线 | 较高（需理解 Gradle Plugin API） | 低 | 低 |

**差异解释**：

- Gradle 的 Convention 插件是最灵活但最复杂的方案。SwiftPM 的 `Package.swift` 本身就是代码，可以用函数复用配置，但没有独立的 "Plugin" 概念。JS monorepo 通常通过根目录的共享配置文件（如 `tsconfig.json`、`eslint.config.js`）实现复用，构建工具（Turborepo）负责缓存和任务编排。

### 对比 2：自定义构建逻辑

| 维度 | Gradle Plugin | SwiftPM Plugin | npm script / webpack plugin |
|------|---------------|----------------|-----------------------------|
| 编写语言 | Kotlin / Groovy / Java | Swift | JavaScript / Node.js |
| 执行时机 | 构建生命周期任意阶段 | 构建前/后命令 | 打包工具钩子 |
| 能力范围 | 完整控制构建图、依赖、任务 | 有限（主要是预编译命令） | 完整控制打包流程 |
| 复用性 | 可发布到 Maven / Gradle Plugin Portal | 可发布到仓库 | npm 包 |

**差异解释**：

- Gradle Plugin 的能力最强，可以深入到编译、打包、签名的每一个环节。SwiftPM 的 Plugin 功能相对简单，主要用于代码生成和预编译脚本。JS 的 webpack/plugin 生态最丰富，但主要聚焦在打包阶段。

---

## 3. 完整代码示例

### 项目结构

```
convention-plugin-demo/
├── settings.gradle
├── build.gradle
├── build-logic/
│   ├── settings.gradle.kts
│   ├── build.gradle.kts
│   └── convention/
│       └── src/main/kotlin/
│           ├── AndroidApplicationConventionPlugin.kt
│           └── AndroidLibraryConventionPlugin.kt
├── app/
│   └── build.gradle
└── library-core/
    └── build.gradle
```

### 3.1 根目录 settings.gradle

文件路径：`convention-plugin-demo/settings.gradle`

```gradle
pluginManagement {
    includeBuild('build-logic')
    repositories {
        maven { url 'https://maven.aliyun.com/repository/google' }
        maven { url 'https://maven.aliyun.com/repository/gradle-plugin' }
        maven { url 'https://maven.aliyun.com/repository/public' }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven { url 'https://maven.aliyun.com/repository/google' }
        maven { url 'https://maven.aliyun.com/repository/public' }
        mavenCentral()
    }
}
rootProject.name = "convention-plugin-demo"
include ':app'
include ':library-core'
```

### 3.2 根目录 build.gradle

文件路径：`convention-plugin-demo/build.gradle`

```gradle
plugins {
    id 'com.android.application' version '8.2.0' apply false
    id 'com.android.library' version '8.2.0' apply false
    id 'org.jetbrains.kotlin.android' version '1.9.0' apply false
}
```

### 3.3 build-logic/settings.gradle.kts

文件路径：`convention-plugin-demo/build-logic/settings.gradle.kts`

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://maven.aliyun.com/repository/public") }
    }
}
rootProject.name = "build-logic"
include("convention")
```

### 3.4 build-logic/build.gradle.kts

文件路径：`convention-plugin-demo/build-logic/build.gradle.kts`

```kotlin
plugins {
    `kotlin-dsl`
}

group = "com.example.buildlogic"

repositories {
    google()
    mavenCentral()
    maven { url = uri("https://maven.aliyun.com/repository/public") }
}

dependencies {
    compileOnly("com.android.tools.build:gradle:8.2.0")
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "my.convention.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "my.convention.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
    }
}
```

### 3.5 AndroidApplicationConventionPlugin.kt

文件路径：`convention-plugin-demo/build-logic/convention/src/main/kotlin/AndroidApplicationConventionPlugin.kt`

```kotlin
import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")

            extensions.configure<ApplicationExtension> {
                compileSdk = 34

                defaultConfig {
                    minSdk = 24
                    targetSdk = 34
                }

                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }

                buildTypes {
                    release {
                        isMinifyEnabled = false
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                            "proguard-rules.pro"
                        )
                    }
                }
            }
        }
    }
}
```

### 3.6 AndroidLibraryConventionPlugin.kt

文件路径：`convention-plugin-demo/build-logic/convention/src/main/kotlin/AndroidLibraryConventionPlugin.kt`

```kotlin
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")

            extensions.configure<LibraryExtension> {
                compileSdk = 34

                defaultConfig {
                    minSdk = 24
                    targetSdk = 34
                }

                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }

                buildTypes {
                    release {
                        isMinifyEnabled = false
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                            "proguard-rules.pro"
                        )
                    }
                }
            }
        }
    }
}
```

### 3.7 app/build.gradle

文件路径：`convention-plugin-demo/app/build.gradle`

```gradle
plugins {
    id 'my.convention.android.application'
}

android {
    namespace 'com.example.conventiondemo'
    defaultConfig {
        applicationId "com.example.conventiondemo"
        versionCode 1
        versionName "1.0"
    }
}

dependencies {
    implementation project(':library-core')
    implementation 'androidx.appcompat:appcompat:1.6.1'
}
```

### 3.8 library-core/build.gradle

文件路径：`convention-plugin-demo/library-core/build.gradle`

```gradle
plugins {
    id 'my.convention.android.library'
}

android {
    namespace 'com.example.librarycore'
}
```

### 3.9 运行方式

1. 用 Android Studio 打开 `convention-plugin-demo` 文件夹。
2. 等待 Gradle Sync 完成（build-logic 会先编译）。
3. 选择 `app` 模块，点击运行。
4. 观察 `app/build.gradle` 和 `library-core/build.gradle`，它们非常简洁，公共配置全部来自 Convention 插件。

---

## 4. 常见错误

### 错误 1：build-logic 未在 settings.gradle 中 includeBuild

如果根目录 `settings.gradle` 中没有 `includeBuild('build-logic')`，应用 Convention 插件时会报错：

```
Plugin [id: 'my.convention.android.application'] was not found
```

解决：确保 `pluginManagement { includeBuild('build-logic') }` 已配置。

### 错误 2：Convention 插件类名或包名不匹配

`build.gradle.kts` 中 `implementationClass = "AndroidApplicationConventionPlugin"` 必须与 Kotlin 文件中的类名完全一致，包括包名。如果 Kotlin 文件放在 `src/main/kotlin/com/example/` 下，类名应为 `com.example.AndroidApplicationConventionPlugin`。

### 错误 3：修改 Convention 插件后未重新编译

修改 `build-logic` 中的代码后，需要重新 Sync Project，否则模块使用的是旧的插件逻辑。可以执行：

```bash
./gradlew :build-logic:convention:publishToMavenLocal
```

或在 Android Studio 中点击 File → Sync Project with Gradle Files。

---

## 5. 今日作业

见 `exercises.md`。
