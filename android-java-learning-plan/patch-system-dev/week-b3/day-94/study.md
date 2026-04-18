# day-94: 二次交互与多轮对话 —— ManualSelectHandler 和 SpeechContinueState 机制

## 学习目标

1. 理解 **ManualSelectHandler** 的作用，能说明"列表选择"场景下二次交互的触发条件和处理流程。
2. 理解 **SpeechContinueState** 在多轮对话中的角色，能画出"主轮 → 续说态 → 结果处理"的状态转换图。
3. 能在真实项目中找到 ManualSelectHandler 和 SpeechContinueState 的源码，并标注关键方法。

## 前置知识

- **Week A3 (day-68)**：状态机模式。SpeechContinueState 是 ISpeechState 七态之一。
- **Week A3 (day-69)**：模板方法模式。ManualSelectHandler 继承自 Handler 基类。
- **Week B2 (day-87)**：ISpeechState 七态对比。你需要知道 Idle、Listening、Processing、Speaking 等状态的转换关系。
- **Week B2 (day-88)**：Filter/Handler 链。ManualSelectHandler 是 Handler 链中的一个特化节点。

## 项目文档导读

| 文档路径 | 核心内容 | 今日阅读重点 |
|---------|---------|-------------|
| `analysis-docs/25-mvw-wakeup-mechanism.md` | 唤醒与交互机制 | 第 3 节"多轮对话与续说"、第 4 节"列表选择与二次交互" |
| `analysis-docs/20-callchains/22-state-and-handle-chain.md` | Filter/Handler 调用链 | 第 5 节"ManualSelectHandler 的特殊处理" |
| `learn-docs/11-reference/design-patterns.md` | 设计模式参考 | "状态机在多轮对话中的应用" |

> 阅读建议：先通读 `25-mvw-wakeup-mechanism.md` 的"多轮对话"一节，理解为什么需要 SpeechContinueState；再阅读 `22-state-and-handle-chain.md` 中关于 ManualSelectHandler 的描述，对照源码验证。

## 核心概念讲解

### 1. 什么是二次交互和多轮对话

车载语音助手的典型交互场景：

**单轮对话**：一问一答，交互结束。
```
用户: "导航到天安门"
助手: "正在为您规划到天安门的路线"
[交互结束]
```

**多轮对话（列表选择场景）**：助手给出选项，用户继续选择。
```
用户: "播放周杰伦的歌"
助手: "找到以下歌曲：1. 稻香 2. 青花瓷 3. 晴天，请说第几个"
用户: "第二个"
助手: "正在播放青花瓷"
```

**多轮对话（信息补全场景）**：助手发现信息不足，引导用户补充。
```
用户: "导航"
助手: "请问您要去哪里？"
用户: "天安门"
助手: "正在为您规划到天安门的路线"
```

### 2. ManualSelectHandler：列表选择的二次交互

当语音助手返回一个列表（如歌曲列表、联系人列表）时，需要进入"等待用户选择"的状态。ManualSelectHandler 负责处理这个场景。

```
┌─────────────────────────────────────────────────────────────┐
│                    ManualSelectHandler                       │
│  ┌──────────────────────────────────────────────────────┐   │
│  │  1. onInit()                                         │   │
│  │     └── 保存列表数据到 HandleBlackboard               │   │
│  ├──────────────────────────────────────────────────────┤   │
│  │  2. onFilterResult()                                 │   │
│  │     └── 判断当前是否是"选择指令"（如"第一个"、"第二个"）│   │
│  ├──────────────────────────────────────────────────────┤   │
│  │  3. onHandleFilterResultLegal()                      │   │
│  │     └── 如果是选择指令：提取序号，执行对应操作         │   │
│  │     └── 如果不是选择指令：忽略，交给其他 Handler       │   │
│  ├──────────────────────────────────────────────────────┤   │
│  │  4. onFinally()                                      │   │
│  │     └── 清理临时状态                                  │   │
│  └──────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────┘
```

**关键设计**：ManualSelectHandler 的 `onFilterResult()` 不是匹配原始语义，而是匹配"选择语义"（如"第X个"、"第一个"、"最后一个"）。这让它能在多轮对话中"拦截"用户的选择指令。

### 3. SpeechContinueState：续说态

