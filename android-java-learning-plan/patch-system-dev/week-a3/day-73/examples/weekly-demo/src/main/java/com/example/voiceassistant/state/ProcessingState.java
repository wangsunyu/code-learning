package com.example.voiceassistant.state;

import com.example.voiceassistant.context.SpeechContext;

/**
 * 处理态（状态模式）。
 */
public class ProcessingState implements SpeechState {

    @Override
    public void onStart(SpeechContext ctx) {
        System.out.println("[ProcessingState] 处理中被打断，重新开始录音");
        ctx.setState(new RecordingState());
    }

    @Override
    public void onStop(SpeechContext ctx, String text) {
        System.out.println("[ProcessingState] 取消处理，回到空闲");
        ctx.setState(new IdleState());
    }

    @Override
    public void onComplete(SpeechContext ctx, String result) {
        System.out.println("[ProcessingState] 处理完成: " + result);
        ctx.setState(new IdleState());
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[ProcessingState] 处理出错: " + errorMsg);
        ctx.setState(new ErrorState());
    }

    @Override
    public String getStateName() {
        return "PROCESSING";
    }
}
