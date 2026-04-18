import data.HandleBlackboard;
import state.SpeechContext;
import state.SpeechDispatchingState;

/**
 * 主程序：模拟语音交互后 3 阶段。
 *
 * 编译与运行：
 *   javac -d . VoiceFlowPart2.java data/*.java state/*.java filter/*.java handler/*.java
 *   java VoiceFlowPart2
 */
public class VoiceFlowPart2 {

    public static void main(String[] args) {
        System.out.println("=== 场景 1：导航指令 ===\n");
        simulateInteraction("导航去天安门");

        System.out.println("\n=== 场景 2：音乐指令 ===\n");
        simulateInteraction("播放青花瓷");
    }

    private static void simulateInteraction(String recognizeText) {
        SpeechContext ctx = new SpeechContext();

        // 模拟识别完成后的状态：写入识别文本，进入语义分发
        HandleBlackboard.putString("recognize_text", recognizeText);
        ctx.setState(new SpeechDispatchingState());

        System.out.println("\n最终状态: " + ctx.getCurrentState().getStateName());
        HandleBlackboard.printAll();
    }
}
