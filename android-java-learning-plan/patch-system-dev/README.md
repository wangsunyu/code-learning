# Android 系统级开发进阶 — 补丁包

> 接在 56 天基础教程之后，补足维护 aiuiassistant2.0 车载语音项目所需的进阶能力。
> **学习节奏**：工作日 2 小时/天，周末 4 小时/天。
> **核心策略**：先打通用基础（阶段 A），再绑定项目实战（阶段 B）。每周一个可运行项目。

---

## 课程定位

原教程（day-01~56）让你能独立开发 Android App。本补丁包让你能**维护大型 Android 系统级项目** —— 多进程、多模块、自定义构建、状态机驱动的车载语音助手。

**学完本补丁包后，你能够：**
- 理解 AIDL/Binder 跨进程通信机制
- 管理 Gradle 多模块 + ProductFlavor 差异化构建
- 应用状态机、模板方法、工厂+反射、门面、策略等设计模式
- 正确使用 HandlerThread、线程池、跨线程通信
- 读懂 aiuiassistant2.0 的架构、启动链路、语音交互流程
- 在该项目中新增业务（Filter + Handler + 配置驱动）
- 构建指定渠道的 Debug APK

---

## 与原教程的关系

```
day-01 ~ day-56：Java + Android 基础（已完成）
  ↓
patch-system-dev/：系统级开发进阶
  ├── 阶段 A（通用进阶）：week-a1 ~ week-a4
  └── 阶段 B（项目绑定）：week-b1 ~ week-b3
```

---

## 课程大纲

### 阶段 A：通用进阶

#### Week A1：AIDL / Binder 跨进程通信（5 天）

| 天数 | 主题 | 周末项目 |
|------|------|----------|
| [day-57](week-a1/day-57/) | Android 进程模型与 Binder 概述 | |
| [day-58](week-a1/day-58/) | AIDL 语法与接口定义 | |
| [day-59](week-a1/day-59/) | Service 绑定与跨进程调用 | |
| [day-60](week-a1/day-60/) | AIDL 数据类型与定向标签 | |
| [day-61](week-a1/day-61/) | **项目：跨进程计数器 App** | Client/Service 双 APK |

**关联项目**：aiuiassistant2.0 语音 SDK 通过 AIDL 调用底层 SpeechService 进程。

---

#### Week A2：Gradle 多模块 + Flavor 差异化构建（6 天）

| 天数 | 主题 | 周末项目 |
|------|------|----------|
| [day-62](week-a2/day-62/) | Gradle 多模块项目结构 | |
| [day-63](week-a2/day-63/) | ProductFlavor 与 BuildType | |
| [day-64](week-a2/day-64/) | SourceSet 与资源合并 | |
| [day-65](week-a2/day-65/) | Gradle Convention 插件 | |
| [day-66](week-a2/day-66/) | 任务与生命周期 | |
| [day-67](week-a2/day-67/) | **项目：3 模块 2 Flavor Demo** | 多模块 + 渠道差异注入 |

**关联项目**：aiuiassistant2.0 有 100+ 模块、18 个 ProductFlavor，使用自定义 Convention 插件。

---

#### Week A3：设计模式实战（6 天）

| 天数 | 主题 | 周末项目 |
|------|------|----------|
| [day-68](week-a3/day-68/) | 状态机模式 | |
| [day-69](week-a3/day-69/) | 模板方法模式 | |
| [day-70](week-a3/day-70/) | 工厂模式 + 反射 | |
| [day-71](week-a3/day-71/) | 门面模式 | |
| [day-72](week-a3/day-72/) | 策略模式 + 组合应用 | |
| [day-73](week-a3/day-73/) | **项目：简易语音助手状态机** | 命令行项目，5 种模式综合运用 |

**关联项目**：aiuiassistant2.0 核心架构 = ISpeechState 七态 + Filter/Handler 模板方法 + 反射工厂 + HmiSdkBridge 门面。

---

#### Week A4：线程与并发进阶（5 天）

| 天数 | 主题 | 周末项目 |
|------|------|----------|
| [day-74](week-a4/day-74/) | HandlerThread 与 Looper 深入 | |
| [day-75](week-a4/day-75/) | 线程池与 Executors | |
| [day-76](week-a4/day-76/) | 跨线程通信：Handler vs 回调接口 | |
| [day-77](week-a4/day-77/) | 原子类与 volatile | |
| [day-78](week-a4/day-78/) | **项目：后台初始化 + 主线程回调** | 模拟 SDK 初始化流程 |

**关联项目**：aiuiassistant2.0 App 启动时用 HandlerThread 执行 33 步 SDK 初始化。

---

### 阶段 B：项目绑定实战

> 从本周开始，每天直接围绕 aiuiassistant2.0 的文档和源码展开学习。

#### Week B1：项目架构精读（6 天）

