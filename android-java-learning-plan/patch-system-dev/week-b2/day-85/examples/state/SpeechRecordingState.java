package state;

import context.SpeechContext;

/**
 * 录音态：正在采集用户语音。
 * 对应 aiuiassistant2.0 中的 SpeechRecordingState。
 */
public class SpeechRecordingState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[RecordingState] 开始录音，等待用户说话...");
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[RecordingState] 录音中收到唤醒，忽略");
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[RecordingState] 已经在录音中");
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[RecordingState] 停止录音 -> 进入识别态");
        ctx.setState(new SpeechRecognizingState());
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[RecordingState] 警告：录音中收到结果，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[RecordingState] 录音出错: " + errorMsg);
    }

    @Override
    public void onVadTimeout(SpeechContext ctx) {
        System.out.println("[RecordingState] VAD 超时，用户未说话 -> 回到空闲态");
        ctx.setState(new SpeechIdleState());
    }

    @Override
    public String getStateName() { return "RECORDING"; }
}
