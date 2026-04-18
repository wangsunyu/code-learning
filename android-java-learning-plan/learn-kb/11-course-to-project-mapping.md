# 教材到项目代码映射

> 每章教材学了什么 → 在 aiuiassistant2.0 中哪里能看到 → 怎么对照着学

---

## Week A1：AIDL / Binder → SDK 层的 *_aidl 模块

| 教材 | 教材示例 | 项目对照 |
|------|----------|----------|
| day-57：进程模型 | Android 多进程概念 | 本项目是系统级应用，`sharedUserId=android.uid.system` |
| day-58：AIDL 语法 | `IRemoteService.aidl` 定义 | `aiuiassistant2.0-speechsdk/lib_tts_aidl/src/.../ITtsService.aidl` |
| day-59：Service 绑定 | `bindService()` + `ServiceConnection` | SDK 初始化时绑定各 AIDL Service |
| day-60：数据类型与定向标签 | `in`, `out`, `inout` | AIDL 接口中大量使用了 `in` 参数传递配置对象 |
| day-61：**跨进程计数器项目** | Client/Service 双 APK | 对照 `lib_tts` 的调用：HMI（Client）→ `ITtsService`（Service 进程） |

**对照学习方法**：
1. 读完 day-58/59 后，打开 `lib_tts_aidl` 模块，看 `.aidl` 文件如何定义接口
2. 读 day-60 后，对比项目中 AIDL 方法的参数定向标签（`in Parcelable`）
3. 读 day-61 后，在项目中搜索 `bindService()` 调用，看实际绑定流程

---

## Week A2：Gradle / Flavor → build-logic + sysAdapter

| 教材 | 教材示例 | 项目对照 |
|------|----------|----------|
| day-62：多模块结构 | `include ':app', ':lib'` | `settings.gradle.kts` 包含 100+ 模块 |
| day-63：ProductFlavor | `productFlavors { demo { ... } }` | `build-logic/.../Variants.kt` 中 18 个 Flavor 定义 |
| day-64：SourceSet | `demo { sourceSets { ... } }` | 各 `sysAdapter` 模块的 `src/{flavor}/` 目录 |
| day-65：Convention 插件 | `class MyPlugin : Plugin<Project>` | `build-logic/convention/src/.../AutoflyAndroidApplicationPlugin.kt` |
| day-66：任务生命周期 | `preBuild`、`assemble` 钩子 | `build-logic` 中自定义的 `preBuild` 资源下载任务 |
| day-67：**多模块 Flavor Demo** | 3 模块 2 Flavor | 对照本项目：SpeechHMI + speechbusiness + sysAdapter |

**对照学习方法**：
1. 读完 day-62 后，对比本项目的 `settings.gradle.kts` 和普通项目的差异（模块数量级）
2. 读 day-63 后，打开 `Variants.kt`，看 18 个 Flavor 如何定义 `platformType`
3. 读 day-65 后，打开 `build-logic/convention/`，看自定义插件如何实现自动关联 sysAdapter
4. 读 day-67 后，尝试只编译一个渠道：`./gradlew assembleChery_mega_e0yfl_8295Debug`

---

## Week A3：设计模式 → speechbusiness 核心架构

| 教材 | 教材示例 | 项目对照 |
|------|----------|----------|
| day-68：状态机 | 红绿灯状态切换 | `ISpeechState` 7 个实现类，`BusinessProcessor` 管理切换 |
| day-69：模板方法 | `AbstractClass.templateMethod()` | `ResultHandler.handle()` 固定执行 `preHandle → filter → postHandle` |
| day-70：工厂+反射 | `Class.forName(className).newInstance()` | `ResultHandlerFactory.createHandler()`、`RecognizeFilterFactory.createFilter()` |
| day-71：门面模式 | `Facade.subSystemMethod()` | `InnerCoreFunctionFacade.I.ttsSpeak()`、`HmiSdkBridge.getInstance().sendMessage()` |
| day-72：策略模式 | `Context.setStrategy(new StrategyA())` | `BusinessProcessor` 持有 `ISpeechState`，运行时切换具体状态 |
| day-73：**语音助手状态机项目** | 命令行 5 模式综合运用 | 对照 `speechbusiness`：ISpeechState + ResultHandler + Filter 的组合 |

**对照学习方法**：
1. 读完 day-68 后，打开 `ISpeechState.java` 数一下有几个方法，再看 6 个实现类各自实现了什么
2. 读 day-69 后，打开 `ResultHandler.java`，找到 `handle()` 方法，验证模板方法结构
3. 读 day-70 后，打开 `ResultHandlerFactory.java`，找到 `Class.forName()` 调用
4. 读 day-71 后，打开 `HmiSdkBridge.java`，数一下它封装了多少个 SDK 调用
5. 读 day-73 后，尝试画一张图：ISpeechState（状态机）+ ResultHandler（模板方法）+ Factory（反射）如何协作

