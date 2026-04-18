# 第三十五天 作业批改标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| 启动优化 | 20% | TaskDispatcher 设计是否合理，延迟加载策略是否正确，数据对比是否清晰 |
| 内存优化 | 20% | 泄漏修复是否彻底，Heap Dump 验证是否到位，原理说明是否准确 |
| UI 渲染优化 | 20% | 问题修复是否全面，帧率和 Overdraw 数据是否有量化对比 |
| 包体积优化 | 20% | WebP 转换、R8 配置、ABI 过滤是否完整，体积计算是否准确 |
| 电量优化 | 10% | 定位和 WakeLock 泄漏是否修复，WorkManager 改造是否正确 |
| 报告质量 | 10% | 报告结构是否清晰，数据是否量化，是否包含后续监控建议 |

## 参考答案

### 练习 1
TaskDispatcher 核心设计：
- 无依赖任务（推送、统计、分享）优先级为 0，并行执行；
- 广告 SDK 优先级为 1，内部检查统计 SDK 是否已完成；
- 支付 SDK 优先级为 1，内部检查推送 SDK 是否已完成；
- 地图 SDK 延迟到首屏后 2 秒通过 `Handler.postDelayed` 或协程 `delay` 执行。

```kotlin
TaskDispatcher()
    .addTask(InitAnalyticsTask(priority = 0))
    .addTask(InitPushTask(priority = 0))
    .addTask(InitShareTask(priority = 0))
    .addTask(InitAdsTask(priority = 1, dependencies = listOf("analytics")))
    .addTask(InitPaymentTask(priority = 1, dependencies = listOf("push")))
    .start()

// 延迟初始化
lifecycleScope.launch {
    delay(2000)
    MapSdk.init()
}
```

### 练习 2
修复 1：将 `HashMap` 改为 `WeakHashMap`。
```kotlin
private val sInstanceMap = WeakHashMap<Context, NetworkManager>()
```
`WeakHashMap` 的键是弱引用，当 `MainActivity` 不再被强引用时，GC 会自动回收该键值对。

修复 2：使用静态内部类 + `removeCallbacks`。
```kotlin
class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    private val handler = Handler(Looper.getMainLooper())
    private var clearTask: ClearTask? = null

    fun bind(item: Item) {
        clearTask?.let { handler.removeCallbacks(it) }
        clearTask = ClearTask(imageView).also { handler.postDelayed(it, 10000) }
    }

    private class ClearTask(val imageView: ImageView) : Runnable {
        override fun run() {
            imageView.setImageDrawable(null)
        }
    }
}
```
静态内部类不持有外部 `Activity` 引用。在 `ViewHolder` 被回收或页面销毁时，调用 `removeCallbacks` 取消未执行的延迟任务。

### 练习 3
逐条修复：
1. `SimpleDateFormat` 改为 `ThreadLocal` 缓存或预创建：
   ```kotlin
   private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
   ```
2. `SpannableString` 改为在 `onBind` 外预构建 `SpannableStringBuilder`，或改用 `HtmlCompat.fromHtml`（若格式简单）。
3. Glide 加载增加 `override(width, height)` 和 `diskCacheStrategy(DiskCacheStrategy.ALL)`。
4. 将 5 层 `LinearLayout` 替换为单层 `ConstraintLayout`。
5. 移除 `RecyclerView` 父布局的重复白色背景，仅保留最外层根布局背景。

数据对比示例：
| 指标 | 优化前 | 优化后 |
|------|--------|--------|
| 滑动平均帧率 | 38fps | 58fps |
| onBindViewHolder 平均耗时 | 22ms | 4ms |
| Overdraw 3x+ 占比 | 45% | 3% |
| Overdraw 1x 占比 | 48% | 92% |

### 练习 4
体积优化计算示例：
- PNG 转 WebP：48MB → 约 19MB（节省 29MB，约 60%）；
- R8 + shrinkResources：DEX 10.3MB → 6.5MB，资源额外节省 2MB；
- ABI 过滤（保留 2 个 ABI）：24MB → 约 11MB（节省 13MB）；
- 最终 APK：82.3MB → 约 38MB（总节省 44MB，约 54%）。

### 练习 5
定位修复：在 `onPause` 中调用 `fusedLocationClient.removeLocationUpdates(callback)`。

WakeLock 安全封装：
```kotlin
fun PowerManager.WakeLock.safeUse(timeoutMs: Long = 30000, block: () -> Unit) {
    acquire(timeoutMs)
    try {
        block()
    } finally {
        if (isHeld) release()
    }
}
```

WorkManager 改造见 Day 34 参考答案。

电量数据对比示例：
| 指标 | 优化前 | 优化后 |
|------|--------|--------|
| 后台 GPS 唤醒/小时 | 180 次 | 6 次 |
| WakeLock 持有/小时 | 4200 秒 | 45 秒 |

### 练习 6
优秀报告应包含：
- 每个优化项的问题截图（或文字说明截图内容）；
- 工具链（Systrace、Profiler、LeakCanary、APK Analyzer、Battery Historian）的使用过程；
- 量化的前后对比表格；
- 关键代码 diff；
- 后续监控建议（CI 集成、自动化测试、Firebase Performance Monitoring）。

## 常见错误提醒

1. **TaskDispatcher 未处理依赖关系**：虽然声称并行化，但广告 SDK 在统计 SDK 完成前就执行，导致初始化失败或崩溃。
2. **WeakHashMap 的值强引用 Activity**：如果 `NetworkManager` 内部又持有 `Context`，即使 `WeakHashMap` 的键是弱引用，Activity 仍无法回收。应确保 `NetworkManager` 使用 `ApplicationContext`。
3. **只改布局未改 onBind 耗时**：ConstraintLayout 优化了测量时间，但 `onBindViewHolder` 中仍每次创建 `SimpleDateFormat`，帧率提升有限。
4. **R8 规则遗漏导致崩溃**：开启 `minifyEnabled` 后未保留 Gson 模型类字段名，导致 JSON 解析全为 null。
5. **Battery Historian 数据抓取不完整**：只抓取了几分钟的 bugreport，无法代表后台一小时的耗电行为，数据缺乏说服力。
