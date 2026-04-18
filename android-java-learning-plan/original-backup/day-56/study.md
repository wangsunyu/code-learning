# 第五十六天：结业总结 — 知识体系梳理、高频面试题 100 问分类整理、AOSP 源码阅读路线图、后续成长路线

## 学习目标

1. 系统梳理过去 8 周所学的 Android/Java 完整知识体系，建立清晰的知识地图。
2. 掌握高频面试题的答题框架，能够结合源码和项目经验给出有深度的回答。
3. 制定一份可执行的 AOSP 源码阅读路线图，明确入门、进阶、高级三个阶段的重点文件。
4. 规划未来 6 个月到 1 年的技术成长路线，包含具体的学习目标、行动项和验收标准。
5. 完成对整个学习计划的复盘，识别知识盲区并制定补强计划。

---

## 核心概念一：Android/Java 知识体系全景图

### 1.1 Java 核心

- **JVM 内存模型**：程序计数器、虚拟机栈、本地方法栈、堆、方法区（元空间）。理解各区域的作用和 OOM 场景。
- **垃圾回收**：G1、CMS、ZGC 的基本原理；强引用、软引用、弱引用、虚引用的区别与使用场景。
- **类加载机制**：双亲委派模型、打破双亲委派（Tomcat、OSGi）、自定义 ClassLoader。
- **并发编程**：volatile 的内存语义、synchronized 的锁升级（无锁 -> 偏向锁 -> 轻量级锁 -> 重量级锁）、AQS 核心设计、线程池参数与拒绝策略、Handler/Looper/ MessageQueue 的协作模型。
- **IO/NIO**：BIO、NIO、AIO 的区别；Selector、Channel、Buffer 的核心概念。
- **反射与注解**：反射的性能开销、注解的保留策略（SOURCE/CLASS/RUNTIME）、APT 编译时注解处理。
- **设计模式**：单例（DCL + volatile）、Builder（AlertDialog/Retrofit）、Adapter（RecyclerView）、Observer（LiveData）、责任链（OkHttp 拦截器）。

### 1.2 Android 基础

- **四大组件生命周期**：Activity（启动模式、生命周期回调、onSaveInstanceState）、Service（startService vs bindService、前台服务）、BroadcastReceiver（有序广播 vs 无序广播、本地广播）、ContentProvider（URI 匹配、跨进程数据共享）。
- **View 绘制流程**：MeasureSpec 的生成规则、Measure -> Layout -> Draw 的完整流程、invalidate() 与 requestLayout() 的区别。
- **自定义 View**：Canvas/Paint/Path 的基础用法、属性动画（ValueAnimator/ObjectAnimator）、事件分发（dispatchTouchEvent -> onInterceptTouchEvent -> onTouchEvent）、滑动冲突解决策略。
- **IPC 机制**：Binder 的底层原理（mmap、驱动、ServiceManager）、AIDL 的生成与使用、Messenger 的适用场景。

### 1.3 数据与网络

- **持久化**：SQLite/Room（编译时校验、Migration、FTS）、SharedPreferences/DataStore（类型安全、异步 API）、文件存储与 Scoped Storage（Android 10+ 分区存储）。
- **网络**：OkHttp（拦截器链、连接池、缓存策略）、Retrofit（动态代理、ServiceMethod 缓存、CallAdapter）、HTTP/2 与 QUIC 的基础概念。
- **图片加载**：Glide（生命周期绑定、三级缓存、RequestOptions）、Bitmap 内存管理（inSampleSize、inBitmap、RGB_565）。

### 1.4 架构与 Jetpack

- **架构演进**：MVC -> MVP -> MVVM -> MVI 的演进路径、各自的优缺点和适用场景。
- **Jetpack 核心组件**：ViewModel（配置变更存活机制、SavedStateHandle）、LiveData（观察者模式、生命周期感知）、Lifecycle（生命周期回调的抽象）、Navigation（单 Activity 架构、DeepLink）、Repository（数据源抽象）、Paging（PagingSource、RemoteMediator）、WorkManager（可靠的后台任务调度）。
- **依赖注入**：Dagger 2 的编译时图构建、Hilt 的简化封装、@Inject/@Module/@Component 的作用。

### 1.5 性能优化