在多轮对话中，主轮处理完后，系统需要进入一种特殊状态：保持唤醒，等待用户的下一条指令。这就是 **SpeechContinueState**（续说态）。

```
┌──────────┐    用户说: "播放周杰伦的歌"    ┌──────────────┐
│  IDLE    │ ──────────────────────────────→ │  LISTENING   │
└──────────┘                                 └──────────────┘
                                                   │
                                                   ▼ 识别完成
                                             ┌──────────────┐
                                             │  PROCESSING  │
                                             └──────────────┘
                                                   │
                                                   ▼ Handler 处理
                                             ┌──────────────┐
                                             │   SPEAKING   │ ← 播报列表
                                             └──────────────┘
                                                   │
                                                   ▼ 播报完成，进入续说态
                                             ┌──────────────┐
                                             │   CONTINUE   │ ← SpeechContinueState
                                             └──────────────┘
                                                   │
                          用户说: "第二个"         │
                          ┌────────────────────────┘
                          ▼
                    ┌──────────────┐
                    │  LISTENING   │
                    └──────────────┘
                          │
                          ▼
                    ┌──────────────┐
                    │  PROCESSING  │ ← ManualSelectHandler 处理
                    └──────────────┘
                          │
                          ▼
                    ┌──────────────┐
                    │   SPEAKING   │ ← 播报结果
                    └──────────────┘
                          │
                          ▼
                    ┌──────────┐
                    │   IDLE   │ ← 回到空闲态
                    └──────────┘
```

**SpeechContinueState 的职责**：

1. **保持唤醒**：不关闭麦克风，用户无需再次说唤醒词。
2. **设置超时**：如果用户在 N 秒内没有说话，自动回到 IDLE。
3. **标记上下文**：让 Filter/Handler 知道当前处于"续说"上下文，可以处理特殊的指令（如"第一个"）。

### 4. 上下文传递：HandleBlackboard 的角色

在多轮对话中，第一轮产生的数据（如歌曲列表）需要传递给第二轮使用。这是通过 `HandleBlackboard` 实现的：

```java
// 第一轮：MusicHandler 处理
protected void onHandleFilterResultLegal(NlpResult result, HandleBlackboard board) {
    List<Song> songs = querySongs(result.getSlotValue("artist"));

    // 将列表数据写入 blackboard，供后续轮次使用
    board.putObject("song_list", songs);
    board.putString("interaction_mode", "manual_select"); // 标记进入列表选择模式
    board.putString("tts_text", "找到以下歌曲：1. 稻香 2. 青花瓷 3. 晴天，请说第几个");
}

// 第二轮：ManualSelectHandler 处理
protected void onHandleFilterResultLegal(NlpResult result, HandleBlackboard board) {
    // 从 blackboard 读取第一轮的列表数据
    List<Song> songs = (List<Song>) board.getObject("song_list");

    // 解析用户说的序号
    int index = parseIndex(result.getRawText()); // "第二个" → 1

    if (songs != null && index >= 0 && index < songs.size()) {
        Song selected = songs.get(index);
        board.putString("action", "play_song");
        board.putString("song_id", selected.getId());
        board.putString("tts_text", "正在播放" + selected.getName());
    }
}
```

### 「项目源码对照」

#### 对照 1：ManualSelectHandler

源码位置：`speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/handler/ManualSelectHandler.java`

