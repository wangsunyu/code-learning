package subsystem;

/**
 * 子系统：空调。
 */
public class AirConditioner {
    public void turnOn() {
        System.out.println("[AC] 空调已打开");
    }

    public void setTemperature(int temp) {
        System.out.println("[AC] 温度设定为 " + temp + "°C");
    }

    public void turnOff() {
        System.out.println("[AC] 空调已关闭");
    }
}
