# 第八天习题逐题讲解与评分标准

## 评分标准（共 7 题，满分 100 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| 构建分析与优化 | 25% | 采集方案是否完整、优化建议是否具体、AAPT2 原理是否准确 |
| APK 审计与脚本 | 20% | 脚本是否可运行、输出是否完整、体积优化建议是否务实 |
| AGP 源码理解 | 20% | 对 Task 图、签名注入、配置缓存的描述是否准确 |
| Profiler 与内存分析 | 20% | 泄漏定位步骤是否完整、修复方案是否合理、Size 概念是否清晰 |
| 迁移评估 | 15% | AGP 8 变更分析是否到位、迁移清单是否可落地、Transform 应对策略是否正确 |

---

## 习题 1：Build Trace 分析

### 参考答案

**采集方案**：

1. `./gradlew assembleDebug --profile`：生成 `build/reports/profile` 下的 HTML 报告，展示初始化、配置、执行三阶段耗时，以及每个 Task 的执行时间和依赖关系。
2. `./gradlew assembleDebug --scan`：将构建报告上传到 Gradle Enterprise（scans.gradle.com），提供交互式的 Task 瀑布图、依赖解析详情、构建缓存命中率、配置缓存状态。
3. `./gradlew assembleDebug --configuration-cache`：启用配置缓存，首次构建会序列化配置状态，后续构建若配置未变则直接跳过配置阶段。通过日志可以观察 "Configuration cache entry stored/reused" 状态。

**优化建议**：

- `mergeDebugResources`：减少不必要的资源文件（如未使用的语言包、超大 drawable）；使用 `vector drawable` 替代多套密度 PNG；将大型资源迁移到 `assets/` 或 Play Asset Delivery。
- `dexBuilderDebug`：减少方法数（移除无用依赖、启用 R8 压缩）；检查是否有自定义 Transform 拖慢 D8，必要时移除或优化 Transform。
- `packageDebug`：减少 APK 中的未压缩文件数量；优化 native 库体积（strip debug symbols、按 ABI 分包）；启用 `android.bundle.enableUncompressedNativeLibs`。

**区分方法数过多 vs Transform 拖慢**：

- 查看 Build Analyzer 中 `dexBuilderDebug` 的子任务分解。如果子任务主要是 `DexArchiveBuilderTask` 且输入 `.class` 文件数量正常，则可能是方法数问题。
- 如果存在 `TransformTask` 或自定义 Transform 的耗时占比很高，则是 Transform 拖慢。可以临时注释掉 Transform 再构建一次，对比耗时差异。

### 常见错误提醒

- 只使用 `--profile` 而没有结合 Build Analyzer，导致无法直观看到 critical path。
- 优化建议过于笼统（如"减少代码量"），没有针对具体 Task 提出可操作方案。
- 没有提到可以通过临时禁用 Transform 来快速定位瓶颈。

---

## 习题 2：AAPT2 增量链接

### 参考答案

**实验步骤**：

1. 执行 `./gradlew :app:assembleDebug`，记录 `linkDebugResources` 耗时（如 3.2s）。
2. 修改 `res/drawable/icon.png`，再次执行 `./gradlew :app:assembleDebug -i`。
3. 观察日志：
   - `Aapt2CompileRunnable` 只执行了 `res/drawable/icon.png`，输出新的 `drawable_icon.png.flat`。
   - `Aapt2LinkRunnable` 执行了 `link` 命令，输入包含所有 `.flat` 文件和 `res.zip`。

**为什么 link 仍然执行**：

`link` 是全局操作，需要重新生成 `resources.arsc` 和 `R.java`。即使只有一个资源变了，资源索引表也可能需要更新（如该资源的值或路径变了）。但 `--stable-ids` 会确保未修改资源的 ID 不变，从而避免 `R.java` 中的常量值变化，下游 Java/Kotlin 编译任务因此可以跳过。

**删除 `stableIdsFile` 后的现象**：

`R.java` 会重新生成，因为 AAPT2 失去了历史 ID 映射，需要重新分配所有资源 ID。即使资源内容没有变化，ID 的重新分配也会导致 `R.java` 变化，进而触发所有引用 `R.xxx` 的源文件重新编译。

### 常见错误提醒

- 认为修改一个资源后 link 不会执行，混淆了 compile 和 link 的增量粒度。
- 没有解释 `--stable-ids` 如何避免 `R.java` 变化，只说它"加速构建"。
- 删除 stable ID 文件后没有验证 `R.java` 是否变化，或没有解释级联编译的原理。

---

## 习题 3：APK 解剖与自动化审计

### 参考答案

**Bash 脚本示例**：

```bash
#!/bin/bash
APK="$1"
if [ -z "$APK" ]; then
    echo "Usage: $0 <apk>"
    exit 1
fi

echo "=== APK Info ==="
aapt2 dump badging "$APK" | head -n 5

echo ""
echo "=== Resource Table Summary ==="
aapt2 dump resources "$APK" | head -n 20

echo ""
echo "=== Files > 1MB ==="
unzip -l "$APK" | awk 'NR>3 {print $1, $4}' | awk '$1 > 1048576 {print "WARNING: " $2 " is " $1 " bytes"}'

echo ""
echo "=== Dex Method Count ==="
apkanalyzer dex references "$APK" | tail -n 1
```

