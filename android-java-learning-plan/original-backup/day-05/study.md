# 第五天：IO/NIO、序列化机制、Parcelable vs Serializable、ProGuard/R8 规则编写

## 学习目标

1. 掌握 BIO 与 NIO 在 Android 中的适用边界，理解 `FileChannel`、`MappedByteBuffer` 的零拷贝原理与 32 位地址空间限制。
2. 深入理解 Java `Serializable` 的设计缺陷和 Android `Parcelable` 的显式序列化模型。
3. 能够手写常见场景（Retrofit/Gson/JNI/View/Parcelable/枚举）的 ProGuard/R8 keep 规则。
4. 理解 R8 的四阶段流水线（压缩、优化、混淆、Dex 生成），并能根据崩溃堆栈反推规则缺失。

---

## 核心概念一：BIO vs NIO

Android 应用层的网络请求通常由 OkHttp 封装，但文件操作、IPC、自定义协议仍需理解底层 IO 模型：

| 特性 | BIO (`java.io`) | NIO (`java.nio`) |
|------|-----------------|------------------|
| 模型 | 阻塞、流式（Stream） | 非阻塞、Channel + Buffer |
| 内存拷贝 | 内核态 → 用户态多次拷贝 | Direct Buffer / mmap 减少拷贝 |
| 适用场景 | 小文件、简单读写 | 大文件、内存映射、高性能传输 |

**`FileChannel.map()` 与 `MappedByteBuffer`**：

`FileChannel.map(MapMode.READ_ONLY, position, size)` 将文件直接映射到进程的虚拟地址空间，绕过 Java Heap 和传统的 `read()`/`write()` 系统调用。这在处理大文件（如日志分析、视频分片）时能显著降低内存占用。

但 Android 上有一个关键限制：

- **32 位进程地址空间限制**：单个 `MappedByteBuffer` 映射大小加上进程已有映射，不能超过 4GB 地址空间。在 32 位设备上，过大的映射会导致 `OutOfMemoryError`。
- **Direct Buffer 的 Native 内存占用**：`MappedByteBuffer` 和 `DirectByteBuffer` 都占用 Native Heap，不计入 Java Heap，但同样受系统进程内存限制。

---

## 核心概念二：Java Serializable 的陷阱

Java 原生序列化通过 `ObjectOutputStream` 写入对象图，存在以下显著缺陷：

1. **反射开销大**：遍历整个对象图，写入类元数据（`ObjectStreamClass`），产生大量临时对象。
2. **内存抖动**：每次序列化/反序列化都会创建 `ObjectStreamClass` 缓存，大对象图容易引发 GC。
3. **安全性差**：反序列化漏洞（Object Injection）是 Java 安全史上的重灾区。攻击者可以构造恶意字节流，在反序列化时执行任意代码。
4. **版本兼容性脆弱**：`serialVersionUID` 不匹配会导致 `InvalidClassException`。

Android 源码中 `Intent` 虽然支持 `Serializable`，但官方明确推荐 `Parcelable`。在 Android 工程规范中，**本地持久化应使用 protobuf / JSON / Room，绝不使用 Java Serialization**。

---

## 核心概念三：Parcelable 原理

`Parcel` 是 Android 框架中用于跨进程通信（IPC）的数据容器，本质上是一块 native 层面的线性内存缓冲区（Binder 事务缓冲区的子集）。`Parcelable` 要求开发者显式声明读写顺序，完全避免了反射：

```java
public void writeToParcel(Parcel out, int flags) {
    out.writeString(name);
    out.writeInt(age);
    out.writeParcelable(address, flags);
}
```

**关键设计点**：

- **`Parcel.obtain()` 的对象池**：`Parcel.java` 中维护了两个对象池 `sOwnedPool` 和 `sHolderPool`，大小均为 6（Android 14 源码）。对象池避免了频繁调用 `nativeCreate()` 的 malloc 开销。
- **Native 内存管理**：每个 `Parcel` 对象持有一个 `long mNativePtr`，指向 native 层的 `Parcel` 实例。`recycle()` 会重置所有内部索引并将对象放回池中；如果池满，则调用 `nativeDestroy()` 释放 native 内存。
- **读写顺序必须严格一致**：如果 `writeToParcel` 和 `CREATOR.createFromParcel` 的字段顺序不一致，会导致 native 层指针错位，轻则数据错乱，重则 `SIGSEGV` native crash。

