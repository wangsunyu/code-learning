package base;

import aidl.ITtsService;

/**
 * 模拟 Stub 基础实现（Layer 2: 基础实现）。
 * 对应 aiuiassistant2.0 中的 TtsServiceStub。
 */
public abstract class TtsServiceStub implements ITtsService {

    /**
     * 模板方法：定义播报的固定流程。
     */
    public final void speakWithLifecycle(String text) {
        onBeforeSpeak(text);
        doStartSpeaking(text);  // 抽象方法，子类实现
        onAfterSpeak(text);
    }

    protected void onBeforeSpeak(String text) {
        System.out.println("[TtsServiceStub] 播报前准备: " + text);
    }

    protected void onAfterSpeak(String text) {
        System.out.println("[TtsServiceStub] 播报后清理");
    }

    /**
     * 子类必须实现：真正的开始播报逻辑。
     */
    public abstract void doStartSpeaking(String text);
}
