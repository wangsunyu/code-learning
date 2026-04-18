# 累积 FAQ

> 从项目分析文档和答疑过程中提炼的常见问题，动态增长

---

## 架构类

### Q: 这个项目有多少个模块？ #[架构]

**A**: `settings.gradle.kts` 声明了约 100+ 个子模块，分为 7 层：主 App(1) / 业务库(5) / 平台适配(2) / 域业务(3) / 渠道适配(18) / 三方依赖(约 25) / 语音 SDK(46)。详见 `01-module-index.md`。

---

### Q: AIDL 三层模式是什么意思？ #[AIDL]

**A**: SDK 子模块普遍采用三层结构：`*_aidl`（接口定义/IPC 契约）→ `*_base`（基础实现/抽象桥接）→ 无后缀（具体业务实现）。例如 `lib_tts_aidl` → `lib_tts_base` → `lib_tts`。这样设计是为了跨进程通信（AIDL/Binder），同时保持代码分层清晰。详见 `03-concept-map.md` → "AIDL 三层模式"。

---

### Q: E0YFL 渠道和其他渠道有什么不同？ #[架构]

**A**: E0YFL（镁佳 8295）是唯一使用 `platformType=mega8295` 的渠道，其余 17 个渠道均走 `platform_common`。E0YFL 在 `sysPlatform:platform_mega8295` 中有特殊实现，且部分代码逻辑（如小奇畅聊场景拦截）专门判断 `SystemHelper.getFlavor() == ProductFlavor.chery_mega_e0yfl_8295`。

---

## 代码类

### Q: 新增一个业务（如"股票查询"）需要改哪些地方？ #[配置驱动]

**A**: 遵循配置驱动架构，通常只需：
1. **添加配置文件**：`SpeechHMI/src/main/assets/subsystem/stock.properties`，定义 focus、Handler 类名、Filter 类名
2. **实现 Handler**：`StockResultHandler extends ResultHandler`
3. **实现 Filter**：`StockRecognizeFilter extends RecognizeFilter`
4. **可选**：如果涉及渠道差异，在对应 `sysAdapter` 中实现接口

不需要修改 `BusinessProcessor` 或任何工厂类的 Java 代码。详见 `03-concept-map.md` → "配置驱动架构"。

---

### Q: HandleBlackboard 是什么？为什么用静态变量？ #[代码]

**A**: `HandleBlackboard` 是一个全局静态数据容器（黑板模式），存储声源方向、唤醒历史、二次交互状态等跨模块共享数据。使用静态变量是为了避免在状态机和 Handler 之间层层传递参数。生命周期与 Application 一致，App 退出即释放。注意：静态变量不适合持久化存储，只是运行时数据中转。详见 `03-concept-map.md` → "黑板模式"。

---

### Q: 状态机有哪些状态？是怎么切换的？ #[设计模式]

**A**: 源码中实际有 **7 个实现类**，由 `ISpeechState` 接口定义，`BusinessProcessor`（单例）管理切换：

| 状态 | 触发条件 |
|------|----------|
| `SpeechIdleState` | App 启动默认状态，交互结束后回到此状态 |
| `SpeechRecordingInitState` | `startInteraction()` 被调用 |
| `SpeechRecordingState` | 录音初始化完成，进入 VAD 检测 |
| `SpeechContinueState` | 播报完成后需要继续新一轮录音（多轮对话）|
| `SpeechBackgroundState` | App 进入后台（息屏）或后台执行指令 |
| `SpeechErrorState` | SR 识别失败、TTS 异常、引擎未初始化 |
| `SpeechCancelState` | 用户主动取消或打断当前交互 |

> **教材扩展**：day-87 为教学目的额外构造了 `SpeechRecognizingState`（识别中）、`SpeechDispatchingState`（语义分发中）、`SpeechProcessingState`（业务处理中）三个中间过渡状态，用于更细粒度讲解调用链。

切换方式：`BusinessProcessor` 持有当前状态引用，调用当前状态的方法（如 `startInteraction()`），方法返回新状态实例。详见 `02-callchain-index.md` → "链路 3"。

---

### Q: BusinessProcessor 为什么是单例？ #[代码]

**A**: `BusinessProcessor` 管理语音链路的全局状态机，整个 App 生命周期内只需要一个状态机实例。使用双重检查锁定（DCL）实现线程安全的懒加载。同样使用单例的还有 `SpeechSdk`、`HmiSdkBridge`、`InnerCoreFunctionFacade`。

