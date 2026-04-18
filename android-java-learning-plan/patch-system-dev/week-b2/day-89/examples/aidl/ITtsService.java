package aidl;

/**
 * 模拟 AIDL 接口（Layer 1: 接口定义）。
 * 对应 aiuiassistant2.0 中的 ITtsService.aidl 生成的接口。
 */
public interface ITtsService {
    void startSpeaking(String text);
    void stopSpeaking();
    boolean isSpeaking();
}
