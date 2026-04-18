package com.example.voiceassistant.factory;

import com.example.voiceassistant.filter.RecognizeFilter;

import java.io.InputStream;
import java.util.*;

/**
 * Filter 工厂（工厂模式 + 反射）。
 * 从 properties 配置文件动态创建 Filter 实例。
 * 对应 aiuiassistant2.0 中的 RecognizeFilterFactory。
 */
public class FilterFactory {
    private static final Map<String, Class<? extends RecognizeFilter>> registry = new HashMap<>();

    public static void loadConfig(String resourcePath) {
        try (InputStream is = FilterFactory.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new RuntimeException("找不到配置文件: " + resourcePath);
            }
            Properties props = new Properties();
            props.load(is);

            for (String key : props.stringPropertyNames()) {
                String className = props.getProperty(key).trim();
                Class<?> clazz = Class.forName(className);
                if (!RecognizeFilter.class.isAssignableFrom(clazz)) {
                    throw new IllegalArgumentException("类 " + className + " 未实现 RecognizeFilter 接口");
                }
                @SuppressWarnings("unchecked")
                Class<? extends RecognizeFilter> filterClass = (Class<? extends RecognizeFilter>) clazz;
                registry.put(key, filterClass);
                System.out.println("[Factory] 注册 Filter: " + key + " -> " + className);
            }
        } catch (Exception e) {
            throw new RuntimeException("加载 Filter 配置失败", e);
        }
    }

    public static RecognizeFilter createFilter(String name) {
        Class<? extends RecognizeFilter> clazz = registry.get(name);
        if (clazz == null) {
            return null;
        }
        try {
            return clazz.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("创建 Filter 实例失败: " + name, e);
        }
    }

    public static Set<String> getKeys() {
        return registry.keySet();
    }
}
