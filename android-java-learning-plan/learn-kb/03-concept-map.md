# 概念关联图

> 设计模式 ↔ 代码位置 ↔ 教材章节的快速对照

---

## 设计模式索引

### 1. 状态机模式（State Pattern）

| 维度 | 内容 |
|------|------|
| **教材** | patch-system-dev/week-a3/day-68/study.md |
| **代码位置** | `speechbusiness/.../business/state/interfaces/ISpeechState.java` |
| **实现类（7 个）** | `SpeechIdleState`, `SpeechRecordingInitState`, `SpeechRecordingState`, `SpeechContinueState`, `SpeechBackgroundState`, `SpeechErrorState`, `SpeechCancelState` |
| **管理者** | `BusinessProcessor`（单例，双重检查锁定）|
| **关键方法** | `ISpeechState.startInteraction()`, `stopReco()`, `onResult()`, `handleResult()` |
| **应用场景** | 语音交互全生命周期状态管理：空闲→录音初始化→录音中→识别→语义分发→业务处理→继续交互/后台→空闲 |
| **教材扩展** | day-87 为教学额外构造 `SpeechRecognizingState`, `SpeechDispatchingState`, `SpeechProcessingState` 三个中间过渡状态 |

---

### 2. 模板方法模式（Template Method）

| 维度 | 内容 |
|------|------|
| **教材** | patch-system-dev/week-a3/day-69/study.md |
| **代码位置** | `speechbusiness/.../business/handle/ResultHandler.java` |
| **模板方法** | `ResultHandler.handle()`：固定执行 `preHandle() → filter.filter() → postHandle()` |
| **子类** | `NavigationResultHandler`, `MusicResultHandler`, `WeatherResultHandler` 等 |
| **应用场景** | 所有业务结果处理遵循相同流程：预处理 → 过滤 → 后处理 |

---

### 3. 工厂模式 + 反射（Factory + Reflection）

| 维度 | 内容 |
|------|------|
| **教材** | patch-system-dev/week-a3/day-70/study.md |
| **代码位置 1** | `speechbusiness/.../business/handle/ResultHandlerFactory.java` |
| **代码位置 2** | `speechbusiness/.../business/factory/RecognizeFilterFactory.java` |
| **实现方式** | 从 `assets/subsystem/*.properties` 读取类名，`Class.forName().newInstance()` 反射实例化 |
| **应用场景** | 新增业务无需改 Java 代码，只需添加配置文件 |

---

### 4. 门面模式（Facade Pattern）

| 维度 | 内容 |
|------|------|
| **教材** | patch-system-dev/week-a3/day-71/study.md |
| **代码位置 1** | `aiuiassistant2.0-speechsdk/.../InnerCoreFunctionFacade.java` |
| **代码位置 2** | `speechbusiness/.../sdkbridge/control/HmiSdkBridge.java` |
| **作用** | `InnerCoreFunctionFacade` 聚合所有 SDK 底层能力（MVW/SR/TTS/VPR）；`HmiSdkBridge` 为 HMI 提供统一的 SDK 通信入口 |
| **应用场景** | 简化复杂子系统的访问，对外暴露统一接口 |

---

### 5. 配置驱动架构

| 维度 | 内容 |
|------|------|
| **教材** | patch-system-dev/week-b3/day-92/study.md |
| **代码位置** | `SpeechHMI/src/main/assets/subsystem/*.properties` + `LauncherManager.java` |
| **核心思想** | 将业务映射关系（focus → Handler/Filter 类名）从代码抽离到配置文件 |
| **配置示例** | `weather.properties` 中定义 `FUNCTION_HANDLER=WeatherResultHandler` |
| **应用场景** | 新增业务只需添加 `.properties` 文件和对应的 Handler/Filter 类 |

---

### 6. 黑板模式（Blackboard Pattern）

| 维度 | 内容 |
|------|------|
| **代码位置** | `speechbusiness/.../core/HandleBlackboard.java` |
| **实现方式** | 全局静态变量容器，存储声源方向、唤醒历史、二次交互状态等 |
| **应用场景** | 跨状态/跨 Handler 的数据共享，避免层层传递参数 |
| **注意** | 静态变量生命周期与 Application 一致，App 退出即释放 |

---

### 7. AIDL 三层模式

| 维度 | 内容 |
|------|------|
| **教材** | patch-system-dev/week-a1/day-59~61/study.md |
| **代码位置** | `aiuiassistant2.0-speechsdk/` 下所有 `*_aidl`, `*_base`, 无后缀模块 |
| **三层结构** | `*_aidl`（接口定义）→ `*_base`（基础实现）→ 无后缀（业务实现）|
| **典型示例** | `lib_tts_aidl` → `lib_tts_base` → `lib_tts` |
| **应用场景** | SDK 子模块通过 AIDL/Binder 实现跨进程通信 |

---

### 8. 策略模式（Strategy Pattern）

