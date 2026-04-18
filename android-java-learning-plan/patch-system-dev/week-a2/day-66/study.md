# Day 66：Gradle 任务与生命周期

## 学习目标

1. 理解 Gradle 构建生命周期（Initialization → Configuration → Execution），能解释每个阶段的作用。
2. 掌握自定义 Task 的写法，能编写简单的 Gradle Task 完成文件操作或日志输出。
3. 了解构建生命周期钩子（`afterEvaluate`、`tasks.whenTaskAdded` 等），能在正确时机注入自定义逻辑。

## 前置知识

- Day 13：Gradle 基础（Task、Plugin 概念）。
- Day 65：Convention 插件的编写方式。
- 了解 Groovy 或 Kotlin 基础语法。

---

## 1. 核心概念讲解

### 1.1 Gradle 构建生命周期

Gradle 的每次构建都经历三个阶段：

```
Initialization（初始化）
    └── 读取 settings.gradle，确定有哪些项目参与构建

Configuration（配置）
    └── 执行每个项目的 build.gradle，配置 Task 图（DAG）

Execution（执行）
    └── 根据命令和依赖关系，执行实际需要运行的 Task
```

**举例**：当你运行 `./gradlew assembleDebug` 时：

1. **Initialization**：Gradle 读取 `settings.gradle`，发现项目包含 `:app`、`:library-core` 等模块。
2. **Configuration**：执行所有模块的 `build.gradle`，创建 `assembleDebug`、`compileDebugJavaWithJavac`、`mergeDebugResources` 等 Task，并建立依赖关系。
3. **Execution**：Gradle 分析 Task 图，跳过已缓存的 Task，按顺序执行需要运行的 Task。

> aiuiassistant2.0 在 Configuration 阶段会执行大量自定义逻辑：动态 include 模块、根据 Flavor 下载资源文件、配置签名等。

---

### 1.2 查看所有可用的 Task

```bash
./gradlew tasks                    # 查看常用 Task
./gradlew tasks --all              # 查看所有 Task（包括内部 Task）
./gradlew help --task assembleDebug # 查看某个 Task 的详细信息
```

---

### 1.3 自定义 Task

Gradle 支持用 Groovy 或 Kotlin 编写自定义 Task。

**简单 Task（Groovy DSL）**：

```gradle
// app/build.gradle
tasks.register('hello') {
    doLast {
        println 'Hello from Gradle!'
    }
}
```

运行：

```bash
./gradlew hello
```

**带输入输出的 Task**：

```gradle
tasks.register('generateVersionFile') {
    // 定义输出文件
    outputs.file file("$buildDir/version.txt")

    doLast {
        file("$buildDir/version.txt").text = "Version: ${android.defaultConfig.versionName}"
    }
}
```

**在 Convention 插件中定义 Task（Kotlin DSL）**：

```kotlin
import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction

abstract class GenerateConfigTask : DefaultTask() {
    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun generate() {
        outputFile.get().asFile.writeText("generated at ${System.currentTimeMillis()}")
    }
}
```

注册 Task：

```kotlin
tasks.register<GenerateConfigTask>("generateConfig") {
    outputFile.set(layout.buildDirectory.file("config.txt"))
}
```

---

### 1.4 生命周期钩子

Gradle 提供了多个钩子函数，允许在特定时机执行自定义逻辑：

#### afterEvaluate

在项目的 `build.gradle` 配置完成后执行：

```gradle
// app/build.gradle
afterEvaluate {
    // 此时 android 扩展已经配置完成
    println "Application ID: ${android.defaultConfig.applicationId}"
}
```

#### tasks.whenTaskAdded

当有新 Task 被添加到项目时触发：

```gradle
tasks.whenTaskAdded { task ->
    if (task.name == 'mergeDebugResources') {
        println "Resource merging task added!"
    }
}
```

#### gradle.projectsEvaluated

所有项目都配置完成后执行：

```gradle
gradle.projectsEvaluated {
    println "All projects configured!"
}
```

#### gradle.buildFinished

