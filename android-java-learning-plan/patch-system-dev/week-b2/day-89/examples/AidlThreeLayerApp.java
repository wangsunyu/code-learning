import impl.TtsServiceImpl;
import aidl.ITtsService;

/**
 * 主程序：演示 AIDL 三层模式。
 *
 * 编译与运行：
 *   javac -d . AidlThreeLayerApp.java aidl/*.java base/*.java impl/*.java
 *   java AidlThreeLayerApp
 */
public class AidlThreeLayerApp {

    public static void main(String[] args) {
        System.out.println("=== AIDL 三层模式演示 ===\n");

        // Client 只依赖 ITtsService 接口（Layer 1）
        ITtsService ttsService = new TtsServiceImpl();

        System.out.println("--- 场景 1：开始播报 ---");
        ttsService.startSpeaking("正在为您导航去天安门");

        System.out.println("\n--- 场景 2：停止播报 ---");
        ttsService.stopSpeaking();

        System.out.println("\n=== 三层模式总结 ===");
        System.out.println("Layer 1 (aidl): 定义 ITtsService 接口");
        System.out.println("Layer 2 (base):  TtsServiceStub 提供模板方法和通用逻辑");
        System.out.println("Layer 3 (impl):  TtsServiceImpl 实现真正的 TTS 引擎调用");
        System.out.println("Client 只依赖 Layer 1，不感知 Layer 2/3 的存在");
    }
}
