# 第二天习题逐题讲解与评分标准

## 评分标准（共 7 题，满分 100 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| JMM 与内存屏障理解 | 20% | 能否准确解释 happens-before、volatile 的 ART 实现、ARM64 屏障 |
| 类加载器与隔离边界 | 20% | 是否正确演示 ClassLoader 隔离、安全桥接、插件回调设计 |
| GC 与性能分析 | 20% | 能否读懂 GC 日志、关联掉帧、提出可落地的优化 |
| 源码阅读能力 | 20% | 对 AOSP `concurrent_copying.cc` 和 ClassLoader 链的描述是否准确 |
| 工程化与迁移思维 | 20% | 修复方案是否考虑成本、副作用、长期可维护性 |

---

## 习题 1：Happens-Before 证明

### 参考答案

```java
public final class VisibilityDemo {
    private volatile boolean ready = false;
    private int value = 0;

    public void runDemo() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);

        Thread writer = new Thread(() -> {
            value = 42;          // 普通写
            ready = true;        // volatile 写
            latch.countDown();
        });

        Thread reader = new Thread(() -> {
            while (!ready) {     // volatile 读
                // busy wait
            }
            if (value != 42) {
                throw new AssertionError("Stale read: value=" + value);
            }
        });

        reader.start();
        writer.start();
        latch.await();
        reader.join(1000);
        if (reader.isAlive()) {
            reader.interrupt();
            throw new AssertionError("Reader hung — likely missing happens-before");
        }
    }
}
```

### 核心思路分析

- 去掉 `volatile` 后，`ready` 的写和读之间没有 happens-before 关系。编译器和 CPU 可能重排序（将 `ready = true` 提前到 `value = 42` 之前），或者 reader 线程将 `ready` 缓存到寄存器，导致永远看不到更新。
- `volatile` 在这里 enforcing 的是 **volatile 变量规则**：对 `ready` 的写 happens-before 后续对 `ready` 的读。由于 happens-before 具有传递性，`value = 42`（在 `ready = true` 之前）也 happens-before reader 线程读取 `value`。
- 在 ARM64 上，ART 为 `volatile` 读通常生成 `ldar`（load-acquire）指令，为 `volatile` 写生成 `stlr`（store-release）指令。这确保了该变量周围的内存操作不会被重排序到屏障之外。

### 常见错误提醒

- 只说明 `volatile` 保证“可见性”，但没有提到 happens-before 规则和重排序。
- 误以为 `synchronized` 和 `volatile` 可以互换使用。
- 没有提到 ARM64 与 x86 在内存模型和屏障成本上的差异。

---

## 习题 2：类加载器隔离

### 参考答案

```java
public final class ClassLoaderIsolation {
    public static void demonstrate(String apkPath, String optimizedDir) throws Exception {
        ClassLoader parent = ClassLoaderIsolation.class.getClassLoader();
        DexClassLoader loader1 = new DexClassLoader(apkPath, optimizedDir, null, parent);
        DexClassLoader loader2 = new DexClassLoader(apkPath, optimizedDir, null, parent);

        Class<?> c1 = loader1.loadClass("com.example.PluginInterface");
        Class<?> c2 = loader2.loadClass("com.example.PluginInterface");

        if (c1.equals(c2)) {
            throw new AssertionError("Classes should not be equal across loaders");
        }

        Object instance1 = c1.getDeclaredConstructor().newInstance();
        try {
            Object casted = c2.cast(instance1);
            throw new AssertionError("Cast should have failed");
        } catch (ClassCastException expected) {
            // 预期行为
        }
    }

    public static Object invokeAcrossBoundary(
            DexClassLoader targetLoader,
            String className,
            String methodName,
            Object... args
    ) throws Exception {
        Class<?> clazz = targetLoader.loadClass(className);
        for (var method : clazz.getDeclaredMethods()) {
            if (method.getName().equals(methodName) && method.getParameterCount() == args.length) {
                Object instance = clazz.getDeclaredConstructor().newInstance();
                return method.invoke(instance, args);
            }
        }
        throw new NoSuchMethodException(methodName);
    }
}
```

