package state;

import data.HandleBlackboard;

public class SpeechDispatchingState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[DispatchingState] 进入语义分发态");

        String text = HandleBlackboard.getString("recognize_text");
        System.out.println("[DispatchingState] 识别文本: " + text);

        // 模拟 NLP 结果（实际项目中通过 AIDL 调用云端 NLP）
        if (text.contains("导航")) {
            HandleBlackboard.putString("domain", "navigation");
            HandleBlackboard.putString("destination", "天安门");
        } else if (text.contains("播放") || text.contains("歌")) {
            HandleBlackboard.putString("domain", "music");
            HandleBlackboard.putString("song_name", "青花瓷");
        }

        System.out.println("[DispatchingState] NLP 完成，domain=" + HandleBlackboard.getString("domain"));
        ctx.setState(new SpeechProcessingState());
    }

    @Override
    public String getStateName() { return "DISPATCHING"; }
}
