# Day 65 习题讲解与评分标准

## 评分维度（练习 1：创建 Convention 插件统一版本号）

| 维度 | 权重 | 说明 |
|------|------|------|
| build-logic 结构 | 25% | 正确创建 settings.gradle.kts、build.gradle.kts、插件类 |
| 插件功能 | 30% | 能统一 compileSdk、minSdk、targetSdk，自动注入依赖 |
| 模块应用 | 20% | app 和 library 模块正确应用插件，build.gradle 简洁 |
| 编译运行 | 25% | 项目能编译运行，BuildConfig 正确生成 |

---

## 参考答案

### build-logic/settings.gradle.kts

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

### build-logic/build.gradle.kts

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

### build-logic/convention/src/main/kotlin/AndroidApplicationConventionPlugin.kt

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

            dependencies.add("implementation", "androidx.appcompat:appcompat:1.6.1")
        }
    }
}
```

### build-logic/convention/src/main/kotlin/AndroidLibraryConventionPlugin.kt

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

            dependencies.add("implementation", "androidx.appcompat:appcompat:1.6.1")
        }
    }
}
```

### app/build.gradle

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
}
```

### library-core/build.gradle

```gradle
plugins {
    id 'my.convention.android.library'
}

android {
    namespace 'com.example.librarycore'
}
```

---

## 练习 2 参考答案（staging BuildType）

在 `AndroidApplicationConventionPlugin.kt` 的 `buildTypes` 块中添加：

```kotlin
buildTypes {
    debug {
        applicationIdSuffix = ".debug"
    }
    release {
        isMinifyEnabled = true
        proguardFiles(
            getDefaultProguardFile("proguard-android-optimize.txt"),
            "proguard-rules.pro"
        )
    }
    create("staging") {
        initWith(getByName("release"))
        applicationIdSuffix = ".staging"
        isMinifyEnabled = false
    }
}
```

注意：`staging` 需要签名配置才能安装到设备，可以在 `signingConfigs` 中配置 debug 签名用于 staging：

```kotlin
signingConfigs {
    getByName("debug") {
        // 使用默认 debug.keystore
    }
}
buildTypes {
    getByName("staging") {
        signingConfig = signingConfigs.getByName("debug")
    }
}
```

---

## 常见错误提醒

1. **build-logic 未 includeBuild**：根目录 `settings.gradle` 中必须有 `pluginManagement { includeBuild('build-logic') }`。
2. **插件类路径错误**：`implementationClass` 必须写完整类名（含包名），如果 Kotlin 文件在子包中，类名前要加包名前缀。
3. **dependencies 添加时机错误**：在 `Plugin.apply` 中操作依赖时，要确保 Project 的 dependencies 配置已经可用。通常在 `apply` 方法末尾添加是安全的。
4. **Kotlin DSL 语法错误**：`isMinifyEnabled` 而不是 `minifyEnabled`；`compileSdk = 34` 而不是 `compileSdk 34`。
5. **修改插件后未 Sync**：修改 `build-logic` 代码后，必须重新 Sync Project，否则使用的是缓存的旧插件。
