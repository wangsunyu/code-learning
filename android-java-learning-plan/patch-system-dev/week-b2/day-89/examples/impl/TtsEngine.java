package impl;

/**
 * 模拟 TTS 引擎。
 */
public class TtsEngine {

    public void init() {
        System.out.println("[TtsEngine] 引擎初始化完成");
    }

    public void speak(String text) {
        System.out.println("[TtsEngine] 引擎播报: " + text);
    }

    public void stop() {
        System.out.println("[TtsEngine] 引擎停止");
    }

    public boolean isSpeaking() {
        return false;  // 简化版
    }
}
