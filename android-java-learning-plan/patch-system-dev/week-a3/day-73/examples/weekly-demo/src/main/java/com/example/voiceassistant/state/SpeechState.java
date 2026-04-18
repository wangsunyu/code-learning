package com.example.voiceassistant.state;

import com.example.voiceassistant.context.SpeechContext;

/**
 * 语音状态接口（状态模式）。
 * 对应 aiuiassistant2.0 中的 ISpeechState。
 */
public interface SpeechState {
    void onStart(SpeechContext ctx);
    void onStop(SpeechContext ctx, String text);
    void onComplete(SpeechContext ctx, String result);
    void onError(SpeechContext ctx, String errorMsg);
    String getStateName();
}
