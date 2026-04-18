# 第八天：Android Studio 高级调试、Gradle 构建流程、APK 结构与 AAPT2

## 学习目标

1. 掌握 Android Studio Profiler、Build Analyzer、Memory Inspector 等高级调试工具的使用与解读。
2. 深入理解 Gradle 构建生命周期和 Android Gradle Plugin（AGP）的任务图，能够诊断构建回归并优化构建时间。
3. 理解 APK/AAB 的内部结构，掌握 `aapt2`、`apkanalyzer` 等命令行工具的使用。
4. 理解 AAPT2 的两阶段编译模型（compile + link），能够排查资源 ID 抖动和增量构建失效问题。

---

## 核心概念一：Gradle 构建生命周期

Gradle 构建分为三个阶段：

1. **初始化阶段（Initialization）**：确定参与构建的项目（`settings.gradle`），创建 `Project` 实例。
2. **配置阶段（Configuration）**：执行所有 `build.gradle` 脚本，解析依赖、注册任务、建立任务图。
3. **执行阶段（Execution）**：根据输入和任务依赖关系，执行实际需要运行的任务。

关键特性：**任务（Task）是懒加载的**。只有在配置阶段被注册的任务才会进入任务图；只有其输入输出发生变化（或显式请求）的任务才会在执行阶段运行。

`doFirst` 和 `doLast` 是 Gradle 任务钩子的标准用法：

```groovy
tasks.withType(JavaCompile) {
    doFirst {
        println "Before compiling $name"
    }
    doLast {
        println "After compiling $name"
    }
}
```

---

## 核心概念二：Android Gradle Plugin（AGP）

AGP 是连接 Gradle 与 Android 构建工具链的桥梁。AGP 8+ 引入了多项重大变更：

- **Non-transitive R classes**：默认启用，R 类不再跨模块传递，减少编译隔离问题和 R 类爆炸。
- **Namespace enforcement**：每个模块必须声明 `namespace`，与 AndroidManifest 中的包名解耦。
- **R8 full mode**：默认启用更激进的压缩和优化。

AGP 的核心任务包括：

- `MergeResources`：合并所有模块和依赖的资源文件。
- `LinkApplicationAndroidResourcesTask`（旧称 `ProcessResources`）：调用 AAPT2 的 link 阶段，生成 `R.java`、`resources.arsc`、合并后的 `AndroidManifest.xml`。
- `DexArchiveBuilderTask`（旧称 `DexBuilder`）：将 `.class` 文件编译为 `.dex`。
- `PackageApplication` / `PackageAndroidArtifact`：打包 APK/AAB，执行 zipalign 和签名。

---

## 核心概念三：AAPT2 的两阶段编译

AAPT2（Android Asset Packaging Tool 2）是 Android 资源编译的核心工具，分为两个阶段：

1. **Compile 阶段**：将每个资源文件（`res/values/*.xml`、`res/drawable/*.png` 等）编译为二进制格式（`.flat` 文件），并打包成 `compiled_res.zip`。
   - 该阶段是**增量**的：单个资源文件修改时，只需重新编译该文件。

2. **Link 阶段**：将所有编译后的资源、AndroidManifest、依赖库的资源表合并，生成：
   - `R.java`（或 R.jar）
   - `resources.arsc`（资源索引表）
   - 合并后的 `AndroidManifest.xml`
   - 未编译的原始资源（如 `raw/`、`assets/`）

**`--stable-ids` 与 `--emit-ids`**：

- `--emit-ids`：在 link 时输出当前资源 ID 分配表（`ids.txt`）。
- `--stable-ids`：在后续 link 时读取该表，强制复用之前的资源 ID。

这对增量构建至关重要：如果资源 ID 发生变化，`R.java` 就会变化，进而触发所有引用 `R.xxx` 的 Java/Kotlin 文件重新编译。`--stable-ids` 可以避免这种不必要的级联编译。

