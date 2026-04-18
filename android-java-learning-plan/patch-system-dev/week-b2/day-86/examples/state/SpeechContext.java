package state;

import data.HandleBlackboard;

public class SpeechContext {
    private ISpeechState currentState;

    public SpeechContext() {
        HandleBlackboard.clear();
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
}
