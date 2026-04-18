# day-93 作业答案与评分标准

## 评分标准

| 题目 | 分值 | 评分要点 |
|------|------|----------|
| 1. 找到 Filter/Handler 模板 | 25 分 | 路径正确 (10)、模板方法分析准确 (10)、对比清晰 (5) |
| 2. 设计 Mock 业务 | 45 分 | Filter 逻辑正确 (15)、Handler 实现完整 (15)、配置正确 (10)、防误匹配 (5) |
| 3. 画出完整链路图 | 30 分 | 节点完整 (10)、输入输出清晰 (10)、数据流向正确 (10) |
| **总分** | **100 分** | 80 分及格，95 分优秀 |

---

## 1. 找到 Filter/Handler 模板（参考答案）

### 典型路径

```
speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/filter/RecognizeFilter.java
speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/handler/ResultHandler.java
speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/handler/NavigationHandler.java
speechbusiness/src/main/java/com/iflytek/aiui/assistant/speech/handler/MusicHandler.java
```

### ResultHandler 模板方法分析

| 方法 | 修饰符 | 作用 |
|------|--------|------|
| `handle()` | `public final` | 模板方法，定义处理流程，子类不可重写 |
| `onInit()` | `protected abstract` | 初始化，子类必须实现 |
| `onFilterResult()` | `protected abstract` | 二次过滤，子类必须实现 |
| `onHandleFilterResultLegal()` | `protected abstract` | 真正处理，子类必须实现 |
| `onError()` | `protected` | 错误处理，子类可选择重写 |
| `onFinally()` | `protected` | 清理，子类可选择重写 |

---

## 2. Mock "新闻" 业务（参考答案）

### NewsFilter.java

```java
package com.iflytek.aiui.assistant.speech.filter;

/**
 * 新闻过滤器
 */
public class NewsFilter implements RecognizeFilter {

    @Override
    public boolean onFilter(String text) {
        // 匹配新闻相关指令
        // 但需要排除"播放新闻背景音乐"这类音乐指令
        if (text.contains("播放") && text.contains("背景")) {
            return false; // 交给 MusicFilter 处理
        }
        return text.contains("新闻") || text.contains("头条") || text.contains("资讯");
    }

    @Override
    public String getBizType() {
        return "news";
    }

    @Override
    public int getPriority() {
        return 80; // 比音乐(100)高，比导航(50)低
    }
}
```

### NewsHandler.java

```java
package com.iflytek.aiui.assistant.speech.handler;

import com.iflytek.aiui.assistant.nlp.NlpResult;
import com.iflytek.aiui.assistant.speech.HandleBlackboard;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * 新闻处理器
 */
public class NewsHandler extends ResultHandler {

    private static final List<String> MOCK_NEWS = Arrays.asList(
        "今日热点：人工智能技术在医疗领域取得重大突破",
        "科技头条：新一代车载芯片发布，算力提升三倍",
        "财经资讯：新能源汽车销量连续六个月增长"
    );

    @Override
    protected void onInit(NlpResult result, HandleBlackboard board) {
        Log.d("NewsHandler", "初始化新闻查询");
    }

    @Override
    protected boolean onFilterResult(NlpResult result) {
        return "news".equals(result.getBizType());
    }

    @Override
    protected void onHandleFilterResultLegal(NlpResult result, HandleBlackboard board) {
        Random random = new Random();
        String news = MOCK_NEWS.get(random.nextInt(MOCK_NEWS.size()));

        board.putString("tts_text", "为您播报新闻：" + news);
        board.putString("display_text", news);
        board.putString("biz_type", "news");

        Log.i("NewsHandler", "返回新闻: " + news);
    }
}
```

### 配置修改

```properties
# speech.properties
handler.news=com.iflytek.aiui.assistant.speech.handler.NewsHandler
```

---

## 3. 完整链路图（参考答案）

```
[用户语音] "今天有什么新闻"
    │
    ▼
[语音识别] 文本: "今天有什么新闻"
    │
    ▼
[NLP] NlpResult { rawText: "今天有什么新闻", bizType: null }
    │
    ▼
[FilterChain] 按优先级排序后依次匹配
    ├── NavigationFilter (priority=50) → false
    ├── NewsFilter (priority=80) → true  ✓
    └── MusicFilter (priority=100) → 跳过（已匹配）
    │
    ▼
[匹配结果] bizType = "news"
    │
    ▼
[HandlerFactory] create("news") → NewsHandler
    │
    ▼
[NewsHandler.handle()]
    ├── onInit() → 日志
    ├── onFilterResult() → true
    ├── onHandleFilterResultLegal()
    │     └── board.putString("tts_text", "为您播报新闻：...")
    └── onFinally() → 清理
    │
    ▼
[HandleBlackboard] 包含: tts_text, display_text, biz_type
    │
    ▼
[TTS 播报] "为您播报新闻：今日热点..."
```

---

## 常见错误分析

### 错误 A：NewsFilter 匹配过于宽泛

**现象**："播放新闻背景音乐"被 NewsFilter 匹配，导致音乐播放失败。

**纠正**：在 Filter 中增加排除逻辑，识别其他业务的强特征词（如"播放...背景"交给音乐）。

### 错误 B：忘记在配置中注册 Handler

**现象**：Filter 匹配成功，但 `HandlerFactory.create("news")` 返回 null，业务无响应。

**纠正**：新增 Handler 后，必须检查 `speech.properties` 中是否有对应的 `handler.news=...` 配置。

### 错误 C：Handler 中抛出未捕获异常

**现象**：`onHandleFilterResultLegal()` 中发生 NPE，导致整个语音交互流程中断。

**纠正**：`ResultHandler.handle()` 模板方法中已经用 try-catch 包裹了子类逻辑，但子类仍应避免在 `onHandleFilterResultLegal()` 中抛出异常。对于可预见的错误（如空指针），应在方法内部处理。
