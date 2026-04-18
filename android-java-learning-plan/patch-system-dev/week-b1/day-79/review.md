# day-79 复习与自测

## 评分标准

| 项目 | 分值 | 说明 |
|------|------|------|
| 模块定位 | 25 分 | 能准确在 settings.gradle.kts 中找到目标模块 |
| AIDL 三层理解 | 25 分 | 能解释 aidl/base/impl 的分层职责 |
| 架构图绘制 | 25 分 | 7 层完整，E0YFL 和 AIDL 位置正确 |
| 源码阅读 | 25 分 | AutoFlyApp 关键代码定位准确 |
| **总分** | **100 分** | 80 分为合格线 |

## 参考答案

### 作业 1

- `sysAdapter` 共 **18 个**渠道模块。
- `aiuiassistant2.0-speechsdk` 共约 **46 个**子模块。
- 花瓣地图相关：`:repos:petal_voicesdk`、`:repos:peta`、`:repos:petal_basesdk`。
- 狮子座相关：`:repos:lion_api`、`:repos:lion_media`、`:repos:lion_account_chery_8255`、`:repos:lion_collect_ability_agent`、`:repos:lion_ai_news_sdk`、`:repos:lionPoint`。

> 项目源码位置：`aiuiassistant2.0/settings.gradle.kts`

### 作业 2

以 `lib_tts` 为例：

```
lib_tts_aidl/ITtsService.aidl  →  定义 IPC 接口
        ↓
lib_tts_base/TtsBaseService.java  →  提供默认空实现或抽象类
        ↓
lib_tts/TtsServiceImpl.java  →  具体业务实现
```

> 具体路径请在 `aiuiassistant2.0-speechsdk/` 各子模块下搜索确认。

### 作业 3

E0YFL 位于 `sysAdapter` 层（渠道适配层），对应模块 `:sysAdapter:chery_mega_e0yfl_8295`。
AIDL 三层模式位于 `aiuiassistant2.0-speechsdk` 层内，如 `lib_tts_aidl`、`lib_tts_base`、`lib_tts`。

### 作业 4

1. 继承自 `Application`。
2. `SpeechSdk.getInstance().setAppContext(this)` 和 `SpeechSdk.getInstance().initSdk()`。
3. `sharedUserId=android.uid.system`，在 `SpeechHMI/src/main/AndroidManifest.xml` 的根 `<manifest>` 标签中。

> 源码位置：`SpeechHMI/src/main/java/com/iflytek/cutefly/speechclient/hmi/AutoFlyApp.java`

## 常见错误

1. **把 `sysPlatform` 当成渠道层**：`sysPlatform` 只有 2 个（common / mega8295），是平台抽象；`sysAdapter` 才有 18 个，是渠道适配。
2. **忽略 `build-logic` 模块**：`build-logic` 也是项目模块的一部分，负责自定义 Convention 插件。
3. **AIDL 三层顺序搞反**：是 `aidl → base → impl`，不是 `impl → base → aidl`。
