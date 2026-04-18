import processor.DataProcessor;
import processor.UserDataProcessor;
import processor.LogDataProcessor;

/**
 * 主程序：演示模板方法模式。
 *
 * 编译与运行：
 *   javac -d . DataProcessorApp.java processor/*.java
 *   java DataProcessorApp
 */
public class DataProcessorApp {

    public static void main(String[] args) {
        // 场景 1：处理用户数据
        System.out.println("=== 场景 1：用户数据处理 ===");
        DataProcessor userProcessor = new UserDataProcessor();
        userProcessor.process("user_id=12345&name=张三");

        System.out.println();

        // 场景 2：处理日志数据
        System.out.println("=== 场景 2：日志数据处理 ===");
        DataProcessor logProcessor = new LogDataProcessor();
        logProcessor.process("系统启动完成");

        System.out.println();

        // 场景 3：处理非法数据（验证失败路径）
        System.out.println("=== 场景 3：非法数据处理 ===");
        DataProcessor userProcessor2 = new UserDataProcessor();
        userProcessor2.process("非法数据，没有 user_id");
    }
}
