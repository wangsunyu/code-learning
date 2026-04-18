# day-92 示例代码

## ConfigDrivenDemo.java

模拟 `aiuiassistant2.0` 配置驱动架构的最小 Java 命令行 Demo。

### 文件说明

| 文件 | 作用 |
|------|------|
| `ConfigDrivenDemo.java` | 主程序，包含 ConfigManager、Handler 接口、HandlerFactory |
| `common.properties` | 通用默认配置 |
| `chery.properties` | 奇瑞专属配置（覆盖通用配置） |

### 编译运行

```bash
cd /Users/wsy/Desktop/code/自由项目/学习/安卓学习/android-java-learning-plan/patch-system-dev/week-b3/day-92/examples
javac -d . ConfigDrivenDemo.java
java -cp . com.example.configdriven.ConfigDrivenDemo
```

### 预期输出

```
[ConfigManager] 加载: common.properties
[ConfigManager] 加载: chery.properties

=== 配置读取测试 ===
welcome: 你好，我是小奇，很高兴为您服务
threshold: 0.85
multi_turn: true

=== Handler 反射创建 ===
[Navigation] 规划路线到: 天安门
[Music] 播放歌曲: 周杰伦
```

### 设计说明

- `ConfigManager`：模拟项目中的配置管理器，支持按优先级加载多个 properties 文件。
- `common.properties` → `chery.properties`：后加载的文件覆盖先加载的同名 key，实现车厂差异配置。
- `HandlerFactory.create()`：根据配置中的类名，通过 `Class.forName()` 反射创建 Handler 实例。
