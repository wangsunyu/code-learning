import context.SpeechContext;

/**
 * 主程序：模拟语音交互前 3 阶段。
 *
 * 编译与运行：
 *   javac -d . VoiceFlowPart1.java context/*.java state/*.java
 *   java VoiceFlowPart1
 */
public class VoiceFlowPart1 {

    public static void main(String[] args) {
        System.out.println("=== 场景 1：正常流程（唤醒 -> 录音 -> 识别） ===\n");
        SpeechContext ctx1 = new SpeechContext();
        ctx1.wakeup();                           // IDLE -> RECORDING_INIT -> RECORDING
        ctx1.stopRecording();                    // RECORDING -> RECOGNIZING
        ctx1.result("导航去天安门", false);       // 临时结果
        ctx1.result("导航去天安门", true);        // 最终结果

        System.out.println("\n=== 场景 2：手动点击麦克风（跳过唤醒） ===\n");
        SpeechContext ctx2 = new SpeechContext();
        ctx2.startRecording();                   // IDLE -> RECORDING
        ctx2.stopRecording();                    // RECORDING -> RECOGNIZING
        ctx2.result("播放周杰伦的歌", true);      // 最终结果

        System.out.println("\n=== 场景 3：OneShot 模式（唤醒词+指令一起说） ===\n");
        // OneShot 模式下，唤醒后立即开始录音，用户不松手继续说指令
        SpeechContext ctx3 = new SpeechContext();
        ctx3.wakeup();                           // 唤醒
        // 模拟 VAD 自动检测到尾点
        ctx3.stopRecording();
        ctx3.result("打开空调", true);

        System.out.println("\n=== 场景 4：VAD 超时 ===\n");
        SpeechContext ctx4 = new SpeechContext();
        ctx4.wakeup();                           // IDLE -> RECORDING_INIT -> RECORDING
        ctx4.vadTimeout();                       // RECORDING -> IDLE
        System.out.println("最终状态: " + ctx4.getCurrentState().getStateName());
    }
}
