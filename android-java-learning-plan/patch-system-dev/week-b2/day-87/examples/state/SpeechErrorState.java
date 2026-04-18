package state;

public class SpeechErrorState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[ErrorState] 进入错误态，播放错误提示");
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[ErrorState] 收到唤醒 -> 从错误恢复");
        ctx.setState(new SpeechRecordingInitState());
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[ErrorState] 收到开始录音 -> 从错误恢复");
        ctx.setState(new SpeechRecordingInitState());
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[ErrorState] 忽略停止录音");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[ErrorState] 忽略结果");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[ErrorState] 再次出错: " + errorMsg);
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[ErrorState] 收到取消 -> 回到空闲态");
        ctx.setState(new SpeechIdleState());
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[ErrorState] 错误态超时 -> 回到空闲态");
        ctx.setState(new SpeechIdleState());
    }

    @Override
    public String getStateName() { return "ERROR"; }
}
