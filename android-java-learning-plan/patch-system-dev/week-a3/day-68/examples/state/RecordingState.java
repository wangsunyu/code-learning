package state;

/**
 * 录音态：正在采集用户语音。
 * 对应 aiuiassistant2.0 中的 SpeechRecordingState。
 */
public class RecordingState implements SpeechState {

    @Override
    public void onStart(SpeechContext ctx) {
        System.out.println("[RecordingState] 已经在录音中，忽略重复开始");
    }

    @Override
    public void onStop(SpeechContext ctx) {
        System.out.println("[RecordingState] 收到停止事件，进入处理状态");
        ctx.setState(new ProcessingState());
    }

    @Override
    public void onComplete(SpeechContext ctx, String result) {
        System.out.println("[RecordingState] 警告：录音中收到完成事件，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[RecordingState] 录音出错: " + errorMsg + "，进入空闲态");
        ctx.setState(new IdleState());
    }

    @Override
    public String getStateName() {
        return "RECORDING";
    }
}
