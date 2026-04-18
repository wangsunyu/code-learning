# 第二天：JVM 内存模型、GC 算法、类加载机制 → ART/Dalvik 差异

## 学习目标

1. 将抽象的 Java 内存模型（JMM）映射到 Android 运行时的具体实现，理解 happens-before 在 ART/AOT 编译下的表现。
2. 掌握 Android GC 的设计哲学：以帧率（jank-free）为核心，而非服务端 JVM 的吞吐量优先。
3. 深入理解类加载链：从 `.dex` 到 `BootClassLoader` 再到 `PathClassLoader` 和 `DexClassLoader`，明确插件化与热修复的边界条件。
4. 对比 Dalvik 与 ART 在编译模型、GC 模型、内存布局上的根本差异。

---

## 核心概念一：Java 内存模型（JMM）

JMM 定义了多线程程序中变量可见性和指令重排序的规则。核心 happens-before 关系包括：

- **程序顺序规则**：同一个线程中，前面的操作 happens-before 后面的操作。
- **监视器锁规则**：`synchronized` 的解锁 happens-before 后续对同一锁的加锁。
- **volatile 规则**：`volatile` 字段的写 happens-before 后续对该字段的读。
- **线程启动/终止规则**：`Thread.start()` happens-before 新线程的任何操作；线程中的所有操作 happens-before 从该线程 `join()` 返回。
- **final 字段规则**：正确构造的对象中，`final` 字段的初始化 happens-before 其他线程读取该字段。

在 Android 上，这些规则由 ART 编译器和 CPU 内存屏障共同保证。ART 使用 AOT（Ahead-of-Time）编译，将字节码直接编译为 ARM64 机器码。编译器在生成机器码时，会根据 JMM 规则插入必要的内存屏障（memory barrier）。例如：

- `volatile` 读在 ARM64 上通常对应 `ldar`（load-acquire）指令或 `dmb ishld` 屏障。
- `volatile` 写对应 `stlr`（store-release）指令或 `dmb ishst` 屏障。
- `synchronized` 进入/退出对应 monitor enter/exit，ART 使用对象头中的 thin lock（CAS）和重量级锁膨胀机制。

关键洞察：x86 是强内存模型，`volatile` 读写的成本相对较低；ARM64 是弱内存模型，`volatile` 和 `synchronized` 的屏障成本更高。在 Android 上滥用 `volatile` 作为“轻量锁”的替代是危险的。

---

## 核心概念二：Android GC 的设计与演进

服务端 HotSpot JVM 提供多种 GC 算法（G1、ZGC、Shenandoah），用户可以通过 JVM 参数选择和调优。Android 没有这种“菜单”：

- **Dalvik（pre-5.0）**：使用停止整个世界（STW）的标记-清除（mark-sweep）GC。每次 GC 都会暂停所有应用线程，导致明显的卡顿。
- **ART 早期（5.0~6.0）**：引入 AOT 编译的同时，使用并发标记-清除（CMS-like）GC，但仍然存在较长的 STW 暂停。
- **ART 中期（7.0~8.0）**：引入并发复制收集器（Concurrent Copying Collector），使用 read barrier（读屏障）实现对象移动与 mutator 并发执行。
- **ART 现代（9.0+）**：采用分代并发复制收集器（Generational CC）。年轻代使用 bump pointer 分配（rosalloc 空间），老年代使用 free-list（malloc 空间），后台线程执行部分压缩以缓解碎片。

Android GC 的核心指标不是吞吐量（throughput），而是**暂停时间（pause time）**。任何超过 16ms 的暂停都可能导致掉帧（jank）。因此：

- 年轻代 GC 非常频繁但暂停极短（通常 < 1ms）。
- 老年代 GC 是并发的，但非压缩的（non-compacting），长期运行的大进程可能出现内存碎片。
- 后台压缩（background compaction）在应用进入后台时运行，但不能完全消除碎片。

---

## 核心概念三：Dalvik vs ART 的根本差异

| 维度 | Dalvik | ART |
|------|--------|-----|
| 编译模型 | JIT 解释执行（注册机字节码） | AOT 编译（dex2oat），后期引入 Profile-Guided JIT/AOT 混合 |
| 运行时文件 | `.dex` | `.oat`（ELF 可执行）、`.vdex`（验证元数据）、`.art`（预编译镜像） |
| GC 模型 | STW Mark-Sweep | 并发复制、分代、读屏障 |
| 启动速度 | 快（安装时无编译） | 慢（安装时 dex2oat），后优化为 JIT 编译 + 后台 AOT |
| 峰值性能 | 低 | 高（原生机器码） |

现代 Android（10+）采用 **Hybrid Profile-Guided Compilation**：

