# aiuiassistant2.0 架构总览

> 快速参考：项目定位、核心能力、架构分层、术语表

---

## 项目定位

科大讯飞为奇瑞汽车定制的 Android 车载语音助手，系统级应用（sharedUserId=android.uid.system），运行于车机平台。

- 应用标识：`com.iflytek.cutefly.speechclient.hmi`
- 支持 18+ 车型渠道
- 包名中的 `speechclient.hmi` 表示定位是"HMI 层语音客户端"，非底层引擎

---

## 核心能力

| 能力 | 说明 |
|------|------|
| 语音唤醒（MVW） | 主唤醒词、免唤醒、场景唤醒 |
| 语音识别（SR） | 将语音转为文本 |
| 语义理解 | 解析用户意图 |
| 语音合成（TTS） | 将文本转为语音 |
| 多领域业务 | 导航、音乐、电话、天气、闲聊等 |

---

## 架构分层（7 层）

```
┌─────────────────────────────────────┐
│  SpeechHMI                          │  ← 主 App（界面 + 入口）
│  applicationId: com.iflytek...hmi   │
├─────────────────────────────────────┤
│  speechbusiness                     │  ← 语音业务逻辑（状态机、唤醒、结果处理）
├─────────────────────────────────────┤
│  sysAdapter/{渠道} × 18             │  ← 渠道级系统适配（导航、电话、蓝牙等）
├─────────────────────────────────────┤
│  sysPlatform:platform_{type}        │  ← 芯片/方案平台抽象（common / mega8295）
├─────────────────────────────────────┤
│  sysDomain/{车企域}                 │  ← 车企域专属业务逻辑
├─────────────────────────────────────┤
│  aiuiassistant2.0-speechsdk         │  ← 语音 SDK（46 子模块，AIDL 三层模式）
│  ├── speechsdk（聚合）               │
│  ├── lib_mvw*（唤醒）                │
│  ├── lib_tts*（合成）                │
│  ├── lib_sr（识别）                  │
│  ├── lib_vpr*（声纹）                │
│  ├── lib_pvc*（控制）                │
│  ├── lib_cata*（目录）               │
│  └── ...                            │
├─────────────────────────────────────┤
│  repos/（三方依赖）                  │  ← AAR/JAR 本地依赖（AIUI、狮子座、花瓣等）
├─────────────────────────────────────┤
│  lib_*（工具库）                     │  ← apng、automap、markdown、knowledgekit
├─────────────────────────────────────┤
│  build-logic/                       │  ← 自定义 Gradle Convention 插件
└─────────────────────────────────────┘
```

---

## 关键设计决策

1. **18 个渠道共用一套 speechbusiness**，差异通过 sysAdapter / sysPlatform 注入
2. **E0YFL-8295 是唯一 platformType=mega8295 的渠道**，其余均走 platform_common
3. **SDK 层普遍采用 AIDL 三层模式**：`*_aidl`（接口）→ `*_base`（基础实现）→ 业务实现
4. **构建系统使用自定义 Convention 插件**，非原生 Android Gradle

---

## 术语表

| 缩写 | 全称 | 说明 |
|------|------|------|
| MVW | Multi-Wake-up Word | 唤醒词 |
| SR | Speech Recognition | 语音识别 |
| TTS | Text-to-Speech | 语音合成 |
| VPR | Voiceprint Recognition | 声纹识别 |
| PVC | Passive Voice Control | 语音控制 |
| CATA | Catalog | 语音目录/分类 |
| HMI | Human Machine Interface | 人机交互界面 |
| Flavor | Product Flavor | Gradle 渠道维度 |
| AIDL | Android Interface Definition Language | 跨进程接口定义 |

---

## 快速入口

| 想知道 | 读哪里 |
|--------|--------|
| 模块完整列表 | `01-module-index.md` |
| App 启动流程 | `02-callchain-index.md` → 链路 1 |
| 语音交互流程 | `02-callchain-index.md` → 链路 2 |
| 状态机设计 | `02-callchain-index.md` → 链路 3 |
| 构建命令 | `05-build-cheatsheet.md` |
| 设计模式对照 | `03-concept-map.md` |
