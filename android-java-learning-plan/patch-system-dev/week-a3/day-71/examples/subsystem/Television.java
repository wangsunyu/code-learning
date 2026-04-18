package subsystem;

/**
 * 子系统：电视。
 */
public class Television {
    public void turnOn() {
        System.out.println("[TV] 电视已打开");
    }

    public void setChannel(String channel) {
        System.out.println("[TV] 切换频道: " + channel);
    }

    public void turnOff() {
        System.out.println("[TV] 电视已关闭");
    }
}
