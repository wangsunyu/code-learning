package processor;

/**
 * 用户数据处理器：处理用户注册/登录相关的数据。
 */
public class UserDataProcessor extends DataProcessor {

    @Override
    protected void onInit() {
        System.out.println("[UserProcessor] 初始化用户数据库连接");
    }

    @Override
    protected boolean onValidate(String rawData) {
        boolean valid = rawData != null && rawData.contains("user_id");
        System.out.println("[UserProcessor] 验证数据: " + valid);
        return valid;
    }

    @Override
    protected String onTransform(String rawData) {
        // 模拟：给数据加上时间戳前缀
        String transformed = "[USER]" + System.currentTimeMillis() + "|" + rawData;
        System.out.println("[UserProcessor] 转换数据: " + transformed);
        return transformed;
    }

    @Override
    protected void onSave(String data) {
        System.out.println("[UserProcessor] 保存到 user_table: " + data);
    }

    @Override
    protected void onFinally() {
        System.out.println("[UserProcessor] 收尾：关闭用户数据库连接");
    }
}
