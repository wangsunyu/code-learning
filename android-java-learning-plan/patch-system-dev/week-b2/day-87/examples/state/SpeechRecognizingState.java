package state;

public class SpeechRecognizingState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[RecognizingState] 进入识别态，等待结果...");
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[RecognizingState] 识别中收到唤醒，忽略");
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[RecognizingState] 识别中收到开始录音，忽略");
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[RecognizingState] 识别中收到停止录音，忽略");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        if (isFinal) {
            System.out.println("[RecognizingState] 收到最终结果: " + text);
            ctx.setState(new SpeechDispatchingState());
        } else {
            System.out.println("[RecognizingState] 收到临时结果: " + text);
        }
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[RecognizingState] 识别出错: " + errorMsg);
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[RecognizingState] 收到取消");
        ctx.setState(new SpeechCancelState());
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[RecognizingState] 识别超时");
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public String getStateName() { return "RECOGNIZING"; }
}