---

## 核心概念四：APK 与 AAB 结构

**APK 结构**：

- `classes.dex`：Dalvik/ART 可执行字节码。
- `resources.arsc`：AAPT2 link 阶段生成的资源索引表。
- `AndroidManifest.xml`：二进制格式的清单文件。
- `META-INF/`：签名信息（v1/v2/v3）。
- `lib/`：Native 库（`.so`），按 ABI 分目录（`arm64-v8a`、`armeabi-v7a` 等）。
- `assets/`：原始资源文件，不经过 AAPT2 编译。

**AAB（Android App Bundle）结构**：

- 将 APK 内容按模块拆分（`base/`、`feature1/`、`feature2/`）。
- 包含 `BundleConfig.pb` 和 `resources.pb`，用于 Play Store 的动态交付（Dynamic Delivery）。
- Play Store 根据设备配置（ABI、语言、屏幕密度）生成并下发最优化的 APK（Split APKs）。

---

## 核心概念五：Android Studio 高级调试工具

- **CPU Profiler**：采样（Sampled）和追踪（Instrumented）两种模式。采样模式开销低，适合定位热点方法；追踪模式精度高，但会显著拖慢应用运行。
- **Memory Profiler**：支持 Java Heap dump、Native Memory 采样、Allocation Tracking。可以查看对象的 Dominator Tree、引用链、Shallow/Retained Size。
- **Network Profiler**：监控 HTTP/HTTPS 请求的时序、负载大小、响应码。
- **Build Analyzer**：分析 Gradle 构建的任务执行瀑布图、配置缓存命中率、依赖解析时间。

**配置缓存（Configuration Cache）**：

Gradle 6.6+ 引入的配置缓存可以将配置阶段的结果序列化到磁盘，下次构建时直接复用，跳过配置阶段。启用方式：

```properties
org.gradle.configuration-cache=true
org.gradle.configuration-cache.problems=warn
```

常见破坏配置缓存的行为：

- 在 `build.gradle` 中读取系统属性或环境变量（非 Provider API）。
- 使用 `allprojects` 或 `subprojects` 块。
- 在配置阶段注册 `buildListener` 或 `taskGraph.whenReady` 闭包。

---

## 源码分析：AGP 任务图（AppPlugin.kt）

在 AGP 源码中，`AppPlugin`（或 `com.android.build.gradle.internal.plugins.AppPlugin`）负责注册应用模块的变体（variants）和任务图。

1. `AppPlugin.apply(project)`：初始化 `AndroidComponentsExtension`，注册变体 API。
2. `VariantManager`：为每个 `buildType * productFlavor` 组合创建 `Variant` 对象（如 `debug`、`release`）。
3. `TaskManager`：为每个 variant 创建任务链：
   - `mergeDebugResources` -> `linkDebugResources` -> `compileDebugJavaWithJavac` -> `dexBuilderDebug` -> `mergeDexDebug` -> `packageDebug` -> `zipalignDebug` -> `signingConfigWriterDebug`

`packageRelease` 的依赖：

- `MergeManifest`：合并后的 AndroidManifest。
- `LinkApplicationAndroidResourcesTask`：AAPT2 link 输出。
- `DexArchiveBuilderTask`：DEX 文件。
- `MergeJavaResources`：Java 资源文件（如 `META-INF/services`）。

签名配置通过 `SigningConfigProvider` 作为任务输入注入，最终由 `ApkSignerTask`（或内嵌在 packaging 任务中的 signer）执行 v2/v3 签名。

---

## 源码分析：AAPT2 命令行封装

AGP 中 AAPT2 的调用封装在 `Aapt2CompileRunnable` 和 `Aapt2LinkRunnable` 中。

**Compile 调用示例**：

```bash
aapt2 compile res/values/strings.xml -o compiled_res/
aapt2 compile res/drawable/icon.png -o compiled_res/
```

