# 第五十三天 课后练习

## 练习 1：源码阅读题 — LeakCanary 的引用链分析

阅读 `shark.HeapAnalyzer` 或 LeakCanary 源码中的 `ShortestPathFinder`，回答以下问题：
1. LeakCanary 是如何从 hprof 文件中定位 GC Roots 的？它如何区分强引用、软引用、弱引用和虚引用？
2. "Dominator tree" 在泄漏分析中的作用是什么？请用通俗语言解释 "若节点 A 支配节点 B" 的含义。
3. 为什么有时 LeakCanary 报告的是 "Known library leak" 而不是应用代码泄漏？开发者应如何处理这类报告？

---

## 练习 2：性能实战题 — 修复一个真实泄漏

在 Day 52 的 `FeedAdapter` 或 `CollectionViewModel` 中，以下代码存在泄漏风险：

```java
// 泄漏代码示例
new OnItemClickListener() {
    @Override
    public void onItemClick(String itemId) {
        DetailActivity.start(activity, itemId); // activity 强引用
    }
}
```

请完成：
1. 说明这段代码为什么会泄漏，并画出简要的引用链（Adapter -> 匿名内部类 -> Activity）。
2. 将代码修复为接口回调模式，确保 Adapter 不持有 Activity 强引用。
3. 如果 Adapter 被 RecyclerView 缓存，而 RecyclerView 又被 Fragment 持有，完整的泄漏链是什么？

---

## 练习 3：编码题 — 全局异常处理与崩溃上报

实现以下组件（Java）：
1. `GlobalExceptionHandler`：实现 `Thread.UncaughtExceptionHandler`，在崩溃前将堆栈和最近 10 条日志写入本地文件 `/data/data/<pkg>/files/crash/`。
2. `ErrorBoundaryActivity`：崩溃后启动的透明 Activity，提示用户「应用遇到问题，是否发送报告」，提供「发送」和「重启应用」两个按钮。
3. 在 `Application.onCreate()` 中注册该 Handler，并保留系统默认 Handler 作为 fallback。说明为什么必须保留系统默认 Handler。

---

## 练习 4：编码题 — ANR 监控与主线程卡顿检测

实现一个轻量级 `AnrWatchDog`（Java）：
1. 当主线程连续 2 秒未响应时，记录当前所有线程的堆栈到本地文件 `/data/data/<pkg>/files/anr/`。
2. 提供开关，仅在 debug 和 beta 构建中启用，避免线上性能开销。
3. 说明为什么 `Looper.getMainLooper().setMessageLogging()` 也可以用来检测 ANR，但存在哪些局限性（至少 2 条）。

---

## 练习 5：综合优化报告

对 Day 50~52 构建的 App 进行以下测试并输出一份优化报告：
1. 使用 Android Profiler 记录滑动 Feed 列表时的内存曲线，分析是否存在内存抖动（Memory Churn）。
2. 使用 Systrace 记录从冷启动到首帧渲染的耗时，标出主线程阻塞点（如 Application.onCreate、Activity.onCreate、首帧 draw）。
3. 使用 Layout Inspector 检查详情页布局层级，给出扁平化建议（如将某处 RelativeLayout 替换为 ConstraintLayout 可减少多少层）。
4. 汇总 3 条最高优先级的优化项，并给出预计收益（如启动时间减少 X 秒、内存峰值降低 Y MB）与实施成本（高/中/低）。

---

## 练习 6：场景思考题 — 启动优化中的 Splash 策略

某团队为了优化冷启动，将大量初始化逻辑（网络配置、SDK 初始化、数据库预热）移到了 SplashActivity 中。结果冷启动时间没有明显改善，反而导致 Splash 页展示时间变长，用户投诉「打开 App 要卡很久」。请分析：
1. 这种优化思路的根本误区是什么？
2. 正确的启动优化原则是什么？请给出 3 条具体建议。
3. 如果某些初始化确实必须在主线程同步完成（如读取用户登录态），如何在不阻塞 UI 渲染的前提下处理？

---

## 练习 7：设计分析题 — 网络错误分类与统一处理

在新闻客户端中，网络错误可能在多个层级被捕获：Retrofit CallAdapter、Repository、UseCase、ViewModel、UI。请设计一套网络错误分类和统一处理方案，要求：
1. 定义至少 5 种网络错误类型（如连接失败、超时、服务器错误、解析错误、业务错误）。
2. 明确每一层的错误处理职责（哪一层捕获、哪一层转换、哪一层展示、哪一层上报）。
3. 对于「弱网环境下 Feed 列表加载失败」这一场景，说明 UI 层应如何优雅降级（不是简单弹 Toast）。
