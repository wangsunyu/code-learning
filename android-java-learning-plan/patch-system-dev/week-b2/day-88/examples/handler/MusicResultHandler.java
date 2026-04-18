package handler;

public class MusicResultHandler extends ResultHandler {

    @Override
    protected void onInit() {
        System.out.println("[MusicHandler] 初始化音乐服务");
    }

    @Override
    protected boolean onFilterResult(String domain) {
        return "music".equals(domain);
    }

    @Override
    protected void onHandleFilterResultLegal(String domain) {
        System.out.println("[MusicHandler] 执行音乐业务逻辑");
    }

    @Override
    protected void onFinally() {
        System.out.println("[MusicHandler] 音乐处理完成");
    }
}
