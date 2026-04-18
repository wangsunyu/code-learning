import factory.FilterFactory;
import factory.HandlerFactory;
import filter.RecognizeFilter;
import handler.ResultHandler;

/**
 * 主程序：演示配置驱动的 Filter + Handler 工厂。
 *
 * 编译与运行：
 *   javac -d . ConfigDrivenApp.java factory/*.java filter/*.java handler/*.java
 *   java ConfigDrivenApp
 *
 * 注意：运行时 config/ 目录必须在 classpath 中。
 */
public class ConfigDrivenApp {

    public static void main(String[] args) {
        // 步骤 1：加载配置
        FilterFactory.loadConfig("config/filters.properties");
        HandlerFactory.loadConfig("config/handlers.properties");

        System.out.println();

        // 步骤 2：模拟业务处理
        processDomain("navigation");
        System.out.println();
        processDomain("music");
        System.out.println();

        // 步骤 3：演示新增业务不需要改工厂代码
        System.out.println("=== 配置驱动优势 ===");
        System.out.println("如需新增业务，只需:");
        System.out.println("  1) 编写新的 Filter + Handler 类");
        System.out.println("  2) 在 .properties 文件中添加两行配置");
        System.out.println("  3) 重新编译");
        System.out.println("不需要修改 FilterFactory.java 或 HandlerFactory.java 的任何代码！");
    }

    private static void processDomain(String domain) {
        System.out.println("=== 处理 domain: " + domain + " ===");

        // 获取 Filter 并执行匹配
        RecognizeFilter filter = FilterFactory.getFilter(domain);
        if (filter == null) {
            System.out.println("未找到 Filter: " + domain);
            return;
        }
        boolean matched = filter.filter(domain);
        System.out.println("Filter 匹配结果: " + matched);

        if (!matched) return;

        // 获取 Handler 并执行
        ResultHandler handler = HandlerFactory.getHandler(domain);
        if (handler == null) {
            System.out.println("未找到 Handler: " + domain);
            return;
        }
        handler.handle(domain);
    }
}
