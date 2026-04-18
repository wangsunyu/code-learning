package state;

public class SpeechContinueState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[ContinueState] 进入持续交互态，等待用户回答...");
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[ContinueState] 收到唤醒 -> 进入录音态");
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[ContinueState] 收到开始录音 -> 进入录音态");
        ctx.setState(new SpeechRecordingState());
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[ContinueState] 收到停止录音 -> 进入识别态");
        ctx.setState(new SpeechRecognizingState());
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[ContinueState] 收到用户回答: " + text);
        ctx.setState(new SpeechDispatchingState());
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[ContinueState] 出错: " + errorMsg);
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[ContinueState] 收到取消");
        ctx.setState(new SpeechCancelState());
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[ContinueState] 多轮对话超时 -> 回到空闲态");
        ctx.setState(new SpeechIdleState());
    }

    @Override
    public String getStateName() { return "CONTINUE"; }
}