**减小 `libfoo.so` 体积的手段**：

1. **Strip debug symbols**：使用 `arm-linux-androideabi-strip` 或 `llvm-strip` 移除 `.so` 中的调试符号。
2. **按 ABI 分包**：在 `build.gradle` 中配置 `abiFilters`，只打包目标 ABI（如 `arm64-v8a`），Play Store 会通过 AAB 自动分发对应 ABI 的 APK。
3. **链接时优化（LTO）**：在 NDK 编译时开启 `-flto`，允许链接器跨模块优化，移除未使用的代码。
4. **使用更小的依赖库**：评估是否可以用更轻量的库替代当前的 C++ 依赖。
5. **压缩或迁移到 Asset Delivery**：对于不常用的大型 `.so`，可以考虑在运行时从 Play Asset Delivery 或自有 CDN 下载。

### 常见错误提醒

- 脚本没有检查 `aapt2` 或 `apkanalyzer` 是否存在，导致在未安装 SDK 工具的环境中报错。
- 只提到 `strip` 但没有提到 `abiFilters` 或 LTO，优化手段单一。
- 混淆了 `unzip -l` 输出的压缩前大小和压缩后大小，导致对大文件的判断不准确。

---

## 习题 4：阅读 AGP 源码 — Task Graph

### 参考答案

1. **`AppPlugin` 在配置阶段的主要职责**：
   - 创建并配置 `android {}` DSL 扩展（`ApplicationExtension`）。
   - 通过 `VariantManager` 注册所有变体（如 `debug`、`release`）。
   - 通过 `TaskManager` 为每个变体创建编译、打包、测试任务图。
   - 将签名配置、构建类型、产品风味等参数绑定到对应的 Task 输入。

2. **`packageRelease` 的直接上游任务**（至少 4 个）：
   - `MergeManifest`（合并后的清单文件）
   - `LinkApplicationAndroidResourcesTask`（AAPT2 link 输出）
   - `DexArchiveBuilderTask`（生成的 DEX 文件）
   - `MergeJavaResources`（合并的 Java 资源）
   - `MergeDebugNativeLibs` / `StripDebugDebugSymbols`（原生库）

3. **签名配置的注入方式**：
   签名配置通过 `SigningConfigProvider` 作为 **Task Input** 注入到 `packageRelease`（或 `ApkSignerTask`）中。AGP 使用 Gradle 的 Provider API 将 `SigningConfig` 对象声明为 Task 的输入属性，Gradle 会在执行阶段自动解析并传递。

4. **安全注册自定义任务依赖**：

```kotlin
tasks.named("packageRelease") {
    finalizedBy("uploadApkToPlatform")
}

tasks.register("uploadApkToPlatform") {
    dependsOn("packageRelease")
    doLast {
        // 上传逻辑
    }
}
```

使用 `finalizedBy` 可以确保无论 `packageRelease` 成功还是失败，上传任务都会被触发（如果只需要成功时触发，可以用 `dependsOn` 配合显式调用）。

### 常见错误提醒

- 认为签名配置是通过 `doFirst` 闭包注入的，实际上 AGP 使用的是 Task Input 和 Provider API。
- 使用 `tasks.whenTaskAdded` 动态注册任务，破坏配置缓存兼容性。
- 没有区分 `dependsOn` 和 `finalizedBy` 的语义差异。

---

## 习题 5：配置缓存修复

### 参考答案

**为什么破坏配置缓存**：

1. `System.getenv("BUILD_NUMBER")` 在配置阶段读取了环境变量。配置缓存要求配置阶段的输入是稳定且可序列化的，环境变量属于外部动态输入，会导致缓存失效。
2. `allprojects { ... }` 块在配置阶段遍历了所有子项目并修改了它们的配置。配置缓存不允许跨项目的动态配置，因为它无法保证子项目配置的独立性和可复现性。

**Provider API 改写**：

```kotlin
android {
    defaultConfig {
        versionCode = providers.environmentVariable("BUILD_NUMBER")
            .map { it.toInt() }
            .getOrElse(1)
    }
}
```

**迁移 `allprojects`**：

