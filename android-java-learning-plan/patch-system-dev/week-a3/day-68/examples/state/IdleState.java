package state;

/**
 * 空闲态：等待用户触发。
 * 对应 aiuiassistant2.0 中的 SpeechIdleState。
 */
public class IdleState implements SpeechState {

    @Override
    public void onStart(SpeechContext ctx) {
        System.out.println("[IdleState] 收到开始事件，进入录音状态");
        ctx.setState(new RecordingState());
    }

    @Override
    public void onStop(SpeechContext ctx) {
        System.out.println("[IdleState] 警告：空闲态收到停止事件，忽略");
    }

    @Override
    public void onComplete(SpeechContext ctx, String result) {
        System.out.println("[IdleState] 警告：空闲态收到完成事件，忽略");
    }

    @Override
    public void onError(SpeechContext ctx, String errorMsg) {
        System.out.println("[IdleState] 警告：空闲态收到错误事件，忽略");
    }

    @Override
    public String getStateName() {
        return "IDLE";
    }
}
