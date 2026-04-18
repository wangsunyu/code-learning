# 第三十三天 作业批改标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| WebP 转换实践 | 15% | 是否完成批量转换并输出清晰的体积对比报告 |
| R8 规则设计 | 20% | ProGuard 规则是否完整、准确，解释是否到位 |
| 源码理解深度 | 20% | 对 `aapt2`、R8 `Enqueuer`、资源 ID 结构的分析是否准确 |
| 动态模块设计 | 20% | 模块拆分是否合理，分发策略和降级方案是否可行 |
| ABI 过滤实现 | 15% | Gradle Task 是否正确检测并拦截非法 ABI |
| Assets 压缩方案 | 10% | 离线地图压缩与增量更新设计是否具备工程可行性 |

## 参考答案

### 练习 1
使用 Android Studio `Refactor → Convert to WebP`，选择有损 80%。输出报告应包含：
- 单张图片对比（原大小 / WebP 大小 / 节省百分比）
- 总大小对比和总节省百分比（通常在 25%–35%）
- 不适合转换的图片：小于 1KB 的图标（WebP 头开销占比高）、需要支持 API < 18 的透明 PNG（若使用无损 WebP 需 API 18+）。

### 练习 2
```proguard
# 保留 Gson 模型类字段和注解
-keep class com.example.app.data.model.** { *; }
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# 保留 Room 相关类
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao class *

# 保留 Retrofit 接口
-keep interface com.example.app.network.** { *; }

# 保留反射加载的插件入口
-keep class com.example.plugin.PluginEntry { *; }

# 保留行号
-keepattributes SourceFile,LineNumberTable
```
`minifyEnabled` 启用代码压缩，`shrinkResources` 依赖 R8 的可达性分析来判断哪些资源未被引用，因此必须同时开启。

### 练习 3
1. 资源 ID 结构 `0xPPTTNNNN`：`PP` = Package ID（默认 `0x7f`），`TT` = Type ID（如 `drawable`、`string`），`NNNN` = Entry ID（该类型下的第 N 个资源）。
2. R8 在代码压缩阶段输出 `usage.txt`，列出所有被代码引用的资源名称。`Shrinker.java` 读取该文件，将未引用的资源替换为占位文件，同时从 `resources.arsc` 中移除对应条目但保留 ID 槽位。
3. `shrinkResources` 需要知道哪些代码是“活的”，而这份分析由 R8/ProGuard 在 `minifyEnabled` 阶段完成。没有代码可达性分析，就无法判断资源是否安全删除。

### 练习 4
建议拆分为 3 个动态功能模块：
- `feature_ai_matting`：按需分发（AI 抠图模型 45MB），用户首次点击“智能抠图”时触发下载；
- `feature_4k_export`：按需分发（4K 引擎 25MB），用户首次选择 4K 分辨率时触发；
- `feature_premium_filters`：按需分发（15MB 素材），用户进入高级滤镜商店页时触发。

下载流程（Play Core API）：
```kotlin
val manager = SplitInstallManagerFactory.create(context)
val request = SplitInstallRequest.newBuilder()
    .addModule("feature_ai_matting")
    .build()
manager.startInstall(request)
    .addOnSuccessListener { /* 安装成功，跳转功能页 */ }
    .addOnFailureListener { /* 提示网络不佳，提供重试或取消 */ }
```
降级策略：网络不佳时显示进度条和预计剩余时间，允许后台下载；若下载失败，提供“仅使用基础功能”的入口。

### 练习 5
1. R8 从 `-keep` 规则、AndroidManifest 中声明的组件、JNI 方法、注解处理器入口等构建 root 集合，然后递归追踪这些 root 调用的所有方法。被追踪到的方法即为存活。
2. 如果仅通过反射使用且无任何 `-keep` 规则，R8 在构建调用图时无法发现该引用，会将其视为死代码并删除。运行时将抛出 `ClassNotFoundException`。
3. `@Keep` 注解的保留策略必须是 `RUNTIME`（`@Retention(AnnotationRetention.RUNTIME)`），否则 R8 在编译后无法看到该注解。此外，必须在 ProGuard 规则中保留该注解本身：`-keep @androidx.annotation.Keep class * { *; }`。

### 练习 6
```kotlin
// build.gradle.kts
androidComponents.onVariants { variant ->
    val task = project.tasks.register("checkAbi${variant.name.capitalize()}") {
        doLast {
            val allowed = setOf("arm64-v8a", "armeabi-v7a")
            val libDir = File(project.projectDir, "src/main/jniLibs")
            libDir.walkTopDown()
                .filter { it.extension == "so" }
                .forEach { file ->
                    val abi = file.parentFile.name
                    if (abi !in allowed) {
                        throw GradleException("非法 ABI: $abi, 文件: ${file.absolutePath}")
                    }
                }
        }
    }
    variant.artifacts.forScope(com.android.build.api.artifact.ScopedArtifact.PROJECT)
        .use(task)
        .toGet(com.android.build.api.artifact.SingleArtifact.APK)
}
```
（注：实际注册方式可能因 AGP 版本略有不同，核心逻辑是遍历 `jniLibs` 并校验 ABI 名称。）

### 练习 7
数据流图描述：
1. 构建阶段：Gradle Task 读取原始 JSON 切片 → gzip 压缩 → 输出到 `assets/map_data/`。
2. 首次启动：App 检测本地缓存目录是否存在地图数据，若不存在，从 `assets` 复制 gzip 文件到私有缓存目录并解压。
3. 增量更新：服务端维护每个地图切片的 MD5 列表。App 启动时拉取列表，对比本地缓存的 MD5，仅下载变更切片的 gzip 包，解压后覆盖本地文件。

关键代码点：
- 压缩：`GZIPOutputStream` 写入 `assets`；
- 解压：`GZIPInputStream` 读取并写入 `context.getCacheDir()`；
- 增量：使用 `OkHttp` 分片下载 + `WorkManager` 后台同步。

## 常见错误提醒

1. **混淆规则遗漏注解**：只保留了类，没保留 `@SerializedName` 注解，导致 Gson 反射找不到字段映射。
2. **WebP 质量设置过低**：为了追求体积，将质量设为 50% 以下，导致商品图片出现明显色块，影响转化率。
3. **动态模块循环依赖**：高级滤镜模块错误地依赖了 AI 抠图模块，导致用户安装滤镜时被迫下载 45MB 模型。
4. **ABI 过滤写错名称**：将 `arm64-v8a` 写成 `arm64_v8a`，导致所有 arm64 so 被过滤，Release 包在现代设备上崩溃。
5. **Assets 解压阻塞主线程**：首次启动时在 `Application.onCreate` 中同步解压 200MB 数据，导致 ANR。
