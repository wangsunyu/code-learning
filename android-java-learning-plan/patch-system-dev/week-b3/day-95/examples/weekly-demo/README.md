# day-95 周末项目：在真实项目中新增 Mock 业务

## 项目说明

本目录为 day-95 的周末项目预留位置。由于 day-95 的任务是在 `aiuiassistant2.0` **真实项目**中新增代码，因此没有独立的 Demo 项目。

## 项目目标

在 `aiuiassistant2.0` 的 `speechbusiness` 模块中，新增一个 `demo` 业务：

1. `DemoFilter.java` —— 匹配 "demo"、"示例"、"测试" 指令
2. `DemoHandler.java` —— 处理 Demo 业务，构造回复文本
3. `demo.properties` —— 业务专属配置
4. 修改 `speech.properties` —— 注册 Handler

## 操作步骤

详见 `../study.md` 中的"编译与验证步骤"和 `../exercises.md` 中的任务分解。

## 验收 Checklist

- [ ] `speechbusiness:assembleDebug` 编译通过
- [ ] `assembleChery_mega_e0yfl_8295Debug` 编译通过
- [ ] APK 安装后，说"来个 demo"能触发 DemoHandler
- [ ] Logcat 中能看到 DemoFilter 和 DemoHandler 的日志
- [ ] TTS 播报内容与预期一致