| 天数 | 主题 | 参考文档 | 周末项目 |
|------|------|----------|----------|
| [day-79](week-b1/day-79/) | 项目整体架构与模块地图 | `01-project-overview.md`, `02-module-map.md` | |
| [day-80](week-b1/day-80/) | Gradle 构建系统与 Flavor 机制 | `50-gradle-build-overview.md`, `30-flavor-and-variant-mechanism.md` | |
| [day-81](week-b1/day-81/) | App 启动链路（上） | `20-app-startup-chain.md` | |
| [day-82](week-b1/day-82/) | App 启动链路（下） | `20-app-startup-chain.md` | |
| [day-83](week-b1/day-83/) | HMI-SDK 通信机制 | `22-android-basics-hmi-sdk-communication.md`, `26-hmisdkbridge-and-hmimsghandler.md` | |
| [day-84](week-b1/day-84/) | **项目：构建 E0YFL Debug APK** | | `./gradlew assembleChery_mega_e0yfl_8295Debug` |

---

#### Week B2：语音交互链路精读（6 天）

| 天数 | 主题 | 参考文档 | 周末项目 |
|------|------|----------|----------|
| [day-85](week-b2/day-85/) | 语音交互主流程（上） | `21-voice-main-flow.md` | |
| [day-86](week-b2/day-86/) | 语音交互主流程（下） | `21-voice-main-flow.md`, `24-handleblackboard-and-data-flow.md` | |
| [day-87](week-b2/day-87/) | ISpeechState 七态对比 | `27-ispeechstate-impl-comparison.md` | |
| [day-88](week-b2/day-88/) | Filter 工厂 + 模板方法 | `22-state-and-handle-chain.md` | |
| [day-89](week-b2/day-89/) | AIDL 三层模式对照源码 | `41-aidl-base-impl-pattern.md` | |
| [day-90](week-b2/day-90/) | **项目：追踪完整语音交互日志** | | 标注调用链 |

---

#### Week B3：渠道适配与配置驱动（5 天）

| 天数 | 主题 | 参考文档 | 周末项目 |
|------|------|----------|----------|
| [day-91](week-b3/day-91/) | 渠道差异注入机制 | `33-chery-mega-e0yfl-8295-case-study.md` | |
| [day-92](week-b3/day-92/) | 配置驱动架构 | `23-configuration-driven-architecture.md` | |
| [day-93](week-b3/day-93/) | 新增业务的完整流程 | 综合应用 | |
| [day-94](week-b3/day-94/) | 二次交互与多轮对话 | `22-state-and-handle-chain.md` | |
| [day-95](week-b3/day-95/) | **项目：在项目中新增 Mock 业务** | | `demo.properties` + DemoFilter + DemoHandler |

---

## 文件统计

| 类型 | 数量 |
|------|------|
| study.md（学习材料） | 39 |
| exercises.md（课后练习） | 39 |
| review.md（参考答案） | 39 |
| 代码示例/项目 | 大量 |
| **总计** | **117+** |

---

## 前置要求

必须已完成原教程 day-01~56，或具备等效知识：
- Java 核心语法（OOP、集合、泛型、Lambda、反射）
- Android 四大组件、生命周期、基础 UI
- Handler/Looper 基础、Thread/Runnable
- Gradle 基础、Android 项目结构

---

## 学习建议

1. **按周推进，不要跳周**：每周知识有递进关系，阶段 A 为阶段 B 打基础。
2. **周末项目必须动手**：跨进程计数器、多模块 Demo、状态机项目、后台初始化 App、构建 APK、追踪日志、新增业务 —— 都是实操。
3. **阶段 B 配合源码阅读**：文档提供认知框架，真正理解需要对照 aiuiassistant2.0 的源码。
4. **建立错题本**：把遇到的编译错误、AIDL 连接失败、Gradle 构建问题记录下来。

---

## 与原教程的差异

| 维度 | 原教程（day-01~56） | 补丁包（patch-system-dev） |
|------|-------------------|--------------------------|
| 目标 | 独立开发 Android App | 维护大型车载系统级项目 |
| 代码规模 | 单模块、少量类 | 多模块、100+ 模块、18 Flavor |
| 进程模型 | 单进程 | 多进程（AIDL 跨进程） |
| 架构 | Jetpack MVVM | 自定义状态机 + 配置驱动 |
| 网络 | HTTP（OkHttp/Retrofit）| AIDL/Binder IPC |
| 存储 | SQLite/Room/SharedPreferences | HandleBlackboard（内存静态） |
| 构建 | 标准 Android Gradle | 自定义 Convention 插件 |
| 周末项目 | 独立 App | 独立 Demo + 项目验证 |

---

## 项目文档

| 文档 | 说明 |
|------|------|
| [PATCH_PLAN.md](./PATCH_PLAN.md) | 设计标准与执行计划，定义编写规范 |
| [CODE_REVIEW.md](./CODE_REVIEW.md) | 代码审查报告，记录验证结果和问题修复 |
| [COMPLETION_REPORT.md](./COMPLETION_REPORT.md) | 完成总结报告，含详细验证记录 |

---

## 完成状态

✅ **全部完成** — 7 周 / 39 天 / 117+ 文件

- 阶段 A（day-57~78）：4 周通用进阶，全部完成
- 阶段 B（day-79~95）：3 周项目绑定，全部完成
- 代码验证：16/16 编译通过，16/16 运行通过
- 问题修复：4 处（均为 README 运行命令问题，已修复）
