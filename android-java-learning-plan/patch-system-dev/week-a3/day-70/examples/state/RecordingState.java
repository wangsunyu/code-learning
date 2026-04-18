package state;

public class RecordingState implements SpeechState {
    @Override
    public void onStart() {
        System.out.println("[RecordingState] 已经在录音中");
    }

    @Override
    public void onStop() {
        System.out.println("[RecordingState] 停止录音");
    }

    @Override
    public String getStateName() {
        return "RECORDING";
    }
}