```java
package com.iflytek.aiui.assistant.speech.handler;

import com.iflytek.aiui.assistant.nlp.NlpResult;
import com.iflytek.aiui.assistant.speech.HandleBlackboard;

/**
 * 手动选择处理器
 * 处理列表选择场景下的二次交互指令，如"第一个"、"第二个"、"最后一个"
 */
public class ManualSelectHandler extends ResultHandler {

    private static final String TAG = "ManualSelectHandler";

    // 选择指令的正则模式
    private static final Pattern INDEX_PATTERN = Pattern.compile("第(一|二|三|四|五|1|2|3|4|5|首|个)");
    private static final Pattern LAST_PATTERN = Pattern.compile("最后(一|个|首)");

    @Override
    protected void onInit(NlpResult result, HandleBlackboard board) {
        Log.d(TAG, "初始化手动选择处理");
    }

    @Override
    protected boolean onFilterResult(NlpResult result) {
        // 关键：只有在"续说态上下文"中才匹配
        String mode = board.getString("interaction_mode");
        if (!"manual_select".equals(mode)) {
            return false; // 不在列表选择模式，忽略
        }

        String text = result.getRawText();
        // 匹配选择指令
        return INDEX_PATTERN.matcher(text).find() || LAST_PATTERN.matcher(text).find();
    }

    @Override
    protected void onHandleFilterResultLegal(NlpResult result, HandleBlackboard board) {
        String text = result.getRawText();
        int index = parseSelectIndex(text);

        // 从 blackboard 获取上一轮保存的列表
        List<?> itemList = (List<?>) board.getObject("select_item_list");
        if (itemList == null || itemList.isEmpty()) {
            Log.w(TAG, "列表数据为空");
            board.putString("tts_text", "抱歉，没有找到可选项");
            return;
        }

        if (index < 0 || index >= itemList.size()) {
            board.putString("tts_text", "请说有效的序号");
            return;
        }

        // 执行选择
        Object selected = itemList.get(index);
        board.putString("selected_index", String.valueOf(index));
        board.putObject("selected_item", selected);
        board.putString("action", "execute_select");
        board.putString("tts_text", "好的");

        // 清除选择模式标记，防止下一轮继续被拦截
        board.putString("interaction_mode", "normal");

        Log.i(TAG, "用户选择了第 " + (index + 1) + " 项");
    }

    /**
     * 解析选择序号
     * @param text 如"第二个"、"第2个"、"第二首"
     * @return 0-based 索引
     */
    private int parseSelectIndex(String text) {
        if (LAST_PATTERN.matcher(text).find()) {
            return -1; // 特殊标记：最后一个
        }
        Matcher matcher = INDEX_PATTERN.matcher(text);
        if (matcher.find()) {
            String num = matcher.group(1);
            switch (num) {
                case "一": case "1": case "首": case "个": return 0;
                case "二": case "2": return 1;
                case "三": case "3": return 2;
                case "四": case "4": return 3;
                case "五": case "5": return 4;
            }
        }
        return -1;
    }

    @Override
    protected void onFinally(NlpResult result, HandleBlackboard board) {
        Log.d(TAG, "手动选择处理完成");
    }
}
```

#### 对照 2：SpeechContinueState

源码位置：`speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/state/SpeechContinueState.java`

```java
package com.iflytek.aiui.assistant.speech.state;

/**
 * 续说状态
 * 多轮对话中，主轮播报完成后进入此状态，保持唤醒等待用户下一条指令
 */
public class SpeechContinueState implements ISpeechState {

    private static final String TAG = "SpeechContinueState";
    private static final long CONTINUE_TIMEOUT_MS = 10000; // 10秒超时

    private Handler mTimeoutHandler;
    private Runnable mTimeoutRunnable;

    @Override
    public void enter(SpeechStateContext context) {
        Log.d(TAG, "进入续说态");

        // 1. 保持唤醒（不关闭麦克风）
        context.getWakeupEngine().setKeepAlive(true);

        // 2. 设置超时：N 秒内用户无输入，自动回到 IDLE
        mTimeoutHandler = new Handler(Looper.getMainLooper());
        mTimeoutRunnable = () -> {
            Log.d(TAG, "续说超时，回到空闲态");
            context.getTtsEngine().speak(""); // 可选：提示超时
            context.transitionTo(new IdleState());
        };
        mTimeoutHandler.postDelayed(mTimeoutRunnable, CONTINUE_TIMEOUT_MS);

        // 3. 标记上下文
        context.getBlackboard().putString("state", "continue");

        // 4. 提示用户可以说下一条指令
        // 注意：有些场景不需要提示音，取决于配置
    }

    @Override
    public void onWakeup(SpeechStateContext context, String wakeupWord) {
        // 在续说态中收到唤醒词（或语音输入），转到录音态
        Log.d(TAG, "续说态收到输入，转到录音态");
        cancelTimeout();
        context.transitionTo(new ListeningState());
    }

    @Override
    public void onRecognizeResult(SpeechStateContext context, NlpResult result) {
        // 续说态通常不会直接收到识别结果，因为会先转到 Listening
        Log.w(TAG, "续说态意外收到识别结果");
    }

    @Override
    public void onTtsComplete(SpeechStateContext context) {
        // 已经在续说态了，TTS 完成是进入此状态的触发条件
    }

    @Override
    public void exit(SpeechStateContext context) {
        Log.d(TAG, "退出续说态");
        cancelTimeout();

        // 如果是因为用户说话了才退出，保持 keepAlive（ListeningState 会处理）
        // 如果是因为超时才退出，关闭唤醒
        if (!"user_input".equals(context.getBlackboard().getString("exit_reason"))) {
            context.getWakeupEngine().setKeepAlive(false);
        }
    }

    private void cancelTimeout() {
        if (mTimeoutHandler != null && mTimeoutRunnable != null) {
            mTimeoutHandler.removeCallbacks(mTimeoutRunnable);
        }
    }

    @Override
    public String getStateName() {
        return "CONTINUE";
    }
}
```

