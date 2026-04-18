# 第五天课后习题

## 习题 1：NIO 大文件分片读取（编码题）

你正在开发一个日志分析工具，需要处理手机上高达 500MB 的日志文件。传统 BIO 读取会导致 Java Heap 暴涨。

要求：
1. 使用 `FileChannel` + `MappedByteBuffer` 实现一个分片读取器，每片大小 1MB。
2. 统计文件中 `"ERROR"` 出现的次数（简单字符串匹配即可，无需正则）。
3. 再实现一个等价的 BIO 版本（使用 `BufferedReader`）。
4. 在 Android 设备或模拟器上运行两者，对比峰值内存占用（可通过 `Debug.MemoryInfo` 或 Android Studio Profiler 观察）。
5. 解释为什么 NIO 版本的内存占用显著更低，以及 32 位设备上可能遇到的限制。

---

## 习题 2：手写 Parcelable（编码题）

你需要设计一个 `UserProfile` 类，用于在 `Activity` 之间通过 `Intent` 传递。

字段要求：
- `String userId`
- `String nickname`
- `int level`
- `List<String> tags`
- `Address address`（另一个自定义 Parcelable，包含 `String city` 和 `String street`）

要求：
1. 手写 `UserProfile` 和 `Address` 的 `Parcelable` 实现。
2. 编写单元测试，验证序列化/反序列化后对象等价（`equals` 可自行实现或使用 `Objects.equals`）。
3. 在 `writeToParcel` 中故意交换两个字段的顺序，运行测试并观察错误行为，从而加深对顺序严格一致性的理解。
4. 讨论：如果 `tags` 列表可能为 `null`，`writeStringList` 和 `createStringArrayList` 是否能安全处理？如果不能，应该如何兼容？

---

## 习题 3：源码阅读 — Parcel 对象池（源码阅读题）

打开 `frameworks/base/core/java/android/os/Parcel.java`。

要求：
1. `sOwnedPool` 和 `sHolderPool` 的大小分别是多少？它们分别用于什么场景？
2. `obtain()` 方法在什么情况下会从对象池取，什么情况下会新建 native 对象？
3. `recycle()` 如何保证池内对象状态被清空？如果 `recycle()` 被调用两次会发生什么？
4. 从性能角度分析：为什么 Parcel 要使用对象池而不是每次都 `new Parcel()`？

---

## 习题 4：ProGuard 规则实战（编码题）

为以下场景手写 keep 规则，要求规则精准、不冗余：

1. Retrofit 接口 `ApiService` 及其返回的 DTO 类（包名 `com.example.data.dto`）。
2. 通过 JNI 调用的 native 方法 `nativeInitEngine()`。
3. 自定义 View `com.example.ui.ChartView`，需在 XML 中通过反射 inflate。
4. 使用 Gson 反射解析的泛型基类 `BaseResponse<T>`。
5. 枚举类 `com.example.data.model.Status`。

要求：
1. 将规则写入 `proguard-rules.pro`。
2. 对每一条规则，用中文注释说明其目的和如果不写的后果。
3. 讨论：如果 `BaseResponse` 有 20 个子类，是否需要在规则中逐一列出？有没有更优雅的写法？

---

## 习题 5：R8 规则排错（场景思考题）

你的应用在 release 构建后崩溃，堆栈如下（已混淆）：

```
java.lang.NoSuchMethodError: No virtual method a(Ljava/lang/String;)V in class Lcom/example/a/b;
    at com.example.c.d.a(Unknown Source:12)
    at com.example.c.d.b(Unknown Source:4)
```

已知 `com.example.a.b` 是一个通过 `Proxy.newProxyInstance` 动态代理的接口，`a(String)` 是该接口的默认方法。

要求：
1. 描述完整的排查步骤：从获取 `mapping.txt` 到使用 `retrace` 还原类名/方法名。
2. 分析为什么 R8 会导致这个 `NoSuchMethodError`。
3. 写出修复该问题的最小 keep 规则。
4. 讨论：如果该接口有 50 个实现类，但只有 3 个会被动态代理，规则是否可以进一步精简？如何写？

---

## 习题 6：Serializable 的安全漏洞（设计分析题）

你正在审查一个老项目的代码，发现它使用 `ObjectInputStream` 反序列化从网络接收到的字节流。

要求：
1. 解释 Java 反序列化漏洞（Object Injection）的基本原理：攻击者如何构造恶意字节流来执行任意代码？
2. 列出至少三种比 `ObjectInputStream` 更安全的替代方案，并说明各自的适用场景。
3. 如果项目由于历史原因短期内无法替换 `ObjectInputStream`，给出三种可以缓解风险的临时措施。

---

## 习题 7：Kotlin `@Parcelize` 与手写 Parcelable 对比（设计分析题）

你的团队正在评估是否全面使用 Kotlin 的 `@Parcelize` 替代手写 `Parcelable`。

要求：
1. 解释 `@Parcelize` 的工作原理：它是编译器插件还是 APT/KSP？生成的代码存放在哪里？
2. 列出 `@Parcelize` 相比手写 `Parcelable` 的 3 个优势和 2 个潜在限制。
3. 如果你的项目中存在大量 Java 类需要 `Parcelable` 支持，而 Kotlin 类使用 `@Parcelize`，混合维护两种风格是否可行？给出维护策略建议。
