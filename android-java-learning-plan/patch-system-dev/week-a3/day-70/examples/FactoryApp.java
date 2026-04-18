import factory.StateFactory;
import state.SpeechState;

/**
 * 主程序：演示工厂模式 + 反射的配置驱动对象创建。
 *
 * 编译与运行：
 *   javac -d . FactoryApp.java factory/*.java state/*.java
 *   java FactoryApp
 *
 * 注意：运行时 config/states.properties 必须在 classpath 中（即当前目录下要有 config 文件夹）。
 */
public class FactoryApp {

    public static void main(String[] args) {
        // 步骤 1：加载配置
        StateFactory.loadConfig("config/states.properties");

        // 步骤 2：通过工厂创建状态（使用方完全不需要知道具体类名）
        System.out.println("\n=== 创建并使用状态 ===");
        SpeechState idle = StateFactory.createState("IDLE");
        System.out.println("创建成功: " + idle.getStateName());
        idle.onStart();

        SpeechState recording = StateFactory.createState("RECORDING");
        System.out.println("创建成功: " + recording.getStateName());
        recording.onStop();

        // 步骤 3：演示"新增状态不需要改工厂代码"
        System.out.println("\n=== 动态扩展演示 ===");
        System.out.println("当前注册的状态: " + java.util.Arrays.toString(
                new String[]{"IDLE", "RECORDING", "PROCESSING"}));
        System.out.println("如需新增状态，只需: 1) 编写新类 2) 在 .properties 中添加一行");
    }
}
