# 第三十八天：热修复原理 — ClassLoader 双亲委托、插桩、AndFix/Tinker/Sophix 对比

## 学习目标

- 深入理解 Android ClassLoader 的双亲委托模型和 `dexElements` 的类查找机制。
- 掌握热修复的核心原理：通过反射修改 `dexElements` 实现类替换，以及通过 Native 方法指针替换实现方法级修复。
- 能够逐行分析 `BaseDexClassLoader` 和 `DexPathList` 的源码，理解补丁 DEX 插入的精确时机。
- 对比 AndFix、Tinker、Sophix 三大热修复框架的架构差异、适用场景和局限性。
- 理解 Dalvik 的 `CLASS_ISPREVERIFIED` 问题和 ART 的 inline cache 对热修复的影响。

## 核心概念

### 1. ClassLoader 双亲委托模型

Android 中的 ClassLoader 体系继承自 Java，但针对 DEX 文件做了特殊化：
- `BootClassLoader`：加载系统框架类（`android.*`、`java.*`）。
- `PathClassLoader`：加载已安装 APK 的 DEX 文件（应用主 ClassLoader）。
- `DexClassLoader`：动态加载外部 DEX、APK、JAR 文件（插件化、热修复常用）。

三者的继承关系：
`BootClassLoader` ← `PathClassLoader` / `DexClassLoader` ← `BaseDexClassLoader`

双亲委托流程：
1. 调用 `loadClass(name)`。
2. 先委托给父 ClassLoader（`BootClassLoader`）查找。
3. 如果父 ClassLoader 找不到，调用自身的 `findClass(name)`。
4. `BaseDexClassLoader.findClass()` 委托给 `DexPathList.findClass()`。
5. `DexPathList` 遍历内部的 `Element[] dexElements` 数组，按顺序在每个 DEX 中查找类定义。
6. **第一个找到该类的 DEX 获胜**，后续 DEX 中的同名类被忽略。

### 2. 热修复的 DEX 插入原理

由于 `DexPathList.findClass` 是按 `dexElements` 的顺序从前到后扫描，因此将补丁 DEX 插入到数组的**最前面（index 0）**，就可以让系统优先加载补丁中的类，而忽略原 APK 中的旧类。

关键反射目标：
- `BaseDexClassLoader.pathList`（类型为 `DexPathList`）
- `DexPathList.dexElements`（类型为 `Element[]`）
- `DexPathList.nativeLibraryDirectories`（用于 so 库的热修复）

补丁 DEX 的加载步骤：
1. 下载补丁包（通常是 `.dex`、`.apk` 或 `.jar`）。
2. 使用 `DexClassLoader` 加载补丁 DEX，`DexClassLoader` 会自动触发 `dexopt`（Dalvik）或 `dex2oat`（ART）生成优化后的 `.odex`/`.vdex`/`.oat` 文件。
3. 通过反射获取应用 `PathClassLoader` 的 `pathList.dexElements`。
4. 通过反射获取补丁 `DexClassLoader` 的 `pathList.dexElements`。
5. 创建一个新的 `Element[]` 数组，将补丁元素放在前面，原元素放在后面。
6. 将合并后的数组写回应用 `PathClassLoader` 的 `pathList.dexElements`。

### 3. Dalvik 的 `CLASS_ISPREVERIFIED` 问题

在 Dalvik（Android 4.4 及以下）中，虚拟机为了提高运行效率，在 `dexopt` 阶段会对类进行预验证（pre-verify）。如果一个类只引用同一个 DEX 文件中的其他类，Dalvik 会为其打上 `CLASS_ISPREVERIFIED` 标志。

热修复的问题：
- 假设原 APK 中的 `MainActivity` 引用了 `Utils` 类，两者都在同一个 DEX 中，因此 `MainActivity` 被标记为 `CLASS_ISPREVERIFIED`。
- 现在通过热修复将 `Utils` 类放到补丁 DEX 中。
- 当 `MainActivity` 再次运行时，它引用了一个不在同一 DEX 中的 `Utils` 类。
- Dalvik 检查到 `CLASS_ISPREVERIFIED` 标志，但发现存在跨 DEX 引用，抛出 `IllegalAccessError`。

