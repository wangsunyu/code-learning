# Day 66 习题讲解与评分标准

## 评分维度（练习 1：编写自定义 Gradle Task）

| 维度 | 权重 | 说明 |
|------|------|------|
| copyAssets 实现 | 35% | 正确遍历 assets 目录，复制文件，统计数量和大小 |
| printVariantInfo 实现 | 25% | 正确使用 afterEvaluate，遍历 buildTypes 和 productFlavors |
| doLast 使用 | 20% | 文件操作和打印逻辑放在 Execution 阶段，不在 Configuration 阶段执行 |
| 运行验证 | 20% | Task 能独立运行，输出符合预期 |

---

## 参考答案

### app/build.gradle（关键部分）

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
        debug { }
        release {
            minifyEnabled false
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
    }

    flavorDimensions "env"
    productFlavors {
        dev { dimension "env" }
        prod { dimension "env" }
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}

dependencies {
    implementation 'androidx.appcompat:appcompat:1.6.1'
}

// ==================== 自定义 Task ====================

tasks.register('copyAssets') {
    group = 'custom'
    description = 'Copy assets to backup directory'

    doLast {
        def srcDir = file('src/main/assets')
        def destDir = file("$buildDir/outputs/assets-backup")

        if (!srcDir.exists()) {
            println 'No assets directory found.'
            return
        }

        destDir.mkdirs()
        def fileCount = 0
        def totalSize = 0L

        fileTree(srcDir).each { file ->
            if (file.isFile()) {
                def destFile = new File(destDir, file.name)
                destFile.bytes = file.bytes
                fileCount++
                totalSize += file.length()
            }
        }

        println "Copied $fileCount files, total size: $totalSize bytes"
    }
}

afterEvaluate {
    tasks.register('printVariantInfo') {
        group = 'custom'
        description = 'Print build types and product flavors'

        doLast {
            println "=== Build Types ==="
            android.buildTypes.each { bt ->
                println "  - ${bt.name}"
            }

            println "=== Product Flavors ==="
            if (android.productFlavors.isEmpty()) {
                println "  No flavors defined"
            } else {
                android.productFlavors.each { flavor ->
                    println "  - ${flavor.name} (dimension: ${flavor.dimension})"
                }
            }
        }
    }
}
```

---

## 练习 2 参考答案

```gradle
// 1. copyAssets 依赖 mergeDebugAssets
tasks.named('mergeDebugAssets') {
    finalizedBy 'copyAssets'
}

// 2. 构建耗时统计
def buildStartTime = System.currentTimeMillis()
gradle.projectsEvaluated {
    buildStartTime = System.currentTimeMillis()
}
gradle.buildFinished { result ->
    def duration = System.currentTimeMillis() - buildStartTime
    println "========================================"
    println "Build finished in ${duration}ms"
    if (result.failure != null) {
        println "Status: FAILED"
    } else {
        println "Status: SUCCESS"
    }
    println "========================================"
}

// 3. 检测 Test Task
tasks.whenTaskAdded { task ->
    if (task.name.contains('Test')) {
        println "[Hook] Test task added: ${task.name}"
    }
}
```

---

## 常见错误提醒

1. **文件操作写在 doLast 外面**：如果在 `tasks.register` 的大括号里直接写 `file.copyTo(...)`，会在 Configuration 阶段执行，每次 Gradle Sync 都会触发。
2. **afterEvaluate 中使用 tasks.register**：在 `afterEvaluate` 中注册 Task 是可以的，但要确保不会导致 Task 找不到的问题。更推荐在 `afterEvaluate` 中做配置，而不是注册 Task。
3. **Task 依赖写反了**：`taskA.dependsOn taskB` 表示 taskA 依赖 taskB（taskB 先执行）。不要和 `finalizedBy` 混淆。
4. **遍历空集合报错**：`android.productFlavors` 可能为空，遍历时不需要特殊处理空指针，但要有友好的输出提示。
5. **buildFinished 中抛异常**：如果在 `buildFinished` 钩子中抛出异常，会导致 Gradle 报告构建失败，即使实际 Task 都成功了。
