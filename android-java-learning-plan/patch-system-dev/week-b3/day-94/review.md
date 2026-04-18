# day-94 作业答案与评分标准

## 评分标准

| 题目 | 分值 | 评分要点 |
|------|------|----------|
| 1. 找到 ManualSelectHandler | 25 分 | 路径正确 (10)、判断逻辑说明清晰 (10)、blackboard key 正确 (5) |
| 2. 多轮对话状态转换图 | 35 分 | 状态节点完整 (15)、触发条件准确 (10)、blackboard 变化标注清晰 (10) |
| 3. 实现"取消选择"功能 | 40 分 | Filter 修改正确 (15)、Handler 逻辑完整 (15)、测试输出有效 (10) |
| **总分** | **100 分** | 80 分及格，95 分优秀 |

---

## 1. 找到 ManualSelectHandler（参考答案）

### 典型路径

```
speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/handler/ManualSelectHandler.java
```

### onFilterResult() 判断逻辑

ManualSelectHandler 的 `onFilterResult()` 通常先检查当前是否处于列表选择模式：

1. 从 `HandleBlackboard` 读取 `"interaction_mode"`。
2. 只有当值为 `"manual_select"` 时，才继续匹配选择指令（如"第一个"、"第二个"）。
3. 如果不在选择模式，直接返回 `false`，避免误拦截普通指令。

### 常见的 Blackboard Key

| Key | 作用 |
|-----|------|
| `interaction_mode` | 标记当前交互模式，`manual_select` 表示列表选择 |
| `select_item_list` | 存储列表数据（如歌曲列表、联系人列表） |
| `selected_index` | 用户选择的序号（0-based） |
| `tts_text` | 需要 TTS 播报的文本 |

---

## 2. 多轮对话状态转换图（参考答案）

```
[IDLE]
  │ 用户说: "播放周杰伦的歌"
  ▼
[LISTENING] ←── 麦克风开启，识别语音
  │ 识别完成
  ▼
[PROCESSING] ←── NLP 解析，Filter 匹配 MusicFilter
  │ Handler 处理: MusicHandler 写入 song_list, interaction_mode=manual_select
  ▼
[SPEAKING] ←── TTS 播报: "找到以下歌曲..."
  │ TTS 播报完成
  ▼
[CONTINUE] ←── SpeechContinueState: 保持唤醒, 10秒超时
  │ 用户说: "第二个"
  ▼
[LISTENING]
  │ 识别完成
  ▼
[PROCESSING] ←── ManualSelectFilter 匹配 (interaction_mode=manual_select)
  │ ManualSelectHandler 处理: 选中歌曲, interaction_mode=normal, 清除 song_list
  ▼
[SPEAKING] ←── TTS 播报: "正在播放青花瓷"
  │ TTS 播报完成
  ▼
[IDLE]
```

### Blackboard 数据变化

| 时机 | Key | 变化 |
|------|-----|------|
| MusicHandler 处理完 | `song_list` | 写入歌曲列表 |
| MusicHandler 处理完 | `interaction_mode` | 设为 `"manual_select"` |
| ManualSelectHandler 处理完 | `selected_index` | 写入用户选择的序号 |
| ManualSelectHandler 处理完 | `interaction_mode` | 重置为 `"normal"` |
| ManualSelectHandler 处理完 | `song_list` | 可选：清除 |
| ContinueState 超时退出 | `interaction_mode` | 重置为 `"normal"` |

---

## 3. 实现"取消选择"功能（参考答案）

### ManualSelectFilter 修改

```java
static class ManualSelectFilter implements RecognizeFilter {
    public boolean onFilter(String text, HandleBlackboard board) {
        if (!"manual_select".equals(board.getString("interaction_mode"))) {
            return false;
        }
        // 匹配选择指令 + 取消指令
        return text.contains("第一个") || text.contains("第二个") || text.contains("第三个")
            || text.contains("取消") || text.contains("退出") || text.contains("不选了");
    }
    public String getBizType() { return "manual_select"; }
}
```

### ManualSelectHandler 修改

```java
static class ManualSelectHandler extends ResultHandler {
    protected void onHandle(String text, HandleBlackboard board) {
        // 处理取消指令
        if (text.contains("取消") || text.contains("退出") || text.contains("不选了")) {
            board.putString("interaction_mode", "normal");
            board.putString("tts_text", "已取消选择");
            board.remove("song_list");
            System.out.println("[ManualSelectHandler] 用户取消选择");
            return;
        }

        // 原有选择逻辑...
        List<String> songs = (List<String>) board.getObject("song_list");
        int index = -1;
        if (text.contains("第一个")) index = 0;
        else if (text.contains("第二个")) index = 1;
        else if (text.contains("第三个")) index = 2;

        if (songs != null && index >= 0 && index < songs.size()) {
            String song = songs.get(index);
            board.putString("tts_text", "正在播放" + song);
            board.putString("interaction_mode", "normal");
            System.out.println("[ManualSelectHandler] 选择第 " + (index+1) + " 首: " + song);
        } else {
            board.putString("tts_text", "选择无效");
        }
    }
}
```

### 测试输出

```
========== 第一轮 ==========
[用户] 播放周杰伦的歌
[Filter] MusicFilter 匹配
[MusicHandler] 返回歌曲列表
[State] 进入 SPEAKING: 找到以下歌曲：1.稻香 2.青花瓷 3.晴天，请说第几个
[TTS] 播报完成
[State] 进入 CONTINUE（续说态，等待用户选择，10秒超时）

========== 第二轮 ==========
[用户] 取消
[Filter] ManualSelectFilter 匹配
[ManualSelectHandler] 用户取消选择
[State] 进入 SPEAKING: 已取消选择
[TTS] 播报完成
[State] 进入 IDLE
```

### 用户体验意义

在真实项目中，"取消"功能是必须的：
1. **用户自主权**：用户可能改变主意，需要随时退出当前流程。
2. **防止死锁**：如果用户不想选择，但系统一直等待，会导致交互卡死。
3. **符合直觉**："取消"是人类对话中的自然指令，语音助手应该支持。

---

## 常见错误分析

### 错误 A：取消后没有重置 interaction_mode

**现象**：用户说"取消"后，下一轮普通对话（如"导航"）被 ManualSelectHandler 误拦截。

**纠正**：取消处理必须将 `interaction_mode` 重置为 `"normal"`，并清理相关上下文数据。

### 错误 B：ContinueState 超时时没有重置状态

**现象**：用户不说话，系统超时回到 IDLE，但 `interaction_mode` 仍然是 `manual_select`。

**纠正**：在 `SpeechContinueState.exit()` 中统一清理上下文，确保超时和主动取消的行为一致。

### 错误 C：ManualSelectHandler 处理了非选择指令

**现象**：用户在列表选择时说"音量调大"，被 ManualSelectHandler 当作"选择无效"处理。

**纠正**：ManualSelectFilter 应该更精确地匹配选择指令。对于"音量调大"这类系统指令，应该由更高优先级的 Filter（如 SystemCommandFilter）先匹配。
