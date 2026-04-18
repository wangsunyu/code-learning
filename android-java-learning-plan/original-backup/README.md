# Android Java 进阶学习计划（8周 / 56天）

> **面向对象**：有 8 年以上开发经验，首次系统学习 Android + Java 的资深开发者。
> **学习节奏**：工作日 2 小时/天，周末 4 小时/天。
> **核心策略**：跳过基础语法水时长，直接深入原理、源码、工程实践。以「为什么这样设计」替代「怎么用」。

---

## 时间总览

| 阶段 | 周期 | 主题 | 关键产出 |
|------|------|------|----------|
| Phase 1 | Week 1 | Java 核心与 Android 运行态 | 手写 EventBus |
| Phase 2 | Week 2 | Android 基础与 UI 源码 | 自定义图表 View |
| Phase 3 | Week 3 | 数据持久化与网络层 | 带离线缓存的新闻客户端 v1 |
| Phase 4 | Week 4 | Jetpack 架构与组件化思想 | 用 Jetpack 重构新闻客户端 v2 |
| Phase 5 | Week 5 | 性能优化方法论 | 性能优化报告 + Demo |
| Phase 6 | Week 6 | 高级主题（IPC / NDK / 热修复 / 插件化） | 组件化 Demo App |
| Phase 7 | Week 7 | 测试与工程化 | CI/CD 流水线 |
| Phase 8 | Week 8 | 综合实战 | 完整项目 + 面试梳理 |

---

## Week 1：Java 核心与 Android 运行态

**目标**：把 Java 当作「Android 的系统语言」来学，而不是独立的桌面语言。重点对比 JVM 与 ART 的差异。

- **Day 01**：Java 8~17 特性速通 + Android 兼容性矩阵 + 与 Kotlin 的互调用边界
- **Day 02**：JVM 内存模型、GC 算法、类加载机制 → ART/Dalvik 的差异
- **Day 03**：泛型擦除、反射、注解处理器（APT）→ 手写 ButterKnife 简化版
- **Day 04**：Java 并发全家桶：volatile/synchronized/JUC → Handler/Looper/AsyncTask 原理
- **Day 05**：IO/NIO、序列化机制、Parcelable vs Serializable、ProGuard/R8 混淆规则
- **Day 06**：设计模式在 Android 源码中的映射（单例、Builder、适配器、观察者、责任链）
- **Day 07**：**周末项目**：手写一个基于反射 + 注解的简易 EventBus（含线程切换）

---

## Week 2：Android 基础与 UI 源码

**目标**：不看 API 文档堆砌，直接读源码理解 Activity/View 的生命周期和绘制机制。

- **Day 08**：Android Studio 高级调试、Gradle 构建流程、APK 结构、AAPT2
- **Day 09**：Activity 生命周期源码（AMS + ActivityThread）、启动模式与任务栈、Intent Flag 全解
- **Day 10**：Service（start/bind/foreground）、BroadcastReceiver、ContentProvider 启动与 IPC 流程
- **Day 11**：View 绘制流程：MeasureSpec → Measure → Layout → Draw，自定义 View 基础
- **Day 12**：自定义 View 进阶：Canvas/Paint/Path/Matrix，属性动画底层（ObjectAnimator/ValueAnimator）
- **Day 13**：事件分发机制源码全解析：从 Activity.dispatchTouchEvent 到 View.onTouchEvent
- **Day 14**：**周末项目**：手写一个支持动画、多数据系列的自定义折线图 View

---

## Week 3：数据持久化与网络层

**目标**：掌握 Android 存储权限演进和高性能网络层搭建。

- **Day 15**：SharedPreferences 源码缺陷、MMKV 设计、DataStore 替代方案
- **Day 16**：SQLite 高级用法、Room ORM 源码、数据库迁移策略、索引与查询优化
- **Day 17**：文件存储、MediaStore、SAF、Scoped Storage 适配（Android 10+）
- **Day 18**：HTTP/HTTPS、OkHttp 拦截器链、连接池、缓存策略源码
- **Day 19**：Retrofit 动态代理、Gson 反射解析、protobuf/flatbuffers 序列化性能对比
- **Day 20**：Bitmap 内存计算、LRUCache、图片加载框架 Glide 架构解析（生命周期绑定 + 三级缓存）
- **Day 21**：**周末项目**：基于 Retrofit + Room + Glide 构建带离线缓存的新闻客户端 v1

---

## Week 4：Jetpack 架构与组件化思想

**目标**：用 Jetpack 写出可维护的代码，同时理解其源码设计思想。

- **Day 22**：MVC/MVP/MVVM/MVI 在 Android 中的演进与选型
- **Day 23**：ViewModel 源码、SavedState、生命周期感知设计（LifecycleOwner）
- **Day 24**：LiveData vs StateFlow、Kotlin Flow 在 UI 层的最佳实践
- **Day 25**：Navigation 组件、DeepLink、单 Activity 多 Fragment 架构
- **Day 26**：Repository 模式、Paging 分页、Room 数据库视图（Database View）
- **Day 27**：WorkManager 后台任务调度、Doze/Standby 模式适配、前台服务合规
- **Day 28**：**周末项目**：用 Jetpack 全套（ViewModel + LiveData + Room + Navigation）重构新闻客户端 v2

