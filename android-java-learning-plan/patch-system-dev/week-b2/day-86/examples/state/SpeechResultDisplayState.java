package state;

import data.HandleBlackboard;

public class SpeechResultDisplayState implements ISpeechState {

    @Override
    public void onEnter(SpeechContext ctx) {
        System.out.println("[ResultDisplayState] 进入结果展示态");

        String ttsText = HandleBlackboard.getString("tts_text");
        String uiPage = HandleBlackboard.getString("ui_page");

        if (ttsText != null) {
            System.out.println("[ResultDisplayState] TTS 播报: \"" + ttsText + "\"");
        }
        if (uiPage != null) {
            System.out.println("[ResultDisplayState] UI 跳转: " + uiPage);
        }

        // 展示完成后回到空闲态
        ctx.setState(new SpeechIdleState());
    }

    @Override
    public String getStateName() { return "RESULT_DISPLAY"; }
}
