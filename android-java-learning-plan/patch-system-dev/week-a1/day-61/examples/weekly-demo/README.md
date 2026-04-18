# day-61 周末项目：跨进程计数器应用

## 项目结构

```
weekly-demo/
├── build.gradle              # Project level
├── settings.gradle           # Include 3 modules
├── counter-api/              # 公共 AIDL 模块（Library）
│   ├── build.gradle
│   └── src/main/aidl/com/example/counter/
│       ├── ICounterCallback.aidl
│       └── ICounterService.aidl
├── service-app/              # Service APK
│   ├── build.gradle
│   ├── src/main/AndroidManifest.xml
│   └── src/main/java/com/example/counterservice/CounterService.java
└── client-app/               # Client APK
    ├── build.gradle
    ├── src/main/AndroidManifest.xml
    └── src/main/java/com/example/counterclient/MainActivity.java
```

## 如何导入

1. 在 Android Studio 中选择 `Open`，选择 `weekly-demo` 文件夹。
2. 等待 Gradle 同步，确认左侧 Project 视图中看到 3 个模块。
3. 如果同步失败，检查 `gradle/wrapper/gradle-wrapper.properties` 中的 Gradle 版本是否与 Android Gradle Plugin 兼容。

## 如何构建和安装

### 方式 1：Android Studio

1. 在 Run Configuration 中选择 `service-app`，点击 Run（或 Build APK）。
2. 在 Run Configuration 中选择 `client-app`，点击 Run。

### 方式 2：命令行

```bash
# 进入项目目录
cd weekly-demo

# 构建并安装 Service
./gradlew :service-app:installDebug

# 构建并安装 Client
./gradlew :client-app:installDebug
```

## 如何验证

1. 在设备/模拟器上打开 **CounterClient** 应用。
2. 点击"绑定 Service"，Status 变为"已连接"，Count 显示当前值。
3. 点击 "+1" / "-1" / "重置"，观察 Count 变化。
4. 查看 Logcat，过滤 `CounterService` 和 `CounterClient`：

```
D/CounterService: Service created, PID=12389
D/CounterClient: onServiceConnected
D/CounterService: increment -> 1
D/CounterService: callback registered, total=1
```

5. 确认 Service PID 与 Client PID 不同。

## 验证死亡重连

1. 进入系统设置 → 应用 → CounterService → 强制停止。
2. 观察 Client Logcat：

```
W/CounterClient: Service 死亡！
D/CounterClient: Service 断开，尝试重连...
```

3. 3 秒后 Client 自动尝试重连。

## 验证多客户端

```bash
# 启动第二个 Client 实例
adb shell am start -n com.example.counterclient/.MainActivity --activity-new-task
```

验证两个 Client 的计数同步更新。

## 常见问题

| 问题 | 排查方法 |
|------|----------|
| 绑定失败 | `adb shell pm list packages \| grep counter`，确认 Service 已安装 |
| ClassNotFoundException | 确认 Client 和 Service 都依赖 `:counter-api` |
| AIDL 编译失败 | 确认 `buildFeatures { aidl true }` 已开启 |
| 计数不更新 | 确认回调中使用了 `mainHandler.post()` 切换主线程 |
