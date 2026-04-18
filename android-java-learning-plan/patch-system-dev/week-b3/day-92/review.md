# day-92 作业答案与评分标准

## 评分标准

| 题目 | 分值 | 评分要点 |
|------|------|----------|
| 1. 找到 properties 文件 | 30 分 | 路径正确 (10)、配置项分析准确 (15)、通用/专属判断正确 (5) |
| 2. 追踪 ConfigManager 流程 | 35 分 | 类定位正确 (10)、调用链完整 (15)、业务影响说明清晰 (10) |
| 3. 修改配置并验证 | 35 分 | 修改步骤完整 (10)、验证方法有效 (15)、多车厂配置说明正确 (10) |
| **总分** | **100 分** | 80 分及格，95 分优秀 |

---

## 1. 找到 properties 文件（参考答案）

### 典型文件路径

```
speechbusiness/src/main/assets/subsystem/chery_mega_e0yfl_8295/speech.properties
speechbusiness/src/main/assets/common/speech.properties
speechbusiness/src/main/assets/subsystem/chery_mega_e0yfl_8295/wakeup.properties
```

### 常见配置项示例

| 文件 | key | 作用 |
|------|-----|------|
| `speech.properties` | `handler.navigation` | 指定导航业务对应的 Handler 类全名 |
| `speech.properties` | `feature.multi_turn` | 是否开启多轮对话功能 |
| `wakeup.properties` | `wakeup.threshold` | 唤醒置信度阈值 |
| `wakeup.properties` | `wakeup.words` | 唤醒词列表，逗号分隔 |

---

## 2. 追踪 ConfigManager 初始化流程（参考答案）

### 典型调用链

```
AutoFlyApp.onCreate()
  └── SDKLoader.init(Context)
        └── SDKLoader.initConfig(Context)
              └── ConfigManager.getInstance().init(Context)
                    ├── loadPropertiesFromDir(assets, "common")
                    └── loadPropertiesFromDir(assets, "subsystem")
```

### 业务代码读取配置示例

```java
// HandlerFactory.java
String className = ConfigManager.getInstance().getString("handler.navigation", null);
// 如果配置值为 "com.xxx.NavigationHandler"，则反射创建导航处理器
// 如果配置缺失，返回 null，导航业务无法执行
```

---

## 3. 修改配置并验证（参考答案）

### 修改示例

```properties
# 修改前
feature.manual_select=true

# 修改后
feature.manual_select=false
```

### 验证方法

1. 在 `ManualSelectHandler`（或对应类）的入口处添加日志：
   ```java
   Log.d("ManualSelect", "功能开关=" + ConfigManager.getInstance().getBoolean("feature.manual_select", false));
   ```
2. 编译运行后，观察 Logcat 输出。
3. 如果开关为 `false`，该 Handler 不应被触发（或触发后直接返回不处理）。

### 多车厂配置

在吉利 Flavor 的 `assets/subsystem/geely_galaxy/` 目录下创建同名 `speech.properties`：

```properties
# 吉利保持开启
feature.manual_select=true
```

这样 E0YFL 关闭，吉利开启，代码完全共享。

---

## 常见错误分析

### 错误 A：修改配置后没有重新编译

**现象**：修改了 `assets/` 下的 properties 文件，但运行结果没变。

**纠正**：`assets/` 下的文件修改后，Android Studio 有时会缓存旧版本。需要执行 `Build > Clean Project` 或 `./gradlew clean` 后再编译。

### 错误 B：在错误的路径下创建配置文件

**现象**：在 `res/xml/` 下创建 `.properties` 文件，ConfigManager 扫描不到。

**纠正**：ConfigManager 使用 `AssetManager.list("subsystem")` 扫描，只能识别 `assets/subsystem/` 下的文件。`res/` 目录下的文件需要用 `Resources.openRawResource()` 访问。

### 错误 C：配置值类型错误

**现象**：`feature.multi_turn=1`（用数字代替布尔值），代码中用 `getBoolean()` 读取得到 `false`。

**纠正**：properties 中的布尔值必须严格使用 `true` 或 `false`（小写）。`1`、`yes`、`TRUE` 都会被 `Boolean.parseBoolean()` 解析为 `false`。