- **性能分析工具**：Android Profiler（CPU/Memory/Network）、Systrace（主线程阻塞分析）、LeakCanary（内存泄漏检测）、Layout Inspector（布局层级检查）。
- **启动优化**：冷启动流程拆解、延迟初始化、Splash Theme、Baseline Profiles。
- **UI 渲染优化**：过度绘制治理、布局扁平化（ConstraintLayout）、RecyclerView 优化（RecycledViewPool、固定高度）、Bitmap 优化。
- **内存优化**：内存泄漏排查、大对象监控、LruCache 使用、进程内存限制。
- **APK 瘦身**：资源压缩（webp）、代码混淆（R8）、动态功能模块、资源移除（shrinkResources）。
- **电量优化**：Doze 模式、App Standby、JobScheduler/WorkManager 的批量任务调度、减少唤醒锁和 GPS 使用。

### 1.6 高级主题

- **JNI/NDK**：Java 与 C/C++ 的交互、so 库的加载与兼容（abiFilters）。
- **热修复与插件化**：Tinker（类替换、资源替换）、Sophix（即时生效）、RePlugin（插件化框架）。
- **组件化与路由**：ARouter/WMSRouter 的跨模块通信、编译隔离与运行时路由。
- **响应式编程**：RxJava 的调度器、背压、操作符（map/flatMap/switchMap/debounce）、Disposable 管理。
- **Flutter 混合开发**：Flutter Engine 的嵌入、Platform Channel 的通信机制。
- **测试与 CI/CD**：单元测试（JUnit/Mockito）、集成测试（Room/Espresso）、CI/CD 流水线设计（GitHub Actions/Jenkins）、质量门禁（Lint/JaCoCo/SonarQube）。
- **隐私合规**：权限最小必要原则、隐私政策、第三方 SDK 初始化时机、数据加密存储。

---

## 核心概念二：高频面试题 100 问分类整理

### 2.1 Activity / Framework（1-15）

1. Activity 的启动流程是怎样的？AMS 和 ActivityThread 如何协作？
2. 四种启动模式的区别，以及各自的使用场景？
3. `startActivityForResult` 在 Android 10+ 的变更及替代方案？
4. `onSaveInstanceState()` 和 `onRestoreInstanceState()` 的调用时机？
5. `Activity` 的 `onNewIntent()` 在什么情况下触发？
6. `Application` 和 `Activity` 的 `Context` 有什么区别？
7. `Window`、`WindowManager`、`DecorView` 的关系是什么？
8. `Fragment` 的生命周期与 `Activity` 的关系？
9. `Fragment` 的 `setUserVisibleHint` 和 `onResume` 哪个更适合懒加载？
10. `Service` 的 `onStartCommand` 返回值有哪些？各有什么含义？
11. `IntentService` 和 `JobIntentService` 的区别？
12. `BroadcastReceiver` 中为什么不能执行耗时操作？
13. `LocalBroadcastManager` 为什么被废弃？替代方案是什么？
14. `ContentProvider` 的 `query()` 方法是在哪个线程执行的？
15. `AndroidManifest.xml` 中的 `process` 属性有什么作用？

### 2.2 View / UI（16-30）

16. View 的绘制流程中，MeasureSpec 是如何生成的？
17. `requestLayout()` 和 `invalidate()` 的区别？
18. 自定义 View 时需要注意哪些性能问题？
19. 事件分发机制中，`onInterceptTouchEvent` 和 `onTouchEvent` 的关系？
20. 如何解决滑动冲突？`NestedScrolling` 的原理是什么？
21. `RecyclerView` 的缓存机制（四级缓存）是什么？
22. `DiffUtil` 的工作原理？它使用的是什么算法？
23. `ConstraintLayout` 相比 `RelativeLayout` 的优势是什么？
24. `SurfaceView` 和 `TextureView` 的区别？
25. `WebView` 的内存泄漏原因及解决方案？
26. `Canvas` 的 `save()` 和 `restore()` 有什么作用？
27. 属性动画和补间动画的本质区别？
28. `ViewStub` 的使用场景和注意事项？
29. `CoordinatorLayout` 和 `Behavior` 的工作原理？
30. `AppBarLayout` 的滚动折叠效果是如何实现的？

### 2.3 性能优化（31-45）

31. 如何做冷启动优化？请给出具体的优化手段和数据指标。
32. 内存泄漏有哪些常见场景？如何排查？
33. ANR 的产生原因及分析思路？
34. APK 瘦身有哪些常用方案？
35. 如何检测和优化过度绘制？
36. `Bitmap` 的内存占用如何计算？如何优化？
37. `LruCache` 和 `DiskLruCache` 的实现原理？
38. `StrictMode` 能检测哪些问题？
39. Systrace 和 Android Profiler 分别适合分析什么问题？
40. `Choreographer` 的工作原理？掉帧是如何产生的？
41. 电量优化有哪些方向？
42. `Doze` 模式和 `App Standby` 对应用有什么影响？
43. `Baseline Profiles` 是什么？它能带来哪些收益？
44. `LeakCanary` 的 dominator tree 是什么？
45. `RecyclerView` 的 `setHasFixedSize(true)` 有什么作用？

