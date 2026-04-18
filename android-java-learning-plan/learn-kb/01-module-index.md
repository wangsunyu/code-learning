# 模块速查表

> 从 settings.gradle.kts 提取的完整模块地图，按层级分组

---

## 主 App

| 模块路径 | 职责 |
|----------|------|
| `:SpeechHMI` | 主应用入口，界面层，构建总装配 |

---

## 业务库（1 个）

| 模块路径 | 职责 |
|----------|------|
| `:speechbusiness` | 语音业务逻辑库（状态机、唤醒管理、结果处理、业务分发） |

---

## 工具库（4 个）

| 模块路径 | 职责 |
|----------|------|
| `:lib_apng` | APNG 图片处理 |
| `:lib_automap` | 地图工具 |
| `:lib_markdown` | Markdown 解析 |
| `:lib_knowledgekit` | 知识库工具 |

---

## 平台适配（sysPlatform）

| 模块路径 | 说明 |
|----------|------|
| `:sysPlatform:platform_common` | 通用平台实现（蓝牙电话、联系人等），**大多数渠道使用** |
| `:sysPlatform:platform_mega8295` | 8295 平台特殊实现，**仅 E0YFL 渠道使用** |

---

## 域业务（sysDomain）

| 模块路径 | 说明 |
|----------|------|
| `:sysDomain:chery_8255` | 奇瑞 8255 芯片域业务 |
| `:sysDomain:chery_mid_connection` | 奇瑞中控互联域业务 |
| `:sysDomain:desasysv_8255` | 德赛 8255 域业务 |

---

## 渠道适配（sysAdapter，18 个）

| 模块路径 | 供应商 | 芯片 | 平台类型 |
|----------|--------|------|----------|
| `:sysAdapter:chery_mega_e0yfl_8295` | 镁佳 | 8295 | mega8295 |
| `:sysAdapter:chery_mega_t1gc_8155` | 镁佳 | 8155 | common |
| `:sysAdapter:chery_mega_t1q_8155` | 镁佳 | 8155 | common |
| `:sysAdapter:chery_mega_t19cfl_8155` | 镁佳 | 8155 | common |
| `:sysAdapter:chery_mega_t29_t16a_8678` | 镁佳 | 8678 | common |
| `:sysAdapter:chery_desaysv_t28_8255` | 德赛 | 8255 | common |
| `:sysAdapter:chery_desaysv_t1g_8155` | 德赛 | 8155 | common |
| `:sysAdapter:chery_desaysv_e02_8255` | 德赛 | 8255 | common |
| `:sysAdapter:chery_desaysv_m1efl_8255` | 德赛 | 8255 | common |
| `:sysAdapter:chery_desaysv_m32tfl3_8255` | 德赛 | 8255 | common |
| `:sysAdapter:chery_desaysv_t1q_8775` | 德赛 | 8775 | common |
| `:sysAdapter:chery_luxshare_t18fl4_8255` | 立讯 | 8255 | common |
| `:sysAdapter:chery_luxshare_t1g_8255` | 立讯 | 8255 | common |
| `:sysAdapter:chery_visteon_e0v_8397` | 伟世通 | 8397 | common |
| `:sysAdapter:chery_siwei_t16a_8155` | 四维 | 8155 | common |
| `:sysAdapter:chery_autolink_t12a_8155` | 车联 | 8155 | common |
| `:sysAdapter:chery_neusoft_t12a_8666` | 东软 | 8666 | common |
| `:sysAdapter:chery_neusoft_hh12_8666` | 东软 | 8666 | common |

---

## 语音 SDK（aiuiassistant2.0-speechsdk，46 子模块）

### 核心能力