解决方案：
- **Tinker 的方案**：在编译阶段，通过 Gradle 插件向所有类的构造函数中插入一段引用 `hack.dex` 中类的代码，使得没有任何类会被标记为 `CLASS_ISPREVERIFIED`。这样热修复时就不会触发该检查。
- **Tinker 的 DEX 合并方案**：将补丁 DEX 和原 APK 的所有 DEX 合并成一个新的完整 DEX，然后替换整个 `dexElements`。因为所有类都在同一个 DEX 中，自然不存在跨 DEX 引用问题。

### 4. ART 的 inline cache 与 Native 替换

ART（Android 5.0+）使用 AOT（Ahead-of-Time）编译，在 `dex2oat` 阶段将 DEX 字节码编译为机器码。为了优化虚方法调用性能，ART 引入了 **inline cache**：
- 在编译时，如果 ART 能确定某个方法调用的目标类，会直接将目标方法的机器码内联到调用方中。
- 热修复替换了一个类后，如果调用方已经被 AOT 编译并且内联了旧方法，那么调用方仍然执行旧的机器码，补丁不会生效。

解决方案：
- **Tinker**：采用全量 DEX 合并 + so 库替换，然后强制应用重启。重启后 ART 会重新执行 `dex2oat`，生成新的机器码。
- **AndFix**：不修改 DEX，而是直接在运行时通过 Native 代码修改 ART 方法结构体中的入口指针，将旧方法指向新方法的机器码。这种方式可以即时生效，但需要对不同 Android 版本的 ART 内部结构做适配，非常脆弱。

### 5. AndFix vs Tinker vs Sophix 架构对比

| 框架 | 修复机制 | 粒度 | 生效时机 | 主要优势 | 主要局限 |
|------|----------|------|----------|----------|----------|
| **AndFix** | Native 方法指针替换（`replace_5_0`、`replace_6_0` 等） | 方法级 | 即时生效 | 无需重启，补丁小 | 极度依赖 ART 版本，Android 7.0+ 后基本失效，已停止维护 |
| **Tinker** | DEX 合并 + `dexElements` 替换 | 类/DEX 级 | 需重启 | 稳定、开源、社区活跃 | 补丁包体积大（全量 DEX），构建链复杂，需要重启 |
| **Sophix** | 混合方案：类级 DEX 合并 + 方法级 Native 替换 | 混合 | 部分即时，部分重启 | 商业支持，补丁小，兼容性好 | 闭源，需付费，具体实现不透明 |

## 源码分析

### `BaseDexClassLoader.findClass`

```java
@Override
protected Class<?> findClass(String name) throws ClassNotFoundException {
    List<Throwable> suppressedExceptions = new ArrayList<>();
    Class c = pathList.findClass(name, suppressedExceptions);
    if (c == null) {
        ClassNotFoundException cnfe = new ClassNotFoundException(
            "Didn't find class \"" + name + "\" on path: " + pathList);
        for (Throwable t : suppressedExceptions) {
            cnfe.addSuppressed(t);
        }
        throw cnfe;
    }
    return c;
}
```
- 逐行解读：
  - 第 1 行：`findClass` 是 `BaseDexClassLoader` 的核心方法，负责在自身管理的 DEX 中查找类。
  - 第 2 行：创建一个列表，用于收集查找过程中遇到的异常（如 DEX 文件损坏）。
  - 第 3 行：委托给 `pathList`（`DexPathList` 实例）执行实际的类查找。
  - 第 4–9 行：如果 `DexPathList` 返回 null，说明所有 DEX 中都没有找到该类，构造 `ClassNotFoundException` 并抛出。
  - 第 10 行：如果找到，返回 `Class` 对象。

### `DexPathList.findClass`

