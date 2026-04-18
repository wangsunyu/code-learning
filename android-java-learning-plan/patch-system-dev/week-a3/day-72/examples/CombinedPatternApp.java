import facade.VoiceSdkFacade;
import strategy.DialogModeStrategy;
import strategy.OutModeStrategy;

/**
 * 主程序：综合演示状态模式 + 策略模式 + 门面模式的组合应用。
 *
 * 编译与运行：
 *   javac -d . CombinedPatternApp.java VoiceContext.java state/*.java strategy/*.java facade/*.java
 *   java CombinedPatternApp
 */
public class CombinedPatternApp {

    public static void main(String[] args) {
        // 场景 1：对话模式
        System.out.println("========== 场景 1：对话模式 ==========");
        VoiceSdkFacade facade1 = new VoiceSdkFacade();
        facade1.setDisplayStrategy(new DialogModeStrategy());

        VoiceContext ctx1 = new VoiceContext(facade1);
        ctx1.setLastResult("今天天气怎么样？");
        ctx1.sendEvent("START");   // IDLE → RECORDING
        ctx1.sendEvent("STOP");    // RECORDING → 处理 → IDLE

        System.out.println();

        // 场景 2：输出模式
        System.out.println("========== 场景 2：输出模式 ==========");
        VoiceSdkFacade facade2 = new VoiceSdkFacade();
        facade2.setDisplayStrategy(new OutModeStrategy());

        VoiceContext ctx2 = new VoiceContext(facade2);
        ctx2.setLastResult("导航到天安门");
        ctx2.sendEvent("START");
        ctx2.sendEvent("STOP");

        System.out.println();

        // 场景 3：运行时切换策略
        System.out.println("========== 场景 3：运行时切换策略 ==========");
        VoiceSdkFacade facade3 = new VoiceSdkFacade();
        facade3.setDisplayStrategy(new DialogModeStrategy());

        VoiceContext ctx3 = new VoiceContext(facade3);
        ctx3.setLastResult("播放音乐");
        ctx3.sendEvent("START");
        ctx3.sendEvent("STOP");

        // 切换为输出模式，再次交互
        System.out.println("\n--- 切换为输出模式 ---");
        facade3.setDisplayStrategy(new OutModeStrategy());
        ctx3.setLastResult("调高音量");
        ctx3.sendEvent("START");
        ctx3.sendEvent("STOP");
    }
}