1. 应用首次安装时，仅对关键路径做轻量 AOT（quickening）。
2. 运行期间，ART 的 JIT 编译器收集方法调用热点（profile）。
3. 设备空闲充电时，`dex2oat` 根据 profile 做完整 AOT 编译，生成 `.vdex` 和 `.oat`。

这意味着：同一个 APK 在不同设备、不同使用阶段，其运行性能可能差异巨大。

---

## 核心概念四：类加载机制

Android 不使用 `URLClassLoader`，而是基于 `BaseDexClassLoader`：

- **`BootClassLoader`**：加载 Android Framework 类（`android.*`、`java.*`），由系统预加载。
- **`PathClassLoader`**：加载应用自身的 DEX/APK，是大多数应用的默认类加载器。
- **`DexClassLoader`**：用于动态加载外部 DEX/JAR/APK，需要指定 `optimizedDirectory`（存放 `.odex`/`.vdex`）。

类加载链的关键源码在 `libcore/ojluni/src/main/java/java/lang/ClassLoader.java` 和 `dalvik/system/BaseDexClassLoader.java`。

`BaseDexClassLoader` 的核心逻辑：

1. 构造时创建 `DexPathList`，解析传入的 DEX/JAR/APK 路径。
2. `DexPathList` 通过 `DexFile.loadDex` 或 `DexFile.openDexFileNative` 打开每个 DEX 文件。
3. Native 层（`art/runtime/native/dalvik_system_DexFile.cc`）将 DEX 映射到内存，并向 ART 运行时注册。
4. 当 `loadClass` 被调用时，先委托父加载器（双亲委派），若未找到，再调用 native `DefineClass` 从 DEX 数据中定义类。

**致命边界**：类的唯一标识是 `(全限定名, 定义它的 ClassLoader)`。两个不同的 `ClassLoader` 加载同一个 `.class` 文件，会产生两个完全不同的 `Class` 对象，彼此之间不能强制转换。这是插件化、热修复、Tinker 等方案的底层约束。

---

## 源码分析：ART GC 源码（AOSP）

打开 `art/runtime/gc/heap.cc`，`Heap` 类管理多个内存空间：

- **Rosalloc 空间**：年轻代，使用 bump pointer 快速分配。对象存活过一轮 GC 后晋升到老年代。
- **Malloc 空间**：老年代，使用 free-list 管理。GC 是并发的，但非压缩的，容易产生碎片。
- **Image 空间**：预编译的 boot 镜像，包含系统类的预初始化对象和 AOT 代码。
- **Zygote 空间**：由 Zygote 进程 fork 而来，所有应用进程共享，只读。

在 `art/runtime/gc/collector/concurrent_copying.cc` 中，`ProcessMarkStack` 是并发复制 GC 的核心：

1. GC 线程从根集合（GC roots）开始标记对象，将对象从 from-space 复制到 to-space。
2. 复制完成后，旧对象留下一个 **forwarding pointer**（转发指针），指向新地址。
3. Mutator 线程在读取对象引用时，必须通过 **read barrier** 检查该引用是否指向一个带有 forwarding pointer 的对象。如果是，就原子性地将其更新为新地址。

逐行解读 read barrier 的作用：

```cpp
// 伪代码，源于 concurrent_copying 的 ReadBarrier
inline mirror::Object* ReadBarrier(mirror::Object* ref) {
    if (ref != nullptr && ref->GetMarkBit() == 0) {
        // 对象已被移动，获取 forwarding pointer
        mirror::Object* new_ref = ref->GetForwardingAddress();
        if (new_ref != nullptr) {
            return new_ref;
        }
    }
    return ref;
}
```

这意味着：在并发复制 GC 期间，每一次对象引用读取都可能触发一次屏障检查。虽然 ART 做了大量优化（如 Baker-style read barrier），但这仍然是 ART 与 HotSpot 最大的 GC 架构差异之一。

---

## 源码分析：ClassLoader 链

`BaseDexClassLoader.loadClass(String name)` 的调用链：

```java
// BaseDexClassLoader.java
@Override
protected Class<?> findClass(String name) throws ClassNotFoundException {
    List<Throwable> suppressedExceptions = new ArrayList<>();
    Class c = pathList.findClass(name, suppressedExceptions);
    if (c == null) {
        ClassNotFoundException cnfe = new ClassNotFoundException(...);
        for (Throwable t : suppressedExceptions) {
            cnfe.addSuppressed(t);
        }
        throw cnfe;
    }
    return c;
}
```

`DexPathList.findClass` 遍历所有 `Element`（每个 DEX 文件对应一个 Element）：

