# Day-69 示例：模板方法模式（Template Method Pattern）

## 文件说明

本目录包含一个命令行可运行的"数据处理器"示例，演示模板方法模式的核心思想。

## 文件结构

```
examples/
├── DataProcessorApp.java           # 主程序入口
├── processor/
│   ├── DataProcessor.java          # 抽象模板类
│   ├── UserDataProcessor.java      # 具体实现：用户数据处理
│   └── LogDataProcessor.java       # 具体实现：日志数据处理
└── README.md
```

## 编译与运行

```bash
cd day-69/examples
javac -d . DataProcessorApp.java processor/*.java
java DataProcessorApp
```

## 预期输出

程序演示了三种场景：
1. 用户数据处理：完整走通 5 个步骤
2. 日志数据处理：完整走通 5 个步骤（使用默认收尾）
3. 非法数据处理：验证失败，跳过转换和保存，但仍执行收尾

## 与 aiuiassistant2.0 的对应关系

| 示例类 | 项目中的对应类 | 说明 |
|--------|--------------|------|
| `DataProcessor` | `ResultHandler` | 抽象模板类，定义处理流程 |
| `process()` | `handle()` | 模板方法，声明为 final |
| `onInit()` | `onInit()` | 抽象方法：初始化 |
| `onValidate()` | `onFilterResult()` | 抽象方法：过滤/验证 |
| `onTransform()` / `onSave()` | `onHandleFilterResultLegal()` | 抽象方法：处理合法结果 |
| `onFinally()` | `onFinally()` | 钩子方法：可选重写 |
| `UserDataProcessor` | `NavigationResultHandler` 等 | 具体子类 |
