# 第五天习题逐题讲解与评分标准

## 评分标准（共 7 题，满分 100 分）

| 维度 | 权重 | 说明 |
|------|------|------|
| NIO 编码与性能分析 | 20% | 分片逻辑是否正确、内存对比是否有数据支撑、32 位限制是否提及 |
| Parcelable 实现与测试 | 20% | 顺序是否一致、null 处理是否健壮、单元测试是否覆盖 |
| 源码阅读能力 | 20% | 对 Parcel 对象池机制的回答是否准确 |
| ProGuard/R8 规则 | 20% | 规则是否精准、注释是否清晰、排错思路是否正确 |
| 安全与工程化思维 | 20% | 反序列化漏洞分析是否到位、迁移评估是否务实 |

---

## 习题 1：NIO 大文件分片读取

### 参考答案

```java
public class LogAnalyzer {
    public static int countErrorsWithNio(File file) throws IOException {
        int count = 0;
        try (RandomAccessFile raf = new RandomAccessFile(file, "r");
             FileChannel channel = raf.getChannel()) {
            long size = channel.size();
            long position = 0;
            byte[] needle = "ERROR".getBytes(StandardCharsets.UTF_8);
            while (position < size) {
                long remaining = size - position;
                long mapSize = Math.min(remaining, 1024L * 1024L);
                MappedByteBuffer buffer = channel.map(MapMode.READ_ONLY, position, mapSize);
                count += countOccurrences(buffer, needle);
                position += mapSize;
            }
        }
        return count;
    }

    private static int countOccurrences(ByteBuffer buffer, byte[] needle) {
        int count = 0;
        // 简化实现：逐字节扫描（生产环境可用 Boyer-Moore 优化）
        outer:
        for (int i = 0; i <= buffer.limit() - needle.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (buffer.get(i + j) != needle[j]) continue outer;
            }
            count++;
        }
        return count;
    }
}
```

### 核心思路分析

- `MappedByteBuffer` 将文件直接映射到进程虚拟地址空间，数据从内核页缓存直接供用户态访问，避免了 `read()` 导致的内核态 → 用户态拷贝和 Java Heap 中间 buffer 的分配。
- BIO 版本使用 `BufferedReader` 时，会分配 `char[]` buffer（默认 8KB），对于 500MB 文件，虽然 buffer 本身不大，但 `readLine()` 会创建大量 `String` 对象，导致 Java Heap 和 GC 压力显著增加。
- 32 位设备限制：单个 `MappedByteBuffer` 不能超过剩余可用虚拟地址空间（通常远小于 4GB）。分片映射（每片 1MB）可以绕过这一限制，但如果总映射量过大，仍可能耗尽地址空间。

### 常见错误提醒

- 没有关闭 `RandomAccessFile` 或 `FileChannel`，导致文件句柄泄漏。
- 分片大小超过 `Integer.MAX_VALUE`（`MappedByteBuffer` 的 `map` 方法限制），在 32 位系统上可能失败。
- 只比较运行时间，没有对比峰值内存占用，忽略了 NIO 的核心优势是内存效率而非绝对速度。

---

## 习题 2：手写 Parcelable

### 参考答案

```java
public class UserProfile implements Parcelable {
    private final String userId;
    private final String nickname;
    private final int level;
    private final List<String> tags;
    private final Address address;

    protected UserProfile(Parcel in) {
        this.userId = in.readString();
        this.nickname = in.readString();
        this.level = in.readInt();
        this.tags = in.createStringArrayList();
        this.address = in.readParcelable(Address.class.getClassLoader());
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(userId);
        dest.writeString(nickname);
        dest.writeInt(level);
        dest.writeStringList(tags);
        dest.writeParcelable(address, flags);
    }

    // CREATOR、describeContents、Address 类省略（与示例代码类似）
}
```

### 核心思路分析

- `writeToParcel` 和 `CREATOR.createFromParcel` 的字段顺序必须严格一致。如果顺序交换，会导致 `readInt()` 读到字符串长度（或字符串指针），从而数据错乱或 native crash。
- `writeStringList` / `createStringArrayList` 可以安全处理 `null`：`writeStringList(null)` 会写入一个特殊标记，`createStringArrayList()` 会返回 `null`。但为了代码可读性和防御性，建议在写入前显式处理 `null`：
  ```java
  dest.writeStringList(tags != null ? tags : Collections.emptyList());
  ```

### 常见错误提醒

- 使用 `readList()` 而不是 `createStringArrayList()`，导致需要额外传入 `ArrayList` 实例，代码冗余。
- 新增字段后只修改了 `writeToParcel` 而忘记修改 `CREATOR`，导致反序列化失败。
- 没有为嵌套的 `Address` 类指定正确的 `ClassLoader`（应使用 `Address.class.getClassLoader()`）。

