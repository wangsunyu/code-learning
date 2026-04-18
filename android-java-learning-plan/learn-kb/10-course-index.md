# 教材知识点索引

> 按主题分类的教材章节速查表

---

## AIDL / Binder 跨进程通信

| 教材位置 | 主题 | 项目关联 |
|----------|------|----------|
| `patch-system-dev/week-a1/day-57/study.md` | Android 进程模型与 Binder 概述 | aiuiassistant2.0 是系统级应用，使用 Binder IPC |
| `patch-system-dev/week-a1/day-58/study.md` | AIDL 语法与接口定义 | SDK 层 `*_aidl` 模块 |
| `patch-system-dev/week-a1/day-59/study.md` | Service 绑定与跨进程调用 | `lib_tts_aidl` 等 AIDL 服务绑定 |
| `patch-system-dev/week-a1/day-60/study.md` | AIDL 数据类型与定向标签 | AIDL 接口中的 in/out/inout 参数 |
| `patch-system-dev/week-a1/day-61/` | **项目：跨进程计数器 App** | Client/Service 双 APK 实践 |

**项目代码位置**：`aiuiassistant2.0/aiuiassistant2.0-speechsdk/` 下所有 `*_aidl` 模块

---

## Gradle 多模块 + Flavor 差异化构建

| 教材位置 | 主题 | 项目关联 |
|----------|------|----------|
| `patch-system-dev/week-a2/day-62/study.md` | Gradle 多模块项目结构 | 100+ 模块的 `settings.gradle.kts` |
| `patch-system-dev/week-a2/day-63/study.md` | ProductFlavor 与 BuildType | 18 个渠道定义 |
| `patch-system-dev/week-a2/day-64/study.md` | SourceSet 与资源合并 | 渠道差异资源覆盖 |
| `patch-system-dev/week-a2/day-65/study.md` | Gradle Convention 插件 | `build-logic/convention/` |
| `patch-system-dev/week-a2/day-66/study.md` | 任务与生命周期 | preBuild 资源下载 |
| `patch-system-dev/week-a2/day-67/` | **项目：3 模块 2 Flavor Demo** | 多模块 + 渠道差异注入实践 |

**项目代码位置**：`build-logic/convention/.../Variants.kt`、`build-logic/convention/.../Signing.kt`

---

## 设计模式实战

| 教材位置 | 主题 | 项目关联 |
|----------|------|----------|
| `patch-system-dev/week-a3/day-68/study.md` | 状态机模式 | `ISpeechState` + `BusinessProcessor` |
| `patch-system-dev/week-a3/day-69/study.md` | 模板方法模式 | `ResultHandler.handle()` |
| `patch-system-dev/week-a3/day-70/study.md` | 工厂模式 + 反射 | `ResultHandlerFactory` + `RecognizeFilterFactory` |
| `patch-system-dev/week-a3/day-71/study.md` | 门面模式 | `InnerCoreFunctionFacade` + `HmiSdkBridge` |
| `patch-system-dev/week-a3/day-72/study.md` | 策略模式 + 组合应用 | `ISpeechState` 不同实现 |
| `patch-system-dev/week-a3/day-73/` | **项目：简易语音助手状态机** | 命令行项目，5 种模式综合运用 |

**项目代码位置**：`speechbusiness/.../business/state/`、`speechbusiness/.../business/handle/`、`speechbusiness/.../business/factory/`

---

## 线程与并发进阶

| 教材位置 | 主题 | 项目关联 |
|----------|------|----------|
| `patch-system-dev/week-a4/day-74/study.md` | HandlerThread 与 Looper 深入 | `SDKLoader` 后台初始化 |
| `patch-system-dev/week-a4/day-75/study.md` | 线程池与 Executors | 项目中的线程管理 |
| `patch-system-dev/week-a4/day-76/study.md` | 跨线程通信：Handler vs 回调接口 | `HmiMsgHandler` 消息分发 |
| `patch-system-dev/week-a4/day-77/study.md` | 原子类与 volatile | `BusinessProcessor` 的 `volatile` 单例 |
| `patch-system-dev/week-a4/day-78/` | **项目：后台初始化 + 主线程回调** | 模拟 SDK 初始化流程 |

**项目代码位置**：`speechbusiness/.../sdk/SDKLoader.java`、`speechbusiness/.../sdkbridge/control/HmiMsgHandler.java`

---

## 项目架构精读（Week B1）

