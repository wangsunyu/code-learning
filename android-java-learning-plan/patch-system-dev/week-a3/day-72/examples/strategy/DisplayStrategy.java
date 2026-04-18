package strategy;

/**
 * 展示策略接口（策略模式）。
 */
public interface DisplayStrategy {
    void display(String text);
    String getModeName();
}
