# day-79 作业：项目整体架构与模块地图

## 作业 1：模块定位（必做）

在 `aiuiassistant2.0/settings.gradle.kts` 中完成以下任务：

1. 统计 `sysAdapter` 下共有多少个渠道模块，列出所有 flavor 名称。
2. 统计 `aiuiassistant2.0-speechsdk` 下共有多少个子模块。
3. 找到 `:repos` 下与“花瓣地图”相关的模块名称。
4. 找到 `:repos` 下与“狮子座”相关的模块名称。

**验收标准**：提交一份模块清单文本，包含上述 4 项答案。

## 作业 2：AIDL 三层模式验证（必做）

选择 `lib_tts` 系列模块，完成以下验证：

1. 在 `aiuiassistant2.0-speechsdk/lib_tts_aidl/src/main/aidl/` 下找到 AIDL 接口文件，记录接口名。
2. 在 `aiuiassistant2.0-speechsdk/lib_tts_base/src/main/java/...` 下找到对应的 base 实现类，记录类名。
3. 在 `aiuiassistant2.0-speechsdk/lib_tts/src/main/java/...` 下找到最终业务实现类，记录类名。
4. 用箭头画出三者的依赖关系（如 `aidl → base → impl`）。

**验收标准**：提交 AIDL 三层关系图（文字版即可）。

## 作业 3：架构图手绘（必做）

参考 `study.md` 中的 7 层架构图，手绘（或 Markdown 绘制）一份 aiuiassistant2.0 架构图，要求：

- 包含 SpeechHMI、speechbusiness、sysAdapter、sysPlatform、sysDomain、aiuiassistant2.0-speechsdk、repos 七层。
- 标注你当前学习的渠道（E0YFL）在哪一层。
- 标注 AIDL 三层模式在 SDK 层的位置。

**验收标准**：提交一张图片或 Markdown 文本。

## 作业 4：源码阅读（选做）

阅读 `SpeechHMI/src/main/java/.../AutoFlyApp.java`，回答：

1. `AutoFlyApp` 继承自哪个类？
2. `onCreate()` 中调用了哪两个核心方法？
3. `sharedUserId` 的值是什么？在 `AndroidManifest.xml` 的什么位置？

**验收标准**：提交 3 个问题的答案及源码截图。