| 教材位置 | 主题 | 参考文档 |
|----------|------|----------|
| `patch-system-dev/week-b1/day-79/study.md` | 项目整体架构与模块地图 | `analysis-docs/01-project-overview.md`、`02-module-map.md` |
| `patch-system-dev/week-b1/day-80/study.md` | Gradle 构建系统与 Flavor 机制 | `analysis-docs/50-gradle-build-overview.md`、`30-flavor-and-variant-mechanism.md` |
| `patch-system-dev/week-b1/day-81/study.md` | App 启动链路（上） | `analysis-docs/20-callchains/20-app-startup-chain.md` |
| `patch-system-dev/week-b1/day-82/study.md` | App 启动链路（下） | `analysis-docs/20-callchains/20-app-startup-chain.md` |
| `patch-system-dev/week-b1/day-83/study.md` | HMI-SDK 通信机制 | `analysis-docs/22-android-basics-hmi-sdk-communication.md`、`26-hmisdkbridge-and-hmimsghandler.md` |
| `patch-system-dev/week-b1/day-84/` | **项目：构建 E0YFL Debug APK** | `./gradlew assembleChery_mega_e0yfl_8295Debug` |

---

## 语音交互链路精读（Week B2）

| 教材位置 | 主题 | 参考文档 |
|----------|------|----------|
| `patch-system-dev/week-b2/day-85/study.md` | 语音交互主流程（上） | `analysis-docs/20-callchains/21-voice-main-flow.md` |
| `patch-system-dev/week-b2/day-86/study.md` | 语音交互主流程（下） | `analysis-docs/20-callchains/21-voice-main-flow.md`、`24-handleblackboard-and-data-flow.md` |
| `patch-system-dev/week-b2/day-87/study.md` | ISpeechState 七态对比 | `analysis-docs/20-callchains/27-ispeechstate-impl-comparison.md` |
| `patch-system-dev/week-b2/day-88/study.md` | Filter 工厂 + 模板方法 | `analysis-docs/20-callchains/22-state-and-handle-chain.md` |
| `patch-system-dev/week-b2/day-89/study.md` | AIDL 三层模式对照源码 | `analysis-docs/40-sdk/41-aidl-base-impl-pattern.md` |
| `patch-system-dev/week-b2/day-90/` | **项目：追踪完整语音交互日志** | 标注调用链 |

---

## 渠道适配与配置驱动（Week B3）

| 教材位置 | 主题 | 参考文档 |
|----------|------|----------|
| `patch-system-dev/week-b3/day-91/study.md` | 渠道差异注入机制 | `analysis-docs/30-adapters/33-chery-mega-e0yfl-8295-case-study.md` |
| `patch-system-dev/week-b3/day-92/study.md` | 配置驱动架构 | `analysis-docs/23-configuration-driven-architecture.md` |
| `patch-system-dev/week-b3/day-93/study.md` | 新增业务的完整流程 | 综合应用 |
| `patch-system-dev/week-b3/day-94/study.md` | 二次交互与多轮对话 | `analysis-docs/20-callchains/22-state-and-handle-chain.md` |
| `patch-system-dev/week-b3/day-95/` | **项目：在项目中新增 Mock 业务** | `demo.properties` + `DemoFilter` + `DemoHandler` |

---

## 原教程关联索引（day-01 ~ day-56）

| 主题 | 原教程位置 | 项目关联 |
|------|------------|----------|
| Java OOP / 集合 / 泛型 | day-01~14 | 项目大量使用 |
| Android 四大组件 | day-15~21 | `SpeechHMI`（Activity/Service）、`AutoFlyApp`（Application）|
| Handler / Looper | day-20 | `SDKLoader`、`HmiMsgHandler` |
| 线程 / Runnable | day-10 | `SDKLoader.startInit()` |
| 线程池 | day-10（补充）| 项目中的线程管理 |
| Stream API | day-11（补充）| Java 8 Lambda 广泛应用 |
| Room / SQLite | day-31~33 | 项目中使用 `SettingsStoreManager` 等持久化 |
| OkHttp / Retrofit | day-36~42 | 项目中网络请求（如天气、新闻）|
| Jetpack（ViewModel/LiveData/Navigation）| day-43~49 | `SpeechHMI` 界面层 |

---

## 快速检索

按关键词查找教材：

| 关键词 | 去这里找 |
|--------|----------|
| AIDL、Binder、跨进程 | week-a1/day-57~61 |
| Gradle、Flavor、多渠道 | week-a2/day-62~67 |
| 状态机、模板方法、工厂 | week-a3/day-68~73 |
| HandlerThread、线程池 | week-a4/day-74~78 |
| 项目架构、模块地图 | week-b1/day-79~80 |
| App 启动、初始化 | week-b1/day-81~82 |
| HMI-SDK 通信 | week-b1/day-83 |
| 语音交互、唤醒、识别 | week-b2/day-85~86 |
| ISpeechState、状态切换 | week-b2/day-87 |
| Filter、Handler、配置驱动 | week-b2/day-88、week-b3/day-92 |
| 渠道适配、E0YFL | week-b3/day-91 |
| 新增业务、Mock | week-b3/day-93~95 |
