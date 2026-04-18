package state;

import context.SpeechContext;

/**
 * 语音状态接口，对应 aiuiassistant2.0 中的 ISpeechState。
 */
public interface ISpeechState {
    /** 进入状态时调用 */
    void onEnter(SpeechContext ctx);

    /** 唤醒事件 */
    void onWakeup(SpeechContext ctx);

    /** 开始录音 */
    void onStartRecording(SpeechContext ctx);

    /** 停止录音 */
    void onStopRecording(SpeechContext ctx);

    /** 识别结果返回 */
    void onResult(SpeechContext ctx, String text, boolean isFinal);

    /** 错误事件 */
    void onError(SpeechContext ctx, String errorMsg);

    /** VAD 超时 */
    void onVadTimeout(SpeechContext ctx);

    /** 状态名称 */
    String getStateName();
}
