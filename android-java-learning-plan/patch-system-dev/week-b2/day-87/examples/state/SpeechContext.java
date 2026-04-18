package state;

/**
 * 状态机上下文，对应 aiuiassistant2.0 中的 SpeechStateMachine。
 */
public class SpeechContext {
    private ISpeechState currentState;
    private boolean needConfirm = false;  // 模拟是否需要二次确认
    private boolean noUI = false;         // 模拟是否不需要 UI

    public SpeechContext() {
        this.currentState = new SpeechIdleState();
        currentState.onEnter(this);
    }

    public void setState(ISpeechState state) {
        System.out.println("[Context] 状态切换: " + currentState.getStateName()
                + " -> " + state.getStateName());
        this.currentState = state;
        state.onEnter(this);
    }

    public ISpeechState getCurrentState() { return currentState; }

    public void setNeedConfirm(boolean need) { this.needConfirm = need; }
    public boolean isNeedConfirm() { return needConfirm; }

    public void setNoUI(boolean noUI) { this.noUI = noUI; }
    public boolean isNoUI() { return noUI; }

    // --- 对外暴露的事件 ---
    public void wakeup() { currentState.onWakeup(this); }
    public void startRecording() { currentState.onStartRecording(this); }
    public void stopRecording() { currentState.onStopRecording(this); }
    public void result(String text, boolean isFinal) { currentState.onResult(this, text, isFinal); }
    public void error(String msg) { currentState.onError(this, msg); }
    public void cancel() { currentState.onCancel(this); }
    public void timeout() { currentState.onTimeout(this); }
}
