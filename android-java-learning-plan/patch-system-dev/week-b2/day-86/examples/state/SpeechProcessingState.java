package state;

import data.HandleBlackboard;
import filter.NavigationFilter;
import filter.RecognizeFilter;
import filter.MusicFilter;
import handler.NavigationResultHandler;
import handler.MusicResultHandler;
import handler.ResultHandler;

import java.util.ArrayList;
import java.util.List;

public class SpeechProcessingState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[ProcessingState] 进入业务处理态");

        // 1. 构建 Filter 列表（实际项目中通过工厂 + 配置加载）
        List<RecognizeFilter> filters = new ArrayList<>();
        filters.add(new NavigationFilter());
        filters.add(new MusicFilter());

        // 2. 找到匹配的 Filter
        RecognizeFilter matched = null;
        for (RecognizeFilter filter : filters) {
            if (filter.filter(HandleBlackboard.getString("domain"))) {
                matched = filter;
                break;
            }
        }

        if (matched == null) {
            System.out.println("[ProcessingState] 没有匹配的 Filter");
            return;
        }

        System.out.println("[ProcessingState] 匹配到 Filter: " + matched.getClass().getSimpleName());

        // 3. 找到对应的 Handler 并执行（简化版，实际用工厂）
        ResultHandler handler = null;
        if (matched instanceof NavigationFilter) {
            handler = new NavigationResultHandler();
        } else if (matched instanceof MusicFilter) {
            handler = new MusicResultHandler();
        }

        if (handler != null) {
            handler.handle(HandleBlackboard.getString("domain"));
        }

        // 4. 进入结果展示态
        ctx.setState(new SpeechResultDisplayState());
    }

    @Override
    public String getStateName() { return "PROCESSING"; }
}
