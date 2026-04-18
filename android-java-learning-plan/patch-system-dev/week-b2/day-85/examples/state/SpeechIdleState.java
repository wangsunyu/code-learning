package state;

import context.SpeechContext;

/**
 * 空闲态：等待唤醒或手动触发。
 * 对应 aiuiassistant2.0 中的 SpeechIdleState。
 */
public class SpeechIdleState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[IdleState] 进入空闲态，等待唤醒");
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[IdleState] 收到唤醒事件 -> 进入录音初始化");
        ctx.setState(new SpeechRecordingInitState());
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[IdleState] 收到手动开始录音 -> 直接进入录音态");
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[IdleState] 警告：空闲态收到停止录音，忽略");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[IdleState] 警告：空闲态收到识别结果，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[IdleState] 警告：空闲态收到错误，忽略");
    }

    @Override
    public void onVadTimeout(SpeechContext ctx) {
        System.out.println("[IdleState] 警告：空闲态收到 VAD 超时，忽略");
    }

    @Override
    public String getStateName() { return "IDLE"; }
}
