package processor;

/**
 * 日志数据处理器：处理系统日志，不实现 onFinally（使用默认空实现）。
 */
public class LogDataProcessor extends DataProcessor {

    @Override
    protected void onInit() {
        System.out.println("[LogProcessor] 初始化日志缓冲区");
    }

    @Override
    protected boolean onValidate(String rawData) {
        // 日志数据只要不为空就合法
        boolean valid = rawData != null && !rawData.isEmpty();
        System.out.println("[LogProcessor] 验证数据: " + valid);
        return valid;
    }

    @Override
    protected String onTransform(String rawData) {
        // 模拟：添加日志级别标记
        String transformed = "[INFO] " + rawData;
        System.out.println("[LogProcessor] 转换数据: " + transformed);
        return transformed;
    }

    @Override
    protected void onSave(String data) {
        System.out.println("[LogProcessor] 写入日志文件: " + data);
    }

    // 注意：没有重写 onFinally()，使用父类的默认空实现
}
