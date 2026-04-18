# 核心流程时序图

> 用文本时序图展示关键调用链

---

## 时序图 1：App 启动流程

```
SystemServer    AutoFlyApp    SpeechSdk    SDKLoader    HmiSdkBridge
    |              |             |             |             |
    |──onCreate()─►|             |             |             |
    |              |──setApp()──►|             |             |
    |              |             |──initSdk()─►|             |
    |              |             |             |──load()────►|
    |              |             |             |  (HandlerThread)
    |              |             |             |──initDelayedTask()
    |              |             |             |  [33步初始化]
    |              |             |◄────────────|  (回调)
    |              |             |──init()──────────────────►|
    |              |◄────────────|             |             |
    |◄─────────────|             |             |             |
```

**关键说明**：
1. `SDKLoader.load()` 在 `HandlerThread("app_init")` 中异步执行
2. `initDelayedTask()` 包含 33 步初始化，顺序重要
3. 初始化完成后回调主线程，最后初始化 `HmiSdkBridge`

---

## 时序图 2：语音交互完整流程

```
MVW引擎    MvwBusinessManager    BusinessProcessor    InteractManager    SR引擎    TTS引擎
   |              |                      |                   |             |          |
   |──onWakeup()─►|                      |                   |             |          |
   |              |──setWakeup(true)────►|                   |             |          |
   |              |                      |──prepareInteract()─►|           |          |
   |              |                      |                   |             |          |
   |              |                      |──startInteract()──►|            |          |
   |              |                      |◄──────────────────|             |          |
   |              |                      |──[状态机: Idle→RecordingInit]    |          |
   |              |                      |──[状态机: RecordingInit→Recording]|        |
   |              |◄────────────────────|                   |             |          |
   |              |                      |                   |──startSr()─►|          |
   |              |                      |◄────────────────────────────────| (onResult)|
   |              |                      |──handleResult()               |          |
   |              |                      |──[ResultHandler.handle()]      |          |
   |              |                      |──[Filter.filter()]             |          |
   |              |                      |──[状态机: Processing→Continue/Idle]|       |
   |              |                      |──speak()──────────────────────────────►|    |
   |              |◄────────────────────|◄──────────────────────────────────────────|   |
```

**关键说明**：
1. 唤醒触发后先经过拦截检查（来电中、小奇畅聊等）
2. `InteractManager` 负责交互状态管理
3. 识别结果经过 `ResultHandler` → `Filter` 双层处理
4. 最终状态回到 `SpeechIdleState` 或进入 `SpeechContinueState`

---

## 时序图 3：配置驱动加载流程

```
App启动    LauncherManager    assets/subsystem/    RecognizeFilterFactory    ResultHandlerFactory
   |              |                    |                      |                      |
   |──load()────►|                    |                      |                      |
   |              |──read *.properties─►|                      |                      |
   |              |◄───────────────────|                      |                      |
   |              |──parse()           |                      |                      |
   |              |──cache config      |                      |                      |
   |◄─────────────|                    |                      |                      |
   |              |                    |                      |                      |
   |              |                    |◄────createFilter()───| (反射实例化)          |
   |              |                    |◄────createHandler()─────────────────────────| (反射实例化)
```

**关键说明**：
1. `LauncherManager` 在 App 启动时一次性加载所有 `.properties`
2. 配置按 focus 缓存到内存 Map
3. 实际使用时通过反射工厂动态创建 Filter/Handler 实例