---

## 构建类

### Q: Gradle 构建为什么这么慢？ #[构建]

**A**: 主要原因：
1. **资源下载**：preBuild 阶段从远程下载渠道资源包（SO 库），验证 MD5 后解压。可用 `-PskipResDownload` 跳过。
2. **渠道数量多**：18 个渠道，编译所有渠道耗时久。建议只编译目标渠道。
3. **模块数量多**：100+ 模块，Gradle 配置阶段较长。

加速方案：
```bash
# 只编译一个渠道
./gradlew assembleChery_mega_e0yfl_8295Debug

# 跳过资源下载
./gradlew assembleChery_mega_e0yfl_8295Debug -PskipResDownload
```

---

### Q: 怎么确定当前编译的是哪个渠道？ #[构建]

**A**: 渠道由 `build-logic/convention/.../Variants.kt` 中的 `ProductFlavor` 定义。编译时通过 Gradle Task 名称指定，如 `assembleChery_mega_e0yfl_8295Debug`。代码中可通过 `SystemHelper.getFlavor()` 或 `BuildConfig` 中自动生成的 `ProductFlavor` 枚举获取当前渠道。

---

### Q: Gradle Convention 插件是怎么工作的？ #[构建]

**A**: `build-logic/convention/` 下定义了多个自定义 Gradle 插件，核心机制：
1. `autofly.android.application.sysadapter` — 根据当前编译的 `ProductFlavor` 自动添加对应 `sysAdapter` 和 `sysPlatform` 的依赖
2. `autofly.android.flavors.generate` — 编译时用 KotlinPoet 在 `BuildConfig` 包下生成 `ProductFlavor` 枚举类
3. 版本号策略在 `ApplicationSetting.kt` 中定义，通过 `gradle.properties` 中的 `VERSION_*` 参数控制

这样设计的目的是：新增渠道只需在 `Variants.kt` 中定义，无需修改 `SpeechHMI/build.gradle.kts`。

---

## 学习类

### Q: 应该从哪开始读代码？ #[学习路径]

**A**: 推荐顺序（对应 patch-system-dev/week-b1）：
1. **Day 79**: 读 `01-project-overview.md` + `02-module-map.md` → 建立全局观
2. **Day 81-82**: 读 `AutoFlyApp.java` → `SpeechSdk.java` → `SDKLoader.java` → 理解启动链路
3. **Day 83**: 读 `HmiSdkBridge.java` + `HmiMsgHandler.java` → 理解通信机制
4. **Day 85-86**: 读 `MvwBusinessManager.java` → `BusinessProcessor.java` → 理解语音交互流程
5. **Day 87-88**: 读 `ISpeechState.java` + `ResultHandler.java` + `RecognizeFilterFactory.java` → 理解状态机和设计模式

详见 `learn-kb/03-concept-map.md` → "快速学习路径"。

---

### Q: 声纹识别（VPR）是怎么调用的？ #[代码]

**A**: 声纹涉及两个模块：
- `lib_mvw_vpr` — 唤醒时同时做声纹校验（"只唤醒主驾的声音"）
- `lib_vpr` — 独立的声纹注册/验证/删除接口

调用链路：`MvwBusinessManager.onWakeup()` → 如果开启声纹 → `VprBusinessManager` → `lib_vpr` AIDL 接口 → 底层声纹引擎。

---

### Q: OTA 升级怎么工作的？ #[代码]

**A**: `lib_ota` 模块负责语音 SDK 的在线升级：
1. 开机时检查本地版本与云端版本
2. 如果有更新，下载差分包到 `/data/data/.../ota/`
3. 校验 MD5 后，替换 SO 库和配置文件
4. 重启后生效

OTA 配置在 `SpeechHMI/src/main/assets/ota/` 目录下。

---

### Q: 多模态唤醒（视觉+语音）是怎么实现的？ #[代码]

**A**: 多模态唤醒由商汤 `senseauto_aiservice` 和语音 SDK 协作实现：
1. 商汤视觉模块检测到人嘴动 + 注视屏幕 → 发送预唤醒信号
2. 语音模块收到预唤醒信号后降低唤醒阈值
3. 用户说出唤醒词 → 触发 `IvwStatusListener.onWakeup()`
4. 视觉模块同时提供声源方向，用于多屏交互

涉及模块：`lib_speechfrontend`（语音前端）+ `senseauto_aiservice`（商汤多模 AI）+ `lib_mvw`（唤醒）。
