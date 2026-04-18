# 第三十五天：周末项目 — 对一个 Demo App 进行全面性能优化并输出优化报告

## 项目目标

通过对一个存在多方面性能问题的 Demo App 进行系统化优化，掌握从问题发现、根因分析、方案实施到效果验证的完整性能优化方法论。最终输出一份结构清晰、数据量化、可复现的《性能优化报告》。

## 问题 Demo 描述

该 Demo 是一个模拟电商首页的 Android 应用，存在以下已知问题：

1. **启动慢**：冷启动超过 3 秒，`Application.onCreate` 中串行初始化大量 SDK（推送、统计、广告、地图、支付）。
2. **内存泄漏**：`MainActivity` 被某静态 `HashMap` 持有引用，LeakCanary 持续报警；`RecyclerView` 的 `ViewHolder` 中使用了匿名内部类 `Runnable`，导致短生命周期对象被长生命周期线程持有。
3. **UI 卡顿**：首页 `RecyclerView` 列表滑动掉帧（平均 38fps），Systrace 显示 `onBindViewHolder` 耗时超过 16ms；页面背景存在多层重叠绘制，GPU Overdraw 检测显示大面积 3x+ 红色区域。
4. **包体积大**：Release APK 超过 80MB，包含大量未使用的资源图片、重复引用的第三方 so 库（同时包含 `armeabi`、`armeabi-v7a`、`arm64-v8a`、`x86`、`x86_64`），以及未开启 R8 压缩。
5. **耗电异常**：后台持续请求高精度 GPS 定位（即使用户已退出首页），`WakeLock` 在下载任务异常中断时未释放。

## 优化任务清单

### 1. 启动优化（25%）

- 使用 Systrace / Perfetto 录制冷启动 trace，定位 `Application.onCreate` 和首个 `Activity` 生命周期中的耗时点。
- 将非必要 SDK 初始化延迟到首屏渲染后或首次使用时（懒加载）。
- 实现启动器框架（TaskDispatcher / Startup），对无依赖的初始化任务进行异步并行执行，对有依赖的任务进行拓扑排序串行执行。
- 接入 Android 12+ `SplashScreen` API，减少用户感知的白屏时间。

### 2. 内存优化（25%）

- 使用 LeakCanary 和 Android Profiler 的 Heap Dump 定位泄漏源。
- 修复静态引用：将静态 `HashMap<Context, ...>` 改为 `WeakHashMap<Context, ...>` 或完全移除静态持有。
- 修复匿名内部类泄漏：将 `Runnable` 改为静态内部类，并在外部生命周期结束时取消任务。
- 优化 Bitmap 加载：使用 `inSampleSize` 按目标尺寸解码，引入 `LruCache` 缓存已解码图片。

### 3. UI 渲染优化（20%）

- 使用 GPU Overdraw 检测，移除不必要的背景层（如 `RecyclerView` 父布局和 Item 布局的重复背景色）。
- 将复杂嵌套布局（多层 `LinearLayout` 嵌套）替换为 `ConstraintLayout`，降低 View 层级和测量成本。
- 优化 `RecyclerView.onBindViewHolder`：
  - 移除耗时操作（如 `SimpleDateFormat` 创建、`SpannableString` 复杂构建）。
  - 使用 `DiffUtil` 或 `ListAdapter` 替代 `notifyDataSetChanged()`。
  - 对图片加载使用 Glide 的 `override(targetW, targetH)` 和 `diskCacheStrategy`。

### 4. 包体积优化（15%）

- 将 `res/drawable-*` 中的 PNG 图片批量转换为 WebP（有损 80%）。
- 开启 `minifyEnabled true`、`shrinkResources true`、`zipAlignEnabled true`。
- 配置 `ndk.abiFilters` 仅保留 `arm64-v8a` 和 `armeabi-v7a`，移除未使用的 ABI。
- 使用 APK Analyzer 识别并删除未使用的资源文件和重复 so 库。

### 5. 电量优化（15%）

- 使用 Battery Historian 分析后台耗电曲线，定位 GPS 和 WakeLock 的异常持有时间段。
- 将高精度持续定位改为：`FusedLocationProvider` + 地理围栏（Geofencing）或批量定位策略。
- 确保 `WakeLock` 在 `try/finally` 中成对释放，并使用带超时的 `acquire(long timeout)`。
- 将后台轮询任务迁移到 `WorkManager`，利用系统批处理降低无线电唤醒次数。

## 交付物

1. **优化后的源代码**：整理为可编译运行的项目，关键优化点添加注释说明。
2. **《性能优化报告》**（Markdown 或 PDF），必须包含以下内容：
   - 问题现象截图（Systrace、Profiler、LeakCanary、GPU Overdraw、APK Analyzer、Battery Historian）。
   - 分析工具与过程说明。
   - 优化前后数据对比（量化表格）。
   - 关键代码改动说明（diff 或代码片段）。
   - 后续监控建议（如何防止性能回退）。

## 报告模板结构

