package strategy;

/**
 * 对话模式：展示对话气泡。
 */
public class DialogModeStrategy implements DisplayStrategy {
    @Override
    public void display(String text) {
        System.out.println("[DialogMode] 展示对话气泡: 「" + text + "」");
        System.out.println("[DialogMode] 显示\"确认\"和\"取消\"按钮");
    }

    @Override
    public String getModeName() {
        return "DIALOGMODE";
    }
}
