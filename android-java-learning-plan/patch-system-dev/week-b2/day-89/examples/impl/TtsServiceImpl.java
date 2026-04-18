package impl;

import base.TtsServiceStub;

/**
 * TTS Service 的真正实现（Layer 3: 业务实现）。
 * 对应 aiuiassistant2.0 中的 TtsServiceImpl。
 */
public class TtsServiceImpl extends TtsServiceStub {

    private final TtsEngine engine;

    public TtsServiceImpl() {
        this.engine = new TtsEngine();
        this.engine.init();
    }

    @Override
    public void startSpeaking(String text) {
        // 调用模板方法，复用 Stub 的生命周期管理
        speakWithLifecycle(text);
    }

    @Override
    public void doStartSpeaking(String text) {
        // 真正的业务逻辑：调用 TTS 引擎
        engine.speak(text);
    }

    @Override
    public void stopSpeaking() {
        engine.stop();
    }

    @Override
    public boolean isSpeaking() {
        return engine.isSpeaking();
    }
}