### 2.4 架构 / Jetpack（46-60）

46. MVP 和 MVVM 的区别？各自的优缺点？
47. ViewModel 如何在配置变更后存活？
48. LiveData 的观察者模式为什么不会内存泄漏？
49. Jetpack Navigation 的优缺点？
50. `SavedStateHandle` 和 `onSaveInstanceState()` 的关系？
51. `LifecycleObserver` 的 `ON_STOP` 和 `ON_DESTROY` 有什么区别？
52. `Repository` 模式的设计意图是什么？
53. `Paging 3` 的 `RemoteMediator` 和 `PagingSource` 的区别？
54. `WorkManager` 如何保证任务的可靠执行？
55. `Room` 的 `@Transaction` 注解有什么作用？
56. `DataBinding` 的编译时生成机制是什么？
57. `Hilt` 相比 `Dagger 2` 做了哪些简化？
58. `MVI` 相比 `MVVM` 的核心改进是什么？
59. `SingleLiveEvent` 和 `EventWrapper` 的作用是什么？
60. `Flow` 和 `LiveData` 在 Android 中如何选型？

### 2.5 网络 / 数据（61-75）

61. OkHttp 的拦截器链设计有什么优点？
62. OkHttp 的连接池（ConnectionPool）是如何工作的？
63. Retrofit 的动态代理是如何实现的？
64. Glide 是如何实现生命周期绑定的？
65. Glide 的三级缓存分别是什么？
66. Room 的迁移策略有哪些？如何处理复杂迁移？
67. `SQLite` 的 `EXPLAIN QUERY PLAN` 有什么作用？
68. `SharedPreferences` 的 `apply()` 和 `commit()` 有什么区别？
69. `DataStore` 相比 `SharedPreferences` 的优势？
70. `HTTP` 缓存策略（Cache-Control、ETag、Last-Modified）是什么？
71. `HTTPS` 的握手流程是什么？
72. `WebSocket` 和 `SSE` 的区别？
73. `Protobuf` 相比 `JSON` 的优势？
74. `RxJava` 的背压（Backpressure）是什么？如何处理？
75. `SocketTimeoutException` 和 `ConnectTimeoutException` 的区别？

### 2.6 高级主题（76-90）

76. Binder 的通信原理是什么？为什么 Android 使用 Binder 而不是 Socket？
77. `AIDL` 的 `in`、`out`、`inout` 参数修饰符有什么区别？
78. `Zygote` 进程的作用是什么？
79. `AMS`（ActivityManagerService）的主要职责是什么？
80. `WMS`（WindowManagerService）的主要职责是什么？
81. 热修复的原理是什么？Tinker 和 Sophix 的区别？
82. 插件化的原理是什么？RePlugin 和 Small 的区别？
83. `JNI` 中 `NewGlobalRef` 和 `NewLocalRef` 的区别？
84. `Flutter` 的 Platform Channel 是如何工作的？
85. `Jetpack Compose` 的重组（Recomposition）机制是什么？
86. `Kotlin Coroutines` 的 `Dispatchers` 有哪些？
87. `Kotlin` 的 `inline`、`noinline`、`crossinline` 有什么区别？
88. `Java` 的 `volatile` 能保证原子性吗？为什么？
89. `synchronized` 和 `ReentrantLock` 的区别？
90. `ThreadLocal` 的内存泄漏风险是什么？

### 2.7 测试 / CI/CD / 工程化（91-100）

91. `InstantTaskExecutorRule` 的作用是什么？
92. `MigrationTestHelper` 和 `inMemoryDatabaseBuilder` 的区别？
93. Espresso 的 `IdlingResource` 是什么？
94. `Fake` 和 `Mock` 在测试中如何选型？
95. JaCoCo 的覆盖率报告如何排除 generated 代码？
96. GitHub Actions 的 `actions/cache` 缓存了哪些内容？
97. Gradle 的 Build Cache 和 Configuration Cache 有什么区别？
98. Android 的 `versionCode` 和 `versionName` 有什么区别？
99. ProGuard/R8 的 `keep` 规则有哪些常见写法？
100. 如何设计一个可复现的 Android CI/CD 构建流水线？

---

## 核心概念三：AOSP 源码阅读路线图

### 3.1 入门阶段（建立整体认知）

