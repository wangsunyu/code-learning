package handler;

public class NavigationResultHandler extends ResultHandler {

    @Override
    protected void onInit() {
        System.out.println("[NavHandler] 初始化导航服务");
    }

    @Override
    protected boolean onFilterResult(String domain) {
        return "navigation".equals(domain);
    }

    @Override
    protected void onHandleFilterResultLegal(String domain) {
        System.out.println("[NavHandler] 执行导航业务逻辑");
    }

    @Override
    protected void onFinally() {
        System.out.println("[NavHandler] 导航处理完成");
    }
}
