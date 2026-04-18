package processor;

/**
 * 数据处理器抽象类：定义数据处理的模板方法。
 * 对应 aiuiassistant2.0 中的 ResultHandler。
 */
public abstract class DataProcessor {

    /**
     * 模板方法：定义处理数据的固定流程。
     * 声明为 final，防止子类篡改流程。
     */
    public final void process(String rawData) {
        // 步骤 1：初始化
        onInit();

        // 步骤 2：验证数据合法性
        boolean valid = onValidate(rawData);
        if (!valid) {
            System.out.println("[Template] 数据验证失败，跳过处理");
            onFinally();
            return;
        }

        // 步骤 3：转换数据
        String transformed = onTransform(rawData);

        // 步骤 4：保存数据
        onSave(transformed);

        // 步骤 5：收尾（钩子方法）
        onFinally();
    }

    /** 抽象方法：初始化资源，子类必须实现 */
    protected abstract void onInit();

    /** 抽象方法：验证数据，子类必须实现 */
    protected abstract boolean onValidate(String rawData);

    /** 抽象方法：转换数据格式，子类必须实现 */
    protected abstract String onTransform(String rawData);

    /** 抽象方法：保存数据，子类必须实现 */
    protected abstract void onSave(String data);

    /** 钩子方法：收尾工作，子类可选重写，默认空实现 */
    protected void onFinally() {
        System.out.println("[Template] 默认收尾：无额外操作");
    }
}
