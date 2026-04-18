# day-89 作业答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| 源码定位准确性 | 25% | 5 个文件路径正确，问题回答准确 |
| 模块依赖图 | 30% | 4 个模块齐全，依赖方向正确，文字说明准确 |
| Client 依赖分析 | 25% | 3 个问题回答有深度，build.gradle 摘录正确 |
| 代码规范 | 10% | 命名规范，有适当注释 |
| TTS vs Speech 对比（选做） | 10% | 对比表格完整，分析合理 |
| **总分** | **100 分** | 80 分及格，95 分优秀 |

---

## 参考答案：练习 1（源码定位）

### 典型路径参考

| # | 文件 | 典型路径 |
|---|------|---------|
| 1 | AIDL 接口 | `lib_tts_aidl/src/main/aidl/com/iflytek/tts/ITtsService.aidl` |
| 2 | Stub 基础实现 | `lib_tts_base/src/main/java/com/iflytek/tts/base/TtsServiceStub.java` |
| 3 | 业务实现 | `lib_tts/src/main/java/com/iflytek/tts/TtsServiceImpl.java` |
| 4 | build.gradle | `lib_tts_aidl/build.gradle`, `lib_tts_base/build.gradle`, `lib_tts/build.gradle` |
| 5 | 生成代码 | `lib_tts_aidl/build/generated/aidl_source_output_dir/.../ITtsService.java` |

### 问题回答

1. **AIDL 文件中定义了几个方法？**
   - 视具体接口而定。`ITtsService` 通常定义 5~8 个方法，如 `startSpeaking`, `stopSpeaking`, `isSpeaking`, `registerCallback`, `unregisterCallback`。

2. **Stub 基础实现类中实现了哪些通用逻辑？**
   - 回调管理（`RemoteCallbackList` 的注册/注销/遍历）、线程切换（`Handler` 切主线程）、日志打印、异常捕获。

3. **业务实现类中调用了哪些外部 SDK？**
   - 通常调用科大讯飞 TTS SDK（如 `SpeechUtility`, `SpeechSynthesizer`）或自研 TTS 引擎。

---

## 参考答案：练习 2（模块依赖图）

### 文字版依赖图

```
┌─────────────────────────────────────────────┐
│  Client 模块（speechbusiness）               │
│  ├── VoiceInteractionManager.java            │
│  └── SpeechStateMachine.java                 │
└──────────────────┬──────────────────────────┘
                   │ implementation
                   ▼
┌─────────────────────────────────────────────┐
│  lib_tts_aidl                                │
│  ├── ITtsService.aidl                        │
│  └── ITtsCallback.aidl                       │
└──────────────────┬──────────────────────────┘
                   │ implementation
                   ▼
┌─────────────────────────────────────────────┐
│  lib_tts_base                                │
│  ├── TtsServiceStub.java                     │
│  └── TtsCallbackManager.java                 │
└──────────────────┬──────────────────────────┘
                   │ implementation
                   ▼
┌─────────────────────────────────────────────┐
│  lib_tts                                     │
│  ├── TtsServiceImpl.java                     │
│  ├── TtsService.java (Android Service)       │
│  └── TtsEngine.java                          │
└─────────────────────────────────────────────┘
```

### 修改 AIDL 接口后的重新编译范围

如果修改 `lib_tts_aidl` 中的 AIDL 接口：
1. `lib_tts_aidl` 本身需要重新编译（生成新的 Java 代码）。
2. `lib_tts_base` 需要重新编译（依赖生成的 `ITtsService.java`）。
3. `lib_tts` 需要重新编译（依赖 `lib_tts_base`）。
4. `Client` 需要重新编译（依赖 `lib_tts_aidl`）。

**结论**：修改接口会影响所有依赖层，但不会影响不依赖该接口的模块。这是分层设计的好处：影响范围可控。

---

## 参考答案：练习 3（Client 只依赖 aidl 层的好处）

### 原因 1：编译隔离

Client 只依赖接口层，不依赖实现层。当 `lib_tts` 内部修改（如升级 TTS SDK、优化引擎参数）时，只要 AIDL 接口不变，Client 就不需要重新编译。这大大减少了大型项目的编译时间。

### 原因 2：实现细节隐藏

Client 不需要知道 TTS 引擎的具体实现（是在线引擎还是离线引擎、用哪家厂商的 SDK）。如果 Client 直接依赖 `lib_tts`，就会被迫了解这些细节，违反了"信息隐藏"原则。

### 原因 3：降低耦合

Client 和 `lib_tts` 之间通过 AIDL 接口解耦。如果未来需要替换 TTS 引擎（如从科大讯飞换成百度），只需要修改 `lib_tts` 的实现，Client 完全无感知。

### build.gradle 验证

在 `speechbusiness/build.gradle` 中搜索依赖声明：

```gradle
dependencies {
    implementation project(':lib_tts_aidl')
    // 注意：这里没有 implementation project(':lib_tts')！
}
```

如果发现了 `implementation project(':lib_tts')`，说明存在不当依赖，应该移除。

---

## 常见错误提醒

1. **模块依赖图中箭头方向画反了**
   - 依赖方向是"使用方指向被使用方"，如 `lib_tts_base` → `lib_tts_aidl` 表示 base 依赖 aidl。

2. **认为修改 `lib_tts` 不会影响 Client**
   - 如果 Client 直接依赖了 `lib_tts`，修改 `lib_tts` 会导致 Client 重新编译。正确的做法是 Client 只依赖 `lib_tts_aidl`。

3. **在 aidl 层引入了 Android 特有的类**
   - AIDL 接口应该尽量保持平台无关，避免引入 `Context`、`Handler` 等 Android 类。这些应该放在 base 或 impl 层。

4. **对比 TTS 和 Speech 时，只找了文件没有分析差异**
   - 需要深入分析为什么两者要独立分层（如生命周期不同、SDK 不同、回调机制不同）。
