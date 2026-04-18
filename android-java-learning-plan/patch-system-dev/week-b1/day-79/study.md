# day-79：项目整体架构与模块地图

## 学习目标

1. 能够画出 aiuiassistant2.0 项目的 7 层架构图，并说明每层职责。
2. 能够在 `settings.gradle.kts` 中定位任意模块，说明其所属层级和职责。
3. 能够解释 AIDL 三层模式（`*_aidl` / `*_base` / 业务实现）在本项目中的应用。

## 前置知识

- Stage A 中学习的 Gradle 基础（`settings.gradle`、`build.gradle` 模块声明）。
- AIDL 基础（day-57 ~ day-60）：接口定义、Binder 跨进程通信。
- Android 应用组件（Application、Activity、Service）生命周期。

## 项目文档导读

| 文档路径 | 核心内容 |
|---------|---------|
| `analysis-docs/01-project-overview.md` | 项目定位、架构分层、关键术语、构建命令 |
| `analysis-docs/02-module-map.md` | 100+ 模块完整地图、依赖关系简图 |

建议阅读顺序：先浏览 `01-project-overview.md` 的“架构分层图”和“模块职责速查”，再对照 `02-module-map.md` 的模块列表在源码中验证。

## 核心概念讲解

### 1. 项目定位

aiuiassistant2.0 是科大讯飞为奇瑞汽车定制的 **Android 车载语音助手**，以系统级应用身份运行（`sharedUserId=android.uid.system`）。

核心能力：
- 语音唤醒（MVW）
- 语音识别（SR）
- 语义理解
- 语音合成（TTS）
- 多领域业务处理（导航、音乐、电话、天气、闲聊等）

应用标识：`com.iflytek.cutefly.speechclient.hmi`

### 2. 架构 7 层模型

```
SpeechHMI (主 App)
├── speechbusiness (语音业务逻辑库)
├── sysAdapter/{渠道} (18 个渠道适配)
├── sysPlatform/platform_{type} (平台抽象: common / mega8295)
├── sysDomain/{平台业务} (3 个域业务)
├── aiuiassistant2.0-speechsdk/ (46 个子模块)
│   ├── speechsdk (聚合)
│   ├── lib_mvw* / lib_tts* / lib_sr / lib_pvc* / lib_cata*
│   └── *_aidl / *_base (AIDL 三层模式)
├── repos/ (25 个三方 AAR/JAR)
├── lib_* (工具库)
└── build-logic/ (自定义 Gradle 插件)
```

| 层级 | 模块示例 | 核心职责 |
|------|---------|---------|
| App | `:SpeechHMI` | 主界面、应用入口、构建总装配 |
| 业务 | `:speechbusiness` | 语音状态机、唤醒管理、结果处理、业务分发 |
| 适配 | `:sysAdapter:chery_mega_e0yfl_8295` | 渠道级系统能力（导航、电话、蓝牙等）实现 |
| 平台 | `:sysPlatform:platform_common` | 芯片/方案共性平台能力 |
| 域 | `:sysDomain:chery_8255` | 车企域专属业务逻辑与初始化 |
| SDK | `:aiuiassistant2.0-speechsdk:speechsdk` | 语音底层能力（唤醒、识别、合成、语义分发等） |
| 仓库 | `:repos:lion_api` | 第三方 SDK 本地封装（AAR/JAR） |
| 构建 | `:build-logic:convention` | 自定义 Gradle Convention 插件 |

### 3. AIDL 三层模式

在 `aiuiassistant2.0-speechsdk` 目录中，大量模块采用统一的三层命名：

| 后缀 | 职责 | 示例 |
|------|------|------|
| `*_aidl` | 接口/IPC 契约层（Android AIDL 跨进程） | `lib_tts_aidl` |
| `*_base` | 基础实现/抽象桥接层 | `lib_tts_base` |
| 无后缀 | 具体业务实现层 | `lib_tts` |

这种分层的好处：
- **接口与实现分离**：`aidl` 模块只定义契约，可被多方依赖而不耦合实现。
- **平台差异隔离**：`base` 层提供默认实现，具体业务层可按需覆盖。
- **跨进程透明**：App 进程通过 AIDL 调用系统服务进程的语音引擎，调用方无感知。

### 4. 渠道与平台机制（预热）

项目需要同时支持 **18 个车型/供应商组合**，差异体现在：
- 签名配置
- SO 库（不同芯片指令集）
- 供应商 SDK（导航、电话、蓝牙等）
- 相机权限等系统能力

`chery_mega_e0yfl_8295`（E0YFL-8295）是唯一一个 `platformType=mega8295` 的渠道，其余均走 `platform_common`。

## 项目源码对照

请打开项目源码，定位以下关键文件：

1. **模块声明**：`aiuiassistant2.0/settings.gradle.kts`
   - 观察 `include(":SpeechHMI")`、`include(":speechbusiness")` 等声明。
   - 统计 `sysAdapter` 有多少个渠道模块。

2. **主 App 构建配置**：`aiuiassistant2.0/SpeechHMI/build.gradle.kts`
   - 查看 `dependencies {}` 中依赖了哪些 SDK 子模块。

3. **AIDL 接口示例**：`aiuiassistant2.0-speechsdk/lib_tts_aidl/src/main/aidl/.../*.aidl`
   - 观察 AIDL 接口定义与 `lib_tts` 中实现类的关系。

4. **Application 入口**：`SpeechHMI/src/main/java/.../AutoFlyApp.java`
   - 确认 `android:name` 在 `AndroidManifest.xml` 中的注册。

## 代码示例

### 模块依赖关系（简化示意）

```kotlin
// settings.gradle.kts（节选）
rootProject.name = "library_speechsdk"

include(":SpeechHMI")
include(":speechbusiness")
include(":sysAdapter:chery_mega_e0yfl_8295")
include(":sysPlatform:platform_common")
include(":sysPlatform:platform_mega8295")
include(":aiuiassistant2.0-speechsdk:speechsdk")
include(":aiuiassistant2.0-speechsdk:lib_mvw")
include(":aiuiassistant2.0-speechsdk:lib_tts")
include(":aiuiassistant2.0-speechsdk:lib_tts_aidl")
include(":aiuiassistant2.0-speechsdk:lib_tts_base")
// ... 共 100+ 个模块
```

### AIDL 三层调用示意

```java
// App 进程（SpeechHMI）
ITtsService ttsService = ITtsService.Stub.asInterface(binder);
ttsService.startSpeak("你好，小奇");

// 系统服务进程（SpeechService）
public class TtsServiceImpl extends ITtsService.Stub {
    @Override
    public void startSpeak(String text) {
        // 调用底层 TTS 引擎
    }
}
```

## 常见错误

1. **混淆模块层级**：把 `sysAdapter` 当成 `sysPlatform`。前者是渠道级（18 个），后者是平台级（2 个）。
2. **忽略 AIDL 层**：直接阅读 `lib_tts` 实现代码，而不先看 `lib_tts_aidl` 接口定义，导致无法理解跨进程边界。
3. **误以为所有渠道代码都一样**：实际上 `sysAdapter` 下每个渠道都有独立的源码目录，只是通过 Gradle Flavor 机制在编译期自动选择。

## 今日作业

→ 见 `exercises.md`
