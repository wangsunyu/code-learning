package state;

/**
 * 处理态：正在识别语义、查询结果。
 * 对应 aiuiassistant2.0 中的语义处理阶段（虽无同名类，但逻辑存在于结果回调中）。
 */
public class ProcessingState implements SpeechState {

    @Override
    public void onStart(SpeechContext ctx) {
        System.out.println("[ProcessingState] 处理中收到开始事件，进入新录音");
        ctx.setState(new RecordingState());
    }

    @Override
    public void onStop(SpeechContext ctx) {
        System.out.println("[ProcessingState] 处理中收到停止事件，取消处理并回到空闲");
        ctx.setState(new IdleState());
    }

    @Override
    public void onComplete(SpeechContext ctx, String result) {
        System.out.println("[ProcessingState] 处理完成，结果: " + result + "，回到空闲态");
        ctx.setState(new IdleState());
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[ProcessingState] 处理出错: " + errorMsg + "，回到空闲态");
        ctx.setState(new IdleState());
    }

    @Override
    public String getStateName() {
        return "PROCESSING";
    }
}
