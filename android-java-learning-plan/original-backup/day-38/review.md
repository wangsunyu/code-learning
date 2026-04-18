# 第三十八天 作业批改标准

## 评分维度

| 维度 | 权重 | 说明 |
|------|------|------|
| ClassLoader 源码理解 | 15% | 调用链分析是否准确，dexElements 顺序优先的理解是否到位 |
| HotFixLoader 实现 | 20% | 反射操作是否正确，补丁是否插入到数组最前面，测试是否通过 |
| CLASS_ISPREVERIFIED 分析 | 20% | 时序例子是否清晰，Tinker 两种方案的解释是否准确 |
| 框架对比与选型 | 15% | 对比表格是否完整，选型理由是否充分 |
| 热修复边界分析 | 15% | 对静态初始化器、方法签名变更、已加载类的分析是否深入 |
| 安全与降级设计 | 15% | 补丁分发、校验、回滚、监控体系是否具备工程可行性 |

## 参考答案

### 练习 1
1. 调用链：`loadClass` → `findClass`（`BaseDexClassLoader`）→ `pathList.findClass`（`DexPathList`）→ 遍历 `dexElements` → `element.findClass` → 从对应 DEX 中加载类定义。
2. `DexPathList.findClass` 按数组顺序遍历，第一个包含目标类的 DEX 获胜。插入到 index 0 可确保补丁类优先于原 APK 类被加载。若误插入到末尾，原 APK 的类会先被找到，补丁永远不会生效。
3. `Element` 除了 DEX 文件（`dexFile`），还可能包含 `zip` 文件（APK/JAR）和 `path`（文件路径）。在查找类时，`Element` 会尝试从 DEX 文件或 ZIP 包中的 classes.dex 里加载。

### 练习 2
完整实现见 `day-38/examples/HotFixLoader.java`。核心逻辑：
```java
Object[] merged = (Object[]) Array.newInstance(
    appElements.getClass().getComponentType(),
    appElements.length + patchElements.length
);
System.arraycopy(patchElements, 0, merged, 0, patchElements.length);
System.arraycopy(appElements, 0, merged, patchElements.length, appElements.length);
setField(appPathList, "dexElements", merged);
```
测试验证：
```java
// 加载补丁前
Calculator calc1 = new Calculator();
Log.d("HotFix", "before: " + calc1.add(1, 1)); // 2

HotFixLoader.install(context, patchDex);

// 加载补丁后（需要新类加载器加载新实例，或确保类未被加载过）
Calculator calc2 = new Calculator();
Log.d("HotFix", "after: " + calc2.add(1, 1)); // 3
```

### 练习 3
1. 时序示例：
   - 原 APK 中 `MainActivity` 和 `Utils` 在同一 DEX；
   - `dexopt` 阶段，`MainActivity` 被标记为 `CLASS_ISPREVERIFIED`；
   - 热修复将 `Utils` 移动到补丁 DEX；
   - 运行时 `MainActivity` 引用补丁 DEX 中的 `Utils`，形成跨 DEX 引用；
   - Dalvik 检查到 `CLASS_ISPREVERIFIED` 标志但存在跨 DEX 引用，抛出 `IllegalAccessError`。

2. Tinker 的两种方案：
   - **插桩方案**：在编译期向每个类的构造函数中插入对 `hack.dex` 中类的引用，使得没有任何类满足“只引用同一 DEX 中类”的条件，从而全部不被标记为 `CLASS_ISPREVERIFIED`。优点：补丁小；缺点：略微增加包体积和启动时间。
   - **DEX 合并方案**：将原 APK 的所有 DEX 和补丁 DEX 合并为一个新的完整 DEX，替换整个 `dexElements`。优点：彻底避免跨 DEX 问题；缺点：补丁体积大，需要应用重启。

3. ART 不存在 Dalvik 的 `CLASS_ISPREVERIFIED` 问题，因为 ART 使用 `dex2oat` 进行 AOT 编译，预验证机制不同。但 Tinker 在 ART 上仍然采用 DEX 合并 + 重启，主要是为了应对 ART 的 inline cache 问题：如果直接替换类而不重启，已被 AOT 编译的调用方可能内联了旧方法，导致补丁不生效。

### 练习 4
| 维度 | AndFix | Tinker | Sophix |
|------|--------|--------|--------|
| 修复机制 | Native 方法指针替换 | DEX 合并 + dexElements 替换 | 混合：DEX 合并 + Native 替换 |
| 修复粒度 | 方法级 | 类/DEX 级 | 混合（方法/类/DEX） |
| 生效时机 | 即时 | 需重启 | 部分即时，部分重启 |
| 补丁体积 | 极小 | 大（全量 DEX） | 小 |
| ART 兼容性 | 差（版本依赖强） | 好 | 好 |
| 开源/商业 | 开源（已停止维护） | 开源 | 商业闭源 |

