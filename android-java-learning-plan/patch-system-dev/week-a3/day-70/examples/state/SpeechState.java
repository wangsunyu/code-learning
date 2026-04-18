package state;

public interface SpeechState {
    void onStart();
    void onStop();
    String getStateName();
}
