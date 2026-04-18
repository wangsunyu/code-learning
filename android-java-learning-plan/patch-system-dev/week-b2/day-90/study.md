# day-90（周末项目）：追踪一条完整语音交互日志

## 学习目标

1. 能在 aiuiassistant2.0 的关键类和方法中添加日志，覆盖从"点击麦克风"到"结果显示"的完整链路。
2. 能根据 Logcat 输出，逐条标注每个日志对应的类名、方法名和业务阶段。
3. 能识别日志中的异常路径（如错误、取消、超时），并说明状态转换原因。

## 前置知识

- day-85 ~ day-86 语音交互 6 阶段：理解唤醒 → 录音 → 识别 → 语义分发 → 业务处理 → 结果展示的完整流程（Week B2）
- day-87 ISpeechState 七态：理解状态转换图（Week B2）
- day-88 Filter/Handler 工厂：理解配置驱动的业务处理（Week B2）
- day-89 AIDL 三层模式：理解跨进程调用的模块边界（Week B2）

## 项目文档导读

| 文档路径 | 内容摘要 |
|---------|---------|
| `analysis-docs/20-callchains/21-voice-main-flow.md` | 6 阶段语音交互主流程 |
| `analysis-docs/20-callchains/22-state-and-handle-chain.md` | 状态机 + Filter/Handler 链 |
| `analysis-docs/24-handleblackboard-and-data-flow.md` | HandleBlackboard 数据流 |

## 核心概念讲解

### 1. 为什么需要追踪完整日志

语音交互链路涉及十几个类、跨进程调用、状态转换、异步回调。当出现问题（如"点击麦克风没反应"、"识别结果不展示"）时，仅凭代码阅读很难定位根因。

**日志追踪的价值**：
1. **验证流程**：确认每个阶段是否按预期执行。
2. **定位断点**：找到链路中断的位置（如录音初始化失败、Filter 未匹配）。
3. **性能分析**：测量每个阶段的耗时（如录音初始化用了多久、识别耗时多久）。
4. **问题复现**：保存日志供后续分析，避免问题无法复现。

---

### 2. 需要添加日志的关键位置

根据 day-85 ~ day-89 的知识，以下是必须添加日志的位置：

#### 2.1 状态机层（State Machine）

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechIdleState.java
public class SpeechIdleState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        Log.d("VoiceTrace", "[State] SpeechIdleState.onEnter() - 进入空闲态");
        // ...
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        Log.d("VoiceTrace", "[State] SpeechIdleState.onWakeup() - 收到唤醒事件");
        // ...
    }
}
```

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechRecordingInitState.java
public class SpeechRecordingInitState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        Log.d("VoiceTrace", "[State] SpeechRecordingInitState.onEnter() - 进入录音初始化态");
        // ...
    }
}
```

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechRecordingState.java
public class SpeechRecordingState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        Log.d("VoiceTrace", "[State] SpeechRecordingState.onEnter() - 进入录音态");
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        Log.d("VoiceTrace", "[State] SpeechRecordingState.onStopRecording() - 停止录音，进入识别态");
    }
}
```

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechRecognizingState.java
public class SpeechRecognizingState implements ISpeechState {
    @Override
    public void onResult(SpeechContext ctx, RecognizeResult result) {
        if (result.isFinal()) {
            Log.d("VoiceTrace", "[State] SpeechRecognizingState.onResult() - 收到最终结果: " + result.getText());
        } else {
            Log.d("VoiceTrace", "[State] SpeechRecognizingState.onResult() - 收到临时结果: " + result.getText());
        }
    }
}
```

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechDispatchingState.java
public class SpeechDispatchingState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        Log.d("VoiceTrace", "[State] SpeechDispatchingState.onEnter() - 进入语义分发态");
    }
}
```

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechProcessingState.java
public class SpeechProcessingState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        Log.d("VoiceTrace", "[State] SpeechProcessingState.onEnter() - 进入业务处理态");
    }
}
```

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechResultDisplayState.java
public class SpeechResultDisplayState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        Log.d("VoiceTrace", "[State] SpeechResultDisplayState.onEnter() - 进入结果展示态");
    }
}
```

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechErrorState.java
public class SpeechErrorState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        Log.d("VoiceTrace", "[State] SpeechErrorState.onEnter() - 进入错误态, errorCode="
            + HandleBlackboard.getInt("error_code", -1));
    }
}
```