---

## 核心概念四：ProGuard/R8 规则编写

R8 是 ProGuard 的替代者，兼具压缩（shrinking）、优化（optimizing）、混淆（obfuscating）、Dex 生成（dexing）四个阶段。高级工程师必须能够手写并维护 keep 规则。

常用规则：

- `-keep`：保留类/方法/字段，不被重命名或删除。
- `-keepclassmembers`：仅保留成员，类名可混淆。
- `-keepclasseswithmembernames`：保留拥有特定成员的类。
- `-dontwarn`：忽略类缺失警告（用于动态加载或可选依赖）。
- `-assumenosideeffects`：假设方法无副作用，可被优化删除（常用于日志）。

**常见场景模板**：

```proguard
# Retrofit 接口
-keep interface com.example.data.api.ApiService { *; }

# DTO 包
-keep class com.example.data.dto.** { *; }

# Gson 泛型模型
-keep class com.example.data.model.BaseResponse { *; }
-keepclassmembers class com.example.data.model.BaseResponse { <fields>; }

# JNI native 方法
-keepclasseswithmembernames class * { native <methods>; }

# 自定义 View（XML inflate 反射调用）
-keep class com.example.ui.ChartView {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# Parcelable CREATOR
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator CREATOR;
}

# 枚举
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
```

---

## 源码分析：Parcel 的 Native 内存管理

打开 `frameworks/base/core/java/android/os/Parcel.java`：

```java
private static final int POOL_SIZE = 6;
private static final Parcel[] sOwnedPool = new Parcel[POOL_SIZE];
private static final Parcel[] sHolderPool = new Parcel[POOL_SIZE];
```

`obtain()` 的逻辑：

```java
public static Parcel obtain() {
    final Parcel[] pool = sOwnedPool;
    synchronized (pool) {
        Parcel p;
        for (int i = 0; i < POOL_SIZE; i++) {
            p = pool[i];
            if (p != null) {
                pool[i] = null;
                return p;
            }
        }
    }
    return new Parcel(0);
}
```

- 优先从对象池中获取复用的 `Parcel`。
- 池空时，调用 `new Parcel(0)`，内部通过 `nativeCreate()` 在 native 层分配内存。

`recycle()` 的逻辑：

```java
public final void recycle() {
    if (!recycleCaller()) {
        freeBuffer();
    }
}
```

- `recycleCaller()` 尝试将对象放回对象池。
- 如果池满，调用 `freeBuffer()` 重置内部状态，然后由 GC 最终回收 Java 对象；native 内存则在 `finalize()` 或显式销毁时释放。

---

## 源码分析：ObjectOutputStream 的 writeOrdinaryObject

`ObjectOutputStream.writeOrdinaryObject(Object obj, ...)` 是 Java 序列化的核心：

1. 写入对象的类描述符（`ObjectStreamClass`），包括类名、`serialVersionUID`、字段列表。
2. 如果类实现了 `Externalizable`，调用 `writeExternal()`。
3. 否则，遍历对象的字段（通过反射），逐个写入字段值。
4. 如果字段是对象引用，递归调用 `writeObject()`，形成对象图。

`ObjectStreamClass` 有一个全局缓存（`ConcurrentHashMap`），用于加速类元数据的查找。但这个缓存的 key 是 `(Class, 序列化模式)`，大对象图或频繁加载不同类加载器的类时，缓存可能成为内存瓶颈。

---

## 源码分析：R8 混淆规则解析器

R8 的规则解析器位于 `com.android.tools.r8.shaking.ProguardConfigurationParser`。

规则解析流程：

1. **词法分析**：将 `.pro` 文件拆分为 token（如 `-keep`、类模式、成员模式）。
2. **语法分析**：构建 AST，识别 keep 目标、assumenosideeffects 方法、adapt 规则等。
3. **规则合并**：将多个 `.pro` 文件的规则合并为一个统一的 `ProguardConfiguration`。
4. **应用阶段**：在 shrinking 阶段，根据 keep 规则标记存活节点（live nodes）；在 obfuscation 阶段，对未 keep 的类/成员进行重命名。