---

## 习题 3：源码阅读 — Parcel 对象池

### 参考答案

1. `sOwnedPool` 和 `sHolderPool` 的大小均为 **6**（Android 14 源码）。
   - `sOwnedPool`：用于存储拥有自己 native buffer 的 `Parcel`（最常见的场景）。
   - `sHolderPool`：用于存储只持有外部 native buffer 引用的 `Parcel`（如 Binder 调用中从驱动接收的 `Parcel`）。

2. `obtain()` 优先从对象池（`sOwnedPool`）中获取。如果池中没有可用对象，则调用 `new Parcel(0)`，内部通过 `nativeCreate()` 在 native 层分配新的 `Parcel` 实例。

3. `recycle()` 会调用 `freeBuffer()` 重置内部数据指针（`mNativePtr` 指向的 native buffer 被清空或释放），然后将对象放回池中。如果 `recycle()` 被调用两次，第二次调用时由于对象已经被放回池中，且内部状态已被重置，通常不会导致严重问题（现代 Android 版本已做防护），但在旧版本或自定义 ROM 上可能导致重复释放（double-free）或池污染。

4. **性能原因**：Binder IPC 是 Android 中最频繁的操作之一，每次 IPC 都需要 `Parcel` 对象。如果每次都 `new Parcel()` + `nativeCreate()`，malloc 和 JNI 调用开销会非常显著。对象池将高频对象的分配开销降到了最低。

### 常见错误提醒

- 认为 `sOwnedPool` 和 `sHolderPool` 大小不同（实际上都是 6）。
- 没有解释 `sHolderPool` 的用途，说明对 Binder IPC 的 `Parcel` 生命周期不了解。
- 认为 `recycle()` 会释放 `mNativePtr` 对应的 native 内存。实际上对于池中的对象，native buffer 通常被复用或延迟释放，以加速下次 `obtain()`。

---

## 习题 4：ProGuard 规则实战

### 参考答案

```proguard
# 1. Retrofit 接口：R8 可能移除未被直接调用的接口方法，导致动态代理失败
-keep interface com.example.data.api.ApiService { *; }

# DTO 包：Gson/Retrofit 通过反射实例化 DTO，类名和字段必须保留
-keep class com.example.data.dto.** { *; }

# 2. JNI native 方法：方法名必须与 so 中的符号匹配，不能被混淆
-keepclasseswithmembernames class * {
    native <methods>;
}

# 3. 自定义 View：XML inflate 通过反射调用构造器，构造器必须保留
-keep class com.example.ui.ChartView {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# 4. Gson 泛型基类：类名和字段必须保留，否则反射解析会失败
-keep class com.example.data.model.BaseResponse { *; }
-keepclassmembers class com.example.data.model.BaseResponse { <fields>; }

# 5. 枚举类：枚举的 values() 和 valueOf(String) 可能被 R8 移除，导致反射或序列化失败
-keepclassmembers enum com.example.data.model.Status {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
```

**关于 `BaseResponse` 子类**：

不需要逐一列出。可以使用通配符：

```proguard
-keep class com.example.data.model.BaseResponse { *; }
-keep class * extends com.example.data.model.BaseResponse { *; }
```

这样所有子类都会被保留。

### 常见错误提醒

- 只 `-keep` 类名但遗漏字段，导致 Gson 反射找不到字段。
- 对 JNI 方法只写 `-keep` 而不写 `-keepclasseswithmembernames native <methods>;`，导致方法名被混淆。
- 自定义 View 只保留了一个构造器，忽略了三参数构造器，导致 XML 中 `style` 属性 inflate 失败。

---

## 习题 5：R8 规则排错

### 参考答案

**排查步骤**：

1. 从 CI 或构建产物中找到对应版本的 `mapping.txt`。
2. 使用 Android SDK 的 `retrace` 工具（或命令行 `java -jar retrace.jar mapping.txt stacktrace.txt`）还原混淆堆栈。
3. 还原后发现 `com/example/a/b` 对应 `com/example/api/Logger`，`a(Ljava/lang/String;)V` 对应 `log(Ljava/lang/String;)V`。
4. 确认 `log` 是接口 `Logger` 的默认方法，且通过 `Proxy.newProxyInstance` 动态代理调用。

**R8 导致崩溃的原因**：

R8 在压缩阶段分析到该默认方法没有被任何实现类直接调用，于是将其内联到实现类中或直接从接口中删除。动态代理的反射调用不在 R8 的静态分析范围内，因此运行时通过代理调用该方法会抛出 `NoSuchMethodError`。

**最小修复规则**：

