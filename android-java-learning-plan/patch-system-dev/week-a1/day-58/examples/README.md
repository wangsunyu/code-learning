# day-58 示例运行说明

## 示例列表

1. **minimal-aidl** — 最小 AIDL 接口项目，包含 `ICounterService.aidl`、Service 实现和 Client Activity

## 如何导入

1. 在 Android Studio 中创建新项目（Empty Views Activity）。
2. 在 `app/src/main/` 下创建 `aidl/com/example/minimalaidl/` 目录。
3. 将 `ICounterService.aidl` 放入 `aidl/` 目录。
4. 将 `CounterService.java` 和 `MainActivity.java` 放入 `java/` 目录。
5. 确保 `build.gradle` 中开启 `buildFeatures { aidl true }`（Android Gradle Plugin 8.0+ 需要）。
6. 同步 Gradle，执行 `Build > Rebuild Project` 生成 AIDL Java 代码。

## 如何运行

1. 点击 Run 运行项目。
2. 点击"绑定 Service"，观察连接状态。
3. 点击"+1"，观察计数增加。
4. 在 Android Studio 中按 `Cmd+点击`（Mac）`ICounterService.Stub.asInterface()`，跳转到生成的代码阅读。

## 预期输出

```
D/CounterService: increment called, count=1
D/MainActivity: Count: 1
```
