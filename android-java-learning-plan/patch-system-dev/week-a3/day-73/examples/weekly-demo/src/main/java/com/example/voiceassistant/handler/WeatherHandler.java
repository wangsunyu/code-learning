package com.example.voiceassistant.handler;

import com.example.voiceassistant.context.SpeechContext;

/**
 * 天气处理器（模板方法模式）。
 */
public class WeatherHandler extends ResultHandler {

    @Override
    protected void onInit() {
        System.out.println("[WeatherHandler] 初始化天气服务");
    }

    @Override
    protected boolean onFilterResult(String result) {
        return result != null && result.contains("天气");
    }

    @Override
    protected void onHandleFilterResultLegal(String result, SpeechContext ctx) {
        System.out.println("[WeatherHandler] 查询天气: " + result);
    }

    @Override
    protected void onFinally() {
        System.out.println("[WeatherHandler] 天气处理完成");
    }
}
