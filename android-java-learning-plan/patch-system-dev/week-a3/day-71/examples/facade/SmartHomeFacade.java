package facade;

import subsystem.AirConditioner;
import subsystem.Curtain;
import subsystem.LightController;
import subsystem.Television;

/**
 * 智能家居门面：把多个子系统的操作封装成场景化方法。
 * 对应 aiuiassistant2.0 中的 HmiSdkBridge。
 */
public class SmartHomeFacade {
    private final LightController light;
    private final AirConditioner ac;
    private final Television tv;
    private final Curtain curtain;

    public SmartHomeFacade() {
        this.light = new LightController();
        this.ac = new AirConditioner();
        this.tv = new Television();
        this.curtain = new Curtain();
    }

    /**
     * 观影模式：关窗帘、调暗灯光、打开电视、设定空调温度。
     * 客户端只需要调这一个方法。
     */
    public void movieMode() {
        System.out.println("\n=== 启动观影模式 ===");
        curtain.close();
        light.dim(20);
        tv.turnOn();
        tv.setChannel("Netflix");
        ac.turnOn();
        ac.setTemperature(24);
    }

    /**
     * 睡眠模式：关电视、关灯、关窗帘、空调设为睡眠温度。
     */
    public void sleepMode() {
        System.out.println("\n=== 启动睡眠模式 ===");
        tv.turnOff();
        light.turnOff();
        curtain.close();
        ac.turnOn();
        ac.setTemperature(26);
    }

    /**
     * 离家模式：关闭所有电器。
     */
    public void awayMode() {
        System.out.println("\n=== 启动离家模式 ===");
        tv.turnOff();
        light.turnOff();
        ac.turnOff();
        curtain.open(); // 离家时打开窗帘，让阳光进来
    }

    // 提供直接访问子系统的方法（保留灵活性）
    public LightController getLightController() {
        return light;
    }

    public AirConditioner getAirConditioner() {
        return ac;
    }
}
