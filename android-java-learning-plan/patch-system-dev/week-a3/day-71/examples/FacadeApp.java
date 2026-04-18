import facade.SmartHomeFacade;

/**
 * 主程序：演示门面模式。
 *
 * 编译与运行：
 *   javac -d . FacadeApp.java facade/*.java subsystem/*.java
 *   java FacadeApp
 */
public class FacadeApp {

    public static void main(String[] args) {
        SmartHomeFacade home = new SmartHomeFacade();

        // 场景 1：观影
        home.movieMode();

        // 场景 2：睡觉
        home.sleepMode();

        // 场景 3：离家
        home.awayMode();

        // 场景 4：直接操作子系统（门面不限制灵活性）
        System.out.println("\n=== 手动调节灯光 ===");
        home.getLightController().turnOn();
        home.getLightController().dim(80);
    }
}