#### 对照 3：状态转换触发点

源码位置：`speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/state/SpeakingState.java`

```java
// SpeakingState 中，TTS 播报完成时的处理
@Override
public void onTtsComplete(SpeechStateContext context) {
    Log.d(TAG, "TTS 播报完成");

    // 检查是否需要进入续说态
    String interactionMode = context.getBlackboard().getString("interaction_mode");
    if ("manual_select".equals(interactionMode)) {
        // 需要等待用户选择，进入续说态
        Log.d(TAG, "进入续说态，等待用户选择");
        context.transitionTo(new SpeechContinueState());
    } else {
        // 普通场景，回到空闲态
        context.transitionTo(new IdleState());
    }
}
```

### 5. 与 Swift/JS 的架构层面对比

| 概念 | Android (aiuiassistant2.0) | Swift (iOS Siri) | JavaScript (Web 语音助手) | 差异说明 |
|------|---------------------------|-----------------|--------------------------|---------|
| 多轮对话状态 | `SpeechContinueState`（显式状态机） | `INIntent` + `IntentHandler`（框架隐式管理） | 会话上下文存储在服务端/内存 | Android 显式管理续说态；iOS 用 Intent 框架；Web 通常无状态机，靠会话 ID |
| 列表选择 | `ManualSelectHandler` + Blackboard | `INUIAddVoiceShortcutViewController` | 前端渲染列表 + 事件监听 | Android 用 Handler 拦截选择指令；Web 用 UI 事件 |
| 上下文传递 | `HandleBlackboard`（内存静态/单例） | `INIntentResponse` + 用户 Info | `sessionStorage` / Redux | Android 用内存黑板；iOS 用 Intent 响应；Web 用存储/状态管理 |
| 超时处理 | `Handler.postDelayed()` | `Timer` / `DispatchQueue` | `setTimeout()` | 机制类似，都是延迟任务 |

## 完整代码示例

### 示例 1：模拟多轮对话的最小 Demo

以下是一个独立的 Java 命令行项目，模拟"列表选择 + 续说态 + ManualSelectHandler"的完整流程：

