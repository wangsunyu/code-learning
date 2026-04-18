# 第二天课后习题

## 习题 1：Happens-Before 证明（编码题）

你正在排查一个多线程初始化 bug：一个后台线程在 `Application.onCreate()` 中写入配置对象，另一个线程在 `Activity.onResume()` 中读取该对象，偶发读取到不完整状态。

要求：
1. 编写一个最小可复现的 Java 程序（可在 Android 设备或 ARM64 模拟器上运行），演示当共享标志位去掉 `volatile` 后，读取线程可能循环永远或观察到陈旧状态。
2. 使用 `volatile` 修复后，程序稳定通过。
3. 解释 `volatile` 在此场景中 enforcing 了哪一条 JMM happens-before 规则；并说明 ART 在 ARM64 上为此插入了什么级别的内存屏障。

---

## 习题 2：类加载器隔离（编码题 + 设计分析题）

你正在设计一个插件化框架，允许主 APK 动态加载插件 APK。插件中定义了接口 `com.example.PluginInterface`。

要求：
1. 创建两个 `DexClassLoader` 实例，指向同一个插件 APK。
2. 分别从两个加载器中加载 `com.example.PluginInterface`，证明 `class1.equals(class2)` 为 `false`。
3. 尝试将 `loader1` 创建的实例强制转换为 `loader2` 加载的类，捕获并打印 `ClassCastException` 信息。
4. 编写一个安全跨边界调用工具 `Bridge.invoke(loader, className, methodName, args)`，该工具只能使用基本类型、`String`、或 `android.os.Bundle` 作为参数和返回值。
5. 讨论：如果你的插件框架需要支持接口回调（插件调用主 APK 的接口），应该如何设计类加载器层级，才能避免 `ClassCastException`？

---

## 习题 3：GC 日志与掉帧分析（场景思考题）

你负责优化一个图片浏览应用的滑动流畅度。测试同学在低端机上发现快速滑动时频繁掉帧。

要求：
1. 设计一套完整的采集方案：使用 `adb shell dumpsys meminfo <package> -d`、`adb logcat -s dalvikvm`（或 `art` 标签）、`adb shell dumpsys gfxinfo` 三种工具。
2. 假设你采集到了以下日志片段：
   ```
   I art     : Concurrent partial GC freed 1042KB, 35% free, 12MB/18MB, paused 1.234ms total 45.678ms
   I art     : WaitForGcToComplete blocked Alloc on HeapTrim for 8.456ms
   ```
   请逐条解释这些日志的含义，并指出哪一条更可能导致掉帧。
3. 给出三种针对性的优化方案，按实施难度从低到高排序，并说明预期收益。

---

## 习题 4：阅读 AOSP 源码（源码阅读题）

打开 AOSP 源码中的 `art/runtime/gc/collector/concurrent_copying.cc`，定位 `ProcessMarkStack` 函数。

要求：
1. 用中文写出该函数的核心职责（不少于 3 条）。
2. 解释什么是 read barrier，它在并发复制 GC 中解决了什么问题。
3. 假设 mutator 线程在 GC 期间执行了以下代码：
   ```java
   Object ref = someField; // 读取对象引用
   ```
   从 ART 源码层面描述，这一行代码在 GC 期间可能触发什么额外操作。
4. 对比 HotSpot 的 G1/Shenandoah 使用的 SATB（Snapshot-At-The-Beginning）屏障，说明 ART 的 read barrier 与它们的根本差异。

---

## 习题 5：内存泄漏狩猎（场景思考题）

你接手了一个老项目，其 `Application` 子类中有一个静态缓存：

```java
public class MyApp extends Application {
    public static HashMap<String, Bitmap> sBitmapCache = new HashMap<>();
}
```

图片从网络加载后存入该缓存，但从未调用 `bitmap.recycle()`，也没有大小限制。

要求：
1. 使用 Android Studio Memory Profiler 的描述语言，说明你会如何定位 dominator path 到该泄漏源。
2. 给出三种具体修复方案，按工程成本从低到高排序，并分析各自的副作用。
3. 讨论：如果将这些 Bitmap 改为存储在 `LruCache<String, WeakReference<Bitmap>>` 中，是否一定能解决 OOM？为什么？
4. 解释 ART 老年代的“非压缩”特性如何加剧了此类长期存活大对象的内存问题。

---

## 习题 6：Dalvik 与 ART 的编译模型对比（设计分析题）

你正在向团队做技术分享，需要解释为什么同一个 APK 在 Android 4.4 和 Android 14 上的安装时间与首次启动性能差异巨大。

要求：
1. 绘制一张对比表，包含：编译时机、生成的运行时文件、启动速度、峰值性能、GC 模型。
2. 解释现代 Android（10+）的 Profile-Guided JIT/AOT 混合编译流程：从安装到运行再到后台优化，完整生命周期。
3. 分析：如果用户在安装应用后立即打开，体验的是 JIT 编译后的代码还是 AOT 编译后的代码？这与应用是否被 Google Play 的 "App Bundle + Play Asset Delivery" 预处理有什么关系？

---

## 习题 7：Hidden API 与反射边界（场景思考题）

你的项目中有一段反射代码，用于访问 `android.app.ActivityThread` 的私有字段 `mInstrumentation`：

```java
Field f = ActivityThread.class.getDeclaredField("mInstrumentation");
f.setAccessible(true);
```

在 Android 9（API 28）上，这段代码在部分设备上开始抛出 `NoSuchFieldException`。

要求：
1. 解释 Google 从 API 28 开始引入的 Hidden API Restrictions 机制，包括 greylist、blacklist、whitelist 的区别。
2. 说明为什么 `setAccessible(true)` 在 greylist 成员上可能仍然工作，但在 blacklist 成员上会失败。
3. 给出三种工程化替代方案，使代码不再依赖该私有字段。
