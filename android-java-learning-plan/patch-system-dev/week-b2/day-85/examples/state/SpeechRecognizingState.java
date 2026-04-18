package state;

import context.SpeechContext;

/**
 * 识别态：等待语音识别结果。
 * 对应 aiuiassistant2.0 中的 SpeechRecognizingState。
 */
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
            System.out.println("[RecognizingState] 识别完成 -> 进入语义分发（day-86 继续）");
            // 实际项目中：ctx.setState(new SpeechDispatchingState());
        } else {
            System.out.println("[RecognizingState] 收到临时结果: " + text);
        }
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[RecognizingState] 识别出错: " + errorMsg);
    }

    @Override
    public void onVadTimeout(SpeechContext ctx) {
        System.out.println("[RecognizingState] 识别中 VAD 超时，忽略");
    }

    @Override
    public String getStateName() { return "RECOGNIZING"; }
}
