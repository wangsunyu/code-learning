# day-91 示例代码

## ThreeLayerDemo.java

模拟 `sysAdapter / sysPlatform / sysDomain` 三层架构的最小 Java 命令行 Demo。

### 编译运行

```bash
cd /Users/wsy/Desktop/code/自由项目/学习/安卓学习/android-java-learning-plan/patch-system-dev/week-b3/day-91/examples
javac ThreeLayerDemo.java
java com.example.threelayer.ThreeLayerDemo
```

### 预期输出

```
=== 模拟三层架构 ===

[通用渠道]
  'hello' -> true
  '小奇' -> false

[奇瑞渠道]
  'hello' -> false
  '你好小奇' -> true

[平台层差异]
[Platform] 播放通用提示音
[CheryAdapter] 播放奇瑞定制提示音
```

### 设计说明

- `IWakeupFilter` + `BaseWakeupFilter`：sysDomain 层，定义通用接口和默认实现。
- `PlatformAudioWrapper`：sysPlatform 层，封装平台相关操作。
- `CheryWakeupFilter` / `CheryAudioWrapper`：sysAdapter 层，实现奇瑞特化逻辑。
- `FilterFactory`：工厂层，根据渠道名称创建对应实例。
