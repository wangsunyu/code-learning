package state;

public class IdleState implements SpeechState {
    @Override
    public void onStart() {
        System.out.println("[IdleState] 开始唤醒");
    }

    @Override
    public void onStop() {
        System.out.println("[IdleState] 忽略停止事件");
    }

    @Override
    public String getStateName() {
        return "IDLE";
    }
}
