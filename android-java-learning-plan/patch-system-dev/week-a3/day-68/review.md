# day-68 习题参考答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| ErrorState 正确实现 | 30% | 实现 SpeechState 接口，onStart 能恢复并继续流转 |
| 状态切换逻辑正确 | 30% | ProcessingState/RecordingState 出错时进入 ErrorState，而非直接 IDLE |
| 状态转换图完整 | 20% | 4 个状态齐全，事件标注清晰，无效事件有说明 |
| 代码规范 | 10% | 命名规范，有适当注释，无编译错误 |
| 设计合理性说明 | 10% | 能解释 ErrorState 需要主动恢复的原因 |

---

## 参考答案：练习 1

### 新增 `ErrorState.java`

```java
package state;

public class ErrorState implements SpeechState {

    @Override
    public void onStart(SpeechContext ctx) {
        System.out.println("[ErrorState] 从错误恢复，重新进入空闲态");
        ctx.setState(new IdleState());
        ctx.start(); // 恢复到空闲后自动开始新的交互
    }

    @Override
    public void onStop(SpeechContext ctx) {
        System.out.println("[ErrorState] 错误态忽略停止事件");
    }

    @Override
    public void onComplete(SpeechContext ctx, String result) {
        System.out.println("[ErrorState] 错误态忽略完成事件");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[ErrorState] 错误态忽略错误事件");
    }

    @Override
    public String getStateName() {
        return "ERROR";
    }
}
```

### 修改 `ProcessingState.java`

```java
    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[ProcessingState] 处理出错: " + errorMsg + "，进入错误态");
        ctx.setState(new ErrorState());
    }
```

### 修改 `RecordingState.java`

```java
    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[RecordingState] 录音出错: " + errorMsg + "，进入错误态");
        ctx.setState(new ErrorState());
    }
```

### 主程序验证片段

```java
public class VoiceAssistantStateMachine {
    public static void main(String[] args) {
        SpeechContext context = new SpeechContext();

        System.out.println("\n=== 场景：处理出错后恢复 ===");
        context.start();                          // IDLE → RECORDING
        context.stop();                           // RECORDING → PROCESSING
        context.error("网络超时");                  // PROCESSING → ERROR
        context.start();                          // ERROR → IDLE → RECORDING
        context.stop();                           // RECORDING → PROCESSING
        context.complete("已恢复");                 // PROCESSING → IDLE

        System.out.println("\n=== 最终状态: " + context.getCurrentState().getStateName() + " ===");
    }
}
```

---

## 参考答案：练习 2

### 状态转换图（文字描述版）

```
                    start
            ┌──────────────────┐
            │                  ▼
         ┌─────┐           ┌─────────┐
         │IDLE │           │RECORDING│
         └──┬──┘           └────┬────┘
            │                   │ stop
      error │                   ▼
      (忽略)│              ┌─────────┐
            │              │PROCESSING│
            │              └────┬────┘
            │                   │ complete / stop
            │                   ▼
            │              ┌─────────┐
            │              │  IDLE   │
            │              └─────────┘
            │
            │    error (来自 Recording/Processing)
            │    ──────────────────────────────►
            │                                  │
            │                              ┌───────┐
            └──────────────────────────────│ ERROR │
                 start (恢复)              └───┬───┘
                                              │
                                              │ start
                                              ▼
                                           ┌─────────┐
                                           │RECORDING│
                                           └─────────┘
```

### 设计说明

**为什么 ErrorState 需要主动恢复，而不是自动回到 Idle？**

1. **用户知情权**：车载场景下，错误（如网络断开、麦克风故障）需要明确告知用户。如果自动恢复，用户可能不知道刚才发生了错误。
2. **防止错误循环**：如果错误是持续性的（如网络一直不通），自动恢复会导致"录音 → 出错 → 恢复 → 录音 → 出错"的无限循环。
3. **符合真实项目设计**：aiuiassistant2.0 的 `SpeechErrorState` 会展示错误提示 UI，等待用户点击"重试"或"取消"后才切换状态。

---

## 参考答案：练习 3（选做）

```java
package state;

import java.util.HashMap;
import java.util.Map;

public class StateFactory {
    private final Map<String, Class<? extends SpeechState>> registry = new HashMap<>();

    public void register(String name, Class<? extends SpeechState> clazz) {
        registry.put(name, clazz);
    }

    public SpeechState createState(String name) {
        Class<? extends SpeechState> clazz = registry.get(name);
        if (clazz == null) {
            System.out.println("[StateFactory] 未知状态: " + name + "，返回默认 IdleState");
            return new IdleState();
        }
        try {
            return clazz.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("创建状态实例失败: " + name, e);
        }
    }
}
```

---

## 常见错误提醒

1. **ErrorState.onStart 中忘记调用 `ctx.start()`**
   - 错误现象：恢复后停留在 Idle，没有自动进入录音。
   - 原因：切换到 IdleState 只是改变了状态，不会自动触发事件。需要显式调用 `ctx.start()` 让新的 IdleState 响应。

2. **直接在 onError 中 `new ErrorState()` 但不调用 `ctx.setState()`**
   - 错误现象：日志显示"进入错误态"，但后续事件仍被旧状态处理。
   - 原因：只创建了对象，没有让 Context 持有它。

3. **ErrorState 的 onStart 中先 `ctx.start()` 再 `ctx.setState(new IdleState())`**
   - 错误现象：调用的是 ErrorState 的 start（自己），造成无限递归或逻辑错误。
   - 原因：必须先切换状态，再让新状态响应事件。

4. **状态转换图遗漏"无效事件"**
   - 如 IdleState 收到 `onStop` 应该标注为"忽略"，而不是不画这条边。

5. **练习 3 中反射异常未处理**
   - `getDeclaredConstructor().newInstance()` 会抛出 `ReflectiveOperationException`，必须用 try-catch 包裹或继续抛出。