```java
// 源码位置: speechbusiness/src/main/java/.../state/SpeechCancelState.java
public class SpeechCancelState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        Log.d("VoiceTrace", "[State] SpeechCancelState.onEnter() - 进入取消态");
    }
}
```

#### 2.2 AIDL 跨进程调用层

```java
// 源码位置: speechbusiness/src/main/java/.../service/SpeechServiceConnection.java
public class SpeechServiceConnection implements ServiceConnection {
    @Override
    public void onServiceConnected(ComponentName name, IBinder service) {
        Log.d("VoiceTrace", "[AIDL] SpeechServiceConnection.onServiceConnected() - 连接 SpeechService");
    }

    @Override
    public void onServiceDisconnected(ComponentName name) {
        Log.d("VoiceTrace", "[AIDL] SpeechServiceConnection.onServiceDisconnected() - 断开 SpeechService");
    }
}
```

```java
// 源码位置: speechservice/src/main/java/.../SpeechService.java（独立进程）
public class SpeechService extends Service {
    @Override
    public void onCreate() {
        Log.d("VoiceTrace", "[AIDL] SpeechService.onCreate() - SpeechService 进程启动, PID=" + Process.myPid());
    }

    @Override
    public IBinder onBind(Intent intent) {
        Log.d("VoiceTrace", "[AIDL] SpeechService.onBind() - 客户端绑定");
        return binder;
    }
}
```

#### 2.3 Filter/Handler 层

```java
// 源码位置: speechbusiness/src/main/java/.../factory/RecognizeFilterFactory.java
public class RecognizeFilterFactory {
    public static RecognizeFilter getFilter(String domain) {
        RecognizeFilter filter = filterCache.get(domain);
        Log.d("VoiceTrace", "[Filter] RecognizeFilterFactory.getFilter() - domain=" + domain
            + ", found=" + (filter != null));
        return filter;
    }
}
```

```java
// 源码位置: speechbusiness/src/main/java/.../factory/ResultHandlerFactory.java
public class ResultHandlerFactory {
    public static ResultHandler getHandler(String domain) {
        ResultHandler handler = handlerCache.get(domain);
        Log.d("VoiceTrace", "[Handler] ResultHandlerFactory.getHandler() - domain=" + domain
            + ", found=" + (handler != null));
        return handler;
    }
}
```

```java
// 源码位置: speechbusiness/src/main/java/.../handle/ResultHandler.java
public abstract class ResultHandler {
    public final void handle(HandleBlackboard blackboard) {
        Log.d("VoiceTrace", "[Handler] ResultHandler.handle() - 开始执行 Handler, class=" + getClass().getSimpleName());
        onInit(blackboard);
        boolean legal = onFilterResult(blackboard);
        if (legal) {
            onHandleFilterResultLegal(blackboard);
        }
        onFinally(blackboard);
        Log.d("VoiceTrace", "[Handler] ResultHandler.handle() - Handler 执行完成");
    }
}
```

#### 2.4 HandleBlackboard 层

```java
// 源码位置: speechbusiness/src/main/java/.../data/HandleBlackboard.java
public class HandleBlackboard {
    public static void putString(String key, String value) {
        Log.d("VoiceTrace", "[Blackboard] HandleBlackboard.putString() - key=" + key + ", value=" + value);
        blackboard.put(key, value);
    }

    public static String getString(String key) {
        String value = (String) blackboard.get(key);
        Log.d("VoiceTrace", "[Blackboard] HandleBlackboard.getString() - key=" + key + ", value=" + value);
        return value;
    }

    public static void clear() {
        Log.d("VoiceTrace", "[Blackboard] HandleBlackboard.clear() - 清空数据黑板");
        blackboard.clear();
    }
}
```

#### 2.5 HMI 通信层

```java
// 源码位置: speechbusiness/src/main/java/.../hmi/HmiSdkBridge.java
public class HmiSdkBridge {
    public void sendMessage(int msgType, Bundle data) {
        Log.d("VoiceTrace", "[HMI] HmiSdkBridge.sendMessage() - msgType=" + msgType
            + ", data=" + (data != null ? data.toString() : "null"));
        // ...
    }
}
```

---

### 3. 日志标注模板

