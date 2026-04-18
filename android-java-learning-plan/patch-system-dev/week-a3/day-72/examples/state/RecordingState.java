package state;

/**
 * 录音态。
 */
public class RecordingState implements SpeechState {
    @Override
    public void onEvent(String event, Object ctx) {
        try {
            if ("STOP".equals(event)) {
                System.out.println("[RecordingState] 停止录音，进入处理");
                ctx.getClass().getMethod("processResult").invoke(ctx);
                ctx.getClass().getMethod("changeState", SpeechState.class).invoke(ctx, new IdleState());
            } else {
                System.out.println("[RecordingState] 忽略事件: " + event);
            }
        } catch (Exception e) {
            throw new RuntimeException("调用 VoiceContext 方法失败", e);
        }
    }

    @Override
    public String getName() {
        return "RECORDING";
    }
}
