import facade.VoiceSdkFacade;
import state.SpeechState;
import state.IdleState;

/**
 * 语音上下文：持有当前状态、门面、策略等，协调各模式工作。
 */
public class VoiceContext {
    private SpeechState currentState;
    private final VoiceSdkFacade facade;
    private String lastResult;

    public VoiceContext(VoiceSdkFacade facade) {
        this.facade = facade;
        this.currentState = new IdleState();
    }

    public void changeState(SpeechState state) {
        System.out.println("[Context] 状态切换: " + currentState.getName() + " → " + state.getName());
        this.currentState = state;
    }

    public void sendEvent(String event) {
        currentState.onEvent(event, this);
    }

    public void setLastResult(String result) {
        this.lastResult = result;
    }

    public void processResult() {
        if (lastResult != null) {
            facade.showResult(lastResult);
        }
    }

    public VoiceSdkFacade getFacade() {
        return facade;
    }
}