```java
// examples/MultiTurnDialogDemo.java
package com.example.multiturn;

import java.util.*;

/**
 * 模拟 aiuiassistant2.0 的多轮对话机制
 * 包含：SpeechContinueState + ManualSelectHandler + HandleBlackboard
 */
public class MultiTurnDialogDemo {

    // ========== 状态机 ==========

    interface ISpeechState {
        void enter(StateContext ctx);
        void onInput(String text, StateContext ctx);
        void exit(StateContext ctx);
        String getStateName();
    }

    static class IdleState implements ISpeechState {
        public void enter(StateContext ctx) {
            System.out.println("[State] 进入 IDLE");
        }
        public void onInput(String text, StateContext ctx) {
            ctx.processText(text);
        }
        public void exit(StateContext ctx) {}
        public String getStateName() { return "IDLE"; }
    }

    static class SpeakingState implements ISpeechState {
        public void enter(StateContext ctx) {
            System.out.println("[State] 进入 SPEAKING: " + ctx.board.getString("tts_text"));
        }
        public void onInput(String text, StateContext ctx) {}
        public void exit(StateContext ctx) {}
        public String getStateName() { return "SPEAKING"; }
    }

    static class ContinueState implements ISpeechState {
        private Timer timeoutTimer;

        public void enter(StateContext ctx) {
            System.out.println("[State] 进入 CONTINUE（续说态，等待用户选择，10秒超时）");
            // 模拟超时
            timeoutTimer = new Timer();
            timeoutTimer.schedule(new TimerTask() {
                public void run() {
                    System.out.println("[State] 续说超时，回到 IDLE");
                    ctx.transitionTo(new IdleState());
                }
            }, 10000);
        }
        public void onInput(String text, StateContext ctx) {
            if (timeoutTimer != null) timeoutTimer.cancel();
            ctx.processText(text); // 继续处理用户输入
        }
        public void exit(StateContext ctx) {
            if (timeoutTimer != null) timeoutTimer.cancel();
        }
        public String getStateName() { return "CONTINUE"; }
    }

    // ========== 上下文 ==========

    static class StateContext {
        ISpeechState currentState;
        HandleBlackboard board = new HandleBlackboard();
        List<RecognizeFilter> filters = new ArrayList<>();
        Map<String, ResultHandler> handlers = new HashMap<>();

        StateContext() {
            // 注册 Filter
            filters.add(new MusicFilter());
            filters.add(new ManualSelectFilter());
            // 注册 Handler
            handlers.put("music", new MusicHandler());
            handlers.put("manual_select", new ManualSelectHandler());
        }

        void transitionTo(ISpeechState newState) {
            if (currentState != null) currentState.exit(this);
            currentState = newState;
            currentState.enter(this);
        }

        void processText(String text) {
            // 1. Filter 匹配
            String bizType = null;
            for (RecognizeFilter f : filters) {
                if (f.onFilter(text, board)) {
                    bizType = f.getBizType();
                    System.out.println("[Filter] " + f.getClass().getSimpleName() + " 匹配");
                    break;
                }
            }
            if (bizType == null) {
                System.out.println("[Filter] 无匹配");
                transitionTo(new IdleState());
                return;
            }

            // 2. Handler 处理
            ResultHandler h = handlers.get(bizType);
            if (h != null) {
                h.handle(text, board);
            }

            // 3. 判断下一步状态
            String mode = board.getString("interaction_mode");
            if ("manual_select".equals(mode)) {
                transitionTo(new SpeakingState());
                // 模拟 TTS 播报完成后进入续说态
                System.out.println("[TTS] 播报完成");
                transitionTo(new ContinueState());
            } else {
                transitionTo(new SpeakingState());
                System.out.println("[TTS] 播报完成");
                transitionTo(new IdleState());
            }
        }
    }

    // ========== Blackboard ==========

    static class HandleBlackboard {
        private Map<String, Object> data = new HashMap<>();
        public void putString(String key, String value) { data.put(key, value); }
        public String getString(String key) { return (String) data.get(key); }
        public void putObject(String key, Object value) { data.put(key, value); }
        public Object getObject(String key) { return data.get(key); }
    }

    // ========== Filter ==========

    interface RecognizeFilter {
        boolean onFilter(String text, HandleBlackboard board);
        String getBizType();
    }

    static class MusicFilter implements RecognizeFilter {
        public boolean onFilter(String text, HandleBlackboard board) {
            return text.contains("播放");
        }
        public String getBizType() { return "music"; }
    }

    static class ManualSelectFilter implements RecognizeFilter {
        public boolean onFilter(String text, HandleBlackboard board) {
            // 只有在 manual_select 模式下才匹配
            if (!"manual_select".equals(board.getString("interaction_mode"))) {
                return false;
            }
            return text.contains("第一个") || text.contains("第二个") || text.contains("第三个");
        }
        public String getBizType() { return "manual_select"; }
    }

    // ========== Handler ==========

    static abstract class ResultHandler {
        public final void handle(String text, HandleBlackboard board) {
            onHandle(text, board);
        }
        protected abstract void onHandle(String text, HandleBlackboard board);
    }

    static class MusicHandler extends ResultHandler {
        protected void onHandle(String text, HandleBlackboard board) {
            List<String> songs = Arrays.asList("稻香", "青花瓷", "晴天");
            board.putObject("song_list", songs);
            board.putString("interaction_mode", "manual_select");
            board.putString("tts_text", "找到以下歌曲：1.稻香 2.青花瓷 3.晴天，请说第几个");
            System.out.println("[MusicHandler] 返回歌曲列表");
        }
    }

    static class ManualSelectHandler extends ResultHandler {
        protected void onHandle(String text, HandleBlackboard board) {
            List<String> songs = (List<String>) board.getObject("song_list");
            int index = -1;
            if (text.contains("第一个")) index = 0;
            else if (text.contains("第二个")) index = 1;
            else if (text.contains("第三个")) index = 2;

            if (songs != null && index >= 0 && index < songs.size()) {
                String song = songs.get(index);
                board.putString("tts_text", "正在播放" + song);
                board.putString("interaction_mode", "normal"); // 清除选择模式
                System.out.println("[ManualSelectHandler] 选择第 " + (index+1) + " 首: " + song);
            } else {
                board.putString("tts_text", "选择无效");
            }
        }
    }

    // ========== 主流程 ==========

    public static void main(String[] args) {
        StateContext ctx = new StateContext();
        ctx.transitionTo(new IdleState());

        // 第一轮：播放周杰伦的歌
        System.out.println("\n========== 第一轮 ==========");
        System.out.println("[用户] 播放周杰伦的歌");
        ctx.currentState.onInput("播放周杰伦的歌", ctx);

        // 第二轮：选择第二个（在 CONTINUE 状态下）
        System.out.println("\n========== 第二轮 ==========");
        System.out.println("[用户] 第二个");
        ctx.currentState.onInput("第二个", ctx);

        System.out.println("\n========== 结束 ==========");
    }
}
```