---

## Week A4：线程并发 → SDKLoader + HmiMsgHandler

| 教材 | 教材示例 | 项目对照 |
|------|----------|----------|
| day-74：HandlerThread | `HandlerThread("worker")` + `Handler(looper)` | `SDKLoader` 中使用 `HandlerThread` 执行 33 步后台初始化 |
| day-75：线程池 | `Executors.newFixedThreadPool(4)` | 项目中部分异步任务使用线程池 |
| day-76：跨线程通信 | `Handler.post()` vs 回调接口 | `HmiMsgHandler` 用 Handler 消息机制分发 HMI→SDK 的消息 |
| day-77：原子类与 volatile | `AtomicInteger`、`volatile` | `BusinessProcessor` 的 `volatile static` 单例实例 |
| day-78：**后台初始化项目** | 模拟 SDK 初始化流程 | 对照 `SDKLoader.java` 的 `initDelayedTask()` 方法 |

**对照学习方法**：
1. 读完 day-74 后，打开 `SDKLoader.java`，找到 `HandlerThread` 的创建和使用位置
2. 读 day-76 后，打开 `HmiMsgHandler.java`，看 `handleMessage()` 如何处理不同 `msg.what`
3. 读 day-77 后，验证 `BusinessProcessor` 的 DCL 单例实现：`volatile` + `synchronized`
4. 读 day-78 后，在 `SDKLoader.java` 中数一下 `initDelayedTask()` 里初始化了多少个 Manager

---

## Week B1：项目架构精读 → 直接读源码

| 教材 | 学习内容 | 源码目标 |
|------|----------|----------|
| day-79 | 项目架构与模块地图 | `analysis-docs/01-project-overview.md` → 然后看 `settings.gradle.kts` |
| day-80 | Gradle 构建与 Flavor | `build-logic/.../Variants.kt` + `build-logic/.../ApplicationSetting.kt` |
| day-81 | App 启动链路（上） | `AutoFlyApp.java` → `SpeechSdk.java`（`setAppContext` + `initSdk`） |
| day-82 | App 启动链路（下） | `SDKLoader.java` → `initDelayedTask()`（33 步初始化） |
| day-83 | HMI-SDK 通信 | `HmiSdkBridge.java` + `HmiMsgHandler.java` |
| day-84 | **构建 E0YFL Debug APK** | 执行 `./gradlew assembleChery_mega_e0yfl_8295Debug` |

---

## Week B2：语音交互链路精读

| 教材 | 学习内容 | 源码目标 |
|------|----------|----------|
| day-85 | 语音交互主流程（上） | `MvwBusinessManager.java` → `BusinessProcessor` → `InteractManager` |
| day-86 | 语音交互主流程（下） | `SrBusinessManager.java` → `ResultHandler.handle()` → `TtsBusinessManager.java` |
| day-87 | ISpeechState 七态对比 | `ISpeechState.java` + 6 个实现类，对比 `onResult()` 和 `handleResult()` 实现 |
| day-88 | Filter 工厂 + 模板方法 | `RecognizeFilterFactory.java` + `ResultHandler.java` + 某个具体 Handler（如 `WeatherResultHandler`） |
| day-89 | AIDL 三层模式 | `lib_tts_aidl/` + `lib_tts_base/` + `lib_tts/` 目录结构对比 |
| day-90 | **追踪完整语音交互日志** | 在代码中标注：`MvwBusinessManager.onWakeup()` → ... → `TtsBusinessManager.speak()` 的调用链 |

---

## Week B3：渠道适配与配置驱动

| 教材 | 学习内容 | 源码目标 |
|------|----------|----------|
| day-91 | 渠道差异注入 | `sysAdapter:chery_mega_e0yfl_8295/` vs `sysAdapter:chery_desaysv_t28_8255/` 对比 |
| day-92 | 配置驱动架构 | `SpeechHMI/src/main/assets/subsystem/weather.properties` + `LauncherManager.java` |
| day-93 | 新增业务完整流程 | 看一个已有的业务（如 weather）如何配置，然后模仿新增一个 |
| day-94 | 二次交互与多轮对话 | `HandleBlackboard.setManualHandlerAction()` + 相关二次交互代码 |
| day-95 | **新增 Mock 业务** | 创建 `demo.properties` + `DemoFilter.java` + `DemoHandler.java` |

---

## 学习技巧

1. **先看教材建立概念框架，再对照源码验证**。不要直接读源码，容易迷失在细节中。
2. **每个设计模式学完，在项目中找一个具体类验证**。如学完状态机，就打开 `SpeechIdleState.java` 看它是怎么实现 `ISpeechState` 的。
3. **用"如果我要新增 XX 业务"来检验理解**。真正理解了配置驱动架构，就能说出需要改哪几个文件。
4. **遇到不懂的代码，先查 `01-module-index.md` 定位模块，再查 `02-callchain-index.md` 定位调用链**。