### 核心思路分析

- Android 中类的唯一标识是 `(name, defining ClassLoader)`。两个不同的 `DexClassLoader` 即使加载同一个 DEX，也会生成不同的 `Class` 对象。
- 跨边界通信不能使用直接类型转换，只能依赖反射、基本类型、`String`、或 `Bundle`（因为 `Bundle` 由 `BootClassLoader` 加载，双方都能识别）。
- 如果插件需要回调主 APK 的接口，正确的做法是：将该接口定义在一个 **双方共享的公共库** 中，并由主 APK 的 `PathClassLoader` 作为父加载器传递给插件的 `DexClassLoader`。这样插件加载该接口时会委托给父加载器，确保双方使用的是同一个 `Class` 对象。

### 常见错误提醒

- 试图用接口直接做跨加载器回调，导致 `ClassCastException`。
- 没有理解双亲委派模型的重要性：父加载器优先加载共享类。
- 安全桥接工具中使用了非基本类型的自定义对象作为参数。

---

## 习题 3：GC 日志与掉帧分析

### 参考答案

**采集方案**：

1. `adb shell dumpsys meminfo <package> -d`：查看 Java Heap、Native Heap、Graphics 的实时占用和 GC 次数。
2. `adb logcat -s dalvikvm`（旧版本）或 `adb logcat -s art`（ART）：捕获 GC 事件日志，包括 GC 类型、释放内存、暂停时间、总耗时。
3. `adb shell dumpsys gfxinfo <package>`：获取帧渲染时间线，计算掉帧率（jank percentage）和 95 分位帧时间。

**日志解读**：

- `Concurrent partial GC freed 1042KB... paused 1.234ms total 45.678ms`：这是一次并发部分 GC，总耗时 45ms，但暂停仅 1.2ms。暂停时间短，对帧率影响小。
- `WaitForGcToComplete blocked Alloc on HeapTrim for 8.456ms`：分配线程因为 GC 正在进行而被阻塞了 8.4ms。如果这发生在主线程的 UI 分配路径上，直接意味着掉帧（超过 16ms 预算的一半）。

**结论**：第二条日志更可能导致掉帧，因为它是 mutator 线程（可能是主线程）的实际阻塞时间。

**优化方案**（从低到高）：

1. 减少图片解码尺寸和 Bitmap 缓存池大小，降低分配频率。（成本低，收益中等）
2. 将大图加载和 Bitmap 解码移到后台线程，并使用 `inBitmap` 复用。（成本中等，收益高）
3. 引入自定义对象池（如 `RecyclerView` 的 ViewHolder 池、字节数组池），彻底消除高频临时对象分配。（成本高，收益最高）

### 常见错误提醒

- 只看 `total` 时间而忽略 `paused` 时间和 `WaitForGcToComplete` 阻塞时间。
- 建议调用 `System.gc()` 来“优化”GC，这是反模式，会强制触发 STW。
- 提出的优化方案过于笼统，没有针对“图片浏览 + 快速滑动”的具体场景。

---

## 习题 4：阅读 AOSP 源码

### 参考答案

`ProcessMarkStack` 的核心职责：

1. 从标记栈（mark stack）中弹出“灰色”对象。
2. 遍历该对象的引用字段，将未被标记的子对象标记为灰色并压入栈。
3. 将当前对象标记为黑色，表示其自身和全部引用都已被处理。
4. 在并发复制 GC 中，同时负责将对象从 from-space 复制到 to-space，并设置 forwarding pointer。

**Read barrier**：读屏障是 mutator 线程在读取对象引用时插入的一段检查逻辑。在并发复制 GC 中，对象可能被 GC 线程移动到新地址。读屏障检查被引用对象是否带有 forwarding pointer；如果有，就返回新地址，确保 mutator 始终访问到有效的对象副本。