构建结束时执行（无论成功或失败）：

```gradle
gradle.buildFinished { result ->
    if (result.failure != null) {
        println "Build failed: ${result.failure.message}"
    } else {
        println "Build succeeded!"
    }
}
```

---

### 1.5 Task 依赖与执行顺序

可以通过 `dependsOn` 和 `finalizedBy` 控制 Task 的执行顺序：

```gradle
tasks.register('preBuildCheck') {
    doLast {
        println 'Running pre-build checks...'
    }
}

tasks.register('postBuildReport') {
    doLast {
        println 'Generating build report...'
    }
}

// preBuildCheck 必须在 assembleDebug 之前执行
tasks.named('assembleDebug') {
    dependsOn 'preBuildCheck'
    finalizedBy 'postBuildReport'
}
```

---

## 2. 与 Swift / JS 的对比

### 对比 1：构建生命周期

| 维度 | Gradle | Swift Package Manager | npm / JS |
|------|--------|----------------------|----------|
| 生命周期阶段 | Initialization → Configuration → Execution | Resolve → Fetch → Build → Test | install → build → test |
| 配置脚本 | Groovy/Kotlin DSL | Swift 代码（Package.swift） | package.json + 工具配置 |
| 钩子机制 | `afterEvaluate`、`buildFinished` 等 | 有限（主要是 pre/post 命令） | npm scripts（prebuild、postbuild） |
| 任务图 | DAG（有向无环图），自动处理依赖 | 线性执行 + 目标依赖 | 工具链决定（Turborepo 有 DAG） |

**差异解释**：

- Gradle 的生命周期最复杂，但也是最灵活的。Initialization 阶段可以动态决定有哪些模块参与构建（这是 aiuiassistant2.0 动态 include 模块的基础）。SwiftPM 的构建过程更透明，但缺少 Gradle 这样细粒度的钩子。npm 的 scripts 是最简单的钩子机制，通过 `prebuild` / `postbuild` 等约定实现。

### 对比 2：自定义任务

| 维度 | Gradle Task | SwiftPM Plugin Command | npm script |
|------|-------------|------------------------|------------|
| 定义方式 | `tasks.register` / `DefaultTask` 子类 | `Package.swift` 中的 `.plugin` | `package.json` 的 `scripts` 字段 |
| 能力范围 | 文件操作、网络请求、代码生成、修改构建图 | 主要是命令行包装 | 任意 shell 命令 |
| 输入输出声明 | `@InputFile`、`@OutputFile` 注解 | 无原生支持 | 无 |
| 增量构建 | 自动支持（通过输入输出指纹） | 无原生支持 | 无 |

**差异解释**：

- Gradle 的 Task 系统是最强大的：可以声明输入输出，Gradle 自动判断是否需要重新执行（增量构建）。SwiftPM 和 npm 都没有原生的增量构建机制，需要借助外部工具（如 Make、Turborepo 的缓存）。

---

## 3. 完整代码示例

### 项目结构

```
gradle-task-demo/
├── settings.gradle
├── build.gradle
└── app/
    └── build.gradle
```

### 3.1 settings.gradle

文件路径：`gradle-task-demo/settings.gradle`

```gradle
pluginManagement {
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
rootProject.name = "gradle-task-demo"
include ':app'
```

### 3.2 项目级 build.gradle

文件路径：`gradle-task-demo/build.gradle`

```gradle
plugins {
    id 'com.android.application' version '8.2.0' apply false
}
```

### 3.3 app/build.gradle

文件路径：`gradle-task-demo/app/build.gradle`

