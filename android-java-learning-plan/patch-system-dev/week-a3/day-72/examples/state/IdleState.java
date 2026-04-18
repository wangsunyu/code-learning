package state;

/**
 * 空闲态。
 */
public class IdleState implements SpeechState {
    @Override
    public void onEvent(String event, Object ctx) {
        // 通过反射调用 VoiceContext 的方法，避免编译期依赖默认包类
        try {
            if ("START".equals(event)) {
                System.out.println("[IdleState] 开始录音");
                ctx.getClass().getMethod("changeState", SpeechState.class).invoke(ctx, new RecordingState());
            } else {
                System.out.println("[IdleState] 忽略事件: " + event);
            }
        } catch (Exception e) {
            throw new RuntimeException("调用 VoiceContext 方法失败", e);
        }
    }

    @Override
    public String getName() {
        return "IDLE";
    }
}