**mutator 代码 `Object ref = someField;` 的额外操作**：

在 GC 期间，这行代码对应的机器码会插入 read barrier。ART 会检查 `someField` 指向的对象是否已被移动。如果已移动，则通过 forwarding pointer 获取新地址，并可能原子性地更新 `someField` 本身（self-healing pointer）。

**与 HotSpot G1/Shenandoah 的差异**：

- HotSpot 的 SATB 使用 **write barrier**（写屏障）：在 mutator 修改引用时记录旧引用，确保 GC 基于快照完成标记。
- ART 使用 **read barrier**：在 mutator 读取引用时拦截，直接处理对象移动。这是两种完全不同的并发 GC 架构：SATB 允许对象浮动垃圾（floating garbage），但不需要在每次读时检查；read barrier 消除了浮动垃圾，但增加了每次读引用的开销。

### 常见错误提醒

- 将 read barrier 与 write barrier 混淆。
- 没有解释 forwarding pointer 的作用。
- 认为 `ProcessMarkStack` 是 STW 的，实际上在并发复制 GC 中它是与 mutator 并发运行的。

---

## 习题 5：内存泄漏狩猎

### 参考答案

**Profiler 定位步骤**：

1. 在 Android Studio Memory Profiler 中捕获 Java Heap dump。
2. 使用 "Dominator Tree" 视图，按 retained size 排序，找到最大的 `Bitmap` 实例。
3. 查看 "References" 路径，确认这些 `Bitmap` 是否被 `MyApp.sBitmapCache` 直接引用。
4. 如果 `Bitmap` 被 `ImageView` 引用，而 `ImageView` 又被 `Activity` 引用，再被 `sBitmapCache` 引用，则 dominator path 为：`MyApp -> sBitmapCache -> Activity -> ImageView -> Bitmap`。

**修复方案**（从低到高）：

1. 将 `HashMap` 替换为 `LruCache<String, Bitmap>`，设置最大容量（如 4MB）。成本低，能限制内存上限，但不回收 native 内存。（副作用：大 Bitmap 仍可能撑满 LruCache 的预算）
2. 在 `LruCache.entryRemoved()` 中调用 `bitmap.recycle()`，主动释放 native 内存。成本中等，能防止 native heap 增长，但 `recycle()` 后若仍有引用会导致 crash。（副作用：需要确保所有 UI 引用在移除前已断开）
3. 使用 `WeakReference` 缓存 + 磁盘二级缓存（如 Glide 的模型）。成本高，但最健壮：Bitmap 不再被 View 引用时会被 GC 自动回收，磁盘缓存保证下次能快速加载。（副作用：实现复杂，需要处理缓存穿透和磁盘 IO）

**`LruCache<String, WeakReference<Bitmap>>` 能否解决 OOM？**

不一定。`WeakReference` 确实能在 Bitmap 不再被强引用时让 GC 回收它，但问题在于：如果 `ImageView` 仍在屏幕上显示，它就持有 Bitmap 的强引用，WeakReference 不会起任何作用。如果列表很长且每个 item 都是大图，同时存在的强引用仍然可能撑爆内存。因此，根本解决方案是限制并发加载数量和图片解码尺寸，而不是仅靠引用类型。

**ART 老年代非压缩的影响**：

ART 老年代 GC 是并发的，但非压缩的。这意味着长期存活的大对象（如缓存中的 Bitmap）会在老年代中留下不可合并的空洞。随着时间推移，即使总空闲内存足够，也可能因为没有连续大块空间而触发 OOM。这就是“内存充足但分配失败”的典型场景。

### 常见错误提醒

- 只建议 `System.gc()` 或 `bitmap.recycle()`，没有从架构层面分析。
- 误以为 `WeakReference` 是万能药，忽略了屏幕上 View 的强引用。
- 没有解释 ART 老年代碎片化的机制。

---

## 习题 6：Dalvik 与 ART 的编译模型对比

### 参考答案

