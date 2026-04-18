package strategy;

/**
 * 输出模式：直接执行，不展示 UI。
 */
public class OutModeStrategy implements DisplayStrategy {
    @Override
    public void display(String text) {
        System.out.println("[OutMode] 直接执行指令: " + text);
    }

    @Override
    public String getModeName() {
        return "OUTMODE";
    }
}
