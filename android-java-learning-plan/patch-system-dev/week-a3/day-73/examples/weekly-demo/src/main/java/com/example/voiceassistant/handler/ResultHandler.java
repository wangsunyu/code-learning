package com.example.voiceassistant.handler;

import com.example.voiceassistant.context.SpeechContext;

/**
 * 结果处理器抽象类（模板方法模式）。
 * 定义处理结果的固定流程，子类实现可变步骤。
 * 对应 aiuiassistant2.0 中的 ResultHandler。
 */
public abstract class ResultHandler {

    /**
     * 模板方法：定义处理流程，声明为 final 防止子类篡改。
     */
    public final void handle(String result, SpeechContext ctx) {
        onInit();
        boolean match = onFilterResult(result);
        if (match) {
            onHandleFilterResultLegal(result, ctx);
        }
        onFinally();
    }

    protected abstract void onInit();

    protected abstract boolean onFilterResult(String result);

    protected abstract void onHandleFilterResultLegal(String result, SpeechContext ctx);

    protected void onFinally() {
        // 钩子方法：默认空实现
    }
}