```markdown
# 性能优化报告

## 1. 启动优化
- 优化前：冷启动 3200ms（Application 1800ms + Activity 1400ms）
- 优化后：冷启动 850ms（Application 300ms + Activity 550ms）
- 手段：
  - 使用 TaskDispatcher 将 5 个 SDK 初始化并行化；
  - 将地图 SDK 和广告 SDK 延迟到首屏渲染后 2 秒执行；
  - 接入 SplashScreen API。

## 2. 内存优化
- 泄漏点 1：`NetworkManager.sInstanceMap` 静态持有 `MainActivity`。
  - 修复：改为 `WeakHashMap<Context, NetworkManager>`。
- 泄漏点 2：`ViewHolder` 中的匿名 `Runnable` 被 `Handler` 延迟 10 秒执行，期间 Activity 被销毁。
  - 修复：使用静态内部类 `ClearTask`，并在 `onViewRecycled` 中调用 `handler.removeCallbacks(clearTask)`。
- 优化前：Heap Dump 峰值 186MB；优化后：峰值 112MB。

## 3. UI 渲染优化
- 优化前：滑动平均帧率 38fps，`onBindViewHolder` 平均 22ms，Overdraw 3x+ 占比 45%。
- 优化后：滑动平均帧率 58fps，`onBindViewHolder` 平均 4ms，Overdraw 1x 占比 92%。
- 手段：
  - 将 6 层 `LinearLayout` 嵌套替换为 `ConstraintLayout`；
  - 移除 `RecyclerView` 父布局和 Item 的重复背景；
  - 在 `onBindViewHolder` 外预创建 `SimpleDateFormat` 和 `SpannableStringBuilder`。

## 4. 包体积优化
- 优化前：Release APK 82.3MB（resources 48MB + native libs 24MB + DEX 10MB）。
- 优化后：Release APK 41.7MB（resources 19MB + native libs 11MB + DEX 8MB）。
- 手段：
  - PNG 转 WebP 节省 23MB；
  - 开启 R8 和 shrinkResources 节省 4MB；
  - ABI 过滤节省 10MB；
  - 移除未使用资源节省 4.6MB。

## 5. 电量优化
- 优化前：后台每小时 GPS 唤醒 180 次，WakeLock 持有总时长 4200 秒/小时。
- 优化后：后台每小时 GPS 唤醒 6 次，WakeLock 持有总时长 45 秒/小时。
- 手段：
  - 退出首页后移除 `FusedLocationProvider` 的更新请求；
  - 使用 `WakeLock.acquire(30_000)` 替代无超时版本；
  - 将日志上报从 `Handler.postDelayed` 轮询改为 `WorkManager` 每 15 分钟批量上传。

## 6. 后续监控建议
- 在 CI 中集成 APK Analyzer，设置 APK 体积阈值告警（如超过 50MB 自动阻断合并）。
- 每周运行 LeakCanary 自动化测试，捕获新引入的内存泄漏。
- 使用 Firebase Performance Monitoring 持续追踪冷启动时间和帧率。
```

## 最佳实践

1. 优化前务必使用工具量化基线数据，避免“感觉优化了”但无法证明效果。
2. 每次只优化一个维度，验证效果后再进行下一项，防止多变量干扰导致无法归因。
3. 所有涉及生命周期和引用的修复，必须在旋转屏幕、低内存杀进程、后台切换等场景下复测。
4. Release 包的优化效果必须在 Release 构建上验证，Debug 构建的 ProGuard 关闭、额外日志和调试符号会掩盖真实数据。
5. 性能优化报告不仅是交付物，更是团队知识沉淀。报告中应包含“为什么这里会慢/漏/卡”的根因分析，而不仅仅是改了什么代码。

## 常见坑点

1. 为了消除 Overdraw，简单地给根布局设置 `android:background="@null"`，却导致页面整体背景透明，透出下方 Activity。
2. 使用 `android:hardwareAccelerated="false"` 来“解决”卡顿，这是饮鸩止渴，会严重降低整体渲染性能。
3. 用 `tools:ignore="UnusedResources"` 绕过 Lint 警告，而不是真正删除未使用资源。
4. 在 `Application.onCreate` 中为了“优化启动”将所有初始化放到子线程，却导致某些 SDK 要求必须在主线程初始化，引发崩溃。
5. 只在模拟器或高端旗舰机上测试优化效果，忽略了中低端设备（如 4GB RAM、低端 SoC）上的真实表现。

## 知识延伸

- **Baseline Profile**：在优化的基础上，为应用生成 Baseline Profile，让 ART 在首次启动时即使用 AOT 编译，进一步缩短启动时间。
- **Macrobenchmark 库**：使用 Jetpack Macrobenchmark 在 CI 中自动化测量启动时间、滚动帧率和编译状态，建立性能回归防线。
- **Perfetto 高级分析**：学习使用 Perfetto SQL 查询 trace 数据，编写自定义查询分析特定方法的调用频率和耗时分布。
