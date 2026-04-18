package com.example.voiceassistant.handler;

import com.example.voiceassistant.context.SpeechContext;

/**
 * 导航处理器（模板方法模式）。
 */
public class NavigationHandler extends ResultHandler {

    @Override
    protected void onInit() {
        System.out.println("[NavigationHandler] 初始化导航服务");
    }

    @Override
    protected boolean onFilterResult(String result) {
        return result != null && result.contains("导航");
    }

    @Override
    protected void onHandleFilterResultLegal(String result, SpeechContext ctx) {
        String destination = result.replace("导航到", "").replace("导航去", "").trim();
        System.out.println("[NavigationHandler] 规划路线到: " + destination);
    }

    @Override
    protected void onFinally() {
        System.out.println("[NavigationHandler] 导航处理完成");
    }
}
