package state;

/**
 * 语音状态接口，对应 aiuiassistant2.0 中的 ISpeechState。
 */
public interface ISpeechState {
    void onEnter(SpeechContext ctx);
    void onWakeup(SpeechContext ctx);
    void onStartRecording(SpeechContext ctx);
    void onStopRecording(SpeechContext ctx);
    void onResult(SpeechContext ctx, String text, boolean isFinal);
    void onError(SpeechContext ctx, String errorMsg);
    void onCancel(SpeechContext ctx);
    void onTimeout(SpeechContext ctx);
    String getStateName();
}
