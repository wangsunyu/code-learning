package com.example.threelayer;

/**
 * 模拟 aiuiassistant2.0 的三层架构：sysDomain / sysPlatform / sysAdapter
 */
public class ThreeLayerDemo {

    // ========== Layer 3: sysDomain（领域层）==========
    interface IWakeupFilter {
        boolean onFilter(String word);
    }

    static class BaseWakeupFilter implements IWakeupFilter {
        @Override
        public boolean onFilter(String word) {
            return "hello".equalsIgnoreCase(word);
        }
    }

    // ========== Layer 2: sysPlatform（平台层）==========
    static class PlatformAudioWrapper {
        public void playBeep() {
            System.out.println("[Platform] 播放通用提示音");
        }
    }

    // ========== Layer 1: sysAdapter（适配层）==========
    static class CheryWakeupFilter extends BaseWakeupFilter {
        @Override
        public boolean onFilter(String word) {
            // 奇瑞支持更多唤醒词
            return word != null && (word.contains("小奇") || word.contains("你好"));
        }
    }

    static class CheryAudioWrapper extends PlatformAudioWrapper {
        @Override
        public void playBeep() {
            System.out.println("[CheryAdapter] 播放奇瑞定制提示音");
        }
    }

    // ========== 工厂 ==========
    static class FilterFactory {
        public static IWakeupFilter createFilter(String brand) {
            if ("chery".equals(brand)) {
                return new CheryWakeupFilter();  // sysAdapter
            }
            return new BaseWakeupFilter();       // sysDomain
        }
    }

    // ========== 演示 ==========
    public static void main(String[] args) {
        System.out.println("=== 模拟三层架构 ===\n");

        // 场景 1：通用渠道
        System.out.println("[通用渠道]");
        IWakeupFilter defaultFilter = FilterFactory.createFilter("default");
        System.out.println("  'hello' -> " + defaultFilter.onFilter("hello"));
        System.out.println("  '小奇' -> " + defaultFilter.onFilter("小奇"));

        // 场景 2：奇瑞渠道
        System.out.println("\n[奇瑞渠道]");
        IWakeupFilter cheryFilter = FilterFactory.createFilter("chery");
        System.out.println("  'hello' -> " + cheryFilter.onFilter("hello"));
        System.out.println("  '你好小奇' -> " + cheryFilter.onFilter("你好小奇"));

        // 场景 3：平台层差异
        System.out.println("\n[平台层差异]");
        PlatformAudioWrapper genericAudio = new PlatformAudioWrapper();
        PlatformAudioWrapper cheryAudio = new CheryAudioWrapper();
        genericAudio.playBeep();
        cheryAudio.playBeep();
    }
}
