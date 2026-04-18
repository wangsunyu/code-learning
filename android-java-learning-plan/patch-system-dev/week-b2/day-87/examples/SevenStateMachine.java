import state.SpeechContext;

/**
 * 主程序：演示七态状态机的完整转换。
 *
 * 编译与运行：
 *   javac -d . SevenStateMachine.java state/*.java
 *   java SevenStateMachine
 */
public class SevenStateMachine {

    public static void main(String[] args) {
        System.out.println("=== 场景 1：正常流程（唤醒 -> 录音 -> 识别 -> 空闲） ===\n");
        SpeechContext ctx1 = new SpeechContext();
        ctx1.wakeup();
        ctx1.stopRecording();
        ctx1.result("导航去天安门", true);

        System.out.println("\n=== 场景 2：多轮对话（需要二次确认） ===\n");
        SpeechContext ctx2 = new SpeechContext();
        ctx2.setNeedConfirm(true);
        ctx2.wakeup();
        ctx2.stopRecording();
        ctx2.result("导航去天安门", true);
        ctx2.result("高速", true);

        System.out.println("\n=== 场景 3：后台任务（不需要 UI） ===\n");
        SpeechContext ctx3 = new SpeechContext();
        ctx3.setNoUI(true);
        ctx3.wakeup();
        ctx3.stopRecording();
        ctx3.result("打开空调", true);

        System.out.println("\n=== 场景 4：录音中取消 ===\n");
        SpeechContext ctx4 = new SpeechContext();
        ctx4.wakeup();
        ctx4.cancel();

        System.out.println("\n=== 场景 5：录音中出错 ===\n");
        SpeechContext ctx5 = new SpeechContext();
        ctx5.wakeup();
        ctx5.error("麦克风被占用");
    }
}
