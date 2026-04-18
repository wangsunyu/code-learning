package state;

/**
 * 上下文类：持有当前状态，并对外暴露触发事件的方法。
 * 对应 aiuiassistant2.0 中的 SpeechStateMachine / SpeechContext。
 */
public class SpeechContext {
    private SpeechState currentState;

    public SpeechContext() {
        // 初始状态：空闲
        this.currentState = new IdleState();
        System.out.println("[Context] 初始化完成，当前状态: " + currentState.getStateName());
    }

    public void setState(SpeechState state) {
        System.out.println("[Context] 状态切换: " + this.currentState.getStateName()
                + " → " + state.getStateName());
        this.currentState = state;
    }

    public SpeechState getCurrentState() {
        return currentState;
    }

    // --- 对外暴露的事件触发方法 ---

    public void start() {
        currentState.onStart(this);
    }

    public void stop() {
        currentState.onStop(this);
    }

    public void complete(String result) {
        currentState.onComplete(this, result);
    }

    public void error(String errorMsg) {
        currentState.onError(this, errorMsg);
    }
}