收集 Logcat 后，用以下模板逐条标注：

| # | 时间戳 | 标签 | 日志内容 | 类名 | 方法名 | 业务阶段 | 备注 |
|---|--------|------|---------|------|--------|---------|------|
| 1 | 10:23:01.234 | VoiceTrace | [State] SpeechIdleState.onEnter() | SpeechIdleState | onEnter | 空闲态 | 交互开始 |
| 2 | 10:23:02.456 | VoiceTrace | [State] SpeechIdleState.onWakeup() | SpeechIdleState | onWakeup | 唤醒 | 用户说唤醒词 |
| 3 | 10:23:02.457 | VoiceTrace | [State] SpeechRecordingInitState.onEnter() | SpeechRecordingInitState | onEnter | 录音初始化 | - |
| ... | ... | ... | ... | ... | ... | ... | ... |

---

### 4. 与 iOS / 前端架构的对比

| 维度 | Android (aiuiassistant2.0) | iOS (SiriKit) | Web (Web Speech API) |
|------|---------------------------|---------------|---------------------|
| 日志系统 | Logcat + 自定义标签 | os_log + NSLog | Browser DevTools Console |
| 跨进程日志 | 需要过滤不同 PID | XPC 日志由系统管理 | 无跨进程（单进程） |
| 状态机日志 | 手动在每个状态类中添加 | 系统内部状态不透明 | 手动在状态机中添加 |
| 链路追踪 | 自定义日志标签串联 | Instruments Time Profiler | Chrome DevTools Performance |
| 日志持久化 | 需要 adb logcat -d 导出 | 通过 Console App 查看 | 刷新页面后丢失 |

---

## 完整代码示例

由于 day-90 是项目实践，没有独立的命令行示例。以下是一个**日志分析工具类**，可用于整理 Logcat 输出。

### `examples/LogAnalyzer.java`

```java
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 简单的日志分析工具：解析 VoiceTrace 标签的日志。
 *
 * 编译与运行：
 *   javac LogAnalyzer.java
 *   java LogAnalyzer < logcat.txt
 */
public class LogAnalyzer {

    // 匹配格式: MM-DD HH:MM:SS.mmm D/Tag( PID): [Label] Class.method() - message
    private static final Pattern LOG_PATTERN = Pattern.compile(
        "\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{3} \\w/\\w+\\(\\s*\\d+\\): (.*)"
    );

    static class LogEntry {
        String rawLine;
        String label;      // [State], [AIDL], [Filter], [Handler], [Blackboard], [HMI]
        String className;
        String methodName;
        String message;
        String stage;      // 业务阶段

        LogEntry(String rawLine, String label, String className, String methodName, String message) {
            this.rawLine = rawLine;
            this.label = label;
            this.className = className;
            this.methodName = methodName;
            this.message = message;
            this.stage = inferStage(label, className);
        }

        private String inferStage(String label, String className) {
            if (className.contains("Idle")) return "空闲态";
            if (className.contains("RecordingInit")) return "录音初始化";
            if (className.contains("Recording")) return "录音中";
            if (className.contains("Recognizing")) return "识别中";
            if (className.contains("Dispatching")) return "语义分发";
            if (className.contains("Processing")) return "业务处理";
            if (className.contains("ResultDisplay")) return "结果展示";
            if (className.contains("Error")) return "错误处理";
            if (className.contains("Cancel")) return "取消处理";
            if (label.equals("[AIDL]")) return "跨进程通信";
            if (label.equals("[Filter]")) return "Filter匹配";
            if (label.equals("[Handler]")) return "Handler执行";
            if (label.equals("[Blackboard]")) return "数据黑板";
            if (label.equals("[HMI]")) return "HMI通信";
            return "未知";
        }
    }

    public static void main(String[] args) throws Exception {
        List<LogEntry> entries = new ArrayList<>();

        // 从标准输入读取日志（可通过管道传入 logcat 文件）
        java.io.BufferedReader reader = new java.io.BufferedReader(
            new java.io.InputStreamReader(System.in)
        );

        String line;
        while ((line = reader.readLine()) != null) {
            if (!line.contains("VoiceTrace")) continue;

            // 解析标签
            String label = extractLabel(line);
            String className = extractClassName(line);
            String methodName = extractMethodName(line);
            String message = extractMessage(line);

            entries.add(new LogEntry(line, label, className, methodName, message));
        }

        // 输出分析结果
        System.out.println("=== 语音交互链路日志分析 ===\n");
        System.out.printf("%-4s %-12s %-20s %-25s %-15s %s%n",
            "#", "标签", "类名", "方法名", "业务阶段", "日志内容");
        System.out.println("-".repeat(120));

        int index = 1;
        for (LogEntry entry : entries) {
            System.out.printf("%-4d %-12s %-20s %-25s %-15s %s%n",
                index++,
                entry.label,
                truncate(entry.className, 20),
                truncate(entry.methodName, 25),
                entry.stage,
                truncate(entry.message, 40)
            );
        }

        System.out.println("\n=== 统计 ===");
        System.out.println("总日志条数: " + entries.size());

        // 按阶段统计
        java.util.Map<String, Integer> stageCount = new java.util.HashMap<>();
        for (LogEntry entry : entries) {
            stageCount.merge(entry.stage, 1, Integer::sum);
        }
        System.out.println("\n按阶段分布:");
        stageCount.entrySet().stream()
            .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
            .forEach(e -> System.out.println("  " + e.getKey() + ": " + e.getValue() + " 条"));
    }

    private static String extractLabel(String line) {
        int start = line.indexOf('[');
        int end = line.indexOf(']', start);
        return (start >= 0 && end > start) ? line.substring(start, end + 1) : "";
    }

    private static String extractClassName(String line) {
        // 匹配 "ClassName.methodName()"
        Pattern p = Pattern.compile("([A-Za-z0-9_]+)\\.([A-Za-z0-9_]+)\\(");
        Matcher m = p.matcher(line);
        return m.find() ? m.group(1) : "";
    }

    private static String extractMethodName(String line) {
        Pattern p = Pattern.compile("([A-Za-z0-9_]+)\\.([A-Za-z0-9_]+)\\(");
        Matcher m = p.matcher(line);
        return m.find() ? m.group(2) + "()" : "";
    }

    private static String extractMessage(String line) {
        int dash = line.indexOf(" - ");
        return dash >= 0 ? line.substring(dash + 3) : line;
    }

    private static String truncate(String s, int maxLen) {
        if (s.length() <= maxLen) return s;
        return s.substring(0, maxLen - 3) + "...";
    }
}
```

