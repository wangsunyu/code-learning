package state;

public class SpeechCancelState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[CancelState] 进入取消态，清理资源...");
        try { Thread.sleep(200); } catch (InterruptedException ignored) {}
        System.out.println("[CancelState] 清理完成 -> 回到空闲态");
        ctx.setState(new SpeechIdleState());
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[CancelState] 收到唤醒，忽略");
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[CancelState] 收到开始录音，忽略");
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[CancelState] 收到停止录音，忽略");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[CancelState] 收到结果，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[CancelState] 收到错误，忽略");
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[CancelState] 再次收到取消，忽略");
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[CancelState] 超时，忽略");
    }

    @Override
    public String getStateName() { return "CANCEL"; }
}