| 模块路径 | 职责 |
|----------|------|
| `:aiuiassistant2.0-speechsdk:speechsdk` | 主 SDK 聚合层 |
| `:aiuiassistant2.0-speechsdk:lib_mvw` | 唤醒 |
| `:aiuiassistant2.0-speechsdk:lib_mvw_custom` | 自定义唤醒词 |
| `:aiuiassistant2.0-speechsdk:lib_mvw_vpr` | 唤醒 + 声纹 |
| `:aiuiassistant2.0-speechsdk:lib_sr` | 语音识别 |
| `:aiuiassistant2.0-speechsdk:lib_tts` | 语音合成 |
| `:aiuiassistant2.0-speechsdk:lib_pvc` | 语音控制 |
| `:aiuiassistant2.0-speechsdk:lib_cata` | 语音目录 |
| `:aiuiassistant2.0-speechsdk:lib_record` | 录音 |
| `:aiuiassistant2.0-speechsdk:lib_record_sr` | 录音 + 识别 |
| `:aiuiassistant2.0-speechsdk:lib_semanticdispatch` | 语义分发 |
| `:aiuiassistant2.0-speechsdk:lib_systemservice` | 系统服务 |
| `:aiuiassistant2.0-speechsdk:lib_speechfrontend` | 语音前端（回声消除、降噪） |
| `:aiuiassistant2.0-speechsdk:lib_vpr` | 声纹识别 |
| `:aiuiassistant2.0-speechsdk:lib_drive` | 行车模式 |
| `:aiuiassistant2.0-speechsdk:lib_dp` | 数据采集 |
| `:aiuiassistant2.0-speechsdk:lib_ota` | OTA 升级 |
| `:aiuiassistant2.0-speechsdk:vsdk` | 可见即可说 |
| `:aiuiassistant2.0-speechsdk:util` | 工具类 |

### AIDL 三层模式

每个核心能力普遍分为三层：
- `*_aidl` — 接口/IPC 契约层（AIDL 跨进程定义）
- `*_base` — 基础实现/抽象桥接层
- 无后缀 — 具体业务实现层

示例：
```
lib_tts_aidl → lib_tts_base → lib_tts
lib_pvc_aidl → lib_pvc_base → lib_pvc
lib_cata_aidl → lib_cata_base → lib_cata
```

---

## 三方依赖（repos，约 25 个）

| 模块路径 | 第三方 SDK |
|----------|------------|
| `:repos:chery_car_lib_mega` | 奇瑞镁佳车载库 |
| `:repos:mega_car` / `:repos:mega_car_lib` | 镁佳车机库 |
| `:repos:lion_api` / `:repos:lion_media` / `:repos:lionPoint` | 狮子座（账号/媒体/积分） |
| `:repos:petal_voicesdk` / `:repos:peta`¹ / `:repos:petal_basesdk` | 花瓣地图 |

¹ `:repos:peta` 为项目实际模块名，疑似 `petal` 的缩写。
| `:repos:senseauto_aiservice` | 商汤多模 AI 服务 |
| `:repos:aiui_*` | AIUI 组件（公共库、任务魔方、爱奇艺等） |
| `:repos:reach_speechlibrary` | 讯飞语音库 |
| `:repos:voice_api` | 语音 API |
| `:repos:spark` | Spark（星火大模型） |
| `:repos:zxing` | 二维码扫描 |

---

## 快速定位指南

| 想找的代码 | 去哪个模块 |
|------------|------------|
| App 入口、onCreate 初始化 | `:SpeechHMI` → `AutoFlyApp.java` |
| 语音状态机、业务处理 | `:speechbusiness` |
| SDK 初始化、单例管理 | `:speechbusiness` → `SpeechSdk.java` |
| HMI-SDK 双向通信 | `:speechbusiness` → `HmiSdkBridge.java` |
| 渠道差异（如 E0YFL 特殊逻辑） | `:sysAdapter:chery_mega_e0yfl_8295` |
| 平台共性（蓝牙、电话） | `:sysPlatform:platform_common` |
| 唤醒词逻辑 | `:aiuiassistant2.0-speechsdk:lib_mvw*` |
| 语音识别 | `:aiuiassistant2.0-speechsdk:lib_sr` |
| 语音合成 | `:aiuiassistant2.0-speechsdk:lib_tts*` |
| 语义分发 | `:aiuiassistant2.0-speechsdk:lib_semanticdispatch` |
| Gradle 构建逻辑 | `:build-logic` |
