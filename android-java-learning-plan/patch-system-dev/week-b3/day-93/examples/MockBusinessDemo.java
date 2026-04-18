package com.example.mockbusiness;

import java.util.*;

/**
 * 模拟在 aiuiassistant2.0 中新增一个"笑话"业务
 * 包含：Filter + Handler + 配置 + 工厂
 */
public class MockBusinessDemo {

    // ========== 1. 领域层接口/基类（sysDomain）==========

    interface RecognizeFilter {
        boolean onFilter(String text);
        String getBizType();
    }

    static abstract class ResultHandler {
        public final void handle(String text, HandleBlackboard board) {
            onInit(text, board);
            boolean match = onFilterResult(text);
            if (match) {
                onHandleFilterResultLegal(text, board);
            }
            onFinally(text, board);
        }
        protected abstract void onInit(String text, HandleBlackboard board);
        protected abstract boolean onFilterResult(String text);
        protected abstract void onHandleFilterResultLegal(String text, HandleBlackboard board);
        protected void onFinally(String text, HandleBlackboard board) {}
    }

    static class HandleBlackboard {
        private Map<String, String> data = new HashMap<>();
        public void putString(String key, String value) { data.put(key, value); }
        public String getString(String key) { return data.get(key); }
    }

    // ========== 2. 已有业务（导航、音乐）==========

    static class NavigationFilter implements RecognizeFilter {
        public boolean onFilter(String text) { return text.contains("导航"); }
        public String getBizType() { return "navigation"; }
    }

    static class MusicFilter implements RecognizeFilter {
        public boolean onFilter(String text) { return text.contains("播放"); }
        public String getBizType() { return "music"; }
    }

    static class NavigationHandler extends ResultHandler {
        protected void onInit(String text, HandleBlackboard board) {}
        protected boolean onFilterResult(String text) { return text.contains("导航"); }
        protected void onHandleFilterResultLegal(String text, HandleBlackboard board) {
            board.putString("result", "[导航] 规划路线");
        }
    }

    static class MusicHandler extends ResultHandler {
        protected void onInit(String text, HandleBlackboard board) {}
        protected boolean onFilterResult(String text) { return text.contains("播放"); }
        protected void onHandleFilterResultLegal(String text, HandleBlackboard board) {
            board.putString("result", "[音乐] 播放歌曲");
        }
    }

    // ========== 3. 新增业务：笑话（这是你需要写的部分）==========

    static class JokeFilter implements RecognizeFilter {
        @Override
        public boolean onFilter(String text) {
            // 匹配关键词：笑话、段子、讲个
            return text.contains("笑话") || text.contains("段子");
        }

        @Override
        public String getBizType() {
            return "joke";
        }
    }

    static class JokeHandler extends ResultHandler {
        private static final List<String> JOKES = Arrays.asList(
            "为什么程序员总是分不清圣诞节和万圣节？因为 31 OCT = 25 DEC。",
            "一个 SQL 语句走进酒吧，走到两张表旁边问：'我可以 join 你们吗？'",
            "程序员最讨厌的四件事：写注释、写文档、别人不写注释、别人不写文档。"
        );

        @Override
        protected void onInit(String text, HandleBlackboard board) {
            System.out.println("[JokeHandler] 初始化笑话处理");
        }

        @Override
        protected boolean onFilterResult(String text) {
            // 二次确认
            return text.contains("笑话") || text.contains("段子");
        }

        @Override
        protected void onHandleFilterResultLegal(String text, HandleBlackboard board) {
            Random random = new Random();
            String joke = JOKES.get(random.nextInt(JOKES.size()));
            board.putString("result", "[笑话] " + joke);
            board.putString("tts_text", joke);
            System.out.println("[JokeHandler] 返回笑话: " + joke);
        }

        @Override
        protected void onFinally(String text, HandleBlackboard board) {
            System.out.println("[JokeHandler] 处理完成");
        }
    }

    // ========== 4. 工厂与配置（模拟）==========

    static class FilterFactory {
        private static List<RecognizeFilter> filters = new ArrayList<>();
        static {
            filters.add(new NavigationFilter());
            filters.add(new MusicFilter());
            filters.add(new JokeFilter()); // 新增：注册笑话 Filter
        }
        public static List<RecognizeFilter> getFilters() { return filters; }
    }

    static class HandlerFactory {
        private static Map<String, ResultHandler> handlers = new HashMap<>();
        static {
            handlers.put("navigation", new NavigationHandler());
            handlers.put("music", new MusicHandler());
            handlers.put("joke", new JokeHandler()); // 新增：注册笑话 Handler
        }
        public static ResultHandler getHandler(String bizType) {
            return handlers.get(bizType);
        }
    }

    // ========== 5. 主流程模拟 ==========

    public static void main(String[] args) {
        String[] testInputs = {
            "导航到天安门",
            "播放周杰伦的歌",
            "讲个笑话",
            "来个段子"
        };

        for (String input : testInputs) {
            System.out.println("\n============================");
            System.out.println("用户输入: " + input);

            // 1. Filter 匹配
            String matchedBiz = null;
            for (RecognizeFilter filter : FilterFactory.getFilters()) {
                if (filter.onFilter(input)) {
                    matchedBiz = filter.getBizType();
                    System.out.println("[Filter] " + filter.getClass().getSimpleName() + " 匹配成功");
                    break; // 简单场景：取第一个匹配
                }
            }

            if (matchedBiz == null) {
                System.out.println("[Filter] 无匹配业务");
                continue;
            }

            // 2. Handler 处理
            ResultHandler handler = HandlerFactory.getHandler(matchedBiz);
            if (handler != null) {
                HandleBlackboard board = new HandleBlackboard();
                handler.handle(input, board);
                System.out.println("[结果] " + board.getString("result"));
            }
        }
    }
}
