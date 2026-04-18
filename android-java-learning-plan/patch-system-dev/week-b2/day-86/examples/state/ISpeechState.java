package state;

public interface ISpeechState {
    void onEnter(SpeechContext ctx);
    String getStateName();
}