### 使用方式

```bash
# 1. 在 Android 设备上执行语音交互
# 2. 导出 Logcat
adb logcat -d -s VoiceTrace:D > logcat.txt

# 3. 用分析工具解析
cd examples
javac LogAnalyzer.java
cat logcat.txt | java LogAnalyzer
```

---

## 常见错误

### 错误 1：日志标签不统一，导致过滤困难

```java
// 错误：不同类用了不同的标签
Log.d("StateMachine", "...");      // 状态机用 StateMachine
Log.d("AIDL", "...");              // AIDL 用 AIDL
Log.d("FilterFactory", "...");     // 工厂用 FilterFactory
```

**原因**：Logcat 过滤时需要同时关注多个标签，容易遗漏。

**修正**：统一使用 `"VoiceTrace"` 标签，通过日志内容的前缀区分类型（`[State]`, `[AIDL]`, `[Filter]` 等）。

### 错误 2：日志中没有包含关键变量值

```java
// 错误：日志内容太简单
Log.d("VoiceTrace", "[State] onEnter");  // 不知道进入了哪个状态！
```

**原因**：排查问题时需要知道具体的类名、方法名、参数值。

**修正**：日志中包含类名、方法名和关键变量。

```java
Log.d("VoiceTrace", "[State] " + getClass().getSimpleName() + ".onEnter() - 进入状态");
```

### 错误 3：在 AIDL 回调中直接打印日志，没有标注进程

```java
// 错误：不知道日志来自哪个进程
Log.d("VoiceTrace", "[AIDL] onResult()");
```

**原因**：App 进程和 SpeechService 进程都会打印日志，混淆后难以区分。

**修正**：在日志中包含进程名或 PID。

```java
Log.d("VoiceTrace", "[AIDL] onResult() - PID=" + Process.myPid()
    + ", 进程=" + getApplicationInfo().processName);
```

---

## 今日作业

请完成 [exercises.md](./exercises.md) 中的练习题。