选型推荐：
1. **金融银行 App**：推荐 Tinker。银行 App 对稳定性要求极高，Tinker 的 DEX 合并方案经过大规模验证，虽然需要重启，但重启对于金融 App 是可接受的（用户通常不会长时间保持前台）。
2. **社交直播 App**：如果必须即时修复 UI bug，可考虑 Sophix（商业方案），或评估是否可以通过服务端配置（如远程开关、动态下发布局配置）绕过。AndFix 因兼容性问题已不推荐在生产环境使用。

### 练习 5
1. **已被加载过**：不可行。Java 的类加载机制保证每个 ClassLoader 只加载一次类。如果 `Utils` 已被加载，即使修改了 `dexElements`，已加载的 `Utils` 类对象不会重新加载。必须重启应用或创建新的 ClassLoader。
2. **新增静态字段**：不可行。热修复只能修改方法体，不能修改类的字段布局。新增字段会导致类结构变化，运行时可能抛出 `IncompatibleClassChangeError`。
3. **修改方法签名**：不可行。方法签名变更属于类结构变化，调用方在解析方法时会找不到匹配的方法，抛出 `NoSuchMethodError`。
4. **Kotlin object 的 `<clinit>`**：不可行。即使类被重新加载（通过新 ClassLoader），如果旧 ClassLoader 中的 `object` 实例仍被某些地方持有，状态不会自动重置。且热修复通常不会重新执行 `<clinit>`。需要应用重启才能完全重置单例状态。

### 练习 6
1. ART 的 inline cache 是一种运行时优化技术。在 AOT 编译阶段，如果 ART 能确定某个虚方法调用的具体目标类（如单态调用），会将目标方法的机器码直接内联到调用方中，避免虚方法查找和函数调用开销。
2. 如果 AndFix 替换了方法指针，但调用方已经内联了旧方法的机器码，那么调用方仍然执行旧代码，补丁不会生效。这是 AndFix 在 ART 上不稳定的核心原因之一。
3. Tinker 选择 DEX 合并 + 重启，是因为重启后 ART 会重新执行 `dex2oat`，基于新的完整 DEX 生成全新的机器码，彻底消除 inline cache 和旧类状态的干扰。虽然牺牲了即时性，但换来了极高的稳定性。

### 练习 7
热修复发布与监控体系设计：
1. **分发下载**：
   - 服务端维护补丁版本列表，App 启动时拉取最新补丁元信息（版本号、MD5、下载 URL）。
   - 使用 CDN 分发补丁包，支持断点续传。
   - 下载完成后存入应用私有目录，等待加载时机（如主界面初始化后）。

2. **安全校验**：
   - **签名校验**：使用预置公钥验证补丁包的 RSA/ECDSA 签名，防止中间人篡改。
   - **MD5 校验**：下载完成后比对文件 MD5，确保文件完整。
   - **版本匹配**：校验补丁包的 base APK 版本号是否与当前 App 一致，防止版本错配。

3. **回滚/熔断机制**：
   - **加载前校验**：在加载补丁前，在子进程或沙箱中预加载关键类，验证无异常后再在主进程生效。
   - **崩溃监控**：补丁加载后 5 分钟内若发生崩溃，自动删除补丁文件，下次启动时回滚到原始 APK。
   - **灰度发布**：先向 1% 用户推送补丁，观察 24 小时崩溃率，确认无误后再全量推送。

4. **线上监控指标**：
   - 补丁下载成功率、补丁加载成功率；
   - 补丁加载后的崩溃率（与未加载用户对比）；
   - 补丁生效延迟（从下载到生效的平均时间）；
   - 自动回滚率、用户主动关闭热修复的比例。

## 常见错误提醒

1. **将补丁 DEX 追加到数组末尾**：由于 `findClass` 的顺序优先特性，追加到末尾会导致补丁永远不生效。
2. **未处理 multidex 应用**：multidex 应用的原 `dexElements` 本身包含多个元素，合并时必须保留所有原元素，不能只处理第一个。
3. **DexClassLoader 的 parent 参数错误**：如果 `DexClassLoader` 的 parent 不是应用 `PathClassLoader`，补丁类在引用 Android 系统类或应用其他类时会失败。
4. **混淆映射不一致**：原 APK 和补丁包使用不同的 ProGuard 映射文件，导致补丁类名与原类名不匹配。
5. **忽略 ART inline cache**：在 ART 设备上测试热修复时，只在解释执行路径下验证通过，未考虑 AOT 编译后的 inline cache 导致补丁不生效。