```gradle
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.example.gradletask'
    compileSdk 34

    defaultConfig {
        applicationId "com.example.gradletask"
        minSdk 24
        targetSdk 34
        versionCode 1
        versionName "1.0"
    }

    buildTypes {
        release {
            minifyEnabled false
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}

dependencies {
    implementation 'androidx.appcompat:appcompat:1.6.1'
}

// ==================== 自定义 Task 示例 ====================

// 1. 简单 Hello Task
tasks.register('hello') {
    group = 'custom'
    description = 'Prints a greeting message'
    doLast {
        println '========================================'
        println 'Hello from custom Gradle Task!'
        println '========================================'
    }
}

// 2. 生成版本信息文件的 Task
tasks.register('generateVersionInfo') {
    group = 'custom'
    description = 'Generates a version info file in build directory'

    outputs.file file("$buildDir/version-info.txt")

    doLast {
        def versionFile = file("$buildDir/version-info.txt")
        versionFile.parentFile.mkdirs()
        versionFile.text = """Application: ${android.defaultConfig.applicationId}
Version Name: ${android.defaultConfig.versionName}
Version Code: ${android.defaultConfig.versionCode}
Build Time: ${new Date()}
"""
        println "Version info written to: ${versionFile.absolutePath}"
    }
}

// 3. 统计代码行数的 Task
tasks.register('countLines') {
    group = 'custom'
    description = 'Counts lines of Java code in src directory'

    doLast {
        def srcDir = file('src/main/java')
        if (!srcDir.exists()) {
            println 'No Java source directory found.'
            return
        }

        def totalLines = 0
        def fileCount = 0
        srcDir.eachFileRecurse { file ->
            if (file.name.endsWith('.java')) {
                fileCount++
                totalLines += file.readLines().size()
            }
        }
        println "Java files: $fileCount"
        println "Total lines: $totalLines"
    }
}

// 4. 生命周期钩子示例
afterEvaluate {
    println "[Hook] afterEvaluate: Application ID is ${android.defaultConfig.applicationId}"
}

tasks.whenTaskAdded { task ->
    if (task.name.contains('Merge') && task.name.contains('Resources')) {
        println "[Hook] Resource task detected: ${task.name}"
    }
}

// 5. 让 generateVersionInfo 在 assembleDebug 之前执行
tasks.named('assembleDebug') {
    dependsOn 'generateVersionInfo'
}
```

### 3.4 MainActivity.java

文件路径：`gradle-task-demo/app/src/main/java/com/example/gradletask/MainActivity.java`

```java
package com.example.gradletask;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView tv = new TextView(this);
        tv.setTextSize(24);
        tv.setText("Gradle Task Demo\nSee build output for custom tasks.");
        setContentView(tv);
    }
}
```

### 3.5 AndroidManifest.xml

文件路径：`gradle-task-demo/app/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:allowBackup="true"
        android:label="GradleTaskDemo"
        android:theme="@style/Theme.AppCompat.Light.DarkActionBar">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

### 3.6 运行自定义 Task

```bash
# 运行 hello Task
./gradlew hello

# 运行 generateVersionInfo Task
./gradlew generateVersionInfo

# 运行 countLines Task
./gradlew countLines

# 运行 assembleDebug，会自动触发 generateVersionInfo
./gradlew assembleDebug
```

预期输出示例：

```
> Task :app:generateVersionInfo
Version info written to: .../app/build/version-info.txt

> Task :app:countLines
Java files: 1
Total lines: 12
```

---

## 4. 常见错误

### 错误 1：在 Configuration 阶段执行了耗时操作

```gradle
tasks.register('badTask') {
    // 错误：这里会在 Configuration 阶段执行！
    println 'This runs during configuration, not execution!'

    doLast {
        // 正确：这里才在 Execution 阶段执行
        println 'This runs during execution.'
    }
}
```

**解决**：所有实际工作都要放在 `doFirst` 或 `doLast` 中。

### 错误 2：Task 依赖循环

```gradle
tasks.register('taskA') { dependsOn 'taskB' }
tasks.register('taskB') { dependsOn 'taskA' }
```

Gradle 会报错：`Circular dependency detected`。解决：重新设计 Task 依赖关系，确保形成 DAG。

### 错误 3：在 `afterEvaluate` 之前访问未配置的属性

```gradle
println android.defaultConfig.applicationId   // 错误：android 扩展可能还没配置好

afterEvaluate {
    println android.defaultConfig.applicationId // 正确
}
```

---

## 5. 今日作业

见 `exercises.md`。
