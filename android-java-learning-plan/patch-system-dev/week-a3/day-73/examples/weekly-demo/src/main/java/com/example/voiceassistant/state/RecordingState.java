package com.example.voiceassistant.state;

import com.example.voiceassistant.context.SpeechContext;
import com.example.voiceassistant.facade.VoiceFacade;

/**
 * 录音态（状态模式）。
 * 对应 aiuiassistant2.0 中的 SpeechRecordingState。
 */
public class RecordingState implements SpeechState {

    @Override
    public void onStart(SpeechContext ctx) {
        System.out.println("[RecordingState] 已经在录音中");
    }

    @Override
    public void onStop(SpeechContext ctx, String text) {
        System.out.println("停止录音，进入处理...");
        ctx.setState(new ProcessingState());
        // 通过门面处理结果
        VoiceFacade facade = ctx.getVoiceFacade();
        if (facade != null && text != null) {
            facade.processVoiceResult(text, ctx);
        }
        // 处理完成后回到空闲态
        ctx.setState(new IdleState());
    }

    @Override
    public void onComplete(SpeechContext ctx, String result) {
        System.out.println("[RecordingState] 忽略完成事件");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[RecordingState] 录音出错: " + errorMsg);
        ctx.setState(new ErrorState());
    }

    @Override
    public String getStateName() {
        return "RECORDING";
    }
}
