# 第三十五天 课后练习

## 练习 1：启动优化实战
你拿到一个冷启动耗时 3.2 秒的 Demo App。通过 Systrace 分析发现，`Application.onCreate` 中依次初始化了 6 个 SDK（推送、统计、广告、地图、支付、分享），全部在主线程串行执行，耗时 1.8 秒。首屏 Activity 的 `setContentView` 使用了多层 `LinearLayout` 嵌套，测量耗时 1.2 秒。请完成以下任务：
1. 设计并实现一个启动器框架（TaskDispatcher），将这 6 个 SDK 按依赖关系并行初始化。已知：广告 SDK 依赖统计 SDK，支付 SDK 依赖推送 SDK，其余无依赖。
2. 将地图 SDK 和广告 SDK 延迟到首屏渲染完成后 2 秒再初始化。
3. 将首屏布局优化为 `ConstraintLayout`，并对比优化前后的 Systrace 截图和耗时数据。

## 练习 2：内存泄漏排查与修复
LeakCanary 报告了以下两个泄漏点：
1. `MainActivity` 被 `NetworkManager.sInstanceMap`（`HashMap<Context, NetworkManager>`）静态持有；
2. `RecyclerView.ViewHolder` 中创建了一个匿名 `Runnable`，通过 `Handler.postDelayed(this, 10000)` 延迟 10 秒执行图片加载状态的清除操作。如果用户在 10 秒内滑出该 Item 或退出页面，Activity 会被 `Runnable` 和 `Handler` 间接持有。
请完成以下任务：
1. 修复上述两个泄漏点，提供修改前后的代码对比；
2. 使用 Android Profiler 抓取 Heap Dump，验证修复后 `MainActivity` 实例是否在 GC 后被回收；
3. 说明为什么 `WeakHashMap` 可以解决问题 1，以及为什么静态内部类 + `removeCallbacks` 可以解决问题 2。

## 练习 3：UI 渲染优化
Demo App 的首页是一个商品列表 `RecyclerView`，每页 20 条数据。测试发现滑动时掉帧严重，Systrace 显示 `onBindViewHolder` 平均耗时 22ms。经过代码审查，发现以下问题：
1. `onBindViewHolder` 内部每次都会 `new SimpleDateFormat("yyyy-MM-dd HH:mm")`；
2. 价格字符串使用了复杂的 `SpannableString` 动态构建（改变字体大小和颜色）；
3. 商品图片使用 Glide 加载，但没有设置 `override()`，导致加载原始尺寸大图；
4. 列表 Item 根布局是 5 层 `LinearLayout` 嵌套；
5. 页面根布局和 `RecyclerView` 的父布局都设置了白色背景，导致 Overdraw。
请完成以下任务：
1. 逐条修复上述问题，提供关键代码片段；
2. 使用 GPU Overdraw 检测和 Systrace 分别记录优化前后的数据；
3. 将优化结果整理为对比表格（帧率、`onBindViewHolder` 耗时、Overdraw 占比）。

## 练习 4：包体积优化
Demo App 的 Release APK 为 82.3MB。使用 APK Analyzer 分析后，发现体积分布如下：
- `res/` 图片资源：48MB（全部为 PNG）；
- `lib/` 原生库：24MB（包含 `armeabi`、`armeabi-v7a`、`arm64-v8a`、`x86`、`x86_64`）；
- `classes.dex`：10.3MB（未开启 R8）；
- 其他：约 0MB。
请完成以下任务：
1. 将 `res/drawable-*` 中的 PNG 批量转换为 WebP（质量 80%），并计算节省的体积；
2. 开启 `minifyEnabled true` 和 `shrinkResources true`，对比 DEX 和资源体积变化；
3. 配置 `ndk.abiFilters` 仅保留 `arm64-v8a` 和 `armeabi-v7a`，计算 so 库体积变化；
4. 汇总所有优化项，输出最终的 APK 体积和各项节省比例。

## 练习 5：电量优化
Battery Historian 分析显示，Demo App 在后台每小时 GPS 唤醒 180 次，WakeLock 持有总时长 4200 秒/小时。代码审查发现：
1. `MainActivity.onResume` 中注册了 `FusedLocationProvider` 的高精度定位，但 `onPause` 中没有移除；
2. 文件下载 Service 中获取了 `PARTIAL_WAKE_LOCK`，但在下载异常中断时跳过了 `release()`；
3. 日志上报使用 `Handler.postDelayed(runnable, 60000)` 每分钟轮询一次服务器。
请完成以下任务：
1. 修复定位泄漏和 WakeLock 泄漏，提供安全封装代码；
2. 将日志上报轮询改造为 WorkManager 批量任务（每 15 分钟、仅在 Wi-Fi 下执行）；
3. 使用 Battery Historian 抓取优化前后的 bugreport，对比 GPS 唤醒次数和 WakeLock 时长，整理为数据表格。

## 练习 6：优化报告撰写
将上述 5 项优化的分析过程、关键代码改动、前后数据对比整理为一份完整的《性能优化报告》（Markdown 格式）。报告必须包含：
1. 问题现象描述和截图（可使用文字占位说明截图内容）；
2. 使用的分析工具和方法；
3. 每项优化的前后数据对比表格；
4. 关键代码 diff 或片段；
5. 后续监控建议（如何防止性能回退）。
