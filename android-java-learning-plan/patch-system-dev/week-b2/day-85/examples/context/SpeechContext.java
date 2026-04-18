package context;

import state.ISpeechState;
import state.SpeechIdleState;

/**
 * 状态机上下文，对应 aiuiassistant2.0 中的 SpeechStateMachine。
 */
public class SpeechContext {
    private ISpeechState currentState;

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

    public ISpeechState getCurrentState() {
        return currentState;
    }

    // --- 对外暴露的事件 ---
    public void wakeup() { currentState.onWakeup(this); }
    public void startRecording() { currentState.onStartRecording(this); }
    public void stopRecording() { currentState.onStopRecording(this); }
    public void result(String text, boolean isFinal) { currentState.onResult(this, text, isFinal); }
    public void error(String msg) { currentState.onError(this, msg); }
    public void vadTimeout() { currentState.onVadTimeout(this); }
}
