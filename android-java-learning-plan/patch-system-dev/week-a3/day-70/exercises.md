# day-70 课后练习：工厂模式 + 反射

## 练习 1：新增"错误态"并通过配置注册（必做）

在 day-70 示例代码的基础上，完成以下任务：

1. 新建 `state/ErrorState.java`，实现 `SpeechState` 接口：
   - `getStateName()` 返回 `"ERROR"`
   - `onStart()` 打印 `"[ErrorState] 错误恢复中..."`
   - `onStop()` 打印 `"[ErrorState] 忽略停止"`
2. 修改 `config/states.properties`，添加一行：`ERROR=state.ErrorState`
3. 在 `FactoryApp.java` 中测试创建 `ErrorState` 并调用其方法。
4. **不修改 `StateFactory.java` 的任何代码**，验证新增状态是否可用。

### 提示

- 这是配置驱动的核心优势：新增类 + 改配置 = 扩展完成，无需改框架代码。
- 注意 `ErrorState` 必须有无参构造方法。

### 验收标准

运行主程序，输出应包含：

```
[Factory] 注册状态: ERROR -> state.ErrorState
...
创建成功: ERROR
[ErrorState] 错误恢复中...
```

---

## 练习 2：实现 Handler 工厂（必做）

模仿 `StateFactory`，实现一个 `HandlerFactory`，用于创建结果处理器：

1. 新建接口 `handler/ResultHandler.java`：
   - 方法 `void handle(String result)`
   - 方法 `String getHandlerName()`
2. 新建两个实现类：
   - `handler/NavigationHandler.java`：`handle` 打印 `"[Nav] 导航到: " + result`
   - `handler/MusicHandler.java`：`handle` 打印 `"[Music] 播放歌曲: " + result`
3. 新建 `factory/HandlerFactory.java`：
   - 从 `config/handlers.properties` 加载配置
   - 提供 `ResultHandler createHandler(String name)` 方法
4. 新建 `config/handlers.properties`：
   ```properties
   navigation=handler.NavigationHandler
   music=handler.MusicHandler
   ```
5. 在 `FactoryApp.java` 中测试创建两个 Handler 并调用 `handle()`。

### 提示

- `HandlerFactory` 的代码结构与 `StateFactory` 几乎相同，注意替换类型名。
- 同样遵循"新增 Handler 不需要改工厂代码"的原则。

### 验收标准

```
[Factory] 注册 Handler: navigation -> handler.NavigationHandler
[Factory] 注册 Handler: music -> handler.MusicHandler

[Nav] 导航到: 天安门
[Music] 播放歌曲: 青花瓷
```

---

## 练习 3（选做）：带缓存的工厂（单例模式结合）

修改 `StateFactory`，使其创建的实例可以被缓存复用：

1. 新增 `Map<String, SpeechState> instanceCache`。
2. 当 `createState(name)` 被调用时：
   - 如果缓存中已有该名称的实例，直接返回缓存的实例。
   - 如果没有，反射创建新实例，放入缓存，再返回。
3. 新增 `clearCache()` 方法，清空缓存。
4. 思考并回答：什么情况下应该缓存（单例），什么情况下不应该（每次新建）？

### 提示

- aiuiassistant2.0 的 `ResultHandlerFactory` 实际使用了缓存，因为 Handler 通常是无状态的，可以复用。
- 如果状态类内部有成员变量（如当前音量、录音时长），则不应缓存，否则状态会互相污染。

### 验收标准

```java
SpeechState s1 = StateFactory.createState("IDLE");
SpeechState s2 = StateFactory.createState("IDLE");
System.out.println(s1 == s2); // 输出 true（同一个实例）

StateFactory.clearCache();
SpeechState s3 = StateFactory.createState("IDLE");
System.out.println(s1 == s3); // 输出 false（重新创建）
```