```java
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
- 逐行解读：
  - 第 1 行：`findClass` 接收类名和异常收集列表。
  - 第 2 行：**按顺序遍历 `dexElements` 数组**。这是热修复能够生效的关键控制点。
  - 第 3 行：对当前 `Element` 调用 `findClass`，在其对应的 DEX 文件中查找类。
  - 第 4–5 行：如果找到，立即返回。这意味着**数组中排在前面的 DEX 具有更高的优先级**。
  - 第 6 行：如果遍历完所有 `Element` 都没有找到，返回 null。

热修复框架正是利用了这个“顺序优先”的特性，通过反射将补丁 DEX 的 `Element[]` 插入到 `dexElements` 的最前面，实现对旧类的覆盖。

## 最佳实践

1. **使用 `DexClassLoader` 时传入可写的优化目录**：`DexClassLoader` 的第二个参数 `optimizedDirectory` 必须是应用私有的可写目录，用于存放 `dexopt`/`dex2oat` 生成的优化文件。
2. **避免将补丁类分散到多个 DEX**：在旧版本 Android 上，跨 DEX 引用容易触发预验证问题。尽量保持补丁 DEX 的完整性，或采用 Tinker 的 DEX 合并策略。
3. **对补丁包进行签名验证**：加载补丁前，使用 RSA/ECDSA 验证补丁包的数字签名，防止恶意代码注入。
4. **维护补丁版本环**：定期清理过期的补丁 DEX，防止 `dexElements` 无限增长导致类加载性能下降和内存泄漏。
5. **在 Dalvik 和 ART 设备上分别测试**：两种运行时的热修复行为差异巨大，尤其是 `dex2oat` 的 inline cache 和 AOT 编译策略。
6. **热修复不适用于所有变更**：只能修改方法体逻辑，不能新增/删除字段、修改方法签名、修改继承关系、修改资源 ID。超出这些限制的变更必须通过应用升级解决。
7. **做好补丁加载的降级和熔断机制**：如果补丁加载失败或导致崩溃，应能自动回滚到原始 APK 状态，避免大面积线上故障。

## 常见坑点

1. **补丁 DEX 放在数组末尾**：如果误将补丁 `Element[]` 追加到原数组后面，由于 `findClass` 优先匹配前面的 DEX，补丁永远不会生效。
2. **字段或方法签名变更**：补丁类中修改了字段类型或方法签名，会导致运行时 `NoSuchFieldError`、`NoSuchMethodError` 或 `IncompatibleClassChangeError`。
3. **静态初始化器 `<clinit>` 不重新执行**：如果原类已经被加载过，替换类后 `<clinit>` 不会再次运行。原类的静态状态会保留，可能与新逻辑不一致。
4. **Native 库补丁复杂度高**：替换 `.so` 文件不仅需要更新 `nativeLibraryPathElements`，还需要处理已加载 so 的缓存和符号解析，非常容易出错。
5. **Android P+ 隐藏 API 限制**：反射访问 `BaseDexClassLoader.pathList` 等私有字段在 Android P+ 上受到限制，需要借助 `setHiddenApiExemptions` 或 Unsafe 绕过，兼容性风险高。
6. **补丁包未做 odex/oat 优化**：某些设备上，如果补丁 DEX 未经过 `dex2oat`，ART 会退回到解释执行模式，导致性能严重下降。
7. **混淆后的类名不匹配**：如果原 APK 和补丁包使用了不同的混淆映射，补丁类名可能与原类名不一致，导致 `ClassNotFoundException`。

## 知识延伸

- **Tinker 的 Gradle 插件源码**：深入学习 Tinker 如何在编译期插入 `hack.dex` 引用、如何生成补丁包、如何执行 DEX 合并。理解其 `tinkerPatch` Task 的完整构建流程。
- **ART 方法结构体解析**：阅读 AOSP `art/runtime/art_method.h`，了解 ART 中 `ArtMethod` 的内存布局，理解 AndFix 的 Native 替换原理及其在不同 Android 版本上的适配难点。
- **热修复与 ClassLoader 隔离**：探索使用自定义 ClassLoader 完全隔离补丁类的方式，避免修改系统 `PathClassLoader`，提升稳定性和兼容性。
- **增量 DEX 与 BsDiff**：学习如何仅生成变更类的 DEX 差异包，结合 `DexClassLoader` 的增量加载，进一步缩小补丁体积。