```java
// DexPathList.java
public Class<?> findClass(String name, List<Throwable> suppressed) {
    for (Element element : dexElements) {
        Class<?> clazz = element.findClass(name, definingContext, suppressed);
        if (clazz != null) {
            return clazz;
        }
    }
    return null;
}
```

`Element.findClass` 最终调用 `DexFile.loadClassBinaryName`，进入 native 层：

```cpp
// dalvik_system_DexFile.cc
static jclass DexFile_defineClassNative(...) {
    // 在运行时类表中查找
    // 若未找到，从 DEX 数据中解析类定义并注册
}
```

关键结论：Android 的类加载是 **native-backed** 的，`DexFile` 不是纯 Java 对象，而是封装了一个 native 指针（`mCookie`），指向 ART 运行时的内部数据结构。

---

## 最佳实践

1. 避免在动画循环中高频创建临时对象；虽然年轻代 GC 很快，但高频 churn 仍会增加 CPU 缓存压力和 GC 线程开销。
2. 绝不在长生命周期的静态字段中持有 `Activity`、`View` 或 `Fragment` 引用；ART 老年代的碎片化和非压缩特性会让这些大对象图长期占用内存。
3. 缓存使用 `WeakReference` 或 `LruCache`，但 `WeakReference.get()` 后必须立即使用，不能拆分为“先 get，再判断，再使用”的多步操作（GC 可能发生在中间）。
4. 使用 `DexClassLoader` 做插件化时，必须显式隔离类加载器边界；跨边界通信只能使用基本类型、`String`、`Parcelable` 或反射。
5. 使用 `adb shell dumpsys meminfo <package>` 和 Android Studio Memory Profiler 分析内存和 GC，不要套用服务端 JVM 的 `-XX:+PrintGCDetails` 等参数。
6. 在需要强一致性的多线程共享状态中，优先使用 `java.util.concurrent` 原子类或显式锁，而不是依赖 `volatile` 的可见性保证。
7. 对于大 Bitmap 或 Native 内存分配，密切关注 `Native Heap` 和 `Graphics` 两项，它们不计入 Java Heap，但同样受系统 `ActivityManager` 的进程内存限制。

---

## 常见坑点

1. **套用 HotSpot GC 调优经验**：Android 没有 `-XX:+UseG1GC` 这样的选项，`-Xmx` 的效果也受系统严格限制。盲目调整堆大小参数没有意义。
2. **误以为类会在无实例时卸载**：ART 中，类的生命周期与其定义 `ClassLoader` 绑定。只要 `ClassLoader` 存活，类就不会卸载。泄漏一个 `DexClassLoader` 等于泄漏整个插件 DEX。
3. **继续使用 `finalize()`**：`finalize()` 在 Java 9 中已废弃，在 ART 上极不可靠（延迟大、不保证执行）。应使用 `Cleaner`（API 33+）或显式的 `close()`/`release()` 模式。
4. **在 ARM64 上低估 `volatile` 成本**：ARM 是弱内存模型，`volatile` 读写需要显式的 load-acquire/store-release 屏障。在高频计数器或循环标志位上使用 `volatile` 可能导致显著性能下降。
5. **混淆 `synchronized` 与 `volatile`**：`synchronized` 提供原子性和可见性；`volatile` 仅提供可见性和禁止重排序。复合检查（如 `if (obj != null && obj.isReady())`）不能用 `volatile` 保护。
6. **在后台线程中直接访问主线程绑定的对象**：即使使用了 `volatile`，也不能替代正确的线程切换机制（如 `Handler`、`Executor`）。

---

## 知识延伸

- **ART 的 JIT Profile 格式**：`.dm`（dex metadata）文件存储了方法的调用频率和类型轮廓（type profile），用于指导后台 AOT 编译。理解 profile 可以帮助诊断“为什么同一个 APK 在不同设备上性能差异巨大”。
- **Low Memory Killer（LMK）与 GC 的关系**：Android 的内存管理是双层的：GC 管理 Java Heap，LMK（或 Android 10+ 的 PSI + lmkd）管理进程级内存回收。GC 无法阻止 LMK 在系统内存紧张时杀死你的进程。
- **Hidden API Restrictions（API 28+）**：Google 通过 greylist/blacklist 限制了对非 SDK 接口的反射访问。这与类加载机制密切相关：即使你能通过反射拿到 `Method` 对象，ART 也可能在调用时抛出 `NoSuchFieldError` 或静默忽略。
- **GraalVM Native Image 与 ART AOT 的对比**：两者都是 AOT 编译，但 GraalVM 在构建时完成所有类的初始化，而 ART 保留了运行时的动态类加载和 JIT 回退。理解这种差异有助于评估跨平台方案（如 KMP + GraalVM）在 Android 上的可行性。