输出为 `.flat` 文件（二进制资源）和 `res.zip`（编译后资源包）。

**Link 调用示例**：

```bash
aapt2 link compiled_res/res.zip -o apk/ \
    --manifest AndroidManifest.xml \
    --java gen/ \
    --proguard proguard-rules.pro \
    --stable-ids ids.txt
```

输出为 `resources.arsc`、`R.java`、合并后的 `AndroidManifest.xml`。

---

## 最佳实践

1. 启用 Gradle 配置缓存（`org.gradle.configuration-cache=true`）和构建缓存（`org.gradle.caching=true`），可以显著减少 CI 和本地构建时间。
2. 使用 `android.nonTransitiveRClass=true` 防止 R 类爆炸，并提升模块编译隔离性。
3. 本地开发时，可以运行 AAPT2 daemon 模式（`aapt2 daemon`）减少进程启动开销，但 AGP 通常已自动处理。
4. 保持 `android:extractNativeLibs` 与 `android.bundle.enableUncompressedNativeLibs` 配置一致，避免打包体积惩罚。
5. 使用 `--profile` 生成构建报告，结合 Build Analyzer 找出构建关键路径上的瓶颈任务。
6. 混淆后的 release 构建必须归档 `mapping.txt`，并上传到崩溃分析平台（如 Firebase Crashlytics），以便还原堆栈。
7. 定期检查 APK 内容，使用 `apkanalyzer` 识别大于 1MB 的文件，评估是否需要压缩、分包或迁移到 Asset Delivery。

---

## 常见坑点

1. **编辑 `build.gradle` 时破坏配置缓存**：在配置阶段读取非 Provider API 的系统属性，会导致配置缓存失效。
2. **使用 `allprojects` 或 `subprojects` 块**：这些块与配置缓存不兼容，应迁移到 Convention Plugin 或 `buildSrc`。
3. **混淆 AAPT2 的 compile 和 link 阶段**：单个资源修改时 compile 是增量的，但 link 仍可能全局运行。如果 `R.java` 变化，会触发大量 Java 编译。
4. **永久开启 `android.enableJetifier=true`**：Jetifier 会在配置阶段扫描所有依赖，显著增加解析时间。迁移完 support 库后应及时关闭。
5. **误打包 debug 符号或大资源文件**：未配置 `noCompress` 规则时，大资源文件可能被压缩，影响运行时加载性能；配置了 `noCompress` 又可能增加 APK 体积。
6. **AGP 8+ 的 namespace 变更**：未正确配置 `namespace` 会导致 `R` 类生成失败或 Manifest 合并错误。
7. **混淆 `build.gradle` 中的 `minSdk` 和 `compileSdk`**：`compileSdk` 影响编译时可用的 API，但不影响运行时行为；`minSdk` 才是运行时兼容性的决定因素。

---

## 知识延伸

- **Gradle 的 Provider API 与 Lazy Configuration**：使用 `Property<T>`、`Provider<T>`、`DirectoryProperty` 等 API 可以延迟属性解析，避免在配置阶段触发昂贵的计算或 I/O 操作，从而提升配置缓存命中率。
- **Baseline Profile**：Android 13+ 支持 Baseline Profile，可以在安装时预编译关键路径代码，提升冷启动性能。Baseline Profile 的生成和打包与 AAPT2 和 AGP 的构建流程紧密相关。
- **Reproducible Builds**：通过固定构建工具版本、禁用时间戳、使用稳定资源 ID 等手段，可以生成 bit-for-bit 完全一致的 APK。这对安全审计和差分更新（delta update）非常重要。
- **Bazel 与 Gradle 的对比**：Google 内部大量使用 Bazel 构建 Android 项目。Bazel 的增量构建和远程缓存能力远超 Gradle，但学习曲线更陡峭。了解 Bazel 的构建模型有助于理解 Gradle/AGP 的优化方向。
