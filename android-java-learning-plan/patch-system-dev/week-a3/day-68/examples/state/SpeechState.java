package state;

/**
 * 语音状态接口：定义所有状态下对事件的响应。
 * 对应 aiuiassistant2.0 中的 ISpeechState。
 */
public interface SpeechState {
    /** 用户点击麦克风或语音唤醒 */
    void onStart(SpeechContext ctx);

    /** 用户停止说话 / 点击停止 */
    void onStop(SpeechContext ctx);

    /** 识别/处理完成 */
    void onComplete(SpeechContext ctx, String result);

    /** 发生错误 */
    void onError(SpeechContext ctx, String errorMsg);

    /** 返回当前状态名称，用于日志打印 */
    String getStateName();
}
