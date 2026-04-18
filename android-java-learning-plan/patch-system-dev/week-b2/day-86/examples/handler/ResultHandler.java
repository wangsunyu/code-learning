package handler;

/**
 * Handler 抽象类：模板方法模式。
 * 对应 aiuiassistant2.0 中的 ResultHandler。
 */
public abstract class ResultHandler {

    public final void handle(String domain) {
        onInit();
        boolean legal = onFilterResult(domain);
        if (legal) {
            onHandleFilterResultLegal(domain);
        }
        onFinally();
    }

    protected abstract void onInit();
    protected abstract boolean onFilterResult(String domain);
    protected abstract void onHandleFilterResultLegal(String domain);
    protected void onFinally() {}
}