| 维度 | Dalvik (4.4 及以下) | ART (14) |
|------|---------------------|----------|
| 编译时机 | 运行时 JIT | 安装时 AOT + 运行时 JIT + 后台 Profile-Guided AOT |
| 运行时文件 | `.dex` | `.vdex`、`.oat`（ELF）、`.art`（镜像） |
| 启动速度 | 快（无需预编译） | 安装后首次启动较慢，但运行中 JIT 补偿 |
| 峰值性能 | 低（解释/JIT 机器码质量差） | 高（AOT 生成的高质量 ARM64 机器码） |
| GC 模型 | STW Mark-Sweep | 并发复制、分代、读屏障 |

**Profile-Guided JIT/AOT 生命周期**：

1. **安装阶段**：仅做轻量 AOT（quickening），编译最热的启动路径，保证首次启动不会太慢。
2. **运行阶段**：ART JIT 编译器在后台编译热点方法，同时将调用 profile 写入磁盘（`.dm` 文件）。
3. **后台优化阶段**：设备空闲且充电时，`dex2oat` 读取 profile，对高频方法做完整 AOT 编译，生成优化的 `.oat` 文件。

**安装后立即打开**：

用户打开的是 **JIT 编译后的代码**（或轻量 AOT 后的代码），而不是完整的 AOT 代码。完整 AOT 需要等待后台任务完成。

**与 Play Asset Delivery / App Bundle 的关系**：

Google Play 可以在云端根据用户设备的 ABI 和语言做 "Cloud Profile" 预处理。如果用户下载的是经过 Cloud Profile 优化的 APK/Base APK，安装包中可能已经包含了一部分基于大众使用模式的 `.vdex`/`.oat`，从而缩短 "冷启动到高性能" 的周期。

### 常见错误提醒

- 认为现代 Android 安装时已经完全 AOT 编译，忽略了 JIT 和后台优化的存在。
- 混淆 `.oat` 和 `.dex` 的作用，没有提到 `.vdex`（验证元数据）。
- 没有解释为什么同一个 APK 在不同设备上性能不同（profile 差异）。

---

## 习题 7：Hidden API 与反射边界

### 参考答案

Google 在 Android 9（API 28）引入了 Hidden API Restrictions，将非 SDK 接口分为三类：

- **Greylist**：非 SDK 但过去被广泛使用。在 targetSdk < 28 时允许反射访问；targetSdk >= 28 时，部分 greylist 接口会被限制（greylist-max-o/p/q）。
- **Blacklist**：明确禁止访问。无论 targetSdk 多少，`setAccessible(true)` 都会失败（抛出 `NoSuchFieldException` 或被静默忽略）。
- **Whitelist**：SDK 公开 API，完全允许访问。

**为什么 `setAccessible(true)` 在 blacklist 上会失败**：

ART 在 `Field.setAccessible` 和 `Method.invoke` 的 native 实现中增加了调用者校验。如果目标成员在黑名单中，ART 会直接拒绝访问，即使 Java 层的 `setAccessible` 返回成功。

**三种替代方案**：

1. 使用官方公开 API 替代。例如，如果需要替换 `Instrumentation`，可以通过 `ActivityThread.currentActivityThread()` 的公开方法或自定义 `Application` 的生命周期回调来间接实现。（最佳方案）
2. 如果是测试或调试场景，可以在 **debug 构建** 中使用 `adb shell settings put global hidden_api_policy 1` 临时关闭限制。但这不能用于生产环境。
3. 通过 JNI 调用 native 层绕过限制。这是一种灰色地带，可能在未来的 Android 版本中被封堵，且维护成本极高。强烈不推荐。

### 常见错误提醒

- 认为 `setAccessible(true)` 可以突破一切限制，不了解 API 28+ 的 native 层校验。
- 建议在生产代码中使用 JNI 绕过 Hidden API，忽视了合规性和未来兼容性风险。
- 没有区分 greylist 和 blacklist 的行为差异。