在 `settings.gradle.kts` 中使用 `pluginManagement` 和 `dependencyResolutionManagement`：

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
```

或者在 `buildSrc` 中创建 Convention Plugin，为所有模块统一应用仓库配置。

**构建时间对比**：

假设 clean build 后连续执行 3 次 `./gradlew assembleDebug`：

| 场景 | 平均耗时 |
|------|----------|
| 修复前（无配置缓存） | 45s |
| 修复后（配置缓存命中） | 12s |
| 提升 | 73% |

### 常见错误提醒

- 只移除了 `System.getenv` 但没有使用 `providers.environmentVariable`，仍然会在配置阶段触发立即求值。
- 将 `allprojects` 替换为 `subprojects`，但 `subprojects` 同样破坏配置缓存。
- 没有记录对比数据，仅凭感觉估算提升。

---

## 习题 6：Profiler 实战 — 内存泄漏定位

### 参考答案

**完整步骤**：

1. 在 Android Studio 中打开 Memory Profiler，选择目标进程。
2. 复现泄漏场景（如打开并关闭 `MainActivity`）。
3. 点击 "Force GC"，然后点击 "Dump Java Heap" 捕获堆转储。
4. 在 Heap Dump 视图中，按类名过滤 `MainActivity`。
5. 查看实例列表，如果 `MainActivity` 实例数量大于预期（如已关闭但仍有 1 个实例存活），选中该实例。
6. 在 "References" 面板中查看引用链（Reference Chain），找到导致泄漏的根节点（如 `MyApp.sBitmapCache`）。

**判断 12MB retained size 的构成**：

- 在 Dominator Tree 中选中 `MainActivity`，查看其直接子节点（outgoing references）。
- Shallow Size 是 Activity 对象本身的大小（通常几百 KB）。
- Retained Size 12MB 中，大部分是 Activity 内部引用链上的对象（如 `mDecor` -> `View` -> `BitmapDrawable` -> `Bitmap`）。
- 如果引用链显示 Activity 被外部静态缓存引用，则这 12MB 本质上是被外部"拖住"的，但物理上仍然是 Activity 及其子图占用的内存。

**三种修复方案**：

1. **替换为 `LruCache`**：限制缓存大小，并在 eviction 时释放 Bitmap。成本低，但不能解决 native 内存增长。
2. **使用 `WeakReference`**：缓存中只保存 `WeakReference<Bitmap>`。成本低，但 Bitmap 可能在显示时就被回收，需要配合磁盘缓存。
3. **生命周期感知自动清理**：在 `onDestroy()` 中主动从缓存中移除当前 Activity 关联的 Bitmap。成本高（需要维护 key 映射），但最彻底。

**Shallow Size vs Retained Size**：

- **Shallow Size**：对象本身占用的内存（不包括其引用的其他对象）。
- **Retained Size**：对象本身加上其独占引用的所有对象的总内存。如果该对象被 GC 回收，Retained Size 对应的内存都会被释放。

泄漏分析更关注 Retained Size，因为它代表了"如果修复这个泄漏，能回收多少内存"。

### 常见错误提醒

- 只捕获 Heap Dump 但没有先 Force GC，导致看到大量正常存活的对象，干扰判断。
- 认为 Shallow Size 就是泄漏的内存量，忽略了 Activity 通常持有大量视图和 Bitmap。
- 修复方案过于激进（如建议全面移除缓存），没有考虑业务需求和渐进式优化。

---

## 习题 7：AGP 8 迁移评估

### 参考答案

**AGP 8 的三项重大变更**：

1. **Namespace Enforcement**：每个模块必须在 `build.gradle` 中声明 `namespace`，与 `AndroidManifest.xml` 中的 `package` 属性解耦。如果未声明，构建会失败。
2. **Non-transitive R Class**：默认启用，模块间不再传递 R 类符号。如果模块 A 依赖模块 B，A 中直接引用 B 的资源 ID 会编译失败，必须通过 B 的 `R` 类全限定名引用或显式导出。
3. **R8 Full Mode**：默认启用更激进的代码优化，可能导致更多反射类被误删、更多 ProGuard 规则需要补充。

**迁移检查清单**：

- **编译前**：
  - 备份 `mapping.txt` 和构建配置。
  - 检查所有自定义 Gradle Plugin 和 Transform 的 AGP 8 兼容性。
  - 确认所有模块已声明 `namespace`。
- **编译中**：
  - 修复 `namespace` 缺失错误。
  - 修复跨模块 R 类引用（添加模块前缀或使用 `nonTransitiveRClass=false` 临时回退）。
  - 补充 R8 full mode 所需的 `-keep` 规则，运行 release 构建并完整回归测试。
- **编译后**：
  - 对比 APK 体积和构建时间。
  - 运行全量自动化测试（UI 测试、单元测试、Monkey 测试）。
  - 验证崩溃上报平台无新增 `NoClassDefFoundError` / `NoSuchMethodError`。

**Transform API 的挑战与应对**：

- AGP 8 正式废弃了 Transform API。自定义 Transform 需要迁移到 `AsmClassVisitorFactory`（通过 `androidComponents.onVariants` 注册）。
- 应对策略：
  1. 评估 Transform 是否可以用 R8/ProGuard 规则或编译器插件替代。
  2. 如果必须保留字节码操作，迁移到 `AsmClassVisitorFactory`，学习新的 Variant API 和 Instrumentation API。
  3. 如果迁移成本过高，可以暂时使用 AGP 7.4 的兼容模式，但应尽快制定迁移计划。

### 常见错误提醒

- 认为 AGP 8 的 `namespace` 只是可选优化，不了解它是强制要求。
- 迁移时只测试 debug 构建，忽略了 R8 full mode 在 release 构建中可能引入的问题。
- 对 Transform API 的废弃没有应对方案，导致升级被阻塞。
