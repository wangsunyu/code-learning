package com.example.configdriven;

import java.io.*;
import java.util.Properties;

/**
 * 模拟 aiuiassistant2.0 的配置驱动架构
 */
public class ConfigDrivenDemo {

    static class ConfigManager {
        private Properties props = new Properties();

        public void load(String... files) throws IOException {
            for (String file : files) {
                InputStream is = getClass().getClassLoader().getResourceAsStream(file);
                if (is != null) {
                    props.load(is);
                    is.close();
                    System.out.println("[ConfigManager] 加载: " + file);
                } else {
                    System.err.println("[ConfigManager] 未找到: " + file);
                }
            }
        }

        public String getString(String key, String defaultValue) {
            return props.getProperty(key, defaultValue);
        }

        public boolean getBoolean(String key, boolean defaultValue) {
            String v = props.getProperty(key);
            return v != null ? Boolean.parseBoolean(v) : defaultValue;
        }
    }

    interface Handler {
        void handle(String input);
    }

    static class NavigationHandler implements Handler {
        public void handle(String input) {
            System.out.println("[Navigation] 规划路线到: " + input);
        }
    }

    static class MusicHandler implements Handler {
        public void handle(String input) {
            System.out.println("[Music] 播放歌曲: " + input);
        }
    }

    static class HandlerFactory {
        public static Handler create(String bizType, ConfigManager cfg) {
            String className = cfg.getString("handler." + bizType, null);
            if (className == null) return null;
            try {
                return (Handler) Class.forName(className).getDeclaredConstructor().newInstance();
            } catch (Exception e) {
                System.err.println("创建 Handler 失败: " + className);
                return null;
            }
        }
    }

    public static void main(String[] args) throws Exception {
        ConfigManager cfg = new ConfigManager();
        // 先加载通用配置，再加载车厂配置（后加载的覆盖先加载的）
        cfg.load("common.properties", "chery.properties");

        System.out.println("\n=== 配置读取测试 ===");
        System.out.println("welcome: " + cfg.getString("tts.welcome", "默认欢迎语"));
        System.out.println("threshold: " + cfg.getString("wakeup.threshold", "0.5"));
        System.out.println("multi_turn: " + cfg.getBoolean("feature.multi_turn", false));

        System.out.println("\n=== Handler 反射创建 ===");
        Handler nav = HandlerFactory.create("navigation", cfg);
        Handler music = HandlerFactory.create("music", cfg);
        if (nav != null) nav.handle("天安门");
        if (music != null) music.handle("周杰伦");
    }
}