| 源码文件 | 阅读重点 |
|----------|----------|
| `ActivityThread.java` | Activity 启动流程、生命周期回调分发、Application 初始化 |
| `Activity.java` | `startActivity()`、`onCreate()`、`onResume()` 的调用链 |
| `ViewGroup.dispatchTouchEvent()` | 事件分发机制的核心逻辑 |
| `Handler.java` / `Looper.java` / `MessageQueue.java` | Handler 机制的完整实现 |

### 3.2 进阶阶段（理解系统服务）

| 源码文件 | 阅读重点 |
|----------|----------|
| `ActivityManagerService.java` | 任务栈管理、进程启动、Activity 调度 |
| `WindowManagerService.java` | 窗口管理、Surface 合成、焦点管理 |
| `ViewRootImpl.java` | `performTraversals()`、Measure/Layout/Draw 的触发 |
| `Choreographer.java` | VSYNC 信号接收、FrameCallback 调度 |

### 3.3 高级阶段（深入底层机制）

| 源码文件 | 阅读重点 |
|----------|----------|
| `Binder.java` / `IPCThreadState.cpp` | Binder 驱动、跨进程通信的 native 实现 |
| `SurfaceFlinger.cpp` | 图形合成、VSync 机制、Layer 管理 |
| `ZygoteInit.java` | Zygote 进程的启动、预加载、fork 新进程 |
| `SystemServer.java` | 系统服务的启动顺序（AMS、WMS、PMS 等） |

### 3.4 阅读方法建议

1. **先读 Java 层，再读 Native 层**：Java 层的逻辑更贴近应用开发，容易建立整体认知；Native 层（C++）细节复杂，适合在需要深入时阅读。
2. **结合日志和断点**：在模拟器或真机上运行自定义 ROM，在关键路径插入日志，验证自己的理解。
3. **阅读官方文档和博客**：AOSP 源码庞大，单独阅读容易迷失。结合官方文档、Gityuan、weishu 等优质博客，事半功倍。
4. **从问题出发**：不要漫无目的地读源码。带着具体问题（如"Activity 启动时为什么有白屏？"）去追踪代码，效率更高。
5. **建立源码索引笔记**：为每个核心类建立笔记，记录类的职责、关键方法、调用链、容易混淆的概念。定期回顾。

---

## 核心概念四：后续成长路线

### 4.1 3 个月内（巩固基础 + 面试准备）

- **精读 5 个核心 AOSP 源码文件**：`ActivityThread.java`、`Handler.java`、`ViewRootImpl.java`、`ActivityManagerService.java`、`Binder.java`。
- **完成高频面试题 100 问的口述练习**：每道题能用 2-3 分钟清晰表达原理、源码依据和最佳实践。
- **整理个人项目并开源到 GitHub**：完善 README、补充测试、修复已知问题，作为简历中的亮点项目。
- **完成 3 轮模拟面试**：找资深 Android 开发或面试官进行模拟，记录薄弱点并针对性补强。
- **输出 2 篇源码阅读博客**：每篇不少于 1500 字，包含原理分析、源码追踪、时序图和个人总结。

### 4.2 6 个月内（深入专项 + 技术输出）

- **选择一个垂直领域深入研究**：性能优化、架构设计、音视频开发、安全逆向。
- **深入学习 NDK / OpenGL ES**：具备音视频开发的基础能力，能够阅读和理解 C/C++ 代码。
- **参与一个中大型项目的架构设计或性能优化专项**：将所学知识应用到实际工作中，积累复杂问题的解决经验。
- **输出 3 篇以上技术博客或演讲**：通过写作和演讲巩固知识，建立个人技术影响力。
- **学习 Kotlin Multiplatform 或 Jetpack Compose**：了解 Android 生态的最新发展方向，为技术选型做准备。

### 4.3 1 年内（带队能力 + 行业影响力）

- **具备带队能力**：能够独立完成从需求分析、技术选型、架构设计、开发测试到上线运维的完整项目周期。
- **深入研究某一垂直领域并成为团队专家**：如性能优化专家、架构专家、音视频专家。
- **建立个人技术影响力**：通过博客、开源项目、技术社区分享（如掘金、知乎、GitHub、技术大会）扩大影响力。
- **关注 Android 生态的最新发展**：Jetpack Compose、Kotlin Multiplatform、Wear OS、Android Auto、AI on Device 等。
- **培养 mentoring 能力**：能够指导初中级工程师成长，提升团队整体技术水平。

---

## 核心概念五：推荐学习资源

### 5.1 书籍

