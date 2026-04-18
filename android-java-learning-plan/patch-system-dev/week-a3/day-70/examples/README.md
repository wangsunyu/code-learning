# Day-70 示例：工厂模式 + 反射（Factory Pattern + Reflection）

## 文件说明

本目录包含一个命令行可运行的"配置驱动状态工厂"示例，演示工厂模式与反射结合实现配置驱动的对象创建。

## 文件结构

```
examples/
├── FactoryApp.java                   # 主程序入口
├── config/
│   └── states.properties             # 配置文件：类名映射
├── factory/
│   └── StateFactory.java             # 工厂类
├── state/
│   ├── SpeechState.java              # 状态接口
│   ├── IdleState.java                # 空闲态
│   ├── RecordingState.java           # 录音态
│   └── ProcessingState.java          # 处理态
└── README.md
```

## 编译与运行

```bash
cd day-70/examples
javac -d . FactoryApp.java factory/*.java state/*.java
java -cp .:config FactoryApp
```

> **注意**：`-cp .:config` 是必须的，因为 `config/states.properties` 需要通过 ClassLoader 加载到 classpath 中。Windows 用户请使用 `-cp .;config`。

## 预期输出

程序演示了：
1. 从 `states.properties` 加载配置
2. 通过反射注册状态类
3. 使用工厂创建状态实例（使用方不依赖具体类）
4. 说明配置驱动的扩展优势

## 与 aiuiassistant2.0 的对应关系

| 示例类 | 项目中的对应类 | 说明 |
|--------|--------------|------|
| `StateFactory` | `RecognizeFilterFactory` / `ResultHandlerFactory` | 反射工厂 |
| `states.properties` | `assets/subsystem/*.properties` | 配置文件 |
| `SpeechState` | `ISpeechState` | 产品接口 |
| `IdleState` / `RecordingState` | `SpeechIdleState` / `SpeechRecordingState` | 具体产品 |