编译运行：

```bash
cd examples
javac MultiTurnDialogDemo.java
java com.example.multiturn.MultiTurnDialogDemo
```

预期输出：

```
[State] 进入 IDLE

========== 第一轮 ==========
[用户] 播放周杰伦的歌
[Filter] MusicFilter 匹配
[MusicHandler] 返回歌曲列表
[State] 进入 SPEAKING: 找到以下歌曲：1.稻香 2.青花瓷 3.晴天，请说第几个
[TTS] 播报完成
[State] 进入 CONTINUE（续说态，等待用户选择，10秒超时）

========== 第二轮 ==========
[用户] 第二个
[Filter] ManualSelectFilter 匹配
[ManualSelectHandler] 选择第 2 首: 青花瓷
[State] 进入 SPEAKING: 正在播放青花瓷
[TTS] 播报完成
[State] 进入 IDLE

========== 结束 ==========
```

## 常见错误

### 错误 1：ManualSelectHandler 没有判断 interaction_mode，导致误匹配

```java
// WRONG: 任何时候都匹配"第一个"
public boolean onFilter(String text, HandleBlackboard board) {
    return text.contains("第一个"); // 用户说"我要第一个到达"也会匹配！
}
```

**原因**："第一个"在日常对话中很常见，如果不在特定上下文中拦截，会误拦截其他业务的指令。

**修正**：必须先检查 `interaction_mode` 是否为 `manual_select`。

### 错误 2：SpeechContinueState 超时时没有清理 blackboard

```java
// WRONG: 超时后直接转 IDLE，但 blackboard 中还留着上一轮的数据
public void onTimeout() {
    context.transitionTo(new IdleState());
}
```

**原因**：如果 blackboard 中的 `interaction_mode` 还是 `manual_select`，下一轮普通对话可能被 ManualSelectHandler 误拦截。

**修正**：超时退出时清理相关状态。

```java
public void exit(StateContext context) {
    context.getBlackboard().putString("interaction_mode", "normal");
    context.getBlackboard().remove("song_list");
}
```

### 错误 3：在续说态中收到非选择指令，没有正确处理

```java
// WRONG: 用户说"取消"，但系统仍然尝试解析为选择序号
protected void onHandle(String text, HandleBlackboard board) {
    int index = parseIndex(text); // "取消" → -1
    // 没有处理"取消"、"退出"等特殊指令
}
```

**修正**：在 ManualSelectHandler 中增加对"取消"、"退出"、"没有了"等指令的处理，让用户可以主动退出列表选择模式。

## 今日作业

请完成 [exercises.md](./exercises.md) 中的题目。
