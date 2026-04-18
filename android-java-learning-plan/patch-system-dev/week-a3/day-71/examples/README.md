# Day-71 示例：门面模式（Facade Pattern）

## 文件说明

本目录包含一个命令行可运行的"智能家居门面"示例，演示门面模式如何封装复杂子系统。

## 文件结构

```
examples/
├── FacadeApp.java                # 主程序入口
├── facade/
│   └── SmartHomeFacade.java      # 门面类
├── subsystem/
│   ├── LightController.java      # 子系统：灯光
│   ├── AirConditioner.java       # 子系统：空调
│   ├── Television.java           # 子系统：电视
│   └── Curtain.java              # 子系统：窗帘
└── README.md
```

## 编译与运行

```bash
cd day-71/examples
javac -d . FacadeApp.java facade/*.java subsystem/*.java
java FacadeApp
```

## 预期输出

程序演示了三种场景：
1. 观影模式：关窗帘、调暗灯光、打开电视和空调
2. 睡眠模式：关闭电视和灯光、关窗帘、开空调
3. 离家模式：关闭所有电器、打开窗帘
4. 手动调节：通过门面直接获取子系统进行操作

## 与 aiuiassistant2.0 的对应关系

| 示例类 | 项目中的对应类 | 说明 |
|--------|--------------|------|
| `SmartHomeFacade` | `HmiSdkBridge` | 门面类，封装多个子系统调用 |
| `LightController` / `TV` / `AC` / `Curtain` | `HmiMsgSender` / `ViewStateManager` / `AudioFocusController` | 子系统 |
| `movieMode()` / `sleepMode()` | `showVoiceResult()` / `onRecordingStart()` | 门面方法，封装多步操作 |
