package com.example.voiceassistant.factory;

import com.example.voiceassistant.strategy.DisplayStrategy;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Strategy 工厂（工厂模式 + 反射 + 单例缓存）。
 * 策略通常无状态，可以复用同一个实例。
 */
public class StrategyFactory {
    private static final Map<String, DisplayStrategy> cache = new HashMap<>();

    public static void loadConfig(String resourcePath) {
        try (InputStream is = StrategyFactory.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new RuntimeException("找不到配置文件: " + resourcePath);
            }
            Properties props = new Properties();
            props.load(is);

            for (String key : props.stringPropertyNames()) {
                String className = props.getProperty(key).trim();
                Class<?> clazz = Class.forName(className);
                if (!DisplayStrategy.class.isAssignableFrom(clazz)) {
                    throw new IllegalArgumentException("类 " + className + " 未实现 DisplayStrategy 接口");
                }
                DisplayStrategy instance = (DisplayStrategy) clazz.getDeclaredConstructor().newInstance();
                cache.put(key, instance);
                System.out.println("[Factory] 注册 Strategy: " + key + " -> " + className);
            }
        } catch (Exception e) {
            throw new RuntimeException("加载 Strategy 配置失败", e);
        }
    }

    public static DisplayStrategy getStrategy(String name) {
        DisplayStrategy strategy = cache.get(name);
        if (strategy == null) {
            throw new IllegalArgumentException("未知 Strategy: " + name);
        }
        return strategy;
    }
}
