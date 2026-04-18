# 第三十天 课后练习

## 编码题

### 练习 1：Handler 内部类泄漏复现与修复（60 分钟）
创建一个 `LeakyActivity`，在 `onCreate()` 中通过匿名内部类的方式创建一个 `Runnable`，并使用 `Handler.postDelayed(runnable, 30000)` 延迟 30 秒执行。
要求：
1. 编译运行后，旋转设备 3 次，等待 LeakCanary 报告泄漏。
2. 截取 LeakCanary 的 leak trace，指出泄漏原点（第一个 LEAKING 节点）和导致泄漏的具体字段。
3. 将 `Runnable` 重构为 `static` 内部类，并使用 `WeakReference<LeakyActivity>` 访问外部 Activity。
4. 再次旋转设备 3 次，确认泄漏消失。

### 练习 2：Fragment View 泄漏复现（60 分钟）
创建一个 `LeakyFragment`，在 `onCreateView()` 中将根 `View` 保存到一个 `var` 属性中。在 `onDestroyView()` 后，启动一个后台线程，5 秒后"打印"该 View 的宽度。
要求：
1. 编译运行，进入该 Fragment 后按返回键退出，等待 LeakCanary 报告。
2. 在 leak trace 中找出保留 View 层次结构的具体字段名。
3. 修复泄漏：在 `onDestroyView()` 中将 View 引用置空，并在线程中检查引用是否仍然有效。

### 练习 3：LeakCanary Instrumentation 集成（60 分钟）
在项目的 `androidTest` 源码集中集成 `leakcanary-android-instrumentation`。
要求：
1. 编写一个 Espresso 测试：启动 `LeakyActivity`，然后调用 `finish()`，最后断言 `NoLeakDetected()`。
2. 故意在 `LeakyActivity` 中引入一个静态 `OnClickListener` 持有 Activity 引用，验证测试会失败，并检查失败消息中是否包含泄漏的 Activity 类名。
3. 修复泄漏后，再次运行测试，确认通过。

## 源码阅读题

### 练习 4：LeakCanary 源码分析（45 分钟）
阅读 `leakcanary.ObjectWatcher.watch()` 和 `shark.HeapAnalyzer.analyze()` 的源码，回答：
1. `ObjectWatcher` 是如何判断一个对象"被保留"（retained）的？请描述 `WeakReference`、`ReferenceQueue` 和 `watchedObjects` 三者之间的协作关系。
2. `HeapAnalyzer` 是如何从 GC Root 找到保留对象的最短强引用路径的？使用了哪种图遍历算法？
3. Shark 的 leak trace 中，`LEAKING`、`NOT_LEAKING`、`UNKNOWN` 三种状态是如何被标记的？泄漏原点（leak origin）是如何确定的？

### 练习 5：AOSP 框架源码分析（45 分钟）
阅读 AOSP 中 `android.app.ActivityThread` 的 `mActivities` 字段和 `handleDestroyActivity()` 方法，回答：
1. `mActivities` 的数据结构是什么？Activity 创建和销毁时分别如何操作该结构？
2. 如果一个 Activity 已经从 `mActivities` 中移除，为什么仍然可能泄漏？请结合 `LocationManager` 持有 Listener 的场景说明强引用链。
3. 在 Shark 的 leak trace 中，上述场景会体现为 `INSTANCE_FIELD` 边还是 `LOCAL_VARIABLE` 边？为什么？

## 设计分析题

### 练习 6：防泄漏架构设计（60 分钟）
场景：你的团队正在开发一个社交应用，需要在多个页面中集成以下功能：
- 实时定位（`LocationManager`）
- 长连接消息接收（基于 WebSocket 的 `MessageService`）
- 图片缓存（`LruCache<String, Bitmap>`）
- 全局事件总线（`EventBus` 或 `LiveData`）
要求：
1. 针对以上四个功能，分别说明如何在架构层面防止 Activity/Fragment 泄漏。给出具体的代码模式或设计原则。
2. 如果必须使用匿名内部类（如 Kotlin 的 lambda），说明在什么条件下它是安全的，什么条件下会泄漏。
3. 设计一个 CI 检查方案，确保每次 PR 合并前都能自动检测出新增的内存泄漏。

## 场景思考题

### 练习 7：LeakCanary 误报排查（30 分钟）
场景：LeakCanary 报告了一个泄漏，leak trace 的第一个节点是 `android.view.inputmethod.InputMethodManager.mLastSrvView`，后续节点指向了你的 Activity 中的一个 `EditText`。
要求：
1. 判断这是否是一个可以修复的应用层泄漏，还是一个已知的系统级泄漏。
2. 如果是系统级泄漏，LeakCanary 是如何避免将其显示为误报的？它的排除机制基于什么（类名？字段名？Android 版本？）
3. 作为开发者，你应该采取什么行动（忽略 / 升级 LeakCanary / 报告 Google / 尝试 workaround）？
