# 第三十八天 课后练习

## 练习 1：源码阅读题 — ClassLoader 类查找链
阅读 AOSP `libcore/dalvik/src/main/java/dalvik/system/BaseDexClassLoader.java` 和 `DexPathList.java`，回答以下问题：
1. 画出从 `loadClass("com.example.Calculator")` 到最终找到类定义的完整调用链（包含 `findClass`、`DexPathList.findClass`、`dexElements` 遍历）。
2. 为什么将补丁 DEX 插入到 `dexElements` 的 index 0 位置就能让补丁类优先被加载？如果误插入到末尾，会出现什么现象？
3. `DexPathList` 中的 `Element` 除了包含 DEX 文件，还可能包含什么？（提示：查看 `Element` 的构造函数）

## 练习 2：编码题 — 最小热修复加载器
编写一个 `HotFixLoader` 工具类，要求：
1. 接收一个补丁 `.dex` 文件路径；
2. 反射获取应用 `PathClassLoader` 的 `pathList.dexElements`；
3. 创建一个 `DexClassLoader` 加载补丁 DEX；
4. 将补丁的 `Element[]` 合并到原数组的**最前面**；
5. 将合并后的数组写回应用 ClassLoader。

测试步骤：
- 原始 `Calculator.add(1, 1)` 返回 `2`；
- 制作一个补丁 DEX，其中 `Calculator.add(1, 1)` 返回 `3`；
- 调用 `HotFixLoader.install(context, patchDex)` 后，再次调用 `Calculator.add(1, 1)`，验证返回值为 `3`。
请提供 `HotFixLoader` 的完整代码和测试验证代码。

## 练习 3：概念分析题 — Dalvik 的 `CLASS_ISPREVERIFIED`
在 Dalvik 虚拟机中，如果一个类只引用同一个 DEX 文件中的其他类，它会被打上 `CLASS_ISPREVERIFIED` 标志。请回答：
1. 为什么热修复将某个类移动到补丁 DEX 后，会导致引用它的原类抛出 `IllegalAccessError`？请用一个具体的时序例子说明。
2. Tinker 是如何解决这个问题的？请解释“插桩（AntilazyLoad）”和“DEX 合并”两种方案的原理和优缺点。
3. ART（Android 5.0+）是否也存在 `CLASS_ISPREVERIFIED` 问题？为什么 Tinker 在 ART 设备上仍然采用 DEX 合并方案？

## 练习 4：架构对比题 — AndFix、Tinker、Sophix
请从以下维度对比 AndFix、Tinker、Sophix 三个热修复框架：

| 维度 | AndFix | Tinker | Sophix |
|------|--------|--------|--------|
| 修复机制 | | | |
| 修复粒度 | | | |
| 生效时机 | | | |
| 补丁体积 | | | |
| ART 兼容性 | | | |
| 开源/商业 | | | |

基于以上对比，为以下两种业务场景推荐最合适的热修复方案，并说明理由：
1. 一款金融银行 App，要求即时修复线上崩溃（如空指针），但允许用户下次启动时生效；
2. 一款社交直播 App，要求在不重启应用的情况下即时修复某个 UI 显示 bug。

## 练习 5：场景思考题 — 热修复的边界与限制
你的团队希望通过热修复解决一个线上问题：某个 Activity 的 `onCreate` 中调用了一个工具类 `Utils` 的静态方法，该方法内部逻辑有误。你制作了补丁 DEX，修改了 `Utils` 的方法体。请分析以下情况热修复是否可行，如果不可行请说明原因：
1. `Utils` 类已经被加载过（用户已经打开过该 Activity）；
2. 补丁中不仅修改了 `Utils` 的方法体，还新增了一个静态字段；
3. 补丁中修改了 `Utils` 某方法的签名（增加了一个参数）；
4. `Utils` 是一个 Kotlin `object`（单例对象），其 `<clinit>` 中初始化的状态在补丁后需要重置。

## 练习 6：源码阅读题 — ART 的 inline cache
阅读 AOSP `art/runtime/art_method.h` 和相关博客，回答：
1. 什么是 ART 的 inline cache？它是如何优化虚方法调用性能的？
2. 如果 AndFix 在运行时用 Native 代码替换了某个方法的入口指针，但调用方已经被 AOT 编译并且内联了旧方法，会发生什么？
3. 为什么 Tinker 选择“全量 DEX 合并 + 应用重启”而不是 AndFix 的 Native 替换？

## 练习 7：设计分析题 — 热修复的安全与降级
你负责为一款日活千万的 App 引入热修复能力。请设计一套完整的热修复发布与监控体系，要求包含：
1. 补丁包的分发和下载流程；
2. 补丁加载前的安全校验机制（签名、MD5、版本匹配）；
3. 补丁加载失败或导致崩溃时的自动回滚/熔断机制；
4. 线上监控指标（补丁成功率、崩溃率、回滚率）。