1. 《Android 开发艺术探索》— 任玉刚（Activity/View/IPC 源码详解）
2. 《深入理解 Android 内核设计思想》— 林学森（系统服务与 Framework 机制）
3. 《Java 并发编程实战》— Brian Goetz（并发理论与最佳实践）
4. 《重构：改善既有代码的设计》— Martin Fowler（代码质量与重构技巧）
5. 《Android 进阶之光》— 刘望舒（性能优化与高级主题）
6. 《深入理解计算机系统》— Randal E. Bryant（计算机底层原理，适合长期阅读）

### 5.2 博客与专栏

- **Gityuan**：AOSP 源码分析经典博客，涵盖 AMS、WMS、Binder 等核心模块。
- **weishu**：Android 系统原理、热修复、插件化深度文章。
- **扔物线（朱凯）**：自定义 View、动画、性能优化系列文章。
- **美团技术团队**：Android 性能优化、架构设计、工程化实践。

### 5.3 开源项目

- **Android Architecture Components Samples**：Google 官方的 Jetpack 示例项目。
- **iosched**：Google I/O 官方应用，展示现代 Android 开发的最佳实践。
- **Plaid**：Material Design 示例应用，涵盖动画、过渡、自定义 View。
- **NowInAndroid**：Google 官方的现代 Android 开发参考应用，使用 Compose、MVI、Hilt 等最新技术栈。

---

## 最佳实践（学习层面）

1. **源码阅读贵在精不在多**：与其泛泛阅读 100 个文件，不如精读 10 个核心文件并彻底理解。
2. **输出是最好的输入**：每学完一个主题，尝试写一篇博客或做一场分享，能暴露很多自以为懂其实不懂的地方。
3. **项目驱动学习**：不要只看书和博客，要动手写代码。一个完整的个人项目胜过 100 篇读书笔记。
4. **定期复盘**：每月回顾一次学习进度，调整计划。识别薄弱点并集中突破。
5. **保持好奇心**：Android 开发连接了操作系统、图形渲染、网络通信、硬件传感器，保持对底层原理的好奇心，才能走得更远。
6. **建立知识库**：使用 Notion、Obsidian 或语雀建立自己的技术知识库，将读书笔记、源码分析、面试题答案、项目经验系统化管理。
7. **参与开源社区**：为开源项目提交 PR、参与 Issue 讨论、回答 StackOverflow 问题，都是快速提升技术能力的方式。
8. **跨领域学习**：适当学习产品设计、数据分析、项目管理等软技能，提升综合竞争力。

---

## 常见坑点（职业发展层面）

1. **只追求面试题的背诵，不理解底层原理**：面试官稍微追问就会露馅，且无法解决实际工程问题。
2. **技术栈过于狭窄**：只会写业务代码，不懂性能优化、架构设计、测试和 CI/CD，职业天花板很低。
3. **忽视软技能**：沟通能力、项目管理能力、团队协作能力同样是高级工程师必备的素质。
4. **盲目追新**：Kotlin、Compose、Flutter 都很好，但如果基础不牢，学了也只会皮毛。
5. **不注重技术输出**：默默学习但不写作、不分享、不开源，很难建立个人品牌和行业影响力。
6. **缺乏长期规划**：没有明确的职业目标和学习计划，容易陷入"工作三年却只有一年经验"的困境。
7. **过度依赖框架**：只会在框架提供的抽象层上写代码，不理解底层实现，遇到框架 bug 或性能瓶颈时束手无策。

---

## 知识延伸

1. **Android 架构的未来趋势**：Google 正在大力推广 Jetpack Compose 作为 UI 开发的首选方案，同时 Kotlin Multiplatform 也在快速发展。未来 3-5 年内，Android 开发可能会与 iOS 开发在共享业务逻辑层上更加融合。
2. **AI on Device**：随着端侧 AI 芯片的普及，越来越多的应用开始在设备本地运行机器学习模型（如 TensorFlow Lite、ONNX Runtime）。Android 开发者需要了解如何将 AI 能力集成到移动应用中。
3. **隐私计算与联邦学习**：在数据合规要求日益严格的背景下，如何在"不收集原始数据"的前提下实现个性化推荐和模型训练，成为高级技术方向。
4. **可穿戴设备与物联网**：Wear OS、Android Auto、Android TV 等生态正在扩展 Android 开发者的能力边界，带来新的职业机会。

---

## 最后的话

8 周的学习只是一个开始。Android 开发的美妙之处在于它连接了 Java/Kotlin 语言、Linux 系统、图形渲染、网络通信和硬件传感器。保持对源码的好奇心，对用户体验的敬畏心，你会在这个领域走得更远。

Keep coding. Keep reading source. Keep shipping.
