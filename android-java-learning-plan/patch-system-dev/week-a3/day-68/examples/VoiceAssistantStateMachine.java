import state.SpeechContext;

/**
 * 主程序：模拟一次完整的语音交互流程。
 *
 * 编译与运行：
 *   javac -d . VoiceAssistantStateMachine.java state/*.java
 *   java VoiceAssistantStateMachine
 */
public class VoiceAssistantStateMachine {

    public static void main(String[] args) {
        SpeechContext context = new SpeechContext();

        // 场景 1：正常流程 Idle → Recording → Processing → Idle
        System.out.println("\n=== 场景 1：正常交互 ===");
        context.start();                          // IDLE → RECORDING
        context.stop();                           // RECORDING → PROCESSING
        context.complete("今天天气晴朗");           // PROCESSING → IDLE

        // 场景 2：录音中出错
        System.out.println("\n=== 场景 2：录音出错 ===");
        context.start();                          // IDLE → RECORDING
        context.error("麦克风权限被拒绝");           // RECORDING → IDLE

        // 场景 3：处理中被打断
        System.out.println("\n=== 场景 3：处理中打断 ===");
        context.start();                          // IDLE → RECORDING
        context.stop();                           // RECORDING → PROCESSING
        context.start();                          // PROCESSING → RECORDING（打断后重新开始）
        context.stop();                           // RECORDING → PROCESSING
        context.complete("已为您导航回家");          // PROCESSING → IDLE

        System.out.println("\n=== 最终状态: " + context.getCurrentState().getStateName() + " ===");
    }
}
