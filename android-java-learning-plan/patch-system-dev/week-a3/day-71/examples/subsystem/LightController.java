package subsystem;

/**
 * 子系统：灯光控制器。
 */
public class LightController {
    public void turnOn() {
        System.out.println("[Light] 灯光已打开");
    }

    public void turnOff() {
        System.out.println("[Light] 灯光已关闭");
    }

    public void dim(int level) {
        System.out.println("[Light] 灯光调至 " + level + "% 亮度");
    }
}
