package com.example.voiceassistant.state;

import com.example.voiceassistant.context.SpeechContext;

/**
 * 空闲态（状态模式）。
 * 对应 aiuiassistant2.0 中的 SpeechIdleState。
 */
public class IdleState implements SpeechState {

    @Override
    public void onStart(SpeechContext ctx) {
        System.out.println("开始录音...");
        ctx.setState(new RecordingState());
    }

    @Override
    public void onStop(SpeechContext ctx, String text) {
        System.out.println("[IdleState] 忽略停止事件");
    }

    @Override
    public void onComplete(SpeechContext ctx, String result) {
        System.out.println("[IdleState] 忽略完成事件");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[IdleState] 忽略错误事件");
    }

    @Override
    public String getStateName() {
        return "IDLE";
    }
}
