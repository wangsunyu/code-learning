package state;

public class SpeechIdleState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[IdleState] 进入空闲态，等待唤醒");
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[IdleState] 收到唤醒事件");
        ctx.setState(new SpeechRecordingInitState());
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[IdleState] 收到手动开始录音");
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[IdleState] 警告：空闲态收到停止录音，忽略");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[IdleState] 警告：空闲态收到结果，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[IdleState] 警告：空闲态收到错误，忽略");
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[IdleState] 警告：空闲态收到取消，忽略");
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[IdleState] 警告：空闲态收到超时，忽略");
    }

    @Override
    public String getStateName() { return "IDLE"; }
}