---

## Week 5：性能优化方法论

**目标**：掌握系统性性能分析与优化工具，建立「优化 checklist」。

- **Day 29**：Profiler 深度使用：CPU/Memory/Network/Energy 分析
- **Day 30**：内存泄漏排查：LeakCanary 原理、常见泄漏场景（静态持有、匿名内部类、WebView）
- **Day 31**：UI 渲染优化：Overdraw、Hierarchy Viewer、ConstraintLayout 性能优势、异步布局
- **Day 32**：启动优化：冷启动流程拆解、Systrace 分析、异步初始化框架（启动器）
- **Day 33**：包体积优化：资源压缩（webp）、R8/ProGuard、代码精简、动态功能模块
- **Day 34**：电量优化：JobScheduler、AlarmManager、网络请求合并、定位策略
- **Day 35**：**周末项目**：对一个给定的 Demo App 进行全面性能优化并输出优化报告

---

## Week 6：高级主题

**目标**：理解 Android 系统层原理，具备阅读 AOSP 源码和解决疑难问题的能力。

- **Day 36**：Binder IPC 机制、AIDL 自动生成源码解析、Messenger 与 AIDL 的选型
- **Day 37**：JNI/NDK 基础、so 加载流程（System.loadLibrary）、CMake 构建、JNI 引用类型管理
- **Day 38**：热修复原理：ClassLoader 双亲委托、插桩、AndFix/Tinker/Sophix 方案对比
- **Day 39**：插件化原理：Hook AMS/PMS、资源加载冲突、RePlugin/VirtualAPK 架构
- **Day 40**：RxJava 核心：操作符、线程切换（subscribeOn/observeOn）、背压处理、与协程的对比
- **Day 41**：组件化/模块化架构、ARouter 路由源码、模块间通信与编译隔离
- **Day 42**：**周末项目**：将新闻客户端改造为组件化架构（至少 3 个业务模块）

---

## Week 7：测试与工程化

**目标**：建立完整的质量保障体系和自动化交付能力。

- **Day 43**：单元测试（JUnit + Mockito）、UI 测试（Espresso）、集成测试策略
- **Day 44**：CI/CD 实践：GitHub Actions/Jenkins 自动构建、签名、分发
- **Day 45**：ProGuard/R8 规则编写、混淆排错、堆栈还原（retrace/mapping.txt）
- **Day 46**：代码质量：Lint 自定义规则、SonarQube、Code Review 清单
- **Day 47**：Flutter/Hybrid 混合开发边界：Flutter Engine、MethodChannel、集成方案
- **Day 48**：Android 14 新特性适配、隐私合规（权限最小化、数据收集透明化）
- **Day 49**：**周末项目**：为新闻客户端搭建完整 CI/CD + 质量门禁流水线

---

## Week 8：综合实战与面试冲刺

**目标**：通过一个完整项目串联全部知识点，并准备高频面试题。

- **Day 50**：项目实战：需求分析、技术选型、模块划分、接口设计
- **Day 51**：项目实战：基础框架搭建（网络 + 图片 + 数据库 + 路由）
- **Day 52**：项目实战：核心功能开发（列表 + 详情 + 搜索 + 收藏）
- **Day 53**：项目实战：性能调优与异常处理
- **Day 54**：项目实战：测试补充与 CI/CD 接入
- **Day 55**：项目实战：收尾、文档、APK 发布
- **Day 56**：**结业**：知识体系梳理、高频面试题 100 问、源码阅读清单、后续成长路线

---

## 每日文件夹结构

```
day-XX/
├── study.md          # 当天详细学习内容（知识点密度高）
├── examples/         # 示例代码（可直接运行或放入 Android Studio）
├── exercises.md      # 课后练习（3~5 道，含思考题）
└── review.md         # 作业批改标准 + 参考答案 + 常见错误
```

---

## 学习建议

1. **不要抄代码，要理解设计意图**。有多年经验的你，应该关注的是「为什么 Android 要这样设计」，而不是「这个 API 怎么调用」。
2. **每天至少读 10 分钟源码**。Android SDK 源码是最好的老师，配合 `sdk/sources` 目录或 [AOSP 在线源码](https://cs.android.com/)。
3. **周末项目必须手写**。不要复制粘贴，从零开始搭建框架，这样才能暴露出理解的盲区。
4. **建立错题本**。把 LeakCanary 检测到的内存泄漏、Profiler 发现的性能瓶颈记录下来，形成自己的 checklist。

---

## 推荐工具与资源

- **IDE**：Android Studio Hedgehog / Iguana
- **真机调试**：优先使用真机（Pixel / 小米 / 华为均可）
- **源码阅读**：Android SDK Sources + [cs.android.com](https://cs.android.com)
- **性能分析**：Android Profiler、Systrace、LeakCanary
- **版本管理**：Git + GitHub（每日提交学习记录）
