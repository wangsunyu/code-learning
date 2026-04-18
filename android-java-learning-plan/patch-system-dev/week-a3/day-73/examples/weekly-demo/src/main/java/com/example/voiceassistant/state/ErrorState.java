package com.example.voiceassistant.state;

import com.example.voiceassistant.context.SpeechContext;

/**
 * 错误态（状态模式）。
 * 需要用户主动恢复。
 */
public class ErrorState implements SpeechState {

    @Override
    public void onStart(SpeechContext ctx) {
        System.out.println("[ErrorState] 从错误恢复，回到空闲态");
        ctx.setState(new IdleState());
        ctx.start();
    }

    @Override
    public void onStop(SpeechContext ctx, String text) {
        System.out.println("[ErrorState] 错误态忽略停止事件");
    }

    @Override
    public void onComplete(SpeechContext ctx, String result) {
        System.out.println("[ErrorState] 错误态忽略完成事件");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[ErrorState] 错误态忽略错误事件");
    }

    @Override
    public String getStateName() {
        return "ERROR";
    }
}
