package state;

public class SpeechBackgroundState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[BackgroundState] 进入后台运行态，隐藏 UI");
        new Thread(() -> {
            try { Thread.sleep(500); } catch (InterruptedException ignored) {}
            System.out.println("[BackgroundState] 后台任务完成");
            ctx.setState(new SpeechIdleState());
        }).start();
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[BackgroundState] 收到唤醒，打断后台任务 -> 进入录音初始化");
        ctx.setState(new SpeechRecordingInitState());
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[BackgroundState] 收到开始录音，打断后台任务");
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[BackgroundState] 忽略停止录音");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[BackgroundState] 忽略结果");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[BackgroundState] 后台任务出错: " + errorMsg);
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[BackgroundState] 收到取消");
        ctx.setState(new SpeechCancelState());
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[BackgroundState] 后台任务超时");
        ctx.setState(new SpeechIdleState());
    }

    @Override
    public String getStateName() { return "BACKGROUND"; }
}