```proguard
-keep interface com.example.api.Logger { *; }
-keepclassmembers interface com.example.api.Logger {
    public default ** *(**);
}
```

**规则精简讨论**：

如果只有 3 个实现类会被代理，可以只保留这 3 个实现类所实现的接口方法：

```proguard
-keep interface com.example.api.Logger {
    public default void log(java.lang.String);
}
```

但接口名本身必须保留（因为 `Proxy.newProxyInstance` 需要类名）。更推荐在接口级别统一保留默认方法，因为接口数量通常远小于实现类，维护成本更低。

### 常见错误提醒

- 只写 `-keepclassmembers` 而不写 `-keep`，导致接口名被混淆，`Class.forName` 或 `Proxy.newProxyInstance` 失败。
- 没有解释 R8 为什么会删除默认方法（误以为 R8 不会碰接口方法）。
- 使用过于宽泛的规则（如 `-keep interface ** { *; }`），导致 DEX 膨胀。

---

## 习题 6：Serializable 的安全漏洞

### 参考答案

**反序列化漏洞原理**：

Java 的 `ObjectInputStream` 在反序列化时会根据字节流中的类名和字段信息，反射调用类的构造器和方法。攻击者可以构造一条精心设计的字节流，其中包含恶意类的对象图。当 `ObjectInputStream` 沿着对象图递归反序列化时，会触发某些类的特殊方法（如 `readObject`、`readResolve`、`finalize`），从而执行任意代码。著名的 Apache Commons Collections 反序列化漏洞就是这一机制的典型利用。

**更安全的替代方案**：

1. **JSON（如 Gson、Moshi）**：只支持基本数据结构和 POJO，不支持任意对象图，反序列化路径可控。（适用：配置、网络响应）
2. **Protocol Buffers**：强类型、二进制、无反射、无代码执行风险。（适用：高性能 IPC、持久化）
3. **Kotlin Serialization**：编译期生成序列化代码，不支持任意类，安全性高。（适用：Kotlin 项目的跨平台通信）

**短期缓解措施**：

1. **白名单过滤**：自定义 `ObjectInputFilter`（Java 9+），只允许反序列化预定义的类。
2. **签名验证**：在反序列化前验证字节流的 HMAC 或数字签名，拒绝来源不明的数据。
3. **沙箱运行**：将反序列化操作放在独立的进程或受限 ClassLoader 中，降低风险波及范围。

### 常见错误提醒

- 认为 `Serializable` 只是性能差，没有意识到其严重的安全风险。
- 建议的替代方案仍然是基于反射的（如 XML 序列化），没有从根本上消除 Object Injection 风险。
- 没有提到 `ObjectInputFilter` 或签名验证等实际可行的缓解措施。

---

## 习题 7：Kotlin `@Parcelize` 与手写 Parcelable 对比

### 参考答案

**`@Parcelize` 的工作原理**：

`@Parcelize` 是 Kotlin 编译器插件（`kotlin-parcelize-compiler-plugin`），不是 APT 或 KSP。它在 Kotlin 编译器的 IR（Intermediate Representation）阶段扫描 `@Parcelize` 注解，自动生成 `Parcelable` 实现代码。生成的代码不会出现在源码目录中，而是直接写入编译后的 `.class` 文件。

**优势**：

1. **零样板代码**：开发者无需手写 `writeToParcel`、`CREATOR`、`describeContents`。
2. **类型安全**：编译器会根据 Kotlin 类型系统生成正确的读写逻辑，减少人为顺序错误。
3. **支持高级特性**：如 `sealed class`、`data class`、嵌套 `@Parcelize` 类，生成代码比手写更优雅。

**潜在限制**：

1. **仅支持 Kotlin**：Java 类无法直接使用 `@Parcelize`。
2. **定制化受限**：如果需要非常特殊的序列化逻辑（如自定义加密、压缩），编译器生成的代码可能不够灵活，需要手写或混合使用。

**混合维护策略**：

- 对于纯 Kotlin 的 DTO/Model 类，全面使用 `@Parcelize`。
- 对于遗留 Java 类，保留手写 `Parcelable`。
- 建立代码规范：任何新增 `Parcelable` 必须是 Kotlin 类并使用 `@Parcelize`；Java 类仅在维护旧代码时允许手写。
- 逐步将高频改动的 Java `Parcelable` 类重构为 Kotlin `@Parcelize`，低频类可暂不迁移。

### 常见错误提醒

- 认为 `@Parcelize` 是 APT/KSP 插件，不了解它是 Kotlin 编译器内置插件。
- 建议为了统一风格将所有 Java 类重写为 Kotlin，忽略了迁移成本和回归测试风险。
- 没有提到 `@Parcelize` 对 `sealed class` 和嵌套类的支持优势。
