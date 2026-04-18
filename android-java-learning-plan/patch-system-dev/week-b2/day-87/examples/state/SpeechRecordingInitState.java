package state;

public class SpeechRecordingInitState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[RecordingInitState] 初始化录音...");
        try { Thread.sleep(100); } catch (InterruptedException ignored) {}
        System.out.println("[RecordingInitState] 初始化完成 -> 进入录音态");
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[RecordingInitState] 初始化中收到唤醒，重置");
        onEnter(ctx);
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[RecordingInitState] 已经在初始化中");
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[RecordingInitState] 初始化中收到停止，忽略");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[RecordingInitState] 警告：初始化中收到结果，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[RecordingInitState] 初始化失败: " + errorMsg);
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[RecordingInitState] 收到取消");
        ctx.setState(new SpeechCancelState());
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[RecordingInitState] 初始化超时");
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public String getStateName() { return "RECORDING_INIT"; }
}
