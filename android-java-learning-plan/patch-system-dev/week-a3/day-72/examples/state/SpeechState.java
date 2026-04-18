package state;

/**
 * 状态接口（状态模式）。
 * 使用泛型避免对默认包中 VoiceContext 的硬依赖。
 */
public interface SpeechState {
    void onEvent(String event, Object ctx);
    String getName();
}
