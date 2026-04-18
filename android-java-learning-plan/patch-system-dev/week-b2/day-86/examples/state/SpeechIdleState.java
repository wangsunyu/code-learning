package state;

import data.HandleBlackboard;

public class SpeechIdleState implements ISpeechState {
    @Override
    public void onEnter(SpeechContext ctx) {
        HandleBlackboard.clear();
        System.out.println("[IdleState] 进入空闲态，清空 Blackboard");
    }

    @Override
    public String getStateName() { return "IDLE"; }
}
