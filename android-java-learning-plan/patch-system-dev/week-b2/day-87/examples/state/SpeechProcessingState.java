package state;

public class SpeechProcessingState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[ProcessingState] 业务处理中...");

        if (ctx.isNeedConfirm()) {
            System.out.println("[ProcessingState] 需要二次确认 -> 进入持续交互态");
            ctx.setState(new SpeechContinueState());
        } else if (ctx.isNoUI()) {
            System.out.println("[ProcessingState] 不需要 UI -> 进入后台运行态");
            ctx.setState(new SpeechBackgroundState());
        } else {
            System.out.println("[ProcessingState] 处理完成 -> 回到空闲态");
            ctx.setState(new SpeechIdleState());
        }
    }

    @Override
    public void onWakeup(SpeechContext ctx) {
        System.out.println("[ProcessingState] 处理中收到唤醒，忽略");
    }

    @Override
    public void onStartRecording(SpeechContext ctx) {
        System.out.println("[ProcessingState] 处理中收到开始录音，忽略");
    }

    @Override
    public void onStopRecording(SpeechContext ctx) {
        System.out.println("[ProcessingState] 处理中收到停止录音，忽略");
    }

    @Override
    public void onResult(SpeechContext ctx, String text, boolean isFinal) {
        System.out.println("[ProcessingState] 处理中收到结果，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[ProcessingState] 处理出错: " + errorMsg);
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public void onCancel(SpeechContext ctx) {
        System.out.println("[ProcessingState] 收到取消");
        ctx.setState(new SpeechCancelState());
    }

    @Override
    public void onTimeout(SpeechContext ctx) {
        System.out.println("[ProcessingState] 处理超时");
        ctx.setState(new SpeechErrorState());
    }

    @Override
    public String getStateName() { return "PROCESSING"; }
}
