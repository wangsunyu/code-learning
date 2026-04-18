# day-68 课后练习：状态模式

## 练习 1：新增"错误态"（必做）

在 day-68 示例代码的基础上，新增一个 `ErrorState`，要求如下：

1. `ErrorState` 实现 `SpeechState` 接口。
2. 处于 `ErrorState` 时：
   - 收到 `onStart`：打印"从错误恢复，重新进入空闲态"，然后切换到 `IdleState`，再由 `IdleState` 响应 `onStart`（即自动进入录音）。
   - 收到 `onStop` / `onComplete` / `onError`：打印"错误态忽略该事件"。
3. 修改 `ProcessingState` 的 `onError`：不再直接回到 `IdleState`，而是先进入 `ErrorState`，等待用户主动恢复。
4. 修改 `RecordingState` 的 `onError`：同样先进入 `ErrorState`。

### 提示

- `ErrorState.onStart()` 内部可以先 `ctx.setState(new IdleState())`，再调用 `ctx.start()`。
- 注意状态切换的日志打印顺序，确保 `[Context] 状态切换` 日志正确。

### 验收标准

运行主程序，按以下顺序触发事件，输出应包含：

```
=== 场景：处理出错后恢复 ===
[Context] 初始化完成，当前状态: IDLE
[IdleState] 收到开始事件，进入录音状态
[Context] 状态切换: IDLE → RECORDING
[RecordingState] 收到停止事件，进入处理状态
[Context] 状态切换: RECORDING → PROCESSING
[ProcessingState] 处理出错: 网络超时，进入错误态
[Context] 状态切换: PROCESSING → ERROR
[ErrorState] 从错误恢复，重新进入空闲态
[Context] 状态切换: ERROR → IDLE
[IdleState] 收到开始事件，进入录音状态
[Context] 状态切换: IDLE → RECORDING
...
```

---

## 练习 2：绘制状态转换图（必做）

根据你完成练习 1 后的代码，绘制一张状态转换图，包含以下 4 个状态：
- `IDLE`
- `RECORDING`
- `PROCESSING`
- `ERROR`

要求：
1. 用箭头标注事件（`start`, `stop`, `complete`, `error`）。
2. 标注每个状态下"无效事件"的处理方式（忽略 / 报错）。
3. 使用任意工具绘制（draw.io、ProcessOn、纸笔拍照均可），保存为图片或 PDF。

### 验收标准

- 图中包含全部 4 个状态。
- 每个状态的所有出边（状态转换）都标注了触发事件。
- 提交图片 + 一段文字说明："为什么把 ErrorState 设计为需要主动恢复，而不是自动回到 Idle？"

---

## 练习 3（选做）：用 HashMap 消除 instanceof 判断

假设你有一个需求：根据状态名称字符串（如 `"IDLE"`）创建对应的状态对象。请写一个 `StateFactory`：

1. 使用 `HashMap<String, Class<? extends SpeechState>>` 注册状态类。
2. 提供 `SpeechState createState(String name)` 方法，通过反射创建实例。
3. 如果名称不存在，返回 `IdleState` 作为默认状态。

### 提示

- `Class.forName()` 或 `map.get(name).getDeclaredConstructor().newInstance()`。
- 注意处理 `ReflectiveOperationException`。

### 验收标准

```java
StateFactory factory = new StateFactory();
factory.register("IDLE", IdleState.class);
factory.register("RECORDING", RecordingState.class);

SpeechState state = factory.createState("RECORDING");
System.out.println(state.getStateName()); // 输出 RECORDING
```
