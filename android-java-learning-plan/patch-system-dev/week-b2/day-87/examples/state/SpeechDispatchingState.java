package state;

public class SpeechDispatchingState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[DispatchingState] 语义分发中...");
        try { Thread.sleep(100); } catch (InterruptedException ignored) {}
        System.out.println("[DispatchingState] 语义分发完成 -> 进入业务处理态");
        ctx.setState(new SpeechProcessingState());
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[DispatchingState] 分发中收到唤醒，忽略");
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[DispatchingState] 分发中收到开始录音，忽略");
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[DispatchingState] 分发中收到停止录音，忽略");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[DispatchingState] 分发中收到结果，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[DispatchingState] 分发出错: " + errorMsg);
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[DispatchingState] 收到取消");
        ctx.setState(new SpeechCancelState());
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[DispatchingState] 分发超时");
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public String getStateName() { return "DISPATCHING"; }
}
