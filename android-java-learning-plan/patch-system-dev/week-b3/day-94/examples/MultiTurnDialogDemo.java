package com.example.multiturn;

import java.util.*;

/**
 * 模拟 aiuiassistant2.0 的多轮对话机制
 * 包含：SpeechContinueState + ManualSelectHandler + HandleBlackboard
 */
public class MultiTurnDialogDemo {

    // ========== 状态机 ==========

    interface ISpeechState {
        void enter(StateContext ctx);
        void onInput(String text, StateContext ctx);
        void exit(StateContext ctx);
        String getStateName();
    }

    static class IdleState implements ISpeechState {
        public void enter(StateContext ctx) {
            System.out.println("[State] 进入 IDLE");
        }
        public void onInput(String text, StateContext ctx) {
            ctx.processText(text);
        }
        public void exit(StateContext ctx) {}
        public String getStateName() { return "IDLE"; }
    }

    static class SpeakingState implements ISpeechState {
        public void enter(StateContext ctx) {
            System.out.println("[State] 进入 SPEAKING: " + ctx.board.getString("tts_text"));
        }
        public void onInput(String text, StateContext ctx) {}
        public void exit(StateContext ctx) {}
        public String getStateName() { return "SPEAKING"; }
    }

    static class ContinueState implements ISpeechState {
        private Timer timeoutTimer;

        public void enter(StateContext ctx) {
            System.out.println("[State] 进入 CONTINUE（续说态，等待用户选择，10秒超时）");
            // 模拟超时
            timeoutTimer = new Timer();
            timeoutTimer.schedule(new TimerTask() {
                public void run() {
                    System.out.println("[State] 续说超时，回到 IDLE");
                    ctx.transitionTo(new IdleState());
                }
            }, 10000);
        }
        public void onInput(String text, StateContext ctx) {
            if (timeoutTimer != null) timeoutTimer.cancel();
            ctx.processText(text); // 继续处理用户输入
        }
        public void exit(StateContext ctx) {
            if (timeoutTimer != null) timeoutTimer.cancel();
        }
        public String getStateName() { return "CONTINUE"; }
    }

    // ========== 上下文 ==========

    static class StateContext {
        ISpeechState currentState;
        HandleBlackboard board = new HandleBlackboard();
        List<RecognizeFilter> filters = new ArrayList<>();
        Map<String, ResultHandler> handlers = new HashMap<>();

        StateContext() {
            // 注册 Filter
            filters.add(new MusicFilter());
            filters.add(new ManualSelectFilter());
            // 注册 Handler
            handlers.put("music", new MusicHandler());
            handlers.put("manual_select", new ManualSelectHandler());
        }

        void transitionTo(ISpeechState newState) {
            if (currentState != null) currentState.exit(this);
            currentState = newState;
            currentState.enter(this);
        }

        void processText(String text) {
            // 1. Filter 匹配
            String bizType = null;
            for (RecognizeFilter f : filters) {
                if (f.onFilter(text, board)) {
                    bizType = f.getBizType();
                    System.out.println("[Filter] " + f.getClass().getSimpleName() + " 匹配");
                    break;
                }
            }
            if (bizType == null) {
                System.out.println("[Filter] 无匹配");
                transitionTo(new IdleState());
                return;
            }

            // 2. Handler 处理
            ResultHandler h = handlers.get(bizType);
            if (h != null) {
                h.handle(text, board);
            }

            // 3. 判断下一步状态
            String mode = board.getString("interaction_mode");
            if ("manual_select".equals(mode)) {
                transitionTo(new SpeakingState());
                // 模拟 TTS 播报完成后进入续说态
                System.out.println("[TTS] 播报完成");
                transitionTo(new ContinueState());
            } else {
                transitionTo(new SpeakingState());
                System.out.println("[TTS] 播报完成");
                transitionTo(new IdleState());
            }
        }
    }

    // ========== Blackboard ==========

    static class HandleBlackboard {
        private Map<String, Object> data = new HashMap<>();
        public void putString(String key, String value) { data.put(key, value); }
        public String getString(String key) { return (String) data.get(key); }
        public void putObject(String key, Object value) { data.put(key, value); }
        public Object getObject(String key) { return data.get(key); }
        public void remove(String key) { data.remove(key); }
    }

    // ========== Filter ==========

    interface RecognizeFilter {
        boolean onFilter(String text, HandleBlackboard board);
        String getBizType();
    }

    static class MusicFilter implements RecognizeFilter {
        public boolean onFilter(String text, HandleBlackboard board) {
            return text.contains("播放");
        }
        public String getBizType() { return "music"; }
    }

    static class ManualSelectFilter implements RecognizeFilter {
        public boolean onFilter(String text, HandleBlackboard board) {
            // 只有在 manual_select 模式下才匹配
            if (!"manual_select".equals(board.getString("interaction_mode"))) {
                return false;
            }
            return text.contains("第一个") || text.contains("第二个") || text.contains("第三个")
                || text.contains("取消") || text.contains("退出") || text.contains("不选了");
        }
        public String getBizType() { return "manual_select"; }
    }

    // ========== Handler ==========

    static abstract class ResultHandler {
        public final void handle(String text, HandleBlackboard board) {
            onHandle(text, board);
        }
        protected abstract void onHandle(String text, HandleBlackboard board);
    }

    static class MusicHandler extends ResultHandler {
        protected void onHandle(String text, HandleBlackboard board) {
            List<String> songs = Arrays.asList("稻香", "青花瓷", "晴天");
            board.putObject("song_list", songs);
            board.putString("interaction_mode", "manual_select");
            board.putString("tts_text", "找到以下歌曲：1.稻香 2.青花瓷 3.晴天，请说第几个");
            System.out.println("[MusicHandler] 返回歌曲列表");
        }
    }

    static class ManualSelectHandler extends ResultHandler {
        @SuppressWarnings("unchecked")
        protected void onHandle(String text, HandleBlackboard board) {
            // 处理取消指令
            if (text.contains("取消") || text.contains("退出") || text.contains("不选了")) {
                board.putString("interaction_mode", "normal");
                board.putString("tts_text", "已取消选择");
                board.remove("song_list");
                System.out.println("[ManualSelectHandler] 用户取消选择");
                return;
            }

            List<String> songs = (List<String>) board.getObject("song_list");
            int index = -1;
            if (text.contains("第一个")) index = 0;
            else if (text.contains("第二个")) index = 1;
            else if (text.contains("第三个")) index = 2;

            if (songs != null && index >= 0 && index < songs.size()) {
                String song = songs.get(index);
                board.putString("tts_text", "正在播放" + song);
                board.putString("interaction_mode", "normal"); // 清除选择模式
                System.out.println("[ManualSelectHandler] 选择第 " + (index+1) + " 首: " + song);
            } else {
                board.putString("tts_text", "选择无效");
            }
        }
    }

    // ========== 主流程 ==========

    public static void main(String[] args) {
        StateContext ctx = new StateContext();
        ctx.transitionTo(new IdleState());

        // 第一轮：播放周杰伦的歌
        System.out.println("\n========== 第一轮 ==========");
        System.out.println("[用户] 播放周杰伦的歌");
        ctx.currentState.onInput("播放周杰伦的歌", ctx);

        // 第二轮：选择第二个（在 CONTINUE 状态下）
        System.out.println("\n========== 第二轮 ==========");
        System.out.println("[用户] 第二个");
        ctx.currentState.onInput("第二个", ctx);

        System.out.println("\n========== 结束 ==========");
    }
}
