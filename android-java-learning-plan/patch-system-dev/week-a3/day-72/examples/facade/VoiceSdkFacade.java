package facade;

import strategy.DisplayStrategy;

/**
 * 语音 SDK 门面（门面模式）：封装展示策略和其他 SDK 调用。
 * 对应 aiuiassistant2.0 中的 HmiSdkBridge。
 */
public class VoiceSdkFacade {
    private DisplayStrategy displayStrategy;

    public void setDisplayStrategy(DisplayStrategy strategy) {
        this.displayStrategy = strategy;
    }

    public void showResult(String text) {
        if (displayStrategy == null) {
            throw new IllegalStateException("未设置展示策略");
        }
        System.out.println("[Facade] 使用策略: " + displayStrategy.getModeName());
        displayStrategy.display(text);
    }

    public void logEvent(String event) {
        System.out.println("[Facade] 记录事件: " + event);
    }
}
