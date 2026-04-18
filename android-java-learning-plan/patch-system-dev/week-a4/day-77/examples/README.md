# Day 77 示例代码说明

## 文件列表

| 文件 | 说明 |
|------|------|
| `ConcurrencyComparison.java` | 命令行演示 volatile、sync、AtomicInteger 的差异 |
| `VolatileVisibilityDemo.java` | 命令行验证 volatile 可见性 |
| `ConcurrentStatsCollector.java` | 无锁并发统计收集器 |
| `StatsCollectorBenchmark.java` | AtomicInteger 与 synchronized 性能对比 |
| `AtomicCounterActivity.java` | Android App：AtomicInteger 计数 + volatile 状态标志 |
| `res/layout/activity_atomic_counter.xml` | 计数器界面布局 |

## 如何运行

### 命令行示例

1. 在 Android Studio 中创建一个新的 Java Library 模块。
2. 将 Java 文件复制到模块源码目录。
3. 右键 → Run 'xxx.main()'。

> 注意：`ConcurrencyComparison.java` 和 `StatsCollectorBenchmark.java` 仅使用标准 Java 并发库，可在纯 Java 环境运行。

### Android App 示例（AtomicCounterActivity）

1. 在 Android Studio 中创建一个新项目（Empty Views Activity）。
2. 将 `AtomicCounterActivity.java` 复制到 `app/src/main/java/com/example/day77/`。
3. 将布局 XML 复制到 `app/src/main/res/layout/`。
4. 在 `AndroidManifest.xml` 中将主 Activity 改为 `AtomicCounterActivity`。
5. Build → Run。

## 观察重点

- 命令行示例中，观察 `volatile` 不加时的结果错误率（可能需要运行多次）。
- 性能对比中，观察 `AtomicInteger` 与 `synchronized` 的耗时差距（线程数越多差距越大）。
- Android App 中，点击"启动 4 线程"后，观察计数器是否稳定增长；点击"停止"后，所有线程是否正确退出。