关键洞察：R8 的 `-keep` 规则是 **白名单模式**。只有显式保留的节点才会在混淆后保留原始名称；其他一切都会被压缩或重命名。因此，任何依赖反射、JNI、XML inflate 的类都必须显式 keep。

---

## 最佳实践

1. 跨进程/跨组件传递数据：始终使用 `Parcelable`，绝不使用 `Serializable`。
2. 本地持久化：使用 protobuf / JSON / Room，绝不使用 Java Serialization。
3. R8 规则按模块拆分：`proguard-rules-network.pro`、`proguard-rules-db.pro`、`proguard-rules-ui.pro`，便于维护和审查。
4. 混淆后的 release 包必须完整回归测试，并妥善归档 `mapping.txt`（建议上传到 Crashlytics 或自建符号服务器）。
5. 大文件读取优先使用 `FileChannel.map()`，但在 32 位设备上要限制单次映射大小，必要时做分片映射。
6. 使用 `apkanalyzer` 和 `aapt2 dump` 定期检查 APK 内容，确认没有意外打包进未压缩的大文件或 debug 符号。
7. 对于 `Parcelable` 中的 `List`、`Map`、嵌套对象，务必使用 `writeTypedList` / `createTypedArrayList` 或 `writeParcelable` / `readParcelable`，避免手动循环读写导致的顺序错误。

---

## 常见坑点

1. **Parcelable 读写顺序不一致**：这是最常见的 native crash 原因之一。新增字段时必须同时修改 `writeToParcel` 和 `CREATOR`，并考虑向后兼容。
2. **ProGuard 规则遗漏导致反射调用 `NoSuchMethodException`**：R8 移除了未被直接调用的方法，但反射调用不在静态分析范围内。
3. **混淆后堆栈无法还原**：未归档 `mapping.txt`，或使用了不同构建产物的 mapping 文件，导致 `retrace` 结果错误。
4. **Direct Buffer / MappedByteBuffer 的内存泄漏**：`MappedByteBuffer` 没有显式的 `unmap()` API（直到 Java 13 的 `FileChannel.unmap` 才部分解决），在 Android 上只能通过 GC 间接释放。如果持有大量映射引用，可能导致 native OOM。
5. **`Serializable` 的 `serialVersionUID` 不匹配**：修改类结构后忘记更新 `serialVersionUID`，导致旧数据无法反序列化。
6. **R8 full mode 的过度优化**：开启 `android.enableR8.fullMode=true` 后，R8 会执行更激进的优化（如假设接口只有一个实现类并内联）。如果项目使用了动态代理或插件化，必须额外测试 full mode 兼容性。
7. **枚举类的 `values()` 被 R8 移除**：如果代码通过反射调用枚举的 `values()`，必须显式 keep。

---

## 知识延伸

- **Linux sendfile / splice**：在服务端，零拷贝通常通过 `sendfile()` 实现。Android 上虽然没有直接暴露 `sendfile` 给 Java 层，但 `FileChannel.transferTo()` 在底层可能使用 `sendfile`，适用于大文件网络传输。
- **Kotlin 的 `@Parcelize`**：Kotlin 提供了 `@Parcelize` 注解，编译器会自动生成 `Parcelable` 实现代码。它本质上是一个编译器插件（类似 APT），生成的代码与手写 `Parcelable` 等价，但开发效率更高。
- **R8 的 `assumenosideeffects` 与日志框架**：`assumenosideeffects` 可以让 R8 在压缩时删除无意义的日志调用。但要注意，如果日志方法内部有隐式副作用（如初始化 Logger 实例），被删除后可能导致行为变化。
- **APK/AAB 中的 `resources.arsc` 与 `Parcelable`**：`resources.arsc` 是 AAPT2 链接阶段生成的资源索引表。`Parcelable` 在跨进程传递时，如果包含资源 ID（如 `R.drawable.xxx`），接收方必须能正确解析该 ID。在动态功能模块或多 APK 场景中，资源 ID 可能不一致，需要额外处理。
