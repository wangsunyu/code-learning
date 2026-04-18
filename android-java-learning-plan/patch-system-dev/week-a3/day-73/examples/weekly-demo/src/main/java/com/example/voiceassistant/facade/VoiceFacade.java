package com.example.voiceassistant.facade;

import com.example.voiceassistant.context.SpeechContext;
import com.example.voiceassistant.factory.FilterFactory;
import com.example.voiceassistant.factory.HandlerFactory;
import com.example.voiceassistant.filter.RecognizeFilter;
import com.example.voiceassistant.handler.ResultHandler;
import com.example.voiceassistant.strategy.DisplayStrategy;

/**
 * 语音门面（门面模式）。
 * 封装 Filter 匹配、Handler 处理、Strategy 展示的复杂调用流程。
 * 对应 aiuiassistant2.0 中的 HmiSdkBridge。
 */
public class VoiceFacade {
    private DisplayStrategy currentStrategy;

    public void setDisplayStrategy(DisplayStrategy strategy) {
        this.currentStrategy = strategy;
    }

    public DisplayStrategy getCurrentStrategy() {
        return currentStrategy;
    }

    /**
     * 处理语音结果：查找 Filter → 调用 Handler → 使用 Strategy 展示。
     */
    public void processVoiceResult(String text, SpeechContext ctx) {
        boolean matched = false;

        for (String key : FilterFactory.getKeys()) {
            RecognizeFilter filter = FilterFactory.createFilter(key);
            if (filter != null && filter.match(text)) {
                matched = true;
                System.out.println("[Filter] " + filter.getFilterName() + " 匹配成功");

                ResultHandler handler = HandlerFactory.createHandler(key);
                if (handler != null) {
                    handler.handle(text, ctx);
                }

                if (currentStrategy != null) {
                    System.out.println("[Facade] 使用策略: " + currentStrategy.getModeName());
                    currentStrategy.display(text);
                }
                break;
            }
        }

        if (!matched) {
            System.out.println("[Facade] 未匹配到任何业务类型");
            if (currentStrategy != null) {
                currentStrategy.display(text);
            }
        }
    }
}
