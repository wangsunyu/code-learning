package state;

public class ProcessingState implements SpeechState {
    @Override
    public void onStart() {
        System.out.println("[ProcessingState] 处理中，忽略开始");
    }

    @Override
    public void onStop() {
        System.out.println("[ProcessingState] 取消处理");
    }

    @Override
    public String getStateName() {
        return "PROCESSING";
    }
}