| 维度 | 内容 |
|------|------|
| **教材** | patch-system-dev/week-a3/day-72/study.md |
| **代码位置** | `speechbusiness/.../business/state/interfaces/ISpeechState.java` 的不同实现 |
| **实现方式** | `BusinessProcessor` 持有 `ISpeechState` 引用，运行时切换具体策略（状态）|
| **应用场景** | 同一接口（ISpeechState）的不同实现处理不同场景（空闲/录音/错误）|

---

### 9. 观察者模式（Observer Pattern）

| 维度 | 内容 |
|------|------|
| **代码位置 1** | `speechbusiness/.../sdk/mvwmanager/MvwBusinessManager.java` — `IvwStatusListener.onWakeup()` |
| **代码位置 2** | `speechbusiness/.../sdk/business/BusinessProcessor.java` — 权限变更监听 `registerPrivacyChangedListener()` |
| **实现方式** | 唤醒引擎通过回调接口通知上层；系统权限变更通过广播/回调通知业务层 |
| **应用场景** | 底层事件（唤醒、权限变更）异步通知上层处理 |

---

### 10. 代理模式（Proxy Pattern）

| 维度 | 内容 |
|------|------|
| **代码位置** | `aiuiassistant2.0-speechsdk/` 下所有 `*_aidl` 模块生成的 `Stub.asInterface()` |
| **实现方式** | AIDL 编译生成的 `IXXXService.Stub.Proxy` 类，客户端通过代理对象调用远端服务 |
| **典型示例** | `ITtsService.Stub.asInterface(IBinder)` 返回代理对象，调用实际转发到 TTS Service 进程 |
| **应用场景** | 跨进程通信时，客户端像调用本地方法一样调用远端服务 |

---

### 11. 单例模式（Singleton）

| 类 | 实现方式 | 用途 |
|----|----------|------|
| `SpeechSdk` | 单例 | SDK 总入口 |
| `BusinessProcessor` | 双重检查锁定 | 状态机管理 |
| `HmiSdkBridge` | 单例 | HMI 通信桥接 |
| `HandleBlackboard` | 静态类 | 全局数据黑板 |
| `InnerCoreFunctionFacade` | 单例（`.I`）| SDK 能力聚合 |

---

## 核心概念对照表

| 概念 | 通俗解释 | 代码中的体现 |
|------|----------|--------------|
| **Flavor（渠道）** | 同一套代码适配不同车型 | `sysAdapter/*` 18 个模块，Variants.kt 定义 |
| **PlatformType** | 芯片/方案平台抽象 | `platform_common` vs `platform_mega8295` |
| **Focus（语义焦点）** | 用户意图的领域标识 | `weather`, `music`, `navi` 等，对应 `.properties` 文件名 |
| **二次交互** | 多轮对话中的后续输入 | `HandleBlackboard.setManualHandlerAction()` |
| **免唤醒** | 无需唤醒词直接说话 | `SettingsStoreManager` 控制，`SpeechStatus.setNoWakeTime()` |
| **OneShot** | 唤醒词 + 指令连说 | MVW 检测到唤醒词后立即启动 SR |
| **VSDK** | 可见即可说 | 屏幕上的按钮/文字可直接语音点击，对应 `vsdk` 模块 |
| **VPR** | 声纹识别 | 通过声纹区分不同用户，对应 `lib_vpr` / `lib_mvw_vpr` |
| **多模态唤醒** | 视觉 + 语音联合唤醒 | 商汤 `senseauto_aiservice` + `lib_speechfrontend` 协作 |
| **OTA** | 空中升级 | `lib_ota` 模块负责语音 SDK 在线升级 |

---

## 快速学习路径

```
Step 1: 状态机模式（day-68）→ 读 ISpeechState.java + BusinessProcessor.java
Step 2: 模板方法（day-69）→ 读 ResultHandler.java
Step 3: 工厂+反射（day-70）→ 读 ResultHandlerFactory.java + RecognizeFilterFactory.java
Step 4: 门面模式（day-71）→ 读 HmiSdkBridge.java + InnerCoreFunctionFacade.java
Step 5: AIDL（day-59~61）→ 读 lib_tts_aidl 等 AIDL 文件
Step 6: 配置驱动（day-92）→ 读 assets/subsystem/*.properties + LauncherManager.java
```

### 5. 配置驱动架构（补充运行时细节）

| 维度 | 内容 |
|------|------|
| **Filter执行顺序** | 按 `properties` 文件中定义的顺序依次执行，前一个 Filter 返回 false 则跳过后续 |
| **多Handler支持** | 一个 focus 可配置多个 Handler，按优先级顺序执行 |
| **配置优先级** | `assets/subsystem/*.properties` > 默认配置，同名 focus 后加载的覆盖先加载的 |
| **异常处理** | Handler 抛出异常 → 由 `ResultHandler.handle()` 的 try-catch 捕获 → 进入 `SpeechErrorState` |
| **运行时生效** | 配置在 App 启动时一次性加载，运行时修改需重启 App |
| **热替换** | 不支持（设计为静态配置）|
